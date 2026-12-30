package com.example.data

import androidx.annotation.Keep

enum class GamePhase {
    TITLE,
    PLAYING,
    PAUSED,
    COUNTDOWN,
    GAME_OVER
}

enum class ActiveOverlay {
    NONE,
    CHARACTERS,
    HOVERBOARDS,
    SHOP,
    MYSTERY_BOXES,
    MISSIONS,
    SETTINGS
}

enum class GameAction {
    MOVE_LEFT,
    MOVE_RIGHT,
    JUMP,
    ROLL,
    ACTIVATE_HOVERBOARD,
    ACTIVATE_HEADSTART
}

enum class ObstacleKind {
    PARKED_TRAIN,
    ONCOMING_TRAIN,
    RAMP_TRAIN,
    BARRIER_LOW,      // Jump over
    BARRIER_HIGH,     // Roll under
    BARRIER_FULL,     // Must switch lane (or hoverboard)
    SIGNAL_POST       // Thin lane post
}

enum class PowerUpKind {
    COIN_MAGNET,
    JETPACK,
    SUPER_SNEAKERS,
    MULTIPLIER
}

enum class CollectibleKind {
    MYSTERY_BOX,
    STAR_KEY,
    COIN_BAG
}

enum class BiomeKind(val label: String) {
    CITY_STREET("Sunlit City"),
    GOLDEN_ALLEY("Golden Alley"),
    TUNNEL("Metro Tunnel"),
    BRIDGE("Sky Bridge"),
    STATION("Central Station")
}

enum class CharacterRigKind {
    CAT,
    SKATER,
    HOODIE,
    BEANIE,
    TANK,
    NINJA,
    BUG_SUIT
}

enum class AccessoryKind(val label: String) {
    HEADPHONES("Headphones"),
    CAP("Metro Cap"),
    SHADES("Cool Shades"),
    CAPE("Hero Cape"),
    CROWN("Gold Crown"),
    NONE("None")
}

enum class TrainLivery(val textureIndex: Int) {
    BLUE(0),
    CRIMSON(1),
    EMERALD(2),
    AMBER(3)
}

enum class GraphicsQuality(val label: String) {
    LOW("Low"),
    MEDIUM("Medium"),
    HIGH("High")
}

enum class FpsTarget(val label: String, val fpsCap: Int) {
    FPS_30("30 FPS", 30),
    FPS_60("60 FPS", 60),
    AUTO("Auto", 0)
}

enum class SwipeSensitivity(val label: String, val thresholdDp: Float) {
    LOW("Low", 40f),
    MEDIUM("Medium", 26f),
    HIGH("High", 16f)
}

enum class ControlMode(val label: String) {
    SWIPE_ONLY("Swipe Only"),
    SWIPE_AND_BUTTONS("Swipe + Buttons")
}

@Keep
data class GameSettings(
    val musicEnabled: Boolean = true,
    val sfxEnabled: Boolean = true,
    val musicVolume: Float = 0.55f,
    val sfxVolume: Float = 0.85f,
    val graphicsQuality: GraphicsQuality = GraphicsQuality.HIGH,
    val fpsTarget: FpsTarget = FpsTarget.FPS_60,
    val swipeSensitivity: SwipeSensitivity = SwipeSensitivity.MEDIUM,
    val controlMode: ControlMode = ControlMode.SWIPE_ONLY,
    val hapticsEnabled: Boolean = true
)

@Keep
data class CatSkin(
    val id: String,
    val name: String,
    val tagline: String,
    val price: Int,
    val furColor: Int,
    val bellyColor: Int,
    val outfitColor: Int,
    val accentColor: Int,
    val accessory: AccessoryKind,
    val isCustom: Boolean = false,
    val rigKind: CharacterRigKind = CharacterRigKind.CAT,
    val hatColor: Int? = null,
    val pantsColor: Int? = null,
    val skinTone: Int = 0xFFF1C27D.toInt(),
    val previewDrawable: String? = null
)

@Keep
data class HoverboardStyle(
    val id: String,
    val name: String,
    val tagline: String,
    val price: Int,
    val deckColor: Int,
    val trimColor: Int,
    val glowColor: Int,
    val isStriped: Boolean = false,
    val previewDrawable: String? = null
)

data class CustomCatConfig(
    val furColor: Int = 0xFFFF8C24.toInt(),
    val outfitColor: Int = 0xFF1D63B8.toInt(),
    val accessory: AccessoryKind = AccessoryKind.HEADPHONES,
    val photoUri: String? = null
)

data class UpgradeLevels(
    val magnet: Int = 1,
    val jetpack: Int = 1,
    val sneakers: Int = 1,
    val multiplier: Int = 1
) {
    fun durationFor(kind: PowerUpKind): Float {
        val level = levelFor(kind)
        return when (kind) {
            PowerUpKind.COIN_MAGNET -> 8f + (level - 1) * 2.5f
            PowerUpKind.JETPACK -> 6.5f + (level - 1) * 1.8f
            PowerUpKind.SUPER_SNEAKERS -> 9f + (level - 1) * 2.5f
            PowerUpKind.MULTIPLIER -> 10f + (level - 1) * 3f
        }
    }

    fun levelFor(kind: PowerUpKind): Int = when (kind) {
        PowerUpKind.COIN_MAGNET -> magnet
        PowerUpKind.JETPACK -> jetpack
        PowerUpKind.SUPER_SNEAKERS -> sneakers
        PowerUpKind.MULTIPLIER -> multiplier
    }

    fun costForNext(kind: PowerUpKind): Int {
        val lvl = levelFor(kind)
        if (lvl >= 5) return 0
        return when (lvl) {
            1 -> 100
            2 -> 250
            3 -> 500
            4 -> 900
            else -> 0
        }
    }
}

data class ActivePowerUpStatus(
    val kind: PowerUpKind,
    val remainingSec: Float,
    val totalSec: Float
) {
    val progress: Float get() = if (totalSec <= 0f) 0f else (remainingSec / totalSec).coerceIn(0f, 1f)
}

enum class RewardKind {
    COINS,
    COIN_BAG,
    KEYS,
    HOVERBOARDS,
    HEADSTART,
    MYSTERY_BOX,
    POWER_UPGRADE
}

data class BoxReward(
    val kind: RewardKind,
    val amount: Int,
    val title: String,
    val subtitle: String,
    val upgradeKind: PowerUpKind? = null
)

data class RunSummary(
    val score: Long,
    val coinsEarned: Int,
    val distanceMeters: Int,
    val trainsHopped: Int,
    val mysteryBoxesFound: Int,
    val keysFound: Int,
    val powerUpsCollected: Int,
    val hoverboardsUsed: Int,
    val tunnelsEntered: Int,
    val isNewBest: Boolean
)

data class GameProfile(
    val bestScore: Long = 0L,
    val totalCoins: Int = 250,
    val hoverboards: Int = 3,
    val keys: Int = 3,
    val mysteryBoxes: Int = 1,
    val megaHeadstarts: Int = 1,
    val unlockedSkinIds: Set<String> = setOf("ginger", "custom"),
    val selectedSkinId: String = "ginger",
    val unlockedBoardIds: Set<String> = setOf("classic"),
    val selectedBoardId: String = "classic",
    val upgrades: UpgradeLevels = UpgradeLevels(),
    val customConfig: CustomCatConfig = CustomCatConfig(),
    val soundEnabled: Boolean = true,
    val hapticsEnabled: Boolean = true,
    val settings: GameSettings = GameSettings(),
    val playerXp: Long = 0L,
    val playerLevel: Int = 1,
    val totalRuns: Int = 0,
    val totalDistanceMeters: Long = 0L,
    val totalCoinsLifetime: Long = 0L,
    val totalTrainsHoppedLifetime: Int = 0,
    val totalBoxesOpened: Int = 0,
    val totalPowerUpsCollected: Int = 0,
    val totalHoverboardsUsed: Int = 0,
    val totalTunnelsEntered: Int = 0,
    val dailyStreakDay: Int = 0,
    val lastDailyClaimEpochDay: Long = -1L,
    val missionProgress: Map<String, Int> = emptyMap(),
    val claimedMissionIds: Set<String> = emptySet(),
    val claimedAchievementIds: Set<String> = emptySet()
)

data class GameHudSnapshot(
    val phase: GamePhase = GamePhase.TITLE,
    val score: Long = 0L,
    val runCoins: Int = 0,
    val runMysteryBoxes: Int = 0,
    val runKeys: Int = 0,
    val runCoinBags: Int = 0,
    val distanceMeters: Int = 0,
    val trainsHopped: Int = 0,
    val multiplier: Int = 1,
    val speedRatio: Float = 0f,
    val currentBiome: BiomeKind = BiomeKind.CITY_STREET,
    val hoverboardActive: Boolean = false,
    val hoverboardRemainingSec: Float = 0f,
    val headstartActive: Boolean = false,
    val headstartRemainingSec: Float = 0f,
    val headstartOfferAvailable: Boolean = false,
    val activePowerUps: List<ActivePowerUpStatus> = emptyList(),
    val isStumbling: Boolean = false,
    val policeClose: Boolean = false,
    val deathReason: String = "BUSTED",
    val isNewBest: Boolean = false,
    val canRevive: Boolean = true,
    val countdownValue: Int = 0,
    val lastHapticEventId: Long = 0L,
    val lastHapticKind: HapticKind = HapticKind.NONE
)

enum class HapticKind {
    NONE,
    SWIPE,
    COIN,
    POWER_UP,
    BOX,
    STUMBLE,
    CRASH
}

object GameCatalog {
    val skins: List<CatSkin> = listOf(
        // === ORIGINAL CAT RUNNERS (Preserved) ===
        CatSkin(
            id = "ginger",
            name = "Ginger",
            tagline = "Agile tabby street runner",
            price = 0,
            furColor = 0xFFFF8C24.toInt(),
            bellyColor = 0xFFFFE4C4.toInt(),
            outfitColor = 0xFF1D63B8.toInt(),
            accentColor = 0xFFFFD60A.toInt(),
            accessory = AccessoryKind.HEADPHONES
        ),
        CatSkin(
            id = "ninja",
            name = "Shadow Ninja",
            tagline = "Stealthy midnight cat",
            price = 180,
            furColor = 0xFF283044.toInt(),
            bellyColor = 0xFF475569.toInt(),
            outfitColor = 0xFFD63447.toInt(),
            accentColor = 0xFFEF4444.toInt(),
            accessory = AccessoryKind.CAPE
        ),
        CatSkin(
            id = "cyber",
            name = "Neon Cyber",
            tagline = "Glowing futuristic dasher",
            price = 320,
            furColor = 0xFFE2E8F0.toInt(),
            bellyColor = 0xFFF8FAFC.toInt(),
            outfitColor = 0xFF00B4D8.toInt(),
            accentColor = 0xFF00F5D4.toInt(),
            accessory = AccessoryKind.SHADES
        ),
        CatSkin(
            id = "calico",
            name = "Skater Calico",
            tagline = "Urban rooftop trickster",
            price = 450,
            furColor = 0xFFF5D0A9.toInt(),
            bellyColor = 0xFFFFFFFF.toInt(),
            outfitColor = 0xFF0E9F6E.toInt(),
            accentColor = 0xFFFF6B00.toInt(),
            accessory = AccessoryKind.CAP
        ),
        CatSkin(
            id = "royal",
            name = "Golden Royal",
            tagline = "Champion of the rails",
            price = 750,
            furColor = 0xFFFFD166.toInt(),
            bellyColor = 0xFFFFF3C4.toInt(),
            outfitColor = 0xFF7B2CBF.toInt(),
            accentColor = 0xFFFFD60A.toInt(),
            accessory = AccessoryKind.CROWN
        ),
        CatSkin(
            id = "custom",
            name = "My Custom Cat",
            tagline = "Your colors, gear & photo badge",
            price = 0,
            furColor = 0xFFFF8C24.toInt(),
            bellyColor = 0xFFFFEFE0.toInt(),
            outfitColor = 0xFF1D63B8.toInt(),
            accentColor = 0xFF00D4FF.toInt(),
            accessory = AccessoryKind.HEADPHONES,
            isCustom = true
        ),

        // === NEW PLAYABLE CHARACTERS (From Uploaded References) ===
        CatSkin(
            id = "metro_skater",
            name = "Beat Skater",
            tagline = "Orange vest & blue headphones",
            price = 220,
            furColor = 0xFFF1C27D.toInt(),
            bellyColor = 0xFFF8FAFC.toInt(),
            outfitColor = 0xFFF97316.toInt(),
            accentColor = 0xFF2563EB.toInt(),
            accessory = AccessoryKind.HEADPHONES,
            rigKind = CharacterRigKind.SKATER,
            hatColor = 0xFFEA580C.toInt(),
            pantsColor = 0xFF0F766E.toInt(),
            previewDrawable = "ic_ref_char_skater"
        ),
        CatSkin(
            id = "hoodie_kid",
            name = "Denim Dash",
            tagline = "Hooded vest & neon laces",
            price = 280,
            furColor = 0xFFF1C27D.toInt(),
            bellyColor = 0xFFE2E8F0.toInt(),
            outfitColor = 0xFF1D4ED8.toInt(),
            accentColor = 0xFF84CC16.toInt(),
            accessory = AccessoryKind.CAP,
            rigKind = CharacterRigKind.HOODIE,
            hatColor = 0xFFDC2626.toInt(),
            pantsColor = 0xFF1E3A8A.toInt(),
            previewDrawable = "ic_ref_char_hoodie"
        ),
        CatSkin(
            id = "street_runner",
            name = "Cloud Hoodie",
            tagline = "Crisp white street tracksuit",
            price = 340,
            furColor = 0xFFF1C27D.toInt(),
            bellyColor = 0xFFFFFFFF.toInt(),
            outfitColor = 0xFFF1F5F9.toInt(),
            accentColor = 0xFFF97316.toInt(),
            accessory = AccessoryKind.CAP,
            rigKind = CharacterRigKind.HOODIE,
            hatColor = 0xFFEA580C.toInt(),
            pantsColor = 0xFFE2E8F0.toInt(),
            previewDrawable = "ic_ref_char_street"
        ),
        CatSkin(
            id = "beanie_girl",
            name = "Ruby Beanie",
            tagline = "Painter jeans & bold specs",
            price = 380,
            furColor = 0xFFF1C27D.toInt(),
            bellyColor = 0xFFFFFFFF.toInt(),
            outfitColor = 0xFFF8FAFC.toInt(),
            accentColor = 0xFFDC2626.toInt(),
            accessory = AccessoryKind.SHADES,
            rigKind = CharacterRigKind.BEANIE,
            hatColor = 0xFFB91C1C.toInt(),
            pantsColor = 0xFF60A5FA.toInt(),
            previewDrawable = "ic_ref_char_beanie"
        ),
        CatSkin(
            id = "tank_sprinter",
            name = "Turbo Fresh",
            tagline = "High-top fade & lime tank",
            price = 420,
            furColor = 0xFF8D5524.toInt(),
            bellyColor = 0xFF84CC16.toInt(),
            outfitColor = 0xFF65A30D.toInt(),
            accentColor = 0xFFEF4444.toInt(),
            accessory = AccessoryKind.SHADES,
            rigKind = CharacterRigKind.TANK,
            hatColor = 0xFF3E2723.toInt(),
            pantsColor = 0xFFDC2626.toInt(),
            skinTone = 0xFF9C6239.toInt(),
            previewDrawable = "ic_ref_char_tank"
        ),
        CatSkin(
            id = "shinobi_pro",
            name = "Crimson Shinobi",
            tagline = "Masked rail acrobat",
            price = 520,
            furColor = 0xFFE0AC69.toInt(),
            bellyColor = 0xFF271F1D.toInt(),
            outfitColor = 0xFF292524.toInt(),
            accentColor = 0xFFDC2626.toInt(),
            accessory = AccessoryKind.CAPE,
            rigKind = CharacterRigKind.NINJA,
            hatColor = 0xFF1C1917.toInt(),
            pantsColor = 0xFF1C1917.toInt(),
            previewDrawable = "ic_ref_char_ninja"
        ),
        CatSkin(
            id = "graffiti_rebel",
            name = "Spray Rebel",
            tagline = "Deep hood & spray tag gear",
            price = 580,
            furColor = 0xFFF1C27D.toInt(),
            bellyColor = 0xFFFACC15.toInt(),
            outfitColor = 0xFF312E81.toInt(),
            accentColor = 0xFF22C55E.toInt(),
            accessory = AccessoryKind.CAP,
            rigKind = CharacterRigKind.HOODIE,
            hatColor = 0xFF4C1D95.toInt(),
            pantsColor = 0xFF1E1B4B.toInt(),
            previewDrawable = "ic_ref_char_graffiti"
        ),
        CatSkin(
            id = "bug_buddy",
            name = "Lime Beetle",
            tagline = "Quirky multi-arm bug suit",
            price = 680,
            furColor = 0xFFF1C27D.toInt(),
            bellyColor = 0xFF65A30D.toInt(),
            outfitColor = 0xFF4D7C0F.toInt(),
            accentColor = 0xFF84CC16.toInt(),
            accessory = AccessoryKind.NONE,
            rigKind = CharacterRigKind.BUG_SUIT,
            hatColor = 0xFF65A30D.toInt(),
            pantsColor = 0xFF3F6212.toInt(),
            previewDrawable = "ic_ref_char_bug"
        )
    )

    val hoverboards: List<HoverboardStyle> = listOf(
        HoverboardStyle(
            id = "classic",
            name = "Metro Jet",
            tagline = "Crisp orange commuter deck",
            price = 0,
            deckColor = 0xFFFF6B00.toInt(),
            trimColor = 0xFFFFD60A.toInt(),
            glowColor = 0xFF00D4FF.toInt()
        ),
        HoverboardStyle(
            id = "turbo_stripe",
            name = "Turbo Stripe",
            tagline = "Red striped gold-rim cruiser",
            price = 160,
            deckColor = 0xFFDC2626.toInt(),
            trimColor = 0xFFFACC15.toInt(),
            glowColor = 0xFFFF6B00.toInt(),
            isStriped = true,
            previewDrawable = "ic_ref_board_stripe"
        ),
        HoverboardStyle(
            id = "thunder",
            name = "Volt Surge",
            tagline = "Electric cyan rail skimmer",
            price = 220,
            deckColor = 0xFF0284C7.toInt(),
            trimColor = 0xFF00F5D4.toInt(),
            glowColor = 0xFF38BDF8.toInt()
        ),
        HoverboardStyle(
            id = "emerald_glide",
            name = "Emerald Rush",
            tagline = "Sleek forest express board",
            price = 310,
            deckColor = 0xFF059669.toInt(),
            trimColor = 0xFFA3E635.toInt(),
            glowColor = 0xFF34D399.toInt()
        ),
        HoverboardStyle(
            id = "magma",
            name = "Crimson Blaze",
            tagline = "Fiery red express cruiser",
            price = 400,
            deckColor = 0xFFDC2626.toInt(),
            trimColor = 0xFFFDE047.toInt(),
            glowColor = 0xFFFB923C.toInt()
        ),
        HoverboardStyle(
            id = "gold",
            name = "Sunburst Gold",
            tagline = "Gilded VIP hover deck",
            price = 650,
            deckColor = 0xFFEAB308.toInt(),
            trimColor = 0xFFFFFFFF.toInt(),
            glowColor = 0xFFFEF08A.toInt()
        )
    )

    val furSwatches: List<Int> = listOf(
        0xFFFF8C24.toInt(),
        0xFF334155.toInt(),
        0xFFF8FAFC.toInt(),
        0xFFC08552.toInt(),
        0xFF94A3B8.toInt(),
        0xFFF472B6.toInt(),
        0xFF14B8A6.toInt(),
        0xFFFFD166.toInt(),
    )

    val outfitSwatches: List<Int> = listOf(
        0xFF1D63B8.toInt(),
        0xFFD63447.toInt(),
        0xFF0E9F6E.toInt(),
        0xFFFF6B00.toInt(),
        0xFF7B2CBF.toInt(),
        0xFF0F172A.toInt(),
        0xFF00B4D8.toInt(),
        0xFFEAB308.toInt(),
    )

    fun resolveSkin(skinId: String, customConfig: CustomCatConfig): CatSkin {
        val base = skins.firstOrNull { it.id == skinId } ?: skins.first()
        return if (base.isCustom) {
            base.copy(
                furColor = customConfig.furColor,
                outfitColor = customConfig.outfitColor,
                accessory = customConfig.accessory
            )
        } else {
            base
        }
    }

    fun resolveBoard(boardId: String): HoverboardStyle {
        return hoverboards.firstOrNull { it.id == boardId } ?: hoverboards.first()
    }
}

// World-space simulation entities (mutated on engine/GL thread only)
class ObstacleEntity(
    var kind: ObstacleKind,
    var lane: Int,
    var z: Float,
    var length: Float,
    var height: Float,
    var speed: Float = 0f,
    var livery: TrainLivery = TrainLivery.BLUE,
    var hasRamp: Boolean = false,
    var rampLength: Float = 6.2f,
    var hornPlayed: Boolean = false,
    var roofCounted: Boolean = false
) {
    val halfLength: Float get() = length * 0.5f
    val nearZ: Float get() = z + halfLength
    val farZ: Float get() = z - halfLength
}

class CoinEntity(
    var lane: Int,
    var x: Float,
    var y: Float,
    var z: Float,
    var collected: Boolean = false
)

class PowerUpEntity(
    var kind: PowerUpKind,
    var lane: Int,
    var y: Float,
    var z: Float,
    var collected: Boolean = false
)

class CollectibleEntity(
    var kind: CollectibleKind,
    var lane: Int,
    var y: Float,
    var z: Float,
    var collected: Boolean = false
)

class ParticleEntity(
    var active: Boolean = false,
    var x: Float = 0f,
    var y: Float = 0f,
    var z: Float = 0f,
    var vx: Float = 0f,
    var vy: Float = 0f,
    var vz: Float = 0f,
    var r: Float = 1f,
    var g: Float = 1f,
    var b: Float = 1f,
    var life: Float = 0f,
    var maxLife: Float = 0.5f,
    var size: Float = 0.25f,
    var gravity: Float = 12f
)
