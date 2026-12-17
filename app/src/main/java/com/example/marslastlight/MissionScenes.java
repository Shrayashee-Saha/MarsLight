package com.example.marslastlight;

import com.example.marslastlight.algorithms.ActivitySelection;
import com.example.marslastlight.algorithms.BipartiteMatching;
import com.example.marslastlight.algorithms.Dijkstra;
import com.example.marslastlight.algorithms.EdmondsKarp;
import com.example.marslastlight.algorithms.HuffmanCoding;
import com.example.marslastlight.algorithms.KosarajuSCC;
import com.example.marslastlight.algorithms.NQueens;
import com.example.marslastlight.algorithms.ResourceMarket;
import com.example.marslastlight.algorithms.TopologicalSort;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Real-world scenes for levels 2 to 10. Each one is a place with objects that glide, rise and
 * react to the player. The level's algorithm decides what a valid move is and when it is won.
 * Pure Java (no Android types), so the rules can be tested on a desktop JVM.
 */
public final class MissionScenes {

    static final float[] GOLD = {1f, 0.76f, 0.03f};
    static final float[] CYAN = {0.13f, 0.83f, 0.93f};
    static final float[] RED = {1f, 0.35f, 0.35f};
    static final float[] GREY = {0.42f, 0.44f, 0.52f};
    static final float[] GREEN = {0.4f, 0.9f, 0.5f};
    static final float[] MAGENTA = {0.9f, 0.45f, 0.95f};
    static final float[] DIM = {0.30f, 0.33f, 0.42f};
    static final float[] WHITE = {0.95f, 0.96f, 1.0f};
    static final float[] ASPHALT = {0.20f, 0.20f, 0.24f};
    static final float[] SAND = {0.55f, 0.46f, 0.32f};
    static final float[] WATER = {0.20f, 0.55f, 0.95f};
    static final float[] CHECK_A = {0.22f, 0.20f, 0.28f};
    static final float[] CHECK_B = {0.31f, 0.28f, 0.37f};

    private MissionScenes() {}

    public static Scene create(int level) {
        switch (level) {
            case 2: return new CourierScene();
            case 3: return new WaterScene();
            case 4: return new DispatchScene();
            case 5: return new KitchenScene();
            case 6: return new OneWayTownScene();
            case 7: return new TradingScene();
            case 8: return new CinemaScene();
            case 9: return new SolarFarmScene();
            default: return new TelegraphScene();
        }
    }

    // ------------------------------------------------------------------ model

    public static final class Node {
        public float x, y, z, sx, sy, sz;
        public float tx, ty, tz;          // where the node is gliding to
        public float r, g, b;
        public boolean pulse;
        public float flashT;

        Node(float x, float y, float z, float sx, float sy, float sz, float[] c) {
            this.x = x; this.y = y; this.z = z;
            this.tx = x; this.ty = y; this.tz = z;
            this.sx = sx; this.sy = sy; this.sz = sz;
            this.r = c[0]; this.g = c[1]; this.b = c[2];
        }
    }

    public static final class Link {
        public final int from, to;
        public float r, g, b;

        Link(int from, int to, float[] c) {
            this.from = from; this.to = to;
            this.r = c[0]; this.g = c[1]; this.b = c[2];
        }
    }

    public abstract static class Scene {
        public final String title, rule;
        public final List<Node> nodes = new ArrayList<>();
        public final List<Link> links = new ArrayList<>();
        public String status = "";
        public boolean won = false;

        Scene(String title, String rule) {
            this.title = title;
            this.rule = rule;
        }

        /** The player tapped node i. Runs on the GL thread. */
        public abstract void tap(int i);

        /** Per frame: glides nodes toward their targets and counts down red flashes. */
        public void update(float dt) {
            float k = Math.min(1f, dt * 5f);
            for (Node n : nodes) {
                n.x += (n.tx - n.x) * k;
                n.y += (n.ty - n.y) * k;
                n.z += (n.tz - n.z) * k;
                if (n.flashT > 0f) n.flashT = Math.max(0f, n.flashT - dt);
            }
        }

        Node add(float x, float y, float z, float sx, float sy, float sz, float[] c) {
            Node n = new Node(x, y, z, sx, sy, sz, c);
            nodes.add(n);
            return n;
        }

        void link(int from, int to, float[] c) {
            links.add(new Link(from, to, c));
        }

        void flash(int i) {
            nodes.get(i).flashT = 0.5f;
        }

        static void paint(Node n, float[] c) {
            n.r = c[0];
            n.g = c[1];
            n.b = c[2];
        }

        /** Lifts a node to a height, or sets it back down. */
        static void lift(Node n, float height) {
            n.ty = height;
        }
    }

    // ----------------------------------------- level 2: courier (Dijkstra)

    static final class CourierScene extends Scene {
        private static final int[][] ROADS = {
            {0, 1, 2}, {1, 2, 4}, {0, 3, 3}, {1, 4, 5}, {2, 5, 1}, {3, 4, 2},
            {4, 5, 6}, {3, 6, 4}, {4, 7, 3}, {5, 8, 7}, {6, 7, 1}, {7, 8, 2}
        };
        private static final String[] PLACES = {
            "Depot", "Bakery", "Park", "Market", "Station", "Clinic", "Bridge", "School", "Customer"
        };
        private static final int TRUCK = 9;
        private final List<List<int[]>> adj = new ArrayList<>();
        private final List<Integer> route = new ArrayList<>();
        private final int optimum;
        private int minutes = 0;

        CourierScene() {
            super("Last Delivery  ·  Dijkstra",
                  "You are the courier with a parcel for the customer on the far corner. Drive the van "
                  + "through the streets. Red roads are jammed and cost more minutes. Tap a connected "
                  + "place to drive there. Tap the last place again to reverse.");
            for (int i = 0; i < 9; i++) adj.add(new ArrayList<>());
            for (int[] e : ROADS) {
                adj.get(e[0]).add(new int[]{e[1], e[2]});
                adj.get(e[1]).add(new int[]{e[0], e[2]});
            }
            optimum = Dijkstra.shortestPath(9, adj, 0, 8).dist;
            for (int i = 0; i < 9; i++) {
                int row = i / 3, col = i % 3;
                float h = (i == 0 || i == 8) ? 2.4f : 0.9f + 0.6f * (float) Math.abs(Math.sin(col * 1.7 + row * 2.3));
                float[] c = i == 0 ? GOLD : (i == 8 ? RED : GREY);
                add(col * 3f - 3f, h / 2f, row * 3f - 3f, 1.4f, h, 1.4f, c);
            }
            for (int[] e : ROADS) link(e[0], e[1], e[2] >= 6 ? RED : DIM);
            Node truck = add(-3f, 0.6f, -3f, 0.7f, 0.5f, 0.9f, WHITE);
            truck.pulse = false;
            route.add(0);
            status = "Depot. The parcel is loaded. Plan your route.";
        }

        private int weight(int a, int b) {
            for (int[] e : adj.get(a)) if (e[0] == b) return e[1];
            return -1;
        }

        private boolean onRoute(int a, int b) {
            for (int j = 0; j + 1 < route.size(); j++) {
                int p = route.get(j), q = route.get(j + 1);
                if ((p == a && q == b) || (p == b && q == a)) return true;
            }
            return false;
        }

        private void driveTo(int i) {
            Node n = nodes.get(i);
            Node truck = nodes.get(TRUCK);
            truck.tx = n.x;
            truck.tz = n.z;
            truck.ty = 0.6f;
        }

        private void paint() {
            for (int i = 0; i < 9; i++) {
                float[] c = i == 0 ? GOLD : (i == 8 ? RED : (route.contains(i) ? GOLD : GREY));
                paint(nodes.get(i), c);
            }
            for (Link L : links) {
                float[] c = onRoute(L.from, L.to) ? GOLD : (weight(L.from, L.to) >= 6 ? RED : DIM);
                L.r = c[0]; L.g = c[1]; L.b = c[2];
            }
        }

        @Override public void tap(int i) {
            if (won) return;
            int cur = route.get(route.size() - 1);
            if (i == cur) return;
            if (route.size() > 1 && i == route.get(route.size() - 2)) {
                minutes -= weight(cur, i);
                route.remove(route.size() - 1);
                driveTo(i);
                paint();
                status = "Reversed to " + PLACES[i] + ". Time " + minutes + " min.";
                return;
            }
            if (route.contains(i)) {
                status = "You've already been to " + PLACES[i] + ".";
                flash(i);
                return;
            }
            int w = weight(cur, i);
            if (w < 0) {
                status = "No road from here to " + PLACES[i] + ".";
                flash(i);
                return;
            }
            route.add(i);
            minutes += w;
            driveTo(i);
            if (i == 8) {
                if (minutes == optimum) {
                    won = true;
                    status = "Delivered in " + minutes + " minutes, the fastest route. The customer is happy!";
                } else {
                    status = "Delivered in " + minutes + " minutes, but a faster route existed. Starting again from the depot.";
                    route.clear();
                    route.add(0);
                    minutes = 0;
                    driveTo(0);
                }
            } else {
                status = "Now at " + PLACES[i] + ". " + minutes + " minutes so far.";
            }
            paint();
        }
    }

    // ------------------------------------- level 3: water grid (Edmonds-Karp)

    static final class WaterScene extends Scene {
        private static final float[][] POS = {{-5, 0, 0}, {-2, 0, -3}, {-2, 0, 3}, {1, 0, -3}, {1, 0, 3}, {4, 0, 0}};
        private static final String[] NAMES = {"Reservoir", "Pump A", "Pump B", "Pump C", "Pump D", "City"};
        // from, to, pipe capacity
        private static final int[][] PIPES = {
            {0, 1, 16}, {0, 2, 13}, {1, 3, 12}, {2, 1, 4}, {2, 4, 14},
            {3, 2, 9}, {3, 5, 20}, {4, 3, 7}, {4, 5, 4}
        };
        private static final int BONUS = 6, BUDGET = 3;
        private final boolean[] upgraded = new boolean[PIPES.length];
        private final int best;
        private int left = BUDGET;

        WaterScene() {
            super("Water Grid  ·  Edmonds-Karp",
                  "The city is running dry. Your crew has 3 pipe upgrades (+6 flow each). Tap a valve to "
                  + "upgrade that pipe, tap an upgraded valve to undo it. Push the most water into the city, "
                  + "the tower rises as the flow grows.");
            add(POS[0][0], 0.9f, POS[0][2], 1.8f, 1.8f, 1.8f, WATER);
            for (int i = 1; i < 5; i++) add(POS[i][0], 0.7f, POS[i][2], 1.1f, 1.4f, 1.1f, GREY);
            add(POS[5][0], 1.2f, POS[5][2], 1.4f, 1.2f, 1.4f, GREY);
            for (int k = 0; k < PIPES.length; k++) {
                int a = PIPES[k][0], b = PIPES[k][1];
                float mx = (POS[a][0] + POS[b][0]) / 2f, mz = (POS[a][2] + POS[b][2]) / 2f;
                add(mx, 1.1f, mz, 0.6f, 0.6f, 0.6f, CYAN);
            }
            for (int k = 0; k < PIPES.length; k++) link(PIPES[k][0], PIPES[k][1], DIM);
            int bestFlow = 0;
            for (int mask = 0; mask < (1 << PIPES.length); mask++) {
                if (Integer.bitCount(mask) > BUDGET) continue;
                bestFlow = Math.max(bestFlow, flowOf(mask));
            }
            best = bestFlow;
            status = "Flow " + flowOf(0) + " units/s. Upgrades left: " + left + ".";
        }

        static int flowOf(int mask) {
            int[][] cap = new int[6][6];
            for (int k = 0; k < PIPES.length; k++) {
                int a = PIPES[k][0], b = PIPES[k][1];
                cap[a][b] += PIPES[k][2] + (((mask >> k) & 1) != 0 ? BONUS : 0);
            }
            return EdmondsKarp.maxFlow(cap, 0, 5);
        }

        private int maskOf() {
            int mask = 0;
            for (int k = 0; k < upgraded.length; k++) if (upgraded[k]) mask |= 1 << k;
            return mask;
        }

        private void paint(int flow) {
            for (int k = 0; k < PIPES.length; k++) {
                paint(nodes.get(6 + k), upgraded[k] ? GOLD : CYAN);
                Link L = links.get(k);
                float[] c = upgraded[k] ? GOLD : (flow > 0 ? WATER : DIM);
                L.r = c[0]; L.g = c[1]; L.b = c[2];
            }
            lift(nodes.get(5), 1.2f + flow * 0.06f);
            nodes.get(5).sy = 1.2f + flow * 0.06f;
            nodes.get(5).ty = nodes.get(5).sy / 2f;
        }

        @Override public void tap(int i) {
            if (won) return;
            if (i < 6) {
                status = NAMES[i] + " is a station. Tap a valve on one of the pipes instead.";
                flash(i);
                return;
            }
            int k = i - 6;
            if (upgraded[k]) {
                upgraded[k] = false;
                left++;
            } else if (left == 0) {
                status = "No crew upgrades left. Tap an upgraded valve to undo one.";
                flash(i);
                return;
            } else {
                upgraded[k] = true;
                left--;
            }
            int flow = flowOf(maskOf());
            paint(flow);
            if (flow == best) {
                won = true;
                status = "Maximum flow " + flow + " units/s. The city has water again!";
            } else {
                status = "City receives " + flow + " units/s. Upgrades left: " + left + ".";
            }
        }
    }

    // --------------------------- level 4: taxi dispatch (bipartite matching)

    static final class DispatchScene extends Scene {
        private static final String[] CABS = {"Ana", "Bo", "Chen", "Dev"};
        private static final String[] RIDERS = {"Rider 1", "Rider 2", "Rider 3", "Rider 4"};
        // minutes for each cab to reach each rider in the rain
        private static final int[][] MINUTES = {
            {4, 9, 6, 12}, {10, 3, 8, 5}, {11, 7, 2, 9}, {6, 14, 9, 4}
        };
        private static final int MAX_MINUTES = 7;
        private final boolean[][] compat = new boolean[4][4];
        private final int max;
        private final int[] riderOf = {-1, -1, -1, -1};
        private final int[] cabOf = {-1, -1, -1, -1};
        private final float[] homeX = new float[4], homeZ = new float[4];
        private int selected = -1;

        DispatchScene() {
            super("Taxi Dispatch  ·  Bipartite matching",
                  "A rainy Friday and four riders waiting. A cab can only take a rider within "
                  + MAX_MINUTES + " minutes. Tap a cab, then a rider to send it. Tap a rider or cab "
                  + "again to cancel. Dispatch as many riders as you can.");
            for (int a = 0; a < 4; a++)
                for (int r = 0; r < 4; r++)
                    compat[a][r] = MINUTES[a][r] <= MAX_MINUTES;
            max = BipartiteMatching.maxMatching(compat);
            for (int a = 0; a < 4; a++) {
                homeX[a] = -5f;
                homeZ[a] = -4.5f + 3f * a;
                add(homeX[a], 0.4f, homeZ[a], 1.6f, 0.8f, 0.9f, GREY);
            }
            for (int r = 0; r < 4; r++) add(4.5f, 0.9f, -4.5f + 3f * r, 0.8f, 1.8f, 0.8f, GREY);
            status = "Pick a cab to begin.";
        }

        private void unpair(int a) {
            int r = riderOf[a];
            if (r >= 0) cabOf[r] = -1;
            riderOf[a] = -1;
            nodes.get(a).tx = homeX[a];
            nodes.get(a).tz = homeZ[a];
        }

        private void paint() {
            links.clear();
            for (int a = 0; a < 4; a++) {
                paint(nodes.get(a), selected == a ? CYAN : (riderOf[a] >= 0 ? GOLD : GREY));
                if (riderOf[a] >= 0) link(a, 4 + riderOf[a], GOLD);
            }
            for (int r = 0; r < 4; r++) paint(nodes.get(4 + r), cabOf[r] >= 0 ? GOLD : GREY);
        }

        @Override public void tap(int i) {
            if (won) return;
            if (i < 4) {
                if (riderOf[i] >= 0) {
                    unpair(i);
                    status = CABS[i] + " is back at the depot.";
                } else {
                    selected = (selected == i) ? -1 : i;
                    status = selected < 0 ? "Pick a cab to begin." : CABS[i] + " is free. Now tap a rider.";
                }
            } else {
                int r = i - 4;
                if (cabOf[r] >= 0) {
                    unpair(cabOf[r]);
                    status = RIDERS[r] + " is waiting again.";
                } else if (selected < 0) {
                    status = "Pick a cab first.";
                    flash(i);
                    return;
                } else if (!compat[selected][r]) {
                    status = CABS[selected] + " is " + MINUTES[selected][r] + " minutes away from " + RIDERS[r]
                             + ". Too far.";
                    flash(i);
                    return;
                } else {
                    riderOf[selected] = r;
                    cabOf[r] = selected;
                    Node cab = nodes.get(selected), rider = nodes.get(i);
                    cab.tx = rider.x - 1.4f;
                    cab.tz = rider.z;
                    status = CABS[selected] + " is on the way to " + RIDERS[r] + " (" + MINUTES[selected][r] + " min).";
                    selected = -1;
                }
            }
            int count = 0;
            for (int c : cabOf) if (c >= 0) count++;
            if (count == max) {
                won = true;
                status = "Every rider that can be reached is on the way: " + count + " dispatched!";
            }
            paint();
        }
    }

    // ------------------------------------ level 5: kitchen (topological sort)

    static final class KitchenScene extends Scene {
        private static final String[] NAMES = {"Chop", "Sauce", "Rice", "Sear", "Plate"};
        private static final int[][] PRE = {{}, {0}, {0}, {1, 2}, {3}};
        private static final float[][] POS = {{-4, 0, -4}, {-2, 0, -1}, {2, 0, -1}, {0, 0, 2}, {0, 0, 5}};
        private final boolean[] done = new boolean[5];
        private final String order;

        KitchenScene() {
            super("Dinner Rush  ·  Topological sort",
                  "Dinner service. Each dish needs its prep first: sauce and rice need the chopping, "
                  + "searing needs both, and plating comes last. Tap a station to cook it. A station "
                  + "started too early burns and the pan turns red.");
            for (int i = 0; i < 5; i++) add(POS[i][0], 0.5f, POS[i][2], 2.4f, 1.0f, 1.8f, GREY);
            for (int i = 0; i < 5; i++)
                for (int p : PRE[i]) link(p, i, DIM);
            List<List<Integer>> adj = new ArrayList<>();
            for (int i = 0; i < 5; i++) adj.add(new ArrayList<>());
            for (int i = 0; i < 5; i++)
                for (int p : PRE[i]) adj.get(p).add(i);
            List<Integer> topo = TopologicalSort.sort(5, adj);
            StringBuilder sb = new StringBuilder();
            for (int i = 0; i < topo.size(); i++) {
                if (i > 0) sb.append(" > ");
                sb.append(NAMES[topo.get(i)]);
            }
            order = sb.toString();
            status = "Ready to cook: " + readyNames() + ".";
        }

        private String readyNames() {
            StringBuilder sb = new StringBuilder();
            for (int i = 0; i < 5; i++) {
                if (done[i] || !allDone(i)) continue;
                if (sb.length() > 0) sb.append(", ");
                sb.append(NAMES[i]);
            }
            return sb.length() == 0 ? "nothing" : sb.toString();
        }

        private boolean allDone(int i) {
            for (int p : PRE[i]) if (!done[p]) return false;
            return true;
        }

        @Override public void tap(int i) {
            if (won) return;
            if (done[i]) {
                status = NAMES[i] + " is already cooked.";
                return;
            }
            StringBuilder missing = new StringBuilder();
            for (int p : PRE[i]) {
                if (!done[p]) {
                    if (missing.length() > 0) missing.append(", ");
                    missing.append(NAMES[p]);
                }
            }
            if (missing.length() > 0) {
                status = NAMES[i] + " burns! It needs " + missing + " first.";
                flash(i);
                return;
            }
            done[i] = true;
            paint(nodes.get(i), GREEN);
            lift(nodes.get(i), 0.9f);
            int count = 0;
            for (boolean b : done) if (b) count++;
            if (count == 5) {
                won = true;
                status = "Service done. Cooking order: " + order + ".";
            } else {
                status = NAMES[i] + " is ready. Next up: " + readyNames() + ".";
            }
        }
    }

    // --------------------------- level 6: one-way town (Kosaraju SCC)

    static final class OneWayTownScene extends Scene {
        private static final String[] NAMES = {"Mill Street", "Harbour", "Old Town", "Hilltop", "Campus", "Airport"};
        private static final int[][] EDGES = {{0, 1}, {1, 0}, {1, 2}, {2, 3}, {3, 2}, {3, 4}, {4, 5}, {5, 4}};
        private static final float[][] PALETTE = {GREY, CYAN, GOLD, GREEN, MAGENTA};
        private final int[] group = new int[6];
        private final int[] comp = new int[6];

        OneWayTownScene() {
            super("One-Way Town  ·  Kosaraju SCC",
                  "Each street is one-way. Group the districts into loops: inside a loop you can drive "
                  + "from any district to any other and back again. Tap a district to cycle its loop "
                  + "colour. Sort all six.");
            List<List<Integer>> adj = new ArrayList<>();
            for (int i = 0; i < 6; i++) adj.add(new ArrayList<>());
            for (int[] e : EDGES) adj.get(e[0]).add(e[1]);
            List<List<Integer>> sccs = KosarajuSCC.findSCCs(6, adj);
            for (int c = 0; c < sccs.size(); c++)
                for (int v : sccs.get(c)) comp[v] = c;
            for (int i = 0; i < 6; i++) {
                double a = i * Math.PI / 3.0;
                add((float) (5.0 * Math.cos(a)), 1.0f, (float) (5.0 * Math.sin(a)), 1.8f, 2.0f, 1.8f, GREY);
            }
            for (int[] e : EDGES) link(e[0], e[1], DIM);
            status = "Sorted 0/6 districts.";
        }

        @Override public void tap(int i) {
            if (won) return;
            group[i] = (group[i] + 1) % PALETTE.length;
            paint(nodes.get(i), PALETTE[group[i]]);
            int assigned = 0;
            for (int g : group) if (g != 0) assigned++;
            boolean mismatch = false;
            for (int a = 0; a < 6 && !mismatch; a++)
                for (int b = a + 1; b < 6; b++) {
                    boolean same = group[a] != 0 && group[a] == group[b];
                    boolean sameScc = comp[a] == comp[b];
                    if (same != sameScc) { mismatch = true; break; }
                }
            if (assigned == 6 && !mismatch) {
                won = true;
                status = "Every loop checks out. Traffic can flow again!";
            } else if (assigned < 6) {
                status = "Sorted " + assigned + "/6 districts. " + NAMES[i] + " is in loop " + group[i] + ".";
            } else {
                status = "All districts are in a loop, but one loop is wrong. Check which streets lead back.";
                flash(i);
            }
        }
    }

    // --------------------------------- level 7: trading desk (max subarray)

    static final class TradingScene extends Scene {
        private static final int[] DAILY = {-2, 1, -3, 4, -1, 2, 1, -5, 4};
        private final int best;
        private int start = -1, end = -1;

        TradingScene() {
            super("Trading Desk  ·  Maximum subarray",
                  "Nine trading days, each bar is the day's gain or loss. Find the run of consecutive days "
                  + "that makes the most money. Tap a day to buy, then a later day to sell. Tap again to "
                  + "start over.");
            best = ResourceMarket.maxSubarraySum(DAILY);
            for (int i = 0; i < DAILY.length; i++) {
                float h = 0.5f + Math.abs(DAILY[i]) * 0.55f;
                add((i - 4) * 1.6f, 0.2f + h / 2f, 0f, 1.2f, h, 1.2f, DAILY[i] >= 0 ? GREEN : RED);
            }
            status = "Tap a day to buy.";
        }

        @Override public void tap(int i) {
            if (won) return;
            if (start < 0 || end >= 0) {
                start = i;
                end = -1;
                paintRange();
                status = "Bought on day " + (i + 1) + ". Now tap the day to sell.";
                return;
            }
            if (i < start) {
                status = "You can only sell on or after the day you bought.";
                flash(i);
                return;
            }
            end = i;
            int sum = 0;
            for (int k = start; k <= end; k++) sum += DAILY[k];
            paintRange();
            if (sum == best) {
                won = true;
                status = "Best run: days " + (start + 1) + " to " + (end + 1) + ", profit " + sum + ". Well traded!";
            } else {
                status = "Days " + (start + 1) + " to " + (end + 1) + " profit " + sum + ". Try another run.";
            }
        }

        private void paintRange() {
            for (int i = 0; i < DAILY.length; i++) {
                boolean inRange = start >= 0 && i >= start && (end < 0 ? i == start : i <= end);
                paint(nodes.get(i), inRange ? GOLD : (DAILY[i] >= 0 ? GREEN : RED));
                nodes.get(i).pulse = (i == start);
            }
        }
    }

    // ------------------------ level 8: cinema programming (activity selection)

    static final class CinemaScene extends Scene {
        private static final String[] NAMES = {"Survey", "Core", "Dust", "Solar", "Dig", "Lab", "Ice", "Radio", "Relay", "Drill", "Return"};
        private static final int[][] SPAN = {{1, 4}, {3, 5}, {0, 6}, {5, 7}, {3, 8}, {5, 9}, {6, 10}, {8, 11}, {8, 12}, {2, 13}, {12, 14}};
        private final boolean[] selected = new boolean[SPAN.length];
        private final int optimum;

        CinemaScene() {
            super("Cinema Night  ·  Activity selection",
                  "One screen, many films, one evening. Each film runs from its start to its end time. Two "
                  + "films can't play at the same time. Tap a film to schedule it, tap again to drop it. "
                  + "Fit in as many as you can.");
            List<ActivitySelection.Activity> acts = new ArrayList<>();
            for (int[] s : SPAN) acts.add(new ActivitySelection.Activity(s[0], s[1]));
            optimum = ActivitySelection.selectActivities(new ArrayList<>(acts)).size();
            for (int i = 0; i < SPAN.length; i++) {
                float mid = (SPAN[i][0] + SPAN[i][1]) / 2f;
                float len = SPAN[i][1] - SPAN[i][0];
                add((mid - 7f) * 0.7f, 0.25f, i * 0.9f - 4.5f, len * 0.7f, 0.5f, 0.6f, GREY);
            }
            status = "No films scheduled yet.";
        }

        private boolean overlaps(int i, int j) {
            return SPAN[i][0] < SPAN[j][1] && SPAN[j][0] < SPAN[i][1];
        }

        @Override public void tap(int i) {
            if (won) return;
            if (selected[i]) {
                selected[i] = false;
            } else {
                for (int j = 0; j < SPAN.length; j++) {
                    if (selected[j] && overlaps(i, j)) {
                        status = NAMES[i] + " clashes with " + NAMES[j] + " on the same screen.";
                        flash(i);
                        return;
                    }
                }
                selected[i] = true;
            }
            int count = 0;
            for (int k = 0; k < SPAN.length; k++) {
                paint(nodes.get(k), selected[k] ? GOLD : GREY);
                lift(nodes.get(k), selected[k] ? 1.0f : 0.25f);
                if (selected[k]) count++;
            }
            if (count == optimum) {
                won = true;
                status = "Full programme: " + count + " films, none clashing. The most the screen can show!";
            } else {
                status = count + " film(s) scheduled.";
            }
        }
    }

    // ------------------------------------- level 9: solar farm (N-Queens)

    static final class SolarFarmScene extends Scene {
        private static final int N = 6;
        private final int[] panelCol = new int[N];

        SolarFarmScene() {
            super("Solar Farm  ·  N-Queens",
                  "Place one solar panel in each row of this " + N + "x" + N + " field. No two panels may share "
                  + "a column or a diagonal, or they shade each other. There are "
                  + NQueens.solveNQueens(N).size() + " working layouts. Tap a plot to place or remove a panel.");
            for (int i = 0; i < N; i++) panelCol[i] = -1;
            for (int r = 0; r < N; r++)
                for (int c = 0; c < N; c++) {
                    float[] col = ((r + c) % 2 == 0) ? CHECK_A : CHECK_B;
                    add((c - 2.5f) * 1.3f, 0.1f, (r - 2.5f) * 1.3f, 1.2f, 0.2f, 1.2f, col);
                }
            status = "Panels placed: 0/" + N + ".";
        }

        private boolean[] conflicted() {
            boolean[] bad = new boolean[N];
            for (int r1 = 0; r1 < N; r1++)
                for (int r2 = r1 + 1; r2 < N; r2++) {
                    if (panelCol[r1] < 0 || panelCol[r2] < 0) continue;
                    int c1 = panelCol[r1], c2 = panelCol[r2];
                    if (c1 == c2 || Math.abs(c1 - c2) == Math.abs(r1 - r2)) {
                        bad[r1] = true;
                        bad[r2] = true;
                    }
                }
            return bad;
        }

        private void paint() {
            boolean[] bad = conflicted();
            for (int r = 0; r < N; r++)
                for (int c = 0; c < N; c++) {
                    Node n = nodes.get(r * N + c);
                    if (panelCol[r] == c) {
                        n.sy = 1.8f;
                        n.ty = 0.9f;
                        paint(n, bad[r] ? RED : GOLD);
                        n.pulse = true;
                    } else {
                        n.sy = 0.2f;
                        n.ty = 0.1f;
                        n.pulse = false;
                        paint(n, ((r + c) % 2 == 0) ? CHECK_A : CHECK_B);
                    }
                }
        }

        @Override public void tap(int i) {
            if (won) return;
            int r = i / N, c = i % N;
            if (panelCol[r] == c) {
                panelCol[r] = -1;
            } else {
                panelCol[r] = c;
            }
            int placed = 0, pairs = 0;
            for (int r1 = 0; r1 < N; r1++) {
                if (panelCol[r1] >= 0) placed++;
                for (int r2 = r1 + 1; r2 < N; r2++) {
                    if (panelCol[r1] < 0 || panelCol[r2] < 0) continue;
                    int c1 = panelCol[r1], c2 = panelCol[r2];
                    if (c1 == c2 || Math.abs(c1 - c2) == Math.abs(r1 - r2)) pairs++;
                }
            }
            paint();
            if (placed == N && pairs == 0) {
                won = true;
                status = "All " + N + " panels placed with no shading. The farm is online!";
            } else {
                status = "Panels placed: " + placed + "/" + N + ". Shading pairs: " + pairs + ".";
            }
        }
    }

    // ------------------------------- level 10: telegraph (Huffman coding)

    static final class TelegraphScene extends Scene {
        private static final String MESSAGE = "SOS MARS";
        private final List<Integer> freq = new ArrayList<>();
        private final List<Boolean> alive = new ArrayList<>();
        private final List<Integer> depth = new ArrayList<>();
        private final List<String> labels = new ArrayList<>();
        private int selected = -1;

        TelegraphScene() {
            super("The Telegraph  ·  Huffman coding",
                  "Only a few clicks per minute can go down the wire, so the operator builds shorter codes "
                  + "for common letters. Merge the two rarest pieces into one code tree, step by step. Tap a "
                  + "piece, then its partner. Only the two rarest may merge. Finish with one tree.");
            Map<Character, Integer> counts = new LinkedHashMap<>();
            for (char ch : MESSAGE.toCharArray()) counts.put(ch, counts.getOrDefault(ch, 0) + 1);
            int n = counts.size(), i = 0;
            for (Map.Entry<Character, Integer> e : counts.entrySet()) {
                int f = e.getValue();
                float x = (i - (n - 1) / 2f) * 2.2f;
                float sy = 0.5f + f * 0.5f;
                add(x, sy / 2f, 0f, 1.2f, sy, 1.2f, CYAN);
                freq.add(f);
                alive.add(true);
                depth.add(0);
                labels.add(e.getKey() == ' ' ? "space" : String.valueOf(e.getKey()));
                i++;
            }
            status = "Letters on the wire: " + n + ". Tap two pieces to merge.";
        }

        private void paintAll() {
            for (int i = 0; i < nodes.size(); i++) {
                float[] c = !alive.get(i) ? DIM : (i == selected ? GOLD : (depth.get(i) == 0 ? CYAN : GREEN));
                paint(nodes.get(i), c);
            }
        }

        @Override public void tap(int i) {
            if (won) return;
            if (!alive.get(i)) {
                status = "That piece is already part of a code.";
                return;
            }
            if (selected < 0) {
                selected = i;
                paintAll();
                status = "Picked " + labels.get(i) + " (sent " + freq.get(i) + " times). Tap its partner.";
                return;
            }
            if (i == selected) {
                selected = -1;
                paintAll();
                status = "Selection cleared.";
                return;
            }
            int a = selected, b = i;
            int min1 = Integer.MAX_VALUE, min2 = Integer.MAX_VALUE;
            for (int k = 0; k < alive.size(); k++) {
                if (!alive.get(k)) continue;
                int f = freq.get(k);
                if (f < min1) { min2 = min1; min1 = f; }
                else if (f < min2) { min2 = f; }
            }
            int fa = freq.get(a), fb = freq.get(b);
            boolean valid = (fa == min1 && fb == min2) || (fa == min2 && fb == min1);
            selected = -1;
            if (!valid) {
                flash(a);
                flash(b);
                paintAll();
                status = "Not the two rarest. Merge the two lightest weights first.";
                return;
            }
            int d = 1 + Math.max(depth.get(a), depth.get(b));
            float x = (nodes.get(a).x + nodes.get(b).x) / 2f;
            int parent = nodes.size();
            Node p = add(x, 6f, 0f, 1.2f, 0.7f, 1.2f, GOLD);
            p.ty = 2.4f + 1.6f * (d - 1);
            freq.add(fa + fb);
            alive.set(a, false);
            alive.set(b, false);
            alive.add(true);
            depth.add(d);
            labels.add("(" + labels.get(a) + "+" + labels.get(b) + ")");
            link(parent, a, DIM);
            link(parent, b, DIM);
            int remaining = 0;
            for (boolean v : alive) if (v) remaining++;
            paintAll();
            if (remaining == 1) {
                won = true;
                int bits = 0;
                Map<Character, String> codes = HuffmanCoding.buildHuffmanCodes(MESSAGE);
                for (char ch : MESSAGE.toCharArray()) bits += codes.get(ch).length();
                status = "Code tree complete. The message now takes " + bits + " bits instead of " + MESSAGE.length() * 8 + ".";
            } else {
                status = "Joined into a code of weight " + (fa + fb) + ". " + remaining + " pieces left.";
            }
        }
    }
}
