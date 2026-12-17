package com.example.marslastlight;

import android.content.Intent;
import android.os.Bundle;
import android.widget.TextView;

import androidx.activity.result.ActivityResult;
import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;

public class GameActivity extends AppCompatActivity implements MarsRenderer.Listener {

    private MarsGLSurfaceView surface;
    private TextView hudOxygen, hudEnergy, hudMessage, hudObjective;
    private android.widget.ProgressBar hudOxygenBar, hudEnergyBar;
    private LevelConfig level;
    private boolean ended = false;
    private int pendingX, pendingY;

    private final ActivityResultLauncher<Intent> puzzleLauncher =
            registerForActivityResult(new ActivityResultContracts.StartActivityForResult(), this::onPuzzleResult);

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_game);

        surface = findViewById(R.id.gameSurface);
        hudOxygen = findViewById(R.id.hudOxygen);
        hudEnergy = findViewById(R.id.hudEnergy);
        hudMessage = findViewById(R.id.hudMessage);
        hudObjective = findViewById(R.id.hudObjective);
        hudOxygenBar = findViewById(R.id.hudOxygenBar);
        hudEnergyBar = findViewById(R.id.hudEnergyBar);

        level = LevelConfig.get(getIntent().getIntExtra("level", 1));
        surface.init(level, this);

        findViewById(R.id.btnScan).setOnClickListener(v -> surface.scan());
        findViewById(R.id.btnMenu).setOnClickListener(v -> finish());

        bindDirectionalButtons();
        showBriefing();
    }

    private void bindDirectionalButtons() {
        bindButton(R.id.btnUp, 0f, -1f);
        bindButton(R.id.btnDown, 0f, 1f);
        bindButton(R.id.btnLeft, -1f, 0f);
        bindButton(R.id.btnRight, 1f, 0f);
    }

    private void bindButton(int resId, float x, float y) {
        android.view.View btn = findViewById(resId);
        if (btn == null) return;
        btn.setOnTouchListener((v, event) -> {
            switch (event.getAction()) {
                case android.view.MotionEvent.ACTION_DOWN:
                    surface.setJoystick(x, y);
                    return true;
                case android.view.MotionEvent.ACTION_UP:
                case android.view.MotionEvent.ACTION_CANCEL:
                    surface.setJoystick(0f, 0f);
                    return true;
            }
            return false;
        });
    }

    private void showBriefing() {
        new AlertDialog.Builder(this)
                .setTitle("Level " + level.number + ": " + level.title)
                .setMessage(level.briefing)
                .setCancelable(false)
                .setPositiveButton("START", (d, w) -> surface.start())
                .show();
    }

    @Override
    protected void onPause() {
        super.onPause();
        surface.onPause();
    }

    @Override
    protected void onResume() {
        super.onResume();
        surface.onResume();
    }

    @Override
    public void onStats(int oxygen, int energy, String message, String objective) {
        hudOxygen.setText("OXYGEN " + oxygen + "%");
        hudEnergy.setText("ENERGY " + energy + "%");
        hudMessage.setText(message);
        hudObjective.setText(objective);
        hudOxygenBar.setProgress(oxygen);
        hudEnergyBar.setProgress(energy);
    }

    /** A puzzle terminal was reached: open the puzzle screen. */
    @Override
    public void onTerminal(int kind, int tx, int ty) {
        pendingX = tx;
        pendingY = ty;
        Intent i = new Intent(this, classFor(kind));
        i.putExtra("mode", kind);
        puzzleLauncher.launch(i);
    }

    private Class<?> classFor(int kind) {
        switch (kind) {
            case 3:  return CablePuzzleActivity.class;   // Kruskal
            case 4:  return RelayPuzzleActivity.class;   // Bellman-Ford
            case 5:  return FlowPuzzleActivity.class;    // Edmonds-Karp
            default: return PuzzleActivity.class;        // 1 oxygen cache (DP), 2 solar log (D&C)
        }
    }

    private void onPuzzleResult(ActivityResult r) {
        boolean solved = r.getResultCode() == RESULT_OK
                && r.getData() != null
                && r.getData().getBooleanExtra("solved", false);
        surface.resolvePuzzle(pendingX, pendingY, solved);
    }

    @Override
    public void onFinished(boolean won, String detail) {
        if (ended) return;
        ended = true;

        if (won) {
            Progress.unlock(this, level.number + 1);
            boolean more = level.number < LevelConfig.COUNT;
            AlertDialog.Builder b = new AlertDialog.Builder(this)
                    .setTitle(more ? "Level " + level.number + " complete" : "Campaign complete")
                    .setMessage(detail + (more ? "" : "\n\nMars is safe. The last light survives."))
                    .setCancelable(false)
                    .setNegativeButton("MENU", (d, w) -> finish());
            if (more) {
                b.setPositiveButton("NEXT LEVEL", (d, w) -> startLevel(level.number + 1));
            } else {
                b.setPositiveButton("OK", (d, w) -> finish());
            }
            b.show();
        } else {
            new AlertDialog.Builder(this)
                    .setTitle("Mission failed")
                    .setMessage(detail)
                    .setCancelable(false)
                    .setPositiveButton("RETRY", (d, w) -> startLevel(level.number))
                    .setNegativeButton("MENU", (d, w) -> finish())
                    .show();
        }
    }

    private void startLevel(int number) {
        Intent next = new Intent(this, GameActivity.class);
        next.putExtra("level", number);
        finish();
        startActivity(next);
    }
}
