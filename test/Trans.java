package app.novyra.tawam;

import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.io.File;
import javax.imageio.ImageIO;

/** Renders a transition frame by frame, so how the game moves can be looked at without a phone.
 *
 *  usage: Trans <outDir> [reduced]
 *  Each move gets a numbered series of PNGs: the same frames are rendered from the old build and the
 *  new one, which is how a change in motion is compared instead of described. */
public class Trans {

    static final int W = 1080, H = 2340;
    static String dir = "out/trans";
    static int n = 0;

    public static void main(String[] args) throws Exception {
        if (args.length > 0) dir = args[0];
        if (args.length > 1) Motion.reduced = args[1].equals("reduced");
        new File(dir).mkdirs();

        // a player part-way through, so every screen has something on it
        App app = new App();
        app.layout(W, H);
        for (int i = 0; i < 11; i++) app.prog.markCleared(i);
        app.prog.lastLevel = 11;
        app.ui.world = 1;
        app.ui.level = 11;
        app.rebuild();
        app.screenT = 1f;
        app.prevScreen = -1;

        // 1. home -> map: going deeper
        TestAll.tapHot(app, Hot.TILE_MAP);
        frames(app, "01-home-to-map", 18);

        // 2. map -> home: coming back, same move mirrored and quicker
        TestAll.tapHot(app, Hot.BACK);
        frames(app, "02-map-to-home", 14);

        // 3. home -> the game
        app.startLevel(11);
        frames(app, "03-home-to-play", 18);

        // 4. the pause sheet over the field
        TestAll.tapHot(app, Hot.PAUSE);
        frames(app, "04-pause-sheet", 16);

        // 5. the result card
        app.ui.overlay = Ui.OV_CLEAR;
        app.clearAnim = 0f;
        app.overlayT = 0f;
        app.rebuild();
        frames(app, "05-clear-card", 18);

        // 6. the level briefing sheet, opened from the map, and 7. closed again
        app.ui.overlay = Ui.OV_NONE;
        app.ui.screen = Ui.MAP;
        app.ui.world = 1;
        app.rebuild();
        app.screenT = 1f;
        app.openInfo(11);
        frames(app, "06-info-open", 16);
        app.closeOverlay();
        frames(app, "07-info-close", 14);

        System.out.println("wrote " + n + " frames to " + dir);
    }

    /** Steps the game one frame at a time and writes each frame out. */
    static void frames(App app, String name, int count) throws Exception {
        for (int i = 0; i < count; i++) {
            BufferedImage img = new BufferedImage(W, H, BufferedImage.TYPE_INT_RGB);
            Graphics2D g = img.createGraphics();
            Renderer.draw(new DesktopGfx(g), app);
            g.dispose();
            ImageIO.write(img, "png", new File(dir + "/" + name + "-" + String.format("%02d", i) + ".png"));
            n++;
            app.update(1f / 60f);
        }
    }
}
