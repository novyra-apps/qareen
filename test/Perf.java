package app.novyra.tawam;

import java.awt.Graphics2D;
import java.awt.image.BufferedImage;

/** What a frame costs, measured on the same drawing code the phone runs.
 *
 *  The numbers are the desktop renderer's, so they are not a phone's frame times; what they do show
 *  is how much work one frame asks for and how a screen change compares with a settled screen. The
 *  phone draws through Canvas, which is faster, but the ratio between one screen and two is the
 *  same. */
public class Perf {

    static final int W = 1080, H = 2340;
    static Graphics2D bg2d;
    static BufferedImage bgImg;
    static DesktopGfx bgG;
    static long bgKey = Long.MIN_VALUE;

    /** The frame the phone actually draws: the still background blitted from its bitmap, then the
     *  screen on top of it. Mirrors GameView.paintFrame so the numbers describe the same work. */
    static void paintFrame(App app, Graphics2D gg) {
        if (bgImg == null) {
            bgImg = new BufferedImage(W, H, BufferedImage.TYPE_INT_RGB);
            bgG = new DesktopGfx(bgImg.createGraphics());
        }
        long key = Renderer.bgKey(app);
        if (key != bgKey) { Renderer.background(bgG, app); bgKey = key; }
        gg.drawImage(bgImg, 0, 0, null);
        app.bgCached = true;
    }

    public static void main(String[] args) throws Exception {
        App app = new App();
        app.layout(W, H);
        for (int i = 0; i < 11; i++) app.prog.markCleared(i);
        app.prog.lastLevel = 11;
        app.ui.world = 1;
        app.ui.level = 11;
        app.rebuild();

        BufferedImage img = new BufferedImage(W, H, BufferedImage.TYPE_INT_RGB);
        Graphics2D g = img.createGraphics();
        bg2d = g;
        DesktopGfx gfx = new DesktopGfx(g);

        // warm up: the first frames pay for class loading and the font cache
        for (int i = 0; i < 30; i++) { paintFrame(app, bg2d); Renderer.draw(gfx, app); app.update(1f / 60f); }

        System.out.println("screen,avg_ms,p95_ms,max_ms");
        for (int s : new int[]{Ui.HOME, Ui.MAP, Ui.CHAL, Ui.SET, Ui.HELP, Ui.SKIN, Ui.PLAY}) {
            if (s == Ui.PLAY) { app.startLevel(11); }
            app.ui.screen = s;
            app.ui.overlay = Ui.OV_NONE;
            app.rebuild();
            report("screen " + name(s), app, gfx, 40);
        }
        for (int o : new int[]{Ui.OV_INFO, Ui.OV_PAUSE, Ui.OV_CLEAR, Ui.OV_RESET}) {
            app.ui.screen = Ui.MAP;
            app.ui.overlay = o;
            app.rebuild();
            report("sheet " + o, app, gfx, 40);
        }

        // a whole navigation pass, frame by frame: how long each change takes to land
        app.ui.screen = Ui.HOME;
        app.ui.overlay = Ui.OV_NONE;
        app.rebuild();
        System.out.println();
        System.out.println("navigation: the frame a change lands on");
        nav(app, gfx, "home->map", () -> TestAll.tapHot(app, Hot.TILE_MAP));
        nav(app, gfx, "map->briefing", () -> app.openInfo(11));
        nav(app, gfx, "briefing->play", () -> TestAll.tapHot(app, Hot.START));
        nav(app, gfx, "play->pause", () -> TestAll.tapHot(app, Hot.PAUSE));
        nav(app, gfx, "pause->play", () -> TestAll.tapHot(app, Hot.RESUME));
        nav(app, gfx, "back: play->pause", () -> app.back());
        nav(app, gfx, "back: pause->play", () -> app.back());
        nav(app, gfx, "back: play->map", () -> { TestAll.tapHot(app, Hot.PAUSE); TestAll.tapHot(app, Hot.MAP_BTN); });
        nav(app, gfx, "back: map->home", () -> app.back());
        nav(app, gfx, "home->settings", () -> TestAll.tapHot(app, Hot.TILE_SET));
        nav(app, gfx, "back: settings->home", () -> app.back());
        g.dispose();
    }

    /** The frame a change lands on: the screen must be the new one, fully drawn, on the very next
     *  frame. Anything later is a transition, and a transition is what we took out. */
    static void nav(App app, DesktopGfx gfx, String what, Runnable change) {
        change.run();
        long t0 = System.nanoTime();
        paintFrame(app, bg2d);
        Renderer.draw(gfx, app);
        float ms = (System.nanoTime() - t0) / 1e6f;
        System.out.printf("  %-18s first frame %.2f ms, screen=%s overlay=%d%n", what, ms, name(app.ui.screen), app.ui.overlay);
    }

    static void report(String what, App app, DesktopGfx gfx, int n) {
        // the first frames of a screen the desktop has never drawn pay for class loading and glyph
        // lookups that the phone pays once, on install; measure the screen, not the loader
        for (int i = 0; i < 6; i++) { paintFrame(app, bg2d); Renderer.draw(gfx, app); app.update(1f / 60f); }
        float[] t = new float[n];
        for (int i = 0; i < n; i++) {
            long t0 = System.nanoTime();
            paintFrame(app, bg2d);
            Renderer.draw(gfx, app);
            t[i] = (System.nanoTime() - t0) / 1e6f;
            app.update(1f / 60f);
        }
        java.util.Arrays.sort(t);
        float sum = 0f;
        for (float v : t) sum += v;
        System.out.printf("%s,%.2f,%.2f,%.2f%n", what, sum / n, t[(int) (n * 0.95f) - 1], t[n - 1]);
    }

    static String card(int o) {
        switch (o) {
            case Ui.OV_NONE: return "no card";
            case Ui.OV_INFO: return "briefing";
            case Ui.OV_PAUSE: return "pause";
            case Ui.OV_CLEAR: return "result";
            case Ui.OV_WORLD: return "world finished";
            case Ui.OV_END: return "game finished";
            case Ui.OV_RESET: return "reset question";
            default: return "?";
        }
    }

    static String name(int s) {
        switch (s) {
            case Ui.HOME: return "home";
            case Ui.MAP: return "map";
            case Ui.CHAL: return "challenges";
            case Ui.SET: return "settings";
            case Ui.HELP: return "help";
            case Ui.SKIN: return "skins";
            case Ui.PLAY: return "play";
            default: return "?";
        }
    }
}
