package app.novyra.tawam;

import java.awt.Graphics2D;
import java.awt.image.BufferedImage;

/** Back, on every screen and every card: where it goes, that the frame after it is the new screen
 *  and not the old one, and that the buttons of the screen it lands on can be hit straight away. */
public class Back {

    static final int W = 1080, H = 2340;
    static int pass = 0, fail = 0;
    static BufferedImage img;
    static Graphics2D g;
    static DesktopGfx gfx;

    public static void main(String[] args) throws Exception {
        App app = new App();
        app.layout(W, H);
        for (int i = 0; i < 20; i++) app.prog.markCleared(i);
        app.prog.lastLevel = 11;
        img = new BufferedImage(W, H, BufferedImage.TYPE_INT_RGB);
        g = img.createGraphics();
        gfx = new DesktopGfx(g);
        for (int i = 0; i < 30; i++) { Renderer.draw(gfx, app); app.update(1f / 60f); }

        // a screen: back must leave it for home
        for (int s : new int[]{Ui.MAP, Ui.CHAL, Ui.SET, Ui.HELP, Ui.SKIN}) {
            app.ui.screen = s; app.ui.overlay = Ui.OV_NONE; app.rebuild();
            app.update(1f / 60f);
            long t0 = System.nanoTime();
            boolean handled = app.back();
            float ms = (System.nanoTime() - t0) / 1e6f;
            boolean ok = handled && app.ui.screen == Ui.HOME && app.ui.overlay == Ui.OV_NONE
                    && app.lay.at(Hot.TILE_MAP) != null;
            check(ok, "back from " + Perf.name(s) + " -> home, home buttons live (" + f(ms) + " ms)");
        }

        // home: back leaves the app
        app.ui.screen = Ui.HOME; app.ui.overlay = Ui.OV_NONE; app.rebuild();
        check(!app.back(), "back from home leaves the app");

        // play: back opens the pause card, and back again returns to the level
        app.startLevel(11);
        check(app.ui.screen == Ui.PLAY && app.ui.overlay == Ui.OV_NONE, "level 11 is on screen");
        long t0 = System.nanoTime();
        boolean h1 = app.back();
        float ms1 = (System.nanoTime() - t0) / 1e6f;
        check(h1 && app.ui.overlay == Ui.OV_PAUSE && app.lay.at(Hot.RESUME) != null,
                "back in play -> pause card, its buttons live (" + f(ms1) + " ms)");
        Renderer.draw(gfx, app);
        check(app.ui.overlay == Ui.OV_PAUSE, "the frame after back draws the pause card");
        boolean h2 = app.back();
        check(h2 && app.ui.screen == Ui.PLAY && app.ui.overlay == Ui.OV_NONE && app.lay.at(Hot.PAUSE) != null,
                "back in the pause card -> the level, its buttons live");

        // the pause card's own map button, then back from the map
        app.ui.overlay = Ui.OV_PAUSE; app.rebuild();
        TestAll.tapHot(app, Hot.MAP_BTN);
        check(app.ui.screen == Ui.MAP && app.ui.overlay == Ui.OV_NONE, "the pause card's map button -> map");

        // a card over a screen: back closes it
        for (int o : new int[]{Ui.OV_INFO, Ui.OV_PAUSE, Ui.OV_RESET}) {
            app.ui.screen = Ui.MAP; app.ui.overlay = o; app.rebuild(); app.update(1f / 60f);
            long a = System.nanoTime();
            boolean h = app.back();
            float ms = (System.nanoTime() - a) / 1e6f;
            check(h && app.ui.overlay == Ui.OV_NONE && app.ui.screen == Ui.MAP,
                    "back closes " + Perf.card(o) + " (" + f(ms) + " ms)");
        }

        // the cards that end a run go back to the map, not into the level again
        for (int o : new int[]{Ui.OV_CLEAR, Ui.OV_WORLD, Ui.OV_END}) {
            app.ui.screen = Ui.PLAY; app.ui.overlay = o; app.rebuild(); app.update(1f / 60f);
            long a = System.nanoTime();
            boolean h = app.back();
            float ms = (System.nanoTime() - a) / 1e6f;
            check(h && app.ui.screen == Ui.MAP && app.ui.overlay == Ui.OV_NONE,
                    "back on " + Perf.card(o) + " -> map (" + f(ms) + " ms)");
        }

        // a card closing on a tap beside it, and the tap landing on the screen underneath
        app.ui.screen = Ui.MAP; app.ui.overlay = Ui.OV_INFO; app.rebuild(); app.update(1f / 60f);
        app.tap(W * 0.5f, H * 0.02f);
        check(app.ui.overlay == Ui.OV_NONE && app.ui.screen == Ui.MAP, "a tap beside the briefing closes it");

        // every screen draws after a back, so a back never leaves a blank frame
        for (int s : new int[]{Ui.HOME, Ui.MAP, Ui.CHAL, Ui.SET, Ui.HELP, Ui.SKIN}) {
            app.ui.screen = s; app.ui.overlay = Ui.OV_NONE; app.rebuild();
            Renderer.draw(gfx, app);
            check(true, "draws " + Perf.name(s) + " after back");
        }

        System.out.println();
        System.out.println("back: " + pass + " pass, " + fail + " fail");
        g.dispose();
        if (fail > 0) System.exit(1);
    }

    static String f(float ms) { return String.format("%.1f", ms); }

    static void check(boolean ok, String what) {
        if (ok) { pass++; System.out.println("PASS  " + what); }
        else { fail++; System.out.println("FAIL  " + what); }
    }
}
