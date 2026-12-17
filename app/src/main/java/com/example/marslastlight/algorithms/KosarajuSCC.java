package com.example.marslastlight.algorithms;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Stack;

/** Kosaraju's Algorithm for Strongly Connected Components - Mission: Broken Network */
public class KosarajuSCC {

    private static void dfs1(int u, List<List<Integer>> adj, boolean[] visited, Stack<Integer> stack) {
        visited[u] = true;
        for (int v : adj.get(u)) {
            if (!visited[v]) {
                dfs1(v, adj, visited, stack);
            }
        }
        stack.push(u);
    }

    private static void dfs2(int u, List<List<Integer>> revAdj, boolean[] visited, List<Integer> component) {
        visited[u] = true;
        component.add(u);
        for (int v : revAdj.get(u)) {
            if (!visited[v]) {
                dfs2(v, revAdj, visited, component);
            }
        }
    }

    public static List<List<Integer>> findSCCs(int n, List<List<Integer>> adj) {
        Stack<Integer> stack = new Stack<>();
        boolean[] visited = new boolean[n];

        for (int i = 0; i < n; i++) {
            if (!visited[i]) {
                dfs1(i, adj, visited, stack);
            }
        }

        List<List<Integer>> revAdj = new ArrayList<>();
        for (int i = 0; i < n; i++) revAdj.add(new ArrayList<>());
        for (int u = 0; u < n; u++) {
            for (int v : adj.get(u)) {
                revAdj.get(v).add(u);
            }
        }

        Arrays.fill(visited, false);
        List<List<Integer>> sccs = new ArrayList<>();

        while (!stack.isEmpty()) {
            int u = stack.pop();
            if (!visited[u]) {
                List<Integer> component = new ArrayList<>();
                dfs2(u, revAdj, visited, component);
                sccs.add(component);
            }
        }

        return sccs;
    }
}
