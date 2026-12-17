package com.example.marslastlight;

import android.opengl.GLES20;
import android.opengl.GLSurfaceView;
import android.os.Handler;
import android.os.Looper;

import javax.microedition.khronos.egl.EGLConfig;
import javax.microedition.khronos.opengles.GL10;

/**
 * Draws one 3D puzzle scene: a dark floor with a grid, glowing nodes, and links between them.
 * Runs on the GL thread. Taps arrive through GLSurfaceView.queueEvent and are picked here.
 */
public class Mission3DRenderer implements GLSurfaceView.Renderer {

    public interface Listener {
        void onStatus(String title, String rule, String status, boolean won);
    }

    private final Handler ui = new Handler(Looper.getMainLooper());
    private volatile Listener listener;
    private volatile MissionScenes.Scene pending;
    private MissionScenes.Scene scene;

    private volatile float yaw = 0.6f, pitch = 0.8f, dist = 18f;
    private volatile boolean autoOrbit = true;
    private float density = 2f;
    private int width = 1, height = 1;
    private float time = 0f;
    private long lastNano = 0L;

    private ShaderProgram lit, flat, point;
    private Mesh cube;
    private LineBuffer linkBuf, gridBuf, glowBuf;
    private float[] gridVerts;

    private final float[] proj = new float[16];
    private final float[] view = new float[16];
    private final float[] vp = new float[16];
    private final float[] model = new float[16];
    private final float[] mvp = new float[16];

    public void setListener(Listener l) { listener = l; }

    public void setDensity(float d) { density = d; }

    /** Replaces the scene. Safe to call from any thread; adopted on the next frame. */
    public void setScene(MissionScenes.Scene s) { pending = s; }

    /** Drag to orbit the camera. Called from the UI thread. */
    public void orbit(float dx, float dy) {
        autoOrbit = false;
        yaw -= dx * 0.008f;
        pitch = MathUtil.clamp(pitch + dy * 0.006f, 0.25f, 1.35f);
    }

    @Override
    public void onSurfaceCreated(GL10 gl, EGLConfig config) {
        GLES20.glClearColor(0.07f, 0.06f, 0.11f, 1f);
        GLES20.glEnable(GLES20.GL_DEPTH_TEST);
        GLES20.glEnable(GLES20.GL_BLEND);
        GLES20.glBlendFunc(GLES20.GL_SRC_ALPHA, GLES20.GL_ONE_MINUS_SRC_ALPHA);
        lit = new ShaderProgram(Shaders.LIT_VS, Shaders.LIT_FS);
        flat = new ShaderProgram(Shaders.FLAT_VS, Shaders.FLAT_FS);
        point = new ShaderProgram(Shaders.POINT_VS, Shaders.POINT_FS);
        // GL buffers must be created here, on the GL thread, with a live context
        linkBuf = new LineBuffer();
        gridBuf = new LineBuffer();
        glowBuf = new LineBuffer();
        buildCube();
        buildGrid();
    }

    @Override
    public void onSurfaceChanged(GL10 gl, int w, int h) {
        width = w;
        height = Math.max(1, h);
        GLES20.glViewport(0, 0, width, height);
        MathUtil.perspective(proj, 50f, (float) width / height, 0.1f, 120f);
    }

    @Override
    public void onDrawFrame(GL10 gl) {
        long now = System.nanoTime();
        float dt = lastNano == 0L ? 0f : (now - lastNano) / 1e9f;
        lastNano = now;
        if (dt > 0.1f) dt = 0.1f;
        time += dt;

        if (autoOrbit) yaw += dt * 0.07f;
        if (pending != null && pending != scene) {
            scene = pending;
            postStatus();
        }
        if (scene != null) scene.update(dt);

        float cy = 0.8f;
        float cosP = (float) Math.cos(pitch);
        float[] eye = {
            dist * cosP * (float) Math.sin(yaw),
            cy + dist * (float) Math.sin(pitch),
            dist * cosP * (float) Math.cos(yaw)
        };
        MathUtil.lookAt(view, eye, new float[]{0f, cy, 0f}, new float[]{0f, 1f, 0f});
        MathUtil.multiply(vp, proj, view);

        GLES20.glClear(GLES20.GL_COLOR_BUFFER_BIT | GLES20.GL_DEPTH_BUFFER_BIT);

        lit.use();
        GLES20.glUniform3f(lit.uniform("uSunDir"), 0.45f, 0.85f, 0.3f);
        GLES20.glUniform3f(lit.uniform("uSunColor"), 1.0f, 0.92f, 0.8f);
        GLES20.glUniform3f(lit.uniform("uAmbient"), 0.32f, 0.30f, 0.38f);
        GLES20.glUniform3f(lit.uniform("uFogColor"), 0.07f, 0.06f, 0.11f);
        GLES20.glUniform1f(lit.uniform("uFogDensity"), 0.012f);
        GLES20.glUniform3f(lit.uniform("uEye"), eye[0], eye[1], eye[2]);

        drawLit(0.13f, 0.12f, 0.17f, 0f, -0.12f, 0f, 40f, 0.2f, 40f);

        // floor grid
        flat.use();
        GLES20.glUniformMatrix4fv(flat.uniform("uMVP"), 1, false, vp, 0);
        GLES20.glUniform4f(flat.uniform("uColor"), 0.30f, 0.26f, 0.40f, 0.55f);
        GLES20.glLineWidth(1f);
        gridBuf.update(gridVerts, 41 * 4);
        gridBuf.draw(flat, GLES20.GL_LINES);

        if (scene == null) return;

        // nodes: lit cubes with a soft glow point above each one
        for (int i = 0; i < scene.nodes.size(); i++) {
            MissionScenes.Node n = scene.nodes.get(i);
            float sy = n.pulse ? n.sy * (1f + 0.08f * (float) Math.sin(time * 4f + i)) : n.sy;
            float r = n.r, g = n.g, b = n.b;
            if (n.flashT > 0f) { r = 1f; g = 0.25f; b = 0.25f; }
            drawLit(r, g, b, n.x, n.y, n.z, n.sx, sy, n.sz);
        }
        for (int i = 0; i < scene.nodes.size(); i++) {
            MissionScenes.Node n = scene.nodes.get(i);
            float size = Math.min(64f, 36f * height / 800f + 18f);
            drawGlow(n.x, n.y + n.sy / 2f + 0.3f, n.z, n.r, n.g, n.b, 0.22f, size);
        }

        // links
        for (MissionScenes.Link L : scene.links) {
            MissionScenes.Node a = scene.nodes.get(L.from), b = scene.nodes.get(L.to);
            float[] seg = {a.x, a.y, a.z, b.x, b.y, b.z};
            linkBuf.update(seg, 2);
            flat.use();
            GLES20.glUniformMatrix4fv(flat.uniform("uMVP"), 1, false, vp, 0);
            GLES20.glUniform4f(flat.uniform("uColor"), L.r, L.g, L.b, 0.9f);
            GLES20.glLineWidth(3f);
            linkBuf.draw(flat, GLES20.GL_LINES);
        }
        GLES20.glLineWidth(1f);
    }

    /** Taps are picked on the GL thread: the nearest node within a finger's reach wins. */
    public void pick(float x, float y) {
        MissionScenes.Scene s = scene;
        if (s == null) return;
        float best = 90f * density;
        int bestIndex = -1;
        for (int i = 0; i < s.nodes.size(); i++) {
            MissionScenes.Node n = s.nodes.get(i);
            float cx = vp[0] * n.x + vp[4] * n.y + vp[8] * n.z + vp[12];
            float cy = vp[1] * n.x + vp[5] * n.y + vp[9] * n.z + vp[13];
            float cw = vp[3] * n.x + vp[7] * n.y + vp[11] * n.z + vp[15];
            if (cw <= 0f) continue;
            float sx = (cx / cw * 0.5f + 0.5f) * width;
            float sy = (1f - (cy / cw * 0.5f + 0.5f)) * height;
            float d = (float) Math.hypot(sx - x, sy - y);
            if (d < best) {
                best = d;
                bestIndex = i;
            }
        }
        if (bestIndex >= 0) s.tap(bestIndex);
        postStatus();
    }

    private void drawLit(float r, float g, float b, float tx, float ty, float tz, float sx, float sy, float sz) {
        lit.use();
        MathUtil.model(model, tx, ty, tz, sx, sy, sz);
        MathUtil.multiply(mvp, vp, model);
        GLES20.glUniformMatrix4fv(lit.uniform("uMVP"), 1, false, mvp, 0);
        GLES20.glUniformMatrix4fv(lit.uniform("uModel"), 1, false, model, 0);
        GLES20.glUniform3f(lit.uniform("uTint"), r, g, b);
        cube.draw(lit);
    }

    private void drawGlow(float x, float y, float z, float r, float g, float b, float alpha, float size) {
        point.use();
        GLES20.glUniformMatrix4fv(point.uniform("uMVP"), 1, false, vp, 0);
        GLES20.glUniform1f(point.uniform("uPointSize"), size);
        GLES20.glUniform4f(point.uniform("uColor"), r, g, b, alpha);
        GLES20.glDepthMask(false);
        glowBuf.update(new float[]{x, y, z}, 1);
        glowBuf.draw(point, GLES20.GL_POINTS);
        GLES20.glDepthMask(true);
    }

    private void postStatus() {
        final Listener l = listener;
        final MissionScenes.Scene s = scene;
        if (l == null || s == null) return;
        final String t = s.title, rule = s.rule, st = s.status;
        final boolean won = s.won;
        ui.post(() -> l.onStatus(t, rule, st, won));
    }

    private void buildGrid() {
        gridVerts = new float[41 * 4 * 3];
        int k = 0;
        for (int i = -20; i <= 20; i++) {
            gridVerts[k++] = i; gridVerts[k++] = 0f; gridVerts[k++] = -20f;
            gridVerts[k++] = i; gridVerts[k++] = 0f; gridVerts[k++] = 20f;
            gridVerts[k++] = -20f; gridVerts[k++] = 0f; gridVerts[k++] = i;
            gridVerts[k++] = 20f; gridVerts[k++] = 0f; gridVerts[k++] = i;
        }
    }

    private void buildCube() {
        float[][] faces = {
            {1, 0, 0,   0.5f, -0.5f, -0.5f,  0.5f, 0.5f, -0.5f,  0.5f, 0.5f, 0.5f,  0.5f, -0.5f, 0.5f},
            {-1, 0, 0,  -0.5f, -0.5f, 0.5f,  -0.5f, 0.5f, 0.5f,  -0.5f, 0.5f, -0.5f,  -0.5f, -0.5f, -0.5f},
            {0, 1, 0,   -0.5f, 0.5f, -0.5f,  -0.5f, 0.5f, 0.5f,  0.5f, 0.5f, 0.5f,  0.5f, 0.5f, -0.5f},
            {0, -1, 0,  -0.5f, -0.5f, 0.5f,  -0.5f, -0.5f, -0.5f,  0.5f, -0.5f, -0.5f,  0.5f, -0.5f, 0.5f},
            {0, 0, 1,   -0.5f, -0.5f, 0.5f,  0.5f, -0.5f, 0.5f,  0.5f, 0.5f, 0.5f,  -0.5f, 0.5f, 0.5f},
            {0, 0, -1,  0.5f, -0.5f, -0.5f,  -0.5f, -0.5f, -0.5f,  -0.5f, 0.5f, -0.5f,  0.5f, 0.5f, -0.5f}
        };
        float[] verts = new float[24 * 9];
        short[] idx = new short[36];
        int v = 0, k = 0;
        for (int f = 0; f < 6; f++) {
            float nx = faces[f][0], ny = faces[f][1], nz = faces[f][2];
            for (int c = 0; c < 4; c++) {
                int o = v * 9;
                verts[o] = faces[f][3 + c * 3];
                verts[o + 1] = faces[f][4 + c * 3];
                verts[o + 2] = faces[f][5 + c * 3];
                verts[o + 3] = nx; verts[o + 4] = ny; verts[o + 5] = nz;
                verts[o + 6] = 1f; verts[o + 7] = 1f; verts[o + 8] = 1f;
                v++;
            }
            short base = (short) (f * 4);
            idx[k++] = base; idx[k++] = (short) (base + 1); idx[k++] = (short) (base + 2);
            idx[k++] = base; idx[k++] = (short) (base + 2); idx[k++] = (short) (base + 3);
        }
        cube = new Mesh(verts, idx);
    }
}
