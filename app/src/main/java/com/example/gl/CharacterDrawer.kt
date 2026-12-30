package com.example.gl

import android.graphics.Color
import android.opengl.GLES20
import android.opengl.Matrix
import com.example.data.AccessoryKind
import com.example.data.CatSkin
import com.example.data.CharacterRigKind
import com.example.data.HoverboardStyle
import kotlin.math.cos
import kotlin.math.sin

/**
 * Draws articulated, expressive 3D characters using hierarchical transform stacks:
 * - Original Cat Runner skins (with ears, snout, whiskers, swaying tail, scarf, custom photo badge)
 * - New Humanoid & Costume Characters (Skater, Hoodie, Beanie, Tank, Shinobi, Bug Costume)
 * - Red/Yellow dual-tank Jetpack, Super Sneakers, striped Hoverboards
 * - Olive-green mustachioed Inspector + bounding K9 Guard Dog
 */
class CharacterDrawer(
    private val meshes: MeshLibrary,
    private val shader: WorldShader,
    private val textures: ProceduralTextures
) {
    private val mvp = FloatArray(16)
    private val stack = Array(8) { FloatArray(16) }
    private var sp = 0

    private fun push(m: FloatArray) {
        System.arraycopy(m, 0, stack[sp], 0, 16)
        sp++
    }

    private fun pop(dest: FloatArray) {
        sp--
        System.arraycopy(stack[sp], 0, dest, 0, 16)
    }

    private fun drawMesh(
        mesh: GlMesh,
        model: FloatArray,
        vp: FloatArray,
        argb: Int,
        texId: Int = 0,
        emissive: Float = 0f,
        alpha: Float = 1f
    ) {
        Matrix.multiplyMM(mvp, 0, vp, 0, model, 0)
        GLES20.glUniformMatrix4fv(shader.uMvpMatrix, 1, false, mvp, 0)
        GLES20.glUniformMatrix4fv(shader.uModelMatrix, 1, false, model, 0)
        GLES20.glUniform4f(
            shader.uColor,
            Color.red(argb) / 255f,
            Color.green(argb) / 255f,
            Color.blue(argb) / 255f,
            alpha
        )
        GLES20.glUniform2f(shader.uUvScale, 1f, 1f)
        GLES20.glUniform2f(shader.uUvOffset, 0f, 0f)
        GLES20.glUniform1f(shader.uEmissive, emissive)
        if (texId != 0) {
            GLES20.glActiveTexture(GLES20.GL_TEXTURE0)
            GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, texId)
            GLES20.glUniform1i(shader.uTexture, 0)
            GLES20.glUniform1f(shader.uUseTexture, 1f)
        } else {
            GLES20.glUniform1f(shader.uUseTexture, 0f)
        }
        mesh.bindAndDraw(shader)
    }

    fun drawCatRunner(
        vp: FloatArray,
        x: Float,
        y: Float,
        z: Float,
        yawDeg: Float,
        laneTiltDeg: Float,
        rollAngleDeg: Float,
        stridePhase: Float,
        squashY: Float,
        isJumping: Boolean,
        isRolling: Boolean,
        isJetpacking: Boolean,
        hasSneakers: Boolean,
        hoverboard: HoverboardStyle?,
        skin: CatSkin,
        useCustomPhotoBadge: Boolean,
        caughtHandsUp: Boolean,
        stumbling: Boolean
    ) {
        val root = FloatArray(16)
        Matrix.setIdentityM(root, 0)
        Matrix.translateM(root, 0, x, y, z)
        Matrix.rotateM(root, 0, yawDeg, 0f, 1f, 0f)
        Matrix.rotateM(root, 0, laneTiltDeg, 0f, 0f, 1f)

        if (hoverboard != null) {
            drawHoverboard(root, vp, hoverboard, stridePhase)
            Matrix.translateM(root, 0, 0f, 0.24f, 0f)
        }

        val invXZ = 1f / kotlin.math.sqrt(squashY.coerceIn(0.6f, 1.4f))
        Matrix.scaleM(root, 0, invXZ, squashY, invXZ)

        val bob = if (isRolling || isJetpacking) 0f else kotlin.math.abs(sin(stridePhase)) * 0.09f
        val stumbleZ = if (stumbling) sin(stridePhase * 2.2f) * 10f else 0f
        Matrix.translateM(root, 0, 0f, bob, 0f)
        Matrix.rotateM(root, 0, stumbleZ, 0f, 0f, 1f)

        if (isRolling) {
            Matrix.translateM(root, 0, 0f, 0.55f, 0f)
            Matrix.rotateM(root, 0, -rollAngleDeg, 1f, 0f, 0f)
            Matrix.translateM(root, 0, 0f, -0.55f, 0f)
        } else if (isJetpacking) {
            Matrix.translateM(root, 0, 0f, 0.7f, 0f)
            Matrix.rotateM(root, 0, -24f, 1f, 0f, 0f)
            Matrix.translateM(root, 0, 0f, -0.7f, 0f)
        }

        val swing = when {
            hoverboard != null -> 12f
            isJetpacking -> 18f
            isJumping -> 36f
            else -> sin(stridePhase) * 44f
        }

        val isCat = skin.rigKind == CharacterRigKind.CAT
        val legColor = skin.pantsColor ?: skin.outfitColor
        val shoeColor = if (hasSneakers) 0xFF00F5D4.toInt() else skin.accentColor
        val shoeEmissive = if (hasSneakers) 0.45f else 0f

        // --- Legs ---
        for (side in floatArrayOf(-1f, 1f)) {
            push(root)
            Matrix.translateM(root, 0, side * 0.19f, 0.58f, 0f)
            Matrix.rotateM(root, 0, side * swing, 1f, 0f, 0f)
            push(root)
            Matrix.translateM(root, 0, 0f, -0.24f, 0f)
            Matrix.scaleM(root, 0, 0.21f, 0.46f, 0.21f)
            drawMesh(meshes.cube, root, vp, legColor)
            pop(root)
            push(root)
            Matrix.translateM(root, 0, 0f, -0.50f, -0.09f)
            Matrix.scaleM(root, 0, 0.24f, if (hasSneakers) 0.22f else 0.16f, 0.36f)
            drawMesh(meshes.cube, root, vp, shoeColor, emissive = shoeEmissive)
            pop(root)
            pop(root)
        }

        // --- Torso ---
        push(root)
        Matrix.translateM(root, 0, 0f, 0.90f, 0f)
        val torsoW = if (skin.rigKind == CharacterRigKind.BUG_SUIT) 0.78f else 0.62f
        val torsoD = if (skin.rigKind == CharacterRigKind.BUG_SUIT) 0.62f else 0.40f
        if (skin.rigKind == CharacterRigKind.BUG_SUIT) {
            Matrix.scaleM(root, 0, torsoW, 0.78f, torsoD)
            drawMesh(meshes.sphere, root, vp, skin.outfitColor)
        } else {
            Matrix.scaleM(root, 0, torsoW, 0.64f, torsoD)
            drawMesh(meshes.cube, root, vp, skin.outfitColor)
        }
        pop(root)

        // Belly / inner shirt stripe
        if (skin.rigKind != CharacterRigKind.BUG_SUIT) {
            push(root)
            Matrix.translateM(root, 0, 0f, 0.90f, -0.21f)
            Matrix.scaleM(root, 0, 0.26f, 0.52f, 0.04f)
            drawMesh(meshes.cube, root, vp, skin.bellyColor)
            pop(root)
        }

        // Custom Photo Badge
        if (useCustomPhotoBadge && textures.customPhotoTexture != 0) {
            push(root)
            Matrix.translateM(root, 0, 0f, 0.94f, -0.23f)
            Matrix.rotateM(root, 0, 180f, 0f, 1f, 0f)
            Matrix.scaleM(root, 0, 0.36f, 0.36f, 1f)
            drawMesh(meshes.quadXY, root, vp, 0xFFFFFFFF.toInt(), texId = textures.customPhotoTexture, emissive = 0.2f)
            pop(root)
            push(root)
            Matrix.translateM(root, 0, 0f, 0.94f, 0.22f)
            Matrix.scaleM(root, 0, 0.34f, 0.34f, 1f)
            drawMesh(meshes.quadXY, root, vp, 0xFFFFFFFF.toInt(), texId = textures.customPhotoTexture, emissive = 0.2f)
            pop(root)
        }

        // --- Arms (Bug Suit gets extra pair!) ---
        val armColor = when (skin.rigKind) {
            CharacterRigKind.TANK -> skin.skinTone
            else -> skin.outfitColor
        }
        val handColor = if (isCat) skin.furColor else skin.skinTone
        for (side in floatArrayOf(-1f, 1f)) {
            push(root)
            Matrix.translateM(root, 0, side * 0.40f, 1.12f, 0f)
            if (caughtHandsUp) {
                Matrix.rotateM(root, 0, -145f, 1f, 0f, 0f)
            } else {
                Matrix.rotateM(root, 0, -side * swing * 0.85f, 1f, 0f, 0f)
            }
            push(root)
            Matrix.translateM(root, 0, 0f, -0.22f, 0f)
            Matrix.scaleM(root, 0, 0.18f, 0.44f, 0.18f)
            drawMesh(meshes.cube, root, vp, armColor)
            pop(root)
            push(root)
            Matrix.translateM(root, 0, 0f, -0.45f, 0f)
            Matrix.scaleM(root, 0, 0.18f, 0.18f, 0.18f)
            drawMesh(meshes.sphere, root, vp, handColor)
            pop(root)
            pop(root)

            if (skin.rigKind == CharacterRigKind.BUG_SUIT) {
                push(root)
                Matrix.translateM(root, 0, side * 0.38f, 0.82f, 0.04f)
                Matrix.rotateM(root, 0, side * -38f, 0f, 0f, 1f)
                Matrix.rotateM(root, 0, side * swing * 0.6f, 1f, 0f, 0f)
                Matrix.translateM(root, 0, 0f, -0.20f, 0f)
                Matrix.scaleM(root, 0, 0.14f, 0.42f, 0.14f)
                drawMesh(meshes.cube, root, vp, skin.accentColor)
                pop(root)
            }
        }

        // Scarf / Shinobi red belt sash
        if (isCat || skin.rigKind == CharacterRigKind.NINJA) {
            val sashY = if (skin.rigKind == CharacterRigKind.NINJA) 0.72f else 1.24f
            push(root)
            Matrix.translateM(root, 0, 0f, sashY, 0.04f)
            Matrix.scaleM(root, 0, 0.60f, 0.12f, 0.46f)
            drawMesh(meshes.cube, root, vp, skin.accentColor)
            pop(root)
            push(root)
            val scarfWave = sin(stridePhase * 1.4f) * 14f
            Matrix.translateM(root, 0, 0.06f, sashY - 0.04f, 0.25f)
            Matrix.rotateM(root, 0, 22f + scarfWave, 1f, 0f, 0f)
            Matrix.rotateM(root, 0, scarfWave * 0.6f, 0f, 1f, 0f)
            Matrix.translateM(root, 0, 0f, -0.06f, 0.28f)
            Matrix.scaleM(root, 0, 0.18f, 0.06f, 0.54f)
            drawMesh(meshes.cube, root, vp, skin.accentColor)
            pop(root)
        }

        // Cat Tail (only for cats!)
        if (isCat) {
            push(root)
            val tailWag = sin(stridePhase * 0.9f) * 24f
            Matrix.translateM(root, 0, 0f, 0.68f, 0.22f)
            Matrix.rotateM(root, 0, tailWag, 0f, 1f, 0f)
            Matrix.rotateM(root, 0, 48f, 1f, 0f, 0f)
            Matrix.translateM(root, 0, 0f, 0.34f, 0f)
            Matrix.scaleM(root, 0, 0.13f, 0.72f, 0.13f)
            drawMesh(meshes.cylinder, root, vp, skin.furColor)
            Matrix.translateM(root, 0, 0f, 0.52f, 0f)
            Matrix.scaleM(root, 0, 1.25f, 0.25f, 1.25f)
            drawMesh(meshes.sphere, root, vp, skin.bellyColor)
            pop(root)
        }

        // --- Red & Yellow Dual-Tank Jetpack (matching uploaded image!) ---
        if (isJetpacking) {
            push(root)
            Matrix.translateM(root, 0, 0f, 0.94f, 0.34f)
            for (side in floatArrayOf(-0.20f, 0.20f)) {
                push(root)
                Matrix.translateM(root, 0, side, 0f, 0f)
                Matrix.scaleM(root, 0, 0.25f, 0.56f, 0.25f)
                drawMesh(meshes.cylinder, root, vp, 0xFFFACC15.toInt(), emissive = 0.25f)
                // Red nozzle cap
                Matrix.translateM(root, 0, 0f, 0.52f, 0f)
                Matrix.scaleM(root, 0, 1.08f, 0.28f, 1.08f)
                drawMesh(meshes.cone, root, vp, 0xFFDC2626.toInt())
                pop(root)
                push(root)
                Matrix.translateM(root, 0, side, -0.34f, 0f)
                Matrix.scaleM(root, 0, 0.22f, 0.28f, 0.22f)
                drawMesh(meshes.cone, root, vp, 0xFFFF6B00.toInt(), emissive = 0.9f)
                pop(root)
            }
            pop(root)
        }

        // --- Head ---
        push(root)
        Matrix.translateM(root, 0, 0f, 1.56f, -0.02f)
        val headBob = sin(stridePhase * 0.5f) * 3f
        Matrix.rotateM(root, 0, headBob, 0f, 0f, 1f)

        if (isCat) {
            push(root)
            Matrix.scaleM(root, 0, 0.64f, 0.56f, 0.58f)
            drawMesh(meshes.sphere, root, vp, skin.furColor)
            pop(root)
            // Pointed ears
            for (side in floatArrayOf(-1f, 1f)) {
                push(root)
                Matrix.translateM(root, 0, side * 0.22f, 0.31f, 0.02f)
                Matrix.rotateM(root, 0, side * -14f, 0f, 0f, 1f)
                push(root)
                Matrix.scaleM(root, 0, 0.22f, 0.30f, 0.16f)
                drawMesh(meshes.cone, root, vp, skin.furColor)
                pop(root)
                push(root)
                Matrix.translateM(root, 0, 0f, -0.02f, -0.07f)
                Matrix.scaleM(root, 0, 0.12f, 0.18f, 0.06f)
                drawMesh(meshes.cone, root, vp, 0xFFF48FB1.toInt())
                pop(root)
                pop(root)
            }
            // Snout + nose
            push(root)
            Matrix.translateM(root, 0, 0f, -0.08f, -0.25f)
            Matrix.scaleM(root, 0, 0.26f, 0.16f, 0.18f)
            drawMesh(meshes.sphere, root, vp, skin.bellyColor)
            pop(root)
            push(root)
            Matrix.translateM(root, 0, 0f, -0.04f, -0.34f)
            Matrix.scaleM(root, 0, 0.09f, 0.07f, 0.07f)
            drawMesh(meshes.sphere, root, vp, 0xFFEC4899.toInt())
            pop(root)
        } else {
            drawHumanoidHeadExtras(root, vp, skin)
        }

        // Expressive eyes
        for (side in floatArrayOf(-1f, 1f)) {
            push(root)
            Matrix.translateM(root, 0, side * 0.15f, 0.05f, -0.26f)
            Matrix.scaleM(root, 0, 0.11f, 0.13f, 0.06f)
            drawMesh(meshes.sphere, root, vp, 0xFF0F172A.toInt())
            pop(root)
            push(root)
            Matrix.translateM(root, 0, side * 0.13f, 0.08f, -0.295f)
            Matrix.scaleM(root, 0, 0.04f, 0.045f, 0.02f)
            drawMesh(meshes.sphere, root, vp, 0xFFFFFFFF.toInt(), emissive = 0.6f)
            pop(root)
        }

        drawAccessory(root, vp, skin.accessory, skin.hatColor ?: skin.accentColor)
        pop(root)
    }

    private fun drawHumanoidHeadExtras(headRoot: FloatArray, vp: FloatArray, skin: CatSkin) {
        val baseColor = when (skin.rigKind) {
            CharacterRigKind.NINJA -> 0xFF1C1917.toInt()
            else -> skin.skinTone
        }
        push(headRoot)
        Matrix.scaleM(headRoot, 0, 0.56f, 0.56f, 0.54f)
        drawMesh(meshes.sphere, headRoot, vp, baseColor)
        pop(headRoot)

        when (skin.rigKind) {
            CharacterRigKind.NINJA -> {
                // Exposed skin eye band
                push(headRoot)
                Matrix.translateM(headRoot, 0, 0f, 0.05f, -0.22f)
                Matrix.scaleM(headRoot, 0, 0.44f, 0.15f, 0.12f)
                drawMesh(meshes.cube, headRoot, vp, skin.skinTone)
                pop(headRoot)
            }
            CharacterRigKind.TANK -> {
                // High-top flat-top fade hair
                push(headRoot)
                Matrix.translateM(headRoot, 0, 0f, 0.34f, 0.02f)
                Matrix.scaleM(headRoot, 0, 0.46f, 0.34f, 0.46f)
                drawMesh(meshes.cube, headRoot, vp, 0xFF3E2723.toInt())
                pop(headRoot)
            }
            CharacterRigKind.BEANIE -> {
                // Red knit beanie + blonde pigtails
                push(headRoot)
                Matrix.translateM(headRoot, 0, 0f, 0.24f, 0.02f)
                Matrix.scaleM(headRoot, 0, 0.58f, 0.28f, 0.58f)
                drawMesh(meshes.sphere, headRoot, vp, 0xFFB91C1C.toInt())
                pop(headRoot)
                for (side in floatArrayOf(-1f, 1f)) {
                    push(headRoot)
                    Matrix.translateM(headRoot, 0, side * 0.32f, -0.04f, 0.08f)
                    Matrix.scaleM(headRoot, 0, 0.20f, 0.24f, 0.20f)
                    drawMesh(meshes.sphere, headRoot, vp, 0xFFFDE047.toInt())
                    pop(headRoot)
                }
            }
            CharacterRigKind.BUG_SUIT -> {
                // Giant green bug hood, eyes & antennae!
                push(headRoot)
                Matrix.translateM(headRoot, 0, 0f, 0.16f, 0.08f)
                Matrix.scaleM(headRoot, 0, 0.72f, 0.64f, 0.66f)
                drawMesh(meshes.sphere, headRoot, vp, 0xFF65A30D.toInt())
                pop(headRoot)
                for (side in floatArrayOf(-1f, 1f)) {
                    push(headRoot)
                    Matrix.translateM(headRoot, 0, side * 0.24f, 0.36f, -0.18f)
                    Matrix.scaleM(headRoot, 0, 0.22f, 0.22f, 0.18f)
                    drawMesh(meshes.sphere, headRoot, vp, 0xFFFFFFFF.toInt())
                    pop(headRoot)
                    push(headRoot)
                    Matrix.translateM(headRoot, 0, side * 0.22f, 0.56f, 0f)
                    Matrix.rotateM(headRoot, 0, side * -18f, 0f, 0f, 1f)
                    Matrix.scaleM(headRoot, 0, 0.07f, 0.28f, 0.07f)
                    drawMesh(meshes.cylinder, headRoot, vp, 0xFF3F6212.toInt())
                    pop(headRoot)
                }
            }
            CharacterRigKind.HOODIE -> {
                push(headRoot)
                Matrix.translateM(headRoot, 0, 0f, 0.08f, 0.12f)
                Matrix.scaleM(headRoot, 0, 0.68f, 0.68f, 0.52f)
                drawMesh(meshes.sphere, headRoot, vp, skin.outfitColor)
                pop(headRoot)
            }
            else -> Unit
        }
    }

    private fun drawAccessory(headRoot: FloatArray, vp: FloatArray, kind: AccessoryKind, accent: Int) {
        when (kind) {
            AccessoryKind.HEADPHONES -> {
                push(headRoot)
                Matrix.translateM(headRoot, 0, 0f, 0.30f, 0f)
                Matrix.scaleM(headRoot, 0, 0.68f, 0.07f, 0.12f)
                drawMesh(meshes.cube, headRoot, vp, 0xFF00D4FF.toInt(), emissive = 0.18f)
                pop(headRoot)
                for (side in floatArrayOf(-1f, 1f)) {
                    push(headRoot)
                    Matrix.translateM(headRoot, 0, side * 0.34f, 0.04f, 0f)
                    Matrix.rotateM(headRoot, 0, 90f, 0f, 0f, 1f)
                    Matrix.scaleM(headRoot, 0, 0.24f, 0.13f, 0.24f)
                    drawMesh(meshes.cylinder, headRoot, vp, 0xFF00B4D8.toInt(), emissive = 0.2f)
                    pop(headRoot)
                }
            }
            AccessoryKind.CAP -> {
                push(headRoot)
                Matrix.translateM(headRoot, 0, 0f, 0.23f, 0.02f)
                Matrix.scaleM(headRoot, 0, 0.56f, 0.18f, 0.56f)
                drawMesh(meshes.sphere, headRoot, vp, accent)
                pop(headRoot)
                push(headRoot)
                Matrix.translateM(headRoot, 0, 0f, 0.16f, -0.32f)
                Matrix.scaleM(headRoot, 0, 0.44f, 0.05f, 0.28f)
                drawMesh(meshes.cube, headRoot, vp, 0xFF0F172A.toInt())
                pop(headRoot)
            }
            AccessoryKind.SHADES -> {
                push(headRoot)
                Matrix.translateM(headRoot, 0, 0f, 0.06f, -0.29f)
                Matrix.scaleM(headRoot, 0, 0.52f, 0.15f, 0.06f)
                drawMesh(meshes.cube, headRoot, vp, 0xFF0F172A.toInt(), emissive = 0.2f)
                pop(headRoot)
                push(headRoot)
                Matrix.translateM(headRoot, 0, 0f, 0.06f, -0.325f)
                Matrix.scaleM(headRoot, 0, 0.48f, 0.04f, 0.02f)
                drawMesh(meshes.cube, headRoot, vp, 0xFF00F5D4.toInt(), emissive = 0.7f)
                pop(headRoot)
            }
            AccessoryKind.CROWN -> {
                push(headRoot)
                Matrix.translateM(headRoot, 0, 0f, 0.30f, 0f)
                Matrix.scaleM(headRoot, 0, 0.40f, 0.14f, 0.40f)
                drawMesh(meshes.cylinder, headRoot, vp, 0xFFFFD60A.toInt(), emissive = 0.3f)
                pop(headRoot)
                for (i in -1..1) {
                    push(headRoot)
                    Matrix.translateM(headRoot, 0, i * 0.13f, 0.42f, -0.11f)
                    Matrix.scaleM(headRoot, 0, 0.10f, 0.16f, 0.10f)
                    drawMesh(meshes.cone, headRoot, vp, 0xFFFFD60A.toInt(), emissive = 0.3f)
                    pop(headRoot)
                }
            }
            AccessoryKind.CAPE -> {
                push(headRoot)
                Matrix.translateM(headRoot, 0, 0f, 0.14f, 0f)
                Matrix.scaleM(headRoot, 0, 0.62f, 0.09f, 0.58f)
                drawMesh(meshes.cube, headRoot, vp, 0xFFD63447.toInt())
                pop(headRoot)
            }
            AccessoryKind.NONE -> Unit
        }
    }

    private fun drawHoverboard(root: FloatArray, vp: FloatArray, board: HoverboardStyle, phase: Float) {
        val hover = sin(phase * 1.1f) * 0.04f
        push(root)
        Matrix.translateM(root, 0, 0f, 0.14f + hover, 0f)
        push(root)
        Matrix.scaleM(root, 0, 0.76f, 0.09f, 1.86f)
        if (board.isStriped) {
            drawMesh(meshes.cube, root, vp, 0xFFFFFFFF.toInt(), texId = textures.hoverboardStripe)
        } else {
            drawMesh(meshes.cube, root, vp, board.deckColor)
        }
        pop(root)
        push(root)
        Matrix.translateM(root, 0, 0f, 0.04f, 0f)
        Matrix.scaleM(root, 0, 0.32f, 0.04f, 1.65f)
        drawMesh(meshes.cube, root, vp, board.trimColor, emissive = 0.35f)
        pop(root)
        for (tz in floatArrayOf(-0.62f, 0.62f)) {
            push(root)
            Matrix.translateM(root, 0, 0f, -0.07f, tz)
            Matrix.scaleM(root, 0, 0.42f, 0.08f, 0.42f)
            drawMesh(meshes.cylinder, root, vp, board.glowColor, emissive = 0.9f)
            pop(root)
        }
        pop(root)
    }

    fun drawPoliceOfficer(
        vp: FloatArray,
        x: Float,
        y: Float,
        z: Float,
        stridePhase: Float,
        alert: Float
    ) {
        val root = FloatArray(16)
        Matrix.setIdentityM(root, 0)
        Matrix.translateM(root, 0, x, y + kotlin.math.abs(sin(stridePhase)) * 0.08f, z)
        val swing = sin(stridePhase) * 40f

        // Olive-green inspector uniform & brown trousers matching uploaded reference!
        val oliveUniform = 0xFF849D3A.toInt()
        val oliveDark = 0xFF5D7027.toInt()
        val brownPants = 0xFF78350F.toInt()
        val skinTone = 0xFFF1C27D.toInt()
        val gold = 0xFFFFD60A.toInt()

        for (side in floatArrayOf(-1f, 1f)) {
            push(root)
            Matrix.translateM(root, 0, side * 0.24f, 0.64f, 0f)
            Matrix.rotateM(root, 0, side * swing, 1f, 0f, 0f)
            push(root)
            Matrix.translateM(root, 0, 0f, -0.30f, 0f)
            Matrix.scaleM(root, 0, 0.26f, 0.58f, 0.26f)
            drawMesh(meshes.cube, root, vp, brownPants)
            pop(root)
            pop(root)
        }

        // Broad belly uniform torso
        push(root)
        Matrix.translateM(root, 0, 0f, 1.08f, 0f)
        Matrix.scaleM(root, 0, 0.94f, 0.84f, 0.64f)
        drawMesh(meshes.sphere, root, vp, oliveUniform)
        pop(root)

        push(root)
        Matrix.translateM(root, 0, 0f, 0.72f, 0f)
        Matrix.scaleM(root, 0, 0.88f, 0.14f, 0.58f)
        drawMesh(meshes.cube, root, vp, 0xFF451A03.toInt())
        pop(root)

        for (side in floatArrayOf(-1f, 1f)) {
            push(root)
            Matrix.translateM(root, 0, side * 0.54f, 1.32f, 0f)
            val armAngle = if (side > 0f && alert > 0.3f) -115f else -side * swing * 0.8f
            Matrix.rotateM(root, 0, armAngle, 1f, 0f, 0f)
            push(root)
            Matrix.translateM(root, 0, 0f, -0.28f, 0f)
            Matrix.scaleM(root, 0, 0.22f, 0.54f, 0.22f)
            drawMesh(meshes.cube, root, vp, oliveUniform)
            pop(root)
            push(root)
            Matrix.translateM(root, 0, 0f, -0.56f, 0f)
            Matrix.scaleM(root, 0, 0.18f, 0.18f, 0.18f)
            drawMesh(meshes.sphere, root, vp, skinTone)
            pop(root)
            pop(root)
        }

        push(root)
        Matrix.translateM(root, 0, 0f, 1.72f, 0f)
        push(root)
        Matrix.scaleM(root, 0, 0.54f, 0.56f, 0.54f)
        drawMesh(meshes.sphere, root, vp, skinTone)
        pop(root)
        // Bold dark inspector mustache!
        push(root)
        Matrix.translateM(root, 0, 0f, -0.05f, -0.27f)
        Matrix.scaleM(root, 0, 0.36f, 0.10f, 0.08f)
        drawMesh(meshes.cube, root, vp, 0xFF3E2723.toInt())
        pop(root)
        // Olive peaked cap
        push(root)
        Matrix.translateM(root, 0, 0f, 0.24f, 0f)
        Matrix.scaleM(root, 0, 0.62f, 0.20f, 0.62f)
        drawMesh(meshes.cylinder, root, vp, oliveDark)
        pop(root)
        push(root)
        Matrix.translateM(root, 0, 0f, 0.16f, -0.32f)
        Matrix.scaleM(root, 0, 0.48f, 0.05f, 0.26f)
        drawMesh(meshes.cube, root, vp, 0xFF1C1917.toInt())
        pop(root)
        push(root)
        Matrix.translateM(root, 0, 0f, 0.29f, -0.31f)
        Matrix.scaleM(root, 0, 0.14f, 0.14f, 0.06f)
        drawMesh(meshes.sphere, root, vp, gold, emissive = 0.3f)
        pop(root)
        pop(root)
    }

    fun drawPoliceDog(
        vp: FloatArray,
        x: Float,
        y: Float,
        z: Float,
        stridePhase: Float
    ) {
        val root = FloatArray(16)
        Matrix.setIdentityM(root, 0)
        Matrix.translateM(root, 0, x, y + kotlin.math.abs(sin(stridePhase * 1.2f)) * 0.10f, z)
        val bodyBrown = 0xFF7C4D2B.toInt()
        val darkMask = 0xFF271B12.toInt()
        val swing = sin(stridePhase * 1.25f) * 34f

        push(root)
        Matrix.translateM(root, 0, 0f, 0.46f, 0f)
        Matrix.scaleM(root, 0, 0.34f, 0.32f, 0.78f)
        drawMesh(meshes.cube, root, vp, bodyBrown)
        pop(root)

        push(root)
        Matrix.translateM(root, 0, 0f, 0.68f, -0.44f)
        Matrix.scaleM(root, 0, 0.30f, 0.28f, 0.38f)
        drawMesh(meshes.cube, root, vp, darkMask)
        pop(root)
        for (side in floatArrayOf(-1f, 1f)) {
            push(root)
            Matrix.translateM(root, 0, side * 0.11f, 0.88f, -0.36f)
            Matrix.scaleM(root, 0, 0.10f, 0.18f, 0.08f)
            drawMesh(meshes.cone, root, vp, darkMask)
            pop(root)
        }
        push(root)
        Matrix.translateM(root, 0, 0f, 0.60f, 0.44f)
        Matrix.rotateM(root, 0, cos(stridePhase * 2f) * 20f, 0f, 1f, 0f)
        Matrix.rotateM(root, 0, 42f, 1f, 0f, 0f)
        Matrix.scaleM(root, 0, 0.09f, 0.38f, 0.09f)
        drawMesh(meshes.cylinder, root, vp, darkMask)
        pop(root)

        val offsets = arrayOf(
            floatArrayOf(-0.13f, -0.26f, 1f),
            floatArrayOf(0.13f, -0.26f, -1f),
            floatArrayOf(-0.13f, 0.28f, -1f),
            floatArrayOf(0.13f, 0.28f, 1f),
        )
        for (o in offsets) {
            push(root)
            Matrix.translateM(root, 0, o[0], 0.36f, o[1])
            Matrix.rotateM(root, 0, o[2] * swing, 1f, 0f, 0f)
            Matrix.translateM(root, 0, 0f, -0.18f, 0f)
            Matrix.scaleM(root, 0, 0.11f, 0.34f, 0.11f)
            drawMesh(meshes.cube, root, vp, bodyBrown)
            pop(root)
        }
    }
}
