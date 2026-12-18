package com.example.marslastlight;

import android.content.Context;
import android.opengl.GLES20;
import android.opengl.GLSurfaceView;
import android.os.Handler;
import android.os.Looper;

import java.util.List;
import java.util.Locale;

import javax.microedition.khronos.egl.EGLConfig;
import javax.microedition.khronos.opengles.GL10;

/**
 * Builds and draws the 3D Mars world for one level. Runs on the GL thread.
 * Game state (oxygen, energy, rovers, timer, storms) is updated here too.
 */
public class MarsRenderer implements GLSurfaceView.Renderer {

    public interface Listener {
        void onStats(int oxygen, int energy, String message, String objective);
        void onFinished(boolean won, String detail);
        void onTerminal(int kind, int tx, int ty);
    }

    /** Set to false on low-end phones to remove the dust particles. */
    public static final boolean HIGH_QUALITY = true;

    private static final float DAY_SECONDS = 180f;     // one Mars day in game seconds
    private static final float MOVE_SPEED = 3.5f;      // tiles per second
    private static final float RESCUE_RADIUS = 1.5f;   // how close to a rover counts as reached

    private final LevelConfig level;
    private final World world;
    private final int W = World.W, H = World.H;
    private final float[][] vh = new float[H + 1][W + 1];   // vertex heights
    private final float[][] th = new float[H][W];           // tile heights
    private final boolean[][] solved = new boolean[H][W];   // puzzles already solved
    private boolean busy = false;                           // true while a puzzle screen is open
    private int solvedMask = 0;                             // bits of the puzzles solved so far
    private boolean onTerminalPrev = false;

    private final Handler ui = new Handler(Looper.getMainLooper());
    private volatile Listener listener;
    private volatile boolean started = false;

    // joystick, written from the touch thread, read on the GL thread
    public volatile float joyX = 0f, joyY = 0f;

    private ShaderProgram lit, flat, point, sky;
    private final LineBuffer skyBuf = new LineBuffer();
    private Mesh terrainMesh, cubeMesh;
    private final LineBuffer routeBuf = new LineBuffer();
    private final LineBuffer dustBuf = new LineBuffer();
    private DustStorm dust;
    private int routeVertexCount = 0;

    private final float[] proj = new float[16];
    private final float[] view = new float[16];
    private final float[] vp = new float[16];
    private final float[] model = new float[16];
    private final float[] mvp = new float[16];
    private final Camera camera = new Camera();

    private final boolean[] reached;
    private int reachedCount = 0;
    private final boolean[] beaconVisited;
    private int beaconCount = 0;
    private int o2Collected = 0, cellsCollected = 0;
    private float shelterTime = 0f;
    private static final float SHELTER_RADIUS = 4f;

    private float px, py;                 // astronaut position in tile units
    private float oxygen, energy = 100f;
    private float timeLeft;
    private float dayTime;                // 0..1, set per level
    private float clock = 0f;
    private float stormLevel = 0f;
    private float stormTimer = 0f;
    private boolean finished = false, won = false, notified = false;
    private String finishDetail = "";
    private String message = "";
    private float messageTime = 0f;
    private float routeTime = 0f;
    private float uiTimer = 0f;
    private long lastNano = 0;
    private int screenW = 1, screenH = 1;

    private List<int[]> route = null;

    public MarsRenderer(Context context, LevelConfig level) {
        this.level = level;
        this.world = new World(level);
        this.reached = new boolean[world.roverCount()];
        this.beaconVisited = new boolean[level.beacons.length];
        this.oxygen = level.startOxygen;
        this.dayTime = level.dayStart;
        this.timeLeft = level.timeLimit;
        this.px = world.startX + 0.5f;
        this.py = world.startY + 0.5f;
        this.message = level.number == 1 ? "Find the stranded rover!" : "Level " + level.number + ": " + level.title;
        this.messageTime = 4f;
        buildHeights();
    }

    public void setListener(Listener l) { listener = l; }

    /** Called when the briefing is dismissed. The timer and drain only run after this. */
    public void start() { started = true; }

    // ------------------------------------------------------------------ setup

    private static float hash(int x, int y) {
        double s = Math.sin(x * 127.1 + y * 311.7) * 43758.5453;
        return (float) (s - Math.floor(s));
    }

    private void buildHeights() {
        for (int y = 0; y < H; y++) {
            for (int x = 0; x < W; x++) {
                float n = hash(x, y) - 0.5f;
                float hills = 0.45f * (float) (Math.sin(x * 0.17) * Math.cos(y * 0.13));
                float h;
                switch (world.tiles[y][x]) {
                    case World.ROCK:   h = 1.2f + 0.5f * n + hills; break;
                    case World.CRATER: h = -0.5f + 0.15f * n + hills * 0.5f; break;
                    case World.CANYON: h = -1.2f + 0.15f * n; break;
                    default:           h = 0.2f * n + hills; break;
                }
                th[y][x] = h;
            }
        }
        for (int j = 0; j <= H; j++) {
            for (int i = 0; i <= W; i++) {
                float sum = 0f;
                int count = 0;
                for (int ty = j - 1; ty <= j; ty++) {
                    for (int tx = i - 1; tx <= i; tx++) {
                        if (tx >= 0 && ty >= 0 && tx < W && ty < H) {
                            sum += th[ty][tx];
                            count++;
                        }
                    }
                }
                vh[j][i] = count == 0 ? 0f : sum / count;
            }
        }
    }

    /** Ground height at a continuous position (bilinear over the vertex grid). */
    private float heightAt(float x, float y) {
        int i = (int) MathUtil.clamp((float) Math.floor(x), 0, W - 1);
        int j = (int) MathUtil.clamp((float) Math.floor(y), 0, H - 1);
        float fx = MathUtil.clamp(x - i, 0f, 1f);
        float fy = MathUtil.clamp(y - j, 0f, 1f);
        float h00 = vh[j][i], h10 = vh[j][i + 1], h01 = vh[j + 1][i], h11 = vh[j + 1][i + 1];
        float a = h00 + (h10 - h00) * fx;
        float b = h01 + (h11 - h01) * fx;
        return a + (b - a) * fy;
    }

    private float[] tileColour(int t) {
        float[] rock = rgb(level.rockRgb), sand = rgb(level.sandRgb);
        switch (t) {
            case World.ROCK:   return rock;
            case World.CRATER: return new float[]{sand[0] * 0.7f, sand[1] * 0.6f, sand[2] * 0.6f};
            case World.CANYON: return new float[]{sand[0] * 0.3f, sand[1] * 0.2f, sand[2] * 0.2f};
            default:           return sand;
        }
    }

    private static float[] terminalRgb(int kind) {
        switch (kind) {
            case 1:  return new float[]{0.55f, 0.30f, 0.90f};   // oxygen cache: violet
            case 2:  return new float[]{0.95f, 0.55f, 0.20f};   // solar log: orange
            case 3:  return new float[]{0.30f, 0.60f, 1.00f};   // cables: blue
            case 4:  return new float[]{0.18f, 0.85f, 0.75f};   // relay: teal
            default: return new float[]{1.00f, 0.80f, 0.20f};   // flow: gold
        }
    }

    private static float[] rgb(int c) {
        return new float[]{((c >> 16) & 0xFF) / 255f, ((c >> 8) & 0xFF) / 255f, (c & 0xFF) / 255f};
    }

    private float[] vertexColour(int i, int j) {
        float r = 0, g = 0, b = 0;
        int count = 0;
        for (int ty = j - 1; ty <= j; ty++) {
            for (int tx = i - 1; tx <= i; tx++) {
                if (tx >= 0 && ty >= 0 && tx < W && ty < H) {
                    float[] c = tileColour(world.tiles[ty][tx]);
                    float shade = 0.94f + 0.12f * hash(tx + 31, ty + 17);
                    r += c[0] * shade; g += c[1] * shade; b += c[2] * shade;
                    count++;
                }
            }
        }
        if (count == 0) return new float[]{0.78f, 0.42f, 0.28f};
        return new float[]{r / count, g / count, b / count};
    }

    private void buildTerrain() {
        int vw = W + 1, vhN = H + 1;
        float[] verts = new float[vw * vhN * 9];
        for (int j = 0; j < vhN; j++) {
            for (int i = 0; i < vw; i++) {
                float h = vh[j][i];
                int il = Math.max(i - 1, 0), ir = Math.min(i + 1, W);
                int jd = Math.max(j - 1, 0), ju = Math.min(j + 1, H);
                float dhx = (vh[j][ir] - vh[j][il]) / (ir - il);
                float dhz = (vh[ju][i] - vh[jd][i]) / (ju - jd);
                float[] n = MathUtil.normalize(new float[]{-dhx, 1f, -dhz});
                float[] c = vertexColour(i, j);
                int o = (j * vw + i) * 9;
                verts[o] = i;        verts[o + 1] = h;     verts[o + 2] = j;
                verts[o + 3] = n[0]; verts[o + 4] = n[1];  verts[o + 5] = n[2];
                verts[o + 6] = c[0]; verts[o + 7] = c[1];  verts[o + 8] = c[2];
            }
        }
        short[] idx = new short[W * H * 6];
        int k = 0;
        for (int j = 0; j < H; j++) {
            for (int i = 0; i < W; i++) {
                short a = (short) (j * vw + i);
                short b = (short) (a + 1);
                short c = (short) (a + vw);
                short d = (short) (c + 1);
                idx[k++] = a; idx[k++] = c; idx[k++] = b;
                idx[k++] = b; idx[k++] = c; idx[k++] = d;
            }
        }
        terrainMesh = new Mesh(verts, idx);
    }

    /** A unit cube centred on the origin. Per-instance colour comes from uTint. */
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
        cubeMesh = new Mesh(verts, idx);
    }

    /** Builds the Dijkstra route as a line through the terrain. */
    private void buildRoute() {
        if (route == null) {
            routeVertexCount = 0;
            return;
        }
        float[] v = new float[route.size() * 3];
        int k = 0;
        for (int[] t : route) {
            float x = t[0] + 0.5f, z = t[1] + 0.5f;
            v[k++] = x;
            v[k++] = heightAt(x, z) + 0.25f;
            v[k++] = z;
        }
        routeVertexCount = route.size();
        routeBuf.update(v, routeVertexCount);
    }

    // ----------------------------------------------------------- GL lifecycle

    @Override
    public void onSurfaceCreated(GL10 gl, EGLConfig config) {
        GLES20.glClearColor(0.8f, 0.55f, 0.42f, 1f);
        GLES20.glEnable(GLES20.GL_DEPTH_TEST);
        GLES20.glEnable(GLES20.GL_BLEND);
        GLES20.glBlendFunc(GLES20.GL_SRC_ALPHA, GLES20.GL_ONE_MINUS_SRC_ALPHA);

        lit = new ShaderProgram(Shaders.LIT_VS, Shaders.LIT_FS);
        flat = new ShaderProgram(Shaders.FLAT_VS, Shaders.FLAT_FS);
        point = new ShaderProgram(Shaders.POINT_VS, Shaders.POINT_FS);
        sky = new ShaderProgram(Shaders.SKY_VS, Shaders.SKY_FS);
        skyBuf.update(new float[]{-1,-1,0, 1,-1,0, -1,1,0, -1,1,0, 1,-1,0, 1,1,0}, 6);

        buildTerrain();
        buildCube();
        buildRoute();
        dust = new DustStorm(HIGH_QUALITY ? 400 : 120);
        lastNano = 0;
    }

    @Override
    public void onSurfaceChanged(GL10 gl, int width, int height) {
        screenW = width;
        screenH = Math.max(1, height);
        GLES20.glViewport(0, 0, width, height);
        MathUtil.perspective(proj, 55f, (float) width / screenH, 0.1f, 90f);
    }

    @Override
    public void onDrawFrame(GL10 gl) {
        long now = System.nanoTime();
        float dt = lastNano == 0 ? 0f : (now - lastNano) / 1e9f;
        lastNano = now;
        if (dt > 0.1f) dt = 0.1f;

        update(dt);
        float[] sun = sunDirection();
        float day = dayFactor();

        float[] eye = camera.eye();
        float[] centre = camera.centre();
        MathUtil.lookAt(view, eye, centre, new float[]{0f, 1f, 0f});
        MathUtil.multiply(vp, proj, view);

        float[] fog = fogColour(day);
        GLES20.glClearColor(fog[0], fog[1], fog[2], 1f);
        GLES20.glClear(GLES20.GL_COLOR_BUFFER_BIT | GLES20.GL_DEPTH_BUFFER_BIT);

        // sky gradient first, behind everything
        GLES20.glDepthMask(false);
        sky.use();
        float[] top = {0.20f + 0.10f * day, 0.27f + 0.05f * day, 0.45f - 0.10f * day};
        float[] hor = {0.92f * day + 0.06f, 0.62f * day + 0.07f, 0.42f * day + 0.10f};
        GLES20.glUniform3f(sky.uniform("uTop"), top[0], top[1], top[2]);
        GLES20.glUniform3f(sky.uniform("uHor"), hor[0], hor[1], hor[2]);
        GLES20.glUniform2f(sky.uniform("uSun"), 0.30f, 0.62f);
        GLES20.glUniform2f(sky.uniform("uRes"), screenW, screenH);
        skyBuf.draw(sky, GLES20.GL_TRIANGLES);
        GLES20.glDepthMask(true);

        lit.use();
        GLES20.glUniform3f(lit.uniform("uSunDir"), sun[0], sun[1], sun[2]);
        float sunStrength = Math.max(0f, sun[1]);
        GLES20.glUniform3f(lit.uniform("uSunColor"), 1.0f * sunStrength, 0.92f * sunStrength, 0.80f * sunStrength);
        float ar = 0.18f + 0.42f * day, ag = 0.19f + 0.36f * day, ab = 0.28f + 0.22f * day;
        GLES20.glUniform3f(lit.uniform("uAmbient"), ar, ag, ab);
        GLES20.glUniform3f(lit.uniform("uFogColor"), fog[0], fog[1], fog[2]);
        GLES20.glUniform1f(lit.uniform("uFogDensity"), 0.03f + level.fogBase + 0.07f * stormLevel);
        GLES20.glUniform3f(lit.uniform("uEye"), eye[0], eye[1], eye[2]);

        drawLit(terrainMesh, 1f, 1f, 1f, 0f, 0f, 0f, 1f, 1f, 1f);

        // rocks and pickups near the astronaut
        for (int y = 0; y < H; y++) {
            for (int x = 0; x < W; x++) {
                float dx = x + 0.5f - px, dz = y + 0.5f - py;
                if (dx * dx + dz * dz > 22f * 22f) continue;
                int t = world.tiles[y][x];
                float gx = x + 0.5f, gz = y + 0.5f, gy = heightAt(gx, gz);
                if (t == World.ROCK) {
                    float s = 0.7f + 0.6f * hash(x, y);
                    float[] rc = rgb(level.rockRgb);
                    drawLit(cubeMesh, rc[0], rc[1], rc[2], gx, gy + 0.6f * s, gz, 0.85f, 1.2f * s, 0.85f);
                } else if (t == World.O2) {
                    float bob = 0.1f * (float) Math.sin(clock * 3 + x);
                    drawLit(cubeMesh, 0.13f, 0.83f, 0.93f, gx, gy + 0.5f + bob, gz, 0.3f, 0.6f, 0.3f);
                } else if (t == World.TERMINAL) {
                    float bob = 0.05f * (float) Math.sin(clock * 4 + x);
                    if (solved[y][x]) {
                        drawLit(cubeMesh, 0.30f, 0.90f, 0.40f, gx, gy + 0.6f + bob, gz, 0.7f, 1.1f, 0.7f);
                    } else {
                        float[] tc = terminalRgb(world.terminalKind(x, y));
                        drawLit(cubeMesh, tc[0], tc[1], tc[2], gx, gy + 0.6f + bob, gz, 0.7f, 1.1f, 0.7f);
                    }
                } else if (t == World.POWER) {
                    float bob = 0.1f * (float) Math.sin(clock * 3 + y);
                    drawLit(cubeMesh, 1.0f, 0.76f, 0.03f, gx, gy + 0.5f + bob, gz, 0.3f, 0.6f, 0.3f);
                }
            }
        }

        // rovers: red with a beacon while lost, grey once rescued
        for (int i = 0; i < world.roverCount(); i++) {
            float rx = world.roverX(i) + 0.5f, rz = world.roverY(i) + 0.5f, ry = heightAt(rx, rz);
            if (reached[i]) {
                drawLit(cubeMesh, 0.45f, 0.45f, 0.48f, rx, ry + 0.5f, rz, 1.0f, 0.7f, 0.8f);
            } else {
                drawLit(cubeMesh, 1.0f, 0.42f, 0.42f, rx, ry + 0.5f, rz, 1.0f, 0.7f, 0.8f);
                float pulse = 0.12f + 0.05f * (float) Math.sin(clock * 4 + i);
                drawLit(cubeMesh, 1.0f, 0.4f, 0.4f, rx, ry + 4f, rz, pulse, 8f, pulse);
            }
        }

        // survey beacons: blue towers until surveyed, then grey
        for (int i = 0; i < level.beacons.length; i++) {
            float bx = level.beacons[i][0] + 0.5f, bz = level.beacons[i][1] + 0.5f, by = heightAt(bx, bz);
            if (beaconVisited[i]) {
                drawLit(cubeMesh, 0.45f, 0.45f, 0.5f, bx, by + 0.3f, bz, 0.6f, 0.6f, 0.6f);
            } else {
                drawLit(cubeMesh, 0.30f, 0.60f, 1.00f, bx, by + 1.0f, bz, 0.5f, 2.0f, 0.5f);
                float glow = 0.35f + 0.1f * (float) Math.sin(clock * 5 + i);
                drawLit(cubeMesh, 0.55f, 0.85f, 1.0f, bx, by + 2.2f, bz, glow, glow, glow);
            }
        }

        // shelter pad around the landing spot (Storm Shelter level)
        if (level.shelterSeconds > 0f) {
            float sx = world.startX + 0.5f, sz = world.startY + 0.5f, sy = heightAt(sx, sz);
            float r = SHELTER_RADIUS * 2f;
            drawLit(cubeMesh, 0.25f, 0.45f, 0.60f, sx, sy + 0.05f, sz, r, 0.1f, r);
        }

        // astronaut
        drawAstronaut(px, heightAt(px, py), py);

        // Dijkstra route (glowing yellow line + 3D directional arrow markers)
        if (route != null && routeTime > 0 && routeVertexCount > 0) {
            flat.use();
            GLES20.glUniformMatrix4fv(flat.uniform("uMVP"), 1, false, vp, 0);
            GLES20.glUniform4f(flat.uniform("uColor"), 1f, 0.85f, 0.1f, 1f);
            GLES20.glLineWidth(6f);
            routeBuf.draw(flat, GLES20.GL_LINE_STRIP);

            // Draw prominent 3D directional arrow markers along the Dijkstra route steps
            for (int i = 0; i < route.size() - 1; i++) {
                int[] p1 = route.get(i);
                int[] p2 = route.get(i + 1);

                float x1 = p1[0] + 0.5f, z1 = p1[1] + 0.5f;
                float x2 = p2[0] + 0.5f, z2 = p2[1] + 0.5f;

                float mx = (x1 + x2) / 2f;
                float mz = (z1 + z2) / 2f;
                float my = heightAt(mx, mz) + 0.35f;

                float dx = x2 - x1;
                float dz = z2 - z1;

                // Base block
                drawLit(cubeMesh, 1f, 0.76f, 0.03f, mx, my, mz, 0.35f, 0.18f, 0.35f);

                // Arrow head block pointing in step direction (dx, dz)
                float tipX = mx + dx * 0.28f;
                float tipZ = mz + dz * 0.28f;
                drawLit(cubeMesh, 1f, 0.95f, 0.2f, tipX, my + 0.05f, tipZ, 0.24f, 0.24f, 0.24f);
            }
        }

        // dust storm
        if (HIGH_QUALITY && stormLevel > 0.02f) {
            point.use();
            GLES20.glUniformMatrix4fv(point.uniform("uMVP"), 1, false, vp, 0);
            GLES20.glUniform1f(point.uniform("uPointSize"), 6f * screenH / 800f + 4f);
            GLES20.glUniform4f(point.uniform("uColor"), 0.90f, 0.62f, 0.42f, 0.55f * stormLevel);
            GLES20.glDepthMask(false);
            dustBuf.update(dust.positions(), dust.count());
            dustBuf.draw(point, GLES20.GL_POINTS);
            GLES20.glDepthMask(true);
        }
    }

    /** The astronaut from parts: suit, backpack, helmet with visor, arms, legs, boots and a chest light. */
    private void drawAstronaut(float x, float y, float z) {
        drawLit(cubeMesh, 0.05f, 0.05f, 0.08f, x, y + 0.01f, z, 0.6f, 0.02f, 0.6f);          // shadow on the ground
        drawLit(cubeMesh, 0.86f, 0.87f, 0.92f, x, y + 0.62f, z, 0.36f, 0.45f, 0.24f);       // torso
        drawLit(cubeMesh, 0.72f, 0.74f, 0.80f, x, y + 0.66f, z - 0.17f, 0.30f, 0.40f, 0.12f); // backpack
        drawLit(cubeMesh, 0.93f, 0.94f, 0.97f, x - 0.26f, y + 0.55f, z, 0.11f, 0.36f, 0.12f); // left arm
        drawLit(cubeMesh, 0.93f, 0.94f, 0.97f, x + 0.26f, y + 0.55f, z, 0.11f, 0.36f, 0.12f); // right arm
        drawLit(cubeMesh, 0.90f, 0.91f, 0.95f, x - 0.09f, y + 0.20f, z, 0.13f, 0.40f, 0.15f); // left leg
        drawLit(cubeMesh, 0.90f, 0.91f, 0.95f, x + 0.09f, y + 0.20f, z, 0.13f, 0.40f, 0.15f); // right leg
        drawLit(cubeMesh, 0.20f, 0.21f, 0.24f, x - 0.09f, y + 0.02f, z, 0.15f, 0.06f, 0.18f); // left boot
        drawLit(cubeMesh, 0.20f, 0.21f, 0.24f, x + 0.09f, y + 0.02f, z, 0.15f, 0.06f, 0.18f); // right boot
        drawLit(cubeMesh, 0.95f, 0.96f, 0.99f, x, y + 1.06f, z, 0.34f, 0.34f, 0.34f);        // helmet
        drawLit(cubeMesh, 0.12f, 0.24f, 0.40f, x, y + 1.08f, z + 0.17f, 0.26f, 0.15f, 0.05f); // visor
        drawLit(cubeMesh, 1.00f, 0.42f, 0.29f, x, y + 0.42f, z + 0.13f, 0.14f, 0.05f, 0.03f); // chest light
    }

    private void drawLit(Mesh m, float r, float g, float b,
                         float tx, float ty, float tz, float sx, float sy, float sz) {
        lit.use();
        MathUtil.model(model, tx, ty, tz, sx, sy, sz);
        MathUtil.multiply(mvp, vp, model);
        GLES20.glUniformMatrix4fv(lit.uniform("uMVP"), 1, false, mvp, 0);
        GLES20.glUniformMatrix4fv(lit.uniform("uModel"), 1, false, model, 0);
        GLES20.glUniform3f(lit.uniform("uTint"), r, g, b);
        m.draw(lit);
    }

    // ----------------------------------------------------------- lighting

    private float[] sunDirection() {
        float a = dayTime * (float) (2 * Math.PI);
        float height = (float) Math.sin(a);
        return MathUtil.normalize(new float[]{(float) Math.cos(a) * 0.6f, height, 0.4f});
    }

    private float dayFactor() {
        float height = (float) Math.sin(dayTime * 2 * Math.PI);
        return MathUtil.clamp((height + 0.2f) / 0.5f, 0f, 1f);
    }

    private float[] fogColour(float day) {
        return new float[]{0.05f + 0.75f * day, 0.06f + 0.49f * day, 0.12f + 0.30f * day};
    }

    // ----------------------------------------------------------- game logic

    /** SCAN ROUTE: Dijkstra to the nearest rover that is still lost. Runs on the GL thread. */
    public void scan() {
        if (finished) return;
        List<int[]> best = null;
        int bestCost = Integer.MAX_VALUE;
        java.util.List<int[]> goals = new java.util.ArrayList<>();
        for (int i = 0; i < world.roverCount(); i++) {
            if (!reached[i]) goals.add(new int[]{world.roverX(i), world.roverY(i)});
        }
        for (int i = 0; i < level.beacons.length; i++) {
            if (!beaconVisited[i]) goals.add(level.beacons[i]);
        }
        if (o2Collected < level.o2Needed || cellsCollected < level.cellsNeeded) {
            for (int y = 0; y < H; y++) {
                for (int x = 0; x < W; x++) {
                    int t = world.tiles[y][x];
                    if ((t == World.O2 && o2Collected < level.o2Needed)
                            || (t == World.POWER && cellsCollected < level.cellsNeeded)) {
                        goals.add(new int[]{x, y});
                    }
                }
            }
        }
        for (int[] g : goals) {
            List<int[]> p = world.findPath((int) px, (int) py, g[0], g[1]);
            if (p == null) continue;
            int c = world.pathCost(p);
            if (c < bestCost) {
                bestCost = c;
                best = p;
            }
        }
        if (best == null) {
            setMessage("No safe route found");
            return;
        }
        route = best;
        routeTime = 20f;
        buildRoute();
        setMessage("Route: " + (best.size() - 1) + " steps, effort " + bestCost);
    }

    private void setMessage(String m) {
        message = m;
        messageTime = 3f;
    }

    private boolean collides(float x, float y) {
        float r = 0.3f;
        return world.isRock((int) (x - r), (int) (y - r)) || world.isRock((int) (x + r), (int) (y - r))
            || world.isRock((int) (x - r), (int) (y + r)) || world.isRock((int) (x + r), (int) (y + r));
    }

    private void update(float dt) {
        clock += dt;
        if (messageTime > 0) messageTime -= dt;
        if (routeTime > 0) routeTime -= dt;
        dayTime = (dayTime + dt / DAY_SECONDS) % 1f;

        // storms come every stormPeriod seconds and last stormLength
        stormTimer = (stormTimer + dt) % level.stormPeriod;
        float target = stormTimer < level.stormLength ? 1f : 0f;
        stormLevel += (target - stormLevel) * (1f - (float) Math.exp(-1.5f * dt));

        if (started && !finished && !busy) {
            boolean moving = Math.abs(joyX) > 0.15f || Math.abs(joyY) > 0.15f;
            // joystick: right = +x, screen up = forward = +z (the camera looks along +z)
            float dx = joyX * MOVE_SPEED * dt;
            float dz = -joyY * MOVE_SPEED * dt;
            if (!collides(px + dx, py)) px += dx;
            if (!collides(px, py + dz)) py += dz;

            int tx = (int) px, ty = (int) py;
            int t = world.tiles[ty][tx];
            boolean inShelter = Math.hypot(px - (world.startX + 0.5), py - (world.startY + 0.5)) < SHELTER_RADIUS;
            float drain = (0.5f + (moving ? 0.4f : 0f) + stormLevel * 0.2f) * level.drainMultiplier;
            if (!inShelter) drain += stormLevel * 0.9f;
            if (t == World.CANYON) drain += 3f * level.drainMultiplier;
            oxygen -= drain * dt;
            energy -= (moving ? 0.6f : 0.2f) * dt;
            if (energy <= 0f) {
                energy = 0f;
                oxygen -= 2f * dt;
            }
            if (t == World.O2) {
                oxygen = Math.min(level.startOxygen, oxygen + 25f);
                world.tiles[ty][tx] = World.SAND;
                o2Collected++;
                setMessage("+25 oxygen tank (" + o2Collected + "/" + level.o2Needed + ")");
            } else if (t == World.POWER) {
                energy = Math.min(100f, energy + 20f);
                world.tiles[ty][tx] = World.SAND;
                cellsCollected++;
                setMessage("+20 energy cell (" + cellsCollected + "/" + level.cellsNeeded + ")");
            }
            oxygen = Math.max(0f, oxygen);

            // puzzle terminals: open the puzzle once per visit
            int kind = world.terminalKind(tx, ty);
            if (kind > 0 && !solved[ty][tx]) {
                if (!onTerminalPrev) {
                    onTerminalPrev = true;
                    busy = true;
                    final Listener tl = listener;
                    final int k = kind, cx = tx, cy = ty;
                    if (tl != null) ui.post(() -> tl.onTerminal(k, cx, cy));
                }
            } else {
                onTerminalPrev = false;
            }

            // rescues
            for (int i = 0; i < world.roverCount(); i++) {
                if (reached[i]) continue;
                float rx = world.roverX(i) + 0.5f, rz = world.roverY(i) + 0.5f;
                if (Math.hypot(px - rx, py - rz) < RESCUE_RADIUS) {
                    reached[i] = true;
                    reachedCount++;
                    setMessage("Rover " + (i + 1) + " rescued (" + reachedCount + "/" + world.roverCount() + ")");
                }
            }

            // survey beacons
            for (int i = 0; i < level.beacons.length; i++) {
                if (beaconVisited[i]) continue;
                if (Math.hypot(px - (level.beacons[i][0] + 0.5), py - (level.beacons[i][1] + 0.5)) < RESCUE_RADIUS) {
                    beaconVisited[i] = true;
                    beaconCount++;
                    setMessage("Beacon " + beaconCount + "/" + level.beacons.length + " surveyed");
                }
            }

            // shelter time
            if (inShelter && level.shelterSeconds > 0f) {
                shelterTime = Math.min(level.shelterSeconds, shelterTime + dt);
            }

            // timer
            if (level.timeLimit > 0f) {
                timeLeft -= dt;
                if (timeLeft <= 0f) {
                    timeLeft = 0f;
                    finished = true;
                    won = false;
                    finishDetail = "Time is up. The cold closed in before every rover was reached.";
                }
            }

            if (!finished && objectivesDone()) {
                finished = true;
                won = true;
                finishDetail = winText();
            } else if (!finished && oxygen <= 0f) {
                finished = true;
                won = false;
                finishDetail = "Your oxygen ran out. Plan the route with SCAN ROUTE and try again.";
            }
        }

        camera.update(px, heightAt(px, py), py, dt);
        dust.update(dt, px, heightAt(px, py), py);

        uiTimer += dt;
        if (uiTimer > 0.1f || (finished && !notified)) {
            uiTimer = 0f;
            final Listener l = listener;
            final int ox = (int) oxygen, en = (int) energy;
            final String msg = message;
            final String obj = objectiveText();
            if (l != null) ui.post(() -> l.onStats(ox, en, msg, obj));
        }
        if (finished && !notified) {
            notified = true;
            final Listener l = listener;
            final boolean w = won;
            final String detail = finishDetail;
            if (l != null) ui.post(() -> l.onFinished(w, detail));
        }
    }

    /** Called (on the GL thread) when the puzzle screen returns. */
    public void resolvePuzzle(int tx, int ty, boolean success) {
        busy = false;
        int kind = world.terminalKind(tx, ty);
        if (success) {
            solved[ty][tx] = true;
            solvedMask |= 1 << (kind - 1);
            switch (kind) {
                case 1:
                    oxygen = Math.min(level.startOxygen, oxygen + 30f);
                    setMessage("Oxygen cache unlocked: +30 oxygen");
                    break;
                case 2:
                    energy = Math.min(100f, energy + 35f);
                    setMessage("Solar log used: +35 energy");
                    break;
                case 3:
                    energy = Math.min(100f, energy + 20f);
                    setMessage("Power cables connected: +20 energy");
                    break;
                case 4:
                    energy = Math.min(100f, energy + 25f);
                    setMessage("Relay signal delivered: +25 energy");
                    break;
                default:
                    energy = Math.min(100f, energy + 40f);
                    setMessage("Pipe network flowing: +40 energy");
                    break;
            }
        } else {
            setMessage("Puzzle not solved. Step off and back on to retry.");
        }
    }

    /** True when every goal of this level is met. */
    private boolean hasGoals() {
        return world.roverCount() > 0 || level.beacons.length > 0 || level.o2Needed > 0
            || level.cellsNeeded > 0 || level.shelterSeconds > 0f || level.requiredPuzzles > 0;
    }

    private boolean objectivesDone() {
        // a level with no goals must never be won automatically
        if (!hasGoals()) return false;
        return (solvedMask & level.requiredPuzzles) == level.requiredPuzzles
            && reachedCount == world.roverCount()
            && beaconCount == level.beacons.length
            && o2Collected >= level.o2Needed
            && cellsCollected >= level.cellsNeeded
            && shelterTime >= level.shelterSeconds;
    }

    private String winText() {
        if (level.number == 1) return "The rover crew is safe. The Dome has its light back.";
        if (level.number == 2) return "Five canisters secured. The Dome breathes again.";
        if (level.number == 3) return "The cables are live and all four beacons are surveyed.";
        if (level.number == 4) return "The signal reached the field station and the shelter held through the storms.";
        return "Every crew is safe and the relay is powered. The Dome has its light back.";
    }

    private String objectiveText() {
        StringBuilder sb = new StringBuilder();
        if (world.roverCount() > 0) sb.append("ROVERS ").append(reachedCount).append("/").append(world.roverCount()).append("  ");
        if (level.beacons.length > 0) sb.append("BEACONS ").append(beaconCount).append("/").append(level.beacons.length).append("  ");
        if (level.o2Needed > 0) sb.append("OXYGEN TANKS ").append(o2Collected).append("/").append(level.o2Needed).append("  ");
        if (level.cellsNeeded > 0) sb.append("CELLS ").append(cellsCollected).append("/").append(level.cellsNeeded).append("  ");
        if (level.shelterSeconds > 0f) sb.append("SHELTER ").append((int) shelterTime).append("/").append((int) level.shelterSeconds).append("s  ");
        String s = sb.toString().trim();
        if (s.isEmpty()) s = "FIND THE WAY";
        if (level.timeLimit > 0f) {
            int total = (int) Math.ceil(timeLeft);
            s += "   TIME " + String.format(Locale.US, "%d:%02d", total / 60, total % 60);
        }
        return s;
    }
}
