package com.example.marslastlight;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.List;

/**
 * Kruskal's minimum spanning tree: sort edges by weight, take each edge that does not
 * close a loop (checked with union-find), until every node is connected.
 */
public final class AlgoKruskal {

    private AlgoKruskal() {}

    public static final class Result {
        public final int total;
        public final List<int[]> chosen;
        public final boolean connected;

        Result(int total, List<int[]> chosen, boolean connected) {
            this.total = total;
            this.chosen = chosen;
            this.connected = connected;
        }
    }

    /** edges: each row is {u, v, weight}. */
    public static Result run(int n, int[][] edges) {
        int[][] sorted = edges.clone();
        Arrays.sort(sorted, Comparator.comparingInt(e -> e[2]));
        int[] parent = new int[n];
        for (int i = 0; i < n; i++) parent[i] = i;

        int total = 0;
        List<int[]> chosen = new ArrayList<>();
        for (int[] e : sorted) {
            int ru = find(parent, e[0]), rv = find(parent, e[1]);
            if (ru != rv) {
                parent[ru] = rv;
                total += e[2];
                chosen.add(e);
            }
        }
        return new Result(total, chosen, chosen.size() == n - 1);
    }

    static int find(int[] parent, int x) {
        while (parent[x] != x) {
            parent[x] = parent[parent[x]];
            x = parent[x];
        }
        return x;
    }
}
