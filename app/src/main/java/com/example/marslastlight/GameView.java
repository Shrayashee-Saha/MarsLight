package com.example.marslastlight;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.DashPathEffect;
import android.graphics.Paint;
import android.graphics.Path;
import android.util.AttributeSet;
import android.view.MotionEvent;
import android.view.View;

import java.util.List;

/** Draws the Mars map, the astronaut, the permanent joystick controller and the Dijkstra scanned route. Runs the game loop. */
public class GameView extends View {

    public interface Listener {
        void onStats(int oxygen, int energy, String message);
        void onFinished(boolean won);
    }

    private final World world = new World(LevelConfig.get(1));
    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint textPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final float density;
    private final float tile;            // tile size in pixels
    private final float speed = 3.5f;    // tiles per second
    private final float joyRadius;

    private Listener listener;

    // player position in tile units
    private float px, py;
    private float oxygen = 100f, energy = 100f;
    private boolean finished = false, won = false, notified = false;
    private long lastFrame = 0;
    private float clock = 0;
    private String message = "Find the stranded rover!";
    private float messageTime = 0;

    // controller joystick (permanent at bottom left)
    private boolean joyActive = false;
    private float joyBaseX, joyBaseY, knobX, knobY;
    private float joyDX, joyDY;          // -1..1

    // scanned route (Dijkstra result), shown for a few seconds
    private List<int[]> route = null;
    private float routeTime = 0;

    public GameView(Context context, AttributeSet attrs) {
        super(context, attrs);
        density = context.getResources().getDisplayMetrics().density;
        tile = 40f * density;
        joyRadius = 60f * density;
        px = world.startX + 0.5f;
        py = world.startY + 0.5f;
        setKeepScreenOn(true);
    }

    public void setListener(Listener l) {
        listener = l;
    }

    /** Called by the SCAN ROUTE button. */
    public void scan() {
        if (finished) return;
        List<int[]> p = world.findPath((int) px, (int) py, world.roverX(0), world.roverY(0));
        if (p == null) {
            setMessage("No safe route found");
            return;
        }
        route = p;
        routeTime = 8f;
        setMessage("Dijkstra Route: " + (p.size() - 1) + " steps, effort " + world.pathCost(p));
    }

    private void setMessage(String m) {
        message = m;
        messageTime = 3f;
    }

    @Override
    public boolean onTouchEvent(MotionEvent e) {
        float x = e.getX(), y = e.getY();
        float defaultBaseX = 100f * density;
        float defaultBaseY = getHeight() - 120f * density;

        switch (e.getActionMasked()) {
            case MotionEvent.ACTION_DOWN:
                joyActive = true;
                if (Math.hypot(x - defaultBaseX, y - defaultBaseY) < joyRadius * 1.8f) {
                    joyBaseX = defaultBaseX;
                    joyBaseY = defaultBaseY;
                } else {
                    joyBaseX = x;
                    joyBaseY = y;
                }
                knobX = joyBaseX;
                knobY = joyBaseY;
                joyDX = 0;
                joyDY = 0;
                return true;
            case MotionEvent.ACTION_MOVE: {
                float dx = x - joyBaseX, dy = y - joyBaseY;
                float d = (float) Math.sqrt(dx * dx + dy * dy);
                if (d > joyRadius && d > 0) {
                    dx = dx / d * joyRadius;
                    dy = dy / d * joyRadius;
                }
                knobX = joyBaseX + dx;
                knobY = joyBaseY + dy;
                joyDX = dx / joyRadius;
                joyDY = dy / joyRadius;
                return true;
            }
            case MotionEvent.ACTION_UP:
            case MotionEvent.ACTION_CANCEL:
                joyActive = false;
                joyDX = 0;
                joyDY = 0;
                return true;
        }
        return super.onTouchEvent(e);
    }

    private boolean collides(float x, float y) {
        float r = 0.3f;
        return world.isRock((int) (x - r), (int) (y - r)) || world.isRock((int) (x + r), (int) (y - r))
            || world.isRock((int) (x - r), (int) (y + r)) || world.isRock((int) (x + r), (int) (y + r));
    }

    private void update(float dt) {
        clock += dt;
        if (messageTime > 0) messageTime -= dt;
        if (routeTime > 0) routeTime -= dt;
        if (finished) return;

        boolean moving = joyActive && (Math.abs(joyDX) > 0.15f || Math.abs(joyDY) > 0.15f);
        if (moving) {
            float nx = px + joyDX * speed * dt;
            if (!collides(nx, py)) px = nx;
            float ny = py + joyDY * speed * dt;
            if (!collides(px, ny)) py = ny;
        }

        int tx = (int) px, ty = (int) py;
        int t = world.tiles[ty][tx];
        float drain = 0.5f + (moving ? 0.4f : 0f);       // breathing plus exertion
        if (t == World.CANYON) drain += 3f;              // dangerous air in canyons
        oxygen -= drain * dt;
        energy -= (moving ? 0.6f : 0.2f) * dt;
        if (energy <= 0) {
            energy = 0;
            oxygen -= 2f * dt;                           // no power: life support struggles
        }

        if (t == World.O2) {
            oxygen = Math.min(100f, oxygen + 25f);
            world.tiles[ty][tx] = World.SAND;
            setMessage("+25 oxygen tank");
        } else if (t == World.POWER) {
            energy = Math.min(100f, energy + 20f);
            world.tiles[ty][tx] = World.SAND;
            setMessage("+20 energy cell");
        }
        oxygen = Math.max(0f, oxygen);

        float dr = (float) Math.hypot(px - (world.roverX(0) + 0.5f), py - (world.roverY(0) + 0.5f));
        if (dr < 1.5f) {
            finished = true;
            won = true;
        } else if (oxygen <= 0f) {
            finished = true;
            won = false;
        }

        if (listener != null) {
            listener.onStats((int) oxygen, (int) energy, message);
            if (finished && !notified) {
                notified = true;
                listener.onFinished(won);
            }
        }
    }

    private int tileColor(int t) {
        switch (t) {
            case World.ROCK:   return 0xFF5B3428;
            case World.CRATER: return 0xFF8E4A3A;
            case World.CANYON: return 0xFF2C1417;
            case World.O2:     return 0xFF22D3EE;
            case World.POWER:  return 0xFFFFC107;
            default:           return 0xFFC1694F;    // sand
        }
    }

    @Override
    protected void onDraw(Canvas c) {
        long now = System.nanoTime();
        float dt = lastFrame == 0 ? 0f : (now - lastFrame) / 1e9f;
        lastFrame = now;
        if (dt > 0.1f) dt = 0.1f;
        update(dt);

        int w = getWidth(), h = getHeight();
        c.drawColor(0xFF0F1220);
        float camX = clamp(px * tile - w / 2f, 0, World.W * tile - w);
        float camY = clamp(py * tile - h / 2f, 0, World.H * tile - h);

        // terrain grid with fog of war
        int x0 = Math.max(0, (int) (camX / tile));
        int x1 = Math.min(World.W - 1, (int) ((camX + w) / tile) + 1);
        int y0 = Math.max(0, (int) (camY / tile));
        int y1 = Math.min(World.H - 1, (int) ((camY + h) / tile) + 1);
        for (int y = y0; y <= y1; y++) {
            for (int x = x0; x <= x1; x++) {
                float left = x * tile - camX, top = y * tile - camY;
                int t = world.tiles[y][x];
                paint.setStyle(Paint.Style.FILL);
                paint.setColor(tileColor(t));
                c.drawRect(left, top, left + tile, top + tile, paint);
                if (t == World.O2 || t == World.POWER) {
                    paint.setColor(0x88FFFFFF);
                    c.drawCircle(left + tile / 2, top + tile / 2, tile * 0.2f, paint);
                }
                float d = (float) Math.hypot(x + 0.5f - px, y + 0.5f - py);
                if (d > 6.5f) {
                    paint.setColor(0xDD05060C);
                    c.drawRect(left, top, left + tile, top + tile, paint);
                }
            }
        }

        // scanned route from Dijkstra with directional arrows
        if (route != null && routeTime > 0) {
            Path p = new Path();
            boolean first = true;
            for (int[] s : route) {
                float cx = (s[0] + 0.5f) * tile - camX, cy = (s[1] + 0.5f) * tile - camY;
                if (first) {
                    p.moveTo(cx, cy);
                    first = false;
                } else {
                    p.lineTo(cx, cy);
                }
            }
            paint.setStyle(Paint.Style.STROKE);
            paint.setStrokeWidth(4f * density);
            paint.setColor(0xFFFFC107);
            paint.setPathEffect(new DashPathEffect(new float[]{12f * density, 8f * density}, 0));
            c.drawPath(p, paint);
            paint.setPathEffect(null);

            // Draw directional path arrows along Dijkstra route
            for (int i = 0; i < route.size() - 1; i++) {
                int[] s1 = route.get(i);
                int[] s2 = route.get(i + 1);
                float rx1 = (s1[0] + 0.5f) * tile - camX;
                float ry1 = (s1[1] + 0.5f) * tile - camY;
                float rx2 = (s2[0] + 0.5f) * tile - camX;
                float ry2 = (s2[1] + 0.5f) * tile - camY;
                drawArrowHead(c, rx1, ry1, rx2, ry2, density);
            }
        }

        // rover beacon, visible when close
        float rx = (world.roverX(0) + 0.5f) * tile - camX, ry = (world.roverY(0) + 0.5f) * tile - camY;
        float rd = (float) Math.hypot(px - (world.roverX(0) + 0.5f), py - (world.roverY(0) + 0.5f));
        if (rd < 10f) {
            paint.setStyle(Paint.Style.FILL);
            paint.setColor(0xFFFF6B6B);
            c.drawCircle(rx, ry, tile * 0.35f, paint);
            paint.setStyle(Paint.Style.STROKE);
            paint.setStrokeWidth(3f * density);
            paint.setColor(0x88FF6B6B);
            c.drawCircle(rx, ry, tile * (0.5f + 0.2f * (float) Math.sin(clock * 4)), paint);
            paint.setStyle(Paint.Style.FILL);
        }

        // astronaut
        float sx = px * tile - camX, sy = py * tile - camY;
        paint.setColor(0xFFF2F2F2);
        c.drawCircle(sx, sy, tile * 0.32f, paint);
        paint.setColor(0xFF1E3A5F);
        c.drawCircle(sx, sy - tile * 0.05f, tile * 0.18f, paint);

        // compass arrow pointing at the rover
        float ang = (float) Math.atan2(world.roverY(0) + 0.5f - py, world.roverX(0) + 0.5f - px);
        c.save();
        c.translate(w / 2f, h * 0.2f);
        c.rotate((float) Math.toDegrees(ang) + 90f);
        Path arrow = new Path();
        arrow.moveTo(0, -14f * density);
        arrow.lineTo(9f * density, 10f * density);
        arrow.lineTo(-9f * density, 10f * density);
        arrow.close();
        paint.setColor(0xFFFFC107);
        c.drawPath(arrow, paint);
        c.restore();

        // Permanent Onscreen Controller D-Pad / Joystick Overlay
        float baseCX = joyActive ? joyBaseX : 100f * density;
        float baseCY = joyActive ? joyBaseY : h - 120f * density;
        float kX = joyActive ? knobX : baseCX;
        float kY = joyActive ? knobY : baseCY;

        paint.setStyle(Paint.Style.FILL);
        paint.setColor(0x4415192D);
        c.drawCircle(baseCX, baseCY, joyRadius, paint);
        paint.setStyle(Paint.Style.STROKE);
        paint.setStrokeWidth(2f * density);
        paint.setColor(0xFF22D3EE);
        c.drawCircle(baseCX, baseCY, joyRadius, paint);

        paint.setStyle(Paint.Style.FILL);
        paint.setColor(joyActive ? 0xEE22D3EE : 0xAAFFC107);
        c.drawCircle(kX, kY, joyRadius * 0.4f, paint);

        // Controller labels
        textPaint.setTextSize(12f * density);
        textPaint.setColor(0xFFFFFFFF);
        textPaint.setTextAlign(Paint.Align.CENTER);
        textPaint.setFakeBoldText(true);
        c.drawText("▲", baseCX, baseCY - joyRadius + 18f * density, textPaint);
        c.drawText("▼", baseCX, baseCY + joyRadius - 6f * density, textPaint);
        c.drawText("◄", baseCX - joyRadius + 12f * density, baseCY + 4f * density, textPaint);
        c.drawText("►", baseCX + joyRadius - 12f * density, baseCY + 4f * density, textPaint);

        if (finished) {
            c.drawColor(0x99000000);
        } else {
            postInvalidateOnAnimation();
        }
    }

    private void drawArrowHead(Canvas canvas, float x1, float y1, float x2, float y2, float density) {
        float angle = (float) Math.atan2(y2 - y1, x2 - x1);
        float arrowLen = 14f * density;
        float arrowAngle = (float) Math.toRadians(30);

        float px1 = x2 - arrowLen * (float) Math.cos(angle - arrowAngle);
        float py1 = y2 - arrowLen * (float) Math.sin(angle - arrowAngle);
        float px2 = x2 - arrowLen * (float) Math.cos(angle + arrowAngle);
        float py2 = y2 - arrowLen * (float) Math.sin(angle + arrowAngle);

        Path arrowPath = new Path();
        arrowPath.moveTo(x2, y2);
        arrowPath.lineTo(px1, py1);
        arrowPath.lineTo(px2, py2);
        arrowPath.close();

        Paint fillPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        fillPaint.setStyle(Paint.Style.FILL);
        fillPaint.setColor(0xFFFFC107);
        canvas.drawPath(arrowPath, fillPaint);
    }

    private static float clamp(float v, float lo, float hi) {
        return Math.max(lo, Math.min(hi, v));
    }
}
