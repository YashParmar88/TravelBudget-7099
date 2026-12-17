package com.travelbudget.app.utils;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.DashPathEffect;
import android.graphics.Paint;
import android.graphics.RectF;
import android.util.AttributeSet;
import android.view.MotionEvent;
import android.view.View;

import androidx.annotation.Nullable;

/**
 * TravelBudget - Draggable 4-Corner Crop Overlay for Receipt Photos
 * @author Yash Parmar
 */
public class CropOverlayView extends View {

    private final Paint borderPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint handlePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint dimPaint = new Paint();

    private final RectF cropRect = new RectF();
    private boolean initialized = false;
    private int activeCorner = -1; // 0=TL, 1=TR, 2=BL, 3=BR, 4=MOVE
    private float lastX, lastY;
    private float minSizePx;
    private float touchRadiusPx;

    public CropOverlayView(Context context) {
        super(context);
        init();
    }

    public CropOverlayView(Context context, @Nullable AttributeSet attrs) {
        super(context, attrs);
        init();
    }

    private void init() {
        float d = getResources().getDisplayMetrics().density;
        minSizePx = 72f * d;
        touchRadiusPx = 32f * d;

        borderPaint.setColor(Color.parseColor("#7DD3FC"));
        borderPaint.setStyle(Paint.Style.STROKE);
        borderPaint.setStrokeWidth(2.2f * d);
        borderPaint.setPathEffect(new DashPathEffect(new float[]{12f, 8f}, 0));

        handlePaint.setColor(Color.parseColor("#7DD3FC"));
        handlePaint.setStyle(Paint.Style.FILL);

        dimPaint.setColor(Color.parseColor("#880B1220"));
    }

    @Override
    protected void onSizeChanged(int w, int h, int oldw, int oldh) {
        super.onSizeChanged(w, h, oldw, oldh);
        if (!initialized && w > 0 && h > 0) {
            float mx = w * 0.08f;
            float my = h * 0.08f;
            cropRect.set(mx, my, w - mx, h - my);
            initialized = true;
        }
    }

    @Override
    protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        if (!initialized) return;

        float w = getWidth();
        float h = getHeight();

        // Dim outside crop region
        canvas.drawRect(0, 0, w, cropRect.top, dimPaint);
        canvas.drawRect(0, cropRect.bottom, w, h, dimPaint);
        canvas.drawRect(0, cropRect.top, cropRect.left, cropRect.bottom, dimPaint);
        canvas.drawRect(cropRect.right, cropRect.top, w, cropRect.bottom, dimPaint);

        canvas.drawRect(cropRect, borderPaint);

        float r = 9f * getResources().getDisplayMetrics().density;
        canvas.drawCircle(cropRect.left, cropRect.top, r, handlePaint);
        canvas.drawCircle(cropRect.right, cropRect.top, r, handlePaint);
        canvas.drawCircle(cropRect.left, cropRect.bottom, r, handlePaint);
        canvas.drawCircle(cropRect.right, cropRect.bottom, r, handlePaint);
    }

    @Override
    public boolean onTouchEvent(MotionEvent event) {
        float x = event.getX();
        float y = event.getY();

        switch (event.getActionMasked()) {
            case MotionEvent.ACTION_DOWN:
                activeCorner = findTarget(x, y);
                lastX = x;
                lastY = y;
                return activeCorner != -1;

            case MotionEvent.ACTION_MOVE:
                float dx = x - lastX;
                float dy = y - lastY;
                lastX = x;
                lastY = y;
                applyDrag(dx, dy);
                invalidate();
                return true;

            case MotionEvent.ACTION_UP:
            case MotionEvent.ACTION_CANCEL:
                activeCorner = -1;
                return true;
        }
        return super.onTouchEvent(event);
    }

    private int findTarget(float x, float y) {
        if (dist(x, y, cropRect.left, cropRect.top) <= touchRadiusPx) return 0;
        if (dist(x, y, cropRect.right, cropRect.top) <= touchRadiusPx) return 1;
        if (dist(x, y, cropRect.left, cropRect.bottom) <= touchRadiusPx) return 2;
        if (dist(x, y, cropRect.right, cropRect.bottom) <= touchRadiusPx) return 3;
        if (cropRect.contains(x, y)) return 4;
        return -1;
    }

    private void applyDrag(float dx, float dy) {
        float w = getWidth();
        float h = getHeight();
        if (activeCorner == 0) {
            cropRect.left = clamp(cropRect.left + dx, 0, cropRect.right - minSizePx);
            cropRect.top = clamp(cropRect.top + dy, 0, cropRect.bottom - minSizePx);
        } else if (activeCorner == 1) {
            cropRect.right = clamp(cropRect.right + dx, cropRect.left + minSizePx, w);
            cropRect.top = clamp(cropRect.top + dy, 0, cropRect.bottom - minSizePx);
        } else if (activeCorner == 2) {
            cropRect.left = clamp(cropRect.left + dx, 0, cropRect.right - minSizePx);
            cropRect.bottom = clamp(cropRect.bottom + dy, cropRect.top + minSizePx, h);
        } else if (activeCorner == 3) {
            cropRect.right = clamp(cropRect.right + dx, cropRect.left + minSizePx, w);
            cropRect.bottom = clamp(cropRect.bottom + dy, cropRect.top + minSizePx, h);
        } else if (activeCorner == 4) {
            float rw = cropRect.width();
            float rh = cropRect.height();
            float newLeft = clamp(cropRect.left + dx, 0, w - rw);
            float newTop = clamp(cropRect.top + dy, 0, h - rh);
            cropRect.set(newLeft, newTop, newLeft + rw, newTop + rh);
        }
    }

    /**
     * Returns normalized [left, top, right, bottom] in 0..1 relative to view bounds
     */
    public RectF getNormalizedRect() {
        float w = Math.max(1f, getWidth());
        float h = Math.max(1f, getHeight());
        return new RectF(cropRect.left / w, cropRect.top / h,
                cropRect.right / w, cropRect.bottom / h);
    }

    private float dist(float x1, float y1, float x2, float y2) {
        return (float) Math.hypot(x1 - x2, y1 - y2);
    }

    private float clamp(float val, float min, float max) {
        return Math.max(min, Math.min(max, val));
    }
}