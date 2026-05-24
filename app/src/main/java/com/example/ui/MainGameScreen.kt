package com.example.ui

import android.widget.Toast
import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.*
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.waitForUpOrCancellation
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import coil.compose.AsyncImage
import com.example.data.RoleEntity
import com.example.ui.theme.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MainGameScreen(
    viewModel: GameViewModel,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val gameState by viewModel.gameState.collectAsStateWithLifecycle()
    val playerCount by viewModel.playerCount.collectAsStateWithLifecycle()
    val rolesList by viewModel.rolesList.collectAsStateWithLifecycle()
    val gamePlayersList by viewModel.gamePlayersList.collectAsStateWithLifecycle()
    val currentPlayerIndex by viewModel.currentPlayerIndex.collectAsStateWithLifecycle()

    // Dialog state
    var showAddRoleDialog by remember { mutableStateOf(false) }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = CreamBg,
        topBar = {
            CenterAlignedTopAppBar(
                title = {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center
                    ) {
                        // Natural themed wolf-crest or shield
                        Box(
                            modifier = Modifier
                                .size(36.dp)
                                .clip(CircleShape)
                                .background(MintBadge),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.Favorite,
                                contentDescription = "Wolf Crest",
                                tint = SageGreen,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                        Spacer(modifier = Modifier.width(10.dp))
                        Column(horizontalAlignment = Alignment.Start) {
                            Text(
                                text = "Loup Garou الأدوار",
                                color = DarkText,
                                style = MaterialTheme.typography.titleMedium.copy(
                                    fontWeight = FontWeight.Bold,
                                    letterSpacing = 0.5.sp
                                )
                            )
                            Text(
                                text = "توزيع الأدوار تلقائياً",
                                color = SageGreen,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                },
                actions = {
                    if (gameState == GameState.Setup) {
                        IconButton(
                            onClick = {
                                viewModel.resetToDefaults()
                                Toast.makeText(context, "تمت إعادة تعيين الأدوار الافتراضية", Toast.LENGTH_SHORT).show()
                            },
                            modifier = Modifier.testTag("reset_button")
                        ) {
                            Icon(
                                imageVector = Icons.Default.Refresh,
                                contentDescription = "Reset default",
                                tint = DarkText.copy(alpha = 0.6f)
                            )
                        }
                    } else {
                        IconButton(
                            onClick = {
                                viewModel.restartSetup()
                            },
                            modifier = Modifier.testTag("abort_button")
                        ) {
                            Icon(
                                imageVector = Icons.Default.Home,
                                contentDescription = "Return setup",
                                tint = EarthyRed
                            )
                        }
                    }
                },
                colors = TopAppBarDefaults.centerAlignedTopAppBarColors(
                    containerColor = CreamBg,
                    titleContentColor = DarkText
                )
            )
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .background(
                    Brush.radialGradient(
                        colors = listOf(CreamBg, WarmSand),
                        radius = 1600f
                    )
                )
        ) {
            AnimatedContent(
                targetState = gameState,
                transitionSpec = {
                    fadeIn(animationSpec = spring()) togetherWith fadeOut(animationSpec = spring())
                },
                label = "GameScreenTransition"
            ) { targetState ->
                when (targetState) {
                    GameState.Setup -> {
                        SetupScreen(
                            playerCount = playerCount,
                            rolesList = rolesList,
                            onPlayerCountChange = { viewModel.setPlayerCount(it) },
                            onToggleRole = { viewModel.toggleRoleEnabled(it) },
                            onUpdateQuantity = { role, qty -> viewModel.updateRoleQuantity(role, qty) },
                            onTriggerDistribute = { viewModel.startNewDistribution() },
                            onOpenAddRole = { showAddRoleDialog = true },
                            onDeleteRole = { viewModel.deleteRole(it) }
                        )
                    }
                    GameState.Transit -> {
                        TransitScreen(
                            playerIndex = currentPlayerIndex + 1,
                            totalPlayers = gamePlayersList.size,
                            onProceed = { viewModel.enterRevealScreen() }
                        )
                    }
                    GameState.RevealPlay -> {
                        RevealPlayScreen(
                            player = gamePlayersList.getOrNull(currentPlayerIndex),
                            onRevealSuccess = { viewModel.markCurrentPlayerRevealed() },
                            onNext = { viewModel.nextPlayer() }
                        )
                    }
                    GameState.GameFinished -> {
                        GameFinishedScreen(
                            playerRoles = gamePlayersList,
                            onRestart = { viewModel.restartSetup() }
                        )
                    }
                }
            }

            if (showAddRoleDialog) {
                AddRoleDialog(
                    onDismiss = { showAddRoleDialog = false },
                    onConfirm = { nameAr, nameEn, descAr, descEn, cat ->
                        viewModel.addNewRole(nameAr, nameEn, descAr, descEn, cat)
                        showAddRoleDialog = false
                        Toast.makeText(context, "تمت إضافة الدور بنجاح!", Toast.LENGTH_SHORT).show()
                    }
                )
            }
        }
    }
}

// ==================== SCREEN COMPONENTS ====================

@Composable
fun SetupScreen(
    playerCount: Int,
    rolesList: List<RoleEntity>,
    onPlayerCountChange: (Int) -> Unit,
    onToggleRole: (RoleEntity) -> Unit,
    onUpdateQuantity: (RoleEntity, Int) -> Unit,
    onTriggerDistribute: () -> Unit,
    onOpenAddRole: () -> Unit,
    onDeleteRole: (RoleEntity) -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        // Player count control panel (Natural Tones Sand/Sage styling)
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 16.dp),
            colors = CardDefaults.cardColors(containerColor = WarmSand.copy(alpha = 0.9f)),
            border = BorderStroke(1.dp, SageGreen.copy(alpha = 0.15f)),
            shape = RoundedCornerShape(24.dp)
        ) {
            Column(
                modifier = Modifier.padding(20.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = "كم عدد اللاعبين في الجلسة؟",
                    color = DarkText,
                    fontWeight = FontWeight.Bold,
                    fontSize = 18.sp,
                    textAlign = TextAlign.Center
                )
                Spacer(modifier = Modifier.height(14.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    FilledIconButton(
                        onClick = { onPlayerCountChange(playerCount - 1) },
                        colors = IconButtonDefaults.filledIconButtonColors(containerColor = SageGreen),
                        modifier = Modifier
                            .size(54.dp)
                            .testTag("decrement_players")
                    ) {
                        Text("-", color = CreamBg, fontSize = 24.sp, fontWeight = FontWeight.Bold)
                    }

                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = "$playerCount",
                            fontSize = 46.sp,
                            fontWeight = FontWeight.Black,
                            color = SageGreen
                        )
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .background(MintBadge)
                                .padding(horizontal = 10.dp, vertical = 2.dp)
                        ) {
                            Text(
                                text = "لاعباً",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = SageGreen
                            )
                        }
                    }

                    FilledIconButton(
                        onClick = { onPlayerCountChange(playerCount + 1) },
                        colors = IconButtonDefaults.filledIconButtonColors(containerColor = SageGreen),
                        modifier = Modifier
                            .size(54.dp)
                            .testTag("increment_players")
                    ) {
                        Icon(imageVector = Icons.Default.Add, contentDescription = "More", tint = CreamBg)
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))
                Slider(
                    value = playerCount.toFloat(),
                    onValueChange = { onPlayerCountChange(it.toInt()) },
                    valueRange = 4f..20f,
                    steps = 15,
                    colors = SliderDefaults.colors(
                        thumbColor = SageGreen,
                        activeTrackColor = SageGreen,
                        inactiveTrackColor = SandStone
                    ),
                    modifier = Modifier.testTag("player_count_slider")
                )
            }
        }

        // Roles config header
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 4.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "إعداد وتشخيص الأدوار المفعلة",
                color = DarkText,
                fontWeight = FontWeight.Bold,
                fontSize = 16.sp,
                textAlign = TextAlign.Start
            )
            TextButton(
                onClick = onOpenAddRole,
                modifier = Modifier.testTag("add_custom_role_button")
            ) {
                Icon(
                    imageVector = Icons.Default.Add,
                    contentDescription = "Add custom",
                    tint = EarthyRed,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(4.dp))
                Text("إضافة دور مخصص", color = EarthyRed, fontWeight = FontWeight.Bold)
            }
        }

        // Available roles list
        LazyColumn(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            items(rolesList, key = { it.id }) { role ->
                RoleConfigCard(
                    role = role,
                    onToggle = { onToggleRole(role) },
                    onQtyChange = { onUpdateQuantity(role, it) },
                    onDelete = { onDeleteRole(role) }
                )
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        // Large glowing distribute button - Natural Tones themed green pill
        Button(
            onClick = onTriggerDistribute,
            colors = ButtonDefaults.buttonColors(containerColor = SageGreen),
            modifier = Modifier
                .fillMaxWidth()
                .height(58.dp)
                .shadow(6.dp, RoundedCornerShape(29.dp), ambientColor = SageGreen, spotColor = SageGreen)
                .testTag("distribute_roles_button"),
            shape = RoundedCornerShape(29.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center
            ) {
                Icon(
                    imageVector = Icons.Default.Share,
                    contentDescription = "Distribute",
                    tint = CreamBg,
                    modifier = Modifier.size(22.dp)
                )
                Spacer(modifier = Modifier.width(10.dp))
                Text(
                    text = "توزيع الأدوار تلقائياً وبسرية تامة",
                    fontSize = 17.sp,
                    fontWeight = FontWeight.Bold,
                    color = CreamBg
                )
            }
        }
    }
}

@Composable
fun RoleConfigCard(
    role: RoleEntity,
    onToggle: () -> Unit,
    onQtyChange: (Int) -> Unit,
    onDelete: () -> Unit
) {
    val categoryColor = when (role.category) {
        "EVIL" -> EarthyRed
        "GOOD" -> SageGreen
        else -> MysticTeal
    }
    val categoryTextStr = when (role.category) {
        "EVIL" -> "مستأذبين 🐺"
        "GOOD" -> "قرويين 🧑‍🌾"
        else -> "قدرة خاصة 🔮"
    }

    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(
            containerColor = if (role.isEnabled) WarmSand else WarmSand.copy(alpha = 0.5f)
        ),
        border = BorderStroke(1.dp, if (role.isEnabled) categoryColor.copy(alpha = 0.3f) else SandStone.copy(alpha = 0.5f)),
        shape = RoundedCornerShape(18.dp)
    ) {
        Column(
            modifier = Modifier.padding(14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.Top
            ) {
                // Colored Indicator circle
                Box(
                    modifier = Modifier
                        .size(12.dp)
                        .clip(CircleShape)
                        .background(categoryColor)
                        .align(Alignment.CenterVertically)
                )

                Spacer(modifier = Modifier.width(10.dp))

                // Name & Type
                Column(
                    modifier = Modifier.weight(1f)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = role.nameAr,
                            fontWeight = FontWeight.Bold,
                            color = if (role.isEnabled) DarkText else DarkText.copy(alpha = 0.5f),
                            fontSize = 16.sp
                        )
                        if (role.isCustom) {
                            Spacer(modifier = Modifier.width(6.dp))
                            Card(
                                colors = CardDefaults.cardColors(containerColor = MintBadge),
                                shape = RoundedCornerShape(6.dp),
                            ) {
                                Text(
                                    text = "مخصص",
                                    fontSize = 10.sp,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                    color = SageGreen,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                    Text(
                        text = categoryTextStr,
                        fontSize = 11.sp,
                        color = categoryColor.copy(alpha = 0.9f),
                        fontWeight = FontWeight.Bold
                    )
                }

                // Delete button for custom roles
                if (role.isCustom) {
                    IconButton(onClick = onDelete, modifier = Modifier.size(36.dp)) {
                        Icon(imageVector = Icons.Default.Delete, contentDescription = "Delete", tint = EarthyRed.copy(alpha = 0.8f))
                    }
                }

                // Switch to enable/disable (Natural Theme colors)
                Switch(
                    checked = role.isEnabled,
                    onCheckedChange = { onToggle() },
                    colors = SwitchDefaults.colors(
                        checkedThumbColor = CreamBg,
                        checkedTrackColor = SageGreen,
                        uncheckedThumbColor = SandStone,
                        uncheckedTrackColor = WarmSand
                    )
                )
            }

            Text(
                text = role.descriptionAr,
                fontSize = 13.sp,
                color = if (role.isEnabled) DarkText.copy(alpha = 0.8f) else DarkText.copy(alpha = 0.4f),
                modifier = Modifier.padding(top = 8.dp, bottom = 4.dp),
                lineHeight = 17.sp
            )

            if (role.isEnabled && (role.id == "werewolf" || role.id == "villager")) {
                HorizontalDivider(color = SandStone.copy(alpha = 0.6f), modifier = Modifier.padding(vertical = 8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "الحد الأقصى في اللعبة:",
                        fontSize = 13.sp,
                        color = DarkText.copy(alpha = 0.6f)
                    )
                    Row(
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        IconButton(
                            onClick = { onQtyChange(role.defaultQuantity - 1) },
                            modifier = Modifier.size(32.dp)
                        ) {
                            Text("-", color = SageGreen, fontSize = 22.sp, fontWeight = FontWeight.Bold)
                        }
                        Text(
                            text = "${role.defaultQuantity}",
                            color = DarkText,
                            fontWeight = FontWeight.Black,
                            fontSize = 16.sp,
                            modifier = Modifier.padding(horizontal = 12.dp)
                        )
                        IconButton(
                            onClick = { onQtyChange(role.defaultQuantity + 1) },
                            modifier = Modifier.size(32.dp)
                        ) {
                            Icon(imageVector = Icons.Default.Add, contentDescription = "More", tint = SageGreen)
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun TransitScreen(
    playerIndex: Int,
    totalPlayers: Int,
    onProceed: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        // Natural security badge
        Box(
            modifier = Modifier
                .size(110.dp)
                .clip(CircleShape)
                .background(MintBadge)
                .shadow(12.dp, CircleShape, ambientColor = SageGreen, spotColor = SageGreen),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Default.Lock,
                contentDescription = "🔒",
                tint = SageGreen,
                modifier = Modifier.size(56.dp)
            )
        }
        Spacer(modifier = Modifier.height(30.dp))

        // Large beautiful headline
        Text(
            text = "شاشة التناقل الخاصة والمحمية",
            color = SageGreen,
            fontWeight = FontWeight.ExtraBold,
            fontSize = 24.sp,
            textAlign = TextAlign.Center
        )
        Spacer(modifier = Modifier.height(16.dp))

        Card(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp),
            colors = CardDefaults.cardColors(containerColor = WarmSand),
            border = BorderStroke(1.dp, SandStone),
            shape = RoundedCornerShape(20.dp)
        ) {
            Column(
                modifier = Modifier.padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                // Circular layout player tag
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(30.dp))
                        .background(SageGreen)
                        .padding(horizontal = 16.dp, vertical = 6.dp)
                ) {
                    Text(
                        text = "اللاعب $playerIndex من $totalPlayers",
                        color = CreamBg,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
                Spacer(modifier = Modifier.height(14.dp))
                Text(
                    text = "مرر الهاتف للاعب رقم $playerIndex",
                    color = DarkText,
                    fontWeight = FontWeight.Black,
                    fontSize = 20.sp,
                    textAlign = TextAlign.Center
                )
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = "تأكد من عدم رؤية الآخرين شاشتك، ثم قم بتأكيد هويتك.",
                    color = DarkText.copy(alpha = 0.6f),
                    fontSize = 14.sp,
                    textAlign = TextAlign.Center
                )
            }
        }

        Spacer(modifier = Modifier.height(40.dp))

        Button(
            onClick = onProceed,
            colors = ButtonDefaults.buttonColors(containerColor = SageGreen),
            modifier = Modifier
                .fillMaxWidth(0.9f)
                .height(58.dp)
                .testTag("confirm_delivery_button"),
            shape = RoundedCornerShape(29.dp)
        ) {
            Text(
                text = "مررت الهاتف! أظهر بطاقتي",
                color = CreamBg,
                fontSize = 16.sp,
                fontWeight = FontWeight.Bold
            )
        }
    }
}

@Composable
fun RevealPlayScreen(
    player: PlayerRole?,
    onRevealSuccess: () -> Unit,
    onNext: () -> Unit
) {
    if (player == null) return

    val context = LocalContext.current
    var isHolding by remember { mutableStateOf(false) }
    var hasRevealedOnce by remember { mutableStateOf(false) }

    // Natural Tones dynamic team colors
    val cardCategoryColor = if (isHolding) {
        when (player.category) {
            "EVIL" -> EarthyRed
            "GOOD" -> SageGreen
            else -> MysticTeal
        }
    } else {
        SageGreen
    }

    LaunchedEffect(isHolding) {
        if (isHolding) {
            onRevealSuccess()
            hasRevealedOnce = true
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        // Player title
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(20.dp))
                    .background(MintBadge)
                    .padding(horizontal = 16.dp, vertical = 6.dp)
            ) {
                Text(
                    text = "اللاعب رقم ${player.playerIndex}",
                    color = SageGreen,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Black
                )
            }
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = "تأكد من بقاء الكرت سرياً تماماً",
                color = DarkText.copy(alpha = 0.6f),
                fontSize = 13.sp
            )
        }

        // Beautiful Interactive Hold-to-Reveal Tarot Card (Soft glowing woodland look)
        Box(
            modifier = Modifier
                .aspectRatio(0.7f)
                .fillMaxWidth(0.85f)
                .shadow(20.dp, RoundedCornerShape(28.dp), ambientColor = cardCategoryColor, spotColor = cardCategoryColor)
                .clip(RoundedCornerShape(28.dp))
                .background(
                    Brush.verticalGradient(
                        colors = if (isHolding) {
                            listOf(cardCategoryColor.copy(alpha = 0.95f), SageDark)
                        } else {
                            listOf(SageGreen, SageDark)
                        }
                    )
                )
                .border(4.dp, if (isHolding) cardCategoryColor.copy(alpha = 0.4f) else LightSage.copy(alpha = 0.4f), RoundedCornerShape(28.dp))
                .pointerInput(player.playerIndex) {
                    awaitEachGesture {
                        awaitFirstDown(requireUnconsumed = false)
                        isHolding = true
                        waitForUpOrCancellation()
                        isHolding = false
                    }
                }
                .testTag("role_tarot_card"),
            contentAlignment = Alignment.Center
        ) {
            if (isHolding) {
                // Front Side (Revealed card content)
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(18.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        // Beautiful role illustration image
                        AsyncImage(
                            model = getRoleImageResourceId(player.roleId, player.category),
                            contentDescription = player.nameAr,
                            modifier = Modifier
                                .size(130.dp)
                                .clip(RoundedCornerShape(18.dp))
                                .border(2.dp, LightSage.copy(alpha = 0.5f), RoundedCornerShape(18.dp)),
                            contentScale = ContentScale.Crop
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        Text(
                            text = player.nameAr,
                            color = CreamBg,
                            fontSize = 25.sp,
                            fontWeight = FontWeight.Black,
                            textAlign = TextAlign.Center
                        )
                        Text(
                            text = when (player.category) {
                                "EVIL" -> "الفريق: المستأذبين (الذئاب)"
                                "GOOD" -> "الفريق: القرويين البواسل"
                                else -> "الفريق: ذوي القدرات الغامضة"
                            },
                            color = LightSage,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(top = 2.dp)
                        )
                    }

                    // Description text with container
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f)
                            .padding(vertical = 10.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(Color.Black.copy(alpha = 0.45f))
                            .padding(12.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = player.descriptionAr,
                            color = CreamBg.copy(alpha = 0.95f),
                            textAlign = TextAlign.Center,
                            fontSize = 13.sp,
                            lineHeight = 18.sp
                        )
                    }

                    Text(
                        text = "قم بفلت إصبعك لإخفاء الدور فوراً!",
                        color = LightSage,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        textAlign = TextAlign.Center
                    )
                }
            } else {
                // Back Side (Hidden card)
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    Box(
                        modifier = Modifier
                            .size(90.dp)
                            .clip(CircleShape)
                            .background(CreamBg.copy(alpha = 0.15f))
                            .padding(8.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.Lock,
                            contentDescription = "Lock",
                            tint = LightSage,
                            modifier = Modifier.size(48.dp)
                        )
                    }
                    Spacer(modifier = Modifier.height(20.dp))
                    Text(
                        text = "البطاقة مغلّفة سراً",
                        color = CreamBg,
                        fontWeight = FontWeight.Bold,
                        fontSize = 19.sp,
                        textAlign = TextAlign.Center
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    Text(
                        text = "اضغط مطولاً ومستمرًا لمعاينة هويتك",
                        color = LightSage.copy(alpha = 0.8f),
                        fontSize = 13.sp,
                        textAlign = TextAlign.Center
                    )
                }
            }
        }

        // Stepper buttons control
        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            AnimatedVisibility(
                visible = hasRevealedOnce,
                enter = slideInVertically { it } + fadeIn(),
                exit = fadeOut()
            ) {
                Button(
                    onClick = onNext,
                    colors = ButtonDefaults.buttonColors(containerColor = SageGreen),
                    shape = RoundedCornerShape(26.dp),
                    modifier = Modifier
                        .fillMaxWidth(0.9f)
                        .height(54.dp)
                        .testTag("next_player_button")
                ) {
                    Text(
                        text = "فهمت! مرر الهاتف للتالي",
                        fontWeight = FontWeight.Bold,
                        fontSize = 16.sp,
                        color = CreamBg
                    )
                }
            }

            if (!hasRevealedOnce) {
                Text(
                    text = "يجب عليك معاينة بطاقتك أولاً لكي تتمكن من المرور",
                    color = DarkText.copy(alpha = 0.5f),
                    fontSize = 11.sp,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(bottom = 8.dp)
                )
            }
        }
    }
}

@Composable
fun GameFinishedScreen(
    playerRoles: List<PlayerRole>,
    onRestart: () -> Unit
) {
    var revealedIndices by remember { mutableStateOf(setOf<Int>()) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(20.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(
            modifier = Modifier
                .size(70.dp)
                .clip(CircleShape)
                .background(MintBadge),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Default.CheckCircle,
                contentDescription = "Done",
                tint = SageGreen,
                modifier = Modifier.size(44.dp)
            )
        }
        Spacer(modifier = Modifier.height(10.dp))

        Text(
            text = "اكتمل توزيع الأدوار!",
            fontWeight = FontWeight.Black,
            fontSize = 24.sp,
            color = DarkText
        )
        Text(
            text = "أدوار الجميع مشفرة ومقنّعة بالكامل لضمان سرية الجلسة. للتأكد من هويتك، اضغط مطولاً على قفل كل لاعب.",
            color = DarkText.copy(alpha = 0.65f),
            fontSize = 12.sp,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp)
        )

        Spacer(modifier = Modifier.height(12.dp))

        // Encrypted list of players
        LazyColumn(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items(playerRoles, key = { it.playerIndex }) { player ->
                val isBeingHeld = revealedIndices.contains(player.playerIndex)
                val cardCatColor = when (player.category) {
                    "EVIL" -> EarthyRed
                    "GOOD" -> SageGreen
                    else -> MysticTeal
                }

                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .pointerInput(player.playerIndex) {
                            awaitEachGesture {
                                awaitFirstDown(requireUnconsumed = false)
                                revealedIndices = revealedIndices + player.playerIndex
                                waitForUpOrCancellation()
                                revealedIndices = revealedIndices - player.playerIndex
                            }
                        },
                    colors = CardDefaults.cardColors(
                        containerColor = if (isBeingHeld) WarmSand else WarmSand.copy(alpha = 0.8f)
                    ),
                    border = BorderStroke(
                        1.dp, 
                        if (isBeingHeld) {
                            cardCatColor.copy(alpha = 0.6f)
                        } else {
                            SandStone
                        }
                    ),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Default.Person,
                                contentDescription = null,
                                tint = if (isBeingHeld) cardCatColor else DarkText.copy(alpha = 0.5f),
                                modifier = Modifier.size(22.dp)
                            )
                            Spacer(modifier = Modifier.width(12.dp))
                            Text(
                                text = "اللاعب ${player.playerIndex}",
                                fontWeight = FontWeight.Bold,
                                color = DarkText,
                                fontSize = 16.sp
                            )
                        }

                        if (isBeingHeld) {
                            Text(
                                text = player.nameAr,
                                color = cardCatColor,
                                fontWeight = FontWeight.Black,
                                fontSize = 16.sp
                            )
                        } else {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    text = "اضغط مطولاً للمعاينة",
                                    color = DarkText.copy(alpha = 0.4f),
                                    fontSize = 11.sp
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Icon(
                                    imageVector = Icons.Default.Lock,
                                    contentDescription = "Hidden",
                                    tint = EarthyRed.copy(alpha = 0.7f),
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        // Restart configuration button (Lavender styled beautiful tone)
        Button(
            onClick = onRestart,
            colors = ButtonDefaults.buttonColors(containerColor = TonalLavender),
            shape = RoundedCornerShape(26.dp),
            modifier = Modifier
                .fillMaxWidth()
                .height(54.dp)
                .testTag("restart_setup_button")
        ) {
            Text(
                text = "كفى! لعب دور جديد (جدولة جديدة)",
                fontWeight = FontWeight.Bold,
                fontSize = 16.sp,
                color = LavenderText
            )
        }
    }
}

// ==================== DIALOG COMPONENTS ====================

@Composable
fun AddRoleDialog(
    onDismiss: () -> Unit,
    onConfirm: (nameAr: String, nameEn: String, descAr: String, descEn: String, category: String) -> Unit
) {
    var nameAr by remember { mutableStateOf("") }
    var nameEn by remember { mutableStateOf("") }
    var descAr by remember { mutableStateOf("") }
    var descEn by remember { mutableStateOf("") }
    var category by remember { mutableStateOf("GOOD") } // EVIL, GOOD, SPECIAL

    var expandedDropdown by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                "إضافة دور فريد ومخصص",
                color = DarkText,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Right,
                modifier = Modifier.fillMaxWidth()
            )
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    "أدخل خصائص بطاقتك الجديدة بالتفصيل لتتمكن الخوارزمية من دمجها تلقائياً:",
                    fontSize = 12.sp,
                    color = DarkText.copy(alpha = 0.6f)
                )

                OutlinedTextField(
                    value = nameAr,
                    onValueChange = { nameAr = it },
                    label = { Text("اسم الشخصية بالعربية") },
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedTextColor = DarkText,
                        unfocusedTextColor = DarkText,
                        focusedBorderColor = SageGreen,
                        unfocusedBorderColor = SandStone
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("custom_role_name_ar")
                )

                OutlinedTextField(
                    value = nameEn,
                    onValueChange = { nameEn = it },
                    label = { Text("اسم الشخصية بالإنجليزية (اختياري)") },
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedTextColor = DarkText,
                        unfocusedTextColor = DarkText,
                        focusedBorderColor = SageGreen,
                        unfocusedBorderColor = SandStone
                    ),
                    modifier = Modifier.fillMaxWidth()
                )

                OutlinedTextField(
                    value = descAr,
                    onValueChange = { descAr = it },
                    label = { Text("شرح تفصيلي لدور القدرة") },
                    maxLines = 3,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedTextColor = DarkText,
                        unfocusedTextColor = DarkText,
                        focusedBorderColor = SageGreen,
                        unfocusedBorderColor = SandStone
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("custom_role_desc_ar")
                )

                OutlinedTextField(
                    value = descEn,
                    onValueChange = { descEn = it },
                    label = { Text("شرح بالإنجليزية (اختياري)") },
                    maxLines = 3,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedTextColor = DarkText,
                        unfocusedTextColor = DarkText,
                        focusedBorderColor = SageGreen,
                        unfocusedBorderColor = SandStone
                    ),
                    modifier = Modifier.fillMaxWidth()
                )

                // Category selector dropdown
                Box(modifier = Modifier.fillMaxWidth()) {
                    OutlinedButton(
                        onClick = { expandedDropdown = true },
                        modifier = Modifier.fillMaxWidth(),
                        border = BorderStroke(1.dp, SandStone),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        val displayText = when (category) {
                            "EVIL" -> "الفريق: مستأذبين (أشرار)"
                            "GOOD" -> "الفريق: قرويين (أخيار)"
                            else -> "الفريق: قدرة مستقله (خاصة)"
                        }
                        Text(displayText, color = DarkText)
                        Spacer(modifier = Modifier.width(8.dp))
                        Icon(imageVector = Icons.Default.ArrowDropDown, contentDescription = null, tint = DarkText)
                    }

                    DropdownMenu(
                        expanded = expandedDropdown,
                        onDismissRequest = { expandedDropdown = false },
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(WarmSand)
                    ) {
                        DropdownMenuItem(
                            text = { Text("مستأذبين (أشرار 🐺)", color = EarthyRed) },
                            onClick = {
                                category = "EVIL"
                                expandedDropdown = false
                            }
                        )
                        DropdownMenuItem(
                            text = { Text("قرويين (أخيار 🧑‍🌾)", color = SageGreen) },
                            onClick = {
                                category = "GOOD"
                                expandedDropdown = false
                            }
                        )
                        DropdownMenuItem(
                            text = { Text("قدرة مستقلة (خاصة 🔮)", color = MysticTeal) },
                            onClick = {
                                category = "SPECIAL"
                                expandedDropdown = false
                            }
                        )
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (nameAr.trim().isNotEmpty() && descAr.trim().isNotEmpty()) {
                        onConfirm(nameAr, nameEn, descAr, descEn, category)
                    }
                },
                enabled = nameAr.trim().isNotEmpty() && descAr.trim().isNotEmpty(),
                colors = ButtonDefaults.buttonColors(containerColor = SageGreen),
                modifier = Modifier.testTag("confirm_add_role_button"),
                shape = RoundedCornerShape(12.dp)
            ) {
                Text("إضافة", color = CreamBg, fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("إلغاء", color = DarkText.copy(alpha = 0.6f))
            }
        },
        modifier = Modifier.border(1.dp, SageGreen.copy(alpha = 0.2f), RoundedCornerShape(24.dp)),
        containerColor = CreamBg,
        textContentColor = DarkText,
        shape = RoundedCornerShape(24.dp)
    )
}

fun getRoleImageResourceId(roleId: String, category: String): Int {
    return when (roleId) {
        "werewolf" -> R.drawable.img_werewolf_1779645621606
        "villager" -> R.drawable.img_villager_1779645645170
        "seer" -> R.drawable.img_seer_1779645661423
        else -> {
            when (category) {
                "EVIL" -> R.drawable.img_werewolf_1779645621606
                "GOOD" -> R.drawable.img_villager_1779645645170
                else -> R.drawable.img_special_1779645682894
            }
        }
    }
}
