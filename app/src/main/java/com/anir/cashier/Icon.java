package com.anir.cashier;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;
import android.view.View;

public class Icon extends View {
    public static final int CART = 0, BOX = 1, RECEIPT = 2, CHART = 3, GEAR = 4, PLUS = 5, MINUS = 6, SCAN = 7;

    private final int kind;
    private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
    private int color;

    public Icon(Context c, int kind, int color) {
        super(c);
        this.kind = kind;
        this.color = color;
        p.setStyle(Paint.Style.STROKE);
        p.setStrokeCap(Paint.Cap.ROUND);
        p.setStrokeJoin(Paint.Join.ROUND);
        p.setColor(color);
    }

    public void setColor(int c) {
        color = c;
        p.setColor(c);
        invalidate();
    }

    @Override
    protected void onDraw(Canvas canvas) {
        float w = getWidth(), h = getHeight();
        float s = Math.min(w, h);
        float ox = (w - s) / 2f, oy = (h - s) / 2f;
        p.setStrokeWidth(s * 0.085f);
        float l = ox + s * 0.14f, t = oy + s * 0.14f, r = ox + s * 0.86f, b = oy + s * 0.86f;
        switch (kind) {
            case CART: {
                Path path = new Path();
                path.moveTo(l, t + s * 0.04f);
                path.lineTo(l + s * 0.12f, t + s * 0.04f);
                path.lineTo(l + s * 0.26f, b - s * 0.22f);
                path.lineTo(r - s * 0.04f, b - s * 0.22f);
                path.lineTo(r, t + s * 0.22f);
                path.lineTo(l + s * 0.18f, t + s * 0.22f);
                canvas.drawPath(path, p);
                canvas.drawCircle(l + s * 0.34f, b - s * 0.04f, s * 0.05f, p);
                canvas.drawCircle(r - s * 0.14f, b - s * 0.04f, s * 0.05f, p);
                break;
            }
            case BOX: {
                RectF rect = new RectF(l, t + s * 0.12f, r, b);
                canvas.drawRoundRect(rect, s * 0.08f, s * 0.08f, p);
                canvas.drawLine(l, t + s * 0.34f, r, t + s * 0.34f, p);
                canvas.drawLine(l + s * 0.3f, t + s * 0.34f, l + s * 0.3f, t + s * 0.12f, p);
                break;
            }
            case RECEIPT: {
                Path path = new Path();
                path.moveTo(l, t);
                path.lineTo(r, t);
                path.lineTo(r, b);
                path.lineTo(r - s * 0.14f, b - s * 0.1f);
                path.lineTo(l + s * 0.14f, b);
                path.lineTo(l, b - s * 0.1f);
                path.close();
                canvas.drawPath(path, p);
                canvas.drawLine(l + s * 0.16f, t + s * 0.22f, r - s * 0.16f, t + s * 0.22f, p);
                canvas.drawLine(l + s * 0.16f, t + s * 0.42f, r - s * 0.16f, t + s * 0.42f, p);
                break;
            }
            case CHART: {
                canvas.drawLine(l, b, r, b, p);
                float bw = (r - l) / 5f;
                canvas.drawLine(l + bw, b - s * 0.1f, l + bw, b - s * 0.34f, p);
                canvas.drawLine(l + bw * 2.5f, b - s * 0.1f, l + bw * 2.5f, b - s * 0.56f, p);
                canvas.drawLine(l + bw * 4f, b - s * 0.1f, l + bw * 4f, b - s * 0.76f, p);
                break;
            }
            case GEAR: {
                canvas.drawCircle(ox + s / 2f, oy + s / 2f, s * 0.2f, p);
                for (int i = 0; i < 8; i++) {
                    double a = Math.PI * i / 4.0;
                    float cx = ox + s / 2f, cy = oy + s / 2f;
                    canvas.drawLine(cx + (float) Math.cos(a) * s * 0.28f, cy + (float) Math.sin(a) * s * 0.28f,
                            cx + (float) Math.cos(a) * s * 0.38f, cy + (float) Math.sin(a) * s * 0.38f, p);
                }
                break;
            }
            case PLUS: {
                canvas.drawLine(ox + s / 2f, t + s * 0.08f, ox + s / 2f, b - s * 0.08f, p);
                canvas.drawLine(l + s * 0.08f, oy + s / 2f, r - s * 0.08f, oy + s / 2f, p);
                break;
            }
            case MINUS: {
                canvas.drawLine(l + s * 0.08f, oy + s / 2f, r - s * 0.08f, oy + s / 2f, p);
                break;
            }
            case SCAN: {
                float a = s * 0.16f;
                canvas.drawLine(l, t + a, l, t, p);
                canvas.drawLine(l, t, l + a, t, p);
                canvas.drawLine(r - a, t, r, t, p);
                canvas.drawLine(r, t, r, t + a, p);
                canvas.drawLine(l, b - a, l, b, p);
                canvas.drawLine(l, b, l + a, b, p);
                canvas.drawLine(r - a, b, r, b, p);
                canvas.drawLine(r, b, r, b - a, p);
                canvas.drawLine(l + s * 0.1f, oy + s / 2f, r - s * 0.1f, oy + s / 2f, p);
                break;
            }
            default: {
                RectF rect = new RectF(l, t + s * 0.08f, r, t + s * 0.3f);
                canvas.drawRoundRect(rect, s * 0.04f, s * 0.04f, p);
                RectF rect2 = new RectF(l, t + s * 0.39f, r, t + s * 0.61f);
                canvas.drawRoundRect(rect2, s * 0.04f, s * 0.04f, p);
                RectF rect3 = new RectF(l, t + s * 0.7f, r, t + s * 0.92f);
                canvas.drawRoundRect(rect3, s * 0.04f, s * 0.04f, p);
                break;
            }
        }
    }
}
