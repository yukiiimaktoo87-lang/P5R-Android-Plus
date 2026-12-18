package io.github.p5rrecomp;

import android.content.Context;
import android.content.res.Resources;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.RectF;
import android.graphics.Shader;
import android.graphics.Path;
import android.graphics.Typeface;

/**
 * Visual design tokens and geometry helpers for the P5R Launcher rework.
 * Currently configured for Direction A: Authentic P5 Pause / Calling Card.
 */
final class P5Theme {
    // Strict high-contrast print palette (no soft gradients, no muddy grays)
    static final int INK_BLACK      = Color.rgb(10, 10, 12);
    static final int INK_SURFACE    = Color.argb(46, 255, 255, 255);
    static final int INK_ELEVATED   = Color.argb(40, 255, 255, 255);
    static final int P5_RED         = Color.rgb(232, 24, 48);
    static final int P5_CRIMSON_BG  = Color.rgb(96, 4, 16);
    static final int P5_DEEP_RED    = Color.rgb(154, 0, 14);
    static final int PAPER_WHITE    = Color.rgb(246, 245, 240);
    static final int ACID_YELLOW    = Color.rgb(255, 206, 212);
    static final int MUTED_TEXT     = Color.rgb(212, 204, 210);
    static final int BORDER_SUBTLE  = Color.argb(84, 255, 255, 255);
    static final int SCRIM_HOME     = Color.argb(118, 10, 10, 12);
    static final int SCRIM_SETTINGS = Color.argb(208, 10, 10, 12);

    private static Typeface sDisplayBold;
    private static Typeface sCondensedBold;
    private static Typeface sBodyRegular;
    private static Typeface sMonoBold;

    static Typeface displayBold() {
        if (sDisplayBold == null) {
            sDisplayBold = Typeface.create("sans-serif-medium", Typeface.BOLD);
        }
        return sDisplayBold;
    }

    static Typeface condensedBold() {
        if (sCondensedBold == null) {
            sCondensedBold = Typeface.create("sans-serif-medium", Typeface.NORMAL);
        }
        return sCondensedBold;
    }

    static Typeface bodyRegular() {
        if (sBodyRegular == null) {
            sBodyRegular = Typeface.create("sans-serif", Typeface.NORMAL);
        }
        return sBodyRegular;
    }

    static Typeface monoBold() {
        if (sMonoBold == null) {
            sMonoBold = Typeface.create("monospace", Typeface.BOLD);
        }
        return sMonoBold;
    }

    static float dp(Context c, float v) {
        return v * c.getResources().getDisplayMetrics().density;
    }

    static int dpx(Context c, float v) {
        return Math.round(dp(c, v));
    }

    /**
     * Builds an asymmetric sharp-cut parallelogram/trapezoid polygon (no rounded corners).
     * Positive skewTop shifts top-left/bottom-right inward like P5's slanted slabs.
     */
    static void setSlantedQuad(Path p, float l, float t, float r, float b, float skewLeft, float skewRight) {
        roundedPath(p, l, t, r, b);
        }

    /**
     * Builds a slightly hand-cut Calling Card polygon with subtle asymmetric corner offsets.
     */
    static void setCallingCardQuad(Path p, float l, float t, float r, float b,
                                   float tlx, float tly, float trx, float tryOff,
                                   float brx, float bry, float blx, float bly) {
        roundedPath(p, l, t, r, b);
        }

    // ---- Glass style helpers ----
    static final int GLASS_TOP    = Color.argb(72, 255, 255, 255);
    static final int GLASS_BOTTOM = Color.argb(24, 255, 255, 255);
    static final int GLASS_EDGE   = Color.argb(124, 255, 255, 255);
    static final int RED_TOP      = Color.argb(240, 250, 64, 86);
    static final int RED_BOTTOM   = Color.argb(240, 192, 10, 36);
    static final int SHADOW_SOFT  = Color.argb(70, 0, 0, 0);

    /** Rounded rectangle (replaces the old sharp slanted polygons). */
    static void roundedPath(Path p, float l, float t, float r, float b) {
        p.reset();
        float w = Math.abs(r - l);
        float h = Math.abs(b - t);
        float cap = 16f * Resources.getSystem().getDisplayMetrics().density;
        float rad = Math.max(0f, Math.min(Math.min(w, h) * 0.5f, Math.min(h * 0.34f, cap)));
        p.addRoundRect(new RectF(Math.min(l, r), Math.min(t, b), Math.max(l, r), Math.max(t, b)),
                rad, rad, Path.Direction.CW);
    }

    static void fillVertical(Canvas c, Paint p, Path path, float top, float bottom, int c1, int c2) {
        p.setStyle(Paint.Style.FILL);
        p.setShader(new LinearGradient(0f, top, 0f, bottom, c1, c2, Shader.TileMode.CLAMP));
        c.drawPath(path, p);
        p.setShader(null);
    }

    /** Frosted glass pane: vertical gradient fill + thin light edge. red = red glass, ring = focus ring. */
    static void glass(Canvas c, Paint p, Path path, float top, float bottom, boolean red, boolean ring, float d) {
        fillVertical(c, p, path, top, bottom, red ? RED_TOP : GLASS_TOP, red ? RED_BOTTOM : GLASS_BOTTOM);
        p.setStyle(Paint.Style.STROKE);
        p.setStrokeWidth((ring ? 2.2f : 1.1f) * d);
        p.setColor(ring ? ACID_YELLOW : (red ? Color.argb(176, 255, 255, 255) : GLASS_EDGE));
        c.drawPath(path, p);
        p.setStyle(Paint.Style.FILL);
    }

    static void softShadow(Canvas c, Paint p, Path path, float dx, float dy) {
        c.save();
        c.translate(dx, dy);
        p.setStyle(Paint.Style.FILL);
        p.setColor(SHADOW_SOFT);
        c.drawPath(path, p);
        c.restore();
    }
}
