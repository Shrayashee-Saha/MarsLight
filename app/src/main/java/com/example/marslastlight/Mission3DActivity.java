package com.example.marslastlight;

import android.content.Context;
import android.content.Intent;
import android.opengl.GLSurfaceView;
import android.os.Bundle;
import android.view.Gravity;
import android.view.MotionEvent;
import android.widget.Button;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;

/** Levels 2 to 10: a 3D puzzle world where the level's algorithm is the rule. */
public class Mission3DActivity extends AppCompatActivity implements Mission3DRenderer.Listener {

    private int level;
    private Mission3DRenderer renderer;
    private Mission3DGLView glView;
    private TextView hud;
    private boolean finished = false;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        level = getIntent().getIntExtra("level", 2);
        float dp = getResources().getDisplayMetrics().density;

        FrameLayout root = new FrameLayout(this);
        root.setBackgroundColor(0xFF0B0D18);

        renderer = new Mission3DRenderer();
        renderer.setDensity(dp);
        renderer.setListener(this);
        MissionScenes.Scene first = MissionScenes.create(level);
        renderer.setScene(first);

        glView = new Mission3DGLView(this);
        glView.attach(renderer);
        root.addView(glView, new FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT));

        hud = new TextView(this);
        hud.setTextColor(0xFFE8ECF8);
        hud.setTextSize(14f);
        int pad = (int) (14 * dp);
        hud.setPadding(pad, pad, pad, pad);
        hud.setBackgroundColor(0xB80B0D18);
        hud.setText(first.title + "\n" + first.rule + "\n\n" + first.status);
        root.addView(hud, new FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.WRAP_CONTENT, Gravity.TOP));

        LinearLayout bar = new LinearLayout(this);
        bar.setOrientation(LinearLayout.HORIZONTAL);
        Button reset = new Button(this);
        reset.setText("RESET");
        reset.setAllCaps(false);
        reset.setOnClickListener(v -> resetScene());
        Button menu = new Button(this);
        menu.setText("MENU");
        menu.setAllCaps(false);
        menu.setOnClickListener(v -> finish());
        bar.addView(reset, new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));
        bar.addView(menu, new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));
        root.addView(bar, new FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.WRAP_CONTENT, Gravity.BOTTOM));

        setContentView(root);
    }

    @Override
    protected void onResume() {
        super.onResume();
        glView.onResume();
    }

    @Override
    protected void onPause() {
        glView.onPause();
        super.onPause();
    }

    private void resetScene() {
        finished = false;
        MissionScenes.Scene fresh = MissionScenes.create(level);
        renderer.setScene(fresh);
        hud.setText(fresh.title + "\n" + fresh.rule + "\n\n" + fresh.status);
    }

    @Override
    public void onStatus(String title, String rule, String status, boolean won) {
        hud.setText(title + "\n" + rule + "\n\n" + status);
        if (!won || finished) return;
        finished = true;
        Progress.unlock(this, level + 1);
        boolean more = level < LevelConfig.COUNT;
        new AlertDialog.Builder(this)
                .setTitle(more ? "Mission " + level + " complete" : "Campaign complete")
                .setMessage(status + (more ? "\n\nNext mission unlocked." : "\n\nMars is saved."))
                .setCancelable(false)
                .setNegativeButton("MENU", (d, w) -> finish())
                .setPositiveButton(more ? "NEXT MISSION" : "OK", (d, w) -> {
                    if (more) {
                        Intent next = new Intent(this, Mission3DActivity.class);
                        next.putExtra("level", level + 1);
                        finish();
                        startActivity(next);
                    } else {
                        finish();
                    }
                })
                .show();
    }

    /** The GL view: drag to orbit, short tap to pick a node. */
    static final class Mission3DGLView extends GLSurfaceView {
        private Mission3DRenderer renderer;
        private float downX, downY, lastX, lastY;
        private boolean moved;
        private final float slop;

        Mission3DGLView(Context c) {
            super(c);
            setEGLContextClientVersion(2);
            slop = 14f * c.getResources().getDisplayMetrics().density;
        }

        void attach(Mission3DRenderer r) {
            renderer = r;
            setRenderer(r);
            setRenderMode(RENDERMODE_CONTINUOUSLY);
        }

        @Override
        public boolean onTouchEvent(MotionEvent e) {
            if (renderer == null) return super.onTouchEvent(e);
            switch (e.getActionMasked()) {
                case MotionEvent.ACTION_DOWN:
                    downX = lastX = e.getX();
                    downY = lastY = e.getY();
                    moved = false;
                    return true;
                case MotionEvent.ACTION_MOVE: {
                    float dx = e.getX() - lastX, dy = e.getY() - lastY;
                    if (Math.hypot(e.getX() - downX, e.getY() - downY) > slop) moved = true;
                    if (moved) renderer.orbit(dx, dy);
                    lastX = e.getX();
                    lastY = e.getY();
                    return true;
                }
                case MotionEvent.ACTION_UP: {
                    if (!moved) {
                        final float x = e.getX(), y = e.getY();
                        final Mission3DRenderer r = renderer;
                        queueEvent(() -> r.pick(x, y));
                    }
                    return true;
                }
                default:
                    return true;
            }
        }
    }
}
