package br.com.cosmocamera;

import android.graphics.Canvas;
import android.graphics.ColorFilter;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.PixelFormat;
import android.graphics.Rect;
import android.graphics.Shader;
import android.graphics.drawable.Drawable;
import java.util.Random;

final class CosmicBackground extends Drawable {
    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final float[][] stars = new float[112][3];
    private final float density;
    private Shader gradient;
    private int opacity = 255;

    CosmicBackground(float density) {
        this.density = density;
        Random random = new Random(1947);
        for (int i = 0; i < stars.length; i++) {
            stars[i][0] = random.nextFloat();
            float position = random.nextFloat();
            if (i < 34) stars[i][1] = position * 0.16f;
            else if (i < 84) stars[i][1] = 0.76f + position * 0.24f;
            else stars[i][1] = position;
            stars[i][2] = random.nextFloat();
        }
    }

    @Override protected void onBoundsChange(Rect bounds) {
        super.onBoundsChange(bounds);
        gradient = bounds.isEmpty() ? null : new LinearGradient(
                bounds.left, bounds.top, bounds.right, bounds.bottom,
                new int[]{0xff202c43, 0xff121827, 0xff201b34, 0xff342742},
                new float[]{0f, 0.40f, 0.69f, 1f}, Shader.TileMode.CLAMP);
    }

    @Override public void draw(Canvas canvas) {
        Rect bounds = getBounds();
        if (gradient == null) return;
        paint.setShader(gradient);
        paint.setAlpha(opacity);
        canvas.drawRect(bounds, paint);
        paint.setShader(null);
        for (float[] star : stars) {
            float x = bounds.left + star[0] * bounds.width();
            float y = bounds.top + star[1] * bounds.height();
            float brightness = star[2];
            paint.setColor(brightness > 0.68f ? 0xffcfe6ff : 0xffd8c5f5);
            paint.setAlpha(Math.round(opacity * (0.09f + brightness * 0.39f)));
            canvas.drawCircle(x, y, density * (0.38f + brightness * 0.70f), paint);
        }
    }

    @Override public void setAlpha(int alpha) {
        opacity = alpha;
        invalidateSelf();
    }

    @Override public void setColorFilter(ColorFilter filter) {
        paint.setColorFilter(filter);
        invalidateSelf();
    }

    @Override public int getOpacity() { return PixelFormat.TRANSLUCENT; }
}
