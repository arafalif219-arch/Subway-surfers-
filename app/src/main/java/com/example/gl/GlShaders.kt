package com.example.gl

import android.opengl.GLES20

/**
 * Custom GLSL ES 2.0 shaders with directional sunlit shading, hemisphere ambient fill,
 * optional texturing, emissive glow, and golden-hour atmospheric distance fog.
 */
class WorldShader {
    val programId: Int

    val uMvpMatrix: Int
    val uModelMatrix: Int
    val uColor: Int
    val uUseTexture: Int
    val uTexture: Int
    val uUvScale: Int
    val uUvOffset: Int
    val uFogColor: Int
    val uFogStart: Int
    val uFogEnd: Int
    val uLightDir: Int
    val uAmbientStrength: Int
    val uEmissive: Int

    val aPosition: Int
    val aNormal: Int
    val aTexCoord: Int

    init {
        val vertexSrc = """
            uniform mat4 uMvpMatrix;
            uniform mat4 uModelMatrix;
            uniform vec2 uUvScale;
            uniform vec2 uUvOffset;
            attribute vec3 aPosition;
            attribute vec3 aNormal;
            attribute vec2 aTexCoord;
            varying vec3 vWorldNormal;
            varying vec2 vTexCoord;
            varying float vFogDepth;
            void main() {
                vec4 worldPos = uModelMatrix * vec4(aPosition, 1.0);
                gl_Position = uMvpMatrix * vec4(aPosition, 1.0);
                vWorldNormal = normalize(mat3(uModelMatrix) * aNormal);
                vTexCoord = aTexCoord * uUvScale + uUvOffset;
                vFogDepth = gl_Position.w;
            }
        """.trimIndent()

        val fragmentSrc = """
            precision mediump float;
            uniform vec4 uColor;
            uniform float uUseTexture;
            uniform sampler2D uTexture;
            uniform vec3 uFogColor;
            uniform float uFogStart;
            uniform float uFogEnd;
            uniform vec3 uLightDir;
            uniform float uAmbientStrength;
            uniform float uEmissive;
            varying vec3 vWorldNormal;
            varying vec2 vTexCoord;
            varying float vFogDepth;
            void main() {
                vec4 base = uColor;
                if (uUseTexture > 0.5) {
                    vec4 tex = texture2D(uTexture, vTexCoord);
                    base = vec4(tex.rgb * uColor.rgb, tex.a * uColor.a);
                }
                if (base.a < 0.05) discard;

                vec3 n = normalize(vWorldNormal);
                float ndl = max(dot(n, normalize(uLightDir)), 0.0);
                // Hemisphere ambient: warm sky bounce above, cool slate bounce below
                float hemi = n.y * 0.5 + 0.5;
                vec3 skyFill = vec3(0.95, 0.92, 0.88);
                vec3 groundFill = vec3(0.45, 0.48, 0.62);
                vec3 ambient = mix(groundFill, skyFill, hemi) * uAmbientStrength;
                vec3 sunColor = vec3(1.0, 0.94, 0.82) * ndl * 0.72;
                vec3 lit = base.rgb * clamp(ambient + sunColor + vec3(uEmissive), 0.0, 1.35);

                float fogFactor = clamp((vFogDepth - uFogStart) / (uFogEnd - uFogStart), 0.0, 1.0);
                vec3 finalColor = mix(lit, uFogColor, fogFactor * fogFactor);
                gl_FragColor = vec4(finalColor, base.a);
            }
        """.trimIndent()

        programId = linkProgram(vertexSrc, fragmentSrc)
        uMvpMatrix = GLES20.glGetUniformLocation(programId, "uMvpMatrix")
        uModelMatrix = GLES20.glGetUniformLocation(programId, "uModelMatrix")
        uColor = GLES20.glGetUniformLocation(programId, "uColor")
        uUseTexture = GLES20.glGetUniformLocation(programId, "uUseTexture")
        uTexture = GLES20.glGetUniformLocation(programId, "uTexture")
        uUvScale = GLES20.glGetUniformLocation(programId, "uUvScale")
        uUvOffset = GLES20.glGetUniformLocation(programId, "uUvOffset")
        uFogColor = GLES20.glGetUniformLocation(programId, "uFogColor")
        uFogStart = GLES20.glGetUniformLocation(programId, "uFogStart")
        uFogEnd = GLES20.glGetUniformLocation(programId, "uFogEnd")
        uLightDir = GLES20.glGetUniformLocation(programId, "uLightDir")
        uAmbientStrength = GLES20.glGetUniformLocation(programId, "uAmbientStrength")
        uEmissive = GLES20.glGetUniformLocation(programId, "uEmissive")

        aPosition = GLES20.glGetAttribLocation(programId, "aPosition")
        aNormal = GLES20.glGetAttribLocation(programId, "aNormal")
        aTexCoord = GLES20.glGetAttribLocation(programId, "aTexCoord")
    }
}

class SkyShader {
    val programId: Int
    val aPosition: Int
    val uTopColor: Int
    val uMidColor: Int
    val uHorizonColor: Int

    init {
        val vertexSrc = """
            attribute vec2 aPosition;
            varying float vT;
            void main() {
                gl_Position = vec4(aPosition, 0.9999, 1.0);
                vT = aPosition.y * 0.5 + 0.5;
            }
        """.trimIndent()

        val fragmentSrc = """
            precision mediump float;
            uniform vec3 uTopColor;
            uniform vec3 uMidColor;
            uniform vec3 uHorizonColor;
            varying float vT;
            void main() {
                vec3 col = vT < 0.58
                    ? mix(uHorizonColor, uMidColor, clamp((vT - 0.36) / 0.22, 0.0, 1.0))
                    : mix(uMidColor, uTopColor, clamp((vT - 0.58) / 0.42, 0.0, 1.0));
                gl_FragColor = vec4(col, 1.0);
            }
        """.trimIndent()

        programId = linkProgram(vertexSrc, fragmentSrc)
        aPosition = GLES20.glGetAttribLocation(programId, "aPosition")
        uTopColor = GLES20.glGetUniformLocation(programId, "uTopColor")
        uMidColor = GLES20.glGetUniformLocation(programId, "uMidColor")
        uHorizonColor = GLES20.glGetUniformLocation(programId, "uHorizonColor")
    }
}

private fun compileShader(type: Int, source: String): Int {
    val id = GLES20.glCreateShader(type)
    GLES20.glShaderSource(id, source)
    GLES20.glCompileShader(id)
    val status = IntArray(1)
    GLES20.glGetShaderiv(id, GLES20.GL_COMPILE_STATUS, status, 0)
    if (status[0] == 0) {
        val log = GLES20.glGetShaderInfoLog(id)
        GLES20.glDeleteShader(id)
        error("Shader compile error: $log")
    }
    return id
}

private fun linkProgram(vertexSrc: String, fragmentSrc: String): Int {
    val vs = compileShader(GLES20.GL_VERTEX_SHADER, vertexSrc)
    val fs = compileShader(GLES20.GL_FRAGMENT_SHADER, fragmentSrc)
    val program = GLES20.glCreateProgram()
    GLES20.glAttachShader(program, vs)
    GLES20.glAttachShader(program, fs)
    GLES20.glLinkProgram(program)
    val status = IntArray(1)
    GLES20.glGetProgramiv(program, GLES20.GL_LINK_STATUS, status, 0)
    if (status[0] == 0) {
        val log = GLES20.glGetProgramInfoLog(program)
        GLES20.glDeleteProgram(program)
        error("Program link error: $log")
    }
    GLES20.glDeleteShader(vs)
    GLES20.glDeleteShader(fs)
    return program
}
