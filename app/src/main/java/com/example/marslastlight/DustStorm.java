package com.example.marslastlight;

import java.util.Random;

/** Dust particles that drift with the wind around the camera. Intensity fades in and out. */
public class DustStorm {

    private final int count;
    private final float[] pos;   // x, y, z per particle, world space
    private final float[] vel;   // per-particle drift
    private final Random rnd = new Random(7L);
    private final float half = 18f;   // box half-size in tiles around the astronaut

    public DustStorm(int count) {
        this.count = count;
        pos = new float[count * 3];
        vel = new float[count * 3];
        for (int i = 0; i < count; i++) {
            respawn(i, 0f, 0f, 0f, true);
        }
    }

    public int count() { return count; }
    public float[] positions() { return pos; }

    private void respawn(int i, float cx, float cy, float cz, boolean anywhere) {
        pos[i * 3]     = cx + (rnd.nextFloat() * 2f - 1f) * half;
        pos[i * 3 + 1] = anywhere ? rnd.nextFloat() * 10f : 0.5f + rnd.nextFloat() * 9f;
        pos[i * 3 + 2] = cz + (rnd.nextFloat() * 2f - 1f) * half;
        vel[i * 3]     = 3.0f + rnd.nextFloat() * 2.0f;   // strong wind along +x
        vel[i * 3 + 1] = -0.2f + rnd.nextFloat() * 0.3f;
        vel[i * 3 + 2] = 0.6f * (rnd.nextFloat() - 0.5f);
    }

    /** Moves particles. Particles that leave the box are respawned on the far side. */
    public void update(float dt, float cx, float cy, float cz) {
        for (int i = 0; i < count; i++) {
            pos[i * 3]     += vel[i * 3] * dt;
            pos[i * 3 + 1] += vel[i * 3 + 1] * dt;
            pos[i * 3 + 2] += vel[i * 3 + 2] * dt;
            boolean outside = pos[i * 3] > cx + half || pos[i * 3 + 1] < 0f
                    || Math.abs(pos[i * 3 + 2] - cz) > half;
            if (outside) respawn(i, cx - half, cy, cz, false);
        }
    }
}
