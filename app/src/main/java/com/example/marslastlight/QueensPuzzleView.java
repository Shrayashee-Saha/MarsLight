package com.example.marslastlight;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.view.MotionEvent;
import android.view.View;

import com.example.marslastlight.algorithms.NQueens;

import java.util.List;

/** Interactive N-Queens Antenna Grid Puzzle View for Mission 9 */
public class QueensPuzzleView extends View {

    public interface Listener {
        void onPuzzleCompleted(boolean success);
    }

    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final int n = 4;
    private final int[] board = new int[n];
    private Listener listener;

    public QueensPuzzleView(Context context) {
        super(context);
        java.util.Arrays.fill(board, -1);
    }

    public void setListener(Listener l) { listener = l; }

    @Override
    public boolean onTouchEvent(MotionEvent event) {
        if (event.getAction() == MotionEvent.ACTION_DOWN) {
            float size = Math.min(getWidth(), getHeight()) * 0.8f;
            float startX = (getWidth() - size) / 2f;
            float startY = (getHeight() - size) / 2f;
            float cellSize = size / n;

            float x = event.getX() - startX;
            float y = event.getY() - startY;

            if (x >= 0 && x <= size && y >= 0 && y <= size) {
                int col = (int) (x / cellSize);
                int row = (int) (y / cellSize);

                if (board[row] == col) {
                    board[row] = -1;
                } else {
                    board[row] = col;
                }
                invalidate();
                return true;
            }
        }
        return super.onTouchEvent(event);
    }

    public void checkSolution() {
        List<int[]> solutions = NQueens.solveNQueens(n);
        boolean valid = false;
        for (int[] sol : solutions) {
            boolean match = true;
            for (int r = 0; r < n; r++) {
                if (board[r] != sol[r]) {
                    match = false;
                    break;
                }
            }
            if (match) {
                valid = true;
                break;
            }
        }
        if (listener != null) {
            listener.onPuzzleCompleted(valid);
        }
    }

    @Override
    protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        float density = getResources().getDisplayMetrics().density;

        paint.setColor(0xFF1B2036);
        canvas.drawRect(0, 0, getWidth(), getHeight(), paint);

        float size = Math.min(getWidth(), getHeight()) * 0.8f;
        float startX = (getWidth() - size) / 2f;
        float startY = (getHeight() - size) / 2f;
        float cellSize = size / n;

        for (int r = 0; r < n; r++) {
            for (int c = 0; c < n; c++) {
                paint.setStyle(Paint.Style.FILL);
                paint.setColor((r + c) % 2 == 0 ? 0xFF2C324F : 0xFF1B2036);
                canvas.drawRect(startX + c * cellSize, startY + r * cellSize, startX + (c + 1) * cellSize, startY + (r + 1) * cellSize, paint);

                paint.setStyle(Paint.Style.STROKE);
                paint.setStrokeWidth(1f * density);
                paint.setColor(0x4422D3EE);
                canvas.drawRect(startX + c * cellSize, startY + r * cellSize, startX + (c + 1) * cellSize, startY + (r + 1) * cellSize, paint);

                if (board[r] == c) {
                    paint.setStyle(Paint.Style.FILL);
                    paint.setColor(0xFFFF6B6B);
                    canvas.drawCircle(startX + (c + 0.5f) * cellSize, startY + (r + 0.5f) * cellSize, cellSize * 0.35f, paint);
                    paint.setColor(0xFFFFFFFF);
                    paint.setTextSize(14f * density);
                    paint.setTextAlign(Paint.Align.CENTER);
                    canvas.drawText("📡", startX + (c + 0.5f) * cellSize, startY + (r + 0.5f) * cellSize + 5f * density, paint);
                }
            }
        }
    }
}
