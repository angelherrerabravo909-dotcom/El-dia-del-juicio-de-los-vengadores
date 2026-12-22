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
            vec3 nWorld = uModel[0].xyz * aNormal.x + uModel[1].xyz * aNormal.y + uModel[2].xyz * aNormal.z;
            vNormal = normalize(nWorld + vec3(0.0, 0.00001, 0.0));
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
                if (uUseTex > 1.5 && t.a < 0.32) discard;
                base *= t.rgb;
            }
            float hemi = clamp(N.y * 0.5 + 0.5, 0.0, 1.0);
            vec3 ambient = mix(uGroundAmbient, uSkyAmbient, hemi);
            float ndl = max(dot(N, normalize(uSunDir)), 0.0);
            vec3 diff = uSunColor * ndl;
            vec3 H = normalize(normalize(uSunDir) + V);
            float spec = pow(max(dot(N, H), 0.0001), uSpecPower) * uSpecStrength * (0.35 + 0.65 * ndl);
            // Apocalyptic emerald cosmic rim from colliding planet above
            vec3 planetDir = normalize(vec3(-0.35, 0.68, -0.64));
            float rimNdl = max(dot(N, planetDir), 0.0);
            float fresnel = pow(max(1.0 - max(dot(N, V), 0.0), 0.0001), 2.8);
            vec3 rim = uRimColor * (fresnel * 0.65 + rimNdl * 0.25);

            vec3 lit = base * (ambient + diff) + spec * vec3(1.0, 0.96, 0.90) + rim * base * 0.55 + uEmissive;
            // Subtle photographic filmic highlight roll-off so sunlit rock, grass, and snow never clip flat
            vec3 mapped = lit / (vec3(1.0) + max(lit - vec3(0.76), vec3(0.0)) * 0.42);

            float dist = length(uCamPos - vWorldPos);
            float fogF = clamp(1.0 - exp(-pow(max(dist * uFogDensity, 0.0001), 1.45)), 0.0, 1.0);
            vec3 finalRgb = mix(mapped, uFogColor, fogF);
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
            vec3 nWorld = uModel[0].xyz * aNormal.x + uModel[1].xyz * aNormal.y + uModel[2].xyz * aNormal.z;
            vNormal = normalize(nWorld + vec3(0.0, 0.00001, 0.0));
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
            float fresnel = pow(max(1.0 - max(dot(N, V), 0.0), 0.0001), 2.35);
            vec3 atmoColor = mix(vec3(0.08, 0.92, 0.62), vec3(0.98, 0.68, 0.22), clamp(ndl * 0.5 + 0.5, 0.0, 1.0));
            color += atmoColor * fresnel * (1.15 + 0.55 * uProximity);

            // Blend lower limb subtly into apocalyptic sky dust only when viewed from city street below
            float camDist = length(uCamPos - vWorldPos);
            float farMask = smoothstep(55.0, 120.0, camDist);
            float horizonFade = smoothstep(-0.12, 0.22, normalize(vWorldPos - uCamPos).y);
            vec3 skyBlend = vec3(0.32, 0.16, 0.18);
            color = mix(color, skyBlend, (1.0 - horizonFade) * 0.52 * farMask);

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
        uniform float uBright;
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

        float fbm4(vec2 p) {
            float v = 0.0;
            float a = 0.5;
            for (int i = 0; i < 4; i++) {
                v += noise(p) * a;
                p = p * 2.04 + vec2(17.1, 31.7);
                a *= 0.5;
            }
            return v;
        }

        void main() {
            vec3 d = normalize(vDir);
            float h = clamp(d.y, 0.0, 1.0);

            if (uBright > 4.5) {
                if (uBright > 5.5) {
                    // Deadlands (south of The Shield): moody stormy emerald mist & brooding clouds
                    vec3 zenith = vec3(0.06, 0.14, 0.10);
                    vec3 horizon = vec3(0.18, 0.34, 0.22);
                    vec3 sky = mix(horizon, zenith, smoothstep(0.0, 0.72, h));
                    if (d.y > 0.01) {
                        vec2 cUv = d.xz / (d.y + 0.20) * 1.4 + vec2(uTime * 0.010, uTime * 0.006);
                        float c = fbm4(cUv);
                        float mask = smoothstep(0.38, 0.76, c) * smoothstep(0.01, 0.18, d.y);
                        sky = mix(sky, mix(vec3(0.09, 0.18, 0.12), vec3(0.26, 0.54, 0.34), c), mask * 0.78);
                    }
                    if (d.y < 0.0) {
                        sky = mix(horizon, vec3(0.06, 0.12, 0.08), clamp(-d.y * 4.5, 0.0, 1.0));
                    }
                    gl_FragColor = vec4(sky, 1.0);
                    return;
                }

                // Photorealistic Battleworld daylight sky matching user's mountain references:
                // Deep cerulean zenith -> vibrant azure -> bright sunlit cyan-white horizon!
                vec3 zenith = vec3(0.11, 0.38, 0.72);
                vec3 midSky = vec3(0.28, 0.58, 0.88);
                vec3 horizon = vec3(0.76, 0.87, 0.94);
                vec3 sky = mix(horizon, midSky, smoothstep(0.0, 0.34, h));
                sky = mix(sky, zenith, smoothstep(0.26, 0.92, h));

                // Warm natural sunlit Mie scattering halo
                vec3 sunDir = normalize(vec3(-0.56, 0.44, -0.64));
                float sunDot = max(dot(d, sunDir), 0.0);
                float sunHalo = pow(sunDot, 5.5);
                float sunCore = pow(sunDot, 160.0);
                sky += vec3(1.0, 0.94, 0.80) * (sunHalo * 0.28 + sunCore * 1.15);

                // Layered realistic puffy volumetric-shaded cumulus clouds!
                if (d.y > 0.015) {
                    vec2 cUv = d.xz / (d.y + 0.16) * 0.92 + vec2(uTime * 0.0055, -uTime * 0.0028);
                    float cBase = fbm4(cUv);
                    float cDetail = fbm4(cUv * 2.6 + vec2(4.2, -1.8));
                    float density = cBase * 0.76 + cDetail * 0.24;
                    float edge = smoothstep(0.45, 0.76, density) * smoothstep(0.015, 0.16, d.y);

                    // Fake self-shadowing by sampling slightly toward the sun
                    vec2 sunShift = normalize(sunDir.xz + vec2(0.001)) * 0.085;
                    float cLit = fbm4(cUv + sunShift);
                    float shadow = clamp((density - cLit) * 3.8 + 0.55, 0.18, 1.0);
                    vec3 cloudDark = mix(vec3(0.56, 0.65, 0.76), vec3(0.70, 0.76, 0.82), sunHalo);
                    vec3 cloudBright = mix(vec3(0.95, 0.97, 0.99), vec3(1.0, 0.97, 0.90), sunHalo * 0.85);
                    vec3 cloudCol = mix(cloudDark, cloudBright, smoothstep(0.22, 0.82, shadow));
                    // Silver lining rim near the sun
                    cloudCol += vec3(1.0, 0.95, 0.84) * sunHalo * (1.0 - edge * 0.5) * 0.24;

                    // Secondary wispy high-altitude cirrus veil
                    float cirrus = fbm4(cUv * 1.8 + vec2(-uTime * 0.002, 7.3));
                    float cirrusMask = smoothstep(0.56, 0.86, cirrus) * smoothstep(0.08, 0.45, d.y) * 0.28;
                    sky = mix(sky, vec3(0.94, 0.96, 1.0), cirrusMask);
                    sky = mix(sky, cloudCol, edge * 0.92);
                }

                // Soft atmospheric haze band right at the distant horizon
                float hBand = exp(-abs(d.y) * 10.5);
                sky = mix(sky, vec3(0.80, 0.89, 0.95), hBand * 0.42);
                if (d.y < 0.0) {
                    sky = mix(horizon, vec3(0.14, 0.34, 0.52), clamp(-d.y * 4.5, 0.0, 1.0));
                }
                gl_FragColor = vec4(sky, 1.0);
                return;
            }

            if (uBright > 3.5) {
                // Deep space void with crisp twinkling starfield & subtle multiverse nebula band!
                vec3 spaceCol = vec3(0.015, 0.018, 0.036);
                float band = exp(-pow(max((d.y * 0.85 + d.x * 0.25) * 3.8, 0.0001), 2.0));
                float n = noise(d.xz * 2.8 + vec2(d.y * 2.0, uTime * 0.002));
                spaceCol += mix(vec3(0.05, 0.14, 0.24), vec3(0.18, 0.06, 0.22), n) * band * 0.72;
                vec2 sUv1 = floor((d.xy + vec2(1.0)) * 85.0 + vec2(d.z * 37.0));
                float st1 = hash21(sUv1);
                if (st1 > 0.986) {
                    float tw = 0.65 + 0.35 * sin(uTime * 2.4 + st1 * 320.0);
                    vec3 sCol = mix(vec3(0.84, 0.92, 1.0), vec3(1.0, 0.90, 0.72), fract(st1 * 97.3));
                    spaceCol += sCol * tw * 1.15;
                }
                vec2 sUv2 = floor((d.zy + vec2(1.0)) * 52.0 - vec2(d.x * 29.0));
                float st2 = hash21(sUv2);
                if (st2 > 0.992) {
                    spaceCol += vec3(0.75, 0.88, 1.0) * 0.9;
                }
                gl_FragColor = vec4(spaceCol, 1.0);
                return;
            }

            if (uBright > 2.5) {
                // Golden-hour coral-peach sunset sky over Midtown Manhattan (Tierra-616!)
                vec3 zenith = vec3(0.26, 0.38, 0.56);
                vec3 midSky = vec3(0.68, 0.62, 0.62);
                vec3 horizon = vec3(0.98, 0.66, 0.48);
                vec3 sky = mix(horizon, midSky, smoothstep(0.0, 0.30, h));
                sky = mix(sky, zenith, smoothstep(0.26, 0.88, h));

                vec3 sunDir = normalize(vec3(-0.42, 0.24, -0.88));
                float sunGlow = pow(max(dot(d, sunDir), 0.0001), 7.5);
                float sunCore = pow(max(dot(d, sunDir), 0.0001), 58.0);
                sky += vec3(1.0, 0.72, 0.46) * (sunGlow * 0.32 + sunCore * 0.55);

                if (d.y > 0.02) {
                    vec2 uv = d.xz / (d.y + 0.26) * 1.18 + vec2(uTime * 0.006, -uTime * 0.003);
                    float c = noise(uv) * 0.64 + noise(uv * 2.3 + 1.9) * 0.36;
                    float cloudMask = smoothstep(0.46, 0.82, c) * smoothstep(0.02, 0.20, d.y);
                    vec3 cloudCol = mix(vec3(0.86, 0.74, 0.68), vec3(0.99, 0.78, 0.62), sunGlow);
                    sky = mix(sky, cloudCol, cloudMask * 0.48);
                }
                if (d.y < 0.0) {
                    sky = mix(horizon, vec3(0.32, 0.30, 0.34), clamp(-d.y * 4.5, 0.0, 1.0));
                }
                gl_FragColor = vec4(sky, 1.0);
                return;
            }

            if (uBright > 1.5) {
                // Overcast moody twilight sky for Latveria with warm pale-peach horizon glow!
                vec3 zenith = vec3(0.28, 0.30, 0.36);
                vec3 midSky = vec3(0.46, 0.48, 0.52);
                vec3 horizon = vec3(0.76, 0.66, 0.58);
                vec3 sky = mix(horizon, midSky, smoothstep(0.0, 0.28, h));
                sky = mix(sky, zenith, smoothstep(0.24, 0.85, h));

                if (d.y > 0.02) {
                    vec2 uv = d.xz / (d.y + 0.24) * 1.15 + vec2(uTime * 0.008, -uTime * 0.004);
                    float c = noise(uv) * 0.62 + noise(uv * 2.4 + 2.7) * 0.38;
                    float cloudMask = smoothstep(0.42, 0.80, c) * smoothstep(0.02, 0.20, d.y);
                    sky = mix(sky, vec3(0.32, 0.33, 0.38), cloudMask * 0.52);
                }
                if (d.y < 0.0) {
                    sky = mix(horizon, vec3(0.36, 0.38, 0.42), clamp(-d.y * 4.0, 0.0, 1.0));
                }
                gl_FragColor = vec4(sky, 1.0);
                return;
            }

            if (uBright > 0.5) {
                // Bright sunlit optimistic retro-futuristic sky for Tierra-828!
                vec3 zenith = vec3(0.14, 0.46, 0.84);
                vec3 midSky = vec3(0.42, 0.74, 0.94);
                vec3 horizon = vec3(0.84, 0.93, 0.96);
                vec3 sky = mix(horizon, midSky, smoothstep(0.0, 0.38, h));
                sky = mix(sky, zenith, smoothstep(0.30, 0.90, h));

                vec3 sunDir = normalize(vec3(0.48, 0.62, 0.62));
                float sunGlow = pow(max(dot(d, sunDir), 0.0001), 10.0);
                float sunCore = pow(max(dot(d, sunDir), 0.0001), 90.0);
                sky += vec3(1.0, 0.94, 0.78) * (sunGlow * 0.28 + sunCore * 0.65);

                if (d.y > 0.03) {
                    vec2 uv = d.xz / (d.y + 0.28) * 1.25 + vec2(uTime * 0.009, 0.0);
                    float c = noise(uv) * 0.65 + noise(uv * 2.2 + 3.1) * 0.35;
                    float cloudMask = smoothstep(0.50, 0.82, c) * smoothstep(0.03, 0.22, d.y);
                    sky = mix(sky, vec3(0.96, 0.98, 1.0), cloudMask * 0.65);
                }
                if (d.y < 0.0) {
                    sky = mix(horizon, vec3(0.56, 0.72, 0.80), clamp(-d.y * 4.0, 0.0, 1.0));
                }
                gl_FragColor = vec4(sky, 1.0);
                return;
            }

            vec3 zenith = vec3(0.04, 0.06, 0.14);
            vec3 midSky = mix(vec3(0.18, 0.09, 0.18), vec3(0.08, 0.24, 0.22), uProximity * 0.45);
            vec3 horizon = mix(vec3(0.46, 0.19, 0.16), vec3(0.58, 0.26, 0.14), uProximity * 0.5);

            vec3 sky = mix(horizon, midSky, smoothstep(0.0, 0.34, h));
            sky = mix(sky, zenith, smoothstep(0.28, 0.88, h));

            // Glowing incursion aura behind colliding planet direction
            vec3 planetDir = normalize(vec3(-0.22, 0.54, -0.81));
            float pGlow = pow(max(dot(d, planetDir), 0.0001), 4.2);
            float pCore = pow(max(dot(d, planetDir), 0.0001), 14.0);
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
                float ring = exp(-pow(max(abs(r - 0.72) * 5.8, 0.0001), 2.0));
                alpha *= ring;
            } else if (uMode > 0.5) {
                float r = length(vUv - vec2(0.5)) * 2.0;
                alpha *= clamp(1.0 - r * r, 0.0, 1.0);
            }
            if (alpha < 0.01) discard;
            gl_FragColor = vec4(uColor.rgb, alpha);
        }
    """

    // Lightweight panoramic skyline/mountain horizon ring shader with soft top edge blend
    const val HORIZON_VERT = """
        uniform mat4 uMVP;
        attribute vec3 aPos;
        attribute vec2 aUv;
        varying vec2 vUv;
        void main() {
            vUv = aUv;
            gl_Position = uMVP * vec4(aPos, 1.0);
        }
    """

    const val HORIZON_FRAG = """
        precision mediump float;
        uniform sampler2D uTex;
        uniform vec3 uTint;
        uniform float uAlpha;
        varying vec2 vUv;
        void main() {
            vec3 col = texture2D(uTex, vUv).rgb * uTint;
            // vUv.y = 0 at top rim, 1 at bottom rim -> gently fade top edge into sky dome!
            float topFade = smoothstep(0.0, 0.28, vUv.y);
            float botFade = 1.0 - smoothstep(0.88, 1.0, vUv.y) * 0.28;
            gl_FragColor = vec4(col, uAlpha * topFade * botFade);
        }
    """
}
