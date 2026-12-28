package app.novyra.tawam;

import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.io.File;
import javax.imageio.ImageIO;

/** Frame strips of the transitions, so the motion can be judged without a phone. */
public class Anim {
    static final int W = 1080, H = 2340;
    static String dir = "/tmp/anim";

    static void save(App app, String name) throws Exception {
        BufferedImage img = new BufferedImage(W, H, BufferedImage.TYPE_INT_RGB);
        Graphics2D g = img.createGraphics();
        Renderer.draw(new DesktopGfx(g), app);
        g.dispose();
        ImageIO.write(img, "png", new File(dir + "/" + name + ".png"));
    }

    static void frames(App app, String prefix, int n) throws Exception {
        for (int i = 0; i < n; i++) {
            save(app, String.format("%s-%02d", prefix, i));
            app.update(1f / 60f);
        }
    }

    public static void main(String[] a) throws Exception {
        dir = a.length > 0 ? a[0] : dir;
        new File(dir).mkdirs();

        // a card opening over a running level
        App p = new App();
        p.layout(W, H);
        p.startLevel(3);
        for (int i = 0; i < 20; i++) p.update(1f / 60f);
        p.ui.overlay = Ui.OV_PAUSE;
        p.lay.build(p.ui, W, H);
        frames(p, "sheet", 14);

        // a menu screen arriving
        App s = new App();
        s.layout(W, H);
        for (int i = 0; i < 20; i++) s.update(1f / 60f);
        s.ui.screen = Ui.MAP;
        s.screenT = 0f;
        s.lay.build(s.ui, W, H);
        frames(s, "screen", 14);

        // the result card and its stars
        App c = new App();
        c.layout(W, H);
        c.startLevel(3);
        for (int i = 0; i < 10; i++) c.update(1f / 60f);
        Sim cs = c.sim;
        cs.hasKey = true;
        cs.u = Levels.ALL[3].doorU; cs.tu = cs.u;
        cs.v = cs.worldH * 0.985f; cs.tv = cs.worldH * 0.99f;
        c.update(1f / 60f);
        frames(c, "clear", 16);

        System.out.println("wrote frames to " + dir);
    }
}
