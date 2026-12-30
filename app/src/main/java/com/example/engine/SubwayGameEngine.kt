package com.example.engine

import com.example.audio.GameAudioEngine
import com.example.data.ActivePowerUpStatus
import com.example.data.BiomeKind
import com.example.data.CoinEntity
import com.example.data.CollectibleEntity
import com.example.data.CollectibleKind
import com.example.data.GameAction
import com.example.data.GameHudSnapshot
import com.example.data.GamePhase
import com.example.data.GraphicsQuality
import com.example.data.HapticKind
import com.example.data.ObstacleEntity
import com.example.data.ObstacleKind
import com.example.data.ParticleEntity
import com.example.data.PowerUpEntity
import com.example.data.PowerUpKind
import com.example.data.RunSummary
import com.example.data.TrainLivery
import com.example.data.UpgradeLevels
import java.util.concurrent.ConcurrentLinkedQueue
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin
import kotlin.random.Random

/**
 * Fixed-timestep 3D endless runner simulation. Runs directly on the GL render thread
 * for locked smooth playback, zero race conditions, and crisp arcade responsiveness.
 */
class SubwayGameEngine(
    private val audio: GameAudioEngine,
    private val onHudUpdate: (GameHudSnapshot) -> Unit,
    private val onRunEnded: (score: Long, coinsEarned: Int, isNewBest: Boolean) -> Unit,
    private val onRunSummary: ((RunSummary) -> Unit)? = null
) {
    companion object {
        const val LANE_WIDTH = 2.65f
        const val TRAIN_HEIGHT = 2.55f
        const val TRAIN_WIDTH = 2.22f
        const val BARRIER_LOW_HEIGHT = 1.15f
        const val BARRIER_HIGH_CLEARANCE = 1.15f
        const val BARRIER_FULL_HEIGHT = 2.1f
        const val JETPACK_ALTITUDE = 5.8f
        const val HEADSTART_ALTITUDE = 6.4f
        const val HEADSTART_DURATION = 4.8f
        const val HEADSTART_OFFER_WINDOW = 5.0f
        const val BIOME_SEGMENT_METERS = 95f
        const val BASE_SPEED = 21.0f
        const val MAX_SPEED = 42.0f
        const val GRAVITY = 42.0f
        const val JUMP_VEL = 15.2f
        const val SUPER_JUMP_VEL = 20.6f
        const val FAST_DROP_VEL = -32.0f
    }

    private val actionQueue = ConcurrentLinkedQueue<GameAction>()
    private val commandQueue = ConcurrentLinkedQueue<() -> Unit>()

    @Volatile var bestScore: Long = 0L
    @Volatile var availableHoverboards: Int = 3
    @Volatile var availableHeadstarts: Int = 1
    @Volatile var upgrades: UpgradeLevels = UpgradeLevels()
    @Volatile var graphicsQuality: GraphicsQuality = GraphicsQuality.HIGH
    @Volatile var onConsumeHoverboard: (() -> Unit)? = null
    @Volatile var onConsumeHeadstart: (() -> Unit)? = null

    var phase: GamePhase = GamePhase.TITLE
        private set
    var worldScrollOffset: Float = 0f
        private set
    var runTime: Float = 0f
        private set
    var activeRunTime: Float = 0f
        private set
    var speed: Float = 0f
        private set
    var currentBiome: BiomeKind = BiomeKind.CITY_STREET
        private set

    // Player state
    var targetLane: Int = 0
        private set
    var playerX: Float = 0f
        private set
    var playerPrevX: Float = 0f
        private set
    var playerY: Float = 0f
        private set
    var groundY: Float = 0f
        private set
    private var playerVy: Float = 0f
    var isGrounded: Boolean = true
        private set
    var rollTimer: Float = 0f
        private set
    var rollAngle: Float = 0f
        private set
    var laneTilt: Float = 0f
        private set
    var stridePhase: Float = 0f
        private set
    var squashY: Float = 1f
        private set
    var stumbleTimer: Float = 0f
        private set
    var invulnTimer: Float = 0f
        private set
    var cameraShake: Float = 0f
        private set
    var camHeightOffset: Float = 0f
        private set
    var camSpeedZoom: Float = 0f
        private set
    var titleTransition: Float = 0f
        private set
    var isPreviewMode: Boolean = false
        private set
    var turntableYaw: Float = 165f
        private set

    // Chaser (Inspector + Guard Dog)
    var policeZ: Float = 4.6f
        private set
    var policeX: Float = 0f
        private set
    var policeStride: Float = 0f
        private set
    var policeAlert: Float = 0f
        private set

    // Active power-ups, hoverboard & Mega Headstart
    var hoverboardTimer: Float = 0f
        private set
    var headstartTimer: Float = 0f
        private set
    private var wasJetpacking = false
    private val powerUpTimers = HashMap<PowerUpKind, Float>()
    private val powerUpTotals = HashMap<PowerUpKind, Float>()

    // Score & run stats
    var scoreFloat: Double = 0.0
        private set
    var runCoins: Int = 0
        private set
    var runMysteryBoxes: Int = 0
        private set
    var runKeys: Int = 0
        private set
    var runCoinBags: Int = 0
        private set
    var distanceMeters: Float = 0f
        private set
    var trainsHopped: Int = 0
        private set
    var powerUpsCollected: Int = 0
        private set
    var hoverboardsUsed: Int = 0
        private set
    var tunnelsEntered: Int = 0
        private set
    var deathReason: String = "BUSTED"
        private set
    private var isNewBest = false
    private var canRevive = true
    private var countdownTimer = 0f
    private var lastCountdownDigit = 4

    // Input buffer
    private var bufferedAction: GameAction? = null
    private var bufferTimer = 0f
    private var coyoteTimer = 0f

    // Active world objects
    val obstacles = ArrayList<ObstacleEntity>(48)
    val coins = ArrayList<CoinEntity>(220)
    val powerUps = ArrayList<PowerUpEntity>(14)
    val collectibles = ArrayList<CollectibleEntity>(14)
    val particles = Array(110) { ParticleEntity() }
    private var nextSpawnZ = -34f
    private var chunkCount = 0
    private var hudEmitAccum = 0f
    private var jetpackParticleAccum = 0f
    private var dustParticleAccum = 0f
    private var hapticEventCounter = 0L
    private var lastHapticKind = HapticKind.NONE

    init {
        populateTitleWorld()
    }

    fun queueAction(action: GameAction) {
        actionQueue.offer(action)
    }

    fun startNewRun() {
        commandQueue.offer {
            resetRunState()
            phase = GamePhase.PLAYING
            audio.playPoliceWhistle()
            emitHudNow()
        }
    }

    fun pauseGame() {
        commandQueue.offer {
            if (phase == GamePhase.PLAYING || phase == GamePhase.COUNTDOWN) {
                phase = GamePhase.PAUSED
                emitHudNow()
            }
        }
    }

    fun resumeGame() {
        commandQueue.offer {
            if (phase == GamePhase.PAUSED) {
                phase = GamePhase.COUNTDOWN
                countdownTimer = 2.6f
                lastCountdownDigit = 4
                emitHudNow()
            }
        }
    }

    fun returnToTitle() {
        commandQueue.offer {
            phase = GamePhase.TITLE
            isPreviewMode = false
            currentBiome = BiomeKind.CITY_STREET
            populateTitleWorld()
            emitHudNow()
        }
    }

    fun setPreviewMode(enabled: Boolean) {
        commandQueue.offer {
            isPreviewMode = enabled
            if (enabled) {
                turntableYaw = 180f
            }
        }
    }

    fun rotateTurntable(deltaDeg: Float) {
        turntableYaw += deltaDeg
    }

    fun reviveRun() {
        commandQueue.offer {
            if (phase == GamePhase.GAME_OVER && canRevive) {
                canRevive = false
                phase = GamePhase.PLAYING
                invulnTimer = 2.8f
                stumbleTimer = 0f
                policeZ = 5.4f
                playerVy = 0f
                isGrounded = true
                if (playerY < groundY) playerY = groundY
                obstacles.removeAll { it.z > -28f && it.z < 12f }
                spawnBurst(playerX, playerY + 1.1f, 0f, 0f, 0.83f, 1f, 22, 9f)
                audio.playPowerUp()
                triggerHaptic(HapticKind.POWER_UP)
                emitHudNow()
            }
        }
    }

    fun hasPowerUp(kind: PowerUpKind): Boolean = (powerUpTimers[kind] ?: 0f) > 0f
    fun hasHoverboard(): Boolean = hoverboardTimer > 0f
    fun isAirborneBoost(): Boolean = hasPowerUp(PowerUpKind.JETPACK) || headstartTimer > 0f

    private fun resetRunState() {
        runTime = 0f
        activeRunTime = 0f
        speed = BASE_SPEED
        currentBiome = BiomeKind.CITY_STREET
        targetLane = 0
        playerX = 0f
        playerPrevX = 0f
        playerY = 0f
        groundY = 0f
        playerVy = 0f
        isGrounded = true
        rollTimer = 0f
        rollAngle = 0f
        laneTilt = 0f
        stridePhase = 0f
        squashY = 1f
        stumbleTimer = 0f
        invulnTimer = 0f
        cameraShake = 0f
        policeZ = 3.2f
        policeX = 0f
        policeAlert = 0.8f
        hoverboardTimer = 0f
        headstartTimer = 0f
        wasJetpacking = false
        powerUpTimers.clear()
        powerUpTotals.clear()
        scoreFloat = 0.0
        runCoins = 0
        runMysteryBoxes = 0
        runKeys = 0
        runCoinBags = 0
        distanceMeters = 0f
        trainsHopped = 0
        powerUpsCollected = 0
        hoverboardsUsed = 0
        tunnelsEntered = 0
        deathReason = "BUSTED"
        isNewBest = false
        canRevive = true
        bufferedAction = null
        bufferTimer = 0f
        coyoteTimer = 0f
        obstacles.clear()
        coins.clear()
        powerUps.clear()
        collectibles.clear()
        particles.forEach { it.active = false }
        chunkCount = 0
        nextSpawnZ = -34f

        spawnCoinLine(0, -14f, 6, 2.2f, 0.75f)
        repeat(4) { spawnNextChunk() }
    }

    private fun populateTitleWorld() {
        speed = 0f
        targetLane = 0
        playerX = 0f
        playerY = 0f
        groundY = 0f
        isGrounded = true
        rollTimer = 0f
        stumbleTimer = 0f
        hoverboardTimer = 0f
        headstartTimer = 0f
        powerUpTimers.clear()
        policeZ = 4.2f
        policeX = -1.2f
        obstacles.clear()
        coins.clear()
        powerUps.clear()
        collectibles.clear()
        particles.forEach { it.active = false }

        obstacles.add(
            ObstacleEntity(ObstacleKind.PARKED_TRAIN, -1, -24f, 16f, TRAIN_HEIGHT, livery = TrainLivery.EMERALD)
        )
        obstacles.add(
            ObstacleEntity(ObstacleKind.RAMP_TRAIN, 1, -30f, 16f, TRAIN_HEIGHT, livery = TrainLivery.BLUE, hasRamp = true)
        )
        obstacles.add(
            ObstacleEntity(ObstacleKind.PARKED_TRAIN, 0, -56f, 16f, TRAIN_HEIGHT, livery = TrainLivery.CRIMSON)
        )
        spawnCoinLine(0, -12f, 7, 2.2f, 0.75f)
        spawnCoinLine(1, -18f, 6, 2.2f, 0.75f)
        collectibles.add(CollectibleEntity(CollectibleKind.MYSTERY_BOX, -1, 1.05f, -13f))
    }

    fun step(rawDt: Float) {
        while (true) {
            val cmd = commandQueue.poll() ?: break
            cmd()
        }

        val dt = rawDt.coerceIn(0.001f, 0.05f)
        runTime += dt

        val targetTrans = if (phase == GamePhase.TITLE) 0f else 1f
        titleTransition += (targetTrans - titleTransition) * min(1f, dt * 4.5f)
        cameraShake = max(0f, cameraShake - dt * 2.8f)

        updateParticles(dt)

        when (phase) {
            GamePhase.TITLE -> {
                stridePhase += dt * 4.2f
                policeStride += dt * 3.2f
                if (isPreviewMode) {
                    turntableYaw += dt * 10f
                }
                worldScrollOffset += dt * 0.25f
                camHeightOffset += (0f - camHeightOffset) * min(1f, dt * 5f)
                camSpeedZoom += (0f - camSpeedZoom) * min(1f, dt * 5f)
                return
            }

            GamePhase.PAUSED -> {
                drainActionsUnused()
                return
            }

            GamePhase.COUNTDOWN -> {
                drainActionsUnused()
                countdownTimer -= dt
                val digit = when {
                    countdownTimer > 1.7f -> 3
                    countdownTimer > 0.85f -> 2
                    countdownTimer > 0.1f -> 1
                    else -> 0
                }
                if (digit != lastCountdownDigit) {
                    lastCountdownDigit = digit
                    audio.playCountdownTick(go = digit == 0)
                    emitHudNow()
                }
                if (countdownTimer <= 0f) {
                    phase = GamePhase.PLAYING
                    emitHudNow()
                }
                return
            }

            GamePhase.GAME_OVER -> {
                drainActionsUnused()
                stridePhase += dt * 3.5f
                policeStride += dt * 5.0f
                policeZ += (1.9f - policeZ) * min(1f, dt * 4f)
                policeX += (playerX - policeX) * min(1f, dt * 4f)
                return
            }

            GamePhase.PLAYING -> Unit
        }

        // === ACTIVE GAMEPLAY STEP ===
        activeRunTime += dt
        val speedBoost = when {
            headstartTimer > 0f -> 2.15f
            hasPowerUp(PowerUpKind.JETPACK) -> 1.55f
            else -> 1f
        }
        val targetBaseSpeed = (BASE_SPEED + (distanceMeters * 0.0115f)).coerceAtMost(MAX_SPEED)
        val stumbleFactor = if (stumbleTimer > 0f) 0.72f else 1f
        speed += (targetBaseSpeed * speedBoost * stumbleFactor - speed) * min(1f, dt * 4.5f)

        val deltaZ = speed * dt
        worldScrollOffset += deltaZ
        distanceMeters += deltaZ * 0.55f

        // Smooth biome progression every BIOME_SEGMENT_METERS
        val biomeList = BiomeKind.values()
        val biomeIdx = (distanceMeters / BIOME_SEGMENT_METERS).toInt() % biomeList.size
        val nextBiome = biomeList[biomeIdx]
        if (nextBiome != currentBiome) {
            currentBiome = nextBiome
            if (nextBiome == BiomeKind.TUNNEL) {
                tunnelsEntered += 1
            }
        }

        val mult = if (hasPowerUp(PowerUpKind.MULTIPLIER)) 2 else 1
        scoreFloat += deltaZ * 0.9f * mult

        // Decay timers
        if (stumbleTimer > 0f) stumbleTimer = max(0f, stumbleTimer - dt)
        if (invulnTimer > 0f) invulnTimer = max(0f, invulnTimer - dt)
        if (hoverboardTimer > 0f) hoverboardTimer = max(0f, hoverboardTimer - dt)
        if (headstartTimer > 0f) {
            headstartTimer = max(0f, headstartTimer - dt)
            if (headstartTimer == 0f) {
                // Safe return protection when Mega Headstart finishes!
                invulnTimer = max(invulnTimer, 2.2f)
                obstacles.removeAll { it.z > -22f && it.z < 8f }
            }
        }

        val iter = powerUpTimers.entries.iterator()
        while (iter.hasNext()) {
            val e = iter.next()
            val rem = e.value - dt
            if (rem <= 0f) iter.remove() else e.setValue(rem)
        }

        // Drain inputs
        processInputActions(dt)

        // Smooth lane spring motion & banking tilt
        playerPrevX = playerX
        val targetX = targetLane * LANE_WIDTH
        val dx = targetX - playerX
        playerX += dx * min(1f, dt * 18.5f)
        val desiredTilt = (-dx * 11f).coerceIn(-26f, 26f)
        laneTilt += (desiredTilt - laneTilt) * min(1f, dt * 16f)

        scrollWorld(deltaZ, dt)

        groundY = computeSupportHeight(playerX, playerY)

        // Vertical physics: Headstart / Jetpack vs Jump / Gravity
        val boosting = isAirborneBoost()
        if (wasJetpacking && !boosting) {
            // Safe landing grace period when Jetpack / Headstart ends
            invulnTimer = max(invulnTimer, 1.8f)
            obstacles.removeAll { it.z > -18f && it.z < 6f }
        }
        wasJetpacking = boosting

        if (boosting) {
            rollTimer = 0f
            isGrounded = false
            val targetAlt = if (headstartTimer > 0f) HEADSTART_ALTITUDE else JETPACK_ALTITUDE
            playerY += (targetAlt - playerY) * min(1f, dt * 5.2f)
            playerVy = 0f
            jetpackParticleAccum += dt
            if (jetpackParticleAccum > 0.025f) {
                jetpackParticleAccum = 0f
                for (side in floatArrayOf(-0.28f, 0.28f)) {
                    val isHs = headstartTimer > 0f
                    spawnSingleParticle(
                        playerX + side, playerY + 0.55f, 0.42f,
                        (Random.nextFloat() - 0.5f) * 1.4f, -4.5f, 4f,
                        if (isHs) 1f else 1f,
                        if (isHs) Random.nextFloat() * 0.5f + 0.45f else Random.nextFloat() * 0.4f + 0.45f,
                        if (isHs) 0.25f else 0.08f,
                        0.30f, if (isHs) 0.34f else 0.26f, 0f
                    )
                }
            }
        } else {
            if (playerY > groundY + 0.04f || playerVy > 0f) {
                isGrounded = false
                coyoteTimer = max(0f, coyoteTimer - dt)
                playerVy -= GRAVITY * dt
                playerY += playerVy * dt
                if (playerY <= groundY) {
                    if (playerVy < -8f) {
                        squashY = 0.72f
                        spawnBurst(playerX, groundY + 0.08f, 0f, 0.85f, 0.80f, 0.74f, 6, 3.2f)
                    }
                    playerY = groundY
                    playerVy = 0f
                    isGrounded = true
                    coyoteTimer = 0.10f
                }
            } else {
                playerY = groundY
                playerVy = 0f
                isGrounded = true
                coyoteTimer = 0.10f
            }
        }

        squashY += (1f - squashY) * min(1f, dt * 12f)

        if (rollTimer > 0f) {
            rollTimer = max(0f, rollTimer - dt)
            rollAngle = (1f - rollTimer / 0.62f) * 360f
        } else {
            rollAngle = 0f
        }

        val strideRate = if (isGrounded) speed * 0.48f else 5.5f
        stridePhase += dt * strideRate
        if (isGrounded && rollTimer <= 0f) {
            dustParticleAccum += dt
            if (dustParticleAccum > 0.12f) {
                dustParticleAccum = 0f
                spawnSingleParticle(
                    playerX + (Random.nextFloat() - 0.5f) * 0.4f,
                    playerY + 0.08f, 0.3f,
                    (Random.nextFloat() - 0.5f) * 0.8f, 1.4f, 4.0f,
                    0.82f, 0.76f, 0.68f,
                    0.35f, 0.18f, 1f
                )
            }
        }

        val targetPoliceZ = when {
            boosting -> 12f
            stumbleTimer > 0f -> 2.35f
            else -> 4.9f
        }
        policeZ += (targetPoliceZ - policeZ) * min(1f, dt * 2.2f)
        policeX += (playerX - policeX) * min(1f, dt * 5.8f)
        policeStride += dt * (speed * 0.48f)
        policeAlert = if (stumbleTimer > 0f) 1f else (policeAlert - dt * 1.4f).coerceAtLeast(0f)

        val targetCamH = when {
            boosting -> 4.1f
            playerY > 1.2f -> min(2.4f, playerY * 0.78f)
            else -> 0f
        }
        camHeightOffset += (targetCamH - camHeightOffset) * min(1f, dt * 5.5f)
        val normSpeed = ((speed - BASE_SPEED) / (MAX_SPEED - BASE_SPEED)).coerceIn(0f, 1f)
        camSpeedZoom += (normSpeed - camSpeedZoom) * min(1f, dt * 3f)

        if (!boosting) {
            checkObstacleCollisions()
        }
        checkCoinPickups(dt)
        checkPowerUpPickups()
        checkCollectiblePickups()

        while (nextSpawnZ > -135f) {
            spawnNextChunk()
        }

        hudEmitAccum += dt
        if (hudEmitAccum >= 0.06f) {
            hudEmitAccum = 0f
            emitHudNow()
        }
    }

    private fun processInputActions(dt: Float) {
        if (bufferTimer > 0f) {
            bufferTimer -= dt
            if (bufferTimer <= 0f) bufferedAction = null
        }
        while (true) {
            val action = actionQueue.poll() ?: break
            if (!tryExecuteAction(action)) {
                bufferedAction = action
                bufferTimer = 0.20f
            }
        }
        bufferedAction?.let { pending ->
            if (tryExecuteAction(pending)) {
                bufferedAction = null
                bufferTimer = 0f
            }
        }
    }

    private fun tryExecuteAction(action: GameAction): Boolean {
        return when (action) {
            GameAction.MOVE_LEFT -> {
                if (targetLane > -1) {
                    targetLane -= 1
                    audio.playSwipe()
                    triggerHaptic(HapticKind.SWIPE)
                }
                true
            }
            GameAction.MOVE_RIGHT -> {
                if (targetLane < 1) {
                    targetLane += 1
                    audio.playSwipe()
                    triggerHaptic(HapticKind.SWIPE)
                }
                true
            }
            GameAction.JUMP -> {
                if (isAirborneBoost()) return true
                if (isGrounded || coyoteTimer > 0f) {
                    playerVy = if (hasPowerUp(PowerUpKind.SUPER_SNEAKERS)) SUPER_JUMP_VEL else JUMP_VEL
                    isGrounded = false
                    coyoteTimer = 0f
                    rollTimer = 0f
                    squashY = 1.28f
                    spawnBurst(playerX, playerY + 0.1f, 0f, 0.9f, 0.85f, 0.78f, 6, 3.8f)
                    audio.playJump()
                    triggerHaptic(HapticKind.SWIPE)
                    true
                } else {
                    false
                }
            }
            GameAction.ROLL -> {
                if (isAirborneBoost()) return true
                rollTimer = 0.62f
                if (!isGrounded) {
                    playerVy = FAST_DROP_VEL
                }
                squashY = 0.72f
                audio.playRoll()
                triggerHaptic(HapticKind.SWIPE)
                true
            }
            GameAction.ACTIVATE_HOVERBOARD -> {
                if (hoverboardTimer <= 0f && availableHoverboards > 0) {
                    hoverboardTimer = 26f
                    availableHoverboards -= 1
                    hoverboardsUsed += 1
                    onConsumeHoverboard?.invoke()
                    spawnBurst(playerX, playerY + 0.5f, 0f, 0f, 0.85f, 1f, 18, 7f)
                    audio.playHoverboardStart()
                    triggerHaptic(HapticKind.POWER_UP)
                    emitHudNow()
                }
                true
            }
            GameAction.ACTIVATE_HEADSTART -> {
                if (headstartTimer <= 0f && activeRunTime <= HEADSTART_OFFER_WINDOW && availableHeadstarts > 0) {
                    headstartTimer = HEADSTART_DURATION
                    availableHeadstarts -= 1
                    onConsumeHeadstart?.invoke()
                    spawnSkyCoinRibbons(HEADSTART_ALTITUDE + 0.55f, countSegments = 8)
                    spawnBurst(playerX, playerY + 1.0f, 0f, 1f, 0.65f, 0.1f, 26, 10f)
                    audio.playHeadstartRoar()
                    triggerHaptic(HapticKind.POWER_UP)
                    emitHudNow()
                }
                true
            }
        }
    }

    private fun drainActionsUnused() {
        while (actionQueue.poll() != null) {
            // discard
        }
    }

    private fun scrollWorld(deltaZ: Float, dt: Float) {
        val oIter = obstacles.iterator()
        while (oIter.hasNext()) {
            val obs = oIter.next()
            obs.z += deltaZ + obs.speed * dt
            if (obs.kind == ObstacleKind.ONCOMING_TRAIN && !obs.hornPlayed && obs.z in -66f..-42f) {
                obs.hornPlayed = true
                audio.playTrainHorn()
            }
            if (obs.farZ > 18f) {
                oIter.remove()
            }
        }

        val cIter = coins.iterator()
        while (cIter.hasNext()) {
            val coin = cIter.next()
            coin.z += deltaZ
            if (coin.collected || coin.z > 15f) cIter.remove()
        }

        val pIter = powerUps.iterator()
        while (pIter.hasNext()) {
            val pu = pIter.next()
            pu.z += deltaZ
            if (pu.collected || pu.z > 15f) pIter.remove()
        }

        val colIter = collectibles.iterator()
        while (colIter.hasNext()) {
            val col = colIter.next()
            col.z += deltaZ
            if (col.collected || col.z > 15f) colIter.remove()
        }

        nextSpawnZ += deltaZ
    }

    private fun computeSupportHeight(x: Float, currentY: Float): Float {
        var bestY = 0f
        for (i in 0 until obstacles.size) {
            val obs = obstacles[i]
            if (obs.kind != ObstacleKind.PARKED_TRAIN &&
                obs.kind != ObstacleKind.RAMP_TRAIN &&
                obs.kind != ObstacleKind.ONCOMING_TRAIN
            ) continue

            val laneCenterX = obs.lane * LANE_WIDTH
            if (abs(x - laneCenterX) > TRAIN_WIDTH * 0.56f) continue

            if (obs.hasRamp && 0f >= obs.nearZ - 0.1f && 0f <= obs.nearZ + obs.rampLength) {
                val progress = ((obs.nearZ + obs.rampLength) - 0f) / obs.rampLength
                val rampH = progress.coerceIn(0f, 1f) * obs.height
                if (currentY >= rampH - 1.1f) {
                    bestY = max(bestY, rampH)
                }
            }

            if (0f >= obs.farZ - 0.25f && 0f <= obs.nearZ + 0.25f) {
                if (currentY >= obs.height - 0.65f) {
                    bestY = max(bestY, obs.height)
                    if (!obs.roofCounted) {
                        obs.roofCounted = true
                        trainsHopped += 1
                    }
                }
            }
        }
        return bestY
    }

    private fun checkObstacleCollisions() {
        val playerHalfW = 0.42f
        val playerHalfZ = 0.45f
        val playerTop = if (rollTimer > 0f) playerY + 0.85f else playerY + 1.65f

        for (i in obstacles.size - 1 downTo 0) {
            val obs = obstacles[i]
            val obsCenterX = obs.lane * LANE_WIDTH
            val obsHalfW = when (obs.kind) {
                ObstacleKind.SIGNAL_POST -> 0.34f
                ObstacleKind.BARRIER_LOW, ObstacleKind.BARRIER_HIGH, ObstacleKind.BARRIER_FULL -> 1.02f
                else -> TRAIN_WIDTH * 0.47f
            }
            if (abs(playerX - obsCenterX) > (playerHalfW + obsHalfW)) continue
            if (obs.hasRamp && 0f >= obs.nearZ - 0.3f && 0f <= obs.nearZ + obs.rampLength + 0.2f) {
                if (playerY >= -0.1f) continue
            }
            if (playerHalfZ < obs.farZ || -playerHalfZ > obs.nearZ) continue

            val collided = when (obs.kind) {
                ObstacleKind.BARRIER_LOW -> playerY < BARRIER_LOW_HEIGHT - 0.38f
                ObstacleKind.BARRIER_HIGH -> playerTop > BARRIER_HIGH_CLEARANCE + 0.14f && playerY < 2.28f
                ObstacleKind.BARRIER_FULL -> playerY < BARRIER_FULL_HEIGHT - 0.25f
                ObstacleKind.SIGNAL_POST -> playerY < 2.9f
                ObstacleKind.PARKED_TRAIN, ObstacleKind.RAMP_TRAIN, ObstacleKind.ONCOMING_TRAIN -> {
                    playerY < obs.height - 0.65f
                }
            }
            if (!collided || invulnTimer > 0f) continue

            val isTrain = obs.kind == ObstacleKind.PARKED_TRAIN ||
                obs.kind == ObstacleKind.RAMP_TRAIN ||
                obs.kind == ObstacleKind.ONCOMING_TRAIN
            val movingLaterally = abs(playerX - playerPrevX) > 0.04f
            val deepFrontHit = (0f <= obs.nearZ + 0.55f && 0f >= obs.nearZ - 1.15f)

            if (hoverboardTimer > 0f) {
                hoverboardTimer = 0f
                invulnTimer = 2.0f
                cameraShake = 0.8f
                spawnBurst(playerX, playerY + 0.8f, 0f, 0f, 0.9f, 1f, 28, 11f)
                obstacles.removeAll { it.z > -20f && it.z < 10f }
                audio.playHoverboardBreak()
                triggerHaptic(HapticKind.CRASH)
                emitHudNow()
                return
            }

            if (isTrain && !deepFrontHit && movingLaterally) {
                targetLane = (playerPrevX / LANE_WIDTH).let {
                    when {
                        it < -0.5f -> -1
                        it > 0.5f -> 1
                        else -> 0
                    }
                }
                handleStumble("BUSTED")
                return
            } else if (obs.kind == ObstacleKind.SIGNAL_POST || obs.kind == ObstacleKind.BARRIER_LOW) {
                obstacles.removeAt(i)
                handleStumble("BUSTED")
                return
            } else {
                triggerGameOver("CRASHED")
                return
            }
        }
    }

    private fun handleStumble(reasonIfCaught: String) {
        if (stumbleTimer > 0f) {
            triggerGameOver(reasonIfCaught)
            return
        }
        stumbleTimer = 5.0f
        invulnTimer = 0.65f
        cameraShake = 0.55f
        policeZ = 2.15f
        policeAlert = 1.0f
        spawnBurst(playerX, playerY + 1.0f, 0f, 1f, 0.78f, 0.15f, 14, 7f)
        audio.playStumble()
        triggerHaptic(HapticKind.STUMBLE)
        emitHudNow()
    }

    private fun triggerGameOver(reason: String) {
        deathReason = reason
        phase = GamePhase.GAME_OVER
        cameraShake = 1.0f
        val finalScore = scoreFloat.toLong()
        isNewBest = finalScore > bestScore
        if (isNewBest) bestScore = finalScore
        spawnBurst(playerX, playerY + 1.0f, 0f, 1f, 0.42f, 0.1f, 26, 10f)
        audio.playCrash()
        triggerHaptic(HapticKind.CRASH)
        val summary = RunSummary(
            score = finalScore,
            coinsEarned = runCoins,
            distanceMeters = distanceMeters.toInt(),
            trainsHopped = trainsHopped,
            mysteryBoxesFound = runMysteryBoxes,
            keysFound = runKeys,
            powerUpsCollected = powerUpsCollected,
            hoverboardsUsed = hoverboardsUsed,
            tunnelsEntered = tunnelsEntered,
            isNewBest = isNewBest
        )
        onRunEnded(finalScore, runCoins, isNewBest)
        onRunSummary?.invoke(summary)
        emitHudNow()
    }

    private fun checkCoinPickups(dt: Float) {
        val magnet = hasPowerUp(PowerUpKind.COIN_MAGNET)
        val pickupRadius = if (isAirborneBoost()) 1.75f else 1.15f
        for (i in 0 until coins.size) {
            val c = coins[i]
            if (c.collected) continue
            if (magnet && c.z > -18f && c.z < 4f) {
                val tx = playerX - c.x
                val ty = (playerY + 0.9f) - c.y
                val tz = 0f - c.z
                c.x += tx * min(1f, dt * 16f)
                c.y += ty * min(1f, dt * 16f)
                c.z += tz * min(1f, dt * 16f)
            }
            val dx = c.x - playerX
            val dy = c.y - (playerY + 0.9f)
            val dz = c.z
            if (dx * dx + dz * dz < pickupRadius * pickupRadius && abs(dy) < 1.8f) {
                c.collected = true
                runCoins += 1
                scoreFloat += 10.0 * (if (hasPowerUp(PowerUpKind.MULTIPLIER)) 2 else 1)
                spawnBurst(c.x, c.y, c.z, 1f, 0.85f, 0.12f, 4, 4.5f)
                audio.playCoin()
                triggerHaptic(HapticKind.COIN)
            }
        }
    }

    private fun checkPowerUpPickups() {
        for (i in 0 until powerUps.size) {
            val pu = powerUps[i]
            if (pu.collected) continue
            val dx = pu.lane * LANE_WIDTH - playerX
            val dy = pu.y - (playerY + 0.9f)
            if (abs(dx) < 1.05f && abs(pu.z) < 1.15f && abs(dy) < 1.85f) {
                pu.collected = true
                powerUpsCollected += 1
                val dur = upgrades.durationFor(pu.kind)
                powerUpTimers[pu.kind] = dur
                powerUpTotals[pu.kind] = dur
                if (pu.kind == PowerUpKind.JETPACK) {
                    spawnSkyCoinRibbons(JETPACK_ALTITUDE + 0.55f, countSegments = 6)
                }
                spawnBurst(pu.lane * LANE_WIDTH, pu.y, pu.z, 0f, 0.9f, 1f, 18, 7.5f)
                audio.playPowerUp()
                triggerHaptic(HapticKind.POWER_UP)
                emitHudNow()
            }
        }
    }

    private fun checkCollectiblePickups() {
        for (i in 0 until collectibles.size) {
            val col = collectibles[i]
            if (col.collected) continue
            val dx = col.lane * LANE_WIDTH - playerX
            val dy = col.y - (playerY + 0.9f)
            if (abs(dx) < 1.15f && abs(col.z) < 1.25f && abs(dy) < 1.95f) {
                col.collected = true
                when (col.kind) {
                    CollectibleKind.MYSTERY_BOX -> {
                        runMysteryBoxes += 1
                        spawnBurst(col.lane * LANE_WIDTH, col.y, col.z, 1f, 0.85f, 0.1f, 20, 8f)
                        audio.playBoxPickup()
                        triggerHaptic(HapticKind.BOX)
                    }
                    CollectibleKind.STAR_KEY -> {
                        runKeys += 1
                        spawnBurst(col.lane * LANE_WIDTH, col.y, col.z, 0.1f, 0.78f, 1f, 18, 7.5f)
                        audio.playKeyPickup()
                        triggerHaptic(HapticKind.POWER_UP)
                    }
                    CollectibleKind.COIN_BAG -> {
                        runCoinBags += 1
                        runCoins += 15
                        scoreFloat += 150.0 * (if (hasPowerUp(PowerUpKind.MULTIPLIER)) 2 else 1)
                        spawnBurst(col.lane * LANE_WIDTH, col.y, col.z, 1f, 0.82f, 0.18f, 16, 7f)
                        audio.playPowerUp()
                        triggerHaptic(HapticKind.COIN)
                    }
                }
                emitHudNow()
            }
        }
    }

    private fun spawnSkyCoinRibbons(altitude: Float, countSegments: Int) {
        for (seg in 0 until countSegments) {
            val l = (seg % 3) - 1
            spawnCoinLine(l, -18f - seg * 16f, 6, 2.2f, altitude)
        }
    }

    // === FAIR PATTERN-BASED CHUNK GENERATOR ===
    private fun spawnNextChunk() {
        chunkCount += 1
        val startZ = nextSpawnZ
        val roll = Random.nextFloat()

        when {
            chunkCount == 1 -> {
                obstacles.add(ObstacleEntity(ObstacleKind.BARRIER_LOW, 0, startZ, 1.0f, BARRIER_LOW_HEIGHT))
                spawnCoinArc(0, startZ, 2.9f)
                obstacles.add(
                    ObstacleEntity(ObstacleKind.RAMP_TRAIN, 1, startZ - 12f, 16f, TRAIN_HEIGHT, livery = TrainLivery.BLUE, hasRamp = true)
                )
                spawnCoinLine(1, startZ - 4f, 6, 2.4f, TRAIN_HEIGHT + 0.85f)
                // Place a welcoming Mystery Box early on the side lane!
                collectibles.add(CollectibleEntity(CollectibleKind.MYSTERY_BOX, -1, 1.05f, startZ - 6f))
                nextSpawnZ = startZ - 26f
            }

            roll < 0.23f -> {
                val rampLane = Random.nextInt(-1, 2)
                val blockedLane = listOf(-1, 0, 1).filter { it != rampLane }.random()
                val safeLane = listOf(-1, 0, 1).first { it != rampLane && it != blockedLane }

                obstacles.add(
                    ObstacleEntity(ObstacleKind.RAMP_TRAIN, rampLane, startZ - 8f, 16f, TRAIN_HEIGHT, livery = TrainLivery.values().random(), hasRamp = true)
                )
                spawnCoinLine(rampLane, startZ - 2f, 6, 2.3f, TRAIN_HEIGHT + 0.85f)

                obstacles.add(
                    ObstacleEntity(ObstacleKind.PARKED_TRAIN, blockedLane, startZ - 10f, 16f, TRAIN_HEIGHT, livery = TrainLivery.values().random())
                )
                spawnCoinLine(safeLane, startZ + 2f, 6, 2.5f, 0.75f)
                if (Random.nextFloat() < 0.45f) {
                    obstacles.add(ObstacleEntity(ObstacleKind.BARRIER_LOW, safeLane, startZ - 10f, 1.0f, BARRIER_LOW_HEIGHT))
                }
                nextSpawnZ = startZ - 26f
            }

            roll < 0.47f -> {
                // Oncoming express train(s) approaching from the front on distinct tracks!
                val expressLane = Random.nextInt(-1, 2)
                val expressSpeed = 16f + (distanceMeters * 0.008f).coerceAtMost(12f)
                obstacles.add(
                    ObstacleEntity(
                        ObstacleKind.ONCOMING_TRAIN, expressLane, startZ - 32f, 17f, TRAIN_HEIGHT,
                        speed = expressSpeed, livery = TrainLivery.CRIMSON
                    )
                )
                val remainingLanes = listOf(-1, 0, 1).filter { it != expressLane }
                if (distanceMeters > 120f && Random.nextFloat() < 0.42f) {
                    val secondLane = remainingLanes.first()
                    obstacles.add(
                        ObstacleEntity(
                            ObstacleKind.ONCOMING_TRAIN, secondLane, startZ - 54f, 15f, TRAIN_HEIGHT,
                            speed = expressSpeed * 0.9f, livery = TrainLivery.EMERALD
                        )
                    )
                    spawnCoinLine(remainingLanes.last(), startZ + 1f, 7, 2.4f, 0.75f)
                } else {
                    spawnCoinLine(remainingLanes.random(), startZ + 1f, 7, 2.4f, 0.75f)
                }
                nextSpawnZ = startZ - 24f
            }

            roll < 0.67f -> {
                val l1 = Random.nextInt(-1, 2)
                val l2 = Random.nextInt(-1, 2)
                obstacles.add(ObstacleEntity(ObstacleKind.BARRIER_LOW, l1, startZ, 1.0f, BARRIER_LOW_HEIGHT))
                spawnCoinArc(l1, startZ, 2.8f)

                obstacles.add(ObstacleEntity(ObstacleKind.BARRIER_HIGH, l2, startZ - 10f, 1.0f, 2.4f))
                spawnCoinLine(l2, startZ - 6f, 4, 2.2f, 0.52f)

                val altLane = listOf(-1, 0, 1).filter { it != l1 }.random()
                obstacles.add(ObstacleEntity(ObstacleKind.BARRIER_FULL, altLane, startZ - 1f, 1.0f, BARRIER_FULL_HEIGHT))
                nextSpawnZ = startZ - 22f
            }

            roll < 0.83f -> {
                val lLeft = if (Random.nextBoolean()) -1 else 0
                val lRight = lLeft + 1
                obstacles.add(
                    ObstacleEntity(ObstacleKind.RAMP_TRAIN, lLeft, startZ - 10f, 18f, TRAIN_HEIGHT, livery = TrainLivery.EMERALD, hasRamp = true)
                )
                obstacles.add(
                    ObstacleEntity(ObstacleKind.PARKED_TRAIN, lRight, startZ - 18f, 18f, TRAIN_HEIGHT, livery = TrainLivery.AMBER)
                )
                spawnCoinLine(lLeft, startZ - 4f, 6, 2.4f, TRAIN_HEIGHT + 0.85f)
                spawnCoinLine(lRight, startZ - 12f, 6, 2.4f, TRAIN_HEIGHT + 0.85f)
                if (Random.nextFloat() < 0.45f) {
                    collectibles.add(CollectibleEntity(CollectibleKind.STAR_KEY, lRight, TRAIN_HEIGHT + 1.05f, startZ - 20f))
                }
                nextSpawnZ = startZ - 32f
            }

            else -> {
                val pLane = Random.nextInt(-1, 2)
                val pKind = PowerUpKind.values().random()
                powerUps.add(PowerUpEntity(pKind, pLane, 1.1f, startZ - 3f))
                val postLane = listOf(-1, 0, 1).filter { it != pLane }.random()
                obstacles.add(ObstacleEntity(ObstacleKind.SIGNAL_POST, postLane, startZ - 5f, 0.7f, 3.8f))
                spawnCoinLine(pLane, startZ - 8f, 5, 2.2f, 0.75f)
                nextSpawnZ = startZ - 20f
            }
        }

        // Occasional power-up & Mystery Box / Star Key / Coin Bag spawns
        if (chunkCount % 5 == 0) {
            val l = Random.nextInt(-1, 2)
            powerUps.add(PowerUpEntity(PowerUpKind.values().random(), l, 1.15f, startZ - 15f))
        }
        if (chunkCount % 6 == 0) {
            val l = Random.nextInt(-1, 2)
            val kind = when (Random.nextInt(10)) {
                0, 1, 2, 3 -> CollectibleKind.MYSTERY_BOX
                4, 5, 6 -> CollectibleKind.COIN_BAG
                else -> CollectibleKind.STAR_KEY
            }
            collectibles.add(CollectibleEntity(kind, l, 1.05f, startZ - 17f))
        }
    }

    private fun spawnCoinLine(lane: Int, startZ: Float, count: Int, spacing: Float, y: Float) {
        val x = lane * LANE_WIDTH
        for (i in 0 until count) {
            coins.add(CoinEntity(lane, x, y, startZ - i * spacing))
        }
    }

    private fun spawnCoinArc(lane: Int, centerZ: Float, peakY: Float) {
        val x = lane * LANE_WIDTH
        val count = 5
        for (i in 0 until count) {
            val t = i.toFloat() / (count - 1)
            val z = centerZ + 4.4f - t * 8.8f
            val y = 0.8f + sin(t * PI).toFloat() * (peakY - 0.8f)
            coins.add(CoinEntity(lane, x, y, z))
        }
    }

    private fun spawnBurst(x: Float, y: Float, z: Float, r: Float, g: Float, b: Float, count: Int, spread: Float) {
        val scale = when (graphicsQuality) {
            GraphicsQuality.LOW -> 0.4f
            GraphicsQuality.MEDIUM -> 0.7f
            GraphicsQuality.HIGH -> 1.0f
        }
        val targetCount = (count * scale).toInt().coerceAtLeast(1)
        var spawned = 0
        for (p in particles) {
            if (!p.active) {
                p.active = true
                p.x = x; p.y = y; p.z = z
                p.vx = (Random.nextFloat() - 0.5f) * spread
                p.vy = Random.nextFloat() * spread * 0.7f + 1.5f
                p.vz = (Random.nextFloat() - 0.5f) * spread
                p.r = r; p.g = g; p.b = b
                p.maxLife = 0.35f + Random.nextFloat() * 0.35f
                p.life = p.maxLife
                p.size = 0.16f + Random.nextFloat() * 0.18f
                p.gravity = 14f
                spawned++
                if (spawned >= targetCount) break
            }
        }
    }

    private fun spawnSingleParticle(
        x: Float, y: Float, z: Float,
        vx: Float, vy: Float, vz: Float,
        r: Float, g: Float, b: Float,
        maxLife: Float, size: Float, gravity: Float
    ) {
        if (graphicsQuality == GraphicsQuality.LOW && Random.nextFloat() < 0.5f) return
        for (p in particles) {
            if (!p.active) {
                p.active = true
                p.x = x; p.y = y; p.z = z
                p.vx = vx; p.vy = vy; p.vz = vz
                p.r = r; p.g = g; p.b = b
                p.maxLife = maxLife; p.life = maxLife
                p.size = size; p.gravity = gravity
                return
            }
        }
    }

    private fun updateParticles(dt: Float) {
        for (p in particles) {
            if (!p.active) continue
            p.life -= dt
            if (p.life <= 0f) {
                p.active = false
                continue
            }
            p.vy -= p.gravity * dt
            p.x += p.vx * dt
            p.y += p.vy * dt
            p.z += p.vz * dt
        }
    }

    private fun triggerHaptic(kind: HapticKind) {
        hapticEventCounter += 1
        lastHapticKind = kind
    }

    fun emitHudNow() {
        val activeList = powerUpTimers.entries.map { (kind, rem) ->
            ActivePowerUpStatus(kind, rem, powerUpTotals[kind] ?: rem)
        }.sortedByDescending { it.remainingSec }

        val mult = if (hasPowerUp(PowerUpKind.MULTIPLIER)) 2 else 1
        onHudUpdate(
            GameHudSnapshot(
                phase = phase,
                score = scoreFloat.toLong(),
                runCoins = runCoins,
                runMysteryBoxes = runMysteryBoxes,
                runKeys = runKeys,
                runCoinBags = runCoinBags,
                distanceMeters = distanceMeters.toInt(),
                trainsHopped = trainsHopped,
                multiplier = mult,
                speedRatio = ((speed - BASE_SPEED) / (MAX_SPEED - BASE_SPEED)).coerceIn(0f, 1f),
                currentBiome = currentBiome,
                hoverboardActive = hoverboardTimer > 0f,
                hoverboardRemainingSec = hoverboardTimer,
                headstartActive = headstartTimer > 0f,
                headstartRemainingSec = headstartTimer,
                headstartOfferAvailable = phase == GamePhase.PLAYING &&
                    headstartTimer <= 0f &&
                    activeRunTime <= HEADSTART_OFFER_WINDOW &&
                    availableHeadstarts > 0,
                activePowerUps = activeList,
                isStumbling = stumbleTimer > 0f,
                policeClose = policeZ < 3.4f,
                deathReason = deathReason,
                isNewBest = isNewBest,
                canRevive = canRevive,
                countdownValue = when {
                    phase != GamePhase.COUNTDOWN -> 0
                    countdownTimer > 1.7f -> 3
                    countdownTimer > 0.85f -> 2
                    else -> 1
                },
                lastHapticEventId = hapticEventCounter,
                lastHapticKind = lastHapticKind
            )
        )
    }
}
