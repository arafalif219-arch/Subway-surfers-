package com.example.viewmodel

import android.app.Application
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.audio.GameAudioEngine
import com.example.data.AccessoryKind
import com.example.data.ActiveOverlay
import com.example.data.BoxReward
import com.example.data.CatSkin
import com.example.data.ControlMode
import com.example.data.FpsTarget
import com.example.data.GameAction
import com.example.data.GameHudSnapshot
import com.example.data.GamePreferencesRepository
import com.example.data.GameProfile
import com.example.data.GraphicsQuality
import com.example.data.HoverboardStyle
import com.example.data.MissionMetric
import com.example.data.PowerUpKind
import com.example.data.ProgressionCatalog
import com.example.data.RewardKind
import com.example.data.RunSummary
import com.example.data.SwipeSensitivity
import com.example.engine.SubwayGameEngine
import com.example.gl.SubwayWorldRenderer
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream

class GameViewModel(application: Application) : AndroidViewModel(application) {

    private val repo = GamePreferencesRepository(application)
    val audio = GameAudioEngine()

    private val _profile = MutableStateFlow(GameProfile())
    val profile: StateFlow<GameProfile> = _profile.asStateFlow()

    private val _hud = MutableStateFlow(GameHudSnapshot())
    val hud: StateFlow<GameHudSnapshot> = _hud.asStateFlow()

    private val _overlay = MutableStateFlow(ActiveOverlay.NONE)
    val overlay: StateFlow<ActiveOverlay> = _overlay.asStateFlow()

    private val _boxReward = MutableStateFlow<BoxReward?>(null)
    val boxReward: StateFlow<BoxReward?> = _boxReward.asStateFlow()

    val engine: SubwayGameEngine = SubwayGameEngine(
        audio = audio,
        onHudUpdate = { snapshot -> _hud.value = snapshot },
        onRunEnded = { _, _, _ -> /* handled atomically in onRunSummary */ },
        onRunSummary = { summary -> applyRunSummary(summary) }
    )

    val renderer: SubwayWorldRenderer = SubwayWorldRenderer(engine)

    private var lastLoadedPhotoUri: String? = null

    init {
        engine.onConsumeHoverboard = {
            viewModelScope.launch {
                repo.updateProfile { current ->
                    current.copy(
                        hoverboards = (current.hoverboards - 1).coerceAtLeast(0),
                        totalHoverboardsUsed = current.totalHoverboardsUsed + 1,
                        missionProgress = incrementMissionProgress(current.missionProgress, MissionMetric.HOVERBOARDS, 1)
                    )
                }
            }
        }
        engine.onConsumeHeadstart = {
            viewModelScope.launch {
                repo.updateProfile { current ->
                    current.copy(megaHeadstarts = (current.megaHeadstarts - 1).coerceAtLeast(0))
                }
            }
        }

        viewModelScope.launch {
            repo.profileFlow.collectLatest { loaded ->
                _profile.value = loaded
                audio.enabled = loaded.settings.sfxEnabled
                audio.sfxVolume = loaded.settings.sfxVolume
                audio.musicEnabled = loaded.settings.musicEnabled
                audio.musicVolume = loaded.settings.musicVolume
                renderer.applyProfile(loaded)

                val photoUri = loaded.customConfig.photoUri
                if (photoUri != lastLoadedPhotoUri) {
                    lastLoadedPhotoUri = photoUri
                    loadCustomPhotoTexture(photoUri)
                }
            }
        }
    }

    private fun applyRunSummary(summary: RunSummary) {
        viewModelScope.launch {
            repo.updateProfile { current ->
                var mp = current.missionProgress
                mp = incrementMissionProgress(mp, MissionMetric.DISTANCE, summary.distanceMeters)
                mp = incrementMissionProgress(mp, MissionMetric.COINS, summary.coinsEarned)
                mp = incrementMissionProgress(mp, MissionMetric.TRAINS_HOPPED, summary.trainsHopped)
                mp = incrementMissionProgress(mp, MissionMetric.POWER_UPS, summary.powerUpsCollected)
                mp = incrementMissionProgress(mp, MissionMetric.TUNNELS, summary.tunnelsEntered)
                mp = incrementMissionProgress(mp, MissionMetric.RUNS, 1)

                val earnedXp = (summary.distanceMeters / 4L) + (summary.coinsEarned * 2L) +
                    (summary.trainsHopped * 15L) + 25L
                val nextXp = current.playerXp + earnedXp

                current.copy(
                    bestScore = if (summary.isNewBest) summary.score else maxOf(current.bestScore, summary.score),
                    totalCoins = current.totalCoins + summary.coinsEarned,
                    mysteryBoxes = current.mysteryBoxes + summary.mysteryBoxesFound,
                    keys = current.keys + summary.keysFound,
                    playerXp = nextXp,
                    playerLevel = ProgressionCatalog.calculateLevel(nextXp),
                    totalRuns = current.totalRuns + 1,
                    totalDistanceMeters = current.totalDistanceMeters + summary.distanceMeters,
                    totalCoinsLifetime = current.totalCoinsLifetime + summary.coinsEarned,
                    totalTrainsHoppedLifetime = current.totalTrainsHoppedLifetime + summary.trainsHopped,
                    totalPowerUpsCollected = current.totalPowerUpsCollected + summary.powerUpsCollected,
                    totalTunnelsEntered = current.totalTunnelsEntered + summary.tunnelsEntered,
                    missionProgress = mp
                )
            }
        }
    }

    private fun incrementMissionProgress(
        current: Map<String, Int>,
        metric: MissionMetric,
        delta: Int
    ): Map<String, Int> {
        if (delta <= 0) return current
        val next = HashMap(current)
        ProgressionCatalog.missions.filter { it.metric == metric }.forEach { def ->
            val oldVal = next[def.id] ?: 0
            next[def.id] = (oldVal + delta).coerceAtMost(def.target)
        }
        return next
    }

    fun setAppForeground(foreground: Boolean) {
        audio.setForeground(foreground)
    }

    fun onAction(action: GameAction) {
        engine.queueAction(action)
    }

    fun rotateTurntable(deltaDeg: Float) {
        engine.rotateTurntable(deltaDeg)
    }

    fun startGame() {
        _overlay.value = ActiveOverlay.NONE
        engine.setPreviewMode(false)
        engine.startNewRun()
    }

    fun pauseGame() = engine.pauseGame()
    fun resumeGame() = engine.resumeGame()

    fun goHome() {
        _overlay.value = ActiveOverlay.NONE
        engine.returnToTitle()
    }

    fun openCharacters() {
        _overlay.value = ActiveOverlay.CHARACTERS
        engine.setPreviewMode(true)
    }

    fun openHoverboards() {
        _overlay.value = ActiveOverlay.HOVERBOARDS
        engine.setPreviewMode(false)
    }

    fun openShop() {
        _overlay.value = ActiveOverlay.SHOP
        engine.setPreviewMode(false)
    }

    fun openMysteryBoxes() {
        _overlay.value = ActiveOverlay.MYSTERY_BOXES
        engine.setPreviewMode(false)
    }

    fun openMissions() {
        _overlay.value = ActiveOverlay.MISSIONS
        engine.setPreviewMode(false)
    }

    fun openSettings() {
        _overlay.value = ActiveOverlay.SETTINGS
        engine.setPreviewMode(false)
    }

    fun closeOverlay() {
        _overlay.value = ActiveOverlay.NONE
        engine.setPreviewMode(false)
    }

    fun reviveRun() {
        val snap = _profile.value
        if (snap.keys >= 1) {
            viewModelScope.launch {
                repo.updateProfile { current ->
                    if (current.keys >= 1) current.copy(keys = current.keys - 1) else current
                }
                engine.reviveRun()
            }
        } else if (snap.totalCoins >= 50) {
            viewModelScope.launch {
                repo.updateProfile { current ->
                    if (current.totalCoins >= 50) current.copy(totalCoins = current.totalCoins - 50) else current
                }
                engine.reviveRun()
            }
        }
    }

    // === Mystery Box Opening ===
    fun openMysteryBox() {
        if (_profile.value.mysteryBoxes < 1 || _profile.value.keys < 1) return
        val reward = ProgressionCatalog.rollMysteryBoxReward()
        audio.playBoxOpenFanfare()
        _boxReward.value = reward
        viewModelScope.launch {
            repo.updateProfile { current ->
                if (current.mysteryBoxes < 1 || current.keys < 1) return@updateProfile current
                val deducted = current.copy(
                    mysteryBoxes = current.mysteryBoxes - 1,
                    keys = current.keys - 1,
                    totalBoxesOpened = current.totalBoxesOpened + 1,
                    playerXp = current.playerXp + 60L,
                    missionProgress = incrementMissionProgress(current.missionProgress, MissionMetric.BOXES_OPENED, 1)
                )
                ProgressionCatalog.applyReward(deducted, reward.kind, reward.amount, reward.upgradeKind)
            }
        }
    }

    fun dismissBoxReward() {
        _boxReward.value = null
    }

    // === Daily Rewards, Missions & Achievements ===
    fun canClaimDailyReward(profile: GameProfile = _profile.value): Boolean {
        val today = System.currentTimeMillis() / 86_400_000L
        return profile.lastDailyClaimEpochDay != today
    }

    fun claimDailyReward() {
        val today = System.currentTimeMillis() / 86_400_000L
        viewModelScope.launch {
            repo.updateProfile { current ->
                if (current.lastDailyClaimEpochDay == today) return@updateProfile current
                val nextDay = if (current.lastDailyClaimEpochDay == today - 1L) {
                    (current.dailyStreakDay % 7) + 1
                } else {
                    1
                }
                val def = ProgressionCatalog.dailyRewards.getOrElse(nextDay - 1) {
                    ProgressionCatalog.dailyRewards.first()
                }
                audio.playBoxOpenFanfare()
                var updated = current.copy(
                    dailyStreakDay = nextDay,
                    lastDailyClaimEpochDay = today,
                    playerXp = current.playerXp + 80L
                )
                updated = ProgressionCatalog.applyReward(updated, def.kind, def.amount)
                if (nextDay == 7) {
                    updated = updated.copy(keys = updated.keys + 3)
                }
                updated
            }
        }
    }

    fun claimMission(missionId: String) {
        val def = ProgressionCatalog.missions.firstOrNull { it.id == missionId } ?: return
        viewModelScope.launch {
            repo.updateProfile { current ->
                if (missionId in current.claimedMissionIds) return@updateProfile current
                if (ProgressionCatalog.missionValue(current, def) < def.target) return@updateProfile current
                audio.playPowerUp()
                val next = current.copy(
                    claimedMissionIds = current.claimedMissionIds + missionId,
                    playerXp = current.playerXp + def.xpReward
                )
                ProgressionCatalog.applyReward(next, def.rewardKind, def.rewardAmount)
            }
        }
    }

    fun claimAchievement(achievementId: String) {
        val def = ProgressionCatalog.achievements.firstOrNull { it.id == achievementId } ?: return
        viewModelScope.launch {
            repo.updateProfile { current ->
                if (achievementId in current.claimedAchievementIds) return@updateProfile current
                if (ProgressionCatalog.metricValueFromProfile(current, def.metric) < def.target) return@updateProfile current
                audio.playBoxOpenFanfare()
                val next = current.copy(
                    claimedAchievementIds = current.claimedAchievementIds + achievementId,
                    playerXp = current.playerXp + def.xpReward
                )
                ProgressionCatalog.applyReward(next, def.rewardKind, def.rewardAmount)
            }
        }
    }

    // === Store Actions ===
    fun buyHoverboardPack() = buyWithCoins(60) { it.copy(hoverboards = it.hoverboards + 1) }
    fun buyMysteryBox() = buyWithCoins(180) { it.copy(mysteryBoxes = it.mysteryBoxes + 1) }
    fun buyKeyPack() = buyWithCoins(220) { it.copy(keys = it.keys + 2) }
    fun buyHeadstartPack() = buyWithCoins(140) { it.copy(megaHeadstarts = it.megaHeadstarts + 1) }

    private fun buyWithCoins(price: Int, transform: (GameProfile) -> GameProfile) {
        viewModelScope.launch {
            repo.updateProfile { current ->
                if (current.totalCoins >= price) {
                    audio.playCoin()
                    transform(current.copy(totalCoins = current.totalCoins - price))
                } else current
            }
        }
    }

    fun selectOrBuySkin(skin: CatSkin) {
        viewModelScope.launch {
            repo.updateProfile { current ->
                if (skin.id in current.unlockedSkinIds) {
                    current.copy(selectedSkinId = skin.id)
                } else if (current.totalCoins >= skin.price) {
                    audio.playPowerUp()
                    current.copy(
                        totalCoins = current.totalCoins - skin.price,
                        unlockedSkinIds = current.unlockedSkinIds + skin.id,
                        selectedSkinId = skin.id
                    )
                } else current
            }
        }
    }

    fun selectOrBuyBoard(board: HoverboardStyle) {
        viewModelScope.launch {
            repo.updateProfile { current ->
                if (board.id in current.unlockedBoardIds) {
                    current.copy(selectedBoardId = board.id)
                } else if (current.totalCoins >= board.price) {
                    audio.playPowerUp()
                    current.copy(
                        totalCoins = current.totalCoins - board.price,
                        unlockedBoardIds = current.unlockedBoardIds + board.id,
                        selectedBoardId = board.id
                    )
                } else current
            }
        }
    }

    fun upgradePowerUp(kind: PowerUpKind) {
        viewModelScope.launch {
            repo.updateProfile { current ->
                val lvl = current.upgrades.levelFor(kind)
                val cost = current.upgrades.costForNext(kind)
                if (lvl < 5 && current.totalCoins >= cost) {
                    audio.playPowerUp()
                    val nextUpg = when (kind) {
                        PowerUpKind.COIN_MAGNET -> current.upgrades.copy(magnet = lvl + 1)
                        PowerUpKind.JETPACK -> current.upgrades.copy(jetpack = lvl + 1)
                        PowerUpKind.SUPER_SNEAKERS -> current.upgrades.copy(sneakers = lvl + 1)
                        PowerUpKind.MULTIPLIER -> current.upgrades.copy(multiplier = lvl + 1)
                    }
                    current.copy(totalCoins = current.totalCoins - cost, upgrades = nextUpg)
                } else current
            }
        }
    }

    // === Custom Cat Studio (Preserved) ===
    fun selectCustomFur(color: Int) {
        viewModelScope.launch {
            repo.updateProfile { it.copy(selectedSkinId = "custom", customConfig = it.customConfig.copy(furColor = color)) }
        }
    }

    fun selectCustomOutfit(color: Int) {
        viewModelScope.launch {
            repo.updateProfile { it.copy(selectedSkinId = "custom", customConfig = it.customConfig.copy(outfitColor = color)) }
        }
    }

    fun selectCustomAccessory(accessory: AccessoryKind) {
        viewModelScope.launch {
            repo.updateProfile { it.copy(selectedSkinId = "custom", customConfig = it.customConfig.copy(accessory = accessory)) }
        }
    }

    fun importCustomPhoto(uri: Uri) {
        viewModelScope.launch {
            val savedPath = withContext(Dispatchers.IO) { copyAndResizePhotoToInternal(uri) } ?: return@launch
            audio.playPowerUp()
            repo.updateProfile { it.copy(selectedSkinId = "custom", customConfig = it.customConfig.copy(photoUri = savedPath)) }
        }
    }

    fun clearCustomPhoto() {
        viewModelScope.launch {
            withContext(Dispatchers.IO) {
                val prev = _profile.value.customConfig.photoUri
                if (prev != null && prev.startsWith(getApplication<Application>().filesDir.absolutePath)) {
                    runCatching { File(prev).delete() }
                }
            }
            repo.updateProfile { it.copy(customConfig = it.customConfig.copy(photoUri = null)) }
        }
    }

    // === Settings Actions ===
    fun toggleMusic() {
        viewModelScope.launch {
            repo.updateProfile { it.copy(settings = it.settings.copy(musicEnabled = !it.settings.musicEnabled)) }
        }
    }

    fun setMusicVolume(volume: Float) {
        audio.musicVolume = volume.coerceIn(0f, 1f)
        viewModelScope.launch {
            repo.updateProfile { it.copy(settings = it.settings.copy(musicVolume = volume.coerceIn(0f, 1f))) }
        }
    }

    fun toggleSound() {
        viewModelScope.launch {
            repo.updateProfile {
                val next = !it.settings.sfxEnabled
                it.copy(soundEnabled = next, settings = it.settings.copy(sfxEnabled = next))
            }
        }
    }

    fun setSfxVolume(volume: Float) {
        audio.sfxVolume = volume.coerceIn(0f, 1f)
        viewModelScope.launch {
            repo.updateProfile { it.copy(settings = it.settings.copy(sfxVolume = volume.coerceIn(0f, 1f))) }
        }
    }

    fun toggleHaptics() {
        viewModelScope.launch {
            repo.updateProfile {
                val next = !it.settings.hapticsEnabled
                it.copy(hapticsEnabled = next, settings = it.settings.copy(hapticsEnabled = next))
            }
        }
    }

    fun setGraphicsQuality(quality: GraphicsQuality) {
        viewModelScope.launch {
            repo.updateProfile { it.copy(settings = it.settings.copy(graphicsQuality = quality)) }
        }
    }

    fun setFpsTarget(target: FpsTarget) {
        viewModelScope.launch {
            repo.updateProfile { it.copy(settings = it.settings.copy(fpsTarget = target)) }
        }
    }

    fun setSwipeSensitivity(sensitivity: SwipeSensitivity) {
        viewModelScope.launch {
            repo.updateProfile { it.copy(settings = it.settings.copy(swipeSensitivity = sensitivity)) }
        }
    }

    fun setControlMode(mode: ControlMode) {
        viewModelScope.launch {
            repo.updateProfile { it.copy(settings = it.settings.copy(controlMode = mode)) }
        }
    }

    private fun copyAndResizePhotoToInternal(uri: Uri): String? {
        return runCatching {
            val ctx = getApplication<Application>()
            val raw = ctx.contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it) } ?: return null
            val side = minOf(raw.width, raw.height)
            val xOff = (raw.width - side) / 2
            val yOff = (raw.height - side) / 2
            val square = Bitmap.createBitmap(raw, xOff, yOff, side, side)
            val scaled = Bitmap.createScaledBitmap(square, 256, 256, true)
            val outFile = File(ctx.filesDir, "custom_cat_photo.png")
            FileOutputStream(outFile).use { scaled.compress(Bitmap.CompressFormat.PNG, 92, it) }
            if (square !== raw) square.recycle()
            raw.recycle()
            scaled.recycle()
            outFile.absolutePath
        }.getOrNull()
    }

    private fun loadCustomPhotoTexture(path: String?) {
        viewModelScope.launch {
            val bmp = withContext(Dispatchers.IO) {
                if (path.isNullOrBlank()) null
                else runCatching {
                    val file = File(path)
                    if (file.exists()) BitmapFactory.decodeFile(file.absolutePath) else null
                }.getOrNull()
            }
            renderer.setCustomPhotoBitmap(bmp)
        }
    }

    override fun onCleared() {
        super.onCleared()
        audio.release()
    }
}
