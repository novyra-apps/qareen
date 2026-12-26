package app.novyra.tawam;

/** Draws every screen from the app state and the layout rects. The Android view and the desktop
 *  preview both call this one method, so what is checked off-device is what ships. */
final class Renderer {

    private Renderer() { }

    static void draw(Gfx g, App app) {
        float W = app.lay.W, H = app.lay.H;
        Ui ui = app.ui;
        int a = app.accentA(), b = app.accentB();

        if (ui.screen == Ui.PLAY) {
            Field.draw(g, app, W, H);
            hud(g, app, W, H);
        } else {
            if (!app.bgCached) Design.screenStatic(g, W, H, a, b, climb(app));
            if (ui.screen == Ui.HOME) home(g, app, W, H);
            else if (ui.screen == Ui.MAP) map(g, app, W, H);
            else if (ui.screen == Ui.CHAL) challenges(g, app, W, H);
            else if (ui.screen == Ui.SET) settings(g, app, W, H);
            else if (ui.screen == Ui.HELP) help(g, app, W, H);
            else if (ui.screen == Ui.SKIN) skins(g, app, W, H);
        }

        if (ui.screen == Ui.PLAY && ui.overlay == Ui.OV_NONE && app.retryShown) retryPill(g, app, W, H);
        if (ui.screen == Ui.PLAY && ui.overlay == Ui.OV_NONE && app.tipT > 0f && app.tip != null) tip(g, app, W, H);

        // a card slides up into place instead of appearing on a hard cut
        if (ui.overlay != Ui.OV_NONE) {
            g.save();
            g.translate(0f, (1f - app.sheetIn()) * H * 0.030f);
            if (ui.overlay == Ui.OV_INFO) Sheets.info(g, app, W, H);
            else if (ui.overlay == Ui.OV_PAUSE) Sheets.pause(g, app, W, H);
            else if (ui.overlay == Ui.OV_CLEAR) Sheets.clear(g, app, W, H);
            else if (ui.overlay == Ui.OV_WORLD) Sheets.world(g, app, W, H);
            else if (ui.overlay == Ui.OV_END) Sheets.end(g, app, W, H);
            else if (ui.overlay == Ui.OV_RESET) Sheets.reset(g, app, W, H);
            g.restore();
        }

        if (app.rippleT > 0f) ripple(g, app, W);

        if (app.toastT > 0f && app.toast != null) toast(g, app, W, H);

        // the veil: a change of level or screen lifts from white instead of cutting
        if (app.veil > 0.004f) {
            g.rect(0f, 0f, W, H, Design.alpha(0xFFFFFFFF, Math.min(1f, app.veil) * 0.94f));
        }
    }

    /** The ring that spreads from the finger on every tap. */
    private static void ripple(Gfx g, App app, float W) {
        float k = 1f - app.rippleT / 0.30f;
        if (k < 0f) k = 0f;
        float fade = 1f - k;
        float rad = W * (0.015f + 0.085f * k);
        g.arc(app.rippleX, app.rippleY, rad, 0f, 360f, Design.alpha(app.accentA(), fade * 0.45f),
                Math.max(1.6f, W * 0.0045f * fade));
        g.circle(app.rippleX, app.rippleY, W * 0.010f * fade, Design.alpha(0xFFFFFFFF, fade * 0.55f));
    }

    /** The single line a new mechanic gets the first time it shows up. */
    private static void tip(Gfx g, App app, float W, float H) {
        float k = Math.min(1f, app.tipT / 0.5f);
        float size = Design.small(W) * 1.06f;
        float w = Math.min(W * 0.90f, g.textW(app.tip, size, true) + W * 0.13f);
        float h = H * 0.052f, y = H * 0.585f;
        g.roundRect(W * 0.5f - w * 0.5f, y, W * 0.5f + w * 0.5f, y + h, h * 0.5f,
                Design.alpha(0xFFFFFFFF, k * 0.94f));
        g.roundRectStroke(W * 0.5f - w * 0.5f, y, W * 0.5f + w * 0.5f, y + h, h * 0.5f,
                Design.alpha(app.accentA(), k * 0.55f), 1.6f);
        Design.mid(g, app.tip, W * 0.5f, y + h * 0.5f, size, Design.alpha(Design.TXT, k), true);
    }

    /** The one-tap retry: a small pill in the field, so a death never costs a screen. */
    private static void retryPill(Gfx g, App app, float W, float H) {
        float[] r = app.lay.at(Hot.RETRY_NOW);
        if (r == null) return;
        float k = Math.min(1f, app.retryT / 0.14f);
        int acc = app.accentA();
        boolean pressed = app.pressed == Hot.RETRY_NOW && app.pressedT > 0f;
        float h = r[3] - r[1];
        Design.panel(g, r[0], r[1], r[2], r[3], h * 0.5f, acc, k * (pressed ? 1.22f : 1f));

        float cy = (r[1] + r[3]) * 0.5f;
        float ir = h * 0.235f;
        float ix = r[2] - W * 0.115f;
        float lw = Math.max(1.8f, ir * 0.30f);
        // a ring with a gap at the top right and an arrow head on the gap's lower edge
        g.arc(ix, cy, ir, 300f, 280f, Design.alpha(acc, k), lw);
        float ax = ix + (float) Math.cos(Math.toRadians(300f)) * ir;
        float ay = cy + (float) Math.sin(Math.toRadians(300f)) * ir;
        g.poly(new float[]{ax - ir * 0.42f, ay - ir * 0.10f, ax + ir * 0.42f, ay - ir * 0.10f, ax, ay + ir * 0.60f},
                Design.alpha(acc, k));

        Design.right(g, "إعادة", ix - ir * 1.9f, cy, Design.body(W) * 0.98f, Design.alpha(Design.TXT, k), true);
    }

    /** How full the climb rail is on a menu screen: -1 leaves it out (the map draws its own). */
    static float climb(App app) {
        if (app.ui.screen == Ui.HOME) return app.prog.clearedCount() / (float) Levels.ALL.length;
        if (app.ui.screen == Ui.MAP) return -1f;
        return 0.5f;
    }

    /** The part of the frame that never changes for this screen, size, theme and progress. The phone
     *  renders it once into a bitmap and blits it; the desktop preview draws it every frame. */
    static void background(Gfx g, App app) {
        float W = app.lay.W, H = app.lay.H;
        if (app.ui.screen == Ui.PLAY) Field.staticBack(g, app, W, H);
        else Design.screenStatic(g, W, H, app.accentA(), app.accentB(), climb(app));
    }

    /** Everything the cached background depends on. A change here means the layer must be redrawn. */
    static long bgKey(App app) {
        long k = app.lay.W * 31L + app.lay.H;
        k = k * 131L + app.ui.screen;
        k = k * 131L + app.ui.world;
        k = k * 131L + app.prog.theme;
        k = k * 131L + app.prog.clearedCount();
        k = k * 131L + (app.ui.screen == Ui.HOME ? app.prog.stars() : 0);
        return k;
    }

    // ---------------- shared pieces ----------------

    static void header(Gfx g, App app, float W, float H, String title, String sub) {
        float[] back = app.lay.at(Hot.BACK);
        if (back != null) {
            float cx = (back[0] + back[2]) * 0.5f, cy = (back[1] + back[3]) * 0.5f, rad = (back[2] - back[0]) * 0.5f;
            g.circle(cx, cy, rad, Design.alpha(Design.TXT, 0.07f));
            g.arc(cx, cy, rad - 1f, 0, 360, Design.alpha(Design.TXT, 0.13f), 1.5f);
            Design.backIcon(g, cx, cy, rad * 1.05f, Design.TXT, Math.max(2f, rad * 0.14f));
        }
        Design.mid(g, title, W * 0.5f, H * 0.070f, Design.h1(W), Design.TXT, true);
        if (sub != null) Design.mid(g, sub, W * 0.5f, H * 0.108f, Design.small(W), Design.TXT2, false);
    }

    static void pill(Gfx g, float[] r, String label, int style, int accent, boolean pressed, float W) {
        if (r == null) return;
        float rad = (r[3] - r[1]) * 0.5f;
        float size = Math.min((r[3] - r[1]) * 0.36f, W * 0.042f);
        if (style == 0) {
            int fill = pressed ? Design.dark(accent, 0.22f) : accent;
            g.radial((r[0] + r[2]) * 0.5f, (r[1] + r[3]) * 0.5f, (r[2] - r[0]) * 0.7f, Design.alpha(accent, 0.22f));
            g.roundRect(r[0], r[1], r[2], r[3], rad, fill);
            Design.mid(g, label, (r[0] + r[2]) * 0.5f, (r[1] + r[3]) * 0.5f, size, 0xFFFFFFFF, true);
        } else if (style == 1) {
            g.roundRect(r[0], r[1], r[2], r[3], rad, pressed ? Design.SURF3 : Design.SURF);
            g.roundRectStroke(r[0], r[1], r[2], r[3], rad, pressed ? Design.LINE2 : Design.LINE, 1.5f);
            Design.mid(g, label, (r[0] + r[2]) * 0.5f, (r[1] + r[3]) * 0.5f, size, Design.TXT, true);
        } else if (style == 3) {
            g.roundRect(r[0], r[1], r[2], r[3], rad, Design.alpha(Design.RED, pressed ? 0.18f : 0.10f));
            g.roundRectStroke(r[0], r[1], r[2], r[3], rad, Design.alpha(Design.RED, 0.8f), 1.5f);
            Design.mid(g, label, (r[0] + r[2]) * 0.5f, (r[1] + r[3]) * 0.5f, size, Design.RED, true);
        } else {
            Design.mid(g, label, (r[0] + r[2]) * 0.5f, (r[1] + r[3]) * 0.5f, size, Design.TXT2, false);
        }
    }

    static void toggle(Gfx g, float[] r, boolean on, int accent) {
        if (r == null) return;
        float rad = (r[3] - r[1]) * 0.5f;
        g.roundRect(r[0], r[1], r[2], r[3], rad, on ? Design.alpha(accent, 0.28f) : Design.SURF);
        g.roundRectStroke(r[0], r[1], r[2], r[3], rad, on ? Design.alpha(accent, 0.9f) : Design.LINE, 1.5f);
        float kx = on ? r[2] - rad : r[0] + rad;
        g.circle(kx, (r[1] + r[3]) * 0.5f, rad * 0.74f, on ? accent : 0xFF5D6C88);
    }

    static void stars(Gfx g, float cx, float cy, float rad, float gap, int earned, int total, int color) {
        float start = cx - (total - 1) * gap * 0.5f;
        for (int i = 0; i < total; i++) {
            float x = start + i * gap;
            if (i < earned) Design.star(g, x, cy, rad, color);
            else {
                Design.star(g, x, cy, rad, 0xFFDDE4EA);
                g.polyStroke(starPts(x, cy, rad), 0xFFB6C0C9, 1.5f);
            }
        }
    }

    static float[] starPts(float cx, float cy, float rad) { return Design.starPts(cx, cy, rad); }

    // ---------------- home ----------------

    private static void home(Gfx g, App app, float W, float H) {
        int a = app.accentA(), b = app.accentB();
        float axis = W * 0.5f;

        // logo: two mirrored dots over the title
        float ly = H * 0.072f, lr = W * 0.030f;
        for (int i = 0; i < 5; i++) {
            float al = 0.10f + i * 0.05f;
            g.line(axis - lr * 2.4f, ly, axis + lr * 2.4f, ly, Design.alpha(0xFFFFFFFF, al * 0.5f), 1.5f);
        }
        Design.orb(g, axis - lr * 2.4f, ly, lr, a);
        Design.orb(g, axis + lr * 2.4f, ly, lr, b);

        Design.mid(g, "توأم", axis, H * 0.135f, Design.titleSize(W), Design.TXT, true);
        Design.mid(g, "إصبع واحد يحرّك شخصيتين", axis, H * 0.176f, Design.body(W), Design.TXT2, false);

        // continue card
        float[] hero = app.lay.at(Hot.HERO);
        if (hero != null) {
            boolean pressed = app.pressed == Hot.HERO && app.pressedT > 0;
            Design.panel(g, hero[0], hero[1], hero[2], hero[3], W * 0.045f, a, pressed ? 1.30f : 1f);

            int lvl = app.prog.nextLevel();
            int w = lvl / Levels.PER_WORLD;
            float pad = W * 0.055f;
            float x = hero[2] - pad;
            Design.right(g, "تابع من حيث توقفت", x, hero[1] + (hero[3] - hero[1]) * 0.30f, Design.small(W), Design.TXT2, false);
            Design.right(g, "المرحلة " + Design.ar(lvl + 1) + Design.sep() + Levels.WORLD_NAMES[w], x,
                    hero[1] + (hero[3] - hero[1]) * 0.56f, Design.h2(W), Design.TXT, true);
            int st = app.prog.starsOf(lvl);
            stars(g, x - W * 0.105f, hero[1] + (hero[3] - hero[1]) * 0.78f, W * 0.019f, W * 0.042f, st, 3, Design.GOLD);
            Design.right(g, app.prog.clearedCount() == 0 ? "ابدأ الآن" : "المستوى التالي", x - W * 0.175f,
                    hero[1] + (hero[3] - hero[1]) * 0.78f, Design.small(W), Design.TXT2, false);

            // progress ring on the left
            float rc = hero[0] + W * 0.115f, rcy = (hero[1] + hero[3]) * 0.5f, rr = W * 0.062f;
            Design.ring(g, rc, rcy, rr, app.prog.worldCleared(w) / (float) Levels.PER_WORLD, a, W * 0.013f, 0xFFDDE4EA);
            Design.ratio(g, Design.ar(app.prog.worldCleared(w)), Design.ar(Levels.PER_WORLD),
                    rc, rcy - W * 0.004f, Design.small(W), Design.TXT, true);
            Design.playIcon(g, rc + W * 0.108f, rcy, W * 0.026f, a);
        }

        tile(g, app, Hot.TILE_MAP, "الخريطة", "٥ عوالم" + Design.sep() + "٥٠ مرحلة", 0);
        tile(g, app, Hot.TILE_CHAL, "التحديات", "يومية وأسبوعية", 1);
        tile(g, app, Hot.TILE_SET, "الإعدادات", "صوت وألوان", 2);
        tile(g, app, Hot.TILE_HELP, "كيف تلعب", "القواعد بسرعة", 3);

        float[] dl = app.lay.at(Hot.DAILY);
        if (dl != null) {
            Challenge.C c = app.daily()[0];
            boolean done = app.prog.challengeDone(c.key);
            g.roundRect(dl[0], dl[1], dl[2], dl[3], (dl[3] - dl[1]) * 0.30f, Design.alpha(Design.MG, 0.10f));
            g.roundRectStroke(dl[0], dl[1], dl[2], dl[3], (dl[3] - dl[1]) * 0.30f, Design.alpha(Design.MG, 0.35f), 1.2f);
            float icx = dl[0] + (dl[3] - dl[1]) * 0.52f, icy = (dl[1] + dl[3]) * 0.5f;
            g.circle(icx, icy, (dl[3] - dl[1]) * 0.34f, Design.alpha(Design.MG, 0.20f));
            if (done) Design.check(g, icx, icy, (dl[3] - dl[1]) * 0.30f, Design.GREEN, 2f);
            else Design.flameIcon(g, icx, icy, (dl[3] - dl[1]) * 0.34f, Design.MG);
            Design.right(g, "تحدي اليوم", dl[2] - W * 0.045f, icy - (dl[3] - dl[1]) * 0.16f, Design.body(W), Design.TXT, true);
            Design.right(g, c.note + Design.sep() + "المرحلة " + Design.ar(c.level + 1) + Design.sep() + Challenge.goalText(c),
                    dl[2] - W * 0.045f, icy + (dl[3] - dl[1]) * 0.20f, Design.tiny(W) * 1.05f, Design.TXT2, false);
        }

        // stats bar
        float sy = H * 0.735f, sh = H * 0.072f;
        g.roundRect(W * 0.06f, sy, W * 0.94f, sy + sh, sh * 0.5f, Design.alpha(Design.TXT, 0.07f));
        g.roundRectStroke(W * 0.06f, sy, W * 0.94f, sy + sh, sh * 0.5f, Design.alpha(Design.TXT, 0.07f), 1.2f);
        float cy = sy + sh * 0.5f;
        Design.star(g, W * 0.175f, cy, W * 0.022f, Design.GOLD);
        Design.mid(g, Design.ar(app.prog.stars()), W * 0.175f, cy + W * 0.042f, Design.tiny(W), Design.TXT2, false);
        Design.diamond(g, W * 0.40f, cy, W * 0.020f, 0xFF5FA8C8);
        Design.ratio(g, Design.ar(app.prog.clearedCount()), Design.ar(Levels.ALL.length), W * 0.40f, cy + W * 0.042f, Design.tiny(W), Design.TXT2, false);
        Design.flameIcon(g, W * 0.625f, cy, W * 0.024f, Design.MG);
        Design.mid(g, Design.ar(app.prog.challengeStreak), W * 0.625f, cy + W * 0.042f, Design.tiny(W), Design.TXT2, false);
        Design.trophyIcon(g, W * 0.845f, cy, W * 0.024f, Design.GOLD);
        Design.mid(g, Design.ar(app.prog.starsInWorld(app.ui.world)), W * 0.845f, cy + W * 0.042f, Design.tiny(W), Design.TXT2, false);

        Design.mid(g, "توأم ١٫٥", axis, H * 0.955f, Design.tiny(W), Design.MUTED, false);
    }

    private static void tile(Gfx g, App app, int id, String title, String sub, int icon) {
        float[] r = app.lay.at(id);
        if (r == null) return;
        boolean pressed = app.pressed == id && app.pressedT > 0;
        float rad = (r[3] - r[1]) * 0.28f;
        Design.panel(g, r[0], r[1], r[2], r[3], rad, app.accentA(), pressed ? 1.30f : 1f);
        float h = r[3] - r[1];
        float icx = r[0] + h * 0.50f, icy = (r[1] + r[3]) * 0.5f, s = h * 0.30f;
        int acc = app.accentA();
        g.circle(icx, icy, h * 0.36f, Design.alpha(icon == 0 ? acc : (icon == 1 ? Design.MG : (icon == 2 ? Design.TXT2 : Design.GOLD)), 0.10f));
        if (icon == 0) Design.mapIcon(g, icx, icy, s, acc);
        else if (icon == 1) Design.trophyIcon(g, icx, icy, s, Design.MG);
        else if (icon == 2) Design.gearIcon(g, icx, icy, s, Design.TXT2);
        else Design.helpIcon(g, icx, icy, s, Design.GOLD);
        float tx = r[2] - h * 0.16f;
        Design.right(g, title, tx, icy - h * 0.10f, Design.body(W_OF(r)) * 1.06f, Design.TXT, true);
        Design.right(g, sub, tx, icy + h * 0.17f, Design.tiny(W_OF(r)) * 1.05f, Design.TXT2, false);
    }

    private static float W_OF(float[] r) { return (r[2] - r[0]) / 0.40f; }

    // ---------------- map ----------------

    private static final float[] ticks = new float[Levels.PER_WORLD];

    private static void map(Gfx g, App app, float W, float H) {
        int a = app.accentA(), b = app.accentB();
        header(g, app, W, H, "الخريطة", null);

        for (int i = 0; i < 5; i++) {
            float[] r = app.lay.at(Hot.WORLD0 + i);
            if (r == null) continue;
            boolean act = app.ui.world == i, unl = app.prog.worldUnlocked(i);
            float rad = (r[3] - r[1]) * 0.5f;
            g.roundRect(r[0], r[1], r[2], r[3], rad, act ? a : Design.SURF);
            if (!act) g.roundRectStroke(r[0], r[1], r[2], r[3], rad, Design.LINE, 1.2f);
            if (!unl) {
                Design.lock(g, (r[0] + r[2]) * 0.5f, (r[1] + r[3]) * 0.5f, (r[3] - r[1]) * 0.46f, Design.MUTED);
            } else {
                Design.mid(g, Design.ar(i + 1), (r[0] + r[2]) * 0.5f, (r[1] + r[3]) * 0.5f, Design.body(W), act ? 0xFFFFFFFF : Design.TXT, true);
            }
        }

        int w = app.ui.world, n = Levels.PER_WORLD;
        Design.mid(g, Levels.WORLD_NAMES[w], W * 0.5f, H * 0.196f, Design.h2(W) * 1.15f, Design.TXT, true);
        Design.mid(g, Levels.WORLD_NOTES[w], W * 0.5f, H * 0.229f, Design.tiny(W) * 1.05f, Design.TXT2, false);

        float[] low = Lay.floorBox(W, H, 0), high = Lay.floorBox(W, H, n - 1);

        // the building's inner walls, converging upward
        g.line(W * 0.03f, low[3] + H * 0.075f, W * 0.21f, high[1] - H * 0.105f, Design.alpha(Design.GLASS, 0.11f), 2.2f);
        g.line(W * 0.97f, low[3] + H * 0.075f, W * 0.79f, high[1] - H * 0.105f, Design.alpha(Design.GLASS, 0.11f), 2.2f);

        // the world below and the world above, faint
        Design.farFloor(g, W * 0.09f, low[3] + H * 0.060f, W * 0.91f, 0.55f);
        Design.farFloor(g, W * 0.22f, high[1] - H * 0.055f, W * 0.78f, 0.55f);

        int here = app.prog.nextLevel();
        for (int i = n - 1; i >= 0; i--) {
            float[] r = Lay.floorBox(W, H, i);
            int lvl = w * n + i;
            boolean cleared = app.prog.isCleared(lvl), open = app.prog.isUnlocked(lvl), cur = lvl == here;
            float h = r[3] - r[1], cx = (r[0] + r[2]) * 0.5f;
            if (cur) g.radial(cx, r[1], (r[2] - r[0]) * 0.55f, Design.alpha(a, 0.20f));
            Design.slab(g, r[0], r[1], r[2], r[3], W * 0.030f);
            if (!open) g.roundRect(r[0], r[1], r[2], r[3], W * 0.017f, Design.alpha(0xFFEFF5F9, 0.42f));
            if (cur) g.line(r[0] + W * 0.02f, r[1] + 1.5f, r[2] - W * 0.02f, r[1] + 1.5f, Design.alpha(a, 0.95f), 3f);

            float numX = r[2] - h * 0.82f;
            Design.mid(g, Design.ar(lvl + 1), numX, (r[1] + r[3]) * 0.5f, Design.body(W) * 0.95f,
                    open ? Design.TXT : Design.TXT2, true);
            if (open) {
                stars(g, numX, r[3] + h * 0.52f, W * 0.0135f, W * 0.032f, app.prog.starsOf(lvl), 3, Design.GOLD);
                if (app.prog.hasCrown(lvl)) {
                    float cx2 = r[0] + h * 0.80f, cy2 = r[1] - h * 0.52f, cw = W * 0.016f, chh = W * 0.011f;
                    g.poly(new float[]{cx2 - cw, cy2 + chh, cx2 - cw, cy2 - chh * 0.30f, cx2 - cw * 0.42f, cy2 + chh * 0.22f,
                            cx2, cy2 - chh * 0.78f, cx2 + cw * 0.42f, cy2 + chh * 0.22f, cx2 + cw, cy2 - chh * 0.30f, cx2 + cw, cy2 + chh},
                            Design.GOLD);
                }
            } else {
                Design.lock(g, r[0] + h * 0.80f, (r[1] + r[3]) * 0.5f, h * 0.40f, Design.MUTED);
            }

            if (cur) {
                float or = h * 0.25f, oy = r[1] - or * 0.62f;
                Design.orb(g, cx - h * 0.60f, oy, or, a);
                Design.orb(g, cx + h * 0.60f, oy, or, b);
                Design.mid(g, "تابع", r[0] + W * 0.075f, r[1] - h * 0.46f, Design.tiny(W) * 1.1f, a, true);
            } else if (cleared) {
                Design.check(g, r[0] + h * 0.80f, (r[1] + r[3]) * 0.5f, h * 0.40f, Design.alpha(a, 0.85f), 2.6f);
            }
        }

        // the rail: one tick per floor, the dot where the player stands
        for (int i = 0; i < n; i++) ticks[i] = Lay.floorBox(W, H, i)[1];
        int idx = here - w * n;
        float frac = idx <= 0 ? 0f : Math.min(1f, idx / (float) n);
        Design.climbRail(g, W * 0.958f, high[1] - H * 0.028f, low[3] + H * 0.028f, frac, a, b, ticks);

        Design.mid(g, "نجوم العالم " + Design.ar(app.prog.starsInWorld(w)) + " من " + Design.ar(n * 3),
                W * 0.5f, H * 0.940f, Design.small(W), Design.TXT2, false);
    }

    // ---------------- challenges ----------------

    private static void challenges(Gfx g, App app, float W, float H) {
        header(g, app, W, H, "التحديات", "تتجدد كل يوم" + Design.sep() + "نفس المراحل بلمسة مختلفة");
        Challenge.C[] d = app.daily();
        Challenge.C wk = app.weekly();
        for (int i = 0; i < 4; i++) {
            float[] r = app.lay.at(Hot.CHAL0 + i);
            if (r == null) continue;
            Challenge.C c = i == 3 ? wk : d[i];
            boolean done = app.prog.challengeDone(c.key);
            boolean pressed = app.pressed == Hot.CHAL0 + i && app.pressedT > 0;
            float rad = W * 0.038f;
            int acc = i == 3 ? Design.GOLD : app.accentA();
            Design.panel(g, r[0], r[1], r[2], r[3], rad, acc, pressed ? 1.30f : 1f);
            if (done) g.roundRectStroke(r[0], r[1], r[2], r[3], rad, Design.alpha(Design.GREEN, 0.55f), 1.6f);

            float x = r[2] - W * 0.045f;
            Design.right(g, c.title, x, r[1] + (r[3] - r[1]) * 0.26f, Design.h2(W) * 0.92f, Design.TXT, true);
            Design.right(g, "المرحلة " + Design.ar(c.level + 1) + Design.sep() + Levels.WORLD_NAMES[c.level / Levels.PER_WORLD]
                    + Design.sep() + c.note, x, r[1] + (r[3] - r[1]) * 0.50f, Design.small(W) * 0.95f, Design.TXT2, false);
            Design.right(g, Challenge.goalText(c), x, r[1] + (r[3] - r[1]) * 0.75f, Design.small(W) * 0.95f, acc, false);

            float bx = r[0] + W * 0.052f, by = (r[1] + r[3]) * 0.5f;
            if (done) {
                g.circle(bx, by, W * 0.036f, Design.alpha(Design.GREEN, 0.18f));
                Design.check(g, bx, by, W * 0.040f, Design.GREEN, W * 0.008f);
            } else {
                g.circle(bx, by, W * 0.036f, Design.alpha(acc, 0.16f));
                Design.playIcon(g, bx + W * 0.003f, by, W * 0.026f, acc);
            }

        }
        int streak = app.prog.liveStreak();
        if (streak > 0) {
            String line = app.prog.streakToday()
                    ? "سلسلتك " + Design.ar(streak) + " أيام" + Design.sep() + "اليوم محسوب"
                    : "سلسلتك " + Design.ar(streak) + " أيام" + Design.sep() + "لا تكسرها اليوم";
            float size = Design.small(W);
            float tw = g.textW(line, size, true);
            float tx = W * 0.5f + W * 0.018f;
            Design.mid(g, line, tx, H * 0.918f, size, Design.TXT, true);
            Design.flameIcon(g, tx - tw * 0.5f - W * 0.040f, H * 0.918f, W * 0.022f, Design.MG);
        }
        Design.mid(g, "التحديات ما تغيّر تقدمك بالمراحل", W * 0.5f, H * 0.952f, Design.tiny(W), Design.MUTED, false);
    }

    // ---------------- settings ----------------

    private static void settings(Gfx g, App app, float W, float H) {
        int a = app.accentA();
        header(g, app, W, H, "الإعدادات", null);
        float mg = W * 0.06f;

        float[] snd = app.lay.at(Hot.SOUND), hap = app.lay.at(Hot.HAPTICS);
        Design.right(g, "الصوت", snd[0] - W * 0.045f, (snd[1] + snd[3]) * 0.5f, Design.h2(W), Design.TXT, true);
        toggle(g, snd, app.prog.sound, a);
        Design.right(g, "الاهتزاز", hap[0] - W * 0.045f, (hap[1] + hap[3]) * 0.5f, Design.h2(W), Design.TXT, true);
        toggle(g, hap, app.prog.haptics, a);

        Design.right(g, "الألوان", W - mg, H * 0.345f, Design.h2(W), Design.TXT, true);
        Design.right(g, "تتفتح بالنجوم", W - mg, H * 0.372f, Design.tiny(W), Design.TXT2, false);

        for (int i = 0; i < 7; i++) {
            float[] r = app.lay.at(Hot.THEME0 + i);
            if (r == null) continue;
            boolean unl = app.prog.themeUnlocked(i), sel = app.prog.theme == i;
            float rad = (r[3] - r[1]) * 0.22f;
            Design.panel(g, r[0], r[1], r[2], r[3], rad, Design.TH[i][0], sel ? 1.35f : 0.9f);
            if (sel) g.roundRectStroke(r[0], r[1], r[2], r[3], rad, Design.TH[i][0], 2.4f);
            float cy = r[1] + (r[3] - r[1]) * 0.34f;
            g.circle(r[0] + (r[2] - r[0]) * 0.32f, cy, (r[3] - r[1]) * 0.15f, unl ? Design.TH[i][0] : 0xFFDDE4EA);
            g.circle(r[0] + (r[2] - r[0]) * 0.56f, cy, (r[3] - r[1]) * 0.15f, unl ? Design.TH[i][1] : 0xFFDDE4EA);
            if (unl) {
                Design.mid(g, Design.TH_NAME[i], (r[0] + r[2]) * 0.5f, r[1] + (r[3] - r[1]) * 0.74f, Design.tiny(W) * 0.95f, Design.TXT, false);
            } else {
                Design.lock(g, r[2] - (r[2] - r[0]) * 0.16f, r[1] + (r[3] - r[1]) * 0.20f, (r[3] - r[1]) * 0.22f, Design.MUTED);
                Design.mid(g, Design.ar(app.prog.themeStarsNeeded(i)) + " نجمة", (r[0] + r[2]) * 0.5f,
                        r[1] + (r[3] - r[1]) * 0.76f, Design.tiny(W) * 0.85f, Design.TXT2, false);
            }
        }

        pill(g, app.lay.at(Hot.SKIN_BTN), "أشكال التوأم", 1, a, app.pressed == Hot.SKIN_BTN && app.pressedT > 0, W);
        pill(g, app.lay.at(Hot.RESET), "تصفير التقدم", 3, a, app.pressed == Hot.RESET && app.pressedT > 0, W);
        float[] ab = app.lay.at(Hot.ABOUT);
        if (ab != null) {
            g.roundRect(ab[0], ab[1], ab[2], ab[3], (ab[3] - ab[1]) * 0.5f, Design.SURF);
            g.roundRectStroke(ab[0], ab[1], ab[2], ab[3], (ab[3] - ab[1]) * 0.5f, Design.LINE, 1.2f);
            Design.mid(g, "كيف تلعب", (ab[0] + ab[2]) * 0.5f, (ab[1] + ab[3]) * 0.5f, Design.body(W), Design.TXT, false);
        }
        Design.mid(g, "توأم ١٫٥" + Design.sep() + "بدون إعلانات ولا شراء", W * 0.5f, H * 0.858f, Design.tiny(W), Design.MUTED, false);
    }

    // ---------------- help ----------------

    private static void help(Gfx g, App app, float W, float H) {
        header(g, app, W, H, "كيف تلعب", "كل شي بإصبع واحد");
        String[][] rows = {
            {"١", "إصبع واحد، شخصيتان", "اللي بتسحبه يمين، الشخصية الثانية تروح شمال. لازم توصل الاثنين لبابهم."},
            {"٢", "الجدران مرايا", "كل صف جدار فيه فتحتين متقابلتين. ما بتنفع توقف بالنص، لازم تتنقل بين الفتحات."},
            {"٣", "المفتاح والقطع", "المفتاح الذهبي يفتح الحاجز اللي فوق. القطع الثلاث مبعثرة بمكان خطر."},
            {"٤", "الأرضية الصاعدة", "الأرضية الحمرا بتطلع مع الوقت. الوقوف يعني الخسارة."},
            {"٥", "المهمات والنجوم", "كل مرحلة فيها ثلاث مهمات: القطع، الوقت، وبلا موت. كل مهمة نجمة."}
        };
        float y = H * 0.205f, h = H * 0.112f, mg = W * 0.06f;
        for (int i = 0; i < rows.length; i++) {
            float top = y + i * (h + H * 0.016f);
            Design.panel(g, mg, top, W - mg, top + h, W * 0.035f, app.accentA(), 1f);
            float nx = W - mg - W * 0.062f;
            g.circle(nx, top + h * 0.5f, W * 0.036f, Design.alpha(app.accentA(), 0.16f));
            Design.mid(g, rows[i][0], nx, top + h * 0.5f, Design.body(W), app.accentA(), true);
            Design.right(g, rows[i][1], W - mg - W * 0.115f, top + h * 0.34f, Design.body(W) * 1.05f, Design.TXT, true);
            wrapRight(g, rows[i][2], W - mg - W * 0.115f, top + h * 0.60f, Design.small(W) * 0.96f, Design.TXT2, W * 0.60f, h * 0.24f);
        }
        pill(g, app.lay.at(Hot.START), "فهمت", 0, app.accentA(), app.pressed == Hot.START && app.pressedT > 0, W);
    }

    /** Right-aligned wrap for a line or two of Arabic. */
    static void wrapRight(Gfx g, String s, float right, float cy, float size, int color, float maxW, float lh) {
        String[] words = s.split(" ");
        StringBuilder line = new StringBuilder();
        float y = cy;
        for (int i = 0; i < words.length; i++) {
            String test = line.length() == 0 ? words[i] : line + " " + words[i];
            if (g.textW(test, size, false) > maxW && line.length() > 0) {
                Design.right(g, line.toString(), right, y, size, color, false);
                y += lh;
                line = new StringBuilder(words[i]);
            } else {
                line = new StringBuilder(test);
            }
        }
        if (line.length() > 0) Design.right(g, line.toString(), right, y, size, color, false);
    }

    // ---------------- cosmetics ----------------

    private static void skins(Gfx g, App app, float W, float H) {
        int a = app.accentA(), b = app.accentB();
        header(g, app, W, H, "أشكال التوأم", "تتفتح بالنجوم" + Design.sep() + "والتاج بالمسار الصعب");

        float cy0 = H * 0.146f;
        Design.star(g, W * 0.30f, cy0, W * 0.021f, Design.GOLD);
        Design.mid(g, Design.ar(app.prog.stars()), W * 0.355f, cy0, Design.body(W), Design.TXT, true);
        float cw = W * 0.020f, ch = W * 0.014f, ccx = W * 0.58f;
        g.poly(new float[]{ccx - cw, cy0 + ch, ccx - cw, cy0 - ch * 0.30f, ccx - cw * 0.42f, cy0 + ch * 0.22f,
                ccx, cy0 - ch * 0.78f, ccx + cw * 0.42f, cy0 + ch * 0.22f, ccx + cw, cy0 - ch * 0.30f, ccx + cw, cy0 + ch},
                Design.GOLD);
        Design.mid(g, Design.ar(app.prog.crownCount()), W * 0.635f, cy0, Design.body(W), Design.TXT, true);

        for (int i = 0; i < Design.SKIN_NAME.length; i++) {
            float[] r = app.lay.at(Hot.SKIN0 + i);
            if (r == null) continue;
            boolean unl = app.prog.skinUnlocked(i), sel = app.prog.skin == i;
            boolean pressed = app.pressed == Hot.SKIN0 + i && app.pressedT > 0;
            float rad = W * 0.040f;
            Design.panel(g, r[0], r[1], r[2], r[3], rad, i == Design.SKIN_CROWN ? Design.GOLD : a,
                    (sel ? 1.28f : (unl ? 1f : 0.80f)) * (pressed ? 1.15f : 1f));
            if (sel) g.roundRectStroke(r[0], r[1], r[2], r[3], rad, a, 2.6f);

            float cx = (r[0] + r[2]) * 0.5f, cy = r[1] + (r[3] - r[1]) * 0.42f, rr = (r[3] - r[1]) * 0.155f;
            Design.orb(g, cx - rr * 2.1f, cy, rr, a, unl ? i : 0);
            Design.orb(g, cx + rr * 2.1f, cy, rr, b, unl ? i : 0);
            if (!unl) {
                g.circle(cx, cy, rr * 1.35f, Design.alpha(0xFFEFF5F9, 0.55f));
                Design.lock(g, cx, cy, rr * 1.1f, Design.MUTED);
            }
            Design.mid(g, Design.SKIN_NAME[i], cx, r[1] + (r[3] - r[1]) * 0.76f, Design.body(W),
                    unl ? Design.TXT : Design.TXT2, true);
            String sub2 = sel ? "مختار" : (unl ? "متاح" : app.prog.skinNeedText(i));
            Design.mid(g, sub2, cx, r[1] + (r[3] - r[1]) * 0.92f, Design.tiny(W) * 0.95f,
                    sel ? a : (unl ? Design.TXT2 : Design.MUTED), false);
        }
        Design.mid(g, "التاج ينفتح بأخذ المسار الصعب في ٨ مراحل", W * 0.5f, H * 0.945f, Design.tiny(W), Design.MUTED, false);
    }

    // ---------------- play HUD ----------------

    private static void hud(Gfx g, App app, float W, float H) {
        Sim s = app.sim;
        float top = H * Sim.HUD_FRAC;
        g.vGrad(0, 0, W, top * 1.35f, 0xE8FFFFFF, 0x00FFFFFF);

        // timer chip
        float cx = W * 0.045f, cy = top * 0.44f;
        Design.mid(g, Design.secs(s.time), cx + W * 0.105f, cy, Design.body(W) * 1.05f,
                s.time > Missions.goal(s.level) && !app.challengeMode ? Design.TXT2 : Design.TXT, true);
        g.arc(cx + W * 0.030f, cy, W * 0.021f, 0, 360, Design.alpha(app.accentA(), 0.9f), 2f);
        g.line(cx + W * 0.030f, cy, cx + W * 0.030f, cy - W * 0.012f, app.accentA(), 2f);
        g.line(cx + W * 0.030f, cy, cx + W * 0.039f, cy + W * 0.005f, app.accentA(), 2f);

        // level pill
        float pw = W * 0.30f, ph = top * 0.56f;
        g.roundRect(W * 0.5f - pw * 0.5f, top * 0.5f - ph * 0.5f, W * 0.5f + pw * 0.5f, top * 0.5f + ph * 0.5f, ph * 0.5f, Design.alpha(Design.TXT, 0.07f));
        String label = app.challengeMode && app.ch != null
                ? ("تحدي" + Design.sep() + Design.ar(app.ch.level + 1))
                : (Levels.WORLD_NAMES[s.level / Levels.PER_WORLD] + Design.sep() + Design.ar(s.level + 1));
        Design.mid(g, label, W * 0.5f, top * 0.5f, Design.small(W) * 0.98f, Design.TXT, true);

        // pause
        float[] p = app.lay.at(Hot.PAUSE);
        if (p != null) {
            float pcx = (p[0] + p[2]) * 0.5f, pcy = (p[1] + p[3]) * 0.5f, pr = (p[2] - p[0]) * 0.5f;
            g.circle(pcx, pcy, pr, Design.alpha(Design.TXT, 0.07f));
            g.arc(pcx, pcy, pr, 0, 360, Design.alpha(Design.TXT, 0.13f), 1.5f);
            Design.pauseIcon(g, pcx, pcy, pr * 1.15f, Design.TXT);
        }

        // mission strip
        float sy = top * 1.02f, sh = H * 0.042f;
        float x0 = W * 0.06f, x1 = W * 0.94f;
        g.roundRect(x0, sy, x1, sy + sh, sh * 0.5f, Design.alpha(Design.TXT, 0.05f));
        float seg = (x1 - x0) / 3f;
        int shards = s.runShards, total = Math.max(1, s.shardTotal);
        for (int k = 0; k < 3; k++) {
            float mx = x0 + seg * (k + 0.5f), my = sy + sh * 0.5f;
            boolean ok;
            String txt;
            if (k == Missions.SHARDS) {
                ok = shards >= 3;
                txt = null;
                Design.diamond(g, mx - seg * 0.28f, my, sh * 0.26f, ok ? Design.GOLD : 0xFF5FA8C8);
            } else if (k == Missions.TIME) {
                ok = s.time <= Missions.goal(s.level);
                txt = Design.secs(Missions.goal(s.level));
                g.arc(mx - seg * 0.28f, my, sh * 0.24f, 0, 360, ok ? Design.GREEN : Design.TXT2, 2f);
                g.line(mx - seg * 0.28f, my, mx - seg * 0.28f, my - sh * 0.13f, ok ? Design.GREEN : Design.TXT2, 2f);
            } else {
                ok = s.deaths == 0;
                txt = ok ? "بلا موت" : Design.ar(s.deaths);
                Design.star(g, mx - seg * 0.28f, my, sh * 0.26f, ok ? Design.GOLD : 0xFFC3CBD3);
            }
            if (k == Missions.SHARDS) Design.ratio(g, Design.ar(shards), Design.ar(total), mx + seg * 0.10f, my, Design.tiny(W), ok ? Design.TXT : Design.TXT2, ok);
            else Design.mid(g, txt, mx + seg * 0.12f, my, Design.tiny(W), ok ? Design.TXT : Design.TXT2, ok);
        }

        if (app.hint > 0f) {
            Design.mid(g, "اسحب بإصبعك، الاثنين يتحركون مع بعض", W * 0.5f, H * 0.93f, Design.small(W),
                    Design.alpha(Design.TXT, app.hint * 0.9f), false);
        }
    }

    // ---------------- toast ----------------

    private static void toast(Gfx g, App app, float W, float H) {
        float a = Math.min(1f, app.toastT / 0.35f);
        float size = Design.body(W);
        float w = Math.min(W * 0.9f, g.textW(app.toast, size, true) + W * 0.14f);
        float h = H * 0.058f, y = H * 0.90f;
        g.roundRect(W * 0.5f - w * 0.5f, y, W * 0.5f + w * 0.5f, y + h, h * 0.5f, Design.alpha(0xFFFFFFFF, a * 0.97f));
        g.roundRectStroke(W * 0.5f - w * 0.5f, y, W * 0.5f + w * 0.5f, y + h, h * 0.5f, Design.alpha(Design.LINE2, a), 1.2f);
        Design.mid(g, app.toast, W * 0.5f, y + h * 0.5f, size, Design.alpha(Design.TXT, a), true);
    }
}
