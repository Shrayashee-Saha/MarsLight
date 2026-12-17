package com.example.marslastlight;

import android.content.Intent;
import android.os.Bundle;
import android.widget.Button;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;

/** Shows the backstory one page at a time. Then starts Level 1 (for new players) or returns to the menu. */
public class StoryActivity extends AppCompatActivity {

    private int page = 0;
    private boolean replay = false;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_story);
        replay = getIntent().getBooleanExtra("replay", false);

        findViewById(R.id.btnSkip).setOnClickListener(v -> finishStory());
        findViewById(R.id.btnStoryNext).setOnClickListener(v -> {
            if (page < Story.PAGES.length - 1) {
                page++;
                show();
            } else {
                finishStory();
            }
        });
        show();
    }

    private void show() {
        ((TextView) findViewById(R.id.storyTitle)).setText(Story.TITLES[page]);
        ((TextView) findViewById(R.id.storyBody)).setText(Story.PAGES[page]);
        ((TextView) findViewById(R.id.storyCounter)).setText((page + 1) + " / " + Story.PAGES.length);
        Button next = findViewById(R.id.btnStoryNext);
        next.setText(page == Story.PAGES.length - 1 ? "BEGIN" : "NEXT");
    }

    private void finishStory() {
        Progress.setIntroSeen(this);
        if (!replay) {
            Intent game = new Intent(this, GameActivity.class);
            game.putExtra("level", 1);
            startActivity(game);
        }
        finish();
    }
}
