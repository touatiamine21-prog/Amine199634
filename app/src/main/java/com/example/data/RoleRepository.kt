package com.example.data

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.onStart
import kotlinx.coroutines.withContext

class RoleRepository(private val roleDao: RoleDao) {

    val allRoles: Flow<List<RoleEntity>> = roleDao.getAllRolesFlow()
        .onStart {
            prepopulateIfEmpty()
        }

    suspend fun insert(role: RoleEntity) = withContext(Dispatchers.IO) {
        roleDao.insertRole(role)
    }

    suspend fun update(role: RoleEntity) = withContext(Dispatchers.IO) {
        roleDao.updateRole(role)
    }

    suspend fun delete(role: RoleEntity) = withContext(Dispatchers.IO) {
        roleDao.deleteRole(role)
    }

    suspend fun getAllRolesDirect(): List<RoleEntity> = withContext(Dispatchers.IO) {
        prepopulateIfEmpty()
        roleDao.getAllRoles()
    }

    suspend fun prepopulateIfEmpty(): Unit = withContext(Dispatchers.IO) {
        if (roleDao.getRolesCount() == 0) {
            roleDao.insertAllRoles(getDefaultRoles())
        }
    }

    companion object {
        fun getDefaultRoles(): List<RoleEntity> {
            return listOf(
                RoleEntity(
                    id = "werewolf",
                    nameAr = "مستأذب (Loup-Garou)",
                    nameEn = "Werewolf",
                    descriptionAr = "يستيقظ كل ليلة سراً مع الذئاب الأخرى ليختاروا ضحية من القرويين.",
                    descriptionEn = "Wakes up every night secretly with other Werewolves to choose a villager to eliminate.",
                    category = "EVIL",
                    isEnabled = true,
                    defaultQuantity = 2
                ),
                RoleEntity(
                    id = "villager",
                    nameAr = "قروي بسيط (Villageois)",
                    nameEn = "Simple Villager",
                    descriptionAr = "لا يملك قدرات فائقة، ولكنه يسعى للتحقيق وكشف الذئاب وإنقاذ القرية بالتصويت.",
                    descriptionEn = "Has no special powers, but tries to analyze, find the Werewolves, and vote them out.",
                    category = "GOOD",
                    isEnabled = true,
                    defaultQuantity = 4
                ),
                RoleEntity(
                    id = "seer",
                    nameAr = "العرافة (Voyante)",
                    nameEn = "Seer",
                    descriptionAr = "تستيقظ كل ليلة لتتفحص دور لاعب واحد بشكل سري وتعرف حقيقته.",
                    descriptionEn = "Wakes up every night to inspect the true identity of a single player.",
                    category = "SPECIAL",
                    isEnabled = true,
                    defaultQuantity = 1
                ),
                RoleEntity(
                    id = "witch",
                    nameAr = "الساحرة (Sorcière)",
                    nameEn = "Witch",
                    descriptionAr = "تملك جرعتين: جرعة الشفاء لإنقاذ ضحية دموية، وجرعة السم لقتل لاعب تشك فيه.",
                    descriptionEn = "Possesses two potions: Healing potion to revive a Wolf victim, and Poison potion to eliminate.",
                    category = "SPECIAL",
                    isEnabled = true,
                    defaultQuantity = 1
                ),
                RoleEntity(
                    id = "hunter",
                    nameAr = "الصياد (Chasseur)",
                    nameEn = "Hunter",
                    descriptionAr = "إذا مات في أي وقت، يمكنه توجيه مسدسه وإطلاق رصاصة أخيرة لقتل أي لاعب سلفاً.",
                    descriptionEn = "If eliminated, can take one final shot to kill another player instantly.",
                    category = "SPECIAL",
                    isEnabled = true,
                    defaultQuantity = 1
                ),
                RoleEntity(
                    id = "cupid",
                    nameAr = "كيوبيد (Cupidon)",
                    nameEn = "Cupid",
                    descriptionAr = "في الليلة الأولى يربط قلب لاعبين كعشاق. إذا مات أحدهما، يموت المحبوب الآخر فوراً حزناً.",
                    descriptionEn = "On the first night, links two players as lovers. If one lover dies, the other dies instantly of grief.",
                    category = "SPECIAL",
                    isEnabled = true,
                    defaultQuantity = 1
                ),
                RoleEntity(
                    id = "bodyguard",
                    nameAr = "الحارس الشخصي (Salvateur)",
                    nameEn = "Bodyguard",
                    descriptionAr = "يستيقظ كل ليلة ليحمي لاعباً من مخالب الذئاب، يمنع حماية نفس الشخص مرتين متتاليتين.",
                    descriptionEn = "Wakes up every night to protect one player. Cannot protect the same player twice in a row.",
                    category = "SPECIAL",
                    isEnabled = true,
                    defaultQuantity = 1
                ),
                RoleEntity(
                    id = "little_girl",
                    nameAr = "الفتاة الصغيرة (Petite Fille)",
                    nameEn = "Little Girl",
                    descriptionAr = "يمكنها اختلاس النظر سراً أثناء نوم القرية وصحوة الذئاب، لكن تقتل فوراً لو كشفوها.",
                    descriptionEn = "Can peek during the Werewolves' turn. If detected, she will fail and die instantly.",
                    category = "SPECIAL",
                    isEnabled = false,
                    defaultQuantity = 1
                ),
                RoleEntity(
                    id = "idiot",
                    nameAr = "مهرج القرية (Idiot du Village)",
                    nameEn = "Village Idiot",
                    descriptionAr = "إذا صوتت القرية لإعدامه، يكشف هويته ويعفى عنه، ولكنه يفقد قدرته على التصويت مسبقاً.",
                    descriptionEn = "If voted to hang, is spared by revealing identity, but loses any voting ability.",
                    category = "SPECIAL",
                    isEnabled = false,
                    defaultQuantity = 1
                )
            )
        }
    }
}
