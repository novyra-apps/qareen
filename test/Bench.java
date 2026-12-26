package app.novyra.tawam;

import java.awt.Graphics2D;
import java.awt.image.BufferedImage;

/** Frame-cost bench for the off-device renderer: how many drawing calls one frame makes and how long
 *  a frame takes in Java2D. The phone runs the same call sequence on Canvas, so the counts are the
 *  device-independent measure and the timing is the relative one. */
public class Bench {

    static final int W = 1080, H = 2340;

    /** Counts every primitive the renderer asks for, and the expensive ones separately. */
    static final class Count implements Gfx {
        int vGrad, radial, rect, roundRect, roundRectStroke, circle, line, poly, polyStroke, arc, text, clip, clipRound, xform;
        int total() {
            return vGrad + radial + rect + roundRect + roundRectStroke + circle + line + poly + polyStroke + arc + text + clip + clipRound;
        }
        /** Gradients are the costly ones on Canvas: each one builds a shader and fills a large area. */
        int shaders() { return vGrad + radial; }
        void reset() {
            vGrad = radial = rect = roundRect = roundRectStroke = circle = line = poly = polyStroke = arc = text = clip = clipRound = xform = 0;
        }
        public void save() { xform++; }
        public void restore() { xform++; }
        public void translate(float x, float y) { xform++; }
        public void rotate(float d) { xform++; }
        public void scale(float x, float y) { xform++; }
        public void clip(float l, float t, float r, float b) { clip++; }
        public void clipRound(float l, float t, float r, float b, float rad) { clipRound++; }
        public void rect(float l, float t, float r, float b, int c) { rect++; }
        public void roundRect(float l, float t, float r, float b, float rad, int c) { roundRect++; }
        public void roundRectStroke(float l, float t, float r, float b, float rad, int c, float w) { roundRectStroke++; }
        public void circle(float cx, float cy, float rad, int c) { circle++; }
        public void line(float x1, float y1, float x2, float y2, int c, float w) { line++; }
        public void vGrad(float l, float t, float r, float b, int top, int bottom) { vGrad++; }
        public void radial(float cx, float cy, float rad, int c) { radial++; }
        public void poly(float[] p, int c) { poly++; }
        public void poly(float[] p, int n, int c) { poly++; }
        public void polyStroke(float[] p, int c, float w) { polyStroke++; }
        public void polyStroke(float[] p, int n, int c, float w) { polyStroke++; }
        public void arc(float cx, float cy, float rad, float s, float sw, int c, float w) { arc++; }
        public void text(String s, float x, float y, float size, int c, int align, boolean bold) { text++; }
        public float textW(String s, float size, boolean bold) { return s.length() * size * 0.55f; }
    }

    public static void main(String[] args) throws Exception {
        int frames = args.length > 0 ? Integer.parseInt(args[0]) : 120;

        App app = new App();
        app.layout(W, H);
        for (int i = 0; i < 11; i++) app.prog.markCleared(i);
        app.prog.challengeStreak = 4;
        app.prog.lastLevel = 11;
        app.ui.world = 1;
        app.ui.level = 11;

        // ---- play screen, mid level, with a trail behind the pair ----
        app.ui.screen = Ui.PLAY;
        app.startLevel(11);
        app.sim.u = 0.32f; app.sim.tu = 0.32f; app.sim.v = 1.55f; app.sim.tv = 1.55f;
        app.sim.camV = 1.00f;
        app.sim.time = 9.4f;
        app.sim.hasKey = true;
        app.sim.shardMask = 1; app.sim.runShards = 1;
        for (int i = 0; i < 10; i++) app.fx.push(app.sim.u, app.sim.v - i * 0.01f);
        app.lay.build(app.ui, W, H);

        run("play", app, frames);

        // ---- map ----
        app.ui.screen = Ui.MAP;
        app.ui.world = 1;
        app.lay.build(app.ui, W, H);
        run("map ", app, frames);

        // ---- home ----
        app.ui.screen = Ui.HOME;
        app.lay.build(app.ui, W, H);
        run("home", app, frames);
    }

    private static void run(String name, App app, int frames) {
        // ---- what one frame costs when nothing is cached: the 1.2 path ----
        app.bgCached = false;
        Count c = new Count();
        Renderer.draw(c, app);
        int total = c.total(), shaders = c.shaders(), radial = c.radial, vGrad = c.vGrad;
        int clips = c.clip + c.clipRound, texts = c.text;

        BufferedImage img = new BufferedImage(W, H, BufferedImage.TYPE_INT_RGB);
        Graphics2D g2 = img.createGraphics();
        DesktopGfx dg = new DesktopGfx(g2);
        for (int i = 0; i < 15; i++) Renderer.draw(dg, app);
        double full = time(dg, app, frames);

        // ---- what one frame costs with the background cached: the 1.3 path ----
        app.bgCached = true;
        Count c2 = new Count();
        Renderer.draw(c2, app);
        long t0 = System.nanoTime();
        Renderer.background(dg, app);          // the one-off cost, paid on a screen change
        long t1 = System.nanoTime();
        double bgMs = (t1 - t0) / 1e6;
        for (int i = 0; i < 10; i++) Renderer.draw(dg, app);
        double cached = time(dg, app, frames);
        app.bgCached = false;
        g2.dispose();

        System.out.printf("%s  full %6.2f ms  |  cached %6.2f ms + %.2f ms once  |  ops %4d -> %4d  shaders %3d -> %3d  (radial %3d -> %3d, vGrad %2d -> %2d, clip %2d -> %2d, text %2d)%n",
                name, full, cached, bgMs, total, c2.total(), shaders, c2.shaders(),
                radial, c2.radial, vGrad, c2.vGrad, clips, c2.clip + c2.clipRound, texts);
    }

    private static double time(DesktopGfx dg, App app, int frames) {
        long t0 = System.nanoTime();
        for (int i = 0; i < frames; i++) Renderer.draw(dg, app);
        return (System.nanoTime() - t0) / 1e6 / frames;
    }
}
