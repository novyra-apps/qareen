package app.novyra.tawam;

import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.io.File;
import javax.imageio.ImageIO;

/** Three home-screen directions for Qareen, drawn from the real saved state.
 *  Mockups only: nothing here is wired into the app. */
public class HomeDesigns {

    static Progress prog;
    static final int ACC = Design.PINK, ACC2 = Design.TEAL;

    public static void main(String[] a) throws Exception {
        String dir = a.length > 0 ? a[0] : "out/designs";
        new File(dir).mkdirs();
        int[][] sizes = {{720, 1280}, {1080, 1920}};
        String[] names = {"720x1280", "1080x1920"};
        for (int i = 0; i < sizes.length; i++) {
            seed();
            draw(1, dir + "/design1-hero-center-" + names[i] + ".png", sizes[i][0], sizes[i][1]);
            seed();
            draw(2, dir + "/design2-progress-path-" + names[i] + ".png", sizes[i][0], sizes[i][1]);
            seed();
            draw(3, dir + "/design3-season-" + names[i] + ".png", sizes[i][0], sizes[i][1]);
        }
        System.out.println("done");
    }

    /** A player part-way through: 11 levels cleared, world 2, a four-day challenge streak. */
    static void seed() {
        prog = new Progress();
        for (int i = 0; i < 11; i++) {
            prog.markCleared(i);
            prog.set(i, Progress.M_SHARDS);
            if (i % 2 == 0) prog.set(i, Progress.M_NODEATH);
            if (i % 3 != 0) prog.set(i, Progress.M_TIME);
            prog.shards[i] = 3;
            prog.best[i] = 14f + i * 0.7f;
        }
        prog.challengeStreak = 4;
        prog.lastChallengeDay = (int) Challenge.today();
        prog.lastLevel = 11;
        prog.skin = 0;
    }

    static void draw(int which, String path, int W, int H) throws Exception {
        BufferedImage img = new BufferedImage(W, H, BufferedImage.TYPE_INT_RGB);
        Graphics2D g2 = img.createGraphics();
        Gfx g = new DesktopGfx(g2);
        Design.screen(g, W, H, ACC);
        if (which == 1) one(g, W, H);
        else if (which == 2) two(g, W, H);
        else three(g, W, H);
        Design.mid(g, "قرين ٢٫٣", W * 0.5f, H * 0.962f, Design.tiny(W), Design.alpha(0xFFFFFFFF, 0.65f), false);
        g2.dispose();
        ImageIO.write(img, "png", new File(path));
        System.out.println("wrote " + path);
    }

    // ---------- shared pieces ----------

    static float fit(Gfx g, String s, float size, float maxw, boolean bold) {
        float w = g.textW(s, size, bold);
        return w <= maxw ? size : size * (maxw / w) * 0.97f;
    }

    static void label(Gfx g, String s, float x, float cy, float size, int col, boolean bold, float maxw) {
        Design.right(g, s, x, cy, fit(g, s, size, maxw, bold), col, bold);
    }

    /** The one yellow primary button, always the same shape. */
    static void yellow(Gfx g, float W, float l, float t, float r, float b, String text) {
        float rad = (b - t) * 0.42f;
        g.roundRect(l, t + (b - t) * 0.12f, r, b + (b - t) * 0.12f, rad, Design.alpha(Design.SHADOW, 0.55f));
        g.roundRect(l, t, r, b, rad, Design.YEL);
        g.roundRectStroke(l, t, r, b, rad, Design.INK, Math.max(2.4f, (b - t) * 0.07f));
        Design.mid(g, text, (l + r) * 0.5f, (t + b) * 0.5f, Design.body(W), Design.INK, true);
    }

    static void heroCard(Gfx g, float W, float t, float b) {
        float m = W * 0.06f;
        Design.panel(g, m, t, W - m, b, W * 0.050f, ACC, 1f);
        int lvl = prog.nextLevel(), w = lvl / Levels.PER_WORLD;
        float bw = W * 0.24f, bh = (b - t) * 0.40f;
        float bl = m + W * 0.045f, bt = (t + b) * 0.5f - bh * 0.5f;
        float x = W - m - W * 0.050f;
        float maxw = x - (bl + bw) - W * 0.03f;
        label(g, "تابع من حيث توقفت", x, t + (b - t) * 0.26f, Design.small(W), Design.TXT2, false, maxw);
        label(g, "المرحلة " + Design.ar(lvl + 1) + Design.sep() + Levels.WORLD_NAMES[w], x, t + (b - t) * 0.56f,
                Design.h2(W), Design.TXT, true, maxw);
        label(g, "المستوى التالي", x, t + (b - t) * 0.82f, Design.small(W), Design.TXT2, false, maxw);
        yellow(g, W, bl, bt, bl + bw, bt + bh, "تابع");
    }

    static void modeRow(Gfx g, float W, float t, float b) {
        float m = W * 0.06f, gap = W * 0.028f;
        float cw = (W - 2 * m - 2 * gap) / 3f;
        for (int i = 0; i < 3; i++) {
            float l = W - m - cw - i * (cw + gap);
            boolean on = prog.mode == i;
            float rad = (b - t) * 0.5f;
            g.roundRect(l, t + (b - t) * 0.10f, l + cw, b + (b - t) * 0.10f, rad, Design.alpha(Design.SHADOW, 0.45f));
            g.roundRect(l, t, l + cw, b, rad, on ? Design.YEL : Design.CREAM);
            g.roundRectStroke(l, t, l + cw, b, rad, Design.INK, Math.max(2f, (b - t) * 0.06f));
            Design.mid(g, Modes.name(i), l + cw * 0.5f, (t + b) * 0.5f, Design.small(W) * 0.98f, Design.INK, true);
        }
    }

    static void tile(Gfx g, float W, float l, float t, float r, float b, String title, String sub, int ic) {
        Design.panel(g, l, t, r, b, W * 0.042f, ACC, 1f);
        float h = b - t, icx = l + h * 0.52f, icy = (t + b) * 0.5f;
        g.circle(icx, icy, h * 0.30f, Design.alpha(Design.MG, 0.16f));
        icon(g, ic, icx, icy, h * 0.22f);
        float x = r - W * 0.035f;
        float maxw = x - (icx + h * 0.34f);
        label(g, title, x, icy - h * 0.15f, Design.body(W), Design.TXT, true, maxw);
        label(g, sub, x, icy + h * 0.20f, Design.tiny(W), Design.TXT2, false, maxw);
    }

    static void icon(Gfx g, int which, float cx, float cy, float s) {
        if (which == 0) Design.mapIcon(g, cx, cy, s, Design.TEAL);
        else if (which == 1) Design.trophyIcon(g, cx, cy, s, Design.PINK);
        else if (which == 2) Design.gearIcon(g, cx, cy, s, Design.VIOLET);
        else Design.helpIcon(g, cx, cy, s, Design.GOLD);
    }

    static void statsBar(Gfx g, float W, float H) {
        float sy = H * 0.878f, sh = H * 0.062f, sr = W * 0.050f;
        g.roundRect(W * 0.06f, sy + sh * 0.10f, W * 0.94f, sy + sh + sh * 0.10f, sr, Design.alpha(Design.SHADOW, 0.45f));
        g.roundRect(W * 0.06f, sy, W * 0.94f, sy + sh, sr, Design.CREAM);
        g.roundRectStroke(W * 0.06f, sy, W * 0.94f, sy + sh, sr, Design.INK, 2.2f);
        float cy = sy + sh * 0.5f, cw = (W * 0.94f - W * 0.06f) / 4f, c0 = W * 0.06f + cw * 0.5f;
        float ir = Math.min(W * 0.022f, sh * 0.19f);
        float isz = Math.min(Design.small(W) * 0.86f, sh * 0.34f);
        float iy = cy + Math.min(W * 0.048f, sh * 0.29f);
        int w = prog.nextLevel() / Levels.PER_WORLD;
        Design.star(g, c0, cy, ir, Design.GOLD);
        Design.mid(g, Design.ar(prog.stars()), c0, iy, isz, Design.TXT2, false);
        Design.diamond(g, c0 + cw, cy, ir * 0.92f, 0xFF5FA8C8);
        Design.ratio(g, Design.ar(prog.clearedCount()), Design.ar(Levels.ALL.length), c0 + cw, iy, isz, Design.TXT2, false);
        Design.flameIcon(g, c0 + cw * 2f, cy, ir * 1.1f, Design.MG);
        Design.mid(g, Design.ar(prog.challengeStreak), c0 + cw * 2f, iy, isz, Design.TXT2, false);
        Design.trophyIcon(g, c0 + cw * 3f, cy, ir * 1.1f, Design.GOLD);
        Design.mid(g, Design.ar(prog.starsInWorld(w)), c0 + cw * 3f, iy, isz, Design.TXT2, false);
    }

    // ---------- 1) the hero in the middle ----------

    static void one(Gfx g, float W, float H) {
        float axis = W * 0.5f;
        float uw = Math.min(W, H * 0.47f);
        // a small wordmark, so the twins own the screen instead of the logo
        float lr = W * 0.022f, ly = H * 0.055f;
        Design.orb(g, axis + lr * 2.2f, ly, lr, ACC, -1);
        Design.orb(g, axis - lr * 2.2f, ly, lr, ACC2, -1);
        Design.mid(g, "قرين", axis, H * 0.100f, Design.titleSize(uw) * 0.74f, Design.ONBG, true);
        Design.mid(g, "إصبع واحد يحرّك شخصيتين", axis, H * 0.136f, Design.body(uw) * 0.92f, Design.alpha(Design.ONBG, 0.85f), false);

        heroCard(g, W, H * 0.160f, H * 0.272f);

        // the twins, as characters, with the link between them
        float cy = H * 0.455f, r = W * 0.150f;
        g.circle(axis - W * 0.195f, cy + r * 1.05f, r * 0.95f, Design.alpha(Design.SHADOW, 0.35f));
        g.circle(axis + W * 0.195f, cy + r * 1.05f, r * 0.95f, Design.alpha(Design.SHADOW, 0.35f));
        for (int i = 0; i < 9; i++) {
            float x1 = axis - W * 0.045f + i * W * 0.011f;
            g.line(x1, cy, x1 + W * 0.006f, cy, Design.alpha(Design.ONBG, 0.45f), Math.max(2f, W * 0.004f));
        }
        Design.orb(g, axis - W * 0.195f, cy, r, ACC, prog.skin);
        Design.orb(g, axis + W * 0.195f, cy, r, ACC2, prog.skin);
        Design.mid(g, "حرّك واحد، يتحرك الاتنين", axis, H * 0.575f, Design.small(W) * 1.15f, Design.alpha(Design.ONBG, 0.9f), false);

        modeRow(g, W, H * 0.605f, H * 0.648f);

        float m = W * 0.06f, gap = W * 0.030f;
        float cw = (W - 2 * m - gap) / 2f;
        float t1 = H * 0.672f, b1 = H * 0.756f, t2 = H * 0.766f, b2 = H * 0.850f;
        tile(g, W, W - m - cw, t1, W - m, b1, "الخريطة", "ستة عوالم" + Design.sep() + Design.ar(Levels.ALL.length) + " مرحلة", 0);
        tile(g, W, m, t1, m + cw, b1, "التحديات", "يومية وأسبوعية", 1);
        tile(g, W, W - m - cw, t2, W - m, b2, "الإعدادات", "صوت وألوان", 2);
        tile(g, W, m, t2, m + cw, b2, "كيف تلعب", "القواعد بسرعة", 3);
        statsBar(g, W, H);
    }

    // ---------- 2) the progress path ----------

    static void two(Gfx g, float W, float H) {
        float axis = W * 0.5f;
        float uw = Math.min(W, H * 0.47f);
        float lr = W * 0.020f, ly = H * 0.045f;
        Design.orb(g, axis + lr * 2.2f, ly, lr, ACC, -1);
        Design.orb(g, axis - lr * 2.2f, ly, lr, ACC2, -1);
        Design.mid(g, "قرين", axis, H * 0.084f, Design.titleSize(uw) * 0.56f, Design.ONBG, true);

        int here = prog.nextLevel(), w = here / Levels.PER_WORLD;
        Design.mid(g, Levels.WORLD_NAMES[w] + Design.sep() + Design.ar(here + 1) + " من " + Design.ar(Levels.ALL.length),
                axis, H * 0.112f, Design.small(W) * 1.10f, Design.alpha(Design.ONBG, 0.85f), false);

        // the path: two cleared floors below, the current one, three ahead
        float top = H * 0.165f, bot = H * 0.600f;
        int n = 6;
        float rr = W * 0.042f;
        float[] xs = {W * 0.325f, W * 0.675f};
        float[] ys = new float[n];
        for (int i = 0; i < n; i++) ys[i] = bot - i * (bot - top) / (n - 1);
        // dashes between the nodes
        for (int i = 0; i < n - 1; i++) {
            float x1 = xs[i % 2], x2 = xs[(i + 1) % 2], y1 = ys[i], y2 = ys[i + 1];
            for (int k = 1; k < 7; k++) {
                float t0 = k / 7f, t1 = t0 + 0.05f;
                g.line(x1 + (x2 - x1) * t0, y1 + (y2 - y1) * t0, x1 + (x2 - x1) * t1, y1 + (y2 - y1) * t1,
                        Design.alpha(Design.ONBG, 0.40f), Math.max(2f, W * 0.006f));
            }
        }
        // the six nodes: levels here-2 .. here+3
        for (int i = 0; i < n; i++) {
            int lvl = here - 2 + i;
            if (lvl < 0 || lvl >= Levels.ALL.length) continue;
            float x = xs[i % 2], y = ys[i];
            boolean cur = lvl == here, done = prog.isCleared(lvl), open = prog.isUnlocked(lvl);
            if (cur) g.circle(x, y, rr * 1.26f, Design.alpha(Design.GOLD, 0.30f));
            g.circle(x, y + rr * 0.10f, rr, Design.alpha(Design.SHADOW, 0.50f));
            g.circle(x, y, rr, done ? Design.TEAL : (open ? Design.CREAM : Design.CREAM2));
            g.arc(x, y, rr - Math.max(1.6f, rr * 0.09f), 0f, 360f, Design.INK, Math.max(2.4f, rr * 0.12f));
            if (cur) g.arc(x, y, rr * 1.18f, 0f, 360f, Design.GOLD, Math.max(2.4f, rr * 0.12f));
            if (!open) Design.lock(g, x, y, rr * 0.50f, Design.alpha(Design.INK, 0.45f));
            else if (done) Design.star(g, x, y, rr * 0.54f, Design.CREAM);
            else Design.mid(g, Design.ar(lvl + 1), x, y, rr * 0.66f, Design.INK, true);
        }
        // the continue button sits on the current node, in the free column beside it
        float y0 = ys[2];
        Design.mid(g, "أنت هنا", xs[0], y0 - rr * 1.95f, Design.small(W), Design.GOLD, true);
        yellow(g, W, W * 0.52f, y0 - H * 0.028f, W * 0.90f, y0 + H * 0.028f, "تابع");

        // what is left in this world
        Design.mid(g, Design.ar(prog.starsInWorld(w)) + " من " + Design.ar(Levels.PER_WORLD * 3) + " نجمة في هذا العالم",
                axis, H * 0.640f, Design.small(W) * 1.05f, Design.alpha(Design.ONBG, 0.85f), false);

        // the four doors, as a row of round buttons
        float gap = W * 0.030f, m = W * 0.06f;
        float cw = (W - 2 * m - 3 * gap) / 4f;
        float t = H * 0.660f, b = H * 0.745f;
        String[] names = {"الخريطة", "التحديات", "الإعدادات", "كيف تلعب"};
        for (int i = 0; i < 4; i++) {
            float l = W - m - cw - i * (cw + gap);
            Design.panel(g, l, t, l + cw, b, W * 0.040f, ACC, 1f);
            icon(g, i, l + cw * 0.5f, t + (b - t) * 0.38f, (b - t) * 0.24f);
            Design.mid(g, names[i], l + cw * 0.5f, t + (b - t) * 0.76f, fit(g, names[i], Design.tiny(W), cw * 0.86f, false), Design.TXT, true);
        }

        modeRow(g, W, H * 0.762f, H * 0.805f);
        statsBar(g, W, H);
    }

    // ---------- 3) the season ----------

    static void three(Gfx g, float W, float H) {
        float axis = W * 0.5f;
        float uw = Math.min(W, H * 0.47f);
        float lr = W * 0.020f, ly = H * 0.045f;
        Design.orb(g, axis + lr * 2.2f, ly, lr, ACC, -1);
        Design.orb(g, axis - lr * 2.2f, ly, lr, ACC2, -1);
        Design.mid(g, "قرين", axis, H * 0.086f, Design.titleSize(uw) * 0.58f, Design.ONBG, true);

        Challenge.C c = new Challenge.C();
        c.level = 13; c.twist = Challenge.TW_FAST; c.goal = Challenge.GO_TIME; c.t = 18f;
        c.note = Challenge.TW_NOTE[c.twist];

        // the challenge card: the biggest thing on the screen
        float m = W * 0.06f;
        float t = H * 0.125f, b = H * 0.345f;
        Design.panel(g, m, t, W - m, b, W * 0.055f, ACC, 1f);
        float icx = W - m - W * 0.115f, icy = t + (b - t) * 0.34f;
        g.circle(icx, icy, W * 0.058f, Design.alpha(Design.MG, 0.18f));
        Design.flameIcon(g, icx, icy, W * 0.040f, Design.MG);
        float x = icx - W * 0.080f;
        float maxw = x - (m + W * 0.045f);
        label(g, "تحدي اليوم", x, t + (b - t) * 0.24f, Design.h2(W), Design.TXT, true, maxw);
        label(g, c.note + Design.sep() + "المرحلة " + Design.ar(c.level + 1), x, t + (b - t) * 0.44f,
                Design.small(W), Design.TXT2, false, maxw);
        label(g, Challenge.goalText(c), x, t + (b - t) * 0.62f, Design.small(W), Design.TXT, false, maxw);
        // the streak strip inside the card
        float sr = W * 0.030f, sy = t + (b - t) * 0.82f;
        for (int i = 0; i < 7; i++) {
            float cx = W - m - W * 0.045f - sr - i * sr * 2.5f;
            boolean on = i < prog.challengeStreak;
            g.circle(cx, sy, sr, on ? Design.YEL : Design.CREAM2);
            g.arc(cx, sy, sr - 1.2f, 0f, 360f, Design.alpha(Design.INK, 0.55f), 1.6f);
            if (on) Design.check(g, cx, sy, sr * 0.62f, Design.INK, 1.8f);
        }

        // the clock: how long this challenge is still open
        float chipH = W * 0.058f, chipL = m + W * 0.038f, chipT = t + (b - t) * 0.09f;
        float chipR = chipL + W * 0.255f;
        g.roundRect(chipL, chipT, chipR, chipT + chipH, chipH * 0.5f, Design.CREAM2);
        g.roundRectStroke(chipL, chipT, chipR, chipT + chipH, chipH * 0.5f, Design.alpha(Design.INK, 0.55f), 1.8f);
        Design.clockIcon(g, chipL + chipH * 0.62f, chipT + chipH * 0.5f, chipH * 0.26f, Design.TXT2, 1.8f);
        Design.mid(g, "ينتهي بعد ١٣:٤٢", (chipL + chipR) * 0.5f + chipH * 0.22f, chipT + chipH * 0.5f,
                fit(g, "ينتهي بعد ١٣:٤٢", Design.tiny(W), (chipR - chipL) - chipH * 1.3f, false), Design.TXT2, false);

        // the weekly reward
        float t2 = H * 0.365f, b2 = H * 0.560f;
        Design.panel(g, m, t2, W - m, b2, W * 0.055f, ACC2, 1f);
        label(g, "مكافأة الأسبوع", W - m - W * 0.045f, t2 + (b2 - t2) * 0.22f, Design.h2(W), Design.TXT, true, W * 0.55f);
        label(g, "أكمل " + Design.ar(3) + " تحديات متتالية", W - m - W * 0.045f, t2 + (b2 - t2) * 0.44f,
                Design.small(W), Design.TXT2, false, W * 0.55f);
        label(g, Design.ar(prog.challengeStreak) + " من " + Design.ar(7) + " أيام", W - m - W * 0.045f,
                t2 + (b2 - t2) * 0.64f, Design.body(W), Design.TXT, true, W * 0.55f);
        // the ring on the left of the card
        float rcx = m + W * 0.135f, rcy = (t2 + b2) * 0.5f, rrad = W * 0.070f;
        Design.ring(g, rcx, rcy, rrad, prog.challengeStreak / 7f, Design.GOLD, W * 0.020f, Design.CREAM2);
        Design.diamond(g, rcx, rcy, rrad * 0.52f, 0xFF5FA8C8);

        // continue: the one yellow action
        yellow(g, W, m, H * 0.590f, W - m, H * 0.660f, "تابع من حيث توقفت");

        // the four doors, small
        float gap = W * 0.030f;
        float cw = (W - 2 * m - 3 * gap) / 4f;
        float t3 = H * 0.690f, b3 = H * 0.772f;
        String[] names = {"الخريطة", "التحديات", "الإعدادات", "كيف تلعب"};
        for (int i = 0; i < 4; i++) {
            float l = W - m - cw - i * (cw + gap);
            Design.panel(g, l, t3, l + cw, b3, W * 0.040f, ACC, 1f);
            icon(g, i, l + cw * 0.5f, t3 + (b3 - t3) * 0.38f, (b3 - t3) * 0.24f);
            Design.mid(g, names[i], l + cw * 0.5f, t3 + (b3 - t3) * 0.76f, fit(g, names[i], Design.tiny(W), cw * 0.86f, false), Design.TXT, true);
        }
        modeRow(g, W, H * 0.790f, H * 0.833f);
        statsBar(g, W, H);
    }
}
