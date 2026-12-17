package com.example.marslastlight;

import android.content.Intent;
import android.os.Bundle;
import android.widget.Button;
import android.widget.LinearLayout;

import androidx.appcompat.app.AppCompatActivity;

public class MainActivity extends AppCompatActivity {

    private LinearLayout levelList;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);
        levelList = findViewById(R.id.levelList);

        findViewById(R.id.btnStory).setOnClickListener(v -> {
            Intent story = new Intent(this, StoryActivity.class);
            story.putExtra("replay", true);
            startActivity(story);
        });

        findViewById(R.id.btnColony).setOnClickListener(v -> {
            Intent colony = new Intent(this, StrategyActivity.class);
            startActivity(colony);
        });
    }

    @Override
    protected void onResume() {
        super.onResume();
        buildLevelButtons();
    }

    /** One button per level. Locked levels are greyed out until the previous level is won. */
    private void buildLevelButtons() {
        levelList.removeAllViews();
        int unlocked = Progress.unlockedLevel(this);
        for (int n = 1; n <= LevelConfig.COUNT; n++) {
            LevelConfig lvl = LevelConfig.get(n);
            Button b = new Button(this);
            boolean open = n <= unlocked;
            b.setText(open ? "LEVEL " + n + "  ·  " + lvl.title : "LEVEL " + n + "  ·  LOCKED");
            b.setEnabled(open);
            b.setAllCaps(false);
            final int level = n;
            b.setOnClickListener(v -> onLevelClicked(level));
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
            lp.topMargin = 12;
            levelList.addView(b, lp);
        }
    }

    private void onLevelClicked(int level) {
        if (level == 1 && !Progress.introSeen(this)) {
            // a new player sees the backstory before the first level
            startActivity(new Intent(this, StoryActivity.class));
        } else {
            Intent game = new Intent(this, GameActivity.class);
            game.putExtra("level", level);
            startActivity(game);
        }
    }
}
