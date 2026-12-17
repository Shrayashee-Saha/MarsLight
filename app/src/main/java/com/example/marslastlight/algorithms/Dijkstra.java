package com.example.marslastlight.algorithms;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.PriorityQueue;

/** Dijkstra's Shortest Path Algorithm - Mission: Lost Rover */
public class Dijkstra {

    /** Result of a shortest-path search. dist is -1 and path is empty if unreachable. */
    public static class Result {
        public final int dist;
        public final List<Integer> path;
        Result(int dist, List<Integer> path) {
            this.dist = dist;
            this.path = path;
        }
    }

    /** adj.get(u) holds {v, weight} pairs for each directed edge u -> v. Weights must be non-negative. */
    public static Result shortestPath(int n, List<List<int[]>> adj, int source, int target) {
        int[] dist = new int[n];
        int[] prev = new int[n];
        Arrays.fill(dist, Integer.MAX_VALUE);
        Arrays.fill(prev, -1);
        dist[source] = 0;

        PriorityQueue<int[]> pq = new PriorityQueue<>((a, b) -> Integer.compare(a[1], b[1]));
        pq.add(new int[]{source, 0});
        while (!pq.isEmpty()) {
            int[] cur = pq.poll();
            int u = cur[0];
            if (cur[1] > dist[u]) continue;
            for (int[] edge : adj.get(u)) {
                int v = edge[0];
                int nd = dist[u] + edge[1];
                if (nd < dist[v]) {
                    dist[v] = nd;
                    prev[v] = u;
                    pq.add(new int[]{v, nd});
                }
            }
        }

        if (dist[target] == Integer.MAX_VALUE) {
            return new Result(-1, Collections.emptyList());
        }
        List<Integer> path = new ArrayList<>();
        for (int v = target; v != -1; v = prev[v]) path.add(0, v);
        return new Result(dist[target], path);
    }
}
