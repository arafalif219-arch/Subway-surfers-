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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.MonetizationOn
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Skateboarding
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.GameCatalog
import com.example.data.GameProfile
import com.example.data.HoverboardStyle
import com.example.ui.common.RefDrawableImage
import com.example.ui.theme.CoinGold
import com.example.ui.theme.CrispWhite
import com.example.ui.theme.HudPillBackground
import com.example.ui.theme.MetroEmerald
import com.example.ui.theme.MetroOrange
import com.example.ui.theme.MutedSilver
import com.example.ui.theme.PowerCyan
import com.example.ui.theme.SlateBorder
import com.example.ui.theme.SlateInk
import com.example.ui.theme.SlateSurface
import com.example.ui.theme.SlateSurfaceElevated

@Composable
fun HoverboardsOverlay(
    profile: GameProfile,
    onBuyHoverboardPack: () -> Unit,
    onSelectOrBuyBoard: (HoverboardStyle) -> Unit,
    onClose: () -> Unit
) {
    BackHandler { onClose() }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(SlateInk.copy(alpha = 0.88f))
            .windowInsetsPadding(WindowInsets.safeDrawing),
        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 560.dp)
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
                        .testTag("boards_back_button")
                ) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = stringResource(R.string.action_back), tint = CrispWhite)
                }

                Text("HOVERBOARDS", style = MaterialTheme.typography.headlineMedium, color = CrispWhite)

                Surface(
                    color = HudPillBackground,
                    shape = RoundedCornerShape(50),
                    modifier = Modifier.border(1.dp, CoinGold.copy(alpha = 0.5f), RoundedCornerShape(50))
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Icon(Icons.Rounded.MonetizationOn, contentDescription = null, tint = CoinGold, modifier = Modifier.size(18.dp))
                        Text("${profile.totalCoins}", style = MaterialTheme.typography.labelLarge, color = CrispWhite)
                    }
                }
            }

            Spacer(Modifier.height(14.dp))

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
                            .border(1.5.dp, PowerCyan.copy(alpha = 0.65f), RoundedCornerShape(18.dp))
                    ) {
                        Row(
                            modifier = Modifier.padding(16.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(54.dp)
                                    .background(PowerCyan.copy(alpha = 0.18f), RoundedCornerShape(14.dp)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(Icons.Rounded.Shield, contentDescription = null, tint = PowerCyan, modifier = Modifier.size(28.dp))
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text("Board Shield Pack (+1)", style = MaterialTheme.typography.titleMedium, color = CrispWhite)
                                Text(
                                    text = "Owned: ${profile.hoverboards} • 26s duration • Blocks 1 crash",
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
                                        .size(width = 62.dp, height = 44.dp)
                                        .clip(RoundedCornerShape(10.dp))
                                        .border(2.dp, Color(board.trimColor), RoundedCornerShape(10.dp))
                                )
                            } else {
                                Box(
                                    modifier = Modifier
                                        .size(width = 62.dp, height = 38.dp)
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(Color(board.deckColor))
                                        .border(3.dp, Color(board.trimColor), RoundedCornerShape(10.dp)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(Icons.Rounded.Skateboarding, contentDescription = null, tint = CrispWhite, modifier = Modifier.size(18.dp))
                                }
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
    }
}
