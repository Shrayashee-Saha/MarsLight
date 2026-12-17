package com.example.marslastlight.algorithms;

import java.util.Arrays;
import java.util.LinkedList;
import java.util.Queue;

/** Edmonds-Karp Algorithm for Maximum Flow - Mission: Oxygen Crisis */
public class EdmondsKarp {

    public static int maxFlow(int[][] capacity, int source, int sink) {
        int n = capacity.length;
        int[][] flow = new int[n][n];
        int[] parent = new int[n];
        int totalFlow = 0;

        while (true) {
            Arrays.fill(parent, -1);
            Queue<Integer> queue = new LinkedList<>();
            queue.add(source);
            parent[source] = source;

            while (!queue.isEmpty() && parent[sink] == -1) {
                int u = queue.poll();
                for (int v = 0; v < n; v++) {
                    if (parent[v] == -1 && capacity[u][v] - flow[u][v] > 0) {
                        parent[v] = u;
                        queue.add(v);
                    }
                }
            }

            if (parent[sink] == -1) break;

            int push = Integer.MAX_VALUE;
            for (int v = sink; v != source; v = parent[v]) {
                int u = parent[v];
                push = Math.min(push, capacity[u][v] - flow[u][v]);
            }

            for (int v = sink; v != source; v = parent[v]) {
                int u = parent[v];
                flow[u][v] += push;
                flow[v][u] -= push;
            }

            totalFlow += push;
        }

        return totalFlow;
    }
}
