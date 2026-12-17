package com.example.marslastlight;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.view.MotionEvent;
import android.view.View;

import com.example.marslastlight.algorithms.EdmondsKarp;

/** 3D Tactical Interactive Pipe Flow Puzzle for Mission 3 (Edmonds-Karp) */
public class FlowPuzzleView extends View {

    public interface Listener {
        void onPuzzleCompleted(boolean success, int flowAchieved, int targetFlow);
    }

    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final int[][] capacities = {
        {0, 10, 10, 0, 0, 0},
        {0, 0, 5, 8, 0, 0},
        {0, 2, 0, 0, 8, 0},
        {0, 0, 5, 0, 0, 10},
        {0, 0, 0, 4, 0, 4},
        {0, 0, 0, 0, 0, 0}
    };
    private final float[][] nodeCoords = {
        {120f, 350f}, {350f, 180f}, {350f, 550f},
        {600f, 180f}, {600f, 550f}, {840f, 350f}
    };
    private Listener listener;
    private float pulseAnim = 0f;

    public FlowPuzzleView(Context context) {
        super(context);
    }

    public void setListener(Listener l) { listener = l; }

    @Override
    public boolean onTouchEvent(MotionEvent event) {
        if (event.getAction() == MotionEvent.ACTION_DOWN) {
            float x = event.getX(), y = event.getY();
            for (int i = 0; i < capacities.length; i++) {
                for (int j = 0; j < capacities[0].length; j++) {
                    if (capacities[i][j] > 0) {
                        float mx = (nodeCoords[i][0] + nodeCoords[j][0]) / 2f;
                        float my = (nodeCoords[i][1] + nodeCoords[j][1]) / 2f;
                        if (Math.hypot(mx - x, my - y) < 45f) {
                            capacities[i][j] += 5;
                            if (capacities[i][j] > 25) capacities[i][j] = 5;
                            invalidate();
                            return true;
                        }
                    }
                }
            }
        }
        return super.onTouchEvent(event);
    }

    public void checkSolution() {
        int maxFlow = EdmondsKarp.maxFlow(capacities, 0, 5);
        boolean success = maxFlow >= 18;
        if (listener != null) {
            listener.onPuzzleCompleted(success, maxFlow, 18);
        }
    }

    @Override
    protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        pulseAnim += 0.05f;
        float density = getResources().getDisplayMetrics().density;

        paint.setStyle(Paint.Style.FILL);
        paint.setColor(0xFF0D101D);
        canvas.drawRect(0, 0, getWidth(), getHeight(), paint);

        paint.setColor(0x1122D3EE);
        paint.setStrokeWidth(1f);
        for (float x = 0; x < getWidth(); x += 40f * density) {
            canvas.drawLine(x, 0, x, getHeight(), paint);
        }
        for (float y = 0; y < getHeight(); y += 40f * density) {
            canvas.drawLine(0, y, getWidth(), y, paint);
        }

        for (int i = 0; i < capacities.length; i++) {
            for (int j = 0; j < capacities[0].length; j++) {
                if (capacities[i][j] > 0) {
                    paint.setStrokeWidth(8f * density);
                    paint.setColor(0x55000000);
                    canvas.drawLine(nodeCoords[i][0] + 3f, nodeCoords[i][1] + 3f, nodeCoords[j][0] + 3f, nodeCoords[j][1] + 3f, paint);

                    paint.setStrokeWidth(5f * density);
                    paint.setColor(0xFF1E3A5F);
                    canvas.drawLine(nodeCoords[i][0], nodeCoords[i][1], nodeCoords[j][0], nodeCoords[j][1], paint);

                    paint.setStrokeWidth(2f * density);
                    paint.setColor(0xFF22D3EE);
                    canvas.drawLine(nodeCoords[i][0], nodeCoords[i][1], nodeCoords[j][0], nodeCoords[j][1], paint);

                    float mx = (nodeCoords[i][0] + nodeCoords[j][0]) / 2f;
                    float my = (nodeCoords[i][1] + nodeCoords[j][1]) / 2f;
                    paint.setStyle(Paint.Style.FILL);
                    paint.setColor(0xEE0F1220);
                    canvas.drawCircle(mx, my, 16f * density, paint);
                    paint.setStyle(Paint.Style.STROKE);
                    paint.setColor(0xFF22D3EE);
                    canvas.drawCircle(mx, my, 16f * density, paint);

                    paint.setStyle(Paint.Style.FILL);
                    paint.setColor(0xFFFFFFFF);
                    paint.setTextSize(11f * density);
                    paint.setTextAlign(Paint.Align.CENTER);
                    canvas.drawText(String.valueOf(capacities[i][j]), mx, my + 4f * density, paint);
                }
            }
        }

        for (int i = 0; i < nodeCoords.length; i++) {
            float cx = nodeCoords[i][0], cy = nodeCoords[i][1];
            paint.setStyle(Paint.Style.FILL);
            paint.setColor(0x77000000);
            canvas.drawCircle(cx + 4f, cy + 4f, 26f * density, paint);

            paint.setColor(i == 0 ? 0xFFFFC107 : (i == 5 ? 0xFF22D3EE : 0xFF8E4A3A));
            canvas.drawCircle(cx, cy, 26f * density, paint);

            paint.setColor(0xFF0F1220);
            canvas.drawCircle(cx, cy, 21f * density, paint);

            paint.setColor(0xFFFFFFFF);
            paint.setTextSize(13f * density);
            paint.setTextAlign(Paint.Align.CENTER);
            String label = i == 0 ? "SRC" : (i == 5 ? "SINK" : "H" + i);
            canvas.drawText(label, cx, cy + 5f * density, paint);
        }

        postInvalidateOnAnimation();
    }
}
