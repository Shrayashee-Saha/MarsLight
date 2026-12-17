package com.example.marslastlight;

import android.content.Intent;
import android.graphics.Color;
import android.os.Bundle;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;

import java.util.ArrayList;
import java.util.List;

/**
 * Bellman-Ford puzzle: send the signal from the Dome (S) to the rover (T) through the relays.
 * One amplifier link has a NEGATIVE delay (-2), so greedy shortest paths are not enough.
 * Tap the relays in order, from S to T. The route must be the fastest one.
 */
public class RelayPuzzleActivity extends AppCompatActivity {

    static final String[] NAMES = {"S", "A", "B", "C", "T"};
    // directed {from, to, delay}; the A → B amplifier has delay -2
    static final int[][] EDGES = {{0, 1, 4}, {0, 2, 5}, {1, 2, -2}, {2, 3, 3}, {1, 3, 6}, {3, 4, 2}, {2, 4, 9}};
    static final int SRC = 0, DST = 4;

    private final List<Button> nodeButtons = new ArrayList<>();
    private final List<Integer> route = new ArrayList<>();
    private TextView routeText, result;
    private AlgoBF.Result bf;

    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        setContentView(R.layout.activity_relay);
        routeText = findViewById(R.id.relayRoute);
        result = findViewById(R.id.puzzleResult);
        bf = AlgoBF.run(NAMES.length, EDGES, SRC);

        LinearLayout row = findViewById(R.id.nodeRow);
        for (int i = 0; i < NAMES.length; i++) {
            final int idx = i;
            Button btn = new Button(this);
            btn.setAllCaps(false);
            btn.setText(NAMES[i]);
            btn.setOnClickListener(v -> tap(idx));
            nodeButtons.add(btn);
            row.addView(btn);
        }
        refresh();

        findViewById(R.id.btnCheck).setOnClickListener(v -> check());
        findViewById(R.id.btnHint).setOnClickListener(v -> hint());
        findViewById(R.id.btnClear).setOnClickListener(v -> { route.clear(); refresh(); });
        findViewById(R.id.btnLeave).setOnClickListener(v -> finishWith(false));
    }

    private int delay(int from, int to) {
        for (int[] e : EDGES) if (e[0] == from && e[1] == to) return e[2];
        return Integer.MIN_VALUE;
    }

    private void tap(int node) {
        if (route.isEmpty()) {
            if (node != SRC) {
                result.setText("The signal starts at the Dome (S).");
                return;
            }
            route.add(node);
        } else {
            int last = route.get(route.size() - 1);
            if (delay(last, node) == Integer.MIN_VALUE) {
                result.setText("No relay link from " + NAMES[last] + " to " + NAMES[node] + ".");
                return;
            }
            if (route.contains(node)) {
                result.setText("Each relay can be used once.");
                return;
            }
            route.add(node);
        }
        refresh();
        if (route.get(route.size() - 1) == DST) {
            // the route has reached the rover; checking is up to the player
            result.setText("Route reaches the rover. Press CHECK.");
        }
    }

    private void refresh() {
        StringBuilder sb = new StringBuilder("Route: ");
        int cost = 0;
        for (int i = 0; i < route.size(); i++) {
            if (i > 0) {
                sb.append(" → ");
                cost += delay(route.get(i - 1), route.get(i));
            }
            sb.append(NAMES[route.get(i)]);
        }
        if (route.isEmpty()) sb.append("(tap S to start)");
        else sb.append("   delay ").append(cost);
        routeText.setText(sb.toString());
        result.setText("");
    }

    private void check() {
        if (route.isEmpty() || route.get(route.size() - 1) != DST) {
            result.setText("The route must end at the rover (T).");
            return;
        }
        int cost = 0;
        for (int i = 1; i < route.size(); i++) cost += delay(route.get(i - 1), route.get(i));
        int best = (int) bf.dist[DST];
        if (cost == best) {
            new AlertDialog.Builder(this).setTitle("Signal through")
                    .setMessage("Fastest relay route: delay " + best + ". The rover hears the Dome.")
                    .setCancelable(false)
                    .setPositiveButton("CONTINUE", (d, w) -> finishWith(true)).show();
        } else {
            result.setText("That route has delay " + cost + ". The fastest one has delay " + best + ". Try again.");
        }
    }

    private void hint() {
        StringBuilder sb = new StringBuilder("Bellman-Ford: relax every link n−1 times.\n\nDistance from S:\n");
        for (int i = 0; i < NAMES.length; i++) {
            sb.append(NAMES[i]).append(" = ").append((int) bf.dist[i]).append('\n');
        }
        sb.append("\nA negative link can make a longer-looking route the fastest. Check every route with its full delay.");
        new AlertDialog.Builder(this).setTitle("HINT: Bellman-Ford").setMessage(sb.toString())
                .setPositiveButton("OK", null).show();
    }

    private void finishWith(boolean solved) {
        setResult(RESULT_OK, new Intent().putExtra("solved", solved));
        finish();
    }
}
