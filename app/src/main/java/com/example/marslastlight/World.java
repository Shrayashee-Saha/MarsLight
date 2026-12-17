package com.example.marslastlight;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.PriorityQueue;
import java.util.Random;

/** The Mars map for one level (its own layout), and the Dijkstra route finder used by SCAN ROUTE. */
public class World {

    public static final int W = 40, H = 40;
    public static final int SAND = 0, ROCK = 1, CRATER = 2, CANYON = 3, O2 = 4, POWER = 5, TERMINAL = 6;

    public final int[][] tiles = new int[H][W];
    private final int[][] kinds = new int[H][W];     // puzzle kind of a TERMINAL tile (1 DP, 2 D&C)
    private final boolean[][] reachable = new boolean[H][W];
    public final int startX, startY;
    private final int[][] rovers;

    public World(LevelConfig c) {
        Random r = new Random(c.seed);
        for (int y = 0; y < H; y++) {
            for (int x = 0; x < W; x++) {
                if (x == 0 || y == 0 || x == W - 1 || y == H - 1) {
                    tiles[y][x] = ROCK;
                    continue;
                }
                int roll = r.nextInt(100);
                if (roll < c.rockPct) tiles[y][x] = ROCK;
                else if (roll < c.rockPct + c.craterPct) tiles[y][x] = CRATER;
                else if (roll < c.rockPct + c.craterPct + c.canyonPct) tiles[y][x] = CANYON;
                else tiles[y][x] = SAND;
            }
        }
        applyLayout(r, c.layout);

        startX = 3;
        startY = H / 2;
        rovers = new int[c.rovers.length][2];
        for (int i = 0; i < c.rovers.length; i++) {
            rovers[i][0] = c.rovers[i][0];
            rovers[i][1] = c.rovers[i][1];
        }

        clearArea(startX, startY, 1);
        for (int[] rv : rovers) {
            carve(startX, startY, rv[0], rv[1]);     // guarantee a walkable corridor
            clearArea(rv[0], rv[1], 1);
        }
        for (int[] b : c.beacons) {
            carve(startX, startY, b[0], b[1]);
            clearArea(b[0], b[1], 1);
        }
        computeReachable();

        for (int i = 0; i < c.pickups; i++) {
            placeOnReachable(r, O2);
            placeOnReachable(r, POWER);
        }
        for (int k = 1; k <= 5; k++) {
            if (((c.puzzles >> (k - 1)) & 1) != 0) placeTerminal(r, k);
        }
    }

    /** Terrain patterns that give each level its own shape. */
    private void applyLayout(Random r, int style) {
        switch (style) {
            case 1: // canyon stripes: long canyons with a few gaps
                for (int x = 4; x < W - 4; x += 5) {
                    for (int y = 1; y < H - 1; y++) {
                        if (r.nextInt(10) < 8) tiles[y][x] = CANYON;
                    }
                }
                break;
            case 2: // crater field: many round craters
                for (int k = 0; k < 14; k++) {
                    int cx = 3 + r.nextInt(W - 6), cy = 3 + r.nextInt(H - 6);
                    for (int y = cy - 2; y <= cy + 2; y++) {
                        for (int x = cx - 2; x <= cx + 2; x++) {
                            if (x > 0 && y > 0 && x < W - 1 && y < H - 1
                                    && (x - cx) * (x - cx) + (y - cy) * (y - cy) <= 4) {
                                tiles[y][x] = CRATER;
                            }
                        }
                    }
                }
                break;
            case 3: // a long ridge across the middle, with two gaps
                for (int x = 1; x < W - 1; x++) {
                    if (x < 8 || (x > 13 && x < 26) || x > 31) tiles[22][x] = ROCK;
                    else tiles[22][x] = SAND;
                }
                break;
            case 4: // maze: vertical walls with random gaps
                for (int x = 5; x < W - 4; x += 5) {
                    for (int y = 1; y < H - 1; y++) {
                        tiles[y][x] = (r.nextInt(7) == 0) ? SAND : ROCK;
                    }
                }
                break;
            default:
                break;
        }
    }

    private void computeReachable() {
        Arrays.stream(reachable).forEach(row -> Arrays.fill(row, false));
        java.util.ArrayDeque<int[]> q = new java.util.ArrayDeque<>();
        reachable[startY][startX] = true;
        q.add(new int[]{startX, startY});
        int[] dx = {1, -1, 0, 0}, dy = {0, 0, 1, -1};
        while (!q.isEmpty()) {
            int[] cur = q.poll();
            for (int k = 0; k < 4; k++) {
                int nx = cur[0] + dx[k], ny = cur[1] + dy[k];
                if (!isRock(nx, ny) && !reachable[ny][nx]) {
                    reachable[ny][nx] = true;
                    q.add(new int[]{nx, ny});
                }
            }
        }
    }

    public int roverCount() { return rovers.length; }
    public int roverX(int i) { return rovers[i][0]; }
    public int roverY(int i) { return rovers[i][1]; }

    private void carve(int x0, int y0, int x1, int y1) {
        int x = x0, y = y0;
        while (x != x1) {
            x += (x1 > x) ? 1 : -1;
            open(x, y);
        }
        while (y != y1) {
            y += (y1 > y) ? 1 : -1;
            open(x, y);
        }
    }

    private void open(int x, int y) {
        if (x > 0 && y > 0 && x < W - 1 && y < H - 1 && tiles[y][x] == ROCK) {
            tiles[y][x] = SAND;
        }
    }

    private void clearArea(int cx, int cy, int radius) {
        for (int y = cy - radius; y <= cy + radius; y++) {
            for (int x = cx - radius; x <= cx + radius; x++) {
                open(x, y);
            }
        }
    }

    private void placeOnReachable(Random r, int type) {
        for (int tries = 0; tries < 800; tries++) {
            int x = 1 + r.nextInt(W - 2), y = 1 + r.nextInt(H - 2);
            if (tiles[y][x] == SAND && reachable[y][x]) {
                tiles[y][x] = type;
                return;
            }
        }
    }

    private void placeTerminal(Random r, int kind) {
        for (int tries = 0; tries < 2000; tries++) {
            int x = 2 + r.nextInt(W - 4), y = 2 + r.nextInt(H - 4);
            boolean farFromStart = Math.abs(x - startX) + Math.abs(y - startY) > 12;
            if (tiles[y][x] == SAND && reachable[y][x] && farFromStart) {
                tiles[y][x] = TERMINAL;
                kinds[y][x] = kind;
                return;
            }
        }
    }

    public int terminalKind(int x, int y) {
        if (x < 0 || y < 0 || x >= W || y >= H) return 0;
        return kinds[y][x];
    }

    public boolean isRock(int x, int y) {
        if (x < 0 || y < 0 || x >= W || y >= H) return true;
        return tiles[y][x] == ROCK;
    }

    /** Effort to ENTER a tile. Rock is impassable. */
    public int cost(int x, int y) {
        switch (tiles[y][x]) {
            case CRATER: return 3;   // slow ground
            case CANYON: return 9;   // dangerous terrain
            default:     return 1;   // sand, pickups and terminals
        }
    }

    /** Dijkstra on the 4-connected grid. Returns tiles from start to goal, or null. */
    public List<int[]> findPath(int sx, int sy, int gx, int gy) {
        int n = W * H;
        double[] dist = new double[n];
        Arrays.fill(dist, Double.MAX_VALUE);
        int[] prev = new int[n];
        Arrays.fill(prev, -1);

        int s = sy * W + sx, g = gy * W + gx;
        dist[s] = 0;
        PriorityQueue<int[]> pq = new PriorityQueue<>((a, b) -> Integer.compare(a[0], b[0]));
        pq.add(new int[]{0, s});

        int[] dx = {1, -1, 0, 0}, dy = {0, 0, 1, -1};
        while (!pq.isEmpty()) {
            int[] cur = pq.poll();
            int u = cur[1];
            if (cur[0] > dist[u]) continue;
            if (u == g) break;
            int ux = u % W, uy = u / W;
            for (int k = 0; k < 4; k++) {
                int vx = ux + dx[k], vy = uy + dy[k];
                if (isRock(vx, vy)) continue;
                int v = vy * W + vx;
                double nd = dist[u] + cost(vx, vy);
                if (nd < dist[v]) {
                    dist[v] = nd;
                    prev[v] = u;
                    pq.add(new int[]{(int) nd, v});
                }
            }
        }
        if (dist[g] == Double.MAX_VALUE) return null;

        List<int[]> path = new ArrayList<>();
        for (int v = g; v != -1; v = prev[v]) {
            path.add(0, new int[]{v % W, v / W});
        }
        return path;
    }

    /** Total effort along a path (the starting tile costs nothing). */
    public int pathCost(List<int[]> path) {
        int total = 0;
        for (int i = 1; i < path.size(); i++) {
            total += cost(path.get(i)[0], path.get(i)[1]);
        }
        return total;
    }
}
