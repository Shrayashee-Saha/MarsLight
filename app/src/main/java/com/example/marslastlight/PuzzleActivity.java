package com.example.marslastlight;

import android.content.Intent;
import android.graphics.Color;
import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;

import java.util.ArrayList;
import java.util.List;

/**
 * Terminal puzzles that use the algorithms.
 *  MODE_DP (1): oxygen rationing. Pick canisters with the most oxygen, no two neighbours. Uses 1D DP.
 *  MODE_DC (2): solar window. Pick the best run of days. Uses divide and conquer.
 */
public class PuzzleActivity extends AppCompatActivity {

    public static final int MODE_DP = 1, MODE_DC = 2;

    static final int[] DP_VALUES = {4, 7, 2, 9, 5, 1, 8, 3};
    static final int[] DC_VALUES = {-3, 4, -2, 6, -5, 3, 2, -4, 5, -1};

    private int mode;
    private int[] values;
    private boolean[] selected;
    private int startSel = -1, endSel = -1;
    private final List<Button> buttons = new ArrayList<>();

    private TextView title, desc, result;
    private LinearLayout row;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_puzzle);

        mode = getIntent().getIntExtra("mode", MODE_DP);
        values = mode == MODE_DC ? DC_VALUES : DP_VALUES;
        selected = new boolean[values.length];

        title = findViewById(R.id.puzzleTitle);
        desc = findViewById(R.id.puzzleDesc);
        result = findViewById(R.id.puzzleResult);
        row = findViewById(R.id.puzzleRow);

        if (mode == MODE_DC) {
            title.setText("SOLAR LOG: the best window");
            desc.setText("The solar log shows the net energy of each day (negative = storm losses). "
                    + "Tap the FIRST day of a run, then the LAST day. Find the run with the most total energy.");
        } else {
            title.setText("OXYGEN CACHE: rationing");
            desc.setText("Each canister holds oxygen. Tap canisters to select them. "
                    + "Gather the most oxygen, but never take two canisters that are next to each other.");
        }

        buildRow();

        findViewById(R.id.btnCheck).setOnClickListener(v -> check());
        findViewById(R.id.btnHint).setOnClickListener(v -> hint());
        findViewById(R.id.btnClear).setOnClickListener(v -> clear());
        findViewById(R.id.btnLeave).setOnClickListener(v -> finishWith(false));
    }

    private void buildRow() {
        row.removeAllViews();
        buttons.clear();
        for (int i = 0; i < values.length; i++) {
            final int idx = i;
            Button b = new Button(this);
            b.setText(String.valueOf(values[i]));
            b.setAllCaps(false);
            b.setMinWidth(0);
            b.setMinimumWidth(0);
            b.setPadding(4, 16, 4, 16);
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f);
            lp.setMargins(3, 0, 3, 0);
            b.setLayoutParams(lp);
            b.setOnClickListener(v -> tap(idx));
            buttons.add(b);
            row.addView(b);
        }
        refresh();
    }

    private void tap(int i) {
        if (mode == MODE_DP) {
            selected[i] = !selected[i];
        } else {
            if (startSel == -1 || endSel != -1) {
                startSel = i;
                endSel = -1;
            } else {
                endSel = i;
                if (endSel < startSel) {
                    int t = startSel;
                    startSel = endSel;
                    endSel = t;
                }
            }
        }
        refresh();
    }

    private boolean inWindow(int i) {
        return startSel != -1 && endSel != -1 && i >= startSel && i <= endSel;
    }

    private void refresh() {
        for (int i = 0; i < buttons.size(); i++) {
            boolean on = mode == MODE_DP ? selected[i] : inWindow(i) || i == startSel;
            buttons.get(i).setBackgroundColor(on ? Color.parseColor("#22D3EE") : Color.parseColor("#2A3350"));
            buttons.get(i).setTextColor(on ? Color.parseColor("#05060C") : Color.parseColor("#E8ECF8"));
        }
        result.setText("");
    }

    private void clear() {
        if (mode == MODE_DP) selected = new boolean[values.length];
        else { startSel = -1; endSel = -1; }
        refresh();
    }

    private void check() {
        if (mode == MODE_DP) {
            for (int i = 0; i + 1 < values.length; i++) {
                if (selected[i] && selected[i + 1]) {
                    result.setText("Canisters " + (i + 1) + " and " + (i + 2)
                            + " are next to each other. The seal would break. Pick no two neighbours.");
                    return;
                }
            }
            int sum = 0;
            for (int i = 0; i < values.length; i++) if (selected[i]) sum += values[i];
            int best = AlgoDP.table(values)[values.length];
            if (sum == best) {
                finishSolved("Cache unlocked: " + sum + " oxygen, the best safe set.");
            } else {
                result.setText("You gathered " + sum + " oxygen. The best safe set gives " + best + ". Try again.");
            }
        } else {
            if (startSel == -1 || endSel == -1) {
                result.setText("Tap the first day and then the last day of the run.");
                return;
            }
            int sum = 0;
            for (int i = startSel; i <= endSel; i++) sum += values[i];
            int best = AlgoDC.maxSubarray(values)[0];
            if (sum == best) {
                finishSolved("Solar relay powered: a run of " + sum + " energy, the best window.");
            } else {
                result.setText("That run gives " + sum + " energy. Some other run gives more. Try again.");
            }
        }
    }

    private void hint() {
        if (mode == MODE_DP) {
            int[] dp = AlgoDP.table(values);
            StringBuilder sb = new StringBuilder("dp[i] = best oxygen using the first i canisters\n");
            sb.append("dp[i] = max(dp[i-1], dp[i-2] + a[i-1])\n\n");
            for (int i = 0; i < dp.length; i++) sb.append("dp[").append(i).append("] = ").append(dp[i]).append('\n');
            showDialog("HINT: dynamic programming", sb.toString());
        } else {
            showDialog("HINT: divide and conquer",
                    "Split the days into two halves.\n\n"
                    + "The best run is the best of three:\n"
                    + "1. a run entirely in the left half,\n"
                    + "2. a run entirely in the right half,\n"
                    + "3. a run that crosses the middle: the best end on the left plus the best start on the right.\n\n"
                    + "Solve each half the same way (recursion).");
        }
    }

    private void showDialog(String t, String m) {
        new AlertDialog.Builder(this).setTitle(t).setMessage(m).setPositiveButton("OK", null).show();
    }

    private void finishSolved(String msg) {
        new AlertDialog.Builder(this)
                .setTitle("Solved")
                .setMessage(msg)
                .setCancelable(false)
                .setPositiveButton("CONTINUE", (d, w) -> finishWith(true))
                .show();
    }

    private void finishWith(boolean solved) {
        Intent data = new Intent().putExtra("solved", solved);
        setResult(RESULT_OK, data);
        finish();
    }
}
