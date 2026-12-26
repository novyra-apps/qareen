package app.novyra.tawam;

/** Minimal drawing surface. Implemented by Android Canvas and by Java2D (desktop previews),
 *  so every screen can be rendered and inspected off-device. */
interface Gfx {
    int LEFT = 0, CENTER = 1, RIGHT = 2;

    void save();
    void restore();
    void translate(float x, float y);
    void rotate(float deg);
    void scale(float sx, float sy);
    /** Multiplies the alpha of everything drawn after it, until alpha(1f) is called. */
    void alpha(float a);
    void clip(float l, float t, float r, float b);
    void clipRound(float l, float t, float r, float b, float rad);

    void rect(float l, float t, float r, float b, int color);
    void roundRect(float l, float t, float r, float b, float rad, int color);
    void roundRectStroke(float l, float t, float r, float b, float rad, int color, float w);
    void circle(float cx, float cy, float rad, int color);
    void line(float x1, float y1, float x2, float y2, int color, float w);
    void vGrad(float l, float t, float r, float b, int top, int bottom);
    void radial(float cx, float cy, float rad, int color);
    void poly(float[] pts, int color);
    void poly(float[] pts, int n, int color);
    void polyStroke(float[] pts, int color, float w);
    void polyStroke(float[] pts, int n, int color, float w);
    void arc(float cx, float cy, float rad, float startDeg, float sweepDeg, int color, float w);

    void text(String s, float x, float y, float size, int color, int align, boolean bold);
    float textW(String s, float size, boolean bold);
}
