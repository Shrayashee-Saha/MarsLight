package com.example.marslastlight;

import com.example.marslastlight.algorithms.ActivitySelection;
import com.example.marslastlight.algorithms.BipartiteMatching;
import com.example.marslastlight.algorithms.EdmondsKarp;
import com.example.marslastlight.algorithms.HuffmanCoding;
import com.example.marslastlight.algorithms.KosarajuSCC;
import com.example.marslastlight.algorithms.Kruskal;
import com.example.marslastlight.algorithms.NQueens;
import com.example.marslastlight.algorithms.ResourceMarket;
import com.example.marslastlight.algorithms.TopologicalSort;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Random;

/**
 * Mission Control: the level's backend. Each level runs its real algorithm on the map that was
 * just generated, and the answer becomes intel for the player and, where it makes sense, a
 * gameplay effect (the oxygen pipeline's max flow sets how fast oxygen is restored).
 * Pure Java, no Android types, so it is unit-testable on a desktop JVM.
 */
public final class MissionControl {

    public static final class Report {
        public final List<String> lines = new ArrayList<>();
        public String headline = "";
        public float oxygenRegen = 0f;   // oxygen restored per second by the pipeline
    }

    private static final int SECTOR = 4;                 // 40x40 map -> 10x10 sector graph
    private static final int SW = World.W / SECTOR;
    private static final int SH = World.H / SECTOR;

    private MissionControl() {}

    public static Report run(LevelConfig level, World world) {
        Report r = new Report();
        switch (level.number) {
            case 1:  relayNetwork(world, r); break;
            case 2:  safestRoute(world, r); break;
            case 3:  oxygenPipeline(world, r); break;
            case 4:  rescueMatching(world, r); break;
            case 5:  buildOrder(r); break;
            case 6:  pockets(world, r); break;
            case 7:  marketSwing(level, r); break;
            case 8:  missionCalendar(level, r); break;
            case 9:  antennaLayouts(r); break;
            default: transmission(world, r); break;
        }
        return r;
    }

    // ------------------------------------------------------------ helpers

    private static boolean open(World w, int x, int y) {
        return !w.isRock(x, y);
    }

    private static int sectorOf(int x, int y) {
        return (y / SECTOR) * SW + (x / SECTOR);
    }

    private static boolean sectorOpen(World w, int s) {
        int sx = (s % SW) * SECTOR, sy = (s / SW) * SECTOR;
        for (int y = sy; y < sy + SECTOR; y++)
            for (int x = sx; x < sx + SECTOR; x++)
                if (open(w, x, y)) return true;
        return false;
    }

    /** Number of pipe lanes between two neighbouring sectors: open tile pairs across their shared seam. */
    private static int lanesBetween(World w, int ax, int ay, int bx, int by) {
        int lanes = 0;
        if (ay == by) {
            int x = (ax + 1) * SECTOR - 1;
            for (int y = ay * SECTOR; y < (ay + 1) * SECTOR; y++)
                if (open(w, x, y) && open(w, x + 1, y)) lanes++;
        } else {
            int y = (ay + 1) * SECTOR - 1;
            for (int x = ax * SECTOR; x < (ax + 1) * SECTOR; x++)
                if (open(w, x, y) && open(w, x, y + 1)) lanes++;
        }
        return lanes;
    }

    // ------------------------------------------------------------ levels

    /** Level 1, Kruskal: cheapest relay network connecting the base and every rover. */
    private static void relayNetwork(World w, Report r) {
        int n = w.roverCount() + 1;
        int[][] pts = new int[n][2];
        pts[0][0] = w.startX;
        pts[0][1] = w.startY;
        for (int i = 0; i < w.roverCount(); i++) {
            pts[i + 1][0] = w.roverX(i);
            pts[i + 1][1] = w.roverY(i);
        }
        List<Kruskal.Edge> edges = new ArrayList<>();
        for (int i = 0; i < n; i++) {
            for (int j = i + 1; j < n; j++) {
                List<int[]> p = w.findPath(pts[i][0], pts[i][1], pts[j][0], pts[j][1]);
                if (p != null) edges.add(new Kruskal.Edge(i, j, w.pathCost(p)));
            }
        }
        List<Kruskal.Edge> mst = Kruskal.findMST(n, edges);
        int total = 0;
        for (Kruskal.Edge e : mst) total += e.weight;
        r.headline = "Relay network: " + mst.size() + " links, total effort " + total;
        r.lines.add("Kruskal connected the base and " + w.roverCount() + (w.roverCount() == 1 ? " rover" : " rovers") + " with " + mst.size()
                + " relay links over the real terrain.");
        if (mst.size() < n - 1) r.lines.add("Warning: some rovers are cut off from the base.");
    }

    /** Level 2, Dijkstra: cheapest safe route from the base to the nearest rover. */
    private static void safestRoute(World w, Report r) {
        int best = Integer.MAX_VALUE, steps = 0;
        for (int i = 0; i < w.roverCount(); i++) {
            List<int[]> p = w.findPath(w.startX, w.startY, w.roverX(i), w.roverY(i));
            if (p == null) continue;
            int c = w.pathCost(p);
            if (c < best) {
                best = c;
                steps = p.size() - 1;
            }
        }
        if (best == Integer.MAX_VALUE) {
            r.headline = "No safe route to any rover";
        } else {
            r.headline = "Nearest rover: " + steps + " steps, effort " + best;
        }
        r.lines.add("Dijkstra ran over the live map. " + r.headline + ".");
    }

    /** Level 3, Edmonds-Karp: max flow of oxygen from the base sector to the rover sectors. */
    private static void oxygenPipeline(World w, Report r) {
        int sink = SW * SH;
        int nodes = sink + 1;
        int[][] cap = new int[nodes][nodes];
        for (int sy = 0; sy < SH; sy++) {
            for (int sx = 0; sx < SW; sx++) {
                int u = sy * SW + sx;
                if (sx + 1 < SW) {
                    int v = u + 1;
                    int lanes = lanesBetween(w, sx, sy, sx + 1, sy);
                    cap[u][v] = lanes;
                    cap[v][u] = lanes;
                }
                if (sy + 1 < SH) {
                    int v = u + SW;
                    int lanes = lanesBetween(w, sx, sy, sx, sy + 1);
                    cap[u][v] = lanes;
                    cap[v][u] = lanes;
                }
            }
        }
        int source = sectorOf(w.startX, w.startY);
        for (int i = 0; i < w.roverCount(); i++) {
            cap[sectorOf(w.roverX(i), w.roverY(i))][sink] = 1000;
        }
        int flow = EdmondsKarp.maxFlow(cap, source, sink);
        r.oxygenRegen = Math.min(flow, 10) * 0.12f;
        r.headline = "Oxygen pipeline: " + flow + " lanes, +"
                + String.format(Locale.US, "%.1f", r.oxygenRegen) + " O2/s";
        r.lines.add("Edmonds-Karp found the maximum oxygen flow to the rovers: " + flow
                + " lanes. The pipeline restores " + String.format(Locale.US, "%.1f", r.oxygenRegen)
                + " oxygen per second.");
    }

    /** Level 4, bipartite matching: rover teams to the supply caches they can reach. */
    private static void rescueMatching(World w, Report r) {
        List<int[]> caches = new ArrayList<>();
        for (int y = 0; y < World.H; y++)
            for (int x = 0; x < World.W; x++)
                if (w.tiles[y][x] == World.O2) caches.add(new int[]{x, y});
        int rovers = w.roverCount();
        if (caches.isEmpty()) {
            r.headline = "No supply caches on the map";
            r.lines.add("Bipartite matching found no caches to assign.");
            return;
        }
        boolean[][] g = new boolean[rovers][caches.size()];
        for (int i = 0; i < rovers; i++) {
            for (int j = 0; j < caches.size(); j++) {
                int d = Math.abs(w.roverX(i) - caches.get(j)[0]) + Math.abs(w.roverY(i) - caches.get(j)[1]);
                g[i][j] = d <= 14;
            }
        }
        int m = BipartiteMatching.maxMatching(g);
        r.headline = "Rescue teams matched: " + m + " of " + rovers + " to supply caches";
        r.lines.add("Bipartite matching paired each rescue team with a distinct cache within reach: "
                + m + " of " + rovers + ".");
    }

    /** Level 5, topological sort: a valid order for the base modules. */
    private static void buildOrder(Report r) {
        String[] names = {"Foundation", "Power grid", "Oxygen plant", "Greenhouse", "Dome shield"};
        List<List<Integer>> adj = new ArrayList<>();
        for (int i = 0; i < names.length; i++) adj.add(new ArrayList<>());
        adj.get(0).add(1);
        adj.get(0).add(2);
        adj.get(1).add(3);
        adj.get(2).add(3);
        adj.get(3).add(4);
        List<Integer> order = TopologicalSort.sort(names.length, adj);
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < order.size(); i++) {
            if (i > 0) sb.append(" > ");
            sb.append(names[order.get(i)]);
        }
        r.headline = "Build order locked in";
        r.lines.add("Topological sort, build order: " + sb + ".");
    }

    /** Level 6, Kosaraju: groups of sectors that stay connected, and which rovers the base can reach. */
    private static void pockets(World w, Report r) {
        int n = SW * SH;
        List<List<Integer>> adj = new ArrayList<>();
        for (int i = 0; i < n; i++) adj.add(new ArrayList<>());
        for (int sy = 0; sy < SH; sy++) {
            for (int sx = 0; sx < SW; sx++) {
                int u = sy * SW + sx;
                if (sx + 1 < SW && lanesBetween(w, sx, sy, sx + 1, sy) > 0) {
                    adj.get(u).add(u + 1);
                    adj.get(u + 1).add(u);
                }
                if (sy + 1 < SH && lanesBetween(w, sx, sy, sx, sy + 1) > 0) {
                    adj.get(u).add(u + SW);
                    adj.get(u + SW).add(u);
                }
            }
        }
        List<List<Integer>> sccs = KosarajuSCC.findSCCs(n, adj);
        int[] comp = new int[n];
        for (int c = 0; c < sccs.size(); c++)
            for (int v : sccs.get(c)) comp[v] = c;
        boolean[] hasOpen = new boolean[sccs.size()];
        for (int s = 0; s < n; s++)
            if (sectorOpen(w, s)) hasOpen[comp[s]] = true;
        int pockets = 0;
        for (boolean b : hasOpen)
            if (b) pockets++;
        int base = comp[sectorOf(w.startX, w.startY)];
        int reach = 0;
        for (int i = 0; i < w.roverCount(); i++)
            if (comp[sectorOf(w.roverX(i), w.roverY(i))] == base) reach++;
        r.headline = "Network: " + pockets + " pocket(s), base reaches " + reach + "/" + w.roverCount() + " rovers";
        r.lines.add("Kosaraju found " + pockets + " connected pocket(s) on the map.");
    }

    /** Level 7, Kadane and stock profit: the market simulated from the level seed. */
    private static void marketSwing(LevelConfig level, Report r) {
        Random rnd = new Random(level.seed);
        int days = 30;
        int[] prices = new int[days];
        int p = 50;
        for (int i = 0; i < days; i++) {
            p = Math.max(5, p + rnd.nextInt(11) - 5);
            prices[i] = p;
        }
        int[] moves = new int[days - 1];
        for (int i = 0; i < days - 1; i++) moves[i] = prices[i + 1] - prices[i];
        int bestRun = ResourceMarket.maxSubarraySum(moves);
        int bestTrade = ResourceMarket.maxProfit(prices);
        r.headline = "Best gain run: " + bestRun + " credits, best trade: " + bestTrade;
        r.lines.add("Kadane found the best run of consecutive gains (" + bestRun
                + " credits). The best single buy-then-sell was " + bestTrade + " credits.");
    }

    /** Level 8, greedy activity selection: the most exploration missions that fit without overlap. */
    private static void missionCalendar(LevelConfig level, Report r) {
        Random rnd = new Random(level.seed);
        List<ActivitySelection.Activity> acts = new ArrayList<>();
        for (int i = 0; i < 12; i++) {
            int s = rnd.nextInt(60);
            int len = 2 + rnd.nextInt(10);
            acts.add(new ActivitySelection.Activity(s, s + len));
        }
        int chosen = ActivitySelection.selectActivities(acts).size();
        r.headline = "Calendar: " + chosen + " of 12 missions fit without overlap";
        r.lines.add("Greedy activity selection fit " + chosen + " of 12 exploration missions.");
    }

    /** Level 9, N-Queens: how many valid antenna layouts exist for the array. */
    private static void antennaLayouts(Report r) {
        int count = NQueens.solveNQueens(8).size();
        r.headline = "Antenna layouts: " + count + " valid for an 8-antenna array";
        r.lines.add("Backtracking found " + count + " valid antenna layouts with no interference.");
    }

    /** Level 10, Huffman coding: how small the distress transmission gets. */
    private static void transmission(World w, Report r) {
        String msg = "MARS LAST LIGHT DISTRESS SOS ROVERS " + w.roverCount();
        Map<Character, String> codes = HuffmanCoding.buildHuffmanCodes(msg);
        long bits = 0;
        for (char c : msg.toCharArray()) bits += codes.get(c).length();
        long raw = (long) msg.length() * 8;
        int pct = (int) Math.round(100.0 * bits / raw);
        r.headline = "Transmission compressed to " + pct + "% of raw size";
        r.lines.add("Huffman coding shrank the distress message from " + raw + " to " + bits + " bits.");
    }
}
