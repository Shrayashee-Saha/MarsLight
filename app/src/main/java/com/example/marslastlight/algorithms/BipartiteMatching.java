package com.example.marslastlight.algorithms;

import java.util.Arrays;

/** Maximum Bipartite Matching Algorithm - Mission: Rescue Team */
public class BipartiteMatching {

    private static boolean dfs(int u, boolean[][] graph, int[] match, boolean[] visited) {
        for (int v = 0; v < graph[0].length; v++) {
            if (graph[u][v] && !visited[v]) {
                visited[v] = true;
                if (match[v] < 0 || dfs(match[v], graph, match, visited)) {
                    match[v] = u;
                    return true;
                }
            }
        }
        return false;
    }

    public static int maxMatching(boolean[][] graph) {
        int uCount = graph.length;
        if (uCount == 0) return 0;
        int vCount = graph[0].length;
        int[] match = new int[vCount];
        Arrays.fill(match, -1);
        int count = 0;

        for (int u = 0; u < uCount; u++) {
            boolean[] visited = new boolean[vCount];
            if (dfs(u, graph, match, visited)) {
                count++;
            }
        }
        return count;
    }
}
