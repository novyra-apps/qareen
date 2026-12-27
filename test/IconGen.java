package app.novyra.tawam;

import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.io.File;
import javax.imageio.ImageIO;

/** Renders the Qareen launcher art in the game's own album style: the same palette, the same cream
 *  card, the same ink outline and hard shadow, drawn with the same code the screens use.
 *
 *  Writes the whole icon set: the three candidates, the legacy square icons at every density, the
 *  adaptive foreground/background/monochrome layers, and the 512 store icon.
 */
public class IconGen {

    static float S = 1024;

    public static void main(String[] a) throws Exception {
        String dir = a.length > 0 ? a[0] : "icons";
        new File(dir).mkdirs();

        // the three candidates the user picked between
        for (int v = 1; v <= 3; v++) {
            ImageIO.write(render(v, 1024), "png", new File(dir + "/qareen-icon-" + v + ".png"));
            ImageIO.write(render(v, 48), "png", new File(dir + "/qareen-icon-" + v + "-48.png"));
            ImageIO.write(render(v, 72), "png", new File(dir + "/qareen-icon-" + v + "-72.png"));
        }
        strip(dir, 72, 30);
        strip(dir, 48, 24);

        // the chosen one, in every form Android and the store ask for
        String res = a.length > 1 ? a[1] : "app/res";
        String[] buckets = {"mdpi", "hdpi", "xhdpi", "xxhdpi", "xxxhdpi"};
        float[] scale = {1f, 1.5f, 2f, 3f, 4f};
        for (int i = 0; i < buckets.length; i++) {
            int legacy = Math.round(48 * scale[i]);
            write(res + "/mipmap-" + buckets[i] + "/ic_launcher.png", square(legacy, false), legacy);
            write(res + "/mipmap-" + buckets[i] + "/ic_launcher_round.png", square(legacy, true), legacy);
            int layer = Math.round(108 * scale[i]);
            write(res + "/drawable-" + buckets[i] + "/ic_launcher_background.png", background(layer), layer);
            write(res + "/drawable-" + buckets[i] + "/ic_launcher_foreground.png", foreground(layer), layer);
            write(res + "/drawable-" + buckets[i] + "/ic_launcher_monochrome.png", monochrome(layer), layer);
        }
        ImageIO.write(render(2, 512), "png", new File(dir + "/qareen-store-512.png"));
        ImageIO.write(preview(), "png", new File(dir + "/qareen-adaptive-preview.png"));
        System.out.println("icons written");
    }

    static void write(String path, BufferedImage img, int n) throws Exception {
        File f = new File(path);
        f.getParentFile().mkdirs();
        ImageIO.write(img, "png", f);
    }

    static BufferedImage canvas(int n) {
        BufferedImage img = new BufferedImage(n, n, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = img.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_STROKE_CONTROL, RenderingHints.VALUE_STROKE_PURE);
        return img;
    }

    static BufferedImage render(int v, int n) {
        BufferedImage img = canvas(n);
        Graphics2D g2 = img.createGraphics();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g2.setRenderingHint(RenderingHints.KEY_STROKE_CONTROL, RenderingHints.VALUE_STROKE_PURE);
        S = n;
        Gfx g = new DesktopGfx(g2);
        page(g);
        float m = S * 0.115f;
        g.save();
        if (v == 2) {
            g.translate(S * 0.5f, S * 0.5f);
            g.rotate(-4f);
            g.translate(-S * 0.5f, -S * 0.5f);
        }
        Design.panel(g, m, m, S - m, S - m, S * 0.115f, 0, 1f);
        if (v == 1) mirror(g);
        else if (v == 2) pair(g);
        else reflect(g);
        g.restore();
        g2.dispose();
        return img;
    }

    /** The album page: violet field, light from the top left, paper confetti. */
    static void page(Gfx g) {
        g.vGrad(0, 0, S, S, Design.BG1, Design.BG0);
        g.radial(S * 0.20f, S * 0.08f, S * 0.85f, Design.alpha(0xFF8A55C0, 0.40f));
        Design.confetti(g, S, S, Design.TEAL, Design.YEL);
    }

    /** 1 - the mirror: two twins facing each other across the dotted line. */
    static void mirror(Gfx g) {
        float cx = S * 0.5f, cy = S * 0.545f, r = S * 0.135f, gap = S * 0.175f;
        for (float y = S * 0.24f; y < S * 0.80f; y += S * 0.055f) {
            g.line(cx, y, cx, Math.min(S * 0.80f, y + S * 0.030f), Design.alpha(Design.INK, 0.35f), S * 0.012f);
        }
        Design.orb(g, cx - gap, cy, r, Design.TEAL);
        Design.orb(g, cx + gap, cy, r, Design.YEL);
        Design.star(g, cx, S * 0.205f, S * 0.058f, Design.GOLD);
    }

    /** 2 - the pair: two twins leaning into one shape, with the album's star badge. Chosen. */
    static void pair(Gfx g) {
        float cx = S * 0.5f, cy = S * 0.52f, r = S * 0.143f, off = S * 0.120f;
        Design.orb(g, cx - off, cy, r, Design.TEAL);
        Design.orb(g, cx + off, cy, r, Design.YEL);
        float bx = S * 0.760f, by = S * 0.775f;
        g.circle(bx, by, S * 0.098f, Design.CREAM);
        g.arc(bx, by, S * 0.098f, 0f, 360f, Design.INK, S * 0.011f);
        Design.star(g, bx, by, S * 0.062f, Design.GOLD);
    }

    /** 3 - the reflection: one twin and the one that mirrors it, across the ink line. */
    static void reflect(Gfx g) {
        float cx = S * 0.5f, r = S * 0.128f, top = S * 0.315f, bot = S * 0.695f;
        for (float x = S * 0.225f; x < S * 0.79f; x += S * 0.062f) {
            g.line(x, S * 0.505f, Math.min(S * 0.79f, x + S * 0.034f), S * 0.505f, Design.alpha(Design.INK, 0.35f), S * 0.012f);
        }
        Design.orb(g, cx, top, r, Design.TEAL);
        g.alpha(0.52f);
        Design.orb(g, cx, bot, r, Design.TEAL, -1);
        g.alpha(1f);
    }

    // ---------------- the chosen icon, as the platform wants it ----------------

    /** A legacy launcher icon: the full square art, or the same art cropped to a circle. */
    static BufferedImage square(int n, boolean round) {
        BufferedImage img = render(2, n);
        if (!round) return img;
        BufferedImage out = canvas(n);
        Graphics2D g = out.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.setClip(new java.awt.geom.Ellipse2D.Float(0, 0, n, n));
        g.drawImage(img, 0, 0, null);
        g.dispose();
        return out;
    }

    /** The adaptive background layer: the violet page, full bleed, nothing to crop. */
    static BufferedImage background(int n) {
        BufferedImage img = canvas(n);
        Graphics2D g2 = img.createGraphics();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        S = n;
        Gfx g = new DesktopGfx(g2);
        page(g);
        g2.dispose();
        return img;
    }

    /** The adaptive foreground layer: the same idea as a disc, so no launcher mask can cut a corner
     *  off it. Everything lives inside the 66dp safe circle of the 108dp canvas. */
    static BufferedImage foreground(int n) {
        BufferedImage img = canvas(n);
        Graphics2D g2 = img.createGraphics();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g2.setRenderingHint(RenderingHints.KEY_STROKE_CONTROL, RenderingHints.VALUE_STROKE_PURE);
        S = n;
        Gfx g = new DesktopGfx(g2);
        float c = n * 0.5f, rad = n * 0.300f;
        // the card as a disc: shadow, cream face, ink outline
        g.circle(c, c + rad * 0.055f, rad * 1.02f, Design.alpha(Design.SHADOW, 0.50f));
        g.circle(c, c, rad, Design.CREAM);
        g.arc(c, c, rad - n * 0.006f, 0f, 360f, Design.INK, Math.max(2f, n * 0.016f));

        float r = n * 0.102f, off = n * 0.082f, cy = c - n * 0.014f;
        Design.orb(g, c - off, cy, r, Design.TEAL);
        Design.orb(g, c + off, cy, r, Design.YEL);
        float bx = c + n * 0.152f, by = c + n * 0.148f, br = n * 0.066f;
        g.circle(bx, by, br, Design.CREAM);
        g.arc(bx, by, br, 0f, 360f, Design.INK, Math.max(1.5f, n * 0.008f));
        Design.star(g, bx, by, br * 0.62f, Design.GOLD);
        g2.dispose();
        return img;
    }

    /** The monochrome layer for themed icons: one flat silhouette, no colour, no outline. */
    static BufferedImage monochrome(int n) {
        BufferedImage img = canvas(n);
        Graphics2D g2 = img.createGraphics();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        S = n;
        Gfx g = new DesktopGfx(g2);
        float c = n * 0.5f;
        float r = n * 0.102f, off = n * 0.080f, cy = c - n * 0.030f;
        int white = 0xFFFFFFFF;
        g.circle(c - off, cy, r, white);
        g.circle(c + off, cy, r, white);
        // the badge reads as a ring with a star knocked out of it
        float bx = c + n * 0.135f, by = c + n * 0.140f, br = n * 0.060f;
        g.circle(bx, by, br, white);
        g.circle(bx, by, br * 0.62f, 0);
        Design.star(g, bx, by, br * 0.52f, white);
        g2.dispose();
        return img;
    }

    /** The adaptive icon as a launcher draws it: circle, squircle and square masks over the layers. */
    static BufferedImage preview() {
        int n = 216, gap = 26, w = 3 * n + 4 * gap, h = n + 2 * gap;
        BufferedImage out = new BufferedImage(w, h, BufferedImage.TYPE_INT_RGB);
        Graphics2D g = out.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.setColor(new java.awt.Color(0x2E1533));
        g.fillRect(0, 0, w, h);
        BufferedImage bg = background(n), fg = foreground(n);
        java.awt.Shape[] masks = {
                new java.awt.geom.Ellipse2D.Float(0, 0, n, n),
                new java.awt.geom.RoundRectangle2D.Float(0, 0, n, n, n * 0.42f, n * 0.42f),
                new java.awt.geom.Rectangle2D.Float(0, 0, n, n)};
        for (int i = 0; i < 3; i++) {
            java.awt.geom.AffineTransform at = java.awt.geom.AffineTransform.getTranslateInstance(gap + i * (n + gap), gap);
            java.awt.Shape s = at.createTransformedShape(masks[i]);
            java.awt.Shape old = g.getClip();
            g.setClip(s);
            g.drawImage(bg, (int) at.getTranslateX(), (int) at.getTranslateY(), null);
            g.drawImage(fg, (int) at.getTranslateX(), (int) at.getTranslateY(), null);
            g.setClip(old);
        }
        g.dispose();
        return out;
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
    }
}
