package com.kidis.kalkulator;

import android.content.Context;
import android.graphics.*;
import android.view.View;

class GraphView extends View {
    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Parser parser = new Parser();
    private String formula = "sin(x)*x";
    private float range = 10;

    GraphView(Context c) {
        super(c);
        parser.deg = false;
    }
    void set(String f, float r) {
        formula = f;
        range = r;
        invalidate();
    }
    @Override
    protected void onDraw(Canvas c) {
        int w = getWidth(), h = getHeight();
        float unit = w / (2 * range);
        c.drawColor(0xFFB9D3B0);
        paint.setStrokeWidth(2);
        paint.setColor(0x6610240F);
        c.drawLine(0, h / 2f, w, h / 2f, paint);
        c.drawLine(w / 2f, 0, w / 2f, h, paint);
        paint.setColor(0xFFA83C00);
        paint.setStrokeWidth(6);
        float lastY = Float.NaN;
        for (int p = 0; p <= w; p += 3) {
            parser.x = java.math.BigDecimal.valueOf(p / unit - range);
            float y;
            try {
                y = h / 2f - parser.sci(formula).floatValue() * unit;
            } catch (RuntimeException e) {
                y = Float.NaN;
            }
            if (Math.abs(y - lastY) < h) c.drawLine(p - 3, lastY, p, y, paint);
            lastY = y;
        }
    }
}
