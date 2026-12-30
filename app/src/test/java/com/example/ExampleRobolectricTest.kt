package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.audio.GameAudioEngine
import com.example.data.BiomeKind
import com.example.data.CollectibleEntity
import com.example.data.CollectibleKind
import com.example.data.ControlMode
import com.example.data.FpsTarget
import com.example.data.GameAction
import com.example.data.GameCatalog
import com.example.data.GameHudSnapshot
import com.example.data.GamePhase
import com.example.data.GamePreferencesRepository
import com.example.data.GameProfile
import com.example.data.GameSettings
import com.example.data.GraphicsQuality
import com.example.data.PowerUpKind
import com.example.data.ProgressionCatalog
import com.example.data.RewardKind
import com.example.data.SwipeSensitivity
import com.example.engine.SubwayGameEngine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import kotlin.random.Random

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ExampleRobolectricTest {

    @Test
    fun `read string from context`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val appName = context.getString(R.string.app_name)
        assertTrue("Expected non-blank app_name", appName.isNotBlank())
    }

    @Test
    fun `catalog preserves original cats and includes new characters and boards`() {
        val ids = GameCatalog.skins.map { it.id }.toSet()
        assertTrue(ids.containsAll(setOf("ginger", "ninja", "cyber", "calico", "royal", "custom")))
        assertTrue(ids.containsAll(setOf("metro_skater", "hoodie_kid", "street_runner", "beanie_girl", "tank_sprinter", "shinobi_pro", "graffiti_rebel", "bug_buddy")))

        val boardIds = GameCatalog.hoverboards.map { it.id }.toSet()
        assertTrue(boardIds.containsAll(setOf("classic", "turbo_stripe", "thunder", "emerald_glide", "magma", "gold")))
    }

    @Test
    fun `progression catalog level math and mystery box reward application`() {
        assertEquals(1, ProgressionCatalog.calculateLevel(0L))
        assertEquals(2, ProgressionCatalog.calculateLevel(200L))
        val (inLvl, needed) = ProgressionCatalog.xpIntoCurrentLevel(250L)
        assertEquals(50L, inLvl)
        assertTrue(needed > 200L)

        val rng = Random(42)
        val reward = ProgressionCatalog.rollMysteryBoxReward(rng)
        assertNotNull(reward.title)

        val base = GameProfile(totalCoins = 100, keys = 1, hoverboards = 2, megaHeadstarts = 0, mysteryBoxes = 1)
        assertEquals(350, ProgressionCatalog.applyReward(base, RewardKind.COINS, 250).totalCoins)
        assertEquals(3, ProgressionCatalog.applyReward(base, RewardKind.KEYS, 2).keys)
        assertEquals(5, ProgressionCatalog.applyReward(base, RewardKind.HOVERBOARDS, 3).hoverboards)
        assertEquals(2, ProgressionCatalog.applyReward(base, RewardKind.HEADSTART, 2).megaHeadstarts)
        assertEquals(3, ProgressionCatalog.applyReward(base, RewardKind.MYSTERY_BOX, 2).mysteryBoxes)
        assertEquals(2, ProgressionCatalog.applyReward(base, RewardKind.POWER_UPGRADE, 1, PowerUpKind.JETPACK).upgrades.jetpack)
    }

    @Test
    fun `engine handles mega headstart biome cycling and collectibles`() {
        var latestHud = GameHudSnapshot()
        var headstartsConsumed = 0
        val audio = GameAudioEngine().apply { enabled = false; musicEnabled = false }
        val engine = SubwayGameEngine(
            audio = audio,
            onHudUpdate = { latestHud = it },
            onRunEnded = { _, _, _ -> }
        ).apply {
            onConsumeHeadstart = { headstartsConsumed++ }
            availableHeadstarts = 2
            availableHoverboards = 2
        }

        engine.startNewRun()
        engine.step(0.016f)
        assertEquals(GamePhase.PLAYING, latestHud.phase)
        assertTrue("Headstart offer should be available at start", latestHud.headstartOfferAvailable)

        // Activate Mega Headstart and step simulation so smooth climb reaches sky altitude
        engine.queueAction(GameAction.ACTIVATE_HEADSTART)
        repeat(20) { engine.step(0.03f) }
        assertEquals(1, headstartsConsumed)
        assertTrue(latestHud.headstartActive)
        assertTrue("Player should fly high during headstart", engine.playerY > 4f)

        // Step past headstart duration and verify safe return to ground/normal run
        repeat(180) { engine.step(0.03f) }
        assertFalse(latestHud.headstartActive)
        assertTrue(latestHud.distanceMeters > 0)

        // Verify Mystery Box, Star Key, and Coin Bag pickup directly
        engine.collectibles.clear()
        engine.collectibles.add(CollectibleEntity(CollectibleKind.MYSTERY_BOX, lane = engine.targetLane, y = engine.playerY, z = 0f))
        engine.collectibles.add(CollectibleEntity(CollectibleKind.STAR_KEY, lane = engine.targetLane, y = engine.playerY, z = 0f))
        engine.collectibles.add(CollectibleEntity(CollectibleKind.COIN_BAG, lane = engine.targetLane, y = engine.playerY, z = 0f))
        engine.step(0.016f)
        assertEquals(1, latestHud.runMysteryBoxes)
        assertEquals(1, latestHud.runKeys)
        assertEquals(1, latestHud.runCoinBags)
        assertTrue(latestHud.runCoins >= 15)
    }

    @Test
    fun `preferences repository persists new inventory settings and missions`() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val repo = GamePreferencesRepository(context)
        repo.updateProfile { current ->
            current.copy(
                keys = 7,
                mysteryBoxes = 4,
                megaHeadstarts = 3,
                playerXp = 450L,
                playerLevel = ProgressionCatalog.calculateLevel(450L),
                settings = GameSettings(
                    musicEnabled = false,
                    sfxEnabled = true,
                    musicVolume = 0.25f,
                    sfxVolume = 0.70f,
                    graphicsQuality = GraphicsQuality.MEDIUM,
                    fpsTarget = FpsTarget.FPS_30,
                    swipeSensitivity = SwipeSensitivity.HIGH,
                    controlMode = ControlMode.SWIPE_AND_BUTTONS,
                    hapticsEnabled = false
                ),
                missionProgress = mapOf("m_coins_50" to 42),
                claimedMissionIds = setOf("m_runs_3"),
                claimedAchievementIds = setOf("a_first_run")
            )
        }
        val reloaded = repo.profileFlow.first()
        assertEquals(7, reloaded.keys)
        assertEquals(4, reloaded.mysteryBoxes)
        assertEquals(3, reloaded.megaHeadstarts)
        assertEquals(450L, reloaded.playerXp)
        assertEquals(false, reloaded.settings.musicEnabled)
        assertEquals(0.25f, reloaded.settings.musicVolume, 0.01f)
        assertEquals(GraphicsQuality.MEDIUM, reloaded.settings.graphicsQuality)
        assertEquals(FpsTarget.FPS_30, reloaded.settings.fpsTarget)
        assertEquals(SwipeSensitivity.HIGH, reloaded.settings.swipeSensitivity)
        assertEquals(ControlMode.SWIPE_AND_BUTTONS, reloaded.settings.controlMode)
        assertEquals(false, reloaded.settings.hapticsEnabled)
        assertEquals(42, reloaded.missionProgress["m_coins_50"])
        assertTrue("m_runs_3" in reloaded.claimedMissionIds)
        assertTrue("a_first_run" in reloaded.claimedAchievementIds)
    }
}
