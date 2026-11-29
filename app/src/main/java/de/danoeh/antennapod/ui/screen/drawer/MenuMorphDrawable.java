package de.danoeh.antennapod.ui.screen.drawer;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.ColorFilter;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.PixelFormat;
import android.graphics.Rect;
import android.graphics.drawable.Drawable;
import androidx.annotation.ColorInt;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

public class MenuMorphDrawable extends Drawable {
    private static final float VIEWPORT = 24f;
    private static final float STROKE_START = 2f;
    private static final float STROKE_END = 1.5f;
    private static final float CHEVRON_TIP_X = 16.3f;
    private static final float CHEVRON_ARM = 4.17f;

    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Path path = new Path();
    private final int size;
    private float progress = 0f;
    private int color = Color.BLACK;
    private int alpha = 255;

    public MenuMorphDrawable(Context context) {
        size = Math.round(VIEWPORT * context.getResources().getDisplayMetrics().density);
        paint.setStyle(Paint.Style.STROKE);
        paint.setStrokeCap(Paint.Cap.BUTT);
        paint.setStrokeJoin(Paint.Join.MITER);
        updatePaintColor();
    }

    public void setProgress(float progress) {
        float clamped = Math.max(0f, Math.min(1f, progress));
        if (clamped != this.progress) {
            this.progress = clamped;
            invalidateSelf();
        }
    }

    public float getProgress() {
        return progress;
    }

    public void setColor(@ColorInt int color) {
        if (color != this.color) {
            this.color = color;
            updatePaintColor();
            invalidateSelf();
        }
    }

    private void updatePaintColor() {
        paint.setColor(color);
        paint.setAlpha(Color.alpha(color) * alpha / 255);
    }

    private static float lerp(float from, float to, float fraction) {
        return from + (to - from) * fraction;
    }

    @Override
    public void draw(@NonNull Canvas canvas) {
        Rect bounds = getBounds();
        canvas.save();
        canvas.translate(bounds.left, bounds.top);
        canvas.scale(bounds.width() / VIEWPORT, bounds.height() / VIEWPORT);
        canvas.rotate(180f * progress - 180f, VIEWPORT / 2, VIEWPORT / 2);
        paint.setStrokeWidth(lerp(STROKE_START, STROKE_END, progress));
        float top = lerp(7f, 6.75f, progress);
        float bottom = lerp(17f, 17.25f, progress);
        path.reset();
        path.moveTo(3f, top);
        path.lineTo(lerp(21f, 16f, progress), top);
        path.moveTo(3f, 12f);
        path.lineTo(lerp(21f, 13f, progress), 12f);
        path.moveTo(3f, bottom);
        path.lineTo(lerp(21f, 16f, progress), bottom);
        if (progress > 0f) {
            float arm = CHEVRON_ARM * progress;
            path.moveTo(CHEVRON_TIP_X + arm, 12f - arm);
            path.lineTo(CHEVRON_TIP_X, 12f);
            path.lineTo(CHEVRON_TIP_X + arm, 12f + arm);
        }
        canvas.drawPath(path, paint);
        canvas.restore();
    }

    @Override
    public int getIntrinsicWidth() {
        return size;
    }

    @Override
    public int getIntrinsicHeight() {
        return size;
    }

    @Override
    public void setAlpha(int alpha) {
        if (alpha != this.alpha) {
            this.alpha = alpha;
            updatePaintColor();
            invalidateSelf();
        }
    }

    @Override
    public int getAlpha() {
        return alpha;
    }

    @Override
    public void setColorFilter(@Nullable ColorFilter colorFilter) {
        paint.setColorFilter(colorFilter);
        invalidateSelf();
    }

    @Override
    public int getOpacity() {
        return PixelFormat.TRANSLUCENT;
    }
}
