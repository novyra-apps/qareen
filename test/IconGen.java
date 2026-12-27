package app.novyra.tawam;

import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.io.File;
import javax.imageio.ImageIO;

/** Renders the launcher icons in the game's own album style: the same palette, the same cream
 *  card, the same ink outline and hard shadow, drawn with the same code the screens use. */
public class IconGen {

    static final int S = 1024;

    public static void main(String[] a) throws Exception {
        String dir = a.length > 0 ? a[0] : "icons";
        new File(dir).mkdirs();
        for (int v = 1; v <= 3; v++) {
            BufferedImage img = new BufferedImage(S, S, BufferedImage.TYPE_INT_ARGB);
            Graphics2D g2 = img.createGraphics();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setRenderingHint(RenderingHints.KEY_STROKE_CONTROL, RenderingHints.VALUE_STROKE_PURE);
            Gfx g = new DesktopGfx(g2);
            draw(g, v);
            g2.dispose();
            ImageIO.write(img, "png", new File(dir + "/qareen-icon-" + v + ".png"));
            ImageIO.write(small(img, 48), "png", new File(dir + "/qareen-icon-" + v + "-48.png"));
            ImageIO.write(small(img, 72), "png", new File(dir + "/qareen-icon-" + v + "-72.png"));
            System.out.println("icon " + v);
        }
        sheet(dir);
    }

    /** Nearest-neighbour would lie about a real launcher, which downscales properly: this is a
     *  box filter, the same thing the launcher does, so the small view is honest. */
    static BufferedImage small(BufferedImage src, int n) {
        BufferedImage out = new BufferedImage(n, n, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = out.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
        g.setRenderingHint(RenderingHints.KEY_RENDERING, RenderingHints.VALUE_RENDER_QUALITY);
        g.drawImage(src, 0, 0, n, n, null);
        g.dispose();
        return out;
    }

    static void draw(Gfx g, int v) {
        float W = S, H = S;
        // the album page: the violet field, a soft light from the top left, paper confetti
        g.vGrad(0, 0, W, H, Design.BG1, Design.BG0);
        g.radial(W * 0.20f, H * 0.08f, W * 0.85f, Design.alpha(0xFF8A55C0, 0.40f));
        Design.confetti(g, W, H, Design.TEAL, Design.YEL);

        // the card: cream, ink outline, hard shadow under it, a slight tilt so it reads as a sticker
        float m = W * 0.115f;
        float tilt = v == 2 ? -4f : 0f;
        g.save();
        g.translate(W * 0.5f, H * 0.5f);
        g.rotate(tilt);
        g.translate(-W * 0.5f, -H * 0.5f);
        Design.panel(g, m, m, W - m, H - m, W * 0.115f, 0, 1f);
        if (v == 1) mirror(g);
        else if (v == 2) pair(g);
        else reflect(g);
        g.restore();
    }

    /** 1 — the mirror: two twins facing each other across the dotted line. */
    static void mirror(Gfx g) {
        float cx = S * 0.5f, cy = S * 0.545f, r = S * 0.135f, gap = S * 0.175f;
        for (float y = S * 0.24f; y < S * 0.80f; y += S * 0.055f) {
            g.line(cx, y, cx, Math.min(S * 0.80f, y + S * 0.030f), Design.alpha(Design.INK, 0.35f), S * 0.012f);
        }
        Design.orb(g, cx - gap, cy, r, Design.TEAL);
        Design.orb(g, cx + gap, cy, r, Design.YEL);
        Design.star(g, cx, S * 0.205f, S * 0.058f, Design.GOLD);
    }

    /** 2 — the pair: two twins overlapping into one shape, with the album's star badge. */
    static void pair(Gfx g) {
        float cx = S * 0.5f, cy = S * 0.52f, r = S * 0.143f, off = S * 0.120f;
        Design.orb(g, cx - off, cy, r, Design.TEAL);
        Design.orb(g, cx + off, cy, r, Design.YEL);
        // the star badge sits on the card's corner, like a sticker on the page
        float bx = S * 0.760f, by = S * 0.775f;
        g.circle(bx, by, S * 0.098f, Design.CREAM);
        g.arc(bx, by, S * 0.098f, 0f, 360f, Design.INK, S * 0.011f);
        Design.star(g, bx, by, S * 0.062f, Design.GOLD);
    }

    /** 3 — the reflection: one twin, and the one that mirrors it, across the ink line. */
    static void reflect(Gfx g) {
        float cx = S * 0.5f, r = S * 0.128f, top = S * 0.315f, bot = S * 0.695f;
        for (float x = S * 0.225f; x < S * 0.79f; x += S * 0.062f) {
            g.line(x, S * 0.505f, Math.min(S * 0.79f, x + S * 0.034f), S * 0.505f, Design.alpha(Design.INK, 0.35f), S * 0.012f);
        }
        Design.orb(g, cx, top, r, Design.TEAL);
        // the reflection: the same twin, fainter, below the line and with no marker of its own
        g.alpha(0.52f);
        Design.orb(g, cx, bot, r, Design.TEAL, -1);
        g.alpha(1f);
    }

    /** Strips of the three icons at launcher sizes, so the small view can be judged directly. */
    static void sheet(String dir) throws Exception {
        strip(dir, 72, 30);
        strip(dir, 48, 24);
    }

    static void strip(String dir, int n, int pad) throws Exception {
        int w = 3 * n + 4 * pad, h = n + 2 * pad;
        BufferedImage out = new BufferedImage(w, h, BufferedImage.TYPE_INT_RGB);
        Graphics2D g = out.createGraphics();
        g.setColor(new java.awt.Color(0x2E1533));
        g.fillRect(0, 0, w, h);
        for (int i = 0; i < 3; i++) {
            BufferedImage ic = ImageIO.read(new File(dir + "/qareen-icon-" + (i + 1) + "-" + n + ".png"));
            g.drawImage(ic, pad + i * (n + pad), pad, null);
        }
        g.dispose();
        ImageIO.write(out, "png", new File(dir + "/qareen-" + n + "-strip.png"));
        System.out.println("strip");
    }
}
