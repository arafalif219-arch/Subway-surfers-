package com.example.data

import android.content.Context
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import org.json.JSONObject

private val Context.gameDataStore by preferencesDataStore(name = "subway_cat_profile")

class GamePreferencesRepository(private val context: Context) {

    private object Keys {
        val BEST_SCORE = longPreferencesKey("best_score")
        val TOTAL_COINS = intPreferencesKey("total_coins")
        val HOVERBOARDS = intPreferencesKey("hoverboards")
        val STAR_KEYS = intPreferencesKey("star_keys")
        val MYSTERY_BOXES = intPreferencesKey("mystery_boxes")
        val MEGA_HEADSTARTS = intPreferencesKey("mega_headstarts")
        val UNLOCKED_SKINS = stringSetPreferencesKey("unlocked_skins")
        val SELECTED_SKIN = stringPreferencesKey("selected_skin")
        val UNLOCKED_BOARDS = stringSetPreferencesKey("unlocked_boards")
        val SELECTED_BOARD = stringPreferencesKey("selected_board")
        val UPGRADE_MAGNET = intPreferencesKey("upgrade_magnet")
        val UPGRADE_JETPACK = intPreferencesKey("upgrade_jetpack")
        val UPGRADE_SNEAKERS = intPreferencesKey("upgrade_sneakers")
        val UPGRADE_MULTIPLIER = intPreferencesKey("upgrade_multiplier")
        val CUSTOM_FUR = intPreferencesKey("custom_fur")
        val CUSTOM_OUTFIT = intPreferencesKey("custom_outfit")
        val CUSTOM_ACCESSORY = stringPreferencesKey("custom_accessory")
        val CUSTOM_PHOTO_URI = stringPreferencesKey("custom_photo_uri")
        val SOUND_ENABLED = booleanPreferencesKey("sound_enabled")
        val HAPTICS_ENABLED = booleanPreferencesKey("haptics_enabled")

        // New Settings
        val MUSIC_ENABLED = booleanPreferencesKey("music_enabled")
        val MUSIC_VOLUME = floatPreferencesKey("music_volume")
        val SFX_VOLUME = floatPreferencesKey("sfx_volume")
        val GRAPHICS_QUALITY = stringPreferencesKey("graphics_quality")
        val FPS_TARGET = stringPreferencesKey("fps_target")
        val SWIPE_SENSITIVITY = stringPreferencesKey("swipe_sensitivity")
        val CONTROL_MODE = stringPreferencesKey("control_mode")

        // Progression
        val PLAYER_XP = longPreferencesKey("player_xp")
        val PLAYER_LEVEL = intPreferencesKey("player_level")
        val TOTAL_RUNS = intPreferencesKey("total_runs")
        val TOTAL_DISTANCE = longPreferencesKey("total_distance")
        val TOTAL_COINS_LIFETIME = longPreferencesKey("total_coins_lifetime")
        val TOTAL_TRAINS_HOPPED = intPreferencesKey("total_trains_hopped")
        val TOTAL_BOXES_OPENED = intPreferencesKey("total_boxes_opened")
        val TOTAL_POWERUPS_COLLECTED = intPreferencesKey("total_powerups_collected")
        val TOTAL_HOVERBOARDS_USED = intPreferencesKey("total_hoverboards_used")
        val TOTAL_TUNNELS_ENTERED = intPreferencesKey("total_tunnels_entered")
        val DAILY_STREAK_DAY = intPreferencesKey("daily_streak_day")
        val LAST_DAILY_CLAIM_DAY = longPreferencesKey("last_daily_claim_day")
        val MISSION_PROGRESS_JSON = stringPreferencesKey("mission_progress_json")
        val CLAIMED_MISSIONS = stringSetPreferencesKey("claimed_missions")
        val CLAIMED_ACHIEVEMENTS = stringSetPreferencesKey("claimed_achievements")
    }

    val profileFlow: Flow<GameProfile> = context.gameDataStore.data.map { readProfile(it) }

    private fun readProfile(prefs: Preferences): GameProfile {
        val accessoryName = prefs[Keys.CUSTOM_ACCESSORY] ?: AccessoryKind.HEADPHONES.name
        val accessory = runCatching { AccessoryKind.valueOf(accessoryName) }
            .getOrDefault(AccessoryKind.HEADPHONES)

        val sfxEnabled = prefs[Keys.SOUND_ENABLED] ?: true
        val hapticsEnabled = prefs[Keys.HAPTICS_ENABLED] ?: true
        val graphics = runCatching {
            GraphicsQuality.valueOf(prefs[Keys.GRAPHICS_QUALITY] ?: GraphicsQuality.HIGH.name)
        }.getOrDefault(GraphicsQuality.HIGH)
        val fps = runCatching {
            FpsTarget.valueOf(prefs[Keys.FPS_TARGET] ?: FpsTarget.FPS_60.name)
        }.getOrDefault(FpsTarget.FPS_60)
        val sensitivity = runCatching {
            SwipeSensitivity.valueOf(prefs[Keys.SWIPE_SENSITIVITY] ?: SwipeSensitivity.MEDIUM.name)
        }.getOrDefault(SwipeSensitivity.MEDIUM)
        val controlMode = runCatching {
            ControlMode.valueOf(prefs[Keys.CONTROL_MODE] ?: ControlMode.SWIPE_ONLY.name)
        }.getOrDefault(ControlMode.SWIPE_ONLY)

        val xp = prefs[Keys.PLAYER_XP] ?: 0L
        val computedLvl = ProgressionCatalog.calculateLevel(xp)

        return GameProfile(
            bestScore = prefs[Keys.BEST_SCORE] ?: 0L,
            totalCoins = prefs[Keys.TOTAL_COINS] ?: 250,
            hoverboards = prefs[Keys.HOVERBOARDS] ?: 3,
            keys = prefs[Keys.STAR_KEYS] ?: 3,
            mysteryBoxes = prefs[Keys.MYSTERY_BOXES] ?: 1,
            megaHeadstarts = prefs[Keys.MEGA_HEADSTARTS] ?: 1,
            unlockedSkinIds = (prefs[Keys.UNLOCKED_SKINS] ?: setOf("ginger", "custom")) + setOf("ginger", "custom"),
            selectedSkinId = prefs[Keys.SELECTED_SKIN] ?: "ginger",
            unlockedBoardIds = (prefs[Keys.UNLOCKED_BOARDS] ?: setOf("classic")) + "classic",
            selectedBoardId = prefs[Keys.SELECTED_BOARD] ?: "classic",
            upgrades = UpgradeLevels(
                magnet = prefs[Keys.UPGRADE_MAGNET] ?: 1,
                jetpack = prefs[Keys.UPGRADE_JETPACK] ?: 1,
                sneakers = prefs[Keys.UPGRADE_SNEAKERS] ?: 1,
                multiplier = prefs[Keys.UPGRADE_MULTIPLIER] ?: 1
            ),
            customConfig = CustomCatConfig(
                furColor = prefs[Keys.CUSTOM_FUR] ?: 0xFFFF8C24.toInt(),
                outfitColor = prefs[Keys.CUSTOM_OUTFIT] ?: 0xFF1D63B8.toInt(),
                accessory = accessory,
                photoUri = prefs[Keys.CUSTOM_PHOTO_URI]?.takeIf { it.isNotBlank() }
            ),
            soundEnabled = sfxEnabled,
            hapticsEnabled = hapticsEnabled,
            settings = GameSettings(
                musicEnabled = prefs[Keys.MUSIC_ENABLED] ?: true,
                sfxEnabled = sfxEnabled,
                musicVolume = (prefs[Keys.MUSIC_VOLUME] ?: 0.55f).coerceIn(0f, 1f),
                sfxVolume = (prefs[Keys.SFX_VOLUME] ?: 0.85f).coerceIn(0f, 1f),
                graphicsQuality = graphics,
                fpsTarget = fps,
                swipeSensitivity = sensitivity,
                controlMode = controlMode,
                hapticsEnabled = hapticsEnabled
            ),
            playerXp = xp,
            playerLevel = computedLvl,
            totalRuns = prefs[Keys.TOTAL_RUNS] ?: 0,
            totalDistanceMeters = prefs[Keys.TOTAL_DISTANCE] ?: 0L,
            totalCoinsLifetime = prefs[Keys.TOTAL_COINS_LIFETIME] ?: 0L,
            totalTrainsHoppedLifetime = prefs[Keys.TOTAL_TRAINS_HOPPED] ?: 0,
            totalBoxesOpened = prefs[Keys.TOTAL_BOXES_OPENED] ?: 0,
            totalPowerUpsCollected = prefs[Keys.TOTAL_POWERUPS_COLLECTED] ?: 0,
            totalHoverboardsUsed = prefs[Keys.TOTAL_HOVERBOARDS_USED] ?: 0,
            totalTunnelsEntered = prefs[Keys.TOTAL_TUNNELS_ENTERED] ?: 0,
            dailyStreakDay = prefs[Keys.DAILY_STREAK_DAY] ?: 0,
            lastDailyClaimEpochDay = prefs[Keys.LAST_DAILY_CLAIM_DAY] ?: -1L,
            missionProgress = decodeIntMap(prefs[Keys.MISSION_PROGRESS_JSON]),
            claimedMissionIds = prefs[Keys.CLAIMED_MISSIONS] ?: emptySet(),
            claimedAchievementIds = prefs[Keys.CLAIMED_ACHIEVEMENTS] ?: emptySet()
        )
    }

    suspend fun updateProfile(transform: (GameProfile) -> GameProfile) {
        context.gameDataStore.edit { prefs ->
            val current = readProfile(prefs)
            val next = transform(current)
            val finalLvl = ProgressionCatalog.calculateLevel(next.playerXp)

            prefs[Keys.BEST_SCORE] = next.bestScore
            prefs[Keys.TOTAL_COINS] = next.totalCoins.coerceAtLeast(0)
            prefs[Keys.HOVERBOARDS] = next.hoverboards.coerceAtLeast(0)
            prefs[Keys.STAR_KEYS] = next.keys.coerceAtLeast(0)
            prefs[Keys.MYSTERY_BOXES] = next.mysteryBoxes.coerceAtLeast(0)
            prefs[Keys.MEGA_HEADSTARTS] = next.megaHeadstarts.coerceAtLeast(0)
            prefs[Keys.UNLOCKED_SKINS] = next.unlockedSkinIds
            prefs[Keys.SELECTED_SKIN] = next.selectedSkinId
            prefs[Keys.UNLOCKED_BOARDS] = next.unlockedBoardIds
            prefs[Keys.SELECTED_BOARD] = next.selectedBoardId
            prefs[Keys.UPGRADE_MAGNET] = next.upgrades.magnet.coerceIn(1, 5)
            prefs[Keys.UPGRADE_JETPACK] = next.upgrades.jetpack.coerceIn(1, 5)
            prefs[Keys.UPGRADE_SNEAKERS] = next.upgrades.sneakers.coerceIn(1, 5)
            prefs[Keys.UPGRADE_MULTIPLIER] = next.upgrades.multiplier.coerceIn(1, 5)
            prefs[Keys.CUSTOM_FUR] = next.customConfig.furColor
            prefs[Keys.CUSTOM_OUTFIT] = next.customConfig.outfitColor
            prefs[Keys.CUSTOM_ACCESSORY] = next.customConfig.accessory.name
            prefs[Keys.CUSTOM_PHOTO_URI] = next.customConfig.photoUri ?: ""
            prefs[Keys.SOUND_ENABLED] = next.settings.sfxEnabled
            prefs[Keys.HAPTICS_ENABLED] = next.settings.hapticsEnabled

            prefs[Keys.MUSIC_ENABLED] = next.settings.musicEnabled
            prefs[Keys.MUSIC_VOLUME] = next.settings.musicVolume.coerceIn(0f, 1f)
            prefs[Keys.SFX_VOLUME] = next.settings.sfxVolume.coerceIn(0f, 1f)
            prefs[Keys.GRAPHICS_QUALITY] = next.settings.graphicsQuality.name
            prefs[Keys.FPS_TARGET] = next.settings.fpsTarget.name
            prefs[Keys.SWIPE_SENSITIVITY] = next.settings.swipeSensitivity.name
            prefs[Keys.CONTROL_MODE] = next.settings.controlMode.name

            prefs[Keys.PLAYER_XP] = next.playerXp.coerceAtLeast(0L)
            prefs[Keys.PLAYER_LEVEL] = finalLvl
            prefs[Keys.TOTAL_RUNS] = next.totalRuns
            prefs[Keys.TOTAL_DISTANCE] = next.totalDistanceMeters
            prefs[Keys.TOTAL_COINS_LIFETIME] = next.totalCoinsLifetime
            prefs[Keys.TOTAL_TRAINS_HOPPED] = next.totalTrainsHoppedLifetime
            prefs[Keys.TOTAL_BOXES_OPENED] = next.totalBoxesOpened
            prefs[Keys.TOTAL_POWERUPS_COLLECTED] = next.totalPowerUpsCollected
            prefs[Keys.TOTAL_HOVERBOARDS_USED] = next.totalHoverboardsUsed
            prefs[Keys.TOTAL_TUNNELS_ENTERED] = next.totalTunnelsEntered
            prefs[Keys.DAILY_STREAK_DAY] = next.dailyStreakDay
            prefs[Keys.LAST_DAILY_CLAIM_DAY] = next.lastDailyClaimEpochDay
            prefs[Keys.MISSION_PROGRESS_JSON] = encodeIntMap(next.missionProgress)
            prefs[Keys.CLAIMED_MISSIONS] = next.claimedMissionIds
            prefs[Keys.CLAIMED_ACHIEVEMENTS] = next.claimedAchievementIds
        }
    }

    private fun decodeIntMap(jsonStr: String?): Map<String, Int> {
        if (jsonStr.isNullOrBlank()) return emptyMap()
        return runCatching {
            val obj = JSONObject(jsonStr)
            val map = HashMap<String, Int>()
            val keys = obj.keys()
            while (keys.hasNext()) {
                val k = keys.next()
                map[k] = obj.optInt(k, 0)
            }
            map
        }.getOrDefault(emptyMap())
    }

    private fun encodeIntMap(map: Map<String, Int>): String {
        val obj = JSONObject()
        map.forEach { (k, v) -> obj.put(k, v) }
        return obj.toString()
    }
}
