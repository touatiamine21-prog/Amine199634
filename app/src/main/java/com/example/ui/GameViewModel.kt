package com.example.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.AppDatabase
import com.example.data.RoleEntity
import com.example.data.RoleRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.util.UUID

enum class GameState {
    Setup,
    Transit,       // Intermediate step: "Pass the phone to Player X"
    RevealPlay,    // Player X long-presses to reveal role
    GameFinished   // All players saw their roles, ready to start game
}

data class PlayerRole(
    val playerIndex: Int, // 1-indexed (e.g., 1 to N)
    val roleId: String,
    val nameAr: String,
    val nameEn: String,
    val descriptionAr: String,
    val descriptionEn: String,
    val category: String, // "EVIL", "GOOD", "SPECIAL"
    var isRevealedEver: Boolean = false
)

class GameViewModel(application: Application) : AndroidViewModel(application) {
    private val repository: RoleRepository

    init {
        val database = AppDatabase.getDatabase(application)
        repository = RoleRepository(database.roleDao())
    }

    // List of roles available from database
    val rolesList: StateFlow<List<RoleEntity>> = repository.allRoles
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )

    private val _playerCount = MutableStateFlow(8)
    val playerCount: StateFlow<Int> = _playerCount.asStateFlow()

    private val _gameState = MutableStateFlow(GameState.Setup)
    val gameState: StateFlow<GameState> = _gameState.asStateFlow()

    private val _gamePlayersList = MutableStateFlow<List<PlayerRole>>(emptyList())
    val gamePlayersList: StateFlow<List<PlayerRole>> = _gamePlayersList.asStateFlow()

    private val _currentPlayerIndex = MutableStateFlow(0) // 0-indexed player looking at screen
    val currentPlayerIndex: StateFlow<Int> = _currentPlayerIndex.asStateFlow()

    fun setPlayerCount(count: Int) {
        if (count in 4..30) {
            _playerCount.value = count
        }
    }

    fun toggleRoleEnabled(role: RoleEntity) {
        viewModelScope.launch {
            repository.update(role.copy(isEnabled = !role.isEnabled))
        }
    }

    fun updateRoleQuantity(role: RoleEntity, quantity: Int) {
        if (quantity in 0..10) {
            viewModelScope.launch {
                repository.update(role.copy(defaultQuantity = quantity))
            }
        }
    }

    fun addNewRole(nameAr: String, nameEn: String, descAr: String, descEn: String, category: String) {
        viewModelScope.launch {
            val newRole = RoleEntity(
                id = UUID.randomUUID().toString(),
                nameAr = nameAr,
                nameEn = nameEn.ifEmpty { nameAr },
                descriptionAr = descAr,
                descriptionEn = descEn.ifEmpty { descAr },
                category = category,
                isEnabled = true,
                defaultQuantity = 1,
                isCustom = true
            )
            repository.insert(newRole)
        }
    }

    fun deleteRole(role: RoleEntity) {
        viewModelScope.launch {
            repository.delete(role)
        }
    }

    fun resetToDefaults() {
        viewModelScope.launch {
            // Delete all current roles, then re-prepopulate
            val current = repository.getAllRolesDirect()
            for (r in current) {
                repository.delete(r)
            }
            repository.prepopulateIfEmpty()
        }
    }

    // Distribute roles randomly and ultra-fast!
    fun startNewDistribution() {
        val count = _playerCount.value
        val enabledRoles = rolesList.value

        viewModelScope.launch {
            val distributed = generateBalancedRolesList(count, enabledRoles)
            
            _gamePlayersList.value = distributed.mapIndexed { idx, entity ->
                PlayerRole(
                    playerIndex = idx + 1,
                    roleId = entity.id,
                    nameAr = entity.nameAr,
                    nameEn = entity.nameEn,
                    descriptionAr = entity.descriptionAr,
                    descriptionEn = entity.descriptionEn,
                    category = entity.category
                )
            }
            _currentPlayerIndex.value = 0
            _gameState.value = GameState.Transit // Start with transit screen for Player 1 (privacy barrier)
        }
    }

    // Transit to current player peeking screen
    fun enterRevealScreen() {
        _gameState.value = GameState.RevealPlay
    }

    // Record that the current player has successfully revealed their role
    fun markCurrentPlayerRevealed() {
        val list = _gamePlayersList.value.toMutableList()
        val currentIndex = _currentPlayerIndex.value
        if (currentIndex in list.indices) {
            list[currentIndex] = list[currentIndex].copy(isRevealedEver = true)
            _gamePlayersList.value = list
        }
    }

    // Go to next player
    fun nextPlayer() {
        val currentIndex = _currentPlayerIndex.value
        val totalPlayers = _gamePlayersList.value.size
        
        if (currentIndex < totalPlayers - 1) {
            _currentPlayerIndex.value = currentIndex + 1
            _gameState.value = GameState.Transit
        } else {
            // All players completed reveal
            _gameState.value = GameState.GameFinished
        }
    }

    fun restartSetup() {
        _gameState.value = GameState.Setup
        _gamePlayersList.value = emptyList()
        _currentPlayerIndex.value = 0
    }

    // A smart algorithm to balance evil vs good and special roles
    private fun generateBalancedRolesList(playerCount: Int, enabledRoles: List<RoleEntity>): List<RoleEntity> {
        // Calculate werewolf count dynamically based on players
        val wolfCount = when {
            playerCount < 6 -> 1
            playerCount <= 9 -> 2
            playerCount <= 13 -> 3
            playerCount <= 17 -> 4
            else -> 5
        }

        val allActiveEnabled = enabledRoles.filter { it.isEnabled }
        
        val wolfRoles = allActiveEnabled.filter { it.category == "EVIL" }
        val specialRoles = allActiveEnabled.filter { it.category == "SPECIAL" }
        val goodRoles = allActiveEnabled.filter { it.category == "GOOD" }

        val resultList = mutableListOf<RoleEntity>()

        // 1. Add Werewolves
        var wolvesAdded = 0
        if (wolfRoles.isNotEmpty()) {
            while (wolvesAdded < wolfCount) {
                // Pick wolf role
                val wr = wolfRoles[wolvesAdded % wolfRoles.size]
                resultList.add(wr)
                wolvesAdded++
            }
        } else {
            // Fallback default werewolf
            val defaultWolf = RoleEntity("werewolf", "مستأذب (Loup-Garou)", "Werewolf", "يستيقظ ليلاً مع الذئاب لافتراس الضحايا.", "", "EVIL")
            repeat(wolfCount) {
                resultList.add(defaultWolf)
            }
        }

        // 2. Add Specials (one of each, in a custom priority up to available space)
        // Leave room for at least 1 standard villager
        val maxSpecials = maxOf(0, playerCount - wolfCount - 1)
        
        // Priority sorted specials
        val vipSpecialsOrder = listOf("seer", "witch", "hunter", "bodyguard", "cupid", "little_girl", "idiot")
        val availableSpecialsSorted = specialRoles.sortedWith(compareBy { 
            val idx = vipSpecialsOrder.indexOf(it.id)
            if (idx == -1) 99 else idx
        })

        var specialsAdded = 0
        for (spec in availableSpecialsSorted) {
            if (specialsAdded < maxSpecials) {
                resultList.add(spec)
                specialsAdded++
            }
        }

        // 3. Fill remaining space with Good roles (villager or others)
        val remainingCount = playerCount - resultList.size
        if (remainingCount > 0) {
            val defaultVillager = goodRoles.firstOrNull { it.id == "villager" } ?: goodRoles.firstOrNull() ?: RoleEntity("villager", "قروي بسيط (Villageois)", "Simple Villager", "لا يملك قدرات فائقة ولكنه يصوت لكشف الأشرار.", "", "GOOD")
            repeat(remainingCount) {
                resultList.add(defaultVillager)
            }
        }

        // Shuffle completely & return
        return resultList.shuffled()
    }
}
