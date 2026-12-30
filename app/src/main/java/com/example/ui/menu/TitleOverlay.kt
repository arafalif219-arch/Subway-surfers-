package com.example.ui.menu

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Assignment
import androidx.compose.material.icons.rounded.CardGiftcard
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.Face
import androidx.compose.material.icons.rounded.Inventory2
import androidx.compose.material.icons.rounded.MonetizationOn
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Skateboarding
import androidx.compose.material.icons.rounded.Storefront
import androidx.compose.material.icons.rounded.VpnKey
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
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
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.GameProfile
import com.example.data.ProgressionCatalog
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
fun TitleOverlay(
    profile: GameProfile,
    dailyReady: Boolean,
    claimableMissionsCount: Int,
    onPlay: () -> Unit,
    onOpenCharacters: () -> Unit,
    onOpenHoverboards: () -> Unit,
    onOpenShop: () -> Unit,
    onOpenMysteryBoxes: () -> Unit,
    onOpenMissions: () -> Unit,
    onOpenSettings: () -> Unit
) {
    val (xpInLvl, xpNeeded) = ProgressionCatalog.xpIntoCurrentLevel(profile.playerXp)
    val xpProgress = (xpInLvl.toFloat() / xpNeeded.coerceAtLeast(1L).toFloat()).coerceIn(0f, 1f)

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        SlateInk.copy(alpha = 0.28f),
                        Color.Transparent,
                        Color.Transparent,
                        SlateInk.copy(alpha = 0.62f)
                    )
                )
            )
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .padding(horizontal = 16.dp, vertical = 12.dp)
    ) {
        // === Top Bar: Coins, Keys, Best Score + Settings & Daily Gift ===
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .align(Alignment.TopCenter),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    CurrencyPill(
                        value = "${profile.totalCoins}",
                        accent = CoinGold,
                        icon = Icons.Rounded.MonetizationOn,
                        contentDesc = stringResource(R.string.label_coins)
                    )
                    CurrencyPill(
                        value = "${profile.keys}",
                        accent = PowerCyan,
                        icon = Icons.Rounded.VpnKey,
                        contentDesc = "Keys"
                    )
                    CurrencyPill(
                        value = "${profile.bestScore}",
                        accent = MetroAmber,
                        icon = Icons.Rounded.EmojiEvents,
                        contentDesc = stringResource(R.string.label_best)
                    )
                }

                IconButton(
                    onClick = onOpenSettings,
                    modifier = Modifier
                        .background(HudPillBackground, CircleShape)
                        .border(1.dp, CrispWhite.copy(alpha = 0.25f), CircleShape)
                        .testTag("settings_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Settings,
                        contentDescription = "Settings",
                        tint = CrispWhite,
                        modifier = Modifier.size(22.dp)
                    )
                }
            }

            // Player Level & XP Bar + Daily Reward Pill
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    color = HudPillBackground,
                    shape = RoundedCornerShape(50),
                    modifier = Modifier
                        .border(1.dp, MetroEmerald.copy(alpha = 0.55f), RoundedCornerShape(50))
                        .clickable { onOpenMissions() }
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = "LV ${profile.playerLevel}",
                            style = MaterialTheme.typography.labelLarge,
                            color = MetroEmerald
                        )
                        LinearProgressIndicator(
                            progress = { xpProgress },
                            color = MetroEmerald,
                            trackColor = CrispWhite.copy(alpha = 0.2f),
                            modifier = Modifier
                                .width(64.dp)
                                .height(6.dp)
                                .clip(RoundedCornerShape(50))
                        )
                    }
                }

                Surface(
                    onClick = onOpenMissions,
                    color = if (dailyReady) MetroOrange else HudPillBackground,
                    shape = RoundedCornerShape(50),
                    modifier = Modifier
                        .border(
                            1.dp,
                            if (dailyReady) CoinGold else CrispWhite.copy(alpha = 0.25f),
                            RoundedCornerShape(50)
                        )
                        .testTag("daily_reward_pill")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.CardGiftcard,
                            contentDescription = "Daily Reward",
                            tint = if (dailyReady) CrispWhite else CoinGold,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = if (dailyReady) "DAILY GIFT!" else "MISSIONS",
                            style = MaterialTheme.typography.labelSmall,
                            color = CrispWhite
                        )
                    }
                }
            }
        }

        // === Floating Bold Emblem ===
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier
                .align(Alignment.TopCenter)
                .padding(top = 104.dp)
        ) {
            Text(
                text = stringResource(R.string.title_subway),
                style = MaterialTheme.typography.displayLarge.copy(
                    fontSize = 46.sp,
                    letterSpacing = 4.sp,
                    shadow = androidx.compose.ui.graphics.Shadow(
                        color = SlateInk.copy(alpha = 0.85f),
                        offset = androidx.compose.ui.geometry.Offset(0f, 6f),
                        blurRadius = 10f
                    )
                ),
                color = CoinGold
            )
            Surface(
                color = MetroOrange,
                shape = RoundedCornerShape(10.dp),
                shadowElevation = 8.dp
            ) {
                Text(
                    text = stringResource(R.string.title_cat_runner),
                    style = MaterialTheme.typography.headlineMedium.copy(
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 3.sp
                    ),
                    color = CrispWhite,
                    modifier = Modifier.padding(horizontal = 18.dp, vertical = 4.dp)
                )
            }
        }

        // === Floating Bottom Play + Complete Home Hub Bar ===
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .widthIn(max = 460.dp)
                .fillMaxWidth()
        ) {
            Button(
                onClick = onPlay,
                colors = ButtonDefaults.buttonColors(containerColor = MetroOrange),
                shape = RoundedCornerShape(22.dp),
                contentPadding = PaddingValues(vertical = 14.dp),
                elevation = ButtonDefaults.buttonElevation(defaultElevation = 10.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(62.dp)
                    .shadow(12.dp, RoundedCornerShape(22.dp))
                    .border(2.dp, CoinGold, RoundedCornerShape(22.dp))
                    .testTag("play_button")
            ) {
                Icon(Icons.Rounded.PlayArrow, contentDescription = null, tint = CrispWhite, modifier = Modifier.size(34.dp))
                Spacer(Modifier.width(8.dp))
                Text(
                    text = stringResource(R.string.action_play),
                    style = MaterialTheme.typography.headlineLarge.copy(letterSpacing = 2.sp),
                    color = CrispWhite
                )
            }

            // Mystery Box quick highlight card if player owns boxes!
            if (profile.mysteryBoxes > 0) {
                Surface(
                    onClick = onOpenMysteryBoxes,
                    color = HudPillBackground,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(1.5.dp, CoinGold.copy(alpha = 0.8f), RoundedCornerShape(16.dp))
                        .testTag("home_mystery_box_banner")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Image(
                            painter = painterResource(id = R.drawable.ic_ref_mystery_box),
                            contentDescription = "Mystery Box",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .size(38.dp)
                                .clip(RoundedCornerShape(10.dp))
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "${profile.mysteryBoxes} Mystery Box${if (profile.mysteryBoxes > 1) "es" else ""} Ready",
                                style = MaterialTheme.typography.labelLarge,
                                color = CoinGold
                            )
                            Text(
                                text = "Open with ${profile.keys} Star Key${if (profile.keys == 1) "" else "s"} available",
                                style = MaterialTheme.typography.labelSmall,
                                color = CrispWhite.copy(alpha = 0.82f)
                            )
                        }
                        Surface(color = CoinGold, shape = RoundedCornerShape(10.dp)) {
                            Text(
                                text = "OPEN",
                                style = MaterialTheme.typography.labelLarge,
                                color = SlateInk,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                            )
                        }
                    }
                }
            }

            // Complete Home Navigation Row: Store, Characters, Boards, Boxes, Missions
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                HomeNavTile(
                    label = "Store",
                    icon = Icons.Rounded.Storefront,
                    accent = CoinGold,
                    onClick = onOpenShop,
                    tag = "shop_button",
                    modifier = Modifier.weight(1f)
                )
                HomeNavTile(
                    label = "Chars",
                    icon = Icons.Rounded.Face,
                    accent = PowerCyan,
                    onClick = onOpenCharacters,
                    tag = "characters_button",
                    modifier = Modifier.weight(1f)
                )
                HomeNavTile(
                    label = "Boards",
                    icon = Icons.Rounded.Skateboarding,
                    accent = MetroOrange,
                    onClick = onOpenHoverboards,
                    tag = "boards_button",
                    modifier = Modifier.weight(1f)
                )
                HomeNavTile(
                    label = "Boxes",
                    icon = Icons.Rounded.Inventory2,
                    accent = MetroAmber,
                    badge = profile.mysteryBoxes.takeIf { it > 0 },
                    onClick = onOpenMysteryBoxes,
                    tag = "boxes_button",
                    modifier = Modifier.weight(1f)
                )
                HomeNavTile(
                    label = "Missions",
                    icon = Icons.Rounded.Assignment,
                    accent = MetroEmerald,
                    badge = claimableMissionsCount.takeIf { it > 0 } ?: if (dailyReady) 1 else null,
                    onClick = onOpenMissions,
                    tag = "missions_button",
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}

@Composable
private fun CurrencyPill(
    value: String,
    accent: Color,
    icon: ImageVector,
    contentDesc: String
) {
    Surface(
        color = HudPillBackground,
        shape = RoundedCornerShape(50),
        modifier = Modifier.border(1.dp, accent.copy(alpha = 0.45f), RoundedCornerShape(50))
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 9.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Icon(icon, contentDescription = contentDesc, tint = accent, modifier = Modifier.size(16.dp))
            Text(value, style = MaterialTheme.typography.labelLarge, color = CrispWhite)
        }
    }
}

@Composable
private fun HomeNavTile(
    label: String,
    icon: ImageVector,
    accent: Color,
    onClick: () -> Unit,
    tag: String,
    modifier: Modifier = Modifier,
    badge: Int? = null
) {
    Box(modifier = modifier) {
        Surface(
            onClick = onClick,
            color = HudPillBackground,
            shape = RoundedCornerShape(16.dp),
            modifier = Modifier
                .fillMaxWidth()
                .height(60.dp)
                .border(1.dp, accent.copy(alpha = 0.55f), RoundedCornerShape(16.dp))
                .testTag(tag)
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center,
                modifier = Modifier.padding(horizontal = 4.dp)
            ) {
                Icon(icon, contentDescription = label, tint = accent, modifier = Modifier.size(22.dp))
                Spacer(Modifier.height(2.dp))
                Text(label, style = MaterialTheme.typography.labelSmall, color = CrispWhite, maxLines = 1)
            }
        }
        if (badge != null && badge > 0) {
            Surface(
                color = DangerRed,
                shape = CircleShape,
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(top = 2.dp, end = 2.dp)
            ) {
                Text(
                    text = "$badge",
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                    color = CrispWhite,
                    modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp)
                )
            }
        }
    }
}
