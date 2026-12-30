package com.example.ui.boxes

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Inventory2
import androidx.compose.material.icons.rounded.MonetizationOn
import androidx.compose.material.icons.rounded.RocketLaunch
import androidx.compose.material.icons.rounded.Skateboarding
import androidx.compose.material.icons.rounded.Storefront
import androidx.compose.material.icons.rounded.VpnKey
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.BoxReward
import com.example.data.GameProfile
import com.example.data.RewardKind
import com.example.ui.common.RefDrawableImage
import com.example.ui.theme.CoinGold
import com.example.ui.theme.CrispWhite
import com.example.ui.theme.HudPillBackground
import com.example.ui.theme.MetroAmber
import com.example.ui.theme.MetroEmerald
import com.example.ui.theme.MetroOrange
import com.example.ui.theme.MutedSilver
import com.example.ui.theme.PowerCyan
import com.example.ui.theme.SlateBorder
import com.example.ui.theme.SlateInk
import com.example.ui.theme.SlateSurface
import com.example.ui.theme.SlateSurfaceElevated

@Composable
fun MysteryBoxOverlay(
    profile: GameProfile,
    onOpenBox: () -> Unit,
    onBuyBox: () -> Unit,
    onBuyKeyPack: () -> Unit,
    onClose: () -> Unit
) {
    BackHandler { onClose() }
    val canOpen = profile.mysteryBoxes >= 1 && profile.keys >= 1
    val pulse by rememberInfiniteTransition(label = "box_pulse").animateFloat(
        initialValue = 0.96f,
        targetValue = 1.04f,
        animationSpec = infiniteRepeatable(
            animation = tween(1100, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "scale"
    )

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(SlateInk.copy(alpha = 0.90f))
            .windowInsetsPadding(WindowInsets.safeDrawing),
        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 520.dp)
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(
                    onClick = onClose,
                    modifier = Modifier
                        .background(HudPillBackground, CircleShape)
                        .testTag("boxes_back_button")
                ) {
                    Icon(
                        Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = stringResource(R.string.action_back),
                        tint = CrispWhite
                    )
                }

                Text("MYSTERY BOXES", style = MaterialTheme.typography.headlineMedium, color = CrispWhite)

                Surface(
                    color = HudPillBackground,
                    shape = RoundedCornerShape(50),
                    modifier = Modifier.border(1.dp, CoinGold.copy(alpha = 0.5f), RoundedCornerShape(50))
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(Icons.Rounded.MonetizationOn, contentDescription = null, tint = CoinGold, modifier = Modifier.size(16.dp))
                        Text("${profile.totalCoins}", style = MaterialTheme.typography.labelLarge, color = CrispWhite)
                    }
                }
            }

            Spacer(Modifier.height(18.dp))

            // Inventory counters
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                InventoryTile(
                    label = "Boxes Owned",
                    value = "${profile.mysteryBoxes}",
                    accent = MetroAmber,
                    icon = Icons.Rounded.Inventory2,
                    modifier = Modifier.weight(1f)
                )
                InventoryTile(
                    label = "Star Keys",
                    value = "${profile.keys}",
                    accent = PowerCyan,
                    icon = Icons.Rounded.VpnKey,
                    modifier = Modifier.weight(1f)
                )
                InventoryTile(
                    label = "Opened",
                    value = "${profile.totalBoxesOpened}",
                    accent = MetroEmerald,
                    icon = Icons.Rounded.AutoAwesome,
                    modifier = Modifier.weight(1f)
                )
            }

            Spacer(Modifier.height(18.dp))

            // Hero Crate Card
            Surface(
                color = SlateSurface,
                shape = RoundedCornerShape(26.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .border(2.dp, CoinGold.copy(alpha = 0.65f), RoundedCornerShape(26.dp))
            ) {
                Column(
                    modifier = Modifier.padding(22.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    RefDrawableImage(
                        resName = "ic_ref_mystery_box",
                        contentDescription = "Mystery Box",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .size(144.dp)
                            .scale(if (canOpen) pulse else 1f)
                            .clip(RoundedCornerShape(24.dp))
                            .border(3.dp, CoinGold, RoundedCornerShape(24.dp))
                    )

                    Text(
                        text = when {
                            canOpen -> "Ready to Unlock!"
                            profile.mysteryBoxes < 1 -> "Collect or Buy a Mystery Box"
                            else -> "Need 1 Star Key to Open"
                        },
                        style = MaterialTheme.typography.titleLarge,
                        color = CrispWhite,
                        textAlign = TextAlign.Center
                    )

                    Text(
                        text = "Every box guarantees instant rewards saved straight to your inventory.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MutedSilver,
                        textAlign = TextAlign.Center
                    )

                    Button(
                        onClick = onOpenBox,
                        enabled = canOpen,
                        colors = ButtonDefaults.buttonColors(containerColor = MetroOrange),
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(54.dp)
                            .testTag("open_mystery_box_button")
                    ) {
                        Icon(Icons.Rounded.VpnKey, contentDescription = null, tint = CrispWhite)
                        Spacer(Modifier.width(8.dp))
                        Text("OPEN BOX (1 KEY)", style = MaterialTheme.typography.titleMedium, color = CrispWhite)
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        OutlinedButton(
                            onClick = onBuyBox,
                            enabled = profile.totalCoins >= 180,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                        ) {
                            Icon(Icons.Rounded.Storefront, contentDescription = null, tint = MetroAmber, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(5.dp))
                            Text("+1 Box • 180¢", style = MaterialTheme.typography.labelLarge, color = CrispWhite)
                        }
                        OutlinedButton(
                            onClick = onBuyKeyPack,
                            enabled = profile.totalCoins >= 220,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                        ) {
                            Icon(Icons.Rounded.VpnKey, contentDescription = null, tint = PowerCyan, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(5.dp))
                            Text("+2 Keys • 220¢", style = MaterialTheme.typography.labelLarge, color = CrispWhite)
                        }
                    }
                }
            }

            Spacer(Modifier.height(16.dp))

            // Possible Rewards Breakdown
            Surface(
                color = SlateSurface,
                shape = RoundedCornerShape(20.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, SlateBorder, RoundedCornerShape(20.dp))
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text("POSSIBLE REWARDS", style = MaterialTheme.typography.labelLarge, color = CoinGold)
                    RewardOddsRow("Coins & Jackpot Coin Bags", "46%", CoinGold)
                    RewardOddsRow("Hoverboard Shields (2–5×)", "18%", PowerCyan)
                    RewardOddsRow("Star Keys (2–3×)", "14%", MetroAmber)
                    RewardOddsRow("Mega Headstarts (1–2×)", "12%", MetroOrange)
                    RewardOddsRow("Permanent Power-Up +1 LVL", "10%", MetroEmerald)
                }
            }
            Spacer(Modifier.height(16.dp))
        }
    }
}

@Composable
private fun InventoryTile(
    label: String,
    value: String,
    accent: Color,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    modifier: Modifier = Modifier
) {
    Surface(
        color = SlateSurfaceElevated,
        shape = RoundedCornerShape(16.dp),
        modifier = modifier.border(1.dp, accent.copy(alpha = 0.45f), RoundedCornerShape(16.dp))
    ) {
        Column(
            modifier = Modifier.padding(vertical = 12.dp, horizontal = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(3.dp)
        ) {
            Icon(icon, contentDescription = label, tint = accent, modifier = Modifier.size(20.dp))
            Text(value, style = MaterialTheme.typography.headlineSmall, color = CrispWhite)
            Text(label, style = MaterialTheme.typography.labelSmall, color = MutedSilver, maxLines = 1)
        }
    }
}

@Composable
private fun RewardOddsRow(label: String, odds: String, accent: Color) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Box(
                modifier = Modifier
                    .size(10.dp)
                    .clip(CircleShape)
                    .background(accent)
            )
            Text(label, style = MaterialTheme.typography.bodyMedium, color = CrispWhite)
        }
        Text(odds, style = MaterialTheme.typography.labelLarge, color = accent)
    }
}

/**
 * Reusable celebration modal rendered whenever a Mystery Box is opened
 * (either from the Mystery Boxes hub or directly on the Game Over screen).
 */
@Composable
fun BoxRewardDialog(
    reward: BoxReward,
    onDismiss: () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(SlateInk.copy(alpha = 0.80f))
            .padding(24.dp),
        contentAlignment = Alignment.Center
    ) {
        Surface(
            color = SlateSurface,
            shape = RoundedCornerShape(28.dp),
            modifier = Modifier
                .widthIn(max = 360.dp)
                .fillMaxWidth()
                .border(2.5.dp, CoinGold, RoundedCornerShape(28.dp))
        ) {
            Column(
                modifier = Modifier.padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Surface(color = CoinGold, shape = RoundedCornerShape(50)) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 5.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = SlateInk, modifier = Modifier.size(16.dp))
                        Text("BOX UNLOCKED!", style = MaterialTheme.typography.labelLarge, color = SlateInk)
                    }
                }

                when (reward.kind) {
                    RewardKind.COINS, RewardKind.COIN_BAG -> RefDrawableImage(
                        resName = "ic_ref_coin_bag",
                        contentDescription = reward.title,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .size(116.dp)
                            .clip(RoundedCornerShape(20.dp))
                            .border(2.dp, CoinGold, RoundedCornerShape(20.dp))
                    )
                    RewardKind.KEYS -> RefDrawableImage(
                        resName = "ic_ref_star_key",
                        contentDescription = reward.title,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .size(116.dp)
                            .clip(RoundedCornerShape(20.dp))
                            .border(2.dp, PowerCyan, RoundedCornerShape(20.dp))
                    )
                    RewardKind.HEADSTART -> RefDrawableImage(
                        resName = "ic_ref_headstart",
                        contentDescription = reward.title,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .size(116.dp)
                            .clip(RoundedCornerShape(20.dp))
                            .border(2.dp, MetroOrange, RoundedCornerShape(20.dp))
                    )
                    RewardKind.HOVERBOARDS -> RefDrawableImage(
                        resName = "ic_ref_board_stripe",
                        contentDescription = reward.title,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .size(116.dp)
                            .clip(RoundedCornerShape(20.dp))
                            .border(2.dp, PowerCyan, RoundedCornerShape(20.dp))
                    )
                    RewardKind.MYSTERY_BOX -> RefDrawableImage(
                        resName = "ic_ref_mystery_box",
                        contentDescription = reward.title,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .size(116.dp)
                            .clip(RoundedCornerShape(20.dp))
                            .border(2.dp, MetroAmber, RoundedCornerShape(20.dp))
                    )
                    RewardKind.POWER_UPGRADE -> Box(
                        modifier = Modifier
                            .size(104.dp)
                            .clip(CircleShape)
                            .background(MetroEmerald.copy(alpha = 0.22f))
                            .border(3.dp, MetroEmerald, CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = when (reward.upgradeKind) {
                                com.example.data.PowerUpKind.JETPACK -> Icons.Rounded.RocketLaunch
                                com.example.data.PowerUpKind.COIN_MAGNET -> Icons.Rounded.Bolt
                                else -> Icons.Rounded.Skateboarding
                            },
                            contentDescription = reward.title,
                            tint = MetroEmerald,
                            modifier = Modifier.size(52.dp)
                        )
                    }
                }

                Text(reward.title, style = MaterialTheme.typography.headlineMedium, color = CrispWhite, textAlign = TextAlign.Center)
                Text(reward.subtitle, style = MaterialTheme.typography.bodyMedium, color = MutedSilver, textAlign = TextAlign.Center)

                Spacer(Modifier.height(4.dp))

                Button(
                    onClick = onDismiss,
                    colors = ButtonDefaults.buttonColors(containerColor = MetroEmerald),
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                        .testTag("dismiss_box_reward_button")
                ) {
                    Text("COLLECT", style = MaterialTheme.typography.titleMedium, color = CrispWhite)
                }
            }
        }
    }
}
