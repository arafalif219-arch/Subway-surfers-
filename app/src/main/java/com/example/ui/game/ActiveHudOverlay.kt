package com.example.ui.game

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.DirectionsRun
import androidx.compose.material.icons.rounded.Inventory2
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material.icons.rounded.MonetizationOn
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.RocketLaunch
import androidx.compose.material.icons.rounded.Skateboarding
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.VpnKey
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.ActivePowerUpStatus
import com.example.data.ControlMode
import com.example.data.GameAction
import com.example.data.GameHudSnapshot
import com.example.data.GamePhase
import com.example.data.PowerUpKind
import com.example.ui.theme.CoinGold
import com.example.ui.theme.CrispWhite
import com.example.ui.theme.DangerRed
import com.example.ui.theme.HudPillBackground
import com.example.ui.theme.MetroAmber
import com.example.ui.theme.MetroEmerald
import com.example.ui.theme.MetroOrange
import com.example.ui.theme.PowerCyan
import com.example.ui.theme.SlateInk

@Composable
fun ActiveHudOverlay(
    hud: GameHudSnapshot,
    hoverboardInventory: Int,
    headstartInventory: Int = 0,
    controlMode: ControlMode = ControlMode.SWIPE_ONLY,
    onPause: () -> Unit,
    onActivateHoverboard: () -> Unit,
    onActivateHeadstart: () -> Unit = {},
    onAction: (GameAction) -> Unit = {}
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .padding(horizontal = 16.dp, vertical = 12.dp)
    ) {
        // === Top Row: Pause + Biome Chip | Score + Coins + Found Boxes/Keys ===
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .align(Alignment.TopCenter),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.Top
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                IconButton(
                    onClick = onPause,
                    modifier = Modifier
                        .background(HudPillBackground, CircleShape)
                        .border(1.dp, CrispWhite.copy(alpha = 0.25f), CircleShape)
                        .testTag("pause_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Pause,
                        contentDescription = stringResource(R.string.action_pause),
                        tint = CrispWhite,
                        modifier = Modifier.size(26.dp)
                    )
                }

                // Current Biome badge
                Surface(color = HudPillBackground, shape = RoundedCornerShape(50)) {
                    Text(
                        text = hud.currentBiome.label,
                        style = MaterialTheme.typography.labelSmall,
                        color = CrispWhite.copy(alpha = 0.9f),
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp)
                    )
                }
            }

            Column(
                horizontalAlignment = Alignment.End,
                verticalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                Surface(
                    color = HudPillBackground,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.border(1.dp, CrispWhite.copy(alpha = 0.22f), RoundedCornerShape(16.dp))
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        if (hud.multiplier > 1) {
                            Surface(color = CoinGold, shape = RoundedCornerShape(8.dp)) {
                                Text(
                                    text = "×${hud.multiplier}",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = SlateInk,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                )
                            }
                        }
                        Text(
                            text = hud.score.toString().padStart(6, '0'),
                            style = MaterialTheme.typography.headlineMedium.copy(fontFeatureSettings = "tnum"),
                            color = CrispWhite
                        )
                    }
                }

                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    if (hud.runMysteryBoxes > 0) {
                        SmallHudBadge(Icons.Rounded.Inventory2, "${hud.runMysteryBoxes}", MetroAmber)
                    }
                    if (hud.runKeys > 0) {
                        SmallHudBadge(Icons.Rounded.VpnKey, "${hud.runKeys}", PowerCyan)
                    }
                    SmallHudBadge(Icons.Rounded.MonetizationOn, "${hud.runCoins}", CoinGold)
                }
            }
        }

        // === Stumble warning ===
        AnimatedVisibility(
            visible = hud.isStumbling && hud.phase == GamePhase.PLAYING,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier
                .align(Alignment.TopCenter)
                .padding(top = 66.dp)
        ) {
            Surface(color = DangerRed.copy(alpha = 0.90f), shape = RoundedCornerShape(50)) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(Icons.Rounded.Warning, contentDescription = null, tint = CrispWhite, modifier = Modifier.size(16.dp))
                    Text(stringResource(R.string.label_watch_out), style = MaterialTheme.typography.labelMedium, color = CrispWhite)
                }
            }
        }

        // === Mega Headstart launch offer at start of run! ===
        AnimatedVisibility(
            visible = hud.headstartOfferAvailable,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier
                .align(Alignment.CenterStart)
                .padding(bottom = 120.dp)
        ) {
            Surface(
                onClick = onActivateHeadstart,
                color = MetroOrange,
                shape = RoundedCornerShape(18.dp),
                modifier = Modifier
                    .border(2.dp, CoinGold, RoundedCornerShape(18.dp))
                    .testTag("headstart_button")
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Image(
                        painter = painterResource(id = R.drawable.ic_ref_headstart),
                        contentDescription = "Mega Headstart",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .size(34.dp)
                            .clip(RoundedCornerShape(8.dp))
                    )
                    Column {
                        Text("HEADSTART", style = MaterialTheme.typography.labelLarge, color = CrispWhite)
                        Text("×$headstartInventory ready", style = MaterialTheme.typography.labelSmall, color = CoinGold)
                    }
                }
            }
        }

        // === Resume 3-2-1 countdown ===
        AnimatedVisibility(
            visible = hud.phase == GamePhase.COUNTDOWN && hud.countdownValue > 0,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier.align(Alignment.Center)
        ) {
            Surface(
                color = HudPillBackground,
                shape = CircleShape,
                modifier = Modifier
                    .size(110.dp)
                    .border(3.dp, CoinGold, CircleShape)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Text(
                        text = "${hud.countdownValue}",
                        style = MaterialTheme.typography.displayLarge.copy(fontSize = 54.sp),
                        color = CoinGold
                    )
                }
            }
        }

        // === Bottom Left: Active Power-Up Bars ===
        Column(
            modifier = Modifier
                .align(Alignment.BottomStart)
                .padding(bottom = if (controlMode == ControlMode.SWIPE_AND_BUTTONS) 76.dp else 0.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            if (hud.headstartActive) {
                PowerUpBarPill(
                    label = "HEADSTART",
                    color = MetroOrange,
                    progress = (hud.headstartRemainingSec / 4.8f).coerceIn(0f, 1f),
                    seconds = hud.headstartRemainingSec,
                    icon = Icons.Rounded.RocketLaunch
                )
            }
            if (hud.hoverboardActive) {
                PowerUpBarPill(
                    label = stringResource(R.string.label_hoverboard),
                    color = PowerCyan,
                    progress = (hud.hoverboardRemainingSec / 26f).coerceIn(0f, 1f),
                    seconds = hud.hoverboardRemainingSec,
                    icon = Icons.Rounded.Skateboarding
                )
            }
            hud.activePowerUps.forEach { status -> PowerUpStatusPill(status) }
        }

        // === Optional On-Screen Arrow Controls (ControlMode.SWIPE_AND_BUTTONS) ===
        if (controlMode == ControlMode.SWIPE_AND_BUTTONS && hud.phase == GamePhase.PLAYING) {
            Row(
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .padding(bottom = 2.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                ControlArrowButton(Icons.AutoMirrored.Rounded.KeyboardArrowLeft, "Move Left") {
                    onAction(GameAction.MOVE_LEFT)
                }
                ControlArrowButton(Icons.AutoMirrored.Rounded.KeyboardArrowRight, "Move Right") {
                    onAction(GameAction.MOVE_RIGHT)
                }
            }

            Row(
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(bottom = 66.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                ControlArrowButton(Icons.Rounded.KeyboardArrowDown, "Roll") {
                    onAction(GameAction.ROLL)
                }
                ControlArrowButton(Icons.Rounded.KeyboardArrowUp, "Jump") {
                    onAction(GameAction.JUMP)
                }
            }
        }

        // === Bottom Right: Hoverboard Launcher Pill ===
        Surface(
            onClick = onActivateHoverboard,
            color = if (hud.hoverboardActive) PowerCyan.copy(alpha = 0.85f) else HudPillBackground,
            shape = RoundedCornerShape(50),
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .border(
                    width = 1.5.dp,
                    color = if (hoverboardInventory > 0 || hud.hoverboardActive) PowerCyan else CrispWhite.copy(alpha = 0.25f),
                    shape = RoundedCornerShape(50)
                )
                .testTag("hoverboard_button")
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.Skateboarding,
                    contentDescription = stringResource(R.string.label_hoverboard_ready),
                    tint = if (hud.hoverboardActive) SlateInk else PowerCyan,
                    modifier = Modifier.size(22.dp)
                )
                Text(
                    text = "$hoverboardInventory",
                    style = MaterialTheme.typography.titleLarge,
                    color = if (hud.hoverboardActive) SlateInk else CrispWhite
                )
            }
        }
    }
}

@Composable
private fun SmallHudBadge(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    text: String,
    accent: Color
) {
    Surface(
        color = HudPillBackground,
        shape = RoundedCornerShape(50),
        modifier = Modifier.border(1.dp, accent.copy(alpha = 0.45f), RoundedCornerShape(50))
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Icon(icon, contentDescription = null, tint = accent, modifier = Modifier.size(16.dp))
            Text(text, style = MaterialTheme.typography.labelLarge.copy(fontFeatureSettings = "tnum"), color = accent)
        }
    }
}

@Composable
private fun ControlArrowButton(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    onClick: () -> Unit
) {
    IconButton(
        onClick = onClick,
        modifier = Modifier
            .size(54.dp)
            .background(HudPillBackground, CircleShape)
            .border(1.dp, CrispWhite.copy(alpha = 0.35f), CircleShape)
    ) {
        Icon(icon, contentDescription = label, tint = CrispWhite, modifier = Modifier.size(30.dp))
    }
}

@Composable
private fun PowerUpStatusPill(status: ActivePowerUpStatus) {
    val (label, color, icon) = when (status.kind) {
        PowerUpKind.COIN_MAGNET -> Triple(stringResource(R.string.label_magnet), DangerRed, Icons.Rounded.Bolt)
        PowerUpKind.JETPACK -> Triple(stringResource(R.string.label_jetpack), PowerCyan, Icons.Rounded.RocketLaunch)
        PowerUpKind.SUPER_SNEAKERS -> Triple(stringResource(R.string.label_sneakers), MetroEmerald, Icons.Rounded.DirectionsRun)
        PowerUpKind.MULTIPLIER -> Triple(stringResource(R.string.label_multiplier), CoinGold, Icons.Rounded.Star)
    }
    PowerUpBarPill(label, color, status.progress, status.remainingSec, icon)
}

@Composable
private fun PowerUpBarPill(
    label: String,
    color: Color,
    progress: Float,
    seconds: Float,
    icon: androidx.compose.ui.graphics.vector.ImageVector
) {
    Surface(
        color = HudPillBackground,
        shape = RoundedCornerShape(14.dp),
        modifier = Modifier.border(1.dp, color.copy(alpha = 0.65f), RoundedCornerShape(14.dp))
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Icon(icon, contentDescription = label, tint = color, modifier = Modifier.size(20.dp))
            Column(modifier = Modifier.width(96.dp)) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text(label, style = MaterialTheme.typography.labelSmall, color = CrispWhite)
                    Text("${String.format("%.1f", seconds)}s", style = MaterialTheme.typography.labelSmall, color = color)
                }
                Spacer(Modifier.height(3.dp))
                LinearProgressIndicator(
                    progress = { progress },
                    color = color,
                    trackColor = CrispWhite.copy(alpha = 0.18f),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(5.dp)
                        .clip(RoundedCornerShape(50))
                )
            }
        }
    }
}
