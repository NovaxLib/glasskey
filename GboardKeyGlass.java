package dev.jason.gboardpatches.extension.frostedglass;

import android.content.res.Configuration;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.ColorFilter;
import android.graphics.LinearGradient;
import android.graphics.Outline;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.PixelFormat;
import android.graphics.Rect;
import android.graphics.RectF;
import android.graphics.Shader;
import android.graphics.drawable.ColorDrawable;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.DrawableWrapper;
import android.graphics.drawable.GradientDrawable;
import android.os.SystemClock;
import android.view.View;
import android.view.ViewGroup;

import java.lang.ref.WeakReference;
import java.util.Iterator;
import java.util.Map;
import java.util.WeakHashMap;

/**
 * Control-Center style glass rim for Gboard keys. Self-contained: it only needs to be
 * called with a view (apply) and told when the frosted glass is turned off (clear).
 */
public final class GboardKeyGlass {
    private static final long SCAN_INTERVAL_MS = 250;
    private static final Map<View, Rim> RIMS = new WeakHashMap<>();
    private static long lastScan;
    private static WeakReference<View> lastRoot = new WeakReference<>(null);

    private GboardKeyGlass() {
    }

    /** Called on every frosted-glass pass with the keyboard root (or any ancestor). */
    public static void apply(View root) {
        try {
            if (root == null || !root.isAttachedToWindow()) {
                return;
            }
            long now = SystemClock.uptimeMillis();
            if (lastRoot.get() == root && now - lastScan < SCAN_INTERVAL_MS) {
                return;
            }
            lastScan = now;
            lastRoot = new WeakReference<>(root);
            walk(root);
        } catch (Throwable ignored) {
        }
    }

    /** Remove every rim (frosted glass disabled / keyboard torn down). */
    public static void clear() {
        try {
            synchronized (RIMS) {
                for (Iterator<Map.Entry<View, Rim>> it = RIMS.entrySet().iterator(); it.hasNext(); ) {
                    Map.Entry<View, Rim> e = it.next();
                    View v = e.getKey();
                    if (v != null) {
                        v.getOverlay().remove(e.getValue());
                        v.invalidate();
                    }
                    it.remove();
                }
            }
            lastRoot = new WeakReference<>(null);
        } catch (Throwable ignored) {
        }
    }

    // ---------------------------------------------------------------- scanning

    private static boolean isKeyTag(String t) {
        if (t.endsWith(".for-candidate-key") || t.contains(".for-candidate-key.")) {
            return false;
        }
        return t.equals(".keytop") || t.startsWith(".keytop.")
                || t.equals(".space_bar") || t.startsWith(".space_bar.")
                || t.equals(".background-icon.for-mic") || t.startsWith(".background-icon.for-mic.")
                || t.equals(".access-point-menu-icon") || t.startsWith(".access-point-menu-icon.")
                || t.equals(".background-icon.for-action-key") || t.startsWith(".background-icon.for-action-key.");
    }

    private static void walk(View v) {
        Object tag = v.getTag();
        if (tag instanceof String && isKeyTag((String) tag)) {
            attach(v);
        }
        if (v instanceof ViewGroup) {
            ViewGroup g = (ViewGroup) v;
            for (int i = 0; i < g.getChildCount(); i++) {
                walk(g.getChildAt(i));
            }
        }
    }

    private static void attach(View v) {
        int w = v.getWidth();
        int h = v.getHeight();
        Drawable bg = v.getBackground();
        if (w <= 0 || h <= 0 || bg == null) {
            return;
        }
        int l = 0, t = 0, r = 0, b = 0;
        float[] rad = null;

        Drawable inner = bg;
        for (int i = 0; i < 16 && inner instanceof DrawableWrapper; i++) {
            inner = ((DrawableWrapper) inner).getDrawable();
        }
        if (inner instanceof GradientDrawable) {
            GradientDrawable gd = (GradientDrawable) inner;
            if (gd.getShape() == GradientDrawable.RECTANGLE) {
                Rect ob = bg.getBounds();
                Rect ib = inner.getBounds();
                if (!ob.isEmpty() && !ib.isEmpty()) {
                    l = ib.left - ob.left;
                    t = ib.top - ob.top;
                    r = ob.right - ib.right;
                    b = ob.bottom - ib.bottom;
                }
                float[] ra = gd.getCornerRadii();
                if (ra != null && ra.length == 8) {
                    rad = new float[]{ra[0], ra[1], ra[2], ra[3], ra[4], ra[5], ra[6], ra[7]};
                } else {
                    float c = gd.getCornerRadius();
                    rad = new float[]{c, c, c, c, c, c, c, c};
                }
            } else {
                rad = null; // oval etc -> pill fallback below
            }
        } else {
            try {
                Outline o = new Outline();
                bg.getOutline(o);
                Rect or = new Rect();
                if (o.getRect(or) && !or.isEmpty()) {
                    l = or.left;
                    t = or.top;
                    r = w - or.right;
                    b = h - or.bottom;
                    float c = o.getRadius();
                    if (c >= 0) {
                        rad = new float[]{c, c, c, c, c, c, c, c};
                    }
                }
            } catch (Throwable ignored) {
            }
        }
        if (rad == null) {
            float c = Math.min(w, h) * 0.32f;
            rad = new float[]{c, c, c, c, c, c, c, c};
        }
        if (l < 0 || t < 0 || r < 0 || b < 0 || l + r >= w || t + b >= h) {
            l = t = r = b = 0;
        }

        boolean light = isLight(v, inner);
        Rim rim;
        synchronized (RIMS) {
            rim = RIMS.get(v);
            if (rim == null) {
                rim = new Rim(v);
                RIMS.put(v, rim);
                v.getOverlay().add(rim);
            }
        }
        rim.set(l, t, r, b, rad, light);
        rim.setBounds(0, 0, w, h);
    }

    private static boolean isLight(View v, Drawable d) {
        try {
            int c = 0;
            boolean have = false;
            if (d instanceof ColorDrawable) {
                c = ((ColorDrawable) d).getColor();
                have = true;
            } else if (d instanceof GradientDrawable && ((GradientDrawable) d).getColor() != null) {
                c = ((GradientDrawable) d).getColor().getDefaultColor();
                have = true;
            }
            if (have) {
                float lum = (0.299f * Color.red(c) + 0.587f * Color.green(c) + 0.114f * Color.blue(c)) / 255f;
                return lum > 0.62f;
            }
            int night = v.getResources().getConfiguration().uiMode & Configuration.UI_MODE_NIGHT_MASK;
            return night != Configuration.UI_MODE_NIGHT_YES;
        } catch (Throwable t) {
            return false;
        }
    }

    // ---------------------------------------------------------------- drawable

    private static final class Rim extends Drawable {
        private final WeakReference<View> ref;
        private final float dp;
        private final Paint rimP = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint specP = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint hairP = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint glowP = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Path rimPath = new Path();
        private final Path specPath = new Path();
        private final Path hairPath = new Path();
        private final Path fillPath = new Path();
        private final RectF tmp = new RectF();
        private int iL, iT, iR, iB;
        private float[] rad = new float[8];
        private boolean light;
        private boolean dirty = true;
        private int bw = -1, bh = -1;

        Rim(View v) {
            ref = new WeakReference<>(v);
            dp = v.getResources().getDisplayMetrics().density;
            rimP.setStyle(Paint.Style.STROKE);
            specP.setStyle(Paint.Style.STROKE);
            hairP.setStyle(Paint.Style.STROKE);
            glowP.setStyle(Paint.Style.FILL);
            rimP.setStrokeWidth(1.2f * dp);
            specP.setStrokeWidth(1.0f * dp);
            hairP.setStrokeWidth(0.6f * dp);
        }

        void set(int l, int t, int r, int b, float[] radii, boolean isLight) {
            if (l != iL || t != iT || r != iR || b != iB || isLight != light
                    || !java.util.Arrays.equals(radii, rad)) {
                iL = l;
                iT = t;
                iR = r;
                iB = b;
                rad = radii;
                light = isLight;
                dirty = true;
                invalidateSelf();
            }
        }

        private float[] shrink(float s) {
            float[] o = new float[8];
            for (int i = 0; i < 8; i++) {
                o[i] = Math.max(0f, rad[i] - s);
            }
            return o;
        }

        private void rebuild(int w, int h) {
            float left = iL, top = iT, right = w - iR, bottom = h - iB;
            if (right - left < 4f || bottom - top < 4f) {
                return;
            }
            float rw = 1.2f * dp, sw = 1.0f * dp, hw = 0.6f * dp;

            float a = rw / 2f;
            tmp.set(left + a, top + a, right - a, bottom - a);
            rimPath.rewind();
            rimPath.addRoundRect(tmp, shrink(a), Path.Direction.CW);

            float s = rw + sw / 2f + 0.5f * dp;
            tmp.set(left + s, top + s, right - s, bottom - s);
            specPath.rewind();
            if (tmp.width() > 0 && tmp.height() > 0) {
                specPath.addRoundRect(tmp, shrink(s), Path.Direction.CW);
            }

            float hh = hw / 2f;
            tmp.set(left + hh, top + hh, right - hh, bottom - hh);
            hairPath.rewind();
            hairPath.addRoundRect(tmp, shrink(hh), Path.Direction.CW);

            tmp.set(left, top, right, bottom);
            fillPath.rewind();
            fillPath.addRoundRect(tmp, shrink(0f), Path.Direction.CW);

            rimP.setShader(new LinearGradient(left, top, right, bottom,
                    new int[]{
                            Color.argb(light ? 235 : 210, 255, 255, 255),
                            Color.argb(light ? 90 : 46, 255, 255, 255),
                            Color.argb(light ? 70 : 30, 255, 255, 255),
                            Color.argb(light ? 190 : 140, 255, 255, 255)},
                    new float[]{0f, 0.32f, 0.68f, 1f}, Shader.TileMode.CLAMP));
            specP.setShader(new LinearGradient(0f, top, 0f, top + (bottom - top) * 0.5f,
                    new int[]{Color.argb(light ? 160 : 120, 255, 255, 255), Color.argb(0, 255, 255, 255)},
                    null, Shader.TileMode.CLAMP));
            hairP.setColor(Color.argb(light ? 30 : 0, 0, 0, 0));
            bw = w;
            bh = h;
            dirty = false;
        }

        @Override
        public void draw(Canvas canvas) {
            View v = ref.get();
            if (v == null) {
                return;
            }
            int w = v.getWidth();
            int h = v.getHeight();
            if (w <= 0 || h <= 0) {
                return;
            }
            if (dirty || w != bw || h != bh) {
                rebuild(w, h);
            }
            if (bw < 0) {
                return;
            }
            if (v.isPressed()) {
                glowP.setColor(Color.argb(light ? 70 : 52, 255, 255, 255));
                canvas.drawPath(fillPath, glowP);
            }
            if (light) {
                canvas.drawPath(hairPath, hairP);
            }
            canvas.drawPath(rimPath, rimP);
            int save = canvas.save();
            canvas.clipRect(0f, 0f, w, iT + (h - iT - iB) * 0.5f);
            canvas.drawPath(specPath, specP);
            canvas.restoreToCount(save);
        }

        @Override
        public void setAlpha(int alpha) {
            rimP.setAlpha(alpha);
        }

        @Override
        public void setColorFilter(ColorFilter cf) {
        }

        @Override
        public int getOpacity() {
            return PixelFormat.TRANSLUCENT;
        }
    }
}
