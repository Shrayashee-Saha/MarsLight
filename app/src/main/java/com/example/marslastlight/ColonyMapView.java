package com.example.marslastlight;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.view.MotionEvent;
import android.view.View;

/** Isometric Colony Map View inspired by Surviving Mars strategy UI */
public class ColonyMapView extends View {

    public interface Listener {
        void onBuildingSelected(String buildingName);
    }

    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Building[] buildings = {
        new Building("Command Dome", 400f, 300f, 0xFF22D3EE, "Core Colony Hub"),
        new Building("Solar Farm Alpha", 250f, 450f, 0xFFFFC107, "+15 Power / day"),
        new Building("Oxygen Extractor", 550f, 400f, 0xFF1E3A5F, "+20 Oxygen / day"),
        new Building("Water Condenser", 350f, 600f, 0xFF228B22, "+18 Water / day"),
        new Building("Hydroponic Greenhouse", 650f, 550f, 0xFF4CAF50, "+25 Food / day"),
        new Building("Research Lab", 500f, 220f, 0xFF9C27B0, "+10 Science / day")
    };
    private Listener listener;
    private int selectedBuilding = 0;

    public static class Building {
        public final String name;
        public final float x, y;
        public final int color;
        public final String status;
        public Building(String name, float x, float y, int color, String status) {
            this.name = name;
            this.x = x;
            this.y = y;
            this.color = color;
            this.status = status;
        }
    }

    public ColonyMapView(Context context) {
        super(context);
    }

    public void setListener(Listener l) { listener = l; }

    @Override
    public boolean onTouchEvent(MotionEvent event) {
        if (event.getAction() == MotionEvent.ACTION_DOWN) {
            float x = event.getX(), y = event.getY();
            for (int i = 0; i < buildings.length; i++) {
                Building b = buildings[i];
                if (Math.hypot(b.x - x, b.y - y) < 55f) {
                    selectedBuilding = i;
                    if (listener != null) listener.onBuildingSelected(b.name + " (" + b.status + ")");
                    invalidate();
                    return true;
                }
            }
        }
        return super.onTouchEvent(event);
    }

    @Override
    protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        float density = getResources().getDisplayMetrics().density;

        paint.setStyle(Paint.Style.FILL);
        paint.setColor(0xFF8E4A3A);
        canvas.drawRect(0, 0, getWidth(), getHeight(), paint);

        paint.setColor(0xFFD35400);
        canvas.drawRect(0, 0, getWidth(), getHeight() * 0.35f, paint);

        paint.setStrokeWidth(3f * density);
        paint.setColor(0xAA22D3EE);
        for (int i = 0; i < buildings.length; i++) {
            for (int j = i + 1; j < buildings.length; j++) {
                Building b1 = buildings[i], b2 = buildings[j];
                canvas.drawLine(b1.x, b1.y, b2.x, b2.y, paint);
            }
        }

        for (int i = 0; i < buildings.length; i++) {
            Building b = buildings[i];
            float cx = b.x, cy = b.y;

            paint.setStyle(Paint.Style.FILL);
            paint.setColor(0x55000000);
            canvas.drawOval(cx - 30f * density, cy + 10f * density, cx + 30f * density, cy + 25f * density, paint);

            paint.setColor(0xFF2C324F);
            canvas.drawCircle(cx, cy, 26f * density, paint);

            paint.setColor(b.color);
            canvas.drawCircle(cx, cy - 4f * density, 20f * density, paint);

            if (i == selectedBuilding) {
                paint.setStyle(Paint.Style.STROKE);
                paint.setStrokeWidth(2.5f * density);
                paint.setColor(0xFFFFFFFF);
                canvas.drawCircle(cx, cy, 32f * density, paint);
            }

            paint.setStyle(Paint.Style.FILL);
            paint.setColor(0xFFFFFFFF);
            paint.setTextSize(11f * density);
            paint.setTextAlign(Paint.Align.CENTER);
            canvas.drawText(b.name, cx, cy + 42f * density, paint);
        }
    }
}
