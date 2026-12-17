package com.example.marslastlight;

/** Small matrix helpers. Matrices are column-major float[16], as OpenGL expects. */
public final class MathUtil {

    private MathUtil() {}

    public static void perspective(float[] m, float fovyDeg, float aspect, float near, float far) {
        java.util.Arrays.fill(m, 0f);
        float f = (float) (1.0 / Math.tan(Math.toRadians(fovyDeg) / 2.0));
        m[0] = f / aspect;
        m[5] = f;
        m[10] = (far + near) / (near - far);
        m[11] = -1f;
        m[14] = (2f * far * near) / (near - far);
    }

    public static void lookAt(float[] m, float[] eye, float[] center, float[] up) {
        float[] f = normalize(new float[]{center[0] - eye[0], center[1] - eye[1], center[2] - eye[2]});
        float[] s = normalize(cross(f, up));
        float[] u = cross(s, f);
        java.util.Arrays.fill(m, 0f);
        m[0] = s[0]; m[4] = s[1]; m[8] = s[2];
        m[1] = u[0]; m[5] = u[1]; m[9] = u[2];
        m[2] = -f[0]; m[6] = -f[1]; m[10] = -f[2];
        m[12] = -dot(s, eye);
        m[13] = -dot(u, eye);
        m[14] = dot(f, eye);
        m[15] = 1f;
    }

    /** out = a * b */
    public static void multiply(float[] out, float[] a, float[] b) {
        float[] r = new float[16];
        for (int col = 0; col < 4; col++) {
            for (int row = 0; row < 4; row++) {
                float sum = 0f;
                for (int k = 0; k < 4; k++) {
                    sum += a[k * 4 + row] * b[col * 4 + k];
                }
                r[col * 4 + row] = sum;
            }
        }
        System.arraycopy(r, 0, out, 0, 16);
    }

    /** Model matrix: translate then scale (no rotation). */
    public static void model(float[] m, float tx, float ty, float tz, float sx, float sy, float sz) {
        java.util.Arrays.fill(m, 0f);
        m[0] = sx;
        m[5] = sy;
        m[10] = sz;
        m[12] = tx;
        m[13] = ty;
        m[14] = tz;
        m[15] = 1f;
    }

    public static float[] normalize(float[] v) {
        float len = (float) Math.sqrt(v[0] * v[0] + v[1] * v[1] + v[2] * v[2]);
        if (len < 1e-6f) return new float[]{0f, 1f, 0f};
        return new float[]{v[0] / len, v[1] / len, v[2] / len};
    }

    public static float[] cross(float[] a, float[] b) {
        return new float[]{
            a[1] * b[2] - a[2] * b[1],
            a[2] * b[0] - a[0] * b[2],
            a[0] * b[1] - a[1] * b[0]
        };
    }

    public static float dot(float[] a, float[] b) {
        return a[0] * b[0] + a[1] * b[1] + a[2] * b[2];
    }

    public static float clamp(float v, float lo, float hi) {
        return Math.max(lo, Math.min(hi, v));
    }
}
