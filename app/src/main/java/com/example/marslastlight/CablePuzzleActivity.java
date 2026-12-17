package com.example.marslastlight;

import android.content.Intent;
import android.graphics.Color;
import android.os.Bundle;
import android.widget.Button;
import android.widget.TextView;

import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;

import java.util.ArrayList;
import java.util.List;

/** Kruskal puzzle: connect the four survey beacons with the cheapest set of power cables. */
public class CablePuzzleActivity extends AppCompatActivity {

    static final String[] NAMES = {"A", "B", "C", "D"};
    // {from, to, cost}
    static final int[][] EDGES = {{0, 1, 2}, {0, 2, 3}, {1, 2, 1}, {1, 3, 4}, {2, 3, 5}};

    private final List<Button> buttons = new ArrayList<>();
    private boolean[] picked = new boolean[EDGES.length];
    private TextView result;
    private AlgoKruskal.Result mst;

    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        setContentView(R.layout.activity_cable);
        result = findViewById(R.id.puzzleResult);
        mst = AlgoKruskal.run(NAMES.length, EDGES);

        android.widget.LinearLayout list = findViewById(R.id.edgeList);
        for (int i = 0; i < EDGES.length; i++) {
            final int idx = i;
            Button btn = new Button(this);
            btn.setAllCaps(false);
            btn.setText(NAMES[EDGES[i][0]] + " — " + NAMES[EDGES[i][1]] + "   cost " + EDGES[i][2]);
            btn.setOnClickListener(v -> {
                picked[idx] = !picked[idx];
                refresh();
            });
            buttons.add(btn);
            list.addView(btn);
        }
        refresh();

        findViewById(R.id.btnCheck).setOnClickListener(v -> check());
        findViewById(R.id.btnHint).setOnClickListener(v -> hint());
        findViewById(R.id.btnClear).setOnClickListener(v -> { picked = new boolean[EDGES.length]; refresh(); });
        findViewById(R.id.btnLeave).setOnClickListener(v -> finishWith(false));
    }

    private void refresh() {
        for (int i = 0; i < buttons.size(); i++) {
            boolean on = picked[i];
            buttons.get(i).setBackgroundColor(on ? Color.parseColor("#22D3EE") : Color.parseColor("#2A3350"));
            buttons.get(i).setTextColor(on ? Color.parseColor("#05060C") : Color.parseColor("#E8ECF8"));
        }
        result.setText("");
    }

    private void check() {
        int count = 0, total = 0;
        int[] parent = {0, 1, 2, 3};
        for (int i = 0; i < EDGES.length; i++) {
            if (!picked[i]) continue;
            count++;
            total += EDGES[i][2];
            int ru = AlgoKruskal.find(parent, EDGES[i][0]), rv = AlgoKruskal.find(parent, EDGES[i][1]);
            if (ru == rv) {
                result.setText("That cable closes a loop. Remove one cable from the loop.");
                return;
            }
            parent[ru] = rv;
        }
        if (count < NAMES.length - 1) {
            result.setText("Not every beacon is connected yet.");
            return;
        }
        if (total == mst.total && count == NAMES.length - 1) {
            new AlertDialog.Builder(this).setTitle("Network live")
                    .setMessage("All beacons are linked for " + total + " power units, the cheapest possible network.")
                    .setCancelable(false)
                    .setPositiveButton("CONTINUE", (d, w) -> finishWith(true)).show();
        } else {
            result.setText("Connected for " + total + " units. A cheaper network exists. Try again.");
        }
    }

    private void hint() {
        StringBuilder sb = new StringBuilder("Kruskal: sort the cables by cost and take each one that does not close a loop.\n\nSorted:\n");
        int[][] sorted = EDGES.clone();
        java.util.Arrays.sort(sorted, java.util.Comparator.comparingInt(e -> e[2]));
        for (int[] e : sorted) {
            sb.append(NAMES[e[0]]).append(" — ").append(NAMES[e[1]]).append("  cost ").append(e[2]).append('\n');
        }
        sb.append("\nCheapest network total: ").append(mst.total);
        new AlertDialog.Builder(this).setTitle("HINT: Kruskal").setMessage(sb.toString())
                .setPositiveButton("OK", null).show();
    }

    private void finishWith(boolean solved) {
        setResult(RESULT_OK, new Intent().putExtra("solved", solved));
        finish();
    }
}
