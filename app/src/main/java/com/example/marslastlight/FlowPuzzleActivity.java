package com.example.marslastlight;

import android.content.Intent;
import android.os.Bundle;
import android.widget.Button;
import android.widget.TextView;

import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;

/** Edmonds-Karp puzzle: the energy pipes from the Plant (s) to the Relay Dome (t). Find the maximum flow. */
public class FlowPuzzleActivity extends AppCompatActivity {

    static final String[] NAMES = {"Plant", "P1", "P2", "P3", "P4", "Relay"};
    // {from, to, capacity}: the classic network used in the course
    static final int[][] EDGES = {{0, 1, 16}, {0, 2, 13}, {1, 3, 12}, {2, 1, 4}, {2, 4, 14},
                                  {3, 2, 9}, {3, 5, 20}, {4, 3, 7}, {4, 5, 4}};
    static final int SRC = 0, SINK = 5;
    static final int[] CHOICES = {19, 23, 25, 28};

    private AlgoEK.Result ek;
    private TextView result;

    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        setContentView(R.layout.activity_flow);
        result = findViewById(R.id.puzzleResult);
        ek = AlgoEK.run(NAMES.length, EDGES, SRC, SINK, NAMES);

        Button[] btns = {findViewById(R.id.choice0), findViewById(R.id.choice1),
                         findViewById(R.id.choice2), findViewById(R.id.choice3)};
        for (int i = 0; i < btns.length; i++) {
            final int v = CHOICES[i];
            btns[i].setText(v + " units / hour");
            btns[i].setOnClickListener(x -> answer(v));
        }

        findViewById(R.id.btnHint).setOnClickListener(x -> hint());
        findViewById(R.id.btnLeave).setOnClickListener(x -> finishWith(false));
    }

    private void answer(int v) {
        if (v == ek.flow) {
            new AlertDialog.Builder(this).setTitle("Pipes flowing")
                    .setMessage("Maximum flow is " + v + " units per hour. The relay is powered.")
                    .setCancelable(false)
                    .setPositiveButton("CONTINUE", (d, w) -> finishWith(true)).show();
        } else {
            result.setText(v + " is not the maximum. Use HINT to follow the augmenting paths.");
        }
    }

    private void hint() {
        StringBuilder sb = new StringBuilder("Edmonds-Karp: find the shortest path with spare capacity (BFS), push its narrowest pipe, repeat.\n\n");
        for (String s : ek.steps) sb.append(s).append('\n');
        sb.append("\nNo path with spare capacity is left. Total maximum flow = ").append(ek.flow);
        new AlertDialog.Builder(this).setTitle("HINT: Edmonds-Karp").setMessage(sb.toString())
                .setPositiveButton("OK", null).show();
    }

    private void finishWith(boolean solved) {
        setResult(RESULT_OK, new Intent().putExtra("solved", solved));
        finish();
    }
}
