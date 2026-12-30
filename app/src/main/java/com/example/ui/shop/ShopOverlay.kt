package com.example.ui.shop

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.DirectionsRun
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.MonetizationOn
import androidx.compose.material.icons.rounded.RocketLaunch
import androidx.compose.material.icons.rounded.Skateboarding
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.VpnKey
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.CatSkin
import com.example.data.GameCatalog
import com.example.data.GameProfile
import com.example.data.HoverboardStyle
import com.example.data.PowerUpKind
import com.example.ui.common.RefDrawableImage
import com.example.ui.theme.CoinGold
import com.example.ui.theme.CrispWhite
import com.example.ui.theme.DangerRed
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
fun ShopOverlay(
    profile: GameProfile,
    onBuyHoverboardPack: () -> Unit,
    onBuyMysteryBox: () -> Unit,
    onBuyKeyPack: () -> Unit,
    onBuyHeadstartPack: () -> Unit,
    onSelectOrBuySkin: (CatSkin) -> Unit,
    onSelectOrBuyBoard: (HoverboardStyle) -> Unit,
    onUpgradePowerUp: (PowerUpKind) -> Unit,
    onClose: () -> Unit
) {
    BackHandler { onClose() }
    var selectedTab by remember { mutableIntStateOf(0) }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(SlateInk.copy(alpha = 0.88f))
            .windowInsetsPadding(WindowInsets.safeDrawing),
        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 580.dp)
                .fillMaxSize()
                .padding(horizontal = 16.dp, vertical = 12.dp)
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
                        .testTag("shop_back_button")
                ) {
                    Icon(
                        Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = stringResource(R.string.action_back),
                        tint = CrispWhite
                    )
                }

                Text(
                    text = stringResource(R.string.label_shop_title),
                    style = MaterialTheme.typography.headlineMedium,
                    color = CrispWhite
                )

                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Surface(
                        color = HudPillBackground,
                        shape = RoundedCornerShape(50),
                        modifier = Modifier.border(1.dp, PowerCyan.copy(alpha = 0.5f), RoundedCornerShape(50))
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(Icons.Rounded.VpnKey, contentDescription = "Keys", tint = PowerCyan, modifier = Modifier.size(16.dp))
                            Text("${profile.keys}", style = MaterialTheme.typography.labelLarge, color = CrispWhite)
                        }
                    }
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
            }

            Spacer(Modifier.height(12.dp))

            TabRow(
                selectedTabIndex = selectedTab,
                containerColor = SlateSurface,
                contentColor = CoinGold,
                modifier = Modifier.clip(RoundedCornerShape(14.dp))
            ) {
                Tab(
                    selected = selectedTab == 0,
                    onClick = { selectedTab = 0 },
                    text = { Text("Items", style = MaterialTheme.typography.labelMedium) },
                    modifier = Modifier.testTag("shop_tab_items")
                )
                Tab(
                    selected = selectedTab == 1,
                    onClick = { selectedTab = 1 },
                    text = { Text("Chars", style = MaterialTheme.typography.labelMedium) },
                    modifier = Modifier.testTag("shop_tab_chars")
                )
                Tab(
                    selected = selectedTab == 2,
                    onClick = { selectedTab = 2 },
                    text = { Text(stringResource(R.string.tab_boards), style = MaterialTheme.typography.labelMedium) },
                    modifier = Modifier.testTag("shop_tab_boards")
                )
                Tab(
                    selected = selectedTab == 3,
                    onClick = { selectedTab = 3 },
                    text = { Text(stringResource(R.string.tab_upgrades), style = MaterialTheme.typography.labelMedium) },
                    modifier = Modifier.testTag("shop_tab_upgrades")
                )
            }

            Spacer(Modifier.height(12.dp))

            when (selectedTab) {
                0 -> ItemsTab(
                    profile = profile,
                    onBuyMysteryBox = onBuyMysteryBox,
                    onBuyKeyPack = onBuyKeyPack,
                    onBuyHeadstartPack = onBuyHeadstartPack,
                    onBuyHoverboardPack = onBuyHoverboardPack
                )

                1 -> CharactersTab(
                    profile = profile,
                    onSelectOrBuySkin = onSelectOrBuySkin
                )

                2 -> BoardsTab(
                    profile = profile,
                    onBuyHoverboardPack = onBuyHoverboardPack,
                    onSelectOrBuyBoard = onSelectOrBuyBoard
                )

                else -> UpgradesTab(
                    profile = profile,
                    onUpgradePowerUp = onUpgradePowerUp
                )
            }
        }
    }
}

@Composable
private fun ItemsTab(
    profile: GameProfile,
    onBuyMysteryBox: () -> Unit,
    onBuyKeyPack: () -> Unit,
    onBuyHeadstartPack: () -> Unit,
    onBuyHoverboardPack: () -> Unit
) {
    LazyColumn(
        contentPadding = PaddingValues(bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            StoreItemCard(
                title = "Mystery Box",
                subtitle = "Owned: ${profile.mysteryBoxes} • Open with 1 Key for loot",
                price = 180,
                accent = MetroAmber,
                drawableName = "ic_ref_mystery_box",
                canAfford = profile.totalCoins >= 180,
                testTag = "buy_mystery_box_button",
                onBuy = onBuyMysteryBox
            )
        }
        item {
            StoreItemCard(
                title = "Star Key Pack (×2)",
                subtitle = "Owned: ${profile.keys} • Unlock boxes or revive runs",
                price = 220,
                accent = PowerCyan,
                drawableName = "ic_ref_star_key",
                canAfford = profile.totalCoins >= 220,
                testTag = "buy_key_pack_button",
                onBuy = onBuyKeyPack
            )
        }
        item {
            StoreItemCard(
                title = "Mega Headstart",
                subtitle = "Owned: ${profile.megaHeadstarts} • Rocket sky blast at start",
                price = 140,
                accent = MetroOrange,
                drawableName = "ic_ref_headstart",
                canAfford = profile.totalCoins >= 140,
                testTag = "buy_headstart_button",
                onBuy = onBuyHeadstartPack
            )
        }
        item {
            StoreItemCard(
                title = stringResource(R.string.label_hoverboard_pack),
                subtitle = "Owned: ${profile.hoverboards} • ${stringResource(R.string.label_hoverboard_pack_desc)}",
                price = 60,
                accent = PowerCyan,
                drawableName = "ic_ref_board_stripe",
                canAfford = profile.totalCoins >= 60,
                testTag = "buy_hoverboard_button",
                onBuy = onBuyHoverboardPack
            )
        }
    }
}

@Composable
private fun StoreItemCard(
    title: String,
    subtitle: String,
    price: Int,
    accent: Color,
    drawableName: String,
    canAfford: Boolean,
    testTag: String,
    onBuy: () -> Unit
) {
    Surface(
        color = SlateSurfaceElevated,
        shape = RoundedCornerShape(18.dp),
        modifier = Modifier
            .fillMaxWidth()
            .border(1.5.dp, accent.copy(alpha = 0.55f), RoundedCornerShape(18.dp))
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            RefDrawableImage(
                resName = drawableName,
                contentDescription = title,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .size(58.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .border(1.5.dp, accent.copy(alpha = 0.7f), RoundedCornerShape(14.dp))
            )
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Text(title, style = MaterialTheme.typography.titleMedium, color = CrispWhite)
                Text(subtitle, style = MaterialTheme.typography.labelSmall, color = MutedSilver)
            }
            Button(
                onClick = onBuy,
                enabled = canAfford,
                colors = ButtonDefaults.buttonColors(containerColor = MetroOrange),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .height(48.dp)
                    .testTag(testTag)
            ) {
                Text("$price ¢", style = MaterialTheme.typography.labelLarge, color = CrispWhite)
            }
        }
    }
}

@Composable
private fun CharactersTab(
    profile: GameProfile,
    onSelectOrBuySkin: (CatSkin) -> Unit
) {
    LazyColumn(
        contentPadding = PaddingValues(bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        items(GameCatalog.skins) { skin ->
            val unlocked = skin.id in profile.unlockedSkinIds
            val selected = skin.id == profile.selectedSkinId
            val displayFur = if (skin.isCustom) profile.customConfig.furColor else skin.furColor
            val displayOutfit = if (skin.isCustom) profile.customConfig.outfitColor else skin.outfitColor

            Surface(
                color = SlateSurface,
                shape = RoundedCornerShape(18.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .border(
                        width = if (selected) 2.dp else 1.dp,
                        color = if (selected) PowerCyan else SlateBorder,
                        shape = RoundedCornerShape(18.dp)
                    )
            ) {
                Row(
                    modifier = Modifier.padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(56.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(Color(displayFur))
                            .border(2.dp, Color(displayOutfit), RoundedCornerShape(14.dp)),
                        contentAlignment = Alignment.Center
                    ) {
                        if (skin.previewDrawable != null) {
                            RefDrawableImage(
                                resName = skin.previewDrawable,
                                contentDescription = skin.name,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize()
                            )
                        }
                        if (!unlocked) {
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .background(SlateInk.copy(alpha = 0.48f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(Icons.Rounded.Lock, contentDescription = null, tint = CrispWhite, modifier = Modifier.size(20.dp))
                            }
                        } else if (selected && skin.previewDrawable == null) {
                            Icon(Icons.Rounded.Check, contentDescription = null, tint = CrispWhite, modifier = Modifier.size(24.dp))
                        }
                    }

                    Column(modifier = Modifier.weight(1f)) {
                        Text(skin.name, style = MaterialTheme.typography.titleMedium, color = CrispWhite)
                        Text(skin.tagline, style = MaterialTheme.typography.labelSmall, color = MutedSilver)
                    }

                    Button(
                        onClick = { onSelectOrBuySkin(skin) },
                        enabled = unlocked || profile.totalCoins >= skin.price,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = when {
                                selected -> MetroEmerald
                                unlocked -> PowerCyan
                                else -> MetroOrange
                            }
                        ),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.height(48.dp)
                    ) {
                        Text(
                            text = when {
                                selected -> stringResource(R.string.action_equipped)
                                unlocked -> stringResource(R.string.action_select)
                                else -> "${skin.price} ¢"
                            },
                            style = MaterialTheme.typography.labelLarge,
                            color = if (!selected && unlocked) SlateInk else CrispWhite
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun BoardsTab(
    profile: GameProfile,
    onBuyHoverboardPack: () -> Unit,
    onSelectOrBuyBoard: (HoverboardStyle) -> Unit
) {
    LazyColumn(
        contentPadding = PaddingValues(bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Surface(
                color = SlateSurfaceElevated,
                shape = RoundedCornerShape(18.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.5.dp, PowerCyan.copy(alpha = 0.6f), RoundedCornerShape(18.dp))
            ) {
                Row(
                    modifier = Modifier.padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(52.dp)
                            .background(PowerCyan.copy(alpha = 0.18f), RoundedCornerShape(14.dp)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Rounded.Skateboarding, contentDescription = null, tint = PowerCyan, modifier = Modifier.size(28.dp))
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(stringResource(R.string.label_hoverboard_pack), style = MaterialTheme.typography.titleMedium, color = CrispWhite)
                        Text(
                            text = "Owned: ${profile.hoverboards} • ${stringResource(R.string.label_hoverboard_pack_desc)}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MutedSilver
                        )
                    }
                    Button(
                        onClick = onBuyHoverboardPack,
                        enabled = profile.totalCoins >= 60,
                        colors = ButtonDefaults.buttonColors(containerColor = MetroOrange),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.height(48.dp)
                    ) {
                        Text("60 ¢", style = MaterialTheme.typography.labelLarge, color = CrispWhite)
                    }
                }
            }
        }

        items(GameCatalog.hoverboards) { board ->
            val unlocked = board.id in profile.unlockedBoardIds
            val selected = board.id == profile.selectedBoardId
            Surface(
                color = SlateSurface,
                shape = RoundedCornerShape(18.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .border(
                        width = if (selected) 2.dp else 1.dp,
                        color = if (selected) PowerCyan else SlateBorder,
                        shape = RoundedCornerShape(18.dp)
                    )
            ) {
                Row(
                    modifier = Modifier.padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    if (board.previewDrawable != null) {
                        RefDrawableImage(
                            resName = board.previewDrawable,
                            contentDescription = board.name,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .size(width = 58.dp, height = 40.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .border(2.dp, Color(board.trimColor), RoundedCornerShape(10.dp))
                        )
                    } else {
                        Box(
                            modifier = Modifier
                                .size(width = 58.dp, height = 36.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(Color(board.deckColor))
                                .border(3.dp, Color(board.trimColor), RoundedCornerShape(10.dp))
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(board.name, style = MaterialTheme.typography.titleMedium, color = CrispWhite)
                        Text(board.tagline, style = MaterialTheme.typography.labelSmall, color = MutedSilver)
                    }
                    Button(
                        onClick = { onSelectOrBuyBoard(board) },
                        enabled = unlocked || profile.totalCoins >= board.price,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = when {
                                selected -> MetroEmerald
                                unlocked -> PowerCyan
                                else -> MetroOrange
                            }
                        ),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.height(48.dp)
                    ) {
                        Text(
                            text = when {
                                selected -> stringResource(R.string.action_equipped)
                                unlocked -> stringResource(R.string.action_select)
                                else -> "${board.price} ¢"
                            },
                            style = MaterialTheme.typography.labelLarge,
                            color = if (!selected && unlocked) SlateInk else CrispWhite
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun UpgradesTab(
    profile: GameProfile,
    onUpgradePowerUp: (PowerUpKind) -> Unit
) {
    val magnetTitle = stringResource(R.string.label_magnet)
    val jetpackTitle = stringResource(R.string.label_jetpack)
    val sneakersTitle = stringResource(R.string.label_sneakers)
    val multiplierTitle = stringResource(R.string.label_multiplier)
    val itemsList = listOf(
        Triple(PowerUpKind.COIN_MAGNET, magnetTitle, Icons.Rounded.Bolt),
        Triple(PowerUpKind.JETPACK, jetpackTitle, Icons.Rounded.RocketLaunch),
        Triple(PowerUpKind.SUPER_SNEAKERS, sneakersTitle, Icons.Rounded.DirectionsRun),
        Triple(PowerUpKind.MULTIPLIER, multiplierTitle, Icons.Rounded.Star),
    )
    LazyColumn(
        contentPadding = PaddingValues(bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        items(itemsList) { (kind, title, icon) ->
            val lvl = profile.upgrades.levelFor(kind)
            val cost = profile.upgrades.costForNext(kind)
            val accent = when (kind) {
                PowerUpKind.COIN_MAGNET -> DangerRed
                PowerUpKind.JETPACK -> PowerCyan
                PowerUpKind.SUPER_SNEAKERS -> MetroEmerald
                PowerUpKind.MULTIPLIER -> CoinGold
            }
            UpgradeCard(
                title = title,
                subtitle = "Duration: ${String.format("%.1f", profile.upgrades.durationFor(kind))}s",
                level = lvl,
                cost = cost,
                accent = accent,
                icon = icon,
                canAfford = profile.totalCoins >= cost,
                onUpgrade = { onUpgradePowerUp(kind) }
            )
        }
    }
}

@Composable
private fun UpgradeCard(
    title: String,
    subtitle: String,
    level: Int,
    cost: Int,
    accent: Color,
    icon: ImageVector,
    canAfford: Boolean,
    onUpgrade: () -> Unit
) {
    Surface(
        color = SlateSurface,
        shape = RoundedCornerShape(18.dp),
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, SlateBorder, RoundedCornerShape(18.dp))
    ) {
        Row(
            modifier = Modifier.padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .background(accent.copy(alpha = 0.18f), RoundedCornerShape(12.dp)),
                contentAlignment = Alignment.Center
            ) {
                Icon(icon, contentDescription = title, tint = accent, modifier = Modifier.size(26.dp))
            }
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(title, style = MaterialTheme.typography.titleMedium, color = CrispWhite)
                Text(subtitle, style = MaterialTheme.typography.labelSmall, color = MutedSilver)
                Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                    for (tier in 1..5) {
                        Box(
                            modifier = Modifier
                                .height(7.dp)
                                .width(22.dp)
                                .clip(RoundedCornerShape(50))
                                .background(if (tier <= level) accent else CrispWhite.copy(alpha = 0.16f))
                        )
                    }
                }
            }
            Button(
                onClick = onUpgrade,
                enabled = level < 5 && canAfford,
                colors = ButtonDefaults.buttonColors(containerColor = if (level >= 5) MetroEmerald else MetroOrange),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.height(48.dp)
            ) {
                Text(
                    text = if (level >= 5) stringResource(R.string.action_max) else "$cost ¢",
                    style = MaterialTheme.typography.labelLarge,
                    color = CrispWhite
                )
            }
        }
    }
}
