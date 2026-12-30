package com.example.ui.gameover

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.DirectionsSubway
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Inventory2
import androidx.compose.material.icons.rounded.MonetizationOn
import androidx.compose.material.icons.rounded.Replay
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Straighten
import androidx.compose.material.icons.rounded.VpnKey
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.GameHudSnapshot
import com.example.ui.theme.CoinGold
import com.example.ui.theme.CrispWhite
import com.example.ui.theme.DangerRed
import com.example.ui.theme.MetroAmber
import com.example.ui.theme.MetroEmerald
import com.example.ui.theme.MetroOrange
import com.example.ui.theme.MutedSilver
import com.example.ui.theme.PowerCyan
import com.example.ui.theme.SlateInk
import com.example.ui.theme.SlateSurface
import com.example.ui.theme.SlateSurfaceElevated

@Composable
fun GameOverOverlay(
    hud: GameHudSnapshot,
    totalCoins: Int,
    totalBoxes: Int,
    totalKeys: Int,
    bestScore: Long,
    onOpenMysteryBox: () -> Unit,
    onRevive: () -> Unit,
    onPlayAgain: () -> Unit,
    onHome: () -> Unit
) {
    BackHandler { onHome() }

    val canReviveWithKey = totalKeys >= 1
    val canAffordRevive = hud.canRevive && (canReviveWithKey || totalCoins >= 50)
    val canOpenBox = totalBoxes >= 1 && totalKeys >= 1

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(SlateInk.copy(alpha = 0.72f))
            .padding(20.dp),
        contentAlignment = Alignment.Center
    ) {
        Surface(
            color = SlateSurface,
            shape = RoundedCornerShape(28.dp),
            modifier = Modifier
                .widthIn(max = 400.dp)
                .fillMaxWidth()
                .border(1.5.dp, DangerRed.copy(alpha = 0.55f), RoundedCornerShape(28.dp))
        ) {
            Column(
                modifier = Modifier
                    .verticalScroll(rememberScrollState())
                    .padding(22.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                if (hud.isNewBest) {
                    Surface(
                        color = CoinGold,
                        shape = RoundedCornerShape(50),
                        modifier = Modifier.padding(bottom = 8.dp)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Icon(Icons.Rounded.EmojiEvents, contentDescription = null, tint = SlateInk, modifier = Modifier.size(16.dp))
                            Text(stringResource(R.string.label_new_best), style = MaterialTheme.typography.labelLarge, color = SlateInk)
                        }
                    }
                }

                Text(
                    text = stringResource(
                        if (hud.deathReason == "CRASHED") R.string.label_crashed else R.string.label_caught
                    ),
                    style = MaterialTheme.typography.displayMedium,
                    color = DangerRed
                )

                Spacer(Modifier.height(10.dp))

                Text(
                    text = stringResource(R.string.label_score),
                    style = MaterialTheme.typography.labelMedium,
                    color = MutedSilver
                )
                Text(
                    text = "${hud.score}",
                    style = MaterialTheme.typography.displayLarge,
                    color = CrispWhite
                )
                Text(
                    text = "${stringResource(R.string.label_best)}: ${maxOf(bestScore, hud.score)}",
                    style = MaterialTheme.typography.bodyMedium,
                    color = CoinGold
                )

                Spacer(Modifier.height(14.dp))

                // Run Stats Row
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    StatTile(
                        icon = Icons.Rounded.MonetizationOn,
                        label = stringResource(R.string.label_coins),
                        value = "+${hud.runCoins}",
                        accent = CoinGold,
                        modifier = Modifier.weight(1f)
                    )
                    StatTile(
                        icon = Icons.Rounded.Straighten,
                        label = stringResource(R.string.label_distance),
                        value = "${hud.distanceMeters}m",
                        accent = PowerCyan,
                        modifier = Modifier.weight(1f)
                    )
                    StatTile(
                        icon = Icons.Rounded.DirectionsSubway,
                        label = stringResource(R.string.label_trains),
                        value = "${hud.trainsHopped}",
                        accent = MetroEmerald,
                        modifier = Modifier.weight(1f)
                    )
                }

                Spacer(Modifier.height(10.dp))

                // Mystery Boxes & Keys Row
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    StatTile(
                        icon = Icons.Rounded.Inventory2,
                        label = if (hud.runMysteryBoxes > 0) "Boxes (+${hud.runMysteryBoxes})" else "Boxes Owned",
                        value = "$totalBoxes",
                        accent = MetroAmber,
                        modifier = Modifier.weight(1f)
                    )
                    StatTile(
                        icon = Icons.Rounded.VpnKey,
                        label = if (hud.runKeys > 0) "Keys (+${hud.runKeys})" else "Keys Owned",
                        value = "$totalKeys",
                        accent = PowerCyan,
                        modifier = Modifier.weight(1f)
                    )
                }

                if (totalBoxes > 0) {
                    Spacer(Modifier.height(12.dp))
                    Button(
                        onClick = onOpenMysteryBox,
                        enabled = canOpenBox,
                        colors = ButtonDefaults.buttonColors(containerColor = MetroAmber),
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp)
                            .testTag("gameover_open_box_button")
                    ) {
                        Icon(Icons.Rounded.Inventory2, contentDescription = null, tint = SlateInk)
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = if (canOpenBox) "OPEN MYSTERY BOX (1 KEY)" else "NEED 1 KEY TO OPEN BOX",
                            style = MaterialTheme.typography.labelLarge,
                            color = SlateInk
                        )
                    }
                }

                if (hud.canRevive) {
                    Spacer(Modifier.height(10.dp))
                    Button(
                        onClick = onRevive,
                        enabled = canAffordRevive,
                        colors = ButtonDefaults.buttonColors(containerColor = MetroEmerald),
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp)
                            .testTag("revive_button")
                    ) {
                        Icon(Icons.Rounded.Shield, contentDescription = null, tint = CrispWhite)
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = if (canReviveWithKey) "SAVE ME • 1 KEY" else "${stringResource(R.string.action_save_me)} • ${stringResource(R.string.label_revive_cost)}",
                            style = MaterialTheme.typography.labelLarge,
                            color = CrispWhite
                        )
                    }
                }

                Spacer(Modifier.height(12.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedButton(
                        onClick = onHome,
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(52.dp)
                            .testTag("gameover_home_button")
                    ) {
                        Icon(Icons.Rounded.Home, contentDescription = null, tint = CrispWhite)
                        Spacer(Modifier.width(6.dp))
                        Text(stringResource(R.string.action_home), style = MaterialTheme.typography.labelLarge, color = CrispWhite)
                    }

                    Button(
                        onClick = onPlayAgain,
                        colors = ButtonDefaults.buttonColors(containerColor = MetroOrange),
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier
                            .weight(1.4f)
                            .height(52.dp)
                            .testTag("play_again_button")
                    ) {
                        Icon(Icons.Rounded.Replay, contentDescription = null, tint = CrispWhite)
                        Spacer(Modifier.width(6.dp))
                        Text(stringResource(R.string.action_play_again), style = MaterialTheme.typography.labelLarge, color = CrispWhite)
                    }
                }
            }
        }
    }
}

@Composable
private fun StatTile(
    icon: ImageVector,
    label: String,
    value: String,
    accent: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        color = SlateSurfaceElevated,
        shape = RoundedCornerShape(14.dp),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(vertical = 10.dp, horizontal = 6.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(3.dp)
        ) {
            Icon(icon, contentDescription = label, tint = accent, modifier = Modifier.size(18.dp))
            Text(value, style = MaterialTheme.typography.titleLarge, color = CrispWhite)
            Text(label, style = MaterialTheme.typography.labelSmall, color = MutedSilver, maxLines = 1)
        }
    }
}
