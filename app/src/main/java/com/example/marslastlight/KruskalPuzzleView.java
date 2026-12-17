package com.example.marslastlight;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.view.MotionEvent;
import android.view.View;

import com.example.marslastlight.algorithms.Kruskal;

import java.util.ArrayList;
import java.util.List;

/** 3D Tactical Interactive Kruskal MST Puzzle View for Mission 1 */
public class KruskalPuzzleView extends View {

    public interface Listener {
        void onPuzzleCompleted(boolean success, int playerCost, int optimalCost);
    }

    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final float[][] nodeCoords = {
        {150f, 200f}, {350f, 150f}, {600f, 200f},
        {750f, 400f}, {600f, 650f}, {350f, 600f},
        {150f, 500f}, {250f, 350f}, {500f, 400f}
    };
    private final List<Kruskal.Edge> allPossibleEdges = new ArrayList<>();
    private final List<Kruskal.Edge> playerEdges = new ArrayList<>();
    private int selectedNode = -1;
    private Listener listener;

    public KruskalPuzzleView(Context context) {
        super(context);
        generateEdges();
    }

    public void setListener(Listener l) { listener = l; }

    private void generateEdges() {
        for (int i = 0; i < nodeCoords.length; i++) {
            for (int j = i + 1; j < nodeCoords.length; j++) {
                float dist = (float) Math.hypot(nodeCoords[i][0] - nodeCoords[j][0], nodeCoords[i][1] - nodeCoords[j][1]);
                int weight = (int) (dist / 30f);
                allPossibleEdges.add(new Kruskal.Edge(i, j, weight));
            }
        }
    }

    @Override
    public boolean onTouchEvent(MotionEvent event) {
        if (event.getAction() == MotionEvent.ACTION_DOWN) {
            float x = event.getX(), y = event.getY();
            for (int i = 0; i < nodeCoords.length; i++) {
                float dx = nodeCoords[i][0] - x;
                float dy = nodeCoords[i][1] - y;
                if (dx * dx + dy * dy < 55f * 55f) {
                    if (selectedNode == -1) {
                        selectedNode = i;
                    } else if (selectedNode != i) {
                        toggleEdge(selectedNode, i);
                        selectedNode = -1;
                    }
                    invalidate();
                    return true;
                }
            }
        }
        return super.onTouchEvent(event);
    }

    private void toggleEdge(int u, int v) {
        Kruskal.Edge existing = null;
        for (Kruskal.Edge e : playerEdges) {
            if ((e.u == u && e.v == v) || (e.u == v && e.v == u)) {
                existing = e;
                break;
            }
        }
        if (existing != null) {
            playerEdges.remove(existing);
        } else {
            for (Kruskal.Edge e : allPossibleEdges) {
                if ((e.u == u && e.v == v) || (e.u == v && e.v == u)) {
                    playerEdges.add(e);
                    break;
                }
            }
        }
    }

    public void checkSolution() {
        List<Kruskal.Edge> optimalMST = Kruskal.findMST(nodeCoords.length, new ArrayList<>(allPossibleEdges));
        int optimalCost = 0;
        for (Kruskal.Edge e : optimalMST) optimalCost += e.weight;

        List<Kruskal.Edge> playerMSTCheck = Kruskal.findMST(nodeCoords.length, new ArrayList<>(playerEdges));
        boolean connected = playerMSTCheck.size() == nodeCoords.length - 1;
        // Cost of the tree the player actually needs; redundant extra edges are not charged
        int playerCost = 0;
        for (Kruskal.Edge e : playerMSTCheck) playerCost += e.weight;

        if (listener != null) {
            listener.onPuzzleCompleted(connected && playerCost <= optimalCost * 1.2f, playerCost, optimalCost);
        }
    }

    @Override
    protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        float density = getResources().getDisplayMetrics().density;

        // Dark tactical 3D sci-fi background
        paint.setStyle(Paint.Style.FILL);
        paint.setColor(0xFF0D101D);
        canvas.drawRect(0, 0, getWidth(), getHeight(), paint);

        // Tactical grid lines
        paint.setColor(0x1122D3EE);
        paint.setStrokeWidth(1f);
        for (float x = 0; x < getWidth(); x += 40f * density) {
            canvas.drawLine(x, 0, x, getHeight(), paint);
        }
        for (float y = 0; y < getHeight(); y += 40f * density) {
            canvas.drawLine(0, y, getWidth(), y, paint);
        }

        // Draw all possible links faintly
        paint.setStrokeWidth(1.5f * density);
        paint.setColor(0x2222D3EE);
        for (Kruskal.Edge e : allPossibleEdges) {
            canvas.drawLine(nodeCoords[e.u][0], nodeCoords[e.u][1], nodeCoords[e.v][0], nodeCoords[e.v][1], paint);
        }

        // Draw player connected power cables (glowing amber)
        for (Kruskal.Edge e : playerEdges) {
            paint.setStrokeWidth(6f * density);
            paint.setColor(0x55000000);
            canvas.drawLine(nodeCoords[e.u][0] + 3f, nodeCoords[e.u][1] + 3f, nodeCoords[e.v][0] + 3f, nodeCoords[e.v][1] + 3f, paint);

            paint.setStrokeWidth(4f * density);
            paint.setColor(0xFFFFC107);
            canvas.drawLine(nodeCoords[e.u][0], nodeCoords[e.u][1], nodeCoords[e.v][0], nodeCoords[e.v][1], paint);

            float mx = (nodeCoords[e.u][0] + nodeCoords[e.v][0]) / 2f;
            float my = (nodeCoords[e.u][1] + nodeCoords[e.v][1]) / 2f;
            paint.setStyle(Paint.Style.FILL);
            paint.setColor(0xEE0F1220);
            canvas.drawCircle(mx, my, 14f * density, paint);
            paint.setStyle(Paint.Style.STROKE);
            paint.setColor(0xFFFFC107);
            canvas.drawCircle(mx, my, 14f * density, paint);

            paint.setStyle(Paint.Style.FILL);
            paint.setColor(0xFFFFFFFF);
            paint.setTextSize(11f * density);
            paint.setTextAlign(Paint.Align.CENTER);
            canvas.drawText(String.valueOf(e.weight), mx, my + 4f * density, paint);
        }

        // Draw 3D tactical nodes (Habitats)
        for (int i = 0; i < nodeCoords.length; i++) {
            float cx = nodeCoords[i][0], cy = nodeCoords[i][1];
            paint.setStyle(Paint.Style.FILL);
            paint.setColor(0x77000000);
            canvas.drawCircle(cx + 4f, cy + 4f, 24f * density, paint);

            paint.setColor(i == selectedNode ? 0xFFFF6B6B : 0xFF22D3EE);
            canvas.drawCircle(cx, cy, 24f * density, paint);

            paint.setColor(0xFF0F1220);
            canvas.drawCircle(cx, cy, 19f * density, paint);

            paint.setColor(0xFFFFFFFF);
            paint.setTextSize(13f * density);
            paint.setTextAlign(Paint.Align.CENTER);
            canvas.drawText("H" + i, cx, cy + 5f * density, paint);
        }
    }
}
