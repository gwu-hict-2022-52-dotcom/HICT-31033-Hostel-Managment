package com.hostelmanagement.app.ui.admin;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.RectF;
import android.util.AttributeSet;
import android.view.View;

import androidx.annotation.Nullable;

import com.google.android.material.color.MaterialColors;
import com.hostelmanagement.app.R;

public class RoomOccupancyGraphView extends View {
    private final Paint gridPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint occupiedPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint availablePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint labelPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint valuePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private long occupied;
    private long capacity;

    public RoomOccupancyGraphView(Context context) {
        super(context);
        initialize();
    }

    public RoomOccupancyGraphView(Context context, @Nullable AttributeSet attrs) {
        super(context, attrs);
        initialize();
    }

    private void initialize() {
        gridPaint.setColor(MaterialColors.getColor(
                this, com.google.android.material.R.attr.colorOutlineVariant));
        gridPaint.setStrokeWidth(dp(1));
        occupiedPaint.setColor(MaterialColors.getColor(
                this, com.google.android.material.R.attr.colorPrimary));
        availablePaint.setColor(MaterialColors.getColor(
                this, com.google.android.material.R.attr.colorSecondary));
        labelPaint.setColor(MaterialColors.getColor(
                this, com.google.android.material.R.attr.colorOnSurfaceVariant));
        labelPaint.setTextSize(dp(12));
        labelPaint.setTextAlign(Paint.Align.RIGHT);
        valuePaint.setColor(MaterialColors.getColor(
                this, com.google.android.material.R.attr.colorOnSurface));
        valuePaint.setTextSize(dp(13));
        valuePaint.setTextAlign(Paint.Align.CENTER);
        valuePaint.setTypeface(android.graphics.Typeface.create(
                android.graphics.Typeface.DEFAULT, android.graphics.Typeface.BOLD));
        setImportantForAccessibility(IMPORTANT_FOR_ACCESSIBILITY_YES);
        updateContentDescription();
    }

    public void setValues(long occupiedBeds, long totalCapacity) {
        occupied = Math.max(0, occupiedBeds);
        capacity = Math.max(0, totalCapacity);
        updateContentDescription();
        invalidate();
    }

    @Override
    protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);

        float left = dp(42);
        float right = getWidth() - dp(16);
        float top = dp(16);
        float baseline = getHeight() - dp(48);
        float chartHeight = Math.max(0, baseline - top);
        float chartWidth = Math.max(0, right - left);
        long maximum = Math.max(Math.max(capacity, occupied), 1);

        for (int tick = 0; tick <= 4; tick++) {
            float y = top + chartHeight * tick / 4f;
            canvas.drawLine(left, y, right, y, gridPaint);
            long tickValue = Math.round(maximum * (4 - tick) / 4f);
            canvas.drawText(String.valueOf(tickValue), left - dp(7),
                    y + dp(4), labelPaint);
        }

        long available = Math.max(0, capacity - occupied);
        float barWidth = dp(42);
        float occupiedX = left + chartWidth * 0.28f;
        float availableX = left + chartWidth * 0.72f;
        drawBar(canvas, occupiedX, baseline, barWidth, chartHeight,
                occupied, maximum, occupiedPaint);
        drawBar(canvas, availableX, baseline, barWidth, chartHeight,
                available, maximum, availablePaint);

        valuePaint.setTextSize(dp(13));
        canvas.drawText(String.valueOf(occupied), occupiedX, baseline
                - chartHeight * occupied / maximum - dp(7), valuePaint);
        canvas.drawText(String.valueOf(available), availableX, baseline
                - chartHeight * available / maximum - dp(7), valuePaint);

        labelPaint.setTextAlign(Paint.Align.CENTER);
        canvas.drawText(getContext().getString(R.string.occupied_beds),
                occupiedX, getHeight() - dp(14), labelPaint);
        canvas.drawText(getContext().getString(R.string.available_beds),
                availableX, getHeight() - dp(14), labelPaint);
        labelPaint.setTextAlign(Paint.Align.RIGHT);
    }

    private void drawBar(Canvas canvas, float centerX, float baseline, float barWidth,
                         float chartHeight, long value, long maximum, Paint paint) {
        float barHeight = chartHeight * value / maximum;
        RectF bar = new RectF(centerX - barWidth / 2, baseline - barHeight,
                centerX + barWidth / 2, baseline);
        canvas.drawRoundRect(bar, dp(7), dp(7), paint);
    }

    private void updateContentDescription() {
        long available = Math.max(0, capacity - occupied);
        setContentDescription(getContext().getString(
                R.string.room_occupancy_graph_description, occupied, available, capacity));
    }

    private float dp(float value) {
        return value * getResources().getDisplayMetrics().density;
    }
}
