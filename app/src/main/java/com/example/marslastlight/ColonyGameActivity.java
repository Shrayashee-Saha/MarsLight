package com.example.marslastlight;

import android.content.Intent;
import android.os.Bundle;
import android.widget.FrameLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;

import java.util.Locale;

/** Fully Interactive Surviving-Mars-Style Strategy & Survival Game Activity */
public class ColonyGameActivity extends AppCompatActivity {

    private LevelConfig level;
    private int oxygen = 100, water = 100, energy = 100, credits = 500, turn = 1;
    private TextView txtTurn, txtStats;
    private ColonyGameView gameView;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_colony_game);

        int levelNum = getIntent().getIntExtra("level", 1);
        level = LevelConfig.get(levelNum);

        txtTurn = findViewById(R.id.txtTurn);
        txtStats = findViewById(R.id.txtStats);
        TextView txtMissionBanner = findViewById(R.id.txtMissionBanner);
        FrameLayout gameMapContainer = findViewById(R.id.gameMapContainer);

        String algoTag = (level.algorithm != null && !level.algorithm.isEmpty()) ? " [" + level.algorithm + "]" : "";
        txtMissionBanner.setText("Mission " + level.number + ": " + level.title + algoTag);

        gameView = new ColonyGameView(this, level.number);
        gameView.setListener(new ColonyGameView.Listener() {
            @Override
            public void onMissionSolved(String msg) {
                Toast.makeText(ColonyGameActivity.this, msg, Toast.LENGTH_LONG).show();
                if (msg.contains("✅")) {
                    showVictoryDialog(msg);
                }
            }

            @Override
            public void onInspected(String info) {
                Toast.makeText(ColonyGameActivity.this, info, Toast.LENGTH_SHORT).show();
            }
        });
        gameMapContainer.addView(gameView);

        findViewById(R.id.btnAction).setOnClickListener(v -> gameView.solveCurrentMission());
        findViewById(R.id.btnNextTurn).setOnClickListener(v -> advanceTurn());

        updateHUD();
    }

    private void updateHUD() {
        txtTurn.setText(String.format(Locale.US, "Turn %d | Day %d/100", turn, turn));
        txtStats.setText(String.format(Locale.US, "O2:%d H2O:%d PWR:%d $%d", oxygen, water, energy, credits));
    }

    private void advanceTurn() {
        turn++;
        oxygen = Math.max(0, oxygen - 4);
        water = Math.max(0, water - 4);
        energy = Math.max(0, energy - 5);
        credits += 25;
        updateHUD();
    }

    private void showVictoryDialog(String message) {
        Progress.unlock(this, level.number + 1);
        boolean more = level.number < LevelConfig.COUNT;
        AlertDialog.Builder b = new AlertDialog.Builder(this)
                .setTitle(more ? "Mission " + level.number + " Victorious!" : "Campaign Complete!")
                .setMessage(message + (more ? "\n\nNext mission unlocked!" : "\n\nMars is saved!"))
                .setCancelable(false)
                .setNegativeButton("BASE", (d, w) -> finish());
        if (more) {
            b.setPositiveButton("NEXT MISSION", (d, w) -> {
                Intent next = new Intent(this, ColonyGameActivity.class);
                next.putExtra("level", level.number + 1);
                finish();
                startActivity(next);
            });
        } else {
            b.setPositiveButton("OK", (d, w) -> finish());
        }
        b.show();
    }
}
