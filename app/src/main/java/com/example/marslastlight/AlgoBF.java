package com.example.marslastlight;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/**
 * Bellman-Ford: shortest paths in a directed graph that may have NEGATIVE edge weights.
 * Relax every edge n-1 times. If one more pass still improves a distance, there is a negative cycle.
 */
public final class AlgoBF {

    private AlgoBF() {}

    public static final class Result {
        public final double[] dist;
        public final int[] pred;
        public final boolean negativeCycle;

        Result(double[] dist, int[] pred, boolean negativeCycle) {
            this.dist = dist;
            this.pred = pred;
            this.negativeCycle = negativeCycle;
        }
    }

    /** edges: each row is {from, to, weight}. */
    public static Result run(int n, int[][] edges, int src) {
        double[] dist = new double[n];
        Arrays.fill(dist, Double.POSITIVE_INFINITY);
        int[] pred = new int[n];
        Arrays.fill(pred, -1);
        dist[src] = 0;

        for (int pass = 0; pass < n - 1; pass++) {
            for (int[] e : edges) {
                if (dist[e[0]] + e[2] < dist[e[1]]) {
                    dist[e[1]] = dist[e[0]] + e[2];
                    pred[e[1]] = e[0];
                }
            }
        }
        boolean neg = false;
        for (int[] e : edges) {
            if (dist[e[0]] + e[2] < dist[e[1]]) {
                neg = true;
                break;
            }
        }
        return new Result(dist, pred, neg);
    }

    /** The node list from src to t, following predecessors. Empty if t is unreachable. */
    public static List<Integer> path(Result r, int src, int t) {
        List<Integer> p = new ArrayList<>();
        if (r.dist[t] == Double.POSITIVE_INFINITY) return p;
        for (int v = t; v != -1; v = r.pred[v]) {
            p.add(0, v);
            if (v == src) break;
        }
        return p;
    }
}
