package app.novyra.tawam;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Font;
import java.awt.GradientPaint;
import java.awt.Graphics2D;
import java.awt.RadialGradientPaint;
import java.awt.RenderingHints;
import java.awt.geom.AffineTransform;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Path2D;
import java.awt.geom.Point2D;
import java.awt.geom.Rectangle2D;
import java.awt.geom.RoundRectangle2D;
import java.awt.font.FontRenderContext;
import java.awt.font.TextLayout;

/** Java2D implementation of Gfx: renders the exact same drawing code to a PNG for inspection. */
final class DesktopGfx implements Gfx {

    private final Graphics2D g;
    private static Font REG, BOLD;
    private static final FontRenderContext FRC = new FontRenderContext(null, true, true);

    static {
        try {
            java.io.File f = new java.io.File("app/assets/fonts/BalooBhaijaan2-Regular.ttf");
            java.io.File fb = new java.io.File("app/assets/fonts/BalooBhaijaan2-Bold.ttf");
            if (!f.exists()) f = new java.io.File("/usr/share/fonts/truetype/noto/NotoSansArabic-Regular.ttf");
            if (!fb.exists()) fb = new java.io.File("/usr/share/fonts/truetype/noto/NotoSansArabic-Bold.ttf");
            if (f.exists()) REG = Font.createFont(Font.TRUETYPE_FONT, f).deriveFont(12f);
            if (fb.exists()) BOLD = Font.createFont(Font.TRUETYPE_FONT, fb).deriveFont(12f);
        } catch (Exception e) {
            REG = null;
        }
        if (REG == null) REG = new Font("SansSerif", Font.PLAIN, 12);
        if (BOLD == null) BOLD = new Font("SansSerif", Font.BOLD, 12);
    }

    DesktopGfx(Graphics2D g) {
        this.g = g;
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_STROKE_CONTROL, RenderingHints.VALUE_STROKE_PURE);
        g.setRenderingHint(RenderingHints.KEY_RENDERING, RenderingHints.VALUE_RENDER_QUALITY);
    }

    private float ga = 1f;

    @Override public void alpha(float a) { ga = a; }

    private Color c(int argb) {
        int al = (int) (((argb >>> 24) & 0xFF) * ga + 0.5f);
        return new Color((argb >> 16) & 0xFF, (argb >> 8) & 0xFF, argb & 0xFF, al);
    }

    private final java.util.ArrayList<AffineTransform> tfStack = new java.util.ArrayList<AffineTransform>();
    private final java.util.ArrayList<java.awt.Shape> clipStack = new java.util.ArrayList<java.awt.Shape>();

    /** Same contract as Canvas.save/restore: the transform and the clip both come back. */
    @Override public void save() {
        tfStack.add((AffineTransform) g.getTransform().clone());
        clipStack.add(g.getClip());
    }

    @Override public void restore() {
        if (!tfStack.isEmpty()) g.setTransform(tfStack.remove(tfStack.size() - 1));
        if (!clipStack.isEmpty()) g.setClip(clipStack.remove(clipStack.size() - 1));
    }
    @Override public void translate(float x, float y) { g.translate(x, y); }
    @Override public void rotate(float deg) { g.rotate(Math.toRadians(deg)); }
    @Override public void scale(float sx, float sy) { g.scale(sx, sy); }
    @Override public void clip(float l, float t, float r, float b) { g.clip(new Rectangle2D.Float(l, t, r - l, b - t)); }

    @Override public void clipRound(float l, float t, float r, float b, float rad) {
        g.clip(new RoundRectangle2D.Float(l, t, r - l, b - t, rad * 2, rad * 2));
    }

    @Override public void rect(float l, float t, float r, float b, int color) {
        g.setColor(c(color));
        g.fill(new Rectangle2D.Float(l, t, r - l, b - t));
    }

    @Override public void roundRect(float l, float t, float r, float b, float rad, int color) {
        g.setColor(c(color));
        g.fill(new RoundRectangle2D.Float(l, t, r - l, b - t, rad * 2, rad * 2));
    }

    @Override public void roundRectStroke(float l, float t, float r, float b, float rad, int color, float w) {
        g.setColor(c(color));
        g.setStroke(new BasicStroke(w, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g.draw(new RoundRectangle2D.Float(l + w * 0.5f, t + w * 0.5f, r - l - w, b - t - w, rad * 2, rad * 2));
    }

    @Override public void circle(float cx, float cy, float rad, int color) {
        g.setColor(c(color));
        g.fill(new Ellipse2D.Float(cx - rad, cy - rad, rad * 2, rad * 2));
    }

    @Override public void line(float x1, float y1, float x2, float y2, int color, float w) {
        g.setColor(c(color));
        g.setStroke(new BasicStroke(w, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g.draw(new java.awt.geom.Line2D.Float(x1, y1, x2, y2));
    }

    @Override public void vGrad(float l, float t, float r, float b, int top, int bottom) {
        g.setPaint(new GradientPaint(l, t, c(top), l, b, c(bottom)));
        g.fill(new Rectangle2D.Float(l, t, r - l, b - t));
    }

    @Override public void radial(float cx, float cy, float rad, int color) {
        if (rad <= 0.5f) return;
        Color inner = c(color), outer = new Color((color >> 16) & 0xFF, (color >> 8) & 0xFF, color & 0xFF, 0);
        g.setPaint(new RadialGradientPaint(new Point2D.Float(cx, cy), rad, new float[]{0f, 1f}, new Color[]{inner, outer}));
        g.fill(new Ellipse2D.Float(cx - rad, cy - rad, rad * 2, rad * 2));
    }

    @Override public void poly(float[] pts, int color) { poly(pts, pts.length, color); }

    @Override public void poly(float[] pts, int n, int color) {
        g.setColor(c(color));
        g.fill(path(pts, n));
    }

    @Override public void polyStroke(float[] pts, int color, float w) { polyStroke(pts, pts.length, color, w); }

    @Override public void polyStroke(float[] pts, int n, int color, float w) {
        g.setColor(c(color));
        g.setStroke(new BasicStroke(w, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g.draw(path(pts, n));
    }

    private static Path2D path(float[] pts, int n) {
        Path2D.Float p = new Path2D.Float();
        p.moveTo(pts[0], pts[1]);
        for (int i = 2; i + 1 < n; i += 2) p.lineTo(pts[i], pts[i + 1]);
        return p;
    }

    /** Canvas measures angles clockwise from 3 o'clock with y pointing down; Java2D measures the
     *  other way round, so both the start and the direction are mirrored here. */
    @Override public void arc(float cx, float cy, float rad, float startDeg, float sweepDeg, int color, float w) {
        g.setColor(c(color));
        g.setStroke(new BasicStroke(w, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g.draw(new java.awt.geom.Arc2D.Float(cx - rad, cy - rad, rad * 2, rad * 2,
                -(startDeg + sweepDeg), sweepDeg, java.awt.geom.Arc2D.OPEN));
    }

    @Override public void text(String s, float x, float y, float size, int color, int align, boolean boldFace) {
        Font f = (boldFace ? BOLD : REG).deriveFont(size);
        TextLayout tl = new TextLayout(s, f, FRC);
        float adv = (float) tl.getAdvance();
        float dx = align == Gfx.LEFT ? 0f : (align == Gfx.RIGHT ? -adv : -adv * 0.5f);
        g.setColor(c(color));
        tl.draw(g, x + dx, y);
    }

    @Override public float textW(String s, float size, boolean boldFace) {
        Font f = (boldFace ? BOLD : REG).deriveFont(size);
        return (float) new TextLayout(s, f, FRC).getAdvance();
    }
}
