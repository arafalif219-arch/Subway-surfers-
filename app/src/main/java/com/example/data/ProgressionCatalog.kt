package com.example.data

import kotlin.random.Random

data class DailyRewardDef(
    val day: Int,
    val label: String,
    val kind: RewardKind,
    val amount: Int
)

enum class MissionMetric {
    DISTANCE,
    COINS,
    TRAINS_HOPPED,
    POWER_UPS,
    HOVERBOARDS,
    BOXES_OPENED,
    RUNS,
    TUNNELS
}

data class MissionDef(
    val id: String,
    val title: String,
    val description: String,
    val metric: MissionMetric,
    val target: Int,
    val rewardKind: RewardKind,
    val rewardAmount: Int,
    val xpReward: Int
)

data class AchievementDef(
    val id: String,
    val title: String,
    val description: String,
    val metric: MissionMetric,
    val target: Int,
    val rewardKind: RewardKind,
    val rewardAmount: Int,
    val xpReward: Int
)

object ProgressionCatalog {
    fun xpNeededForLevel(level: Int): Long = 200L + (level.coerceAtLeast(1) - 1) * 140L

    fun calculateLevel(totalXp: Long): Int {
        var lvl = 1
        var remaining = totalXp.coerceAtLeast(0L)
        while (remaining >= xpNeededForLevel(lvl) && lvl < 99) {
            remaining -= xpNeededForLevel(lvl)
            lvl++
        }
        return lvl
    }

    fun xpIntoCurrentLevel(totalXp: Long): Pair<Long, Long> {
        var lvl = 1
        var remaining = totalXp.coerceAtLeast(0L)
        while (remaining >= xpNeededForLevel(lvl) && lvl < 99) {
            remaining -= xpNeededForLevel(lvl)
            lvl++
        }
        return remaining to xpNeededForLevel(lvl)
    }

    val dailyRewards: List<DailyRewardDef> = listOf(
        DailyRewardDef(1, "100 Coins", RewardKind.COINS, 100),
        DailyRewardDef(2, "2 Keys", RewardKind.KEYS, 2),
        DailyRewardDef(3, "2 Boards", RewardKind.HOVERBOARDS, 2),
        DailyRewardDef(4, "1 Mystery Box", RewardKind.MYSTERY_BOX, 1),
        DailyRewardDef(5, "1 Headstart", RewardKind.HEADSTART, 1),
        DailyRewardDef(6, "300 Coins", RewardKind.COIN_BAG, 300),
        DailyRewardDef(7, "2 Boxes + 3 Keys", RewardKind.MYSTERY_BOX, 2)
    )

    val missions: List<MissionDef> = listOf(
        MissionDef("m_coins_50", "Coin Grabber", "Collect 50 coins", MissionMetric.COINS, 50, RewardKind.COINS, 120, 90),
        MissionDef("m_dist_500", "City Sprinter", "Run 500m total", MissionMetric.DISTANCE, 500, RewardKind.HOVERBOARDS, 2, 110),
        MissionDef("m_trains_3", "Roof Hopper", "Hop onto 3 train roofs", MissionMetric.TRAINS_HOPPED, 3, RewardKind.KEYS, 1, 120),
        MissionDef("m_pu_3", "Power Collector", "Pick up 3 power-ups", MissionMetric.POWER_UPS, 3, RewardKind.COINS, 160, 110),
        MissionDef("m_board_2", "Board Rider", "Activate 2 hoverboards", MissionMetric.HOVERBOARDS, 2, RewardKind.HEADSTART, 1, 130),
        MissionDef("m_tunnel_2", "Tunnel Explorer", "Run through 2 railway tunnels", MissionMetric.TUNNELS, 2, RewardKind.MYSTERY_BOX, 1, 140),
        MissionDef("m_box_1", "Treasure Seeker", "Open 1 Mystery Box", MissionMetric.BOXES_OPENED, 1, RewardKind.KEYS, 2, 150),
        MissionDef("m_runs_3", "Daily Hustle", "Complete 3 runs", MissionMetric.RUNS, 3, RewardKind.COINS, 200, 140),
        MissionDef("m_coins_200", "Gold Rush", "Collect 200 coins", MissionMetric.COINS, 200, RewardKind.MYSTERY_BOX, 1, 180),
        MissionDef("m_dist_2000", "Express Legend", "Run 2,000m total", MissionMetric.DISTANCE, 2000, RewardKind.KEYS, 3, 240)
    )

    val achievements: List<AchievementDef> = listOf(
        AchievementDef("a_first_run", "First Ride", "Complete your first run", MissionMetric.RUNS, 1, RewardKind.COINS, 100, 100),
        AchievementDef("a_coins_500", "Coin Vault", "Collect 500 lifetime coins", MissionMetric.COINS, 500, RewardKind.KEYS, 2, 180),
        AchievementDef("a_coins_2000", "Metro Tycoon", "Collect 2,000 lifetime coins", MissionMetric.COINS, 2000, RewardKind.MYSTERY_BOX, 2, 320),
        AchievementDef("a_dist_1000", "1K Runner", "Travel 1,000m total", MissionMetric.DISTANCE, 1000, RewardKind.HOVERBOARDS, 3, 200),
        AchievementDef("a_dist_5000", "5K Commuter", "Travel 5,000m total", MissionMetric.DISTANCE, 5000, RewardKind.HEADSTART, 2, 360),
        AchievementDef("a_trains_15", "Skywalker", "Hop onto 15 train roofs", MissionMetric.TRAINS_HOPPED, 15, RewardKind.KEYS, 2, 220),
        AchievementDef("a_boxes_5", "Box Hunter", "Open 5 Mystery Boxes", MissionMetric.BOXES_OPENED, 5, RewardKind.COIN_BAG, 400, 260),
        AchievementDef("a_pu_15", "Supercharged", "Grab 15 power-ups", MissionMetric.POWER_UPS, 15, RewardKind.HEADSTART, 2, 240),
        AchievementDef("a_boards_10", "Hover Pro", "Use 10 hoverboards", MissionMetric.HOVERBOARDS, 10, RewardKind.KEYS, 3, 280),
        AchievementDef("a_runs_10", "Veteran Runner", "Complete 10 total runs", MissionMetric.RUNS, 10, RewardKind.MYSTERY_BOX, 2, 300)
    )

    fun metricValueFromProfile(profile: GameProfile, metric: MissionMetric): Int {
        return when (metric) {
            MissionMetric.DISTANCE -> profile.totalDistanceMeters.toInt()
            MissionMetric.COINS -> profile.totalCoinsLifetime.toInt()
            MissionMetric.TRAINS_HOPPED -> profile.totalTrainsHoppedLifetime
            MissionMetric.POWER_UPS -> profile.totalPowerUpsCollected
            MissionMetric.HOVERBOARDS -> profile.totalHoverboardsUsed
            MissionMetric.BOXES_OPENED -> profile.totalBoxesOpened
            MissionMetric.RUNS -> profile.totalRuns
            MissionMetric.TUNNELS -> profile.totalTunnelsEntered
        }
    }

    fun missionValue(profile: GameProfile, def: MissionDef): Int {
        return (profile.missionProgress[def.id] ?: 0).coerceAtMost(def.target)
    }

    fun rollMysteryBoxReward(rng: Random = Random.Default): BoxReward {
        val roll = rng.nextInt(100)
        return when {
            roll < 26 -> {
                val coins = listOf(120, 180, 250).random(rng)
                BoxReward(RewardKind.COINS, coins, "$coins Coins", "Saved to your balance!")
            }
            roll < 46 -> {
                val coins = listOf(350, 500, 750).random(rng)
                BoxReward(RewardKind.COIN_BAG, coins, "Coin Bag! +$coins", "Jackpot stash of gold coins!")
            }
            roll < 64 -> {
                val boards = listOf(2, 3, 5).random(rng)
                BoxReward(RewardKind.HOVERBOARDS, boards, "$boards Hoverboards", "Crash shields ready to ride!")
            }
            roll < 78 -> {
                val keys = listOf(2, 3).random(rng)
                BoxReward(RewardKind.KEYS, keys, "$keys Star Keys", "Open more boxes or revive!")
            }
            roll < 90 -> {
                val hs = listOf(1, 2).random(rng)
                BoxReward(RewardKind.HEADSTART, hs, "${hs}× Mega Headstart", "Rocket boost at run start!")
            }
            else -> {
                val pu = PowerUpKind.values().random(rng)
                val label = when (pu) {
                    PowerUpKind.COIN_MAGNET -> "Coin Magnet"
                    PowerUpKind.JETPACK -> "Jetpack"
                    PowerUpKind.SUPER_SNEAKERS -> "Super Sneakers"
                    PowerUpKind.MULTIPLIER -> "2× Multiplier"
                }
                BoxReward(RewardKind.POWER_UPGRADE, 1, "$label +1 LVL", "Permanent upgrade boost!", upgradeKind = pu)
            }
        }
    }

    fun applyReward(profile: GameProfile, kind: RewardKind, amount: Int, upgradeKind: PowerUpKind? = null): GameProfile {
        return when (kind) {
            RewardKind.COINS, RewardKind.COIN_BAG -> profile.copy(totalCoins = profile.totalCoins + amount)
            RewardKind.KEYS -> profile.copy(keys = profile.keys + amount)
            RewardKind.HOVERBOARDS -> profile.copy(hoverboards = profile.hoverboards + amount)
            RewardKind.HEADSTART -> profile.copy(megaHeadstarts = profile.megaHeadstarts + amount)
            RewardKind.MYSTERY_BOX -> profile.copy(mysteryBoxes = profile.mysteryBoxes + amount)
            RewardKind.POWER_UPGRADE -> {
                val target = upgradeKind ?: PowerUpKind.COIN_MAGNET
                val cur = profile.upgrades.levelFor(target)
                if (cur >= 5) {
                    profile.copy(totalCoins = profile.totalCoins + 300)
                } else {
                    val nextUpg = when (target) {
                        PowerUpKind.COIN_MAGNET -> profile.upgrades.copy(magnet = cur + 1)
                        PowerUpKind.JETPACK -> profile.upgrades.copy(jetpack = cur + 1)
                        PowerUpKind.SUPER_SNEAKERS -> profile.upgrades.copy(sneakers = cur + 1)
                        PowerUpKind.MULTIPLIER -> profile.upgrades.copy(multiplier = cur + 1)
                    }
                    profile.copy(upgrades = nextUpg)
                }
            }
        }
    }
}
