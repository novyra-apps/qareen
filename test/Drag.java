package app.novyra.tawam;

import java.awt.Graphics2D;
import java.awt.image.BufferedImage;

/** The sheet as a bottom sheet: a press on the card holds it, a pull down dismisses it, a press
 *  beside it closes it, and the time mission is not the level's own clock. */
public class Drag {

    static final int W = 1080, H = 2340;
    static int pass = 0, fail = 0;

    public static void main(String[] args) throws Exception {
        App app = new App();
        app.layout(W, H);
        for (int i = 0; i < 20; i++) app.prog.markCleared(i);
        app.prog.lastLevel = 11;
        BufferedImage img = new BufferedImage(W, H, BufferedImage.TYPE_INT_RGB);
        Graphics2D g = img.createGraphics();
        DesktopGfx gfx = new DesktopGfx(g);
        for (int i = 0; i < 20; i++) { Renderer.draw(gfx, app); app.update(1f / 60f); }

        app.startLevel(11);
        app.ui.overlay = Ui.OV_PAUSE; app.rebuild(); app.update(1f / 60f);
        float[] p = Sheets.panel(Ui.OV_PAUSE, W, H, false);
        float cx = W * 0.5f;

        // a press on the card itself (above the buttons) must not close it
        app.down(cx, p[1] + H * 0.02f);
        check(app.ui.overlay == Ui.OV_PAUSE, "a press on the card keeps it open");
        app.move(cx, p[1] + H * 0.06f);
        check(app.sheetDrag > H * 0.03f, "the card follows the finger down  " + Math.round(app.sheetDrag));
        app.up();
        check(app.ui.overlay == Ui.OV_PAUSE && app.sheetDrag == 0f, "a short pull goes back where it was");

        // a long pull dismisses it
        app.down(cx, p[1] + H * 0.02f);
        app.move(cx, p[1] + H * 0.30f);
        float pulled = app.sheetDrag;
        app.up();
        check(app.ui.overlay == Ui.OV_NONE && pulled > H * 0.16f, "a long pull closes the card  " + Math.round(pulled));

        // the level is still there underneath
        check(app.ui.screen == Ui.PLAY && app.sim.state == Sim.PLAY, "closing the card leaves the level running");

        // a press beside the card still closes it
        app.ui.overlay = Ui.OV_PAUSE; app.rebuild(); app.update(1f / 60f);
        app.down(W * 0.5f, H * 0.06f);
        check(app.ui.overlay == Ui.OV_NONE, "a press beside the card closes it");

        // the buttons still act on the press, with no drag needed
        app.ui.overlay = Ui.OV_PAUSE; app.rebuild(); app.update(1f / 60f);
        TestAll.tapHot(app, Hot.RESUME);
        check(app.ui.overlay == Ui.OV_NONE, "resume still acts on the press");

        // the time mission is inside the clock, on every level
        int free = 0;
        float worst = 0f;
        for (int lvl = 0; lvl < Levels.ALL.length; lvl++) {
            float lim = Missions.limit(lvl), goal = Missions.goal(lvl);
            if (goal >= lim || goal > lim * 0.8f) free++;
            worst = Math.max(worst, goal / lim);
        }
        check(free == 0, "every level's time goal is inside its clock  worst " + String.format("%.2f", worst));
        System.out.println("  level 12: clock " + String.format("%.1f", Missions.limit(11))
                + " s, goal " + String.format("%.1f", Missions.goal(11)) + " s");

        // the same for the long levels
        System.out.println("  level 41: clock " + String.format("%.1f", Missions.limit(40))
                + " s, goal " + String.format("%.1f", Missions.goal(40)) + " s");

        System.out.println();
        System.out.println("drag: " + pass + " pass, " + fail + " fail");
        if (fail > 0) System.exit(1);
    }

    static void check(boolean ok, String what) {
        if (ok) { pass++; System.out.println("PASS  " + what); }
        else { fail++; System.out.println("FAIL  " + what); }
    }
}
