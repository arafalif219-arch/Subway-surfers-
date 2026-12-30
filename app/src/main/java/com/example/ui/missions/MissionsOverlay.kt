package com.example.ui.missions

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
import androidx.compose.material.icons.rounded.CardGiftcard
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.GameProfile
import com.example.data.ProgressionCatalog
import com.example.data.RewardKind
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
fun MissionsOverlay(
    profile: GameProfile,
    dailyReady: Boolean,
    onClaimDaily: () -> Unit,
    onClaimMission: (String) -> Unit,
    onClaimAchievement: (String) -> Unit,
    onClose: () -> Unit
) {
    BackHandler { onClose() }
    var selectedTab by remember { mutableIntStateOf(if (dailyReady) 0 else 1) }

    val (xpInLvl, xpNeeded) = ProgressionCatalog.xpIntoCurrentLevel(profile.playerXp)
    val xpProgress = (xpInLvl.toFloat() / xpNeeded.coerceAtLeast(1L).toFloat()).coerceIn(0f, 1f)

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(SlateInk.copy(alpha = 0.90f))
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
                        .testTag("missions_back_button")
                ) {
                    Icon(
                        Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = stringResource(R.string.action_back),
                        tint = CrispWhite
                    )
                }

                Text("PROGRESSION", style = MaterialTheme.typography.headlineMedium, color = CrispWhite)

                Surface(
                    color = HudPillBackground,
                    shape = RoundedCornerShape(50),
                    modifier = Modifier.border(1.dp, MetroEmerald.copy(alpha = 0.6f), RoundedCornerShape(50))
                ) {
                    Text(
                        text = "LV ${profile.playerLevel}",
                        style = MaterialTheme.typography.labelLarge,
                        color = MetroEmerald,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                    )
                }
            }

            Spacer(Modifier.height(10.dp))

            // Player Level & XP Summary Banner
            Surface(
                color = SlateSurfaceElevated,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, MetroEmerald.copy(alpha = 0.45f), RoundedCornerShape(16.dp))
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("Level ${profile.playerLevel} Runner", style = MaterialTheme.typography.titleMedium, color = CrispWhite)
                        Text("$xpInLvl / $xpNeeded XP", style = MaterialTheme.typography.labelLarge, color = MetroEmerald)
                    }
                    LinearProgressIndicator(
                        progress = { xpProgress },
                        color = MetroEmerald,
                        trackColor = CrispWhite.copy(alpha = 0.16f),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(8.dp)
                            .clip(RoundedCornerShape(50))
                    )
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("Runs: ${profile.totalRuns}", style = MaterialTheme.typography.labelSmall, color = MutedSilver)
                        Text("Distance: ${profile.totalDistanceMeters}m", style = MaterialTheme.typography.labelSmall, color = MutedSilver)
                        Text("Best: ${profile.bestScore}", style = MaterialTheme.typography.labelSmall, color = CoinGold)
                    }
                }
            }

            Spacer(Modifier.height(12.dp))

            TabRow(
                selectedTabIndex = selectedTab,
                containerColor = SlateSurface,
                contentColor = MetroEmerald,
                modifier = Modifier.clip(RoundedCornerShape(14.dp))
            ) {
                Tab(
                    selected = selectedTab == 0,
                    onClick = { selectedTab = 0 },
                    text = { Text("Daily", style = MaterialTheme.typography.labelLarge) },
                    modifier = Modifier.testTag("missions_tab_daily")
                )
                Tab(
                    selected = selectedTab == 1,
                    onClick = { selectedTab = 1 },
                    text = { Text("Missions", style = MaterialTheme.typography.labelLarge) },
                    modifier = Modifier.testTag("missions_tab_missions")
                )
                Tab(
                    selected = selectedTab == 2,
                    onClick = { selectedTab = 2 },
                    text = { Text("Badges", style = MaterialTheme.typography.labelLarge) },
                    modifier = Modifier.testTag("missions_tab_badges")
                )
            }

            Spacer(Modifier.height(12.dp))

            when (selectedTab) {
                0 -> DailyRewardsTab(
                    streakDay = profile.dailyStreakDay,
                    dailyReady = dailyReady,
                    onClaimDaily = onClaimDaily
                )

                1 -> LazyColumn(
                    contentPadding = PaddingValues(bottom = 24.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    items(ProgressionCatalog.missions) { mission ->
                        val progress = ProgressionCatalog.missionValue(profile, mission)
                        val claimed = mission.id in profile.claimedMissionIds
                        val complete = progress >= mission.target
                        ProgressGoalCard(
                            title = mission.title,
                            description = mission.description,
                            current = progress,
                            target = mission.target,
                            rewardLabel = rewardLabel(mission.rewardKind, mission.rewardAmount),
                            xpReward = mission.xpReward,
                            complete = complete,
                            claimed = claimed,
                            accent = MetroEmerald,
                            testTag = "claim_mission_${mission.id}",
                            onClaim = { onClaimMission(mission.id) }
                        )
                    }
                }

                else -> LazyColumn(
                    contentPadding = PaddingValues(bottom = 24.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    items(ProgressionCatalog.achievements) { ach ->
                        val progress = ProgressionCatalog.metricValueFromProfile(profile, ach.metric).coerceAtMost(ach.target)
                        val claimed = ach.id in profile.claimedAchievementIds
                        val complete = progress >= ach.target
                        ProgressGoalCard(
                            title = ach.title,
                            description = ach.description,
                            current = progress,
                            target = ach.target,
                            rewardLabel = rewardLabel(ach.rewardKind, ach.rewardAmount),
                            xpReward = ach.xpReward,
                            complete = complete,
                            claimed = claimed,
                            accent = CoinGold,
                            testTag = "claim_achievement_${ach.id}",
                            onClaim = { onClaimAchievement(ach.id) }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun DailyRewardsTab(
    streakDay: Int,
    dailyReady: Boolean,
    onClaimDaily: () -> Unit
) {
    val nextDay = if (dailyReady) (streakDay % 7) + 1 else streakDay.coerceAtLeast(1)

    LazyColumn(
        contentPadding = PaddingValues(bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            Button(
                onClick = onClaimDaily,
                enabled = dailyReady,
                colors = ButtonDefaults.buttonColors(containerColor = MetroOrange),
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(54.dp)
                    .testTag("claim_daily_button")
            ) {
                Icon(Icons.Rounded.CardGiftcard, contentDescription = null, tint = CrispWhite)
                Text(
                    text = if (dailyReady) "  CLAIM DAY $nextDay REWARD" else "  CLAIMED TODAY — COME BACK TOMORROW",
                    style = MaterialTheme.typography.titleMedium,
                    color = CrispWhite
                )
            }
        }

        items(ProgressionCatalog.dailyRewards) { def ->
            val claimed = if (dailyReady) def.day < nextDay else def.day <= streakDay
            val isToday = dailyReady && def.day == nextDay
            Surface(
                color = if (isToday) SlateSurfaceElevated else SlateSurface,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .border(
                        width = if (isToday) 2.dp else 1.dp,
                        color = when {
                            isToday -> CoinGold
                            claimed -> MetroEmerald.copy(alpha = 0.6f)
                            else -> SlateBorder
                        },
                        shape = RoundedCornerShape(16.dp)
                    )
            ) {
                Row(
                    modifier = Modifier.padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        Surface(
                            color = when {
                                claimed -> MetroEmerald.copy(alpha = 0.2f)
                                isToday -> CoinGold.copy(alpha = 0.22f)
                                else -> HudPillBackground
                            },
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Text(
                                text = "DAY ${def.day}",
                                style = MaterialTheme.typography.labelLarge,
                                color = when {
                                    claimed -> MetroEmerald
                                    isToday -> CoinGold
                                    else -> MutedSilver
                                },
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                            )
                        }
                        Column {
                            Text(def.label, style = MaterialTheme.typography.titleMedium, color = CrispWhite)
                            Text("+80 XP bonus", style = MaterialTheme.typography.labelSmall, color = MutedSilver)
                        }
                    }

                    if (claimed) {
                        Icon(Icons.Rounded.CheckCircle, contentDescription = "Claimed", tint = MetroEmerald, modifier = Modifier.size(26.dp))
                    } else if (isToday) {
                        Surface(color = CoinGold, shape = RoundedCornerShape(10.dp)) {
                            Text(
                                "READY",
                                style = MaterialTheme.typography.labelLarge,
                                color = SlateInk,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                            )
                        }
                    } else {
                        Icon(Icons.Rounded.Star, contentDescription = null, tint = MutedSilver.copy(alpha = 0.5f), modifier = Modifier.size(22.dp))
                    }
                }
            }
        }
    }
}

@Composable
private fun ProgressGoalCard(
    title: String,
    description: String,
    current: Int,
    target: Int,
    rewardLabel: String,
    xpReward: Int,
    complete: Boolean,
    claimed: Boolean,
    accent: Color,
    testTag: String,
    onClaim: () -> Unit
) {
    val progress = (current.toFloat() / target.coerceAtLeast(1).toFloat()).coerceIn(0f, 1f)
    Surface(
        color = SlateSurface,
        shape = RoundedCornerShape(18.dp),
        modifier = Modifier
            .fillMaxWidth()
            .border(
                width = if (complete && !claimed) 2.dp else 1.dp,
                color = if (complete && !claimed) accent else SlateBorder,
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
                    .size(44.dp)
                    .background(accent.copy(alpha = 0.16f), RoundedCornerShape(12.dp)),
                contentAlignment = Alignment.Center
            ) {
                Icon(Icons.Rounded.EmojiEvents, contentDescription = null, tint = accent, modifier = Modifier.size(24.dp))
            }

            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(title, style = MaterialTheme.typography.titleMedium, color = CrispWhite)
                Text(description, style = MaterialTheme.typography.labelSmall, color = MutedSilver)
                LinearProgressIndicator(
                    progress = { progress },
                    color = accent,
                    trackColor = CrispWhite.copy(alpha = 0.15f),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(6.dp)
                        .clip(RoundedCornerShape(50))
                )
                Text(
                    text = "$current / $target • $rewardLabel • +${xpReward} XP",
                    style = MaterialTheme.typography.labelSmall,
                    color = MetroAmber
                )
            }

            if (claimed) {
                Icon(Icons.Rounded.CheckCircle, contentDescription = "Claimed", tint = MetroEmerald, modifier = Modifier.size(28.dp))
            } else {
                Button(
                    onClick = onClaim,
                    enabled = complete,
                    colors = ButtonDefaults.buttonColors(containerColor = accent),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .height(48.dp)
                        .testTag(testTag)
                ) {
                    Text(
                        text = if (complete) "CLAIM" else "${(progress * 100).toInt()}%",
                        style = MaterialTheme.typography.labelLarge,
                        color = if (complete) SlateInk else CrispWhite
                    )
                }
            }
        }
    }
}

private fun rewardLabel(kind: RewardKind, amount: Int): String = when (kind) {
    RewardKind.COINS, RewardKind.COIN_BAG -> "+$amount Coins"
    RewardKind.KEYS -> "+$amount Key${if (amount == 1) "" else "s"}"
    RewardKind.HOVERBOARDS -> "+$amount Board${if (amount == 1) "" else "s"}"
    RewardKind.HEADSTART -> "+$amount Headstart"
    RewardKind.MYSTERY_BOX -> "+$amount Box${if (amount == 1) "" else "es"}"
    RewardKind.POWER_UPGRADE -> "Power-Up +1 LVL"
}
