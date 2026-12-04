package dev.jason.gboardpatches.extension.frostedglass;

import android.graphics.Outline;
import android.graphics.Path;
import android.graphics.Rect;
import android.graphics.RectF;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.DrawableWrapper;
import android.graphics.drawable.GradientDrawable;
import android.view.View;
import android.view.ViewOutlineProvider;

/* JADX INFO: loaded from: /workspaces/liquidboard/jd-work/runtime.dex */
final class GboardFrostedGlassShape {
    final float bottomLeft;
    final float bottomRight;
    final Rect bounds;
    final float topLeft;
    final float topRight;

    private GboardFrostedGlassShape(Rect rect, float f, float f2, float f3, float f4) {
        this.bounds = new Rect(rect);
        this.topLeft = f;
        this.topRight = f2;
        this.bottomLeft = f3;
        this.bottomRight = f4;
    }

    private static GboardFrostedGlassShape fromOutline(Outline outline) {
        Rect rect = new Rect();
        float radius = outline.getRadius();
        if (outline.getRect(rect) && !rect.isEmpty() && valid(radius)) {
            return new GboardFrostedGlassShape(rect, radius, radius, radius, radius);
        }
        return null;
    }

    static GboardFrostedGlassShape rectangle(Rect rect) {
        return new GboardFrostedGlassShape(rect, 0.0f, 0.0f, 0.0f, 0.0f);
    }

    static GboardFrostedGlassShape resolve(View view, Drawable drawable) {
        GboardKeyGlass.apply(view);
        if (view.getWidth() <= 0 || view.getHeight() <= 0) {
            return null;
        }
        ViewOutlineProvider outlineProvider = view.getOutlineProvider();
        if (view.getClipToOutline() && outlineProvider != null && outlineProvider != ViewOutlineProvider.BACKGROUND) {
            Outline outline = new Outline();
            outlineProvider.getOutline(view, outline);
            return fromOutline(outline);
        }
        if (drawable == null) {
            return new GboardFrostedGlassShape(new Rect(0, 0, view.getWidth(), view.getHeight()), 0.0f, 0.0f, 0.0f, 0.0f);
        }
        Drawable drawable2 = drawable;
        for (int i = 0; i < 16 && (drawable2 instanceof DrawableWrapper); i++) {
            drawable2 = ((DrawableWrapper) drawable2).getDrawable();
        }
        if (!(drawable2 instanceof GradientDrawable)) {
            Outline outline2 = new Outline();
            drawable.getOutline(outline2);
            return fromOutline(outline2);
        }
        GradientDrawable gradientDrawable = (GradientDrawable) drawable2;
        if (gradientDrawable.getShape() != 0) {
            return null;
        }
        Rect bounds = drawable.getBounds();
        Rect bounds2 = drawable2.getBounds();
        Rect rect = (bounds.isEmpty() || bounds2.isEmpty()) ? new Rect(0, 0, view.getWidth(), view.getHeight()) : new Rect(bounds2.left - bounds.left, bounds2.top - bounds.top, view.getWidth() - (bounds.right - bounds2.right), view.getHeight() - (bounds.bottom - bounds2.bottom));
        if (rect.isEmpty()) {
            return null;
        }
        float[] cornerRadii = gradientDrawable.getCornerRadii();
        if (cornerRadii == null) {
            float cornerRadius = gradientDrawable.getCornerRadius();
            if (valid(cornerRadius)) {
                return new GboardFrostedGlassShape(rect, cornerRadius, cornerRadius, cornerRadius, cornerRadius);
            }
            return null;
        }
        if (cornerRadii.length != 8) {
            return null;
        }
        for (int i2 = 0; i2 < 8; i2 += 2) {
            if (!valid(cornerRadii[i2]) || cornerRadii[i2] != cornerRadii[i2 + 1]) {
                return null;
            }
        }
        return new GboardFrostedGlassShape(rect, cornerRadii[0], cornerRadii[2], cornerRadii[6], cornerRadii[4]);
    }

    private static boolean valid(float f) {
        return Float.isFinite(f) && f >= 0.0f;
    }

    boolean isUniform() {
        float f = this.topLeft;
        return f == this.topRight && f == this.bottomLeft && f == this.bottomRight;
    }

    Path path(float f, float f2) {
        RectF rectF = new RectF(this.bounds);
        rectF.offset(f, f2);
        Path path = new Path();
        path.addRoundRect(rectF, pathRadii(), Path.Direction.CW);
        return path;
    }

    float[] pathRadii() {
        float f = this.topLeft;
        float f2 = this.topRight;
        float f3 = this.bottomRight;
        float f4 = this.bottomLeft;
        return new float[]{f, f, f2, f2, f3, f3, f4, f4};
    }

    boolean sameGeometry(GboardFrostedGlassShape gboardFrostedGlassShape) {
        return gboardFrostedGlassShape != null && this.bounds.equals(gboardFrostedGlassShape.bounds) && this.topLeft == gboardFrostedGlassShape.topLeft && this.topRight == gboardFrostedGlassShape.topRight && this.bottomLeft == gboardFrostedGlassShape.bottomLeft && this.bottomRight == gboardFrostedGlassShape.bottomRight;
    }

    GboardFrostedGlassShape withoutBottomCorners() {
        return new GboardFrostedGlassShape(this.bounds, this.topLeft, this.topRight, 0.0f, 0.0f);
    }
}
