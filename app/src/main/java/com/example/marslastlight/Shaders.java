package com.example.marslastlight;

/** GLSL source code. GLSL ES 1.00 (OpenGL ES 2.0), supported by all Android phones. */
public final class Shaders {

    private Shaders() {}

    /** Lit surfaces: terrain, rocks, buildings. Sun light, ambient light and distance fog. */
    public static final String LIT_VS =
        "uniform mat4 uMVP;\n" +
        "uniform mat4 uModel;\n" +
        "uniform vec3 uEye;\n" +
        "attribute vec3 aPos;\n" +
        "attribute vec3 aNormal;\n" +
        "attribute vec3 aColor;\n" +
        "varying vec3 vNormal;\n" +
        "varying vec3 vColor;\n" +
        "varying float vDist;\n" +
        "void main() {\n" +
        "  vec4 world = uModel * vec4(aPos, 1.0);\n" +
        "  gl_Position = uMVP * vec4(aPos, 1.0);\n" +
        "  vNormal = mat3(uModel) * aNormal;\n" +
        "  vColor = aColor;\n" +
        "  vDist = distance(world.xyz, uEye);\n" +
        "}\n";

    public static final String LIT_FS =
        "precision mediump float;\n" +
        "uniform vec3 uSunDir;\n" +
        "uniform vec3 uSunColor;\n" +
        "uniform vec3 uAmbient;\n" +
        "uniform vec3 uFogColor;\n" +
        "uniform float uFogDensity;\n" +
        "uniform vec3 uTint;\n" +
        "varying vec3 vNormal;\n" +
        "varying vec3 vColor;\n" +
        "varying float vDist;\n" +
        "void main() {\n" +
        "  vec3 n = normalize(vNormal);\n" +
        "  float diff = max(dot(n, normalize(uSunDir)), 0.0);\n" +
        "  vec3 base = vColor * uTint;\n" +
        "  vec3 lit = base * (uAmbient + uSunColor * diff);\n" +
        "  float fog = 1.0 - exp(-uFogDensity * uFogDensity * vDist * vDist);\n" +
        "  gl_FragColor = vec4(mix(lit, uFogColor, clamp(fog, 0.0, 1.0)), 1.0);\n" +
        "}\n";

    /** Flat colour (route line). */
    public static final String FLAT_VS =
        "uniform mat4 uMVP;\n" +
        "attribute vec3 aPos;\n" +
        "void main() {\n" +
        "  gl_Position = uMVP * vec4(aPos, 1.0);\n" +
        "}\n";

    public static final String FLAT_FS =
        "precision mediump float;\n" +
        "uniform vec4 uColor;\n" +
        "void main() {\n" +
        "  gl_FragColor = uColor;\n" +
        "}\n";

    /** Soft round dust particles. */
    public static final String POINT_VS =
        "uniform mat4 uMVP;\n" +
        "uniform float uPointSize;\n" +
        "attribute vec3 aPos;\n" +
        "void main() {\n" +
        "  gl_Position = uMVP * vec4(aPos, 1.0);\n" +
        "  gl_PointSize = uPointSize;\n" +
        "}\n";

    public static final String POINT_FS =
        "precision mediump float;\n" +
        "uniform vec4 uColor;\n" +
        "void main() {\n" +
        "  vec2 c = gl_PointCoord - vec2(0.5, 0.5);\n" +
        "  float a = clamp(1.0 - length(c) * 2.0, 0.0, 1.0);\n" +
        "  gl_FragColor = vec4(uColor.rgb, uColor.a * a);\n" +
        "}\n";

    /** Full-screen sky gradient with a glowing sun. Drawn first, behind everything. */
    public static final String SKY_VS =
        "attribute vec3 aPos;\n" +
        "void main() {\n" +
        "  gl_Position = vec4(aPos.xy, 0.999, 1.0);\n" +
        "}\n";

    public static final String SKY_FS =
        "precision mediump float;\n" +
        "uniform vec3 uTop;\n" +
        "uniform vec3 uHor;\n" +
        "uniform vec2 uSun;\n" +
        "uniform vec2 uRes;\n" +
        "void main() {\n" +
        "  vec2 uv = gl_FragCoord.xy / uRes;\n" +
        "  vec3 c = mix(uHor, uTop, pow(uv.y, 1.6));\n" +
        "  float d = distance(uv * vec2(uRes.x / uRes.y, 1.0), uSun * vec2(uRes.x / uRes.y, 1.0));\n" +
        "  c += vec3(1.0, 0.7, 0.4) * pow(clamp(1.0 - d / 0.45, 0.0, 1.0), 2.0) * 0.6;\n" +
        "  gl_FragColor = vec4(c, 1.0);\n" +
        "}\n";
}
