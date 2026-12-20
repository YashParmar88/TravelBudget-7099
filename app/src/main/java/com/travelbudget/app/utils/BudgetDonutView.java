package com.travelbudget.app.utils;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.RectF;
import android.util.AttributeSet;
import android.view.View;

import androidx.annotation.Nullable;

/**
 * TravelBudget - Circular Budget Donut Progress Ring
 * @author Yash Parmar
 */
public class BudgetDonutView extends View {

    private final Paint trackPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint arcPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint textPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final RectF oval = new RectF();

    private int percent = 0;
    private int arcColor = Color.parseColor("#2563EB");

    public BudgetDonutView(Context context) {
        super(context);
        init();
    }

    public BudgetDonutView(Context context, @Nullable AttributeSet attrs) {
        super(context, attrs);
        init();
    }

    private void init() {
        float d = getResources().getDisplayMetrics().density;
        trackPaint.setStyle(Paint.Style.STROKE);
        trackPaint.setStrokeWidth(14f * d);
        trackPaint.setColor(Color.parseColor("#1A2742"));

        arcPaint.setStyle(Paint.Style.STROKE);
        arcPaint.setStrokeWidth(14f * d);
        arcPaint.setStrokeCap(Paint.Cap.ROUND);
        arcPaint.setColor(arcColor);

        textPaint.setColor(Color.parseColor("#E8EEFB"));
        textPaint.setTextSize(22f * d);
        textPaint.setTextAlign(Paint.Align.CENTER);
        textPaint.setFakeBoldText(true);
    }

    public void setProgress(int percent, int color) {
        this.percent = Math.max(0, percent);
        this.arcColor = color;
        arcPaint.setColor(color);
        invalidate();
    }

    @Override
    protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        float d = getResources().getDisplayMetrics().density;
        float pad = 10f * d;
        float size = Math.min(getWidth(), getHeight()) - pad * 2f;
        float left = (getWidth() - size) / 2f;
        float top = (getHeight() - size) / 2f;
        oval.set(left, top, left + size, top + size);

        canvas.drawArc(oval, 0, 360, false, trackPaint);
        float sweep = Math.min(360f, (percent / 100f) * 360f);
        canvas.drawArc(oval, -90, sweep, false, arcPaint);

        Paint.FontMetrics fm = textPaint.getFontMetrics();
        float textY = getHeight() / 2f - (fm.ascent + fm.descent) / 2f;
        canvas.drawText(percent + "%", getWidth() / 2f, textY, textPaint);
    }
}