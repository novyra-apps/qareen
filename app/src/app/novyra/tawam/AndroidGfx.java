package app.novyra.tawam;

import android.graphics.Canvas;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RadialGradient;
import android.graphics.RectF;
import android.graphics.Shader;
import android.graphics.Typeface;

/** Gfx on a real Canvas. Same drawing calls as the desktop preview renderer. */
final class AndroidGfx implements Gfx {

    private Canvas c;
    private final Paint fill = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint stroke = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint text = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint shader = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Path path = new Path();
    private final RectF rect = new RectF();
    private static Typeface FACE_REG, FACE_BOLD;

    /** The album face, shipped as two static instances of Baloo Bhaijaan 2 (SIL OFL 1.1). */
    static void loadFonts(android.content.Context ctx) {
        try { FACE_REG = Typeface.createFromAsset(ctx.getAssets(), "fonts/BalooBhaijaan2-Regular.ttf"); }
        catch (Throwable t) { FACE_REG = null; }
        try { FACE_BOLD = Typeface.createFromAsset(ctx.getAssets(), "fonts/BalooBhaijaan2-Bold.ttf"); }
        catch (Throwable t) { FACE_BOLD = null; }
    }

    private final Typeface bold = FACE_BOLD != null ? FACE_BOLD : Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD);
    private final Typeface reg = FACE_REG != null ? FACE_REG : Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL);
    private float ga = 1f;

    void setCanvas(Canvas c) { this.c = c; }

    AndroidGfx(Canvas c) {
        this.c = c;
        fill.setStyle(Paint.Style.FILL);
        stroke.setStyle(Paint.Style.STROKE);
        text.setStyle(Paint.Style.FILL);
        text.setTextAlign(Paint.Align.CENTER);
        stroke.setStrokeCap(Paint.Cap.ROUND);
        stroke.setStrokeJoin(Paint.Join.ROUND);
    }

    @Override public void alpha(float a) { ga = a; }

    /** The global alpha folded into a colour, so a whole card can fade without a layer. */
    private int col(int color) {
        if (ga >= 0.999f) return color;
        int al = (int) (((color >>> 24) & 0xFF) * ga + 0.5f);
        return (color & 0x00FFFFFF) | (al << 24);
    }

    @Override public void save() { c.save(); }
    @Override public void restore() { c.restore(); }
    @Override public void translate(float x, float y) { c.translate(x, y); }
    @Override public void rotate(float deg) { c.rotate(deg); }
    @Override public void scale(float sx, float sy) { c.scale(sx, sy); }
    @Override public void clip(float l, float t, float r, float b) { rect.set(l, t, r, b); c.clipRect(rect); }

    @Override public void clipRound(float l, float t, float r, float b, float rad) {
        path.reset();
        rect.set(l, t, r, b);
        path.addRoundRect(rect, rad, rad, Path.Direction.CW);
        c.clipPath(path);
    }

    @Override public void rect(float l, float t, float r, float b, int color) {
        fill.setColor(col(color));
        c.drawRect(l, t, r, b, fill);
    }

    @Override public void roundRect(float l, float t, float r, float b, float rad, int color) {
        if (rad <= 0f) { rect(l, t, r, b, color); return; }
        fill.setColor(col(color));
        rect.set(l, t, r, b);
        c.drawRoundRect(rect, rad, rad, fill);
    }

    @Override public void roundRectStroke(float l, float t, float r, float b, float rad, int color, float w) {
        stroke.setColor(col(color));
        stroke.setStrokeWidth(w);
        rect.set(l, t, r, b);
        c.drawRoundRect(rect, Math.max(rad, w * 0.5f), Math.max(rad, w * 0.5f), stroke);
    }

    @Override public void circle(float cx, float cy, float rad, int color) {
        fill.setColor(col(color));
        c.drawCircle(cx, cy, rad, fill);
    }

    @Override public void line(float x1, float y1, float x2, float y2, int color, float w) {
        stroke.setColor(col(color));
        stroke.setStrokeWidth(w);
        c.drawLine(x1, y1, x2, y2, stroke);
    }

    @Override public void vGrad(float l, float t, float r, float b, int top, int bottom) {
        shader.setShader(new LinearGradient(0f, t, 0f, b, col(top), col(bottom), Shader.TileMode.CLAMP));
        rect.set(l, t, r, b);
        c.drawRect(rect, shader);
        shader.setShader(null);
    }

    @Override public void radial(float cx, float cy, float rad, int color) {
        if (rad <= 0f) return;
        int solid = col(color);
        int clear = color & 0x00FFFFFF;
        shader.setShader(new RadialGradient(cx, cy, rad, solid, clear, Shader.TileMode.CLAMP));
        c.drawCircle(cx, cy, rad, shader);
        shader.setShader(null);
    }

    @Override public void poly(float[] pts, int color) { poly(pts, pts.length, color); }

    @Override public void poly(float[] pts, int n, int color) {
        fill.setColor(col(color));
        toPath(pts, n);
        c.drawPath(path, fill);
    }

    @Override public void polyStroke(float[] pts, int color, float w) { polyStroke(pts, pts.length, color, w); }

    @Override public void polyStroke(float[] pts, int n, int color, float w) {
        stroke.setColor(col(color));
        stroke.setStrokeWidth(w);
        toPath(pts, n);
        c.drawPath(path, stroke);
    }

    private void toPath(float[] pts, int n) {
        path.reset();
        if (n < 4) return;
        path.moveTo(pts[0], pts[1]);
        for (int i = 2; i + 1 < n; i += 2) path.lineTo(pts[i], pts[i + 1]);
    }

    @Override public void arc(float cx, float cy, float rad, float startDeg, float sweepDeg, int color, float w) {
        stroke.setColor(col(color));
        stroke.setStrokeWidth(w);
        rect.set(cx - rad, cy - rad, cx + rad, cy + rad);
        c.drawArc(rect, startDeg, sweepDeg, false, stroke);
    }

    @Override public void text(String s, float x, float y, float size, int color, int align, boolean boldFace) {
        text.setTextSize(size);
        text.setColor(col(color));
        text.setTypeface(boldFace ? bold : reg);
        text.setTextAlign(align == Gfx.LEFT ? Paint.Align.LEFT : (align == Gfx.RIGHT ? Paint.Align.RIGHT : Paint.Align.CENTER));
        c.drawText(s, x, y, text);
    }

    @Override public float textW(String s, float size, boolean boldFace) {
        text.setTextSize(size);
        text.setTypeface(boldFace ? bold : reg);
        return text.measureText(s);
    }
}
