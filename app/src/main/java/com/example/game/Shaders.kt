package com.example.game

import android.opengl.GLES20
import android.util.Log

class ShaderProgram(vertexSrc: String, fragmentSrc: String) {
    val id: Int

    init {
        val vs = compile(GLES20.GL_VERTEX_SHADER, vertexSrc)
        val fs = compile(GLES20.GL_FRAGMENT_SHADER, fragmentSrc)
        id = GLES20.glCreateProgram()
        GLES20.glAttachShader(id, vs)
        GLES20.glAttachShader(id, fs)
        GLES20.glLinkProgram(id)
        val status = IntArray(1)
        GLES20.glGetProgramiv(id, GLES20.GL_LINK_STATUS, status, 0)
        if (status[0] == 0) {
            val info = GLES20.glGetProgramInfoLog(id)
            Log.e("ShaderProgram", "Link failed: $info")
        }
        GLES20.glDeleteShader(vs)
        GLES20.glDeleteShader(fs)
    }

    fun use() = GLES20.glUseProgram(id)

    fun attr(name: String): Int = GLES20.glGetAttribLocation(id, name)

    fun uni(name: String): Int = GLES20.glGetUniformLocation(id, name)

    private fun compile(type: Int, src: String): Int {
        val shader = GLES20.glCreateShader(type)
        GLES20.glShaderSource(shader, src)
        GLES20.glCompileShader(shader)
        val status = IntArray(1)
        GLES20.glGetShaderiv(shader, GLES20.GL_COMPILE_STATUS, status, 0)
        if (status[0] == 0) {
            val info = GLES20.glGetShaderInfoLog(shader)
            Log.e("ShaderProgram", "Compile failed ($type): $info")
        }
        return shader
    }
}

object Shaders {

    // Main lit shader: directional sun + apocalyptic emerald/crimson rim + Blinn-Phong specular + fog
    const val WORLD_VERT = """
        uniform mat4 uMVP;
        uniform mat4 uModel;
        uniform vec2 uUvScale;
        attribute vec3 aPos;
        attribute vec3 aNormal;
        attribute vec2 aUv;
        varying vec3 vWorldPos;
        varying vec3 vNormal;
        varying vec2 vUv;
        void main() {
            vec4 world = uModel * vec4(aPos, 1.0);
            vWorldPos = world.xyz;
            vNormal = normalize(mat3(uModel[0].xyz, uModel[1].xyz, uModel[2].xyz) * aNormal);
            vUv = aUv * uUvScale;
            gl_Position = uMVP * vec4(aPos, 1.0);
        }
    """

    const val WORLD_FRAG = """
        precision mediump float;
        uniform vec3 uColor;
        uniform vec3 uEmissive;
        uniform vec3 uSunDir;
        uniform vec3 uSunColor;
        uniform vec3 uRimColor;
        uniform vec3 uSkyAmbient;
        uniform vec3 uGroundAmbient;
        uniform vec3 uFogColor;
        uniform vec3 uCamPos;
        uniform float uFogDensity;
        uniform float uSpecStrength;
        uniform float uSpecPower;
        uniform float uUseTex;
        uniform float uAlpha;
        uniform sampler2D uTex;
        varying vec3 vWorldPos;
        varying vec3 vNormal;
        varying vec2 vUv;
        void main() {
            vec3 N = normalize(vNormal);
            vec3 V = normalize(uCamPos - vWorldPos);
            vec3 base = uColor;
            if (uUseTex > 0.5) {
                vec4 t = texture2D(uTex, vUv);
                base *= t.rgb;
            }
            float hemi = clamp(N.y * 0.5 + 0.5, 0.0, 1.0);
            vec3 ambient = mix(uGroundAmbient, uSkyAmbient, hemi);
            float ndl = max(dot(N, normalize(uSunDir)), 0.0);
            vec3 diff = uSunColor * ndl;
            vec3 H = normalize(normalize(uSunDir) + V);
            float spec = pow(max(dot(N, H), 0.0), uSpecPower) * uSpecStrength * (0.35 + 0.65 * ndl);
            // Apocalyptic emerald cosmic rim from colliding planet above
            vec3 planetDir = normalize(vec3(-0.35, 0.68, -0.64));
            float rimNdl = max(dot(N, planetDir), 0.0);
            float fresnel = pow(1.0 - max(dot(N, V), 0.0), 2.8);
            vec3 rim = uRimColor * (fresnel * 0.65 + rimNdl * 0.25);

            vec3 lit = base * (ambient + diff) + spec * vec3(1.0, 0.96, 0.92) + rim * base * 0.75 + uEmissive;

            float dist = length(uCamPos - vWorldPos);
            float fogF = clamp(1.0 - exp(-pow(dist * uFogDensity, 1.45)), 0.0, 1.0);
            vec3 finalRgb = mix(lit, uFogColor, fogF);
            gl_FragColor = vec4(finalRgb, uAlpha);
        }
    """

    // Colliding alternate Earth shader: glowing tectonic fissures + emerald terminator + atmospheric scatter
    const val PLANET_VERT = """
        uniform mat4 uMVP;
        uniform mat4 uModel;
        attribute vec3 aPos;
        attribute vec3 aNormal;
        attribute vec2 aUv;
        varying vec3 vWorldPos;
        varying vec3 vNormal;
        varying vec2 vUv;
        void main() {
            vec4 world = uModel * vec4(aPos, 1.0);
            vWorldPos = world.xyz;
            vNormal = normalize(mat3(uModel[0].xyz, uModel[1].xyz, uModel[2].xyz) * aNormal);
            vUv = aUv;
            gl_Position = uMVP * vec4(aPos, 1.0);
        }
    """

    const val PLANET_FRAG = """
        precision mediump float;
        uniform sampler2D uTex;
        uniform vec3 uCamPos;
        uniform vec3 uSunDir;
        uniform float uTime;
        uniform float uProximity;
        varying vec3 vWorldPos;
        varying vec3 vNormal;
        varying vec2 vUv;
        void main() {
            vec3 N = normalize(vNormal);
            vec3 V = normalize(uCamPos - vWorldPos);
            vec3 L = normalize(uSunDir);
            vec3 tex = texture2D(uTex, vUv).rgb;

            // Detect bright warm city/crack pixels so tectonic fissures glow on the dark side
            float glowMask = smoothstep(0.45, 0.90, max(tex.r * 1.15, tex.g * 1.05));
            float ndl = dot(N, L);
            float litFactor = smoothstep(-0.28, 0.72, ndl);

            vec3 daySide = tex * vec3(1.18, 1.06, 0.96);
            vec3 nightSide = tex * vec3(0.24, 0.34, 0.42);
            vec3 color = mix(nightSide, daySide, litFactor);

            // Pulse the Doomsday emerald/gold incursion fractures
            float pulse = 0.78 + 0.22 * sin(uTime * 2.4 + vUv.x * 12.0);
            vec3 crackGlow = mix(vec3(0.10, 0.96, 0.60), vec3(1.0, 0.72, 0.16), smoothstep(0.55, 0.95, tex.r));
            color += crackGlow * glowMask * (0.35 + 0.55 * uProximity) * pulse;

            // Lush emerald + gold atmospheric Fresnel limb
            float fresnel = pow(1.0 - max(dot(N, V), 0.0), 2.35);
            vec3 atmoColor = mix(vec3(0.08, 0.92, 0.62), vec3(0.98, 0.68, 0.22), clamp(ndl * 0.5 + 0.5, 0.0, 1.0));
            color += atmoColor * fresnel * (1.15 + 0.55 * uProximity);

            // Blend lower limb subtly into apocalyptic sky dust
            float horizonFade = smoothstep(-0.12, 0.22, normalize(vWorldPos - uCamPos).y);
            vec3 skyBlend = vec3(0.32, 0.16, 0.18);
            color = mix(skyBlend, color, 0.38 + 0.62 * horizonFade);

            gl_FragColor = vec4(color, 1.0);
        }
    """

    // Apocalyptic Doomsday sky dome shader: crimson-amber horizon, bruised violet zenith, emerald rift clouds, stars
    const val SKY_VERT = """
        uniform mat4 uMVP;
        attribute vec3 aPos;
        varying vec3 vDir;
        void main() {
            vDir = normalize(aPos);
            gl_Position = uMVP * vec4(aPos, 1.0);
        }
    """

    const val SKY_FRAG = """
        precision mediump float;
        uniform float uTime;
        uniform float uProximity;
        varying vec3 vDir;

        float hash21(vec2 p) {
            p = fract(p * vec2(123.34, 456.21));
            p += dot(p, p + 45.32);
            return fract(p.x * p.y);
        }

        float noise(vec2 p) {
            vec2 i = floor(p);
            vec2 f = fract(p);
            vec2 u = f * f * (3.0 - 2.0 * f);
            return mix(
                mix(hash21(i), hash21(i + vec2(1.0, 0.0)), u.x),
                mix(hash21(i + vec2(0.0, 1.0)), hash21(i + vec2(1.0, 1.0)), u.x),
                u.y
            );
        }

        void main() {
            vec3 d = normalize(vDir);
            float h = clamp(d.y, 0.0, 1.0);

            vec3 zenith = vec3(0.04, 0.06, 0.14);
            vec3 midSky = mix(vec3(0.18, 0.09, 0.18), vec3(0.08, 0.24, 0.22), uProximity * 0.45);
            vec3 horizon = mix(vec3(0.46, 0.19, 0.16), vec3(0.58, 0.26, 0.14), uProximity * 0.5);

            vec3 sky = mix(horizon, midSky, smoothstep(0.0, 0.34, h));
            sky = mix(sky, zenith, smoothstep(0.28, 0.88, h));

            // Glowing incursion aura behind colliding planet direction
            vec3 planetDir = normalize(vec3(-0.28, 0.46, -0.84));
            float pGlow = pow(max(dot(d, planetDir), 0.0), 4.2);
            float pCore = pow(max(dot(d, planetDir), 0.0), 14.0);
            sky += vec3(0.08, 0.85, 0.56) * pGlow * (0.42 + 0.35 * uProximity);
            sky += vec3(0.95, 0.64, 0.20) * pCore * 0.42;

            // Stylized swirling ash / storm clouds (fast 2-octave fbm)
            if (d.y > 0.02) {
                vec2 uv = d.xz / (d.y + 0.22) * 1.45 + vec2(uTime * 0.014, -uTime * 0.008);
                float c = noise(uv) * 0.65 + noise(uv * 2.3 + 4.1) * 0.35;
                float cloudMask = smoothstep(0.46, 0.78, c) * smoothstep(0.02, 0.26, d.y);
                vec3 cloudCol = mix(vec3(0.24, 0.14, 0.18), vec3(0.16, 0.46, 0.36), pGlow);
                sky = mix(sky, cloudCol, cloudMask * 0.58);
            }

            // Faint crisp stars near upper sky
            if (d.y > 0.22) {
                vec2 sUv = floor(d.xz / (d.y + 0.35) * 95.0);
                float st = hash21(sUv);
                if (st > 0.992) {
                    float twinkle = 0.6 + 0.4 * sin(uTime * 3.0 + st * 400.0);
                    sky += vec3(0.88, 0.94, 1.0) * twinkle * smoothstep(0.22, 0.65, d.y) * 0.85;
                }
            }

            // Ground skirt tint below horizon
            if (d.y < 0.0) {
                sky = mix(horizon, vec3(0.07, 0.06, 0.09), clamp(-d.y * 5.0, 0.0, 1.0));
            }
            gl_FragColor = vec4(sky, 1.0);
        }
    """

    // Unlit translucent / additive glow shader for particles, web strands, energy rings, shadows
    const val GLOW_VERT = """
        uniform mat4 uMVP;
        attribute vec3 aPos;
        attribute vec2 aUv;
        varying vec2 vUv;
        void main() {
            vUv = aUv;
            gl_Position = uMVP * vec4(aPos, 1.0);
        }
    """

    const val GLOW_FRAG = """
        precision mediump float;
        uniform vec4 uColor;
        uniform float uMode; // 0=solid, 1=soft radial dot, 2=ring halo
        varying vec2 vUv;
        void main() {
            float alpha = uColor.a;
            if (uMode > 1.5) {
                float r = length(vUv - vec2(0.5)) * 2.0;
                float ring = exp(-pow((r - 0.72) * 5.8, 2.0));
                alpha *= ring;
            } else if (uMode > 0.5) {
                float r = length(vUv - vec2(0.5)) * 2.0;
                alpha *= clamp(1.0 - r * r, 0.0, 1.0);
            }
            if (alpha < 0.01) discard;
            gl_FragColor = vec4(uColor.rgb, alpha);
        }
    """
}
