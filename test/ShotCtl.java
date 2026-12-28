package app.novyra.tawam;

import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.io.File;
import javax.imageio.ImageIO;

/** Renders the two touch schemes, so the control can be inspected without a phone. */
public class ShotCtl {
    static final int W = 1080, H = 2340;
    static String dir = "out/shots";

    public static void main(String[] args) throws Exception {
        if (args.length > 0) dir = args[0];
        new File(dir).mkdirs();

        // 0. the field before any touch: no stick, no ring, nothing
        App z = new App();
        z.layout(W, H);
        z.prog.ctl = Ctl.STICK;
        z.startLevel(11);
        z.sim.u = 0.32f; z.sim.tu = 0.32f; z.sim.v = 1.55f; z.sim.tv = 1.55f;
        z.sim.camV = 1.00f; z.sim.time = 9.4f; z.sim.hasKey = true;
        z.veil = 0f; z.appear = 0f; z.screenT = 1f; z.hint = 0f; z.tipT = 0f;
        shot(z, "29-play-no-stick");

        // 1. the stick held up: base, knob, and the pair clear of the thumb
        App a = new App();
        a.layout(W, H);
        a.prog.ctl = Ctl.STICK;
        a.startLevel(11);
        a.sim.u = 0.32f; a.sim.tu = 0.32f; a.sim.v = 1.55f; a.sim.tv = 1.55f;
        a.sim.camV = 1.00f; a.sim.time = 9.4f; a.sim.hasKey = true;
        a.sim.stickDown(W * 0.5f, H * 0.72f);
        a.fingerOn = true; a.fingerX = a.sim.stickBaseX; a.fingerY = a.sim.stickBaseY - a.sim.stickR;
        a.sim.stickTo(a.fingerX, a.fingerY);
        a.veil = 0f; a.appear = 0f; a.screenT = 1f; a.hint = 0f; a.tipT = 0f;
        shot(a, "30-stick-held");

        // 2. the old drag with the thumb sitting on the left twin: the lifted copy and its shadow
        App b = new App();
        b.layout(W, H);
        b.prog.ctl = Ctl.DRAG;
        b.startLevel(11);
        b.sim.u = 0.32f; b.sim.tu = 0.32f; b.sim.v = 1.55f; b.sim.tv = 1.55f;
        b.sim.camV = 1.00f; b.sim.time = 9.4f; b.sim.hasKey = true;
        b.fingerOn = true;
        b.fingerX = W * 0.5f + 0.32f * b.sim.halfW;
        b.fingerY = b.sim.yOf(b.sim.v);
        b.veil = 0f; b.appear = 0f; b.screenT = 1f; b.hint = 0f; b.tipT = 0f;
        shot(b, "31-drag-thumb-on-twin");
    }

    static void shot(App app, String name) throws Exception {
        BufferedImage img = new BufferedImage(W, H, BufferedImage.TYPE_INT_RGB);
        Graphics2D g = img.createGraphics();
        Renderer.draw(new DesktopGfx(g), app);
        g.dispose();
        ImageIO.write(img, "png", new File(dir + "/" + name + ".png"));
        System.out.println("  " + name);
    }
}
