package com.example

import android.os.Bundle
import android.view.HapticFeedbackConstants
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.ActiveOverlay
import com.example.data.GameAction
import com.example.data.GamePhase
import com.example.data.HapticKind
import com.example.data.ProgressionCatalog
import com.example.ui.boxes.BoxRewardDialog
import com.example.ui.boxes.MysteryBoxOverlay
import com.example.ui.game.ActiveHudOverlay
import com.example.ui.game.PauseOverlay
import com.example.ui.game.SubwaySurfaceView
import com.example.ui.gameover.GameOverOverlay
import com.example.ui.menu.TitleOverlay
import com.example.ui.missions.MissionsOverlay
import com.example.ui.settings.SettingsOverlay
import com.example.ui.shop.CharacterStudioOverlay
import com.example.ui.shop.HoverboardsOverlay
import com.example.ui.shop.ShopOverlay
import com.example.ui.theme.MyApplicationTheme
import com.example.viewmodel.GameViewModel

class MainActivity : ComponentActivity() {

    private val viewModel: GameViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        WindowCompat.getInsetsController(window, window.decorView).apply {
            isAppearanceLightStatusBars = false
            isAppearanceLightNavigationBars = false
        }

        setContent {
            MyApplicationTheme {
                val profile by viewModel.profile.collectAsStateWithLifecycle()
                val hud by viewModel.hud.collectAsStateWithLifecycle()
                val overlay by viewModel.overlay.collectAsStateWithLifecycle()
                val boxReward by viewModel.boxReward.collectAsStateWithLifecycle()
                val view = LocalView.current

                val dailyReady = viewModel.canClaimDailyReward(profile)
                val claimableMissionsCount = ProgressionCatalog.missions.count { def ->
                    def.id !in profile.claimedMissionIds && ProgressionCatalog.missionValue(profile, def) >= def.target
                } + ProgressionCatalog.achievements.count { def ->
                    def.id !in profile.claimedAchievementIds &&
                        ProgressionCatalog.metricValueFromProfile(profile, def.metric) >= def.target
                }

                // Tactile haptic feedback pulse on swipe, coin, power-up, box, stumble & crash
                LaunchedEffect(hud.lastHapticEventId) {
                    if (!profile.settings.hapticsEnabled || hud.lastHapticEventId == 0L) return@LaunchedEffect
                    val constant = when (hud.lastHapticKind) {
                        HapticKind.SWIPE -> HapticFeedbackConstants.CLOCK_TICK
                        HapticKind.COIN -> HapticFeedbackConstants.KEYBOARD_TAP
                        HapticKind.POWER_UP, HapticKind.BOX -> HapticFeedbackConstants.CONFIRM
                        HapticKind.STUMBLE, HapticKind.CRASH -> HapticFeedbackConstants.LONG_PRESS
                        HapticKind.NONE -> return@LaunchedEffect
                    }
                    view.performHapticFeedback(constant)
                }

                // Back button pauses active play cleanly
                BackHandler(enabled = hud.phase == GamePhase.PLAYING && overlay == ActiveOverlay.NONE && boxReward == null) {
                    viewModel.pauseGame()
                }

                Box(modifier = Modifier.fillMaxSize()) {
                    // Always-live full-bleed OpenGL ES 2.0 3D Subway World!
                    SubwaySurfaceView(
                        renderer = viewModel.renderer,
                        isPlaying = hud.phase == GamePhase.PLAYING && overlay == ActiveOverlay.NONE,
                        isPreviewMode = overlay == ActiveOverlay.CHARACTERS,
                        swipeSensitivity = profile.settings.swipeSensitivity,
                        onAction = viewModel::onAction,
                        onRotatePreview = viewModel::rotateTurntable,
                        onForegroundChanged = viewModel::setAppForeground
                    )

                    // Foreground UI Overlays
                    when (overlay) {
                        ActiveOverlay.CHARACTERS -> {
                            CharacterStudioOverlay(
                                profile = profile,
                                onSelectOrBuySkin = viewModel::selectOrBuySkin,
                                onCustomFur = viewModel::selectCustomFur,
                                onCustomOutfit = viewModel::selectCustomOutfit,
                                onCustomAccessory = viewModel::selectCustomAccessory,
                                onImportPhoto = viewModel::importCustomPhoto,
                                onClearPhoto = viewModel::clearCustomPhoto,
                                onClose = viewModel::closeOverlay
                            )
                        }

                        ActiveOverlay.HOVERBOARDS -> {
                            HoverboardsOverlay(
                                profile = profile,
                                onBuyHoverboardPack = viewModel::buyHoverboardPack,
                                onSelectOrBuyBoard = viewModel::selectOrBuyBoard,
                                onClose = viewModel::closeOverlay
                            )
                        }

                        ActiveOverlay.SHOP -> {
                            ShopOverlay(
                                profile = profile,
                                onBuyHoverboardPack = viewModel::buyHoverboardPack,
                                onBuyMysteryBox = viewModel::buyMysteryBox,
                                onBuyKeyPack = viewModel::buyKeyPack,
                                onBuyHeadstartPack = viewModel::buyHeadstartPack,
                                onSelectOrBuySkin = viewModel::selectOrBuySkin,
                                onSelectOrBuyBoard = viewModel::selectOrBuyBoard,
                                onUpgradePowerUp = viewModel::upgradePowerUp,
                                onClose = viewModel::closeOverlay
                            )
                        }

                        ActiveOverlay.MYSTERY_BOXES -> {
                            MysteryBoxOverlay(
                                profile = profile,
                                onOpenBox = viewModel::openMysteryBox,
                                onBuyBox = viewModel::buyMysteryBox,
                                onBuyKeyPack = viewModel::buyKeyPack,
                                onClose = viewModel::closeOverlay
                            )
                        }

                        ActiveOverlay.MISSIONS -> {
                            MissionsOverlay(
                                profile = profile,
                                dailyReady = dailyReady,
                                onClaimDaily = viewModel::claimDailyReward,
                                onClaimMission = viewModel::claimMission,
                                onClaimAchievement = viewModel::claimAchievement,
                                onClose = viewModel::closeOverlay
                            )
                        }

                        ActiveOverlay.SETTINGS -> {
                            SettingsOverlay(
                                settings = profile.settings,
                                onToggleMusic = viewModel::toggleMusic,
                                onMusicVolume = viewModel::setMusicVolume,
                                onToggleSfx = viewModel::toggleSound,
                                onSfxVolume = viewModel::setSfxVolume,
                                onToggleHaptics = viewModel::toggleHaptics,
                                onGraphicsQuality = viewModel::setGraphicsQuality,
                                onFpsTarget = viewModel::setFpsTarget,
                                onSwipeSensitivity = viewModel::setSwipeSensitivity,
                                onControlMode = viewModel::setControlMode,
                                onClose = viewModel::closeOverlay
                            )
                        }

                        ActiveOverlay.NONE -> {
                            when (hud.phase) {
                                GamePhase.TITLE -> {
                                    TitleOverlay(
                                        profile = profile,
                                        dailyReady = dailyReady,
                                        claimableMissionsCount = claimableMissionsCount,
                                        onPlay = viewModel::startGame,
                                        onOpenCharacters = viewModel::openCharacters,
                                        onOpenHoverboards = viewModel::openHoverboards,
                                        onOpenShop = viewModel::openShop,
                                        onOpenMysteryBoxes = viewModel::openMysteryBoxes,
                                        onOpenMissions = viewModel::openMissions,
                                        onOpenSettings = viewModel::openSettings
                                    )
                                }

                                GamePhase.PLAYING, GamePhase.COUNTDOWN -> {
                                    ActiveHudOverlay(
                                        hud = hud,
                                        hoverboardInventory = profile.hoverboards,
                                        headstartInventory = profile.megaHeadstarts,
                                        controlMode = profile.settings.controlMode,
                                        onPause = viewModel::pauseGame,
                                        onActivateHoverboard = {
                                            viewModel.onAction(GameAction.ACTIVATE_HOVERBOARD)
                                        },
                                        onActivateHeadstart = {
                                            viewModel.onAction(GameAction.ACTIVATE_HEADSTART)
                                        },
                                        onAction = viewModel::onAction
                                    )
                                }

                                GamePhase.PAUSED -> {
                                    ActiveHudOverlay(
                                        hud = hud,
                                        hoverboardInventory = profile.hoverboards,
                                        headstartInventory = profile.megaHeadstarts,
                                        controlMode = profile.settings.controlMode,
                                        onPause = viewModel::resumeGame,
                                        onActivateHoverboard = {}
                                    )
                                    PauseOverlay(
                                        soundEnabled = profile.settings.sfxEnabled,
                                        onToggleSound = viewModel::toggleSound,
                                        onResume = viewModel::resumeGame,
                                        onRestart = viewModel::startGame,
                                        onHome = viewModel::goHome
                                    )
                                }

                                GamePhase.GAME_OVER -> {
                                    GameOverOverlay(
                                        hud = hud,
                                        totalCoins = profile.totalCoins,
                                        totalBoxes = profile.mysteryBoxes,
                                        totalKeys = profile.keys,
                                        bestScore = profile.bestScore,
                                        onOpenMysteryBox = viewModel::openMysteryBox,
                                        onRevive = viewModel::reviveRun,
                                        onPlayAgain = viewModel::startGame,
                                        onHome = viewModel::goHome
                                    )
                                }
                            }
                        }
                    }

                    // Celebration reward modal on top of Mystery Boxes or Game Over screen
                    boxReward?.let { reward ->
                        BoxRewardDialog(
                            reward = reward,
                            onDismiss = viewModel::dismissBoxReward
                        )
                    }
                }
            }
        }
    }
}
