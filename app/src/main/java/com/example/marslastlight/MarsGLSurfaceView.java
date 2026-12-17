package com.example.marslastlight;

import android.content.Context;
import android.opengl.GLSurfaceView;
import android.util.AttributeSet;
import android.view.MotionEvent;

/** The 3D game surface. Handles the floating joystick and passes it to the renderer. */
public class MarsGLSurfaceView extends GLSurfaceView {

    private MarsRenderer renderer;
    private final float radius;
    private float baseX, baseY;

    public MarsGLSurfaceView(Context context, AttributeSet attrs) {
        super(context, attrs);
        setEGLContextClientVersion(2);
        radius = 60f * context.getResources().getDisplayMetrics().density;
    }

    /** Creates the renderer for one level. Call once, before the activity resumes. */
    public void init(LevelConfig level, MarsRenderer.Listener listener) {
        renderer = new MarsRenderer(getContext(), level);
        renderer.setListener(listener);
        setRenderer(renderer);
        setRenderMode(RENDERMODE_CONTINUOUSLY);
    }

    /** Starts the timer and movement (called when the briefing is closed). */
    public void start() {
        if (renderer != null) renderer.start();
    }

    public void setJoystick(float x, float y) {
        if (renderer != null) {
            renderer.joyX = x;
            renderer.joyY = y;
        }
    }

    /** Tells the renderer how a puzzle ended. Runs on the GL thread. */
    public void resolvePuzzle(int tx, int ty, boolean success) {
        if (renderer != null) queueEvent(() -> renderer.resolvePuzzle(tx, ty, success));
    }

    /** Runs SCAN ROUTE on the GL thread. */
    public void scan() {
        if (renderer != null) queueEvent(renderer::scan);
    }

    @Override
    public boolean onTouchEvent(MotionEvent e) {
        if (renderer == null) return super.onTouchEvent(e);
        switch (e.getActionMasked()) {
            case MotionEvent.ACTION_DOWN:
                baseX = e.getX();
                baseY = e.getY();
                renderer.joyX = 0f;
                renderer.joyY = 0f;
                return true;
            case MotionEvent.ACTION_MOVE: {
                float dx = e.getX() - baseX, dy = e.getY() - baseY;
                float d = (float) Math.sqrt(dx * dx + dy * dy);
                if (d > radius && d > 0f) {
                    dx = dx / d * radius;
                    dy = dy / d * radius;
                }
                renderer.joyX = dx / radius;
                renderer.joyY = dy / radius;
                return true;
            }
            case MotionEvent.ACTION_UP:
            case MotionEvent.ACTION_CANCEL:
                renderer.joyX = 0f;
                renderer.joyY = 0f;
                return true;
        }
        return super.onTouchEvent(e);
    }
}
