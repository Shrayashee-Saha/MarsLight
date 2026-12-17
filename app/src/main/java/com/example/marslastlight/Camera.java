package com.example.marslastlight;

/** Third-person follow camera. Sits behind and above the astronaut and eases toward it. */
public class Camera {

    private float ex, ey, ez;        // eye position
    private float cx, cy, cz;        // look-at point
    private boolean started = false;

    public void snapTo(float targetX, float targetY, float targetZ) {
        cx = targetX; cy = targetY + 1.2f; cz = targetZ;
        ex = targetX; ey = targetY + 6f;   ez = targetZ - 8f;
        started = true;
    }

    /** Smoothly follows the target. Smoothing is frame-rate independent. */
    public void update(float targetX, float targetY, float targetZ, float dt) {
        if (!started) { snapTo(targetX, targetY, targetZ); return; }
        float k = 1f - (float) Math.exp(-6f * dt);
        float wantEx = targetX, wantEy = targetY + 6f, wantEz = targetZ - 8f;
        float wantCx = targetX, wantCy = targetY + 1.2f, wantCz = targetZ;
        ex += (wantEx - ex) * k; ey += (wantEy - ey) * k; ez += (wantEz - ez) * k;
        cx += (wantCx - cx) * k; cy += (wantCy - cy) * k; cz += (wantCz - cz) * k;
    }

    public float[] eye() { return new float[]{ex, ey, ez}; }
    public float[] centre() { return new float[]{cx, cy, cz}; }
}
