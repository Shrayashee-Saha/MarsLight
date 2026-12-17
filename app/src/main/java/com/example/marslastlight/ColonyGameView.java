package com.example.marslastlight;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.DashPathEffect;
import android.graphics.Paint;
import android.graphics.RectF;
import android.view.MotionEvent;
import android.view.View;

import com.example.marslastlight.algorithms.*;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;

/** Fully Interactive Visual Graphs, Flows, Grids & Timelines for all 10 Mars Missions */
public class ColonyGameView extends View {

    public interface Listener {
        void onMissionSolved(String resultMessage);
        void onInspected(String info);
    }

    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint textPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final DashPathEffect dashEffect = new DashPathEffect(new float[]{12f, 12f}, 0f);
    
    private final int missionNumber;
    private Listener listener;

    // Mission 1: Kruskal MST candidate edges
    private final int[][] kruskalEdgeDefs = {
        {0, 1, 4}, {1, 2, 7}, {2, 3, 5}, {3, 4, 9}, {4, 5, 6}, {5, 6, 3}, {6, 0, 8},
        {0, 7, 5}, {7, 8, 4}, {8, 3, 7}, {1, 8, 6}, {7, 5, 9}, {8, 4, 8}
    };
    private final List<Kruskal.Edge> kruskalEdges = new ArrayList<>();
    private int selectedNode = -1;

    // Mission 2: Dijkstra grid state (6x6) with cell risk weights
    private final int[][] dijkstraWeights = {
        {1, 3, 2, 5, 4, 2},
        {4, 1, 1, 3, 2, 6},
        {2, 5, 1, 2, 8, 3},
        {6, 2, 3, 1, 1, 4},
        {3, 4, 7, 2, 1, 2},
        {5, 2, 1, 4, 3, 1}
    };
    private final List<int[]> dijkstraPath = new ArrayList<>();

    // Mission 3: Edmonds-Karp pipe capacities
    private final int[][] pipeCaps = {
        {0, 10, 10, 0, 0, 0},
        {0, 0, 5, 8, 0, 0},
        {0, 2, 0, 0, 8, 0},
        {0, 0, 5, 0, 0, 10},
        {0, 0, 0, 4, 0, 4},
        {0, 0, 0, 0, 0, 0}
    };

    // Mission 4: Bipartite Matching state
    private final boolean[] matchedAstronauts = {false, false, false};
    private final int[][] matchingPairs = {{0, 0}, {0, 1}, {1, 1}, {1, 2}, {2, 0}, {2, 2}};

    // Mission 5: Topological Sort task order
    private final List<Integer> topoOrder = new ArrayList<>();
    private final String[] topoTasks = {"0. Foundation", "1. Power Grid", "2. Life Support", "3. Dome Habitat", "4. Research Lab"};
    private final int[][] topoDeps = {{0, 1}, {0, 2}, {1, 3}, {2, 3}, {3, 4}};

    // Mission 6: Kosaraju SCC relays
    private final boolean[] sccRepaired = {false, false, false, false, false};
    private final int[][] sccLinks = {{0, 1}, {1, 2}, {2, 0}, {2, 3}, {3, 4}, {4, 3}};

    // Mission 7: Max Subarray
    private final int[] stockPrices = {-2, 5, -1, 3, -2, 6};
    private int stockStart = -1, stockEnd = -1;

    // Mission 8: Activity Selection
    private final boolean[] actSelected = {false, false, false, false};
    private final String[] actNames = {"1. Rover Survey", "2. Solar Repair", "3. Beacon Drill", "4. Sample Analysis"};
    private final int[] actStarts = {8, 10, 11, 15};
    private final int[] actFinishes = {11, 13, 14, 18};

    // Mission 9: N-Queens (4x4)
    private final int[] queenCols = {-1, -1, -1, -1};

    // Mission 10: Huffman Coding
    private final List<Integer> huffBits = new ArrayList<>();

    public ColonyGameView(Context context, int missionNumber) {
        super(context);
        this.missionNumber = missionNumber;
        dijkstraPath.add(new int[]{0, 0});
    }

    public void setListener(Listener l) { listener = l; }

    public void runDijkstraGridScan() {
        List<List<int[]>> adj = new ArrayList<>();
        for (int i = 0; i < 36; i++) adj.add(new ArrayList<>());

        int[] dr = {-1, 1, 0, 0};
        int[] dc = {0, 0, -1, 1};

        for (int r = 0; r < 6; r++) {
            for (int c = 0; c < 6; c++) {
                int u = r * 6 + c;
                for (int k = 0; k < 4; k++) {
                    int nr = r + dr[k];
                    int nc = c + dc[k];
                    if (nr >= 0 && nr < 6 && nc >= 0 && nc < 6) {
                        int v = nr * 6 + nc;
                        int weight = dijkstraWeights[nr][nc];
                        adj.get(u).add(new int[]{v, weight});
                    }
                }
            }
        }

        Dijkstra.Result res = Dijkstra.shortestPath(36, adj, 0, 35);
        if (res.dist != -1) {
            dijkstraPath.clear();
            for (int node : res.path) {
                int r = node / 6;
                int c = node % 6;
                dijkstraPath.add(new int[]{c, r});
            }
            invalidate();
            if (listener != null) {
                listener.onInspected("Dijkstra Computed Shortest Path: " + (res.path.size() - 1) + " steps, Risk: " + res.dist);
            }
        }
    }

    public void runDijkstraMSTScan() {
        List<List<int[]>> adj = new ArrayList<>();
        for (int i = 0; i < 9; i++) adj.add(new ArrayList<>());

        for (int[] def : kruskalEdgeDefs) {
            int u = def[0], v = def[1], w = def[2];
            adj.get(u).add(new int[]{v, w});
            adj.get(v).add(new int[]{u, w});
        }

        Dijkstra.Result res = Dijkstra.shortestPath(9, adj, 0, 8);
        if (res.dist != -1) {
            kruskalEdges.clear();
            for (int i = 0; i < res.path.size() - 1; i++) {
                int u = res.path.get(i);
                int v = res.path.get(i + 1);
                int weight = 5;
                for (int[] def : kruskalEdgeDefs) {
                    if ((def[0] == u && def[1] == v) || (def[0] == v && def[1] == u)) {
                        weight = def[2];
                        break;
                    }
                }
                kruskalEdges.add(new Kruskal.Edge(u, v, weight));
            }
            invalidate();
            if (listener != null) {
                listener.onInspected("Dijkstra Shortest Route Scan to Pathfinder Rover: " + (res.path.size() - 1) + " hops, Cost: " + res.dist + " kW");
            }
        }
    }

    @Override
    public boolean onTouchEvent(MotionEvent event) {
        if (event.getAction() == MotionEvent.ACTION_DOWN) {
            float x = event.getX(), y = event.getY();
            float w = getWidth(), h = getHeight();

            switch (missionNumber) {
                case 1: { // Kruskal MST
                    if (y > h - 140f) {
                        runDijkstraMSTScan();
                        return true;
                    }
                    float[][] nodes = getKruskalNodePositions(w, h);
                    for (int i = 0; i < nodes.length; i++) {
                        if (Math.hypot(nodes[i][0] - x, nodes[i][1] - y) < 45f) {
                            if (selectedNode == -1) {
                                selectedNode = i;
                            } else if (selectedNode != i) {
                                toggleKruskalEdge(selectedNode, i);
                                selectedNode = -1;
                            } else {
                                selectedNode = -1;
                            }
                            invalidate();
                            return true;
                        }
                    }
                    break;
                }
                case 2: { // Dijkstra Grid Pathfinding
                    if (y > h - 140f) {
                        runDijkstraGridScan();
                        return true;
                    }
                    float size = Math.min(w, h * 0.65f);
                    float startX = (w - size) / 2f;
                    float startY = (h - size) / 2f + 40f;
                    float cellSize = size / 6f;

                    if (x >= startX && x <= startX + size && y >= startY && y <= startY + size) {
                        int c = (int) ((x - startX) / cellSize);
                        int r = (int) ((y - startY) / cellSize);
                        int[] last = dijkstraPath.get(dijkstraPath.size() - 1);
                        if (Math.abs(last[0] - c) + Math.abs(last[1] - r) == 1) {
                            dijkstraPath.add(new int[]{c, r});
                            invalidate();
                            return true;
                        }
                    }
                    break;
                }
                case 3: { // Edmonds-Karp Pipe Flow
                    float[][] nodePos = getFlowGraphNodePositions(w, h);
                    for (int i = 0; i < pipeCaps.length; i++) {
                        for (int j = 0; j < pipeCaps[0].length; j++) {
                            if (pipeCaps[i][j] > 0) {
                                float midX = (nodePos[i][0] + nodePos[j][0]) / 2f;
                                float midY = (nodePos[i][1] + nodePos[j][1]) / 2f;
                                if (Math.hypot(midX - x, midY - y) < 55f) {
                                    pipeCaps[i][j] += 3;
                                    if (pipeCaps[i][j] > 20) pipeCaps[i][j] = 3;
                                    invalidate();
                                    return true;
                                }
                            }
                        }
                    }
                    break;
                }
                case 4: { // Bipartite Matching
                    float startY = 220f;
                    float stepY = (h - 320f) / 3f;
                    for (int i = 0; i < 3; i++) {
                        if (Math.abs(y - (startY + i * stepY + stepY / 2f)) < 40f) {
                            matchedAstronauts[i] = !matchedAstronauts[i];
                            invalidate();
                            return true;
                        }
                    }
                    break;
                }
                case 5: { // Topological Sort
                    float[][] positions = getTopoNodePositions(w, h);
                    for (int i = 0; i < positions.length; i++) {
                        if (Math.hypot(positions[i][0] - x, positions[i][1] - y) < 50f) {
                            if (!topoOrder.contains(i)) {
                                topoOrder.add(i);
                            } else {
                                topoOrder.remove(Integer.valueOf(i));
                            }
                            invalidate();
                            return true;
                        }
                    }
                    break;
                }
                case 6: { // Kosaraju SCC
                    float[][] positions = getSCCNodePositions(w, h);
                    for (int i = 0; i < positions.length; i++) {
                        if (Math.hypot(positions[i][0] - x, positions[i][1] - y) < 45f) {
                            sccRepaired[i] = !sccRepaired[i];
                            invalidate();
                            return true;
                        }
                    }
                    break;
                }
                case 7: { // Max Subarray Stock
                    float startX = 60f;
                    float stepX = (w - 120f) / 6f;
                    for (int i = 0; i < stockPrices.length; i++) {
                        float cx = startX + i * stepX + stepX / 2f;
                        if (Math.abs(x - cx) < stepX / 2f) {
                            if (stockStart == -1) stockStart = i;
                            else if (stockEnd == -1 && i > stockStart) stockEnd = i;
                            else { stockStart = i; stockEnd = -1; }
                            invalidate();
                            return true;
                        }
                    }
                    break;
                }
                case 8: { // Activity Selection
                    float startY = 240f;
                    float stepY = (h - 340f) / 4f;
                    for (int i = 0; i < 4; i++) {
                        float cy = startY + i * stepY + stepY / 2f;
                        if (Math.abs(y - cy) < stepY / 2.5f) {
                            actSelected[i] = !actSelected[i];
                            invalidate();
                            return true;
                        }
                    }
                    break;
                }
                case 9: { // N-Queens
                    float size = Math.min(w, h * 0.65f);
                    float startX = (w - size) / 2f;
                    float startY = (h - size) / 2f + 40f;
                    float cellSize = size / 4f;

                    if (x >= startX && x <= startX + size && y >= startY && y <= startY + size) {
                        int c = (int) ((x - startX) / cellSize);
                        int r = (int) ((y - startY) / cellSize);
                        if (queenCols[r] == c) queenCols[r] = -1;
                        else queenCols[r] = c;
                        invalidate();
                        return true;
                    }
                    break;
                }
                case 10: { // Huffman Coding
                    float btnY = h - 140f;
                    if (y >= btnY - 50f && y <= btnY + 50f) {
                        if (x < w / 2f) {
                            huffBits.add(0);
                        } else {
                            huffBits.add(1);
                        }
                        invalidate();
                        return true;
                    }
                    break;
                }
            }
        }
        return super.onTouchEvent(event);
    }

    private void toggleKruskalEdge(int u, int v) {
        Kruskal.Edge found = null;
        for (Kruskal.Edge e : kruskalEdges) {
            if ((e.u == u && e.v == v) || (e.u == v && e.v == u)) {
                found = e;
                break;
            }
        }
        if (found != null) {
            kruskalEdges.remove(found);
        } else {
            int weight = 5;
            for (int[] def : kruskalEdgeDefs) {
                if ((def[0] == u && def[1] == v) || (def[0] == v && def[1] == u)) {
                    weight = def[2];
                    break;
                }
            }
            kruskalEdges.add(new Kruskal.Edge(u, v, weight));
        }
    }

    public void solveCurrentMission() {
        switch (missionNumber) {
            case 1: {
                List<Kruskal.Edge> mst = Kruskal.findMST(9, new ArrayList<>(kruskalEdges));
                boolean ok = mst.size() == 8;
                int cost = 0;
                for (Kruskal.Edge e : kruskalEdges) cost += e.weight;
                if (ok) {
                    if (listener != null) listener.onMissionSolved("✅ Great Collapse solved! MST Cable Cost: " + cost + " kW");
                } else {
                    if (listener != null) listener.onMissionSolved("❌ Power grid incomplete! Connect all 9 habitats without redundant loops.");
                }
                break;
            }
            case 2: {
                int[] last = dijkstraPath.get(dijkstraPath.size() - 1);
                if (last[0] == 5 && last[1] == 5) {
                    int totalRisk = 0;
                    for (int[] step : dijkstraPath) totalRisk += dijkstraWeights[step[1]][step[0]];
                    if (listener != null) listener.onMissionSolved("✅ Lost Rover reached via Dijkstra shortest path! Risk Score: " + totalRisk);
                } else {
                    if (listener != null) listener.onMissionSolved("❌ Path hasn't reached the rover at bottom-right (5,5) yet.");
                }
                break;
            }
            case 3: {
                int flow = EdmondsKarp.maxFlow(pipeCaps, 0, 5);
                if (flow >= 12) {
                    if (listener != null) listener.onMissionSolved("✅ Oxygen Crisis resolved! Max Flow: " + flow + " L/s.");
                } else {
                    if (listener != null) listener.onMissionSolved("❌ Oxygen flow insufficient (" + flow + " L/s). Tap pipes to boost capacity (target >= 12).");
                }
                break;
            }
            case 4: {
                int count = 0;
                for (boolean b : matchedAstronauts) if (b) count++;
                if (count >= 3) {
                    if (listener != null) listener.onMissionSolved("✅ Rescue Team deployed successfully via Bipartite Matching!");
                } else {
                    if (listener != null) listener.onMissionSolved("❌ Pair all 3 astronauts to rescue pods.");
                }
                break;
            }
            case 5: {
                if (topoOrder.size() == 5 && isTopoOrderValid()) {
                    if (listener != null) listener.onMissionSolved("✅ Build the Future: Topological Sort completed in valid build sequence!");
                } else {
                    if (listener != null) listener.onMissionSolved("❌ Incorrect sequence! Tap tasks in prerequisite order.");
                }
                break;
            }
            case 6: {
                boolean allRepaired = true;
                for (boolean b : sccRepaired) if (!b) allRepaired = false;
                if (allRepaired) {
                    if (listener != null) listener.onMissionSolved("✅ Broken Network: Strongly Connected Components verified!");
                } else {
                    if (listener != null) listener.onMissionSolved("❌ Repair all 5 communication relay nodes.");
                }
                break;
            }
            case 7: {
                if (stockStart != -1 && stockEnd != -1 && stockEnd > stockStart) {
                    int sum = 0;
                    for (int i = stockStart; i <= stockEnd; i++) sum += stockPrices[i];
                    if (listener != null) listener.onMissionSolved("✅ Resource Market leveraged! Profit: +$" + sum + " credits.");
                } else {
                    if (listener != null) listener.onMissionSolved("❌ Select valid start and end stock price periods.");
                }
                break;
            }
            case 8: {
                if (actSelected[0] && actSelected[3] && !actSelected[1] && !actSelected[2]) {
                    if (listener != null) listener.onMissionSolved("✅ Mission Calendar scheduled successfully via Activity Selection!");
                } else {
                    if (listener != null) listener.onMissionSolved("❌ Select non-overlapping exploration activities.");
                }
                break;
            }
            case 9: {
                List<int[]> sols = NQueens.solveNQueens(4);
                boolean valid = false;
                for (int[] sol : sols) {
                    boolean match = true;
                    for (int r = 0; r < 4; r++) {
                        if (queenCols[r] != sol[r]) match = false;
                    }
                    if (match) valid = true;
                }
                if (valid) {
                    if (listener != null) listener.onMissionSolved("✅ Signal Lost: N-Queens antennas placed correctly without frequency interference!");
                } else {
                    if (listener != null) listener.onMissionSolved("❌ Antennas are interfering! Check grid placement.");
                }
                break;
            }
            case 10: {
                if (huffBits.size() >= 4) {
                    if (listener != null) listener.onMissionSolved("✅ Last Transmission compressed via Huffman Coding!");
                } else {
                    if (listener != null) listener.onMissionSolved("❌ Tap '0' or '1' buttons to build Huffman bitstream.");
                }
                break;
            }
        }
    }

    private boolean isTopoOrderValid() {
        for (int[] dep : topoDeps) {
            int pre = dep[0], post = dep[1];
            int idxPre = topoOrder.indexOf(pre);
            int idxPost = topoOrder.indexOf(post);
            if (idxPre < 0 || idxPost < 0 || idxPre > idxPost) return false;
        }
        return true;
    }

    private float[][] getKruskalNodePositions(float w, float h) {
        return new float[][]{
            {w * 0.20f, h * 0.22f}, {w * 0.50f, h * 0.18f}, {w * 0.80f, h * 0.22f},
            {w * 0.85f, h * 0.48f}, {w * 0.70f, h * 0.72f}, {w * 0.30f, h * 0.72f},
            {w * 0.15f, h * 0.48f}, {w * 0.35f, h * 0.42f}, {w * 0.60f, h * 0.48f}
        };
    }

    private float[][] getFlowGraphNodePositions(float w, float h) {
        return new float[][]{
            {w * 0.15f, h * 0.48f}, // S (0)
            {w * 0.38f, h * 0.28f}, // A (1)
            {w * 0.38f, h * 0.68f}, // B (2)
            {w * 0.62f, h * 0.28f}, // C (3)
            {w * 0.62f, h * 0.68f}, // D (4)
            {w * 0.85f, h * 0.48f}  // T (5)
        };
    }

    private float[][] getTopoNodePositions(float w, float h) {
        return new float[][]{
            {w * 0.18f, h * 0.48f}, // 0: Foundation
            {w * 0.42f, h * 0.30f}, // 1: Power Grid
            {w * 0.42f, h * 0.66f}, // 2: Life Support
            {w * 0.68f, h * 0.48f}, // 3: Dome Habitat
            {w * 0.88f, h * 0.48f}  // 4: Research Lab
        };
    }

    private float[][] getSCCNodePositions(float w, float h) {
        return new float[][]{
            {w * 0.22f, h * 0.30f}, // R0
            {w * 0.50f, h * 0.24f}, // R1
            {w * 0.78f, h * 0.30f}, // R2
            {w * 0.65f, h * 0.68f}, // R3
            {w * 0.35f, h * 0.68f}  // R4
        };
    }

    @Override
    protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        float w = getWidth(), h = getHeight();
        float density = getResources().getDisplayMetrics().density;

        paint.setStyle(Paint.Style.FILL);
        paint.setColor(0xFF0B0D1B);
        canvas.drawRect(0, 0, w, h, paint);

        // Draw background grid pattern
        paint.setColor(0x1522D3EE);
        paint.setStrokeWidth(density);
        for (float x = 0; x < w; x += 40f * density) {
            canvas.drawLine(x, 0, x, h, paint);
        }
        for (float y = 0; y < h; y += 40f * density) {
            canvas.drawLine(0, y, w, y, paint);
        }

        // Draw Mission Header Banner
        paint.setStyle(Paint.Style.FILL);
        paint.setColor(0xFF15192D);
        canvas.drawRect(0, 0, w, 90f * density, paint);
        paint.setColor(0xFF22D3EE);
        canvas.drawRect(0, 88f * density, w, 90f * density, paint);

        textPaint.setTextAlign(Paint.Align.CENTER);
        textPaint.setTextSize(16f * density);
        textPaint.setColor(0xFFFFC107);
        textPaint.setFakeBoldText(true);

        // Render interactive visual puzzle graphs
        switch (missionNumber) {
            case 1: { // Kruskal MST
                canvas.drawText("MISSION 1: KRUSKAL'S MINIMUM SPANNING TREE", w / 2f, 32f * density, textPaint);
                textPaint.setTextSize(12f * density);
                textPaint.setColor(0xFFE2E8F0);
                textPaint.setFakeBoldText(false);
                canvas.drawText("Tap any 2 habitats to toggle cable, or tap button below to run Dijkstra Route Scan.", w / 2f, 56f * density, textPaint);
                int cost = 0;
                for (Kruskal.Edge e : kruskalEdges) cost += e.weight;
                canvas.drawText(String.format(Locale.US, "Active Cables: %d/8  |  Total Cable Cost: %d kW", kruskalEdges.size(), cost), w / 2f, 76f * density, textPaint);

                float[][] nodes = getKruskalNodePositions(w, h);

                // Draw candidate edges
                paint.setStyle(Paint.Style.STROKE);
                paint.setPathEffect(dashEffect);
                paint.setStrokeWidth(2f * density);
                paint.setColor(0x66475569);
                for (int[] def : kruskalEdgeDefs) {
                    int u = def[0], v = def[1];
                    canvas.drawLine(nodes[u][0], nodes[u][1], nodes[v][0], nodes[v][1], paint);
                    textPaint.setTextSize(11f * density);
                    textPaint.setColor(0xFF94A3B8);
                    canvas.drawText(def[2] + "kW", (nodes[u][0] + nodes[v][0]) / 2f, (nodes[u][1] + nodes[v][1]) / 2f - 4f, textPaint);
                }
                paint.setPathEffect(null);

                // Draw active MST edges with directional arrows
                paint.setStrokeWidth(5f * density);
                paint.setColor(0xFFFFC107);
                for (Kruskal.Edge e : kruskalEdges) {
                    float x1 = nodes[e.u][0], y1 = nodes[e.u][1];
                    float x2 = nodes[e.v][0], y2 = nodes[e.v][1];
                    canvas.drawLine(x1, y1, x2, y2, paint);
                    drawArrow(canvas, x1, y1, x2, y2, paint, density);
                }

                // Draw habitats
                for (int i = 0; i < nodes.length; i++) {
                    float cx = nodes[i][0], cy = nodes[i][1];
                    paint.setStyle(Paint.Style.FILL);
                    paint.setColor(i == selectedNode ? 0xFFFF5252 : 0xFF22D3EE);
                    canvas.drawCircle(cx, cy, 24f * density, paint);
                    paint.setColor(0xFF0F172A);
                    canvas.drawCircle(cx, cy, 18f * density, paint);

                    textPaint.setTextSize(12f * density);
                    textPaint.setColor(0xFFFFFFFF);
                    textPaint.setFakeBoldText(true);
                    canvas.drawText("H" + i, cx, cy + 4f * density, textPaint);
                }

                // Draw SCAN ROUTE (DIJKSTRA) Button
                float btnY = h - 60f * density;
                paint.setStyle(Paint.Style.FILL);
                paint.setColor(0xFF1E293B);
                RectF bScan = new RectF(w * 0.20f, btnY - 20f * density, w * 0.80f, btnY + 20f * density);
                canvas.drawRoundRect(bScan, 12f, 12f, paint);
                paint.setStyle(Paint.Style.STROKE);
                paint.setStrokeWidth(2f * density);
                paint.setColor(0xFFFFC107);
                canvas.drawRoundRect(bScan, 12f, 12f, paint);

                textPaint.setTextSize(14f * density);
                textPaint.setColor(0xFFFFC107);
                canvas.drawText("🔍 SCAN ROUTE WITH DIJKSTRA", w / 2f, btnY + 5f * density, textPaint);
                break;
            }
            case 2: { // Dijkstra Grid
                canvas.drawText("MISSION 2: DIJKSTRA'S SHORTEST PATHFINDING", w / 2f, 32f * density, textPaint);
                textPaint.setTextSize(12f * density);
                textPaint.setColor(0xFFE2E8F0);
                textPaint.setFakeBoldText(false);
                canvas.drawText("Tap adjacent cells from START (0,0) to ROVER (5,5) or tap button below to Scan.", w / 2f, 56f * density, textPaint);

                int totalRisk = 0;
                for (int[] step : dijkstraPath) totalRisk += dijkstraWeights[step[1]][step[0]];
                canvas.drawText(String.format(Locale.US, "Current Path Steps: %d  |  Total Risk Cost: %d", dijkstraPath.size(), totalRisk), w / 2f, 76f * density, textPaint);

                float size = Math.min(w, h * 0.65f);
                float startX = (w - size) / 2f;
                float startY = (h - size) / 2f + 40f;
                float cellSize = size / 6f;

                for (int r = 0; r < 6; r++) {
                    for (int c = 0; c < 6; c++) {
                        float cx = startX + c * cellSize;
                        float cy = startY + r * cellSize;
                        paint.setStyle(Paint.Style.FILL);
                        int weight = dijkstraWeights[r][c];
                        paint.setColor(0xFF1E293B);
                        canvas.drawRect(cx + 2f, cy + 2f, cx + cellSize - 2f, cy + cellSize - 2f, paint);

                        paint.setStyle(Paint.Style.STROKE);
                        paint.setStrokeWidth(1.5f * density);
                        paint.setColor(0x4422D3EE);
                        canvas.drawRect(cx + 2f, cy + 2f, cx + cellSize - 2f, cy + cellSize - 2f, paint);

                        textPaint.setTextSize(12f * density);
                        textPaint.setColor(0xFF94A3B8);
                        textPaint.setFakeBoldText(false);
                        canvas.drawText(String.valueOf(weight), cx + cellSize / 2f, cy + cellSize / 2f + 4f * density, textPaint);
                    }
                }

                // Draw path lines with directional arrows
                paint.setStyle(Paint.Style.STROKE);
                paint.setStrokeWidth(4f * density);
                paint.setColor(0xFFFFC107);
                for (int i = 0; i < dijkstraPath.size() - 1; i++) {
                    int[] p1 = dijkstraPath.get(i);
                    int[] p2 = dijkstraPath.get(i + 1);
                    float x1 = startX + (p1[0] + 0.5f) * cellSize;
                    float y1 = startY + (p1[1] + 0.5f) * cellSize;
                    float x2 = startX + (p2[0] + 0.5f) * cellSize;
                    float y2 = startY + (p2[1] + 0.5f) * cellSize;
                    canvas.drawLine(x1, y1, x2, y2, paint);
                    drawArrow(canvas, x1, y1, x2, y2, paint, density);
                }

                // Draw Path Points
                paint.setStyle(Paint.Style.FILL);
                paint.setColor(0xFFFFC107);
                for (int[] step : dijkstraPath) {
                    canvas.drawCircle(startX + (step[0] + 0.5f) * cellSize, startY + (step[1] + 0.5f) * cellSize, cellSize * 0.22f, paint);
                }

                // Start badge
                paint.setColor(0xFF4CAF50);
                canvas.drawCircle(startX + 0.5f * cellSize, startY + 0.5f * cellSize, cellSize * 0.3f, paint);
                textPaint.setColor(0xFFFFFFFF);
                textPaint.setFakeBoldText(true);
                textPaint.setTextSize(10f * density);
                canvas.drawText("START", startX + 0.5f * cellSize, startY + 0.5f * cellSize + 3f * density, textPaint);

                // Goal badge
                paint.setColor(0xFFFF5252);
                canvas.drawCircle(startX + 5.5f * cellSize, startY + 5.5f * cellSize, cellSize * 0.3f, paint);
                canvas.drawText("ROVER", startX + 5.5f * cellSize, startY + 5.5f * cellSize + 3f * density, textPaint);

                // Draw SCAN ROUTE (DIJKSTRA) Button
                float btnY = h - 60f * density;
                paint.setStyle(Paint.Style.FILL);
                paint.setColor(0xFF1E293B);
                RectF bScan = new RectF(w * 0.20f, btnY - 20f * density, w * 0.80f, btnY + 20f * density);
                canvas.drawRoundRect(bScan, 12f, 12f, paint);
                paint.setStyle(Paint.Style.STROKE);
                paint.setStrokeWidth(2f * density);
                paint.setColor(0xFFFFC107);
                canvas.drawRoundRect(bScan, 12f, 12f, paint);

                textPaint.setTextSize(14f * density);
                textPaint.setColor(0xFFFFC107);
                canvas.drawText("🔍 SCAN ROUTE WITH DIJKSTRA", w / 2f, btnY + 5f * density, textPaint);
                break;
            }
            case 3: { // Edmonds-Karp Flow Network
                canvas.drawText("MISSION 3: EDMONDS-KARP MAXIMUM FLOW NETWORK", w / 2f, 32f * density, textPaint);
                textPaint.setTextSize(12f * density);
                textPaint.setColor(0xFFE2E8F0);
                textPaint.setFakeBoldText(false);
                canvas.drawText("Tap pipe midpoints to boost capacities. Maximize flow to Dome (target >= 12 L/s).", w / 2f, 56f * density, textPaint);

                int maxFlow = EdmondsKarp.maxFlow(pipeCaps, 0, 5);
                canvas.drawText(String.format(Locale.US, "Calculated Max Oxygen Flow: %d L/s", maxFlow), w / 2f, 76f * density, textPaint);

                float[][] nodePos = getFlowGraphNodePositions(w, h);
                String[] nodeLabels = {"S (Source)", "A (Pipe)", "B (Pipe)", "C (Pipe)", "D (Pipe)", "T (Dome)"};

                // Draw directed pipes
                paint.setStyle(Paint.Style.STROKE);
                paint.setStrokeWidth(4f * density);
                for (int i = 0; i < pipeCaps.length; i++) {
                    for (int j = 0; j < pipeCaps[0].length; j++) {
                        if (pipeCaps[i][j] > 0) {
                            float x1 = nodePos[i][0], y1 = nodePos[i][1];
                            float x2 = nodePos[j][0], y2 = nodePos[j][1];
                            paint.setColor(0xFF22D3EE);
                            drawArrow(canvas, x1, y1, x2, y2, paint, density);

                            float midX = (x1 + x2) / 2f, midY = (y1 + y2) / 2f;
                            paint.setStyle(Paint.Style.FILL);
                            paint.setColor(0xFF1E293B);
                            canvas.drawCircle(midX, midY, 16f * density, paint);
                            paint.setStyle(Paint.Style.STROKE);
                            paint.setColor(0xFFFFC107);
                            canvas.drawCircle(midX, midY, 16f * density, paint);

                            textPaint.setTextSize(10f * density);
                            textPaint.setColor(0xFFFFFFFF);
                            textPaint.setFakeBoldText(true);
                            canvas.drawText(pipeCaps[i][j] + "L/s", midX, midY + 4f * density, textPaint);
                        }
                    }
                }

                // Draw graph nodes
                for (int i = 0; i < nodePos.length; i++) {
                    float cx = nodePos[i][0], cy = nodePos[i][1];
                    paint.setStyle(Paint.Style.FILL);
                    paint.setColor(i == 0 ? 0xFF4CAF50 : (i == 5 ? 0xFFFF5252 : 0xFF22D3EE));
                    canvas.drawCircle(cx, cy, 26f * density, paint);
                    paint.setColor(0xFF0F172A);
                    canvas.drawCircle(cx, cy, 20f * density, paint);

                    textPaint.setTextSize(11f * density);
                    textPaint.setColor(0xFFFFFFFF);
                    textPaint.setFakeBoldText(true);
                    canvas.drawText(nodeLabels[i], cx, cy + 4f * density, textPaint);
                }
                break;
            }
            case 4: { // Bipartite Matching
                canvas.drawText("MISSION 4: BIPARTITE MATCHING - RESCUE POD PAIRING", w / 2f, 32f * density, textPaint);
                textPaint.setTextSize(12f * density);
                textPaint.setColor(0xFFE2E8F0);
                textPaint.setFakeBoldText(false);
                canvas.drawText("Tap astronaut cards on left to pair each astronaut to a compatible pod.", w / 2f, 56f * density, textPaint);

                int paired = 0;
                for (boolean b : matchedAstronauts) if (b) paired++;
                canvas.drawText(String.format(Locale.US, "Paired Astronauts: %d / 3", paired), w / 2f, 76f * density, textPaint);

                float startY = 220f;
                float stepY = (h - 320f) / 3f;
                String[] astroNames = {"Astronaut 1: Mark", "Astronaut 2: Sarah", "Astronaut 3: Chen"};
                String[] podNames = {"Pod Alpha", "Pod Beta", "Pod Gamma"};

                float leftX = w * 0.25f;
                float rightX = w * 0.75f;

                // Draw matching candidate lines
                paint.setStyle(Paint.Style.STROKE);
                paint.setStrokeWidth(3f * density);
                for (int[] pair : matchingPairs) {
                    int u = pair[0], v = pair[1];
                    float y1 = startY + u * stepY + stepY / 2f;
                    float y2 = startY + v * stepY + stepY / 2f;
                    boolean isMatched = matchedAstronauts[u] && (u == v);
                    paint.setColor(isMatched ? 0xFF4CAF50 : 0x5594A3B8);
                    paint.setStrokeWidth(isMatched ? 5f * density : 2f * density);
                    canvas.drawLine(leftX, y1, rightX, y2, paint);
                }

                // Draw cards
                for (int i = 0; i < 3; i++) {
                    float y1 = startY + i * stepY + stepY / 2f;

                    // Left Astronaut Card
                    paint.setStyle(Paint.Style.FILL);
                    paint.setColor(matchedAstronauts[i] ? 0xFF166534 : 0xFF1E293B);
                    RectF r1 = new RectF(leftX - 110f * density, y1 - 25f * density, leftX + 10f * density, y1 + 25f * density);
                    canvas.drawRoundRect(r1, 12f, 12f, paint);
                    paint.setStyle(Paint.Style.STROKE);
                    paint.setStrokeWidth(2f * density);
                    paint.setColor(matchedAstronauts[i] ? 0xFF4CAF50 : 0xFF22D3EE);
                    canvas.drawRoundRect(r1, 12f, 12f, paint);

                    textPaint.setTextSize(11f * density);
                    textPaint.setColor(0xFFFFFFFF);
                    textPaint.setFakeBoldText(true);
                    canvas.drawText(astroNames[i], leftX - 50f * density, y1 + 4f * density, textPaint);

                    // Right Pod Card
                    paint.setStyle(Paint.Style.FILL);
                    paint.setColor(0xFF1E293B);
                    RectF r2 = new RectF(rightX - 10f * density, y1 - 25f * density, rightX + 110f * density, y1 + 25f * density);
                    canvas.drawRoundRect(r2, 12f, 12f, paint);
                    paint.setStyle(Paint.Style.STROKE);
                    paint.setColor(0xFFFFC107);
                    canvas.drawRoundRect(r2, 12f, 12f, paint);

                    canvas.drawText(podNames[i], rightX + 50f * density, y1 + 4f * density, textPaint);
                }
                break;
            }
            case 5: { // Topological Sort
                canvas.drawText("MISSION 5: TOPOLOGICAL SORT - BUILD SEQUENCE", w / 2f, 32f * density, textPaint);
                textPaint.setTextSize(12f * density);
                textPaint.setColor(0xFFE2E8F0);
                textPaint.setFakeBoldText(false);
                canvas.drawText("Tap task nodes in prerequisite order to sequence Mars base construction.", w / 2f, 56f * density, textPaint);

                boolean valid = isTopoOrderValid();
                canvas.drawText(String.format(Locale.US, "Selected Steps: %d/5  |  Sequence Status: %s", topoOrder.size(), valid ? "VALID DAG" : "INVALID PRE-REQ"), w / 2f, 76f * density, textPaint);

                float[][] positions = getTopoNodePositions(w, h);

                // Draw dependency arrows
                paint.setStyle(Paint.Style.STROKE);
                paint.setStrokeWidth(3f * density);
                paint.setColor(0xFF22D3EE);
                for (int[] dep : topoDeps) {
                    float x1 = positions[dep[0]][0], y1 = positions[dep[0]][1];
                    float x2 = positions[dep[1]][0], y2 = positions[dep[1]][1];
                    drawArrow(canvas, x1, y1, x2, y2, paint, density);
                }

                // Draw task nodes
                for (int i = 0; i < positions.length; i++) {
                    float cx = positions[i][0], cy = positions[i][1];
                    int orderIdx = topoOrder.indexOf(i);

                    paint.setStyle(Paint.Style.FILL);
                    paint.setColor(orderIdx >= 0 ? (valid ? 0xFF4CAF50 : 0xFFFF5252) : 0xFF1E293B);
                    canvas.drawCircle(cx, cy, 32f * density, paint);

                    paint.setStyle(Paint.Style.STROKE);
                    paint.setStrokeWidth(2f * density);
                    paint.setColor(0xFF22D3EE);
                    canvas.drawCircle(cx, cy, 32f * density, paint);

                    textPaint.setTextSize(10f * density);
                    textPaint.setColor(0xFFFFFFFF);
                    textPaint.setFakeBoldText(true);
                    canvas.drawText(topoTasks[i], cx, cy - 4f * density, textPaint);

                    if (orderIdx >= 0) {
                        textPaint.setColor(0xFFFFC107);
                        canvas.drawText("#" + (orderIdx + 1), cx, cy + 12f * density, textPaint);
                    }
                }
                break;
            }
            case 6: { // Kosaraju SCC
                canvas.drawText("MISSION 6: KOSARAJU SCC - RELAY NETWORK REPAIR", w / 2f, 32f * density, textPaint);
                textPaint.setTextSize(12f * density);
                textPaint.setColor(0xFFE2E8F0);
                textPaint.setFakeBoldText(false);
                canvas.drawText("Tap relay nodes to repair directional links and restore strongly connected components.", w / 2f, 56f * density, textPaint);

                int repaired = 0;
                for (boolean b : sccRepaired) if (b) repaired++;
                canvas.drawText(String.format(Locale.US, "Repaired Relays: %d / 5", repaired), w / 2f, 76f * density, textPaint);

                float[][] positions = getSCCNodePositions(w, h);

                // Draw SCC Component Halo Cluster 1
                paint.setStyle(Paint.Style.FILL);
                paint.setColor(0x2222D3EE);
                canvas.drawCircle(w * 0.50f, h * 0.28f, 130f * density, paint);

                // Draw SCC Component Halo Cluster 2
                paint.setColor(0x22FFC107);
                canvas.drawCircle(w * 0.50f, h * 0.68f, 110f * density, paint);

                // Draw links
                paint.setStyle(Paint.Style.STROKE);
                paint.setStrokeWidth(3f * density);
                paint.setColor(0xFF22D3EE);
                for (int[] link : sccLinks) {
                    float x1 = positions[link[0]][0], y1 = positions[link[0]][1];
                    float x2 = positions[link[1]][0], y2 = positions[link[1]][1];
                    drawArrow(canvas, x1, y1, x2, y2, paint, density);
                }

                // Draw Relay Nodes
                for (int i = 0; i < positions.length; i++) {
                    float cx = positions[i][0], cy = positions[i][1];
                    paint.setStyle(Paint.Style.FILL);
                    paint.setColor(sccRepaired[i] ? 0xFF4CAF50 : 0xFFFF5252);
                    canvas.drawCircle(cx, cy, 26f * density, paint);
                    paint.setColor(0xFF0F172A);
                    canvas.drawCircle(cx, cy, 20f * density, paint);

                    textPaint.setTextSize(11f * density);
                    textPaint.setColor(0xFFFFFFFF);
                    textPaint.setFakeBoldText(true);
                    canvas.drawText("R" + i, cx, cy + 4f * density, textPaint);
                }
                break;
            }
            case 7: { // Max Subarray Stock
                canvas.drawText("MISSION 7: RESOURCE MARKET - KADANE'S ALGORITHM", w / 2f, 32f * density, textPaint);
                textPaint.setTextSize(12f * density);
                textPaint.setColor(0xFFE2E8F0);
                textPaint.setFakeBoldText(false);
                canvas.drawText("Tap start and end Sol price bars to find maximum trading profit subarray.", w / 2f, 56f * density, textPaint);

                int sum = 0;
                if (stockStart != -1 && stockEnd != -1 && stockEnd >= stockStart) {
                    for (int i = stockStart; i <= stockEnd; i++) sum += stockPrices[i];
                }
                canvas.drawText(String.format(Locale.US, "Selected Subarray Sum: +$%d credits (Max Optimal: +$11)", sum), w / 2f, 76f * density, textPaint);

                float startX = 60f;
                float stepX = (w - 120f) / 6f;
                float baseY = h * 0.50f;

                // Draw zero axis
                paint.setStyle(Paint.Style.STROKE);
                paint.setStrokeWidth(2f * density);
                paint.setColor(0xFF64748B);
                canvas.drawLine(startX, baseY, w - startX, baseY, paint);

                // Draw stock bars
                for (int i = 0; i < stockPrices.length; i++) {
                    float cx = startX + i * stepX + stepX / 2f;
                    float val = stockPrices[i];
                    float barH = val * 25f * density;

                    boolean isSelected = (stockStart != -1 && stockEnd != -1 && i >= stockStart && i <= stockEnd);

                    paint.setStyle(Paint.Style.FILL);
                    paint.setColor(isSelected ? 0xFFFFC107 : (val >= 0 ? 0xFF4CAF50 : 0xFFFF5252));
                    RectF rect = new RectF(cx - 20f * density, Math.min(baseY, baseY - barH), cx + 20f * density, Math.max(baseY, baseY - barH));
                    canvas.drawRoundRect(rect, 6f, 6f, paint);

                    textPaint.setTextSize(12f * density);
                    textPaint.setColor(0xFFFFFFFF);
                    textPaint.setFakeBoldText(true);
                    canvas.drawText("Sol " + (i + 1), cx, baseY + (val >= 0 ? 25f : -15f) * density, textPaint);
                    canvas.drawText((val >= 0 ? "+" : "") + val, cx, baseY - barH + (val >= 0 ? -10f : 20f) * density, textPaint);
                }
                break;
            }
            case 8: { // Activity Selection
                canvas.drawText("MISSION 8: ACTIVITY SELECTION - SOLAR CALENDAR", w / 2f, 32f * density, textPaint);
                textPaint.setTextSize(12f * density);
                textPaint.setColor(0xFFE2E8F0);
                textPaint.setFakeBoldText(false);
                canvas.drawText("Tap timeline intervals to select non-overlapping maintenance tasks.", w / 2f, 56f * density, textPaint);

                int count = 0;
                for (boolean b : actSelected) if (b) count++;
                canvas.drawText(String.format(Locale.US, "Selected Scheduled Activities: %d / 2 optimal", count), w / 2f, 76f * density, textPaint);

                float startX = 60f * density;
                float endX = w - 60f * density;
                float startY = 220f;
                float stepY = (h - 320f) / 4f;

                // Time axis 08:00 to 18:00
                paint.setStyle(Paint.Style.STROKE);
                paint.setStrokeWidth(2f * density);
                paint.setColor(0xFF64748B);
                canvas.drawLine(startX, 180f, endX, 180f, paint);
                textPaint.setTextSize(10f * density);
                textPaint.setColor(0xFF94A3B8);
                canvas.drawText("08:00", startX, 165f, textPaint);
                canvas.drawText("18:00", endX, 165f, textPaint);

                for (int i = 0; i < 4; i++) {
                    float cy = startY + i * stepY + stepY / 2f;
                    float sFraction = (actStarts[i] - 8f) / 10f;
                    float fFraction = (actFinishes[i] - 8f) / 10f;

                    float barLeft = startX + sFraction * (endX - startX);
                    float barRight = startX + fFraction * (endX - startX);

                    paint.setStyle(Paint.Style.FILL);
                    paint.setColor(actSelected[i] ? 0xFF4CAF50 : 0xFF1E293B);
                    RectF rect = new RectF(barLeft, cy - 20f * density, barRight, cy + 20f * density);
                    canvas.drawRoundRect(rect, 8f, 8f, paint);

                    paint.setStyle(Paint.Style.STROKE);
                    paint.setStrokeWidth(2f * density);
                    paint.setColor(actSelected[i] ? 0xFFFFC107 : 0xFF22D3EE);
                    canvas.drawRoundRect(rect, 8f, 8f, paint);

                    textPaint.setTextSize(11f * density);
                    textPaint.setColor(0xFFFFFFFF);
                    textPaint.setFakeBoldText(true);
                    canvas.drawText(actNames[i] + " (" + actStarts[i] + ":00-" + actFinishes[i] + ":00)", (barLeft + barRight) / 2f, cy + 4f * density, textPaint);
                }
                break;
            }
            case 9: { // N-Queens
                canvas.drawText("MISSION 9: N-QUEENS - SENSOR ARRAY FREQUENCY GRID", w / 2f, 32f * density, textPaint);
                textPaint.setTextSize(12f * density);
                textPaint.setColor(0xFFE2E8F0);
                textPaint.setFakeBoldText(false);
                canvas.drawText("Tap 4x4 grid cells to place antennas (📡) without row/col/diagonal overlap.", w / 2f, 56f * density, textPaint);

                int placed = 0;
                for (int c : queenCols) if (c != -1) placed++;
                canvas.drawText(String.format(Locale.US, "Antennas Placed: %d / 4", placed), w / 2f, 76f * density, textPaint);

                float size = Math.min(w, h * 0.65f);
                float startX = (w - size) / 2f;
                float startY = (h - size) / 2f + 40f;
                float cellSize = size / 4f;

                for (int r = 0; r < 4; r++) {
                    for (int c = 0; c < 4; c++) {
                        float cx = startX + c * cellSize;
                        float cy = startY + r * cellSize;

                        paint.setStyle(Paint.Style.FILL);
                        paint.setColor((r + c) % 2 == 0 ? 0xFF1E293B : 0xFF0F172A);
                        canvas.drawRect(cx + 2f, cy + 2f, cx + cellSize - 2f, cy + cellSize - 2f, paint);

                        paint.setStyle(Paint.Style.STROKE);
                        paint.setStrokeWidth(1.5f * density);
                        paint.setColor(0x4422D3EE);
                        canvas.drawRect(cx + 2f, cy + 2f, cx + cellSize - 2f, cy + cellSize - 2f, paint);

                        if (queenCols[r] == c) {
                            paint.setStyle(Paint.Style.FILL);
                            paint.setColor(0xFFFF5252);
                            canvas.drawCircle(cx + cellSize / 2f, cy + cellSize / 2f, cellSize * 0.32f, paint);

                            textPaint.setTextSize(16f * density);
                            textPaint.setColor(0xFFFFFFFF);
                            textPaint.setFakeBoldText(true);
                            canvas.drawText("📡", cx + cellSize / 2f, cy + cellSize / 2f + 6f * density, textPaint);
                        }
                    }
                }
                break;
            }
            case 10: { // Huffman Coding
                canvas.drawText("MISSION 10: HUFFMAN CODING - DISTRESS COMPRESSION", w / 2f, 32f * density, textPaint);
                textPaint.setTextSize(12f * density);
                textPaint.setColor(0xFFE2E8F0);
                textPaint.setFakeBoldText(false);
                canvas.drawText("Tap 0 or 1 buttons to construct compressed transmission bitstream.", w / 2f, 56f * density, textPaint);

                canvas.drawText("Bits Stream: " + huffBits.toString(), w / 2f, 76f * density, textPaint);

                // Draw Huffman Binary Tree
                float rootX = w / 2f, rootY = 160f;
                float leftX = w * 0.30f, rightX = w * 0.70f, subY = 280f;

                paint.setStyle(Paint.Style.STROKE);
                paint.setStrokeWidth(3f * density);
                paint.setColor(0xFF22D3EE);
                canvas.drawLine(rootX, rootY, leftX, subY, paint);
                canvas.drawLine(rootX, rootY, rightX, subY, paint);

                paint.setStyle(Paint.Style.FILL);
                paint.setColor(0xFF4CAF50);
                canvas.drawCircle(leftX, subY, 26f * density, paint);
                paint.setColor(0xFFFF5252);
                canvas.drawCircle(rightX, subY, 26f * density, paint);

                textPaint.setTextSize(12f * density);
                textPaint.setColor(0xFFFFFFFF);
                canvas.drawText("0: 'E' (45%)", leftX, subY + 4f * density, textPaint);
                canvas.drawText("1: 'T' (55%)", rightX, subY + 4f * density, textPaint);

                // Draw Bit Tap Buttons
                float btnY = h - 140f;
                paint.setStyle(Paint.Style.FILL);
                paint.setColor(0xFF1E293B);
                RectF b0 = new RectF(w * 0.15f, btnY - 35f, w * 0.42f, btnY + 35f);
                RectF b1 = new RectF(w * 0.58f, btnY - 35f, w * 0.85f, btnY + 35f);

                canvas.drawRoundRect(b0, 16f, 16f, paint);
                canvas.drawRoundRect(b1, 16f, 16f, paint);

                paint.setStyle(Paint.Style.STROKE);
                paint.setStrokeWidth(2f * density);
                paint.setColor(0xFFFFC107);
                canvas.drawRoundRect(b0, 16f, 16f, paint);
                canvas.drawRoundRect(b1, 16f, 16f, paint);

                textPaint.setTextSize(16f * density);
                textPaint.setColor(0xFF22D3EE);
                canvas.drawText("[0] BIT", w * 0.285f, btnY + 6f * density, textPaint);
                canvas.drawText("[1] BIT", w * 0.715f, btnY + 6f * density, textPaint);
                break;
            }
        }

        postInvalidateOnAnimation();
    }

    private void drawArrow(Canvas canvas, float x1, float y1, float x2, float y2, Paint paint, float density) {
        canvas.drawLine(x1, y1, x2, y2, paint);
        float angle = (float) Math.atan2(y2 - y1, x2 - x1);
        float arrowLen = 10f * density;
        float arrowAngle = (float) Math.toRadians(25);

        float px1 = x2 - arrowLen * (float) Math.cos(angle - arrowAngle);
        float py1 = y2 - arrowLen * (float) Math.sin(angle - arrowAngle);
        float px2 = x2 - arrowLen * (float) Math.cos(angle + arrowAngle);
        float py2 = y2 - arrowLen * (float) Math.sin(angle + arrowAngle);

        canvas.drawLine(x2, y2, px1, py1, paint);
        canvas.drawLine(x2, y2, px2, py2, paint);
    }
}
