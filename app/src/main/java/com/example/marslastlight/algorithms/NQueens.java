package com.example.marslastlight.algorithms;

import java.util.ArrayList;
import java.util.List;

/** N-Queens Backtracking Algorithm - Mission: Signal Lost */
public class NQueens {

    public static List<int[]> solveNQueens(int n) {
        List<int[]> solutions = new ArrayList<>();
        int[] placement = new int[n];
        solve(0, n, placement, solutions);
        return solutions;
    }

    private static void solve(int row, int n, int[] placement, List<int[]> solutions) {
        if (row == n) {
            solutions.add(placement.clone());
            return;
        }
        for (int col = 0; col < n; col++) {
            int d1 = row - col + n - 1;
            int d2 = row + col;
            boolean colUsed = false;
            for (int r = 0; r < row; r++) {
                if (placement[r] == col || (r - placement[r] + n - 1) == d1 || (r + placement[r]) == d2) {
                    colUsed = true;
                    break;
                }
            }
            if (!colUsed) {
                placement[row] = col;
                solve(row + 1, n, placement, solutions);
            }
        }
    }
}
