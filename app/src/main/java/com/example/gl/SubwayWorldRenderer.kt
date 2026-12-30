package com.example.gl

import android.graphics.Bitmap
import android.graphics.Color
import android.opengl.GLES20
import android.opengl.GLSurfaceView
import android.opengl.Matrix
import com.example.data.BiomeKind
import com.example.data.CatSkin
import com.example.data.CollectibleKind
import com.example.data.FpsTarget
import com.example.data.GameCatalog
import com.example.data.GamePhase
import com.example.data.GameProfile
import com.example.data.GraphicsQuality
import com.example.data.ObstacleEntity
import com.example.data.ObstacleKind
import com.example.data.PowerUpKind
import com.example.engine.SubwayGameEngine
import java.util.concurrent.atomic.AtomicReference
import javax.microedition.khronos.egl.EGLConfig
import javax.microedition.khronos.opengles.GL10
import kotlin.math.sin
import kotlin.random.Random

/**
 * Hardware-accelerated OpenGL ES 2.0 3D renderer featuring:
 * - Dynamic biome cycling (Sunlit Pastel City, Golden Alley, Metro Tunnel, Sky Bridge, Central Station)
 * - Textured multi-car trains with ramps, headlights, red/white bumpers
 * - Distinct 3D collectibles: Mystery Boxes (?), Star Keys, Coin Bags, Dual-tank Jetpacks,
 *   Coin Magnets, Super Sneakers, Multiplier stars
 * - Graphics quality tiers & frame-rate pacer (30 / 60 / Auto)
 */
class SubwayWorldRenderer(
    private val engine: SubwayGameEngine
) : GLSurfaceView.Renderer {

    private lateinit var worldShader: WorldShader
    private lateinit var skyShader: SkyShader
    private lateinit var meshes: MeshLibrary
    private lateinit var textures: ProceduralTextures
    private lateinit var characters: CharacterDrawer

    private val projMatrix = FloatArray(16)
    private val viewMatrix = FloatArray(16)
    private val vpMatrix = FloatArray(16)
    private val modelMatrix = FloatArray(16)
    private val mvpMatrix = FloatArray(16)

    private var aspectRatio = 1f
    private var lastFrameNs = 0L

    @Volatile
    private var activeSkin: CatSkin = GameCatalog.skins.first()

    @Volatile
    private var activeBoardId: String = "classic"

    @Volatile
    private var quality: GraphicsQuality = GraphicsQuality.HIGH

    @Volatile
    private var fpsTarget: FpsTarget = FpsTarget.FPS_60

    private val pendingPhotoUpdate = AtomicReference<PhotoUpdate?>(null)

    private class PhotoUpdate(val bitmap: Bitmap?)

    fun applyProfile(profile: GameProfile) {
        activeSkin = GameCatalog.resolveSkin(profile.selectedSkinId, profile.customConfig)
        activeBoardId = profile.selectedBoardId
        quality = profile.settings.graphicsQuality
        fpsTarget = profile.settings.fpsTarget
        engine.bestScore = profile.bestScore
        engine.availableHoverboards = profile.hoverboards
        engine.availableHeadstarts = profile.megaHeadstarts
        engine.upgrades = profile.upgrades
        engine.graphicsQuality = quality
    }

    fun setCustomPhotoBitmap(bitmap: Bitmap?) {
        pendingPhotoUpdate.set(PhotoUpdate(bitmap))
    }

    override fun onSurfaceCreated(gl: GL10?, config: EGLConfig?) {
        GLES20.glEnable(GLES20.GL_DEPTH_TEST)
        GLES20.glDepthFunc(GLES20.GL_LEQUAL)
        GLES20.glEnable(GLES20.GL_CULL_FACE)
        GLES20.glCullFace(GLES20.GL_BACK)
        GLES20.glEnable(GLES20.GL_BLEND)
        GLES20.glBlendFunc(GLES20.GL_SRC_ALPHA, GLES20.GL_ONE_MINUS_SRC_ALPHA)

        worldShader = WorldShader()
        skyShader = SkyShader()
        meshes = MeshLibrary()
        textures = ProceduralTextures()
        characters = CharacterDrawer(meshes, worldShader, textures)
        lastFrameNs = System.nanoTime()
    }

    override fun onSurfaceChanged(gl: GL10?, width: Int, height: Int) {
        GLES20.glViewport(0, 0, width, height)
        aspectRatio = width.toFloat() / height.coerceAtLeast(1).toFloat()
    }

    override fun onDrawFrame(gl: GL10?) {
        // Optional frame pacing when player selects 30 FPS or 60 FPS cap
        val cap = fpsTarget.fpsCap
        if (cap > 0) {
            val minFrameNs = 1_000_000_000L / cap
            val elapsed = System.nanoTime() - lastFrameNs
            if (elapsed < minFrameNs) {
                val sleepMs = (minFrameNs - elapsed) / 1_000_000L
                if (sleepMs > 0) {
                    runCatching { Thread.sleep(sleepMs) }
                }
            }
        }

        val now = System.nanoTime()
        val dt = ((now - lastFrameNs) / 1_000_000_000f).coerceIn(0.001f, 0.05f)
        lastFrameNs = now

        pendingPhotoUpdate.getAndSet(null)?.let { update ->
            textures.setCustomPhotoBitmap(update.bitmap)
        }

        engine.step(dt)

        GLES20.glClear(GLES20.GL_COLOR_BUFFER_BIT or GLES20.GL_DEPTH_BUFFER_BIT)

        val biome = engine.currentBiome
        drawSkyDome(biome)

        val fov = if (engine.isPreviewMode) 44f else (55f + engine.camSpeedZoom * 8.5f)
        val farPlane = when (quality) {
            GraphicsQuality.LOW -> 125f
            GraphicsQuality.MEDIUM -> 148f
            GraphicsQuality.HIGH -> 165f
        }
        Matrix.perspectiveM(projMatrix, 0, fov, aspectRatio, 0.5f, farPlane)
        setupCamera()
        Matrix.multiplyMM(vpMatrix, 0, projMatrix, 0, viewMatrix, 0)

        GLES20.glUseProgram(worldShader.programId)
        applyBiomeAtmosphere(biome)

        drawTrackCorridor(biome)
        if (biome != BiomeKind.TUNNEL) {
            drawCitySkyline(biome)
        }
        drawObstacles()
        drawCoins()
        drawPowerUps()
        drawCollectibles()
        if (quality != GraphicsQuality.LOW) {
            drawShadows()
        }

        val hasPhoto = textures.customPhotoTexture != 0 && activeSkin.isCustom
        val boardStyle = if (engine.hasHoverboard()) GameCatalog.resolveBoard(activeBoardId) else null
        val catYaw = if (engine.isPreviewMode) engine.turntableYaw else 0f

        characters.drawCatRunner(
            vp = vpMatrix,
            x = if (engine.isPreviewMode) 0f else engine.playerX,
            y = if (engine.isPreviewMode) 0f else engine.playerY,
            z = 0f,
            yawDeg = catYaw,
            laneTiltDeg = if (engine.isPreviewMode) 0f else engine.laneTilt,
            rollAngleDeg = if (engine.isPreviewMode) 0f else engine.rollAngle,
            stridePhase = engine.stridePhase,
            squashY = if (engine.isPreviewMode) 1f else engine.squashY,
            isJumping = !engine.isGrounded && !engine.isPreviewMode,
            isRolling = engine.rollTimer > 0f && !engine.isPreviewMode,
            isJetpacking = engine.isAirborneBoost() && !engine.isPreviewMode,
            hasSneakers = engine.hasPowerUp(PowerUpKind.SUPER_SNEAKERS) && !engine.isPreviewMode,
            hoverboard = if (engine.isPreviewMode) null else boardStyle,
            skin = activeSkin,
            useCustomPhotoBadge = hasPhoto,
            caughtHandsUp = engine.phase == GamePhase.GAME_OVER && !engine.isPreviewMode,
            stumbling = engine.stumbleTimer > 0f && !engine.isPreviewMode
        )

        if (!engine.isPreviewMode) {
            characters.drawPoliceOfficer(
                vp = vpMatrix,
                x = engine.policeX,
                y = 0f,
                z = engine.policeZ,
                stridePhase = engine.policeStride,
                alert = engine.policeAlert
            )
            characters.drawPoliceDog(
                vp = vpMatrix,
                x = engine.policeX + 1.05f,
                y = 0f,
                z = engine.policeZ - 0.55f,
                stridePhase = engine.policeStride + 1.2f
            )
        }

        drawParticles()
    }

    private fun applyBiomeAtmosphere(biome: BiomeKind) {
        when (biome) {
            BiomeKind.CITY_STREET -> {
                GLES20.glUniform3f(worldShader.uFogColor, 0.99f, 0.88f, 0.80f)
                GLES20.glUniform1f(worldShader.uFogStart, 48f)
                GLES20.glUniform1f(worldShader.uFogEnd, 145f)
                GLES20.glUniform3f(worldShader.uLightDir, 0.55f, 0.88f, 0.45f)
                GLES20.glUniform1f(worldShader.uAmbientStrength, 0.68f)
            }
            BiomeKind.GOLDEN_ALLEY -> {
                GLES20.glUniform3f(worldShader.uFogColor, 1.0f, 0.85f, 0.58f)
                GLES20.glUniform1f(worldShader.uFogStart, 46f)
                GLES20.glUniform1f(worldShader.uFogEnd, 140f)
                GLES20.glUniform3f(worldShader.uLightDir, 0.72f, 0.72f, 0.40f)
                GLES20.glUniform1f(worldShader.uAmbientStrength, 0.65f)
            }
            BiomeKind.TUNNEL -> {
                GLES20.glUniform3f(worldShader.uFogColor, 0.14f, 0.17f, 0.24f)
                GLES20.glUniform1f(worldShader.uFogStart, 36f)
                GLES20.glUniform1f(worldShader.uFogEnd, 118f)
                GLES20.glUniform3f(worldShader.uLightDir, 0.1f, 0.95f, 0.2f)
                GLES20.glUniform1f(worldShader.uAmbientStrength, 0.50f)
            }
            BiomeKind.BRIDGE -> {
                GLES20.glUniform3f(worldShader.uFogColor, 0.78f, 0.92f, 1.0f)
                GLES20.glUniform1f(worldShader.uFogStart, 54f)
                GLES20.glUniform1f(worldShader.uFogEnd, 152f)
                GLES20.glUniform3f(worldShader.uLightDir, 0.6f, 0.9f, 0.4f)
                GLES20.glUniform1f(worldShader.uAmbientStrength, 0.72f)
            }
            BiomeKind.STATION -> {
                GLES20.glUniform3f(worldShader.uFogColor, 0.90f, 0.93f, 0.96f)
                GLES20.glUniform1f(worldShader.uFogStart, 46f)
                GLES20.glUniform1f(worldShader.uFogEnd, 140f)
                GLES20.glUniform3f(worldShader.uLightDir, 0.4f, 0.92f, 0.35f)
                GLES20.glUniform1f(worldShader.uAmbientStrength, 0.68f)
            }
        }
    }

    private fun setupCamera() {
        if (engine.isPreviewMode) {
            Matrix.setLookAtM(viewMatrix, 0, 0f, 1.55f, 4.35f, 0f, 1.05f, 0f, 0f, 1f, 0f)
            return
        }

        val t = engine.titleTransition
        val shakeX = if (engine.cameraShake > 0f) (Random.nextFloat() - 0.5f) * engine.cameraShake * 0.45f else 0f
        val shakeY = if (engine.cameraShake > 0f) (Random.nextFloat() - 0.5f) * engine.cameraShake * 0.35f else 0f

        val titleEyeX = sin(engine.runTime * 0.32f) * 2.1f
        val titleEyeY = 4.1f
        val titleEyeZ = 8.4f
        val chaseEyeX = engine.playerX * 0.58f
        val chaseEyeY = 6.75f + engine.camHeightOffset
        val chaseEyeZ = 9.75f + engine.camSpeedZoom * 0.9f
        val chaseLookX = chaseEyeX * 0.72f
        val chaseLookY = 1.1f + engine.camHeightOffset * 0.78f

        val eyeX = titleEyeX + (chaseEyeX - titleEyeX) * t + shakeX
        val eyeY = titleEyeY + (chaseEyeY - titleEyeY) * t + shakeY
        val eyeZ = titleEyeZ + (chaseEyeZ - titleEyeZ) * t
        val lookX = chaseLookX * t
        val lookY = 1.4f + (chaseLookY - 1.4f) * t
        val lookZ = -10f + (-11.5f - -10f) * t

        Matrix.setLookAtM(viewMatrix, 0, eyeX, eyeY, eyeZ, lookX, lookY, lookZ, 0f, 1f, 0f)
    }

    private fun drawSkyDome(biome: BiomeKind) {
        GLES20.glDisable(GLES20.GL_DEPTH_TEST)
        GLES20.glUseProgram(skyShader.programId)
        when (biome) {
            BiomeKind.CITY_STREET -> {
                GLES20.glUniform3f(skyShader.uTopColor, 0.25f, 0.68f, 0.96f)
                GLES20.glUniform3f(skyShader.uMidColor, 0.62f, 0.88f, 0.98f)
                GLES20.glUniform3f(skyShader.uHorizonColor, 1.0f, 0.90f, 0.78f)
            }
            BiomeKind.GOLDEN_ALLEY -> {
                GLES20.glUniform3f(skyShader.uTopColor, 0.18f, 0.56f, 0.82f)
                GLES20.glUniform3f(skyShader.uMidColor, 0.95f, 0.84f, 0.56f)
                GLES20.glUniform3f(skyShader.uHorizonColor, 1.0f, 0.78f, 0.45f)
            }
            BiomeKind.TUNNEL -> {
                GLES20.glUniform3f(skyShader.uTopColor, 0.08f, 0.10f, 0.16f)
                GLES20.glUniform3f(skyShader.uMidColor, 0.12f, 0.15f, 0.22f)
                GLES20.glUniform3f(skyShader.uHorizonColor, 0.22f, 0.24f, 0.30f)
            }
            BiomeKind.BRIDGE -> {
                GLES20.glUniform3f(skyShader.uTopColor, 0.14f, 0.54f, 0.92f)
                GLES20.glUniform3f(skyShader.uMidColor, 0.54f, 0.84f, 1.0f)
                GLES20.glUniform3f(skyShader.uHorizonColor, 0.86f, 0.95f, 1.0f)
            }
            BiomeKind.STATION -> {
                GLES20.glUniform3f(skyShader.uTopColor, 0.28f, 0.60f, 0.84f)
                GLES20.glUniform3f(skyShader.uMidColor, 0.72f, 0.84f, 0.92f)
                GLES20.glUniform3f(skyShader.uHorizonColor, 0.94f, 0.92f, 0.88f)
            }
        }
        meshes.skyQuad.position(0)
        GLES20.glVertexAttribPointer(skyShader.aPosition, 2, GLES20.GL_FLOAT, false, 0, meshes.skyQuad)
        GLES20.glEnableVertexAttribArray(skyShader.aPosition)
        GLES20.glDrawArrays(GLES20.GL_TRIANGLES, 0, 6)
        GLES20.glEnable(GLES20.GL_DEPTH_TEST)
    }

    private fun drawTrackCorridor(biome: BiomeKind) {
        val scroll = engine.worldScrollOffset
        val bedLength = 170f
        val centerZ = -68f
        val uvShiftY = -(scroll / 7.5f) % 1f
        val trackTex = if (biome == BiomeKind.GOLDEN_ALLEY) textures.goldenTrackBed else textures.trackBed

        Matrix.setIdentityM(modelMatrix, 0)
        Matrix.translateM(modelMatrix, 0, 0f, 0f, centerZ)
        Matrix.scaleM(modelMatrix, 0, 9.8f, 1f, bedLength)
        draw(meshes.quadXZ, 0xFFFFFFFF.toInt(), trackTex, uvScaleX = 1f, uvScaleY = bedLength / 7.5f, uvOffsetY = uvShiftY)

        val wallHeight = when (biome) {
            BiomeKind.TUNNEL -> 7.6f
            BiomeKind.BRIDGE -> 1.6f
            BiomeKind.STATION -> 4.2f
            else -> 5.8f
        }
        val wallTex = when (biome) {
            BiomeKind.CITY_STREET -> textures.pastelWall
            BiomeKind.GOLDEN_ALLEY -> textures.graffitiWall
            BiomeKind.TUNNEL -> textures.tunnelWall
            else -> textures.pastelWall
        }
        val wallUvOffset = -(scroll / 14f) % 1f

        for (side in floatArrayOf(-1f, 1f)) {
            // Side curbs / station platforms
            val curbW = if (biome == BiomeKind.STATION) 2.2f else 0.9f
            val curbX = if (biome == BiomeKind.STATION) side * 5.9f else side * 5.25f
            val curbColor = if (biome == BiomeKind.GOLDEN_ALLEY) 0xFFE5C185.toInt() else 0xFFE2E8F0.toInt()
            Matrix.setIdentityM(modelMatrix, 0)
            Matrix.translateM(modelMatrix, 0, curbX, 0.35f, centerZ)
            Matrix.scaleM(modelMatrix, 0, curbW, 0.7f, bedLength)
            draw(meshes.cube, curbColor)

            // Yellow safety line along Station platform edge
            if (biome == BiomeKind.STATION) {
                Matrix.setIdentityM(modelMatrix, 0)
                Matrix.translateM(modelMatrix, 0, side * 4.9f, 0.71f, centerZ)
                Matrix.scaleM(modelMatrix, 0, 0.22f, 0.04f, bedLength)
                draw(meshes.cube, 0xFFFACC15.toInt(), emissive = 0.25f)
            }

            // Walls or Bridge Steel Guardrails
            if (biome == BiomeKind.BRIDGE) {
                Matrix.setIdentityM(modelMatrix, 0)
                Matrix.translateM(modelMatrix, 0, side * 5.3f, 1.1f, centerZ)
                Matrix.scaleM(modelMatrix, 0, 0.24f, 0.24f, bedLength)
                draw(meshes.cube, 0xFFDC2626.toInt())
                Matrix.setIdentityM(modelMatrix, 0)
                Matrix.translateM(modelMatrix, 0, side * 5.3f, 1.95f, centerZ)
                Matrix.scaleM(modelMatrix, 0, 0.28f, 0.24f, bedLength)
                draw(meshes.cube, 0xFFB91C1C.toInt())
            } else {
                Matrix.setIdentityM(modelMatrix, 0)
                Matrix.translateM(modelMatrix, 0, side * 6.05f, wallHeight * 0.5f, centerZ)
                Matrix.scaleM(modelMatrix, 0, 0.5f, wallHeight, bedLength)
                draw(meshes.cube, 0xFFFFFFFF.toInt(), wallTex, uvScaleX = bedLength / 14f, uvScaleY = 1f, uvOffsetX = wallUvOffset)
            }
        }

        // Tunnel ceiling roof slab!
        if (biome == BiomeKind.TUNNEL) {
            Matrix.setIdentityM(modelMatrix, 0)
            Matrix.translateM(modelMatrix, 0, 0f, 7.65f, centerZ)
            Matrix.scaleM(modelMatrix, 0, 12.6f, 0.5f, bedLength)
            draw(meshes.cube, 0xFF1F2937.toInt())
        }

        // Repeating modular props per biome
        val spacing = 22f
        val baseOffset = scroll % spacing
        val propCount = if (quality == GraphicsQuality.LOW) 6 else 8
        val billboardTex = if (textures.customPhotoTexture != 0) textures.customPhotoTexture else textures.defaultBillboard

        for (i in 0 until propCount) {
            val z = 14f - i * spacing + baseOffset

            if (biome == BiomeKind.TUNNEL) {
                // Overhead glowing tunnel LED strips
                Matrix.setIdentityM(modelMatrix, 0)
                Matrix.translateM(modelMatrix, 0, 0f, 7.25f, z)
                Matrix.scaleM(modelMatrix, 0, 6.2f, 0.16f, 0.45f)
                draw(meshes.cube, 0xFFFEF08A.toInt(), emissive = 1.0f)
            } else if (biome == BiomeKind.BRIDGE) {
                // Tall red bridge truss pillars
                for (side in floatArrayOf(-1f, 1f)) {
                    Matrix.setIdentityM(modelMatrix, 0)
                    Matrix.translateM(modelMatrix, 0, side * 5.3f, 4.4f, z)
                    Matrix.scaleM(modelMatrix, 0, 0.44f, 8.8f, 0.44f)
                    draw(meshes.cube, 0xFFB91C1C.toInt())
                }
                Matrix.setIdentityM(modelMatrix, 0)
                Matrix.translateM(modelMatrix, 0, 0f, 8.6f, z)
                Matrix.scaleM(modelMatrix, 0, 11.0f, 0.45f, 0.45f)
                draw(meshes.cube, 0xFF991B1B.toInt())
            } else {
                // Gantry / Station Canopy / Street Lamps
                for (side in floatArrayOf(-1f, 1f)) {
                    Matrix.setIdentityM(modelMatrix, 0)
                    Matrix.translateM(modelMatrix, 0, side * 5.25f, 3.8f, z)
                    Matrix.scaleM(modelMatrix, 0, 0.32f, 7.6f, 0.32f)
                    draw(meshes.cube, if (biome == BiomeKind.STATION) 0xFF1D63B8.toInt() else 0xFF334155.toInt())

                    // Lush green foliage planters along Golden Alley!
                    if (biome == BiomeKind.GOLDEN_ALLEY) {
                        Matrix.setIdentityM(modelMatrix, 0)
                        Matrix.translateM(modelMatrix, 0, side * 5.3f, 1.3f, z - 8f)
                        Matrix.scaleM(modelMatrix, 0, 1.2f, 1.5f, 1.2f)
                        draw(meshes.sphere, 0xFF16A34A.toInt())
                    }

                    Matrix.setIdentityM(modelMatrix, 0)
                    Matrix.translateM(modelMatrix, 0, side * 4.5f, 6.95f, z)
                    Matrix.scaleM(modelMatrix, 0, 0.55f, 0.25f, 0.55f)
                    draw(meshes.sphere, 0xFFFEF08A.toInt(), emissive = 0.8f)
                }

                Matrix.setIdentityM(modelMatrix, 0)
                Matrix.translateM(modelMatrix, 0, 0f, 7.55f, z)
                Matrix.scaleM(modelMatrix, 0, 10.9f, if (biome == BiomeKind.STATION) 0.7f else 0.34f, if (biome == BiomeKind.STATION) 4.2f else 0.34f)
                draw(meshes.cube, if (biome == BiomeKind.STATION) 0xFFE2E8F0.toInt() else 0xFF475569.toInt())

                if (i % 2 == 0) {
                    val side = if ((i / 2) % 2 == 0) 1f else -1f
                    Matrix.setIdentityM(modelMatrix, 0)
                    Matrix.translateM(modelMatrix, 0, side * 5.56f, 3.2f, z - 10f)
                    Matrix.rotateM(modelMatrix, 0, -side * 90f, 0f, 1f, 0f)
                    Matrix.scaleM(modelMatrix, 0, 4.4f, 2.7f, 0.16f)
                    draw(meshes.cube, 0xFF1E293B.toInt())

                    Matrix.setIdentityM(modelMatrix, 0)
                    Matrix.translateM(modelMatrix, 0, side * 5.45f, 3.2f, z - 10f)
                    Matrix.rotateM(modelMatrix, 0, -side * 90f, 0f, 1f, 0f)
                    Matrix.scaleM(modelMatrix, 0, 4.0f, 2.3f, 1f)
                    draw(meshes.quadXY, 0xFFFFFFFF.toInt(), billboardTex, emissive = 0.12f)
                }
            }
        }
    }

    private fun drawCitySkyline(biome: BiomeKind) {
        val spacing = 20f
        val scrollOffset = (engine.worldScrollOffset * 0.45f) % spacing
        val palette = when (biome) {
            BiomeKind.CITY_STREET -> intArrayOf(0xFFFBC2B5.toInt(), 0xFFFDE68A.toInt(), 0xFF99F6E4.toInt(), 0xFFFDBA74.toInt(), 0xFF93C5FD.toInt())
            BiomeKind.GOLDEN_ALLEY -> intArrayOf(0xFFFCD34D.toInt(), 0xFFFB923C.toInt(), 0xFF6EE7B7.toInt(), 0xFFFDA4AF.toInt(), 0xFFA7F3D0.toInt())
            else -> intArrayOf(0xFF93C5FD.toInt(), 0xFFCBD5E1.toInt(), 0xFFFDE68A.toInt(), 0xFFFCA5A5.toInt(), 0xFFA7F3D0.toInt())
        }
        val count = if (quality == GraphicsQuality.LOW) 5 else 8
        val distOut = if (biome == BiomeKind.BRIDGE) 18.5f else 12.8f

        for (i in 0 until count) {
            val z = 10f - i * spacing + scrollOffset
            for (side in floatArrayOf(-1f, 1f)) {
                val seed = i * 7 + (if (side > 0f) 3 else 0)
                val height = 14f + (seed % 5) * 4.8f
                val width = 9f + (seed % 3) * 2.5f
                val x = side * (distOut + (seed % 3) * 1.4f)
                Matrix.setIdentityM(modelMatrix, 0)
                Matrix.translateM(modelMatrix, 0, x, height * 0.5f, z)
                Matrix.scaleM(modelMatrix, 0, width, height, 12f)
                draw(meshes.cube, palette[seed % palette.size], textures.buildingFacade, uvScaleX = 1f, uvScaleY = height / 14f)
            }
        }
    }

    private fun drawObstacles() {
        val list = engine.obstacles
        for (i in 0 until list.size) {
            val obs = list[i]
            when (obs.kind) {
                ObstacleKind.PARKED_TRAIN, ObstacleKind.RAMP_TRAIN, ObstacleKind.ONCOMING_TRAIN -> drawTrain(obs)
                ObstacleKind.BARRIER_LOW -> {
                    val x = obs.lane * SubwayGameEngine.LANE_WIDTH
                    for (side in floatArrayOf(-0.85f, 0.85f)) {
                        Matrix.setIdentityM(modelMatrix, 0)
                        Matrix.translateM(modelMatrix, 0, x + side, 0.55f, obs.z)
                        Matrix.scaleM(modelMatrix, 0, 0.16f, 1.1f, 0.16f)
                        draw(meshes.cube, 0xFF334155.toInt())
                    }
                    Matrix.setIdentityM(modelMatrix, 0)
                    Matrix.translateM(modelMatrix, 0, x, 0.82f, obs.z)
                    Matrix.scaleM(modelMatrix, 0, 2.2f, 0.62f, 0.24f)
                    draw(meshes.cube, 0xFFFFFFFF.toInt(), textures.barrierLow)
                }
                ObstacleKind.BARRIER_HIGH -> {
                    val x = obs.lane * SubwayGameEngine.LANE_WIDTH
                    for (side in floatArrayOf(-1.02f, 1.02f)) {
                        Matrix.setIdentityM(modelMatrix, 0)
                        Matrix.translateM(modelMatrix, 0, x + side, 1.25f, obs.z)
                        Matrix.scaleM(modelMatrix, 0, 0.18f, 2.5f, 0.18f)
                        draw(meshes.cube, 0xFF475569.toInt())
                    }
                    Matrix.setIdentityM(modelMatrix, 0)
                    Matrix.translateM(modelMatrix, 0, x, 1.82f, obs.z)
                    Matrix.scaleM(modelMatrix, 0, 2.25f, 1.18f, 0.26f)
                    draw(meshes.cube, 0xFFFFFFFF.toInt(), textures.barrierHigh)
                }
                ObstacleKind.BARRIER_FULL -> {
                    val x = obs.lane * SubwayGameEngine.LANE_WIDTH
                    Matrix.setIdentityM(modelMatrix, 0)
                    Matrix.translateM(modelMatrix, 0, x, 1.08f, obs.z)
                    Matrix.scaleM(modelMatrix, 0, 2.2f, 2.16f, 0.42f)
                    draw(meshes.cube, 0xFFFFFFFF.toInt(), textures.barrierLow)
                }
                ObstacleKind.SIGNAL_POST -> {
                    val x = obs.lane * SubwayGameEngine.LANE_WIDTH
                    Matrix.setIdentityM(modelMatrix, 0)
                    Matrix.translateM(modelMatrix, 0, x, 1.6f, obs.z)
                    Matrix.scaleM(modelMatrix, 0, 0.28f, 3.2f, 0.28f)
                    draw(meshes.cube, 0xFFEF4444.toInt())
                    Matrix.setIdentityM(modelMatrix, 0)
                    Matrix.translateM(modelMatrix, 0, x, 3.05f, obs.z)
                    Matrix.scaleM(modelMatrix, 0, 0.62f, 1.15f, 0.46f)
                    draw(meshes.cube, 0xFF0F172A.toInt())
                    val blinkRed = ((engine.runTime * 3f).toInt() % 2 == 0)
                    Matrix.setIdentityM(modelMatrix, 0)
                    Matrix.translateM(modelMatrix, 0, x, 3.32f, obs.z + 0.25f)
                    Matrix.scaleM(modelMatrix, 0, 0.30f, 0.30f, 0.14f)
                    draw(meshes.sphere, if (blinkRed) 0xFFEF4444.toInt() else 0xFF7F1D1D.toInt(), emissive = if (blinkRed) 0.9f else 0f)
                    Matrix.setIdentityM(modelMatrix, 0)
                    Matrix.translateM(modelMatrix, 0, x, 2.78f, obs.z + 0.25f)
                    Matrix.scaleM(modelMatrix, 0, 0.30f, 0.30f, 0.14f)
                    draw(meshes.sphere, if (!blinkRed) 0xFF10B981.toInt() else 0xFF064E3B.toInt(), emissive = if (!blinkRed) 0.9f else 0f)
                }
            }
        }
    }

    private fun drawTrain(obs: ObstacleEntity) {
        val x = obs.lane * SubwayGameEngine.LANE_WIDTH
        val texSide = textures.trainSides[obs.livery.textureIndex]
        val texFront = textures.trainFronts[obs.livery.textureIndex]

        Matrix.setIdentityM(modelMatrix, 0)
        Matrix.translateM(modelMatrix, 0, x, obs.height * 0.5f + 0.12f, obs.z)
        Matrix.scaleM(modelMatrix, 0, SubwayGameEngine.TRAIN_WIDTH, obs.height - 0.16f, obs.length)
        draw(meshes.cube, 0xFFFFFFFF.toInt(), texSide)

        Matrix.setIdentityM(modelMatrix, 0)
        Matrix.translateM(modelMatrix, 0, x, obs.height * 0.5f + 0.12f, obs.nearZ + 0.02f)
        Matrix.scaleM(modelMatrix, 0, SubwayGameEngine.TRAIN_WIDTH, obs.height - 0.16f, 1f)
        draw(meshes.quadXY, 0xFFFFFFFF.toInt(), texFront, emissive = if (obs.kind == ObstacleKind.ONCOMING_TRAIN) 0.25f else 0.06f)

        Matrix.setIdentityM(modelMatrix, 0)
        Matrix.translateM(modelMatrix, 0, x, obs.height + 0.02f, obs.z)
        Matrix.scaleM(modelMatrix, 0, SubwayGameEngine.TRAIN_WIDTH - 0.1f, 0.12f, obs.length - 0.1f)
        draw(meshes.cube, 0xFFE2E8F0.toInt())

        for (dz in floatArrayOf(-obs.length * 0.26f, obs.length * 0.26f)) {
            Matrix.setIdentityM(modelMatrix, 0)
            Matrix.translateM(modelMatrix, 0, x, obs.height + 0.18f, obs.z + dz)
            Matrix.scaleM(modelMatrix, 0, 1.35f, 0.22f, 2.2f)
            draw(meshes.cube, 0xFF94A3B8.toInt())
        }

        if (obs.kind == ObstacleKind.ONCOMING_TRAIN) {
            for (side in floatArrayOf(-0.62f, 0.62f)) {
                Matrix.setIdentityM(modelMatrix, 0)
                Matrix.translateM(modelMatrix, 0, x + side, 0.72f, obs.nearZ + 0.15f)
                Matrix.scaleM(modelMatrix, 0, 0.44f, 0.44f, 0.28f)
                draw(meshes.sphere, 0xFFFFF59D.toInt(), emissive = 1.0f)
            }
        }

        if (obs.hasRamp) {
            Matrix.setIdentityM(modelMatrix, 0)
            Matrix.translateM(modelMatrix, 0, x, 0f, obs.nearZ + obs.rampLength * 0.5f)
            Matrix.scaleM(modelMatrix, 0, SubwayGameEngine.TRAIN_WIDTH - 0.06f, obs.height, obs.rampLength)
            draw(meshes.ramp, 0xFFFFFFFF.toInt(), textures.rampStripes)
        }
    }

    private fun drawCoins() {
        val spin = engine.runTime * 190f
        val list = engine.coins
        for (i in 0 until list.size) {
            val c = list[i]
            if (c.collected) continue
            val bob = sin(engine.runTime * 4f + c.z * 0.4f) * 0.10f
            Matrix.setIdentityM(modelMatrix, 0)
            Matrix.translateM(modelMatrix, 0, c.x, c.y + bob, c.z)
            Matrix.rotateM(modelMatrix, 0, spin + c.z * 14f, 0f, 1f, 0f)
            Matrix.scaleM(modelMatrix, 0, 0.76f, 0.76f, 0.76f)
            draw(meshes.coinDisc, 0xFFFFFFFF.toInt(), textures.coinFace, emissive = 0.28f)
        }
    }

    private fun drawPowerUps() {
        val spin = engine.runTime * 120f
        val list = engine.powerUps
        for (i in 0 until list.size) {
            val pu = list[i]
            if (pu.collected) continue
            val x = pu.lane * SubwayGameEngine.LANE_WIDTH
            val bob = sin(engine.runTime * 4.5f + pu.z * 0.3f) * 0.16f
            val py = pu.y + bob

            when (pu.kind) {
                PowerUpKind.JETPACK -> {
                    // Dual-tank Red/Yellow Jetpack matching uploaded asset!
                    for (side in floatArrayOf(-0.24f, 0.24f)) {
                        Matrix.setIdentityM(modelMatrix, 0)
                        Matrix.translateM(modelMatrix, 0, x, py, pu.z)
                        Matrix.rotateM(modelMatrix, 0, spin, 0f, 1f, 0f)
                        Matrix.translateM(modelMatrix, 0, side, 0f, 0f)
                        Matrix.scaleM(modelMatrix, 0, 0.34f, 0.85f, 0.34f)
                        draw(meshes.cylinder, 0xFFFACC15.toInt(), emissive = 0.4f)

                        Matrix.setIdentityM(modelMatrix, 0)
                        Matrix.translateM(modelMatrix, 0, x, py, pu.z)
                        Matrix.rotateM(modelMatrix, 0, spin, 0f, 1f, 0f)
                        Matrix.translateM(modelMatrix, 0, side, 0.52f, 0f)
                        Matrix.scaleM(modelMatrix, 0, 0.34f, 0.28f, 0.34f)
                        draw(meshes.cone, 0xFFDC2626.toInt(), emissive = 0.45f)
                    }
                }
                PowerUpKind.COIN_MAGNET -> {
                    // U-shaped Magnet icon
                    for (side in floatArrayOf(-0.28f, 0.28f)) {
                        Matrix.setIdentityM(modelMatrix, 0)
                        Matrix.translateM(modelMatrix, 0, x, py, pu.z)
                        Matrix.rotateM(modelMatrix, 0, spin, 0f, 1f, 0f)
                        Matrix.translateM(modelMatrix, 0, side, 0.05f, 0f)
                        Matrix.scaleM(modelMatrix, 0, 0.22f, 0.68f, 0.22f)
                        draw(meshes.cube, 0xFFEF4444.toInt(), emissive = 0.45f)
                    }
                    Matrix.setIdentityM(modelMatrix, 0)
                    Matrix.translateM(modelMatrix, 0, x, py - 0.26f, pu.z)
                    Matrix.rotateM(modelMatrix, 0, spin, 0f, 1f, 0f)
                    Matrix.scaleM(modelMatrix, 0, 0.78f, 0.22f, 0.22f)
                    draw(meshes.cube, 0xFFEF4444.toInt(), emissive = 0.45f)
                }
                PowerUpKind.SUPER_SNEAKERS -> {
                    // Glowing green jumping boot silhouette
                    Matrix.setIdentityM(modelMatrix, 0)
                    Matrix.translateM(modelMatrix, 0, x, py - 0.08f, pu.z)
                    Matrix.rotateM(modelMatrix, 0, spin, 0f, 1f, 0f)
                    Matrix.scaleM(modelMatrix, 0, 0.48f, 0.34f, 0.88f)
                    draw(meshes.cube, 0xFF10B981.toInt(), emissive = 0.55f)
                    Matrix.setIdentityM(modelMatrix, 0)
                    Matrix.translateM(modelMatrix, 0, x, py + 0.22f, pu.z)
                    Matrix.rotateM(modelMatrix, 0, spin, 0f, 1f, 0f)
                    Matrix.translateM(modelMatrix, 0, 0f, 0f, 0.14f)
                    Matrix.scaleM(modelMatrix, 0, 0.42f, 0.42f, 0.42f)
                    draw(meshes.cube, 0xFF34D399.toInt(), emissive = 0.55f)
                }
                PowerUpKind.MULTIPLIER -> {
                    Matrix.setIdentityM(modelMatrix, 0)
                    Matrix.translateM(modelMatrix, 0, x, py, pu.z)
                    Matrix.rotateM(modelMatrix, 0, spin, 0f, 1f, 0f)
                    Matrix.scaleM(modelMatrix, 0, 0.92f, 0.92f, 0.25f)
                    draw(meshes.coinDisc, 0xFFFFD60A.toInt(), emissive = 0.7f)
                }
            }
            val glowColor = when (pu.kind) {
                PowerUpKind.COIN_MAGNET -> 0xFFEF4444.toInt()
                PowerUpKind.JETPACK -> 0xFFFFD60A.toInt()
                PowerUpKind.SUPER_SNEAKERS -> 0xFF10B981.toInt()
                PowerUpKind.MULTIPLIER -> 0xFFFFD60A.toInt()
            }
            Matrix.setIdentityM(modelMatrix, 0)
            Matrix.translateM(modelMatrix, 0, x, py, pu.z)
            Matrix.scaleM(modelMatrix, 0, 1.25f, 1.25f, 1.25f)
            draw(meshes.sphere, glowColor, emissive = 0.55f, alpha = 0.22f)
        }
    }

    private fun drawCollectibles() {
        val spin = engine.runTime * 95f
        val list = engine.collectibles
        for (i in 0 until list.size) {
            val col = list[i]
            if (col.collected) continue
            val x = col.lane * SubwayGameEngine.LANE_WIDTH
            val bob = sin(engine.runTime * 4.2f + col.z * 0.35f) * 0.16f
            val py = col.y + bob

            when (col.kind) {
                CollectibleKind.MYSTERY_BOX -> {
                    // Iconic yellow/blue ? Mystery Box cube
                    Matrix.setIdentityM(modelMatrix, 0)
                    Matrix.translateM(modelMatrix, 0, x, py, col.z)
                    Matrix.rotateM(modelMatrix, 0, spin, 0f, 1f, 0f)
                    Matrix.rotateM(modelMatrix, 0, 12f, 1f, 0f, 0f)
                    Matrix.scaleM(modelMatrix, 0, 1.02f, 1.02f, 1.02f)
                    draw(meshes.cube, 0xFFFFFFFF.toInt(), textures.mysteryBoxFace, emissive = 0.32f)

                    Matrix.setIdentityM(modelMatrix, 0)
                    Matrix.translateM(modelMatrix, 0, x, py, col.z)
                    Matrix.scaleM(modelMatrix, 0, 1.48f, 1.48f, 1.48f)
                    draw(meshes.sphere, 0xFFFACC15.toInt(), emissive = 0.7f, alpha = 0.22f)
                }
                CollectibleKind.STAR_KEY -> {
                    // Glowing Blue Star Key silhouette
                    Matrix.setIdentityM(modelMatrix, 0)
                    Matrix.translateM(modelMatrix, 0, x, py + 0.18f, col.z)
                    Matrix.rotateM(modelMatrix, 0, spin, 0f, 1f, 0f)
                    Matrix.scaleM(modelMatrix, 0, 0.56f, 0.56f, 0.22f)
                    draw(meshes.coinDisc, 0xFF00B4D8.toInt(), emissive = 0.85f)

                    Matrix.setIdentityM(modelMatrix, 0)
                    Matrix.translateM(modelMatrix, 0, x, py - 0.26f, col.z)
                    Matrix.rotateM(modelMatrix, 0, spin, 0f, 1f, 0f)
                    Matrix.scaleM(modelMatrix, 0, 0.18f, 0.62f, 0.16f)
                    draw(meshes.cube, 0xFF38BDF8.toInt(), emissive = 0.85f)

                    Matrix.setIdentityM(modelMatrix, 0)
                    Matrix.translateM(modelMatrix, 0, x, py, col.z)
                    Matrix.scaleM(modelMatrix, 0, 1.32f, 1.32f, 1.32f)
                    draw(meshes.sphere, 0xFF00D4FF.toInt(), emissive = 0.6f, alpha = 0.24f)
                }
                CollectibleKind.COIN_BAG -> {
                    // Chunky Brown/Gold Coin Bag matching uploaded image
                    Matrix.setIdentityM(modelMatrix, 0)
                    Matrix.translateM(modelMatrix, 0, x, py - 0.08f, col.z)
                    Matrix.rotateM(modelMatrix, 0, spin * 0.6f, 0f, 1f, 0f)
                    Matrix.scaleM(modelMatrix, 0, 0.88f, 0.84f, 0.72f)
                    draw(meshes.sphere, 0xFFB45309.toInt(), emissive = 0.25f)

                    Matrix.setIdentityM(modelMatrix, 0)
                    Matrix.translateM(modelMatrix, 0, x, py + 0.36f, col.z)
                    Matrix.scaleM(modelMatrix, 0, 0.42f, 0.24f, 0.42f)
                    draw(meshes.cone, 0xFFF59E0B.toInt(), emissive = 0.4f)

                    Matrix.setIdentityM(modelMatrix, 0)
                    Matrix.translateM(modelMatrix, 0, x, py, col.z)
                    Matrix.scaleM(modelMatrix, 0, 1.3f, 1.3f, 1.3f)
                    draw(meshes.sphere, 0xFFFACC15.toInt(), emissive = 0.6f, alpha = 0.22f)
                }
            }
        }
    }

    private fun drawShadows() {
        GLES20.glDepthMask(false)
        val shadowScale = (1.15f - engine.playerY * 0.08f).coerceIn(0.45f, 1.15f)
        Matrix.setIdentityM(modelMatrix, 0)
        val px = if (engine.isPreviewMode) 0f else engine.playerX
        val sy = if (engine.isPreviewMode) 0.03f else engine.groundY + 0.04f
        Matrix.translateM(modelMatrix, 0, px, sy, 0f)
        Matrix.scaleM(modelMatrix, 0, shadowScale, 1f, shadowScale * 1.1f)
        draw(meshes.quadXZ, 0xFFFFFFFF.toInt(), textures.shadowBlob)

        if (!engine.isPreviewMode) {
            Matrix.setIdentityM(modelMatrix, 0)
            Matrix.translateM(modelMatrix, 0, engine.policeX, 0.04f, engine.policeZ)
            Matrix.scaleM(modelMatrix, 0, 1.35f, 1f, 1.35f)
            draw(meshes.quadXZ, 0xFFFFFFFF.toInt(), textures.shadowBlob)
        }
        GLES20.glDepthMask(true)
    }

    private fun drawParticles() {
        val pool = engine.particles
        for (i in pool.indices) {
            val p = pool[i]
            if (!p.active) continue
            val t = (p.life / p.maxLife).coerceIn(0f, 1f)
            Matrix.setIdentityM(modelMatrix, 0)
            Matrix.translateM(modelMatrix, 0, p.x, p.y, p.z)
            val s = p.size * (0.4f + t * 0.8f)
            Matrix.scaleM(modelMatrix, 0, s, s, s)
            val argb = Color.rgb((p.r * 255).toInt(), (p.g * 255).toInt(), (p.b * 255).toInt())
            draw(meshes.sphere, argb, emissive = 0.6f, alpha = t)
        }
    }

    private fun draw(
        mesh: GlMesh,
        argb: Int,
        texId: Int = 0,
        uvScaleX: Float = 1f,
        uvScaleY: Float = 1f,
        uvOffsetX: Float = 0f,
        uvOffsetY: Float = 0f,
        emissive: Float = 0f,
        alpha: Float = 1f
    ) {
        Matrix.multiplyMM(mvpMatrix, 0, vpMatrix, 0, modelMatrix, 0)
        GLES20.glUniformMatrix4fv(worldShader.uMvpMatrix, 1, false, mvpMatrix, 0)
        GLES20.glUniformMatrix4fv(worldShader.uModelMatrix, 1, false, modelMatrix, 0)
        GLES20.glUniform4f(
            worldShader.uColor,
            Color.red(argb) / 255f,
            Color.green(argb) / 255f,
            Color.blue(argb) / 255f,
            alpha
        )
        GLES20.glUniform2f(worldShader.uUvScale, uvScaleX, uvScaleY)
        GLES20.glUniform2f(worldShader.uUvOffset, uvOffsetX, uvOffsetY)
        GLES20.glUniform1f(worldShader.uEmissive, emissive)
        if (texId != 0) {
            GLES20.glActiveTexture(GLES20.GL_TEXTURE0)
            GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, texId)
            GLES20.glUniform1i(worldShader.uTexture, 0)
            GLES20.glUniform1f(worldShader.uUseTexture, 1f)
        } else {
            GLES20.glUniform1f(worldShader.uUseTexture, 0f)
        }
        mesh.bindAndDraw(worldShader)
    }
}
