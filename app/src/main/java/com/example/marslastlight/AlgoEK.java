package com.example.marslastlight;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.List;

/**
 * Edmonds-Karp maximum flow: repeatedly find the shortest augmenting path (BFS) in the residual
 * network and push as much flow as its narrowest pipe allows, until no path is left.
 */
public final class AlgoEK {

    private AlgoEK() {}

    public static final class Result {
        public final int flow;
        public final List<String> steps;

        Result(int flow, List<String> steps) {
            this.flow = flow;
            this.steps = steps;
        }
    }

    /** edges: each row is {from, to, capacity}. */
    public static Result run(int n, int[][] edges, int s, int t, String[] names) {
        int[][] cap = new int[n][n];
        for (int[] e : edges) cap[e[0]][e[1]] += e[2];

        int flow = 0;
        List<String> steps = new ArrayList<>();
        while (true) {
            int[] prev = new int[n];
            java.util.Arrays.fill(prev, -1);
            prev[s] = s;
            ArrayDeque<Integer> q = new ArrayDeque<>();
            q.add(s);
            while (!q.isEmpty() && prev[t] == -1) {
                int u = q.poll();
                for (int v = 0; v < n; v++) {
                    if (prev[v] == -1 && cap[u][v] > 0) {
                        prev[v] = u;
                        q.add(v);
                    }
                }
            }
            if (prev[t] == -1) break;

            int bottleneck = Integer.MAX_VALUE;
            List<Integer> path = new ArrayList<>();
            for (int v = t; v != s; v = prev[v]) {
                bottleneck = Math.min(bottleneck, cap[prev[v]][v]);
                path.add(0, v);
            }
            path.add(0, s);
            for (int v = t; v != s; v = prev[v]) {
                cap[prev[v]][v] -= bottleneck;
                cap[v][prev[v]] += bottleneck;
            }
            flow += bottleneck;

            StringBuilder sb = new StringBuilder();
            for (int i = 0; i < path.size(); i++) {
                if (i > 0) sb.append(" → ");
                sb.append(names[path.get(i)]);
            }
            steps.add(sb + "  push " + bottleneck + "  (total " + flow + ")");
        }
        return new Result(flow, steps);
    }
}
