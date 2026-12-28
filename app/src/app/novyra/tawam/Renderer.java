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
            // every menu screen enters the same way: a short rise with an eased fade
            float p = app.screenIn();
            boolean moving = p < 0.999f;
            if (moving) {
                g.save();
                g.translate(0f, (1f - p) * H * 0.045f);
                g.alpha(0.18f + 0.82f * p);
            }
            if (ui.screen == Ui.HOME) home(g, app, W, H);
            else if (ui.screen == Ui.MAP) map(g, app, W, H);
            else if (ui.screen == Ui.CHAL) challenges(g, app, W, H);
            else if (ui.screen == Ui.SET) settings(g, app, W, H);
            else if (ui.screen == Ui.HELP) help(g, app, W, H);
            else if (ui.screen == Ui.SKIN) skins(g, app, W, H);
            if (moving) { g.alpha(1f); g.restore(); }
        }

        if (ui.screen == Ui.PLAY && ui.overlay == Ui.OV_NONE && app.retryShown) {
            retryPill(g, app, W, H);
            rewardPill(g, app, W, H);
        }
        if (ui.screen == Ui.PLAY && ui.overlay == Ui.OV_NONE && app.tipT > 0f && app.tip != null) tip(g, app, W, H);

        // a card rises from below with a light fade and a small bounce, and leaves the same way
        if (app.overlayOut != Ui.OV_NONE) {
            float o = app.sheetOut();
            Design.dim(g, W, H, 1f - o);
            g.save();
            g.translate(0f, o * H * 0.16f);
            g.alpha(Math.max(0f, 1f - o * 0.95f));
            drawSheet(g, app, app.overlayOut, W, H);
            g.alpha(1f);
            g.restore();
        }
        if (ui.overlay != Ui.OV_NONE) {
            float k = Math.min(1f, app.overlayT / 0.22f);
            Design.dim(g, W, H, k);
            g.save();
            g.translate(0f, (1f - app.sheetIn()) * H * 0.16f);
            g.alpha(0.60f + 0.40f * k);
            drawSheet(g, app, ui.overlay, W, H);
            g.alpha(1f);
            g.restore();
        }

        if (app.rippleT > 0f) ripple(g, app, W);

        if (app.toastT > 0f && app.toast != null) toast(g, app, W, H);

        // the veil: a change of level or screen lifts from white instead of cutting
        if (app.veil > 0.004f) {
            g.rect(0f, 0f, W, H, Design.alpha(0xFFFFFFFF, Math.min(1f, app.veil) * 0.94f));
        }
    }

    private static void drawSheet(Gfx g, App app, int overlay, float W, float H) {
        if (overlay == Ui.OV_INFO) Sheets.info(g, app, W, H);
        else if (overlay == Ui.OV_PAUSE) Sheets.pause(g, app, W, H);
        else if (overlay == Ui.OV_CLEAR) Sheets.clear(g, app, W, H);
        else if (overlay == Ui.OV_WORLD) Sheets.world(g, app, W, H);
        else if (overlay == Ui.OV_END) Sheets.end(g, app, W, H);
        else if (overlay == Ui.OV_RESET) Sheets.reset(g, app, W, H);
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
        g.roundRect(W * 0.5f - w * 0.5f, y + h * 0.10f, W * 0.5f + w * 0.5f, y + h + h * 0.10f, h * 0.5f,
                Design.alpha(Design.SHADOW, k * 0.55f));
        g.roundRect(W * 0.5f - w * 0.5f, y, W * 0.5f + w * 0.5f, y + h, h * 0.5f,
                Design.alpha(Design.CREAM, k));
        g.roundRectStroke(W * 0.5f - w * 0.5f, y, W * 0.5f + w * 0.5f, y + h, h * 0.5f,
                Design.alpha(Design.INK, k), Math.max(2f, h * 0.05f));
        Design.mid(g, app.tip, W * 0.5f, y + h * 0.5f, size, Design.alpha(Design.INK, k), true);
    }

    /** The one-tap retry: a small pill in the field, so a death never costs a screen. */
    private static void retryPill(Gfx g, App app, float W, float H) {
        float[] r = app.lay.at(Hot.RETRY_NOW);
        if (r == null) return;
        float k = Math.min(1f, app.retryT / 0.14f);
        int acc = app.accentA();
        boolean pressed = app.pressed == Hot.RETRY_NOW && app.pressedT > 0f;
        float h = r[3] - r[1];
        float step = pressed ? h * 0.06f : 0f;
        g.roundRect(r[0], r[1] + h * 0.10f, r[2], r[3] + h * 0.10f, h * 0.5f, Design.alpha(Design.SHADOW, k * 0.55f));
        g.roundRect(r[0], r[1] + step, r[2], r[3] + step, h * 0.5f, Design.alpha(Design.YEL, k));
        g.roundRectStroke(r[0], r[1] + step, r[2], r[3] + step, h * 0.5f, Design.alpha(Design.INK, k),
                Math.max(2.4f, h * 0.055f));

        float cy = (r[1] + r[3]) * 0.5f + step;
        float ir = h * 0.225f;
        float ix = r[2] - W * 0.115f;
        float lw = Math.max(1.8f, ir * 0.30f);
        // a ring with a gap at the top right and an arrow head on the gap's lower edge
        g.arc(ix, cy, ir, 300f, 280f, Design.alpha(Design.INK, k), lw);
        float ax = ix + (float) Math.cos(Math.toRadians(300f)) * ir;
        float ay = cy + (float) Math.sin(Math.toRadians(300f)) * ir;
        g.poly(new float[]{ax - ir * 0.42f, ay - ir * 0.10f, ax + ir * 0.42f, ay - ir * 0.10f, ax, ay + ir * 0.60f},
                Design.alpha(Design.INK, k));

        Design.right(g, "إعادة", ix - ir * 1.9f, cy, Design.body(W) * 1.02f, Design.alpha(Design.INK, k), true);
    }

    /** The rewarded retry: a cream pill under the yellow one, only when an ad is loaded and ready. */
    private static void rewardPill(Gfx g, App app, float W, float H) {
        float[] r = app.lay.at(Hot.REWARD_NOW);
        if (r == null) return;
        float k = Math.min(1f, app.retryT / 0.14f);
        boolean pressed = app.pressed == Hot.REWARD_NOW && app.pressedT > 0f;
        float h = r[3] - r[1];
        float step = pressed ? h * 0.06f : 0f;
        g.roundRect(r[0], r[1] + h * 0.10f, r[2], r[3] + h * 0.10f, h * 0.5f, Design.alpha(Design.SHADOW, k * 0.45f));
        g.roundRect(r[0], r[1] + step, r[2], r[3] + step, h * 0.5f, Design.alpha(Design.CREAM, k));
        g.roundRectStroke(r[0], r[1] + step, r[2], r[3] + step, h * 0.5f, Design.alpha(Design.INK, k),
                Math.max(2f, h * 0.05f));
        float cy = (r[1] + r[3]) * 0.5f + step;
        float ir = h * 0.26f, ix = r[0] + W * 0.085f;
        // a small play triangle in a ring: this one is a video, and it is the player's choice
        g.arc(ix, cy, ir, 0f, 360f, Design.alpha(Design.INK, k), Math.max(1.6f, ir * 0.16f));
        g.poly(new float[]{ix - ir * 0.28f, cy - ir * 0.45f, ix + ir * 0.52f, cy, ix - ir * 0.28f, cy + ir * 0.45f},
                Design.alpha(Design.INK, k));
        boolean ready = AdsCfg.rewardReady;
        String label = ready ? "شاهد إعلان: حماية ٤ ثواني" : "حماية تجريبية — الإعلان غير متاح";
        Design.mid(g, label, (r[0] + r[2]) * 0.5f + W * 0.045f, cy,
                fit(g, label, Design.small(W) * 1.02f, (r[2] - r[0]) * 0.74f, true), Design.alpha(Design.INK, k), true);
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
            g.roundRect(cx - rad, cy - rad + rad * 0.16f, cx + rad, cy + rad + rad * 0.16f, rad * 0.55f, Design.alpha(Design.SHADOW, 0.55f));
            g.roundRect(cx - rad, cy - rad, cx + rad, cy + rad, rad * 0.55f, Design.CREAM);
            g.roundRectStroke(cx - rad, cy - rad, cx + rad, cy + rad, rad * 0.55f, Design.INK, Math.max(2.2f, rad * 0.09f));
            Design.backIcon(g, cx, cy, rad * 1.05f, Design.INK, Math.max(2.2f, rad * 0.16f));
        }
        Design.mid(g, title, W * 0.5f, H * 0.070f, Design.h1(W), Design.ONBG, true);
        if (sub != null) Design.mid(g, sub, W * 0.5f, H * 0.108f, Design.small(W), Design.alpha(Design.ONBG, 0.80f), false);
    }

    static void pill(Gfx g, float[] r, String label, int style, int accent, boolean pressed, float W) {
        if (r == null) return;
        float rad = Math.min((r[3] - r[1]) * 0.42f, W * 0.030f);
        float size = Math.min((r[3] - r[1]) * 0.38f, W * 0.044f);
        float step = Math.max(4f, (r[3] - r[1]) * 0.09f);
        int fill = style == 0 ? Design.YEL : (style == 3 ? Design.PINK : Design.CREAM);
        int ink = style == 3 ? 0xFFFFFFFF : Design.INK;
        float dy = pressed ? step * 0.45f : 0f;
        g.roundRect(r[0], r[1] + step, r[2], r[3] + step, rad, Design.alpha(Design.SHADOW, 0.55f));
        g.roundRect(r[0], r[1] + dy, r[2], r[3] + dy, rad, fill);
        g.roundRectStroke(r[0], r[1] + dy, r[2], r[3] + dy, rad, Design.INK, Math.max(2.4f, (r[3] - r[1]) * 0.05f));
        Design.mid(g, label, (r[0] + r[2]) * 0.5f, (r[1] + r[3]) * 0.5f + dy, size, ink, true);
    }

    static void toggle(Gfx g, float[] r, boolean on, int accent) {
        if (r == null) return;
        float rad = (r[3] - r[1]) * 0.5f;
        g.roundRect(r[0], r[1] + rad * 0.22f, r[2], r[3] + rad * 0.22f, rad, Design.alpha(Design.SHADOW, 0.5f));
        g.roundRect(r[0], r[1], r[2], r[3], rad, on ? Design.TEAL : Design.CREAM2);
        g.roundRectStroke(r[0], r[1], r[2], r[3], rad, Design.INK, Math.max(2.2f, rad * 0.10f));
        float kx = on ? r[2] - rad : r[0] + rad;
        g.circle(kx, (r[1] + r[3]) * 0.5f, rad * 0.70f, on ? Design.YEL : Design.CREAM);
        g.arc(kx, (r[1] + r[3]) * 0.5f, rad * 0.70f, 0f, 360f, Design.INK, Math.max(1.8f, rad * 0.07f));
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
        float uw = Math.min(W, H * 0.47f);

        // the wordmark is small now: the twins are the logo
        float lr = W * 0.022f, ly = H * 0.055f;
        Design.orb(g, axis + lr * 2.2f, ly, lr, a, -1);
        Design.orb(g, axis - lr * 2.2f, ly, lr, b, -1);
        Design.mid(g, "قرين", axis, H * 0.100f, Design.titleSize(uw) * 0.74f, Design.ONBG, true);
        Design.mid(g, "إصبع واحد يحرّك شخصيتين", axis, H * 0.136f, Design.body(uw) * 0.92f, Design.alpha(Design.ONBG, 0.85f), false);

        // continue card
        float[] hero = app.lay.at(Hot.HERO);
        if (hero != null) {
            boolean pressed = app.pressed == Hot.HERO && app.pressedT > 0;
            Design.panel(g, hero[0], hero[1], hero[2], hero[3], W * 0.050f, a, pressed ? 1.30f : 1f);

            int lvl = app.prog.nextLevel();
            int w = lvl / Levels.PER_WORLD;
            float bw = W * 0.24f, bh = (hero[3] - hero[1]) * 0.40f;
            float bl = hero[0] + W * 0.045f, bt = (hero[1] + hero[3]) * 0.5f - bh * 0.5f;
            float x = hero[2] - W * 0.050f;
            float maxw = x - (bl + bw) - W * 0.03f;
            Design.right(g, "تابع من حيث توقفت", x, hero[1] + (hero[3] - hero[1]) * 0.26f,
                    fit(g, "تابع من حيث توقفت", Design.small(W), maxw, false), Design.TXT2, false);
            String title = "المرحلة " + Design.ar(lvl + 1) + Design.sep() + Levels.WORLD_NAMES[w];
            Design.right(g, title, x, hero[1] + (hero[3] - hero[1]) * 0.56f,
                    fit(g, title, Design.h2(W), maxw, true), Design.TXT, true);
            Design.right(g, app.prog.clearedCount() == 0 ? "ابدأ الآن" : "المستوى التالي", x,
                    hero[1] + (hero[3] - hero[1]) * 0.82f,
                    fit(g, "المستوى التالي", Design.small(W), maxw, false), Design.TXT2, false);

            g.roundRect(bl, bt + bh * 0.12f, bl + bw, bt + bh + bh * 0.12f, bh * 0.42f, Design.alpha(Design.SHADOW, 0.55f));
            g.roundRect(bl, bt, bl + bw, bt + bh, bh * 0.42f, Design.YEL);
            g.roundRectStroke(bl, bt, bl + bw, bt + bh, bh * 0.42f, Design.INK, Math.max(2.4f, bh * 0.07f));
            Design.mid(g, app.prog.clearedCount() == 0 ? "ابدأ" : "تابع", bl + bw * 0.5f, bt + bh * 0.5f, Design.body(W), Design.INK, true);
        }

        // the twins, as characters: the whole point of the screen. They breathe while they wait,
        // and a tap makes them crouch, jump and land with a small overshoot.
        float cy = H * Lay.HOME_TWINS_V, r = W * Lay.HOME_TWINS_R;
        float breath = (float) Math.sin(app.clock * 1.35f) * H * 0.0042f;
        float hop = breath, squash = 0f, tilt = 0f, shadowK = 1f;
        if (app.twinsT > 0f) {
            float t = 1f - app.twinsT / App.TWINS_T;
            if (t < 0.20f) {
                float q = t / 0.20f;
                squash = -0.075f * eo(q);
                hop = breath + r * 0.05f * eo(q);
            } else if (t < 0.66f) {
                float q = (t - 0.20f) / 0.46f;
                float up = eo(q);
                hop = breath - H * 0.030f * up;
                squash = 0.045f * (float) Math.sin(q * Math.PI);
                tilt = 5.5f * (float) Math.sin(q * Math.PI);
                shadowK = 1f - 0.35f * up;
            } else {
                float q = (t - 0.66f) / 0.34f;
                float s = (float) Math.sin(q * Math.PI);
                squash = -0.065f * s * (1f - q * 0.6f);
                hop = breath + r * 0.03f * s * (1f - q);
                shadowK = 1f - 0.35f * (1f - q);
            }
        }
        g.circle(axis - W * 0.195f, cy + r * 1.02f, r * 0.86f * shadowK, Design.alpha(Design.SHADOW, 0.20f));
        g.circle(axis + W * 0.195f, cy + r * 1.02f, r * 0.86f * shadowK, Design.alpha(Design.SHADOW, 0.20f));
        for (int i = 0; i < 9; i++) {
            float x1 = axis - W * 0.045f + i * W * 0.011f;
            g.line(x1, cy - hop, x1 + W * 0.006f, cy - hop, Design.alpha(Design.ONBG, 0.45f), Math.max(2f, W * 0.004f));
        }
        twin(g, axis - W * 0.195f, cy - hop, r * (1f + squash), a, app.prog.skin, tilt);
        twin(g, axis + W * 0.195f, cy - hop, r * (1f + squash), b, app.prog.skin, -tilt);
        Design.mid(g, "حرّك واحد، يتحرك الاتنين", axis, H * 0.575f, Design.small(W) * 1.15f, Design.alpha(Design.ONBG, 0.9f), false);

        // the play styles: one row, the chosen one filled, the first chip on the right
        for (int i = 0; i < 3; i++) {
            float[] mr = app.lay.at(Hot.MODE0 + i);
            if (mr == null) continue;
            boolean on = app.prog.mode == i;
            boolean pr = app.pressed == Hot.MODE0 + i && app.pressedT > 0;
            float hh = mr[3] - mr[1], rad = hh * 0.5f;
            g.roundRect(mr[0], mr[1] + hh * 0.10f, mr[2], mr[3] + hh * 0.10f, rad, Design.alpha(Design.SHADOW, 0.45f));
            g.roundRect(mr[0], mr[1], mr[2], mr[3], rad, on ? Design.YEL : Design.CREAM);
            g.roundRectStroke(mr[0], mr[1], mr[2], mr[3], rad, Design.INK, Math.max(2f, hh * 0.06f));
            // the name on top and one line under it saying what the style changes: a player who has
            // never tapped سباق should not have to find out by dying
            float ccx = (mr[0] + mr[2]) * 0.5f, ccw = (mr[2] - mr[0]) * 0.88f;
            Design.mid(g, Modes.name(i), ccx, mr[1] + hh * 0.34f,
                    fit(g, Modes.name(i), Design.small(W) * 0.92f, ccw, true), Design.INK, true);
            Design.mid(g, Modes.note(i), ccx, mr[1] + hh * 0.72f,
                    fit(g, Modes.note(i), Design.tiny(W) * 0.84f, ccw, false),
                    Design.alpha(Design.INK, 0.70f), false);
        }

        // the count in words: the Arabic-Indic ٥ and ٠ look alike at this size
        int worlds = (Levels.ALL.length + Levels.PER_WORLD - 1) / Levels.PER_WORLD;
        String wname = worlds == 6 ? "ستة عوالم" : (worlds == 5 ? "خمسة عوالم" : Design.ar(worlds) + " عوالم");
        tile(g, app, Hot.TILE_MAP, "الخريطة", wname + Design.sep() + Design.ar(Levels.ALL.length) + " مرحلة", 0);
        tile(g, app, Hot.TILE_CHAL, "التحديات", "يومية وأسبوعية", 1);
        tile(g, app, Hot.TILE_SET, "الإعدادات", "صوت وألوان", 2);
        tile(g, app, Hot.TILE_HELP, "كيف تلعب", "القواعد بسرعة", 3);

        // stats bar: the last block of the same column, on the same gutter
        float sy = H * Lay.HOME_STATS_TOP, sh = H * Lay.HOME_STATS_H;
        float sr = W * 0.050f;
        g.roundRect(W * 0.06f, sy + sh * 0.10f, W * 0.94f, sy + sh + sh * 0.10f, sr, Design.alpha(Design.SHADOW, 0.45f));
        g.roundRect(W * 0.06f, sy, W * 0.94f, sy + sh, sr, Design.CREAM);
        g.roundRectStroke(W * 0.06f, sy, W * 0.94f, sy + sh, sr, Design.INK, 2.2f);
        float cy2 = sy + sh * 0.5f, cw = (W * 0.94f - W * 0.06f) / 4f;
        float c0 = W * 0.06f + cw * 0.5f;
        float ir = Math.min(W * 0.022f, sh * 0.19f);
        float isz = Math.min(Design.small(W) * 1.04f, sh * 0.40f);
        float iy = cy2 + Math.min(W * 0.050f, sh * 0.31f);
        Design.star(g, c0, cy2, ir, Design.GOLD);
        Design.mid(g, Design.ar(app.prog.stars()), c0, iy, isz, Design.TXT2, false);
        Design.diamond(g, c0 + cw, cy2, ir * 0.92f, 0xFF5FA8C8);
        Design.ratio(g, Design.ar(app.prog.clearedCount()), Design.ar(Levels.ALL.length), c0 + cw, iy, isz, Design.TXT2, false);
        Design.flameIcon(g, c0 + cw * 2f, cy2, ir * 1.1f, Design.MG);
        Design.mid(g, Design.ar(app.prog.challengeStreak), c0 + cw * 2f, iy, isz, Design.TXT2, false);
        Design.trophyIcon(g, c0 + cw * 3f, cy2, ir * 1.1f, Design.GOLD);
        Design.mid(g, Design.ar(app.prog.starsInWorld(app.ui.world)), c0 + cw * 3f, iy, isz, Design.TXT2, false);

        if (!AdsCfg.ENABLED) {
            Design.mid(g, "قرين ٢٫٤٫٢", axis, H * 0.958f, Design.tiny(W), Design.alpha(0xFFFFFFFF, 0.65f), false);
        }
    }

    /** Cubic ease-out: fast at the start, soft at the end. Every hop and pop uses it. */
    static float eo(float t) { float u = 1f - Math.max(0f, Math.min(1f, t)); return 1f - u * u * u; }

    /** Overshoot, for the things that should land with a little bounce. */
    static float backOut(float t) {
        float u = Math.max(0f, Math.min(1f, t)) - 1f;
        return 1f + 2.70158f * u * u * u + 1.70158f * u * u;
    }

    /** One twin: the same sticker as in the field, leaning by a few degrees. */
    private static void twin(Gfx g, float cx, float cy, float r, int col, int skin, float tilt) {
        if (tilt == 0f) { Design.orb(g, cx, cy, r, col, skin); return; }
        g.save();
        g.translate(cx, cy);
        g.rotate(tilt);
        Design.orb(g, 0f, 0f, r, col, skin);
        g.restore();
    }

    static float fit(Gfx g, String s, float size, float maxw, boolean bold) {
        float w = g.textW(s, size, bold);
        return w <= maxw || maxw <= 0f ? size : size * (maxw / w) * 0.97f;
    }

    private static final int[] TILE_COL = {Design.TEAL, Design.PINK, Design.VIOLET, Design.GOLD};

    /** A door on the home screen: a cream card, a colour block that carries the icon, and a
     *  chevron on the way out. The colour is the tile's own, so the four read apart at a glance. */
    private static void tile(Gfx g, App app, int id, String title, String sub, int icon) {
        float[] r = app.lay.at(id);
        if (r == null) return;
        boolean pressed = app.pressed == id && app.pressedT > 0;
        float W = W_OF(r);
        float rad = W * 0.046f;
        float sink = pressed ? (r[3] - r[1]) * 0.035f : 0f;
        Design.panel(g, r[0], r[1] + sink, r[2], r[3] + sink, rad, app.accentA(), pressed ? 1.30f : 1f);
        float h = r[3] - r[1], pad = h * 0.13f;
        int col = TILE_COL[Math.max(0, Math.min(3, icon))];

        // the colour block: the tile's icon lives here, so the eye lands on it first
        float bh = h - 2 * pad, bw = bh * 0.92f;
        float br = r[2] - pad, bl = br - bw, bt = r[1] + pad + sink, bb = r[3] - pad + sink;
        float br2 = Math.min(bw, bh) * 0.30f;
        g.roundRect(bl, bt + bh * 0.06f, br, bb + bh * 0.06f, br2, Design.alpha(Design.SHADOW, 0.35f));
        g.roundRect(bl, bt, br, bb, br2, col);
        g.roundRectStroke(bl, bt, br, bb, br2, Design.INK, Math.max(1.8f, h * 0.032f));
        if (icon == 0) Design.mapIcon(g, (bl + br) * 0.5f, (bt + bb) * 0.5f, bh * 0.30f, Design.INK);
        else if (icon == 1) Design.trophyIcon(g, (bl + br) * 0.5f, (bt + bb) * 0.5f, bh * 0.30f, Design.INK);
        else if (icon == 2) Design.gearIcon(g, (bl + br) * 0.5f, (bt + bb) * 0.5f, bh * 0.30f, Design.INK);
        else Design.helpIcon(g, (bl + br) * 0.5f, (bt + bb) * 0.5f, bh * 0.30f, Design.INK);

        // the chevron: the way out of the card, in the tile's colour
        float cx = r[0] + h * 0.44f, cy = (r[1] + r[3]) * 0.5f, cs = h * 0.15f;
        float cw2 = Math.max(2.4f, h * 0.055f);
        g.line(cx + cs * 0.7f, cy - cs, cx - cs * 0.5f, cy, Design.alpha(col, 0.95f), cw2);
        g.line(cx - cs * 0.5f, cy, cx + cs * 0.7f, cy + cs, Design.alpha(col, 0.95f), cw2);

        // the words, right-aligned against the colour block
        float tx = bl - W * 0.035f;
        float maxw = tx - (cx + cs * 1.6f);
        Design.right(g, title, tx, cy - h * 0.13f, fit(g, title, Design.body(W) * 1.10f, maxw, true), Design.TXT, true);
        Design.right(g, sub, tx, cy + h * 0.19f, fit(g, sub, Design.tiny(W) * 1.06f, maxw, false), Design.TXT2, false);
    }

    private static float W_OF(float[] r) { return (r[2] - r[0]) / 0.40f; }

    // ---------------- map ----------------

    private static final float[] ticks = new float[Levels.PER_WORLD];

    private static void map(Gfx g, App app, float W, float H) {
        int a = app.accentA(), b = app.accentB();
        header(g, app, W, H, "الخريطة", null);

        for (int i = 0; i < Levels.WORLD_NAMES.length; i++) {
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
        Design.mid(g, Levels.WORLD_NAMES[w], W * 0.5f, H * 0.196f, Design.h2(W) * 1.15f, Design.ONBG, true);
        Design.mid(g, Levels.WORLD_NOTES[w], W * 0.5f, H * 0.229f, Design.tiny(W) * 1.05f, Design.alpha(Design.ONBG, 0.8f), false);

        float[] low = Lay.floorBox(W, H, 0), high = Lay.floorBox(W, H, n - 1);


        int here = app.prog.nextLevel();
        float rr = W * 0.082f;
        float[] cx = {W * 0.32f, W * 0.68f};

        for (int i = 0; i < n - 1; i++) {
            float[] a1 = Lay.floorBox(W, H, i), a2 = Lay.floorBox(W, H, i + 1);
            float y1 = (a1[1] + a1[3]) * 0.5f, y2 = (a2[1] + a2[3]) * 0.5f;
            float x1 = cx[i % 2], x2 = cx[(i + 1) % 2];
            int steps = 7;
            for (int k = 1; k < steps; k++) {
                float t0 = k / (float) steps, t1 = t0 + 0.055f;
                g.line(x1 + (x2 - x1) * t0, y1 + (y2 - y1) * t0, x1 + (x2 - x1) * t1, y1 + (y2 - y1) * t1,
                        Design.alpha(Design.ONBG, 0.45f), Math.max(2f, W * 0.006f));
            }
        }

        for (int i = n - 1; i >= 0; i--) {
            float[] r = Lay.floorBox(W, H, i);
            int lvl = w * n + i;
            boolean cleared = app.prog.isCleared(lvl), open = app.prog.isUnlocked(lvl), cur = lvl == here;
            float cy = (r[1] + r[3]) * 0.5f, x = cx[i % 2];

            if (cur) g.circle(x, cy, rr * 1.22f, Design.alpha(Design.GOLD, 0.30f));
            g.circle(x, cy + rr * 0.10f, rr, Design.alpha(Design.SHADOW, 0.50f));
            g.circle(x, cy, rr, cleared ? Design.TEAL : (open ? Design.CREAM : Design.CREAM2));
            g.arc(x, cy, rr - Math.max(1.6f, rr * 0.09f), 0f, 360f, Design.INK, Math.max(2.6f, rr * 0.12f));
            if (cur) g.arc(x, cy, rr * 1.16f, 0f, 360f, Design.GOLD, Math.max(2.6f, rr * 0.12f));

            if (!open) Design.lock(g, x, cy, rr * 0.52f, Design.alpha(Design.INK, 0.45f));
            else if (cleared) Design.star(g, x, cy, rr * 0.56f, Design.CREAM);
            else Design.mid(g, Design.ar(lvl + 1), x, cy, rr * 0.70f, Design.INK, true);

            float sy2 = cy + rr * 1.42f, srad = rr * 0.24f;
            for (int k = 0; k < 3; k++) {
                float sx = x + (k - 1) * srad * 2.6f;
                Design.star(g, sx, sy2, srad, app.prog.has(lvl, k) ? Design.GOLD : Design.alpha(Design.ONBG, 0.30f));
            }
            if (app.prog.hasCrown(lvl)) {
                float cw2 = rr * 0.34f, ch2 = rr * 0.22f, ccx = x + rr * 0.95f, ccy = cy - rr * 0.95f;
                g.poly(new float[]{ccx - cw2, ccy + ch2, ccx - cw2, ccy - ch2 * 0.30f, ccx - cw2 * 0.42f, ccy + ch2 * 0.22f,
                        ccx, ccy - ch2 * 0.78f, ccx + cw2 * 0.42f, ccy + ch2 * 0.22f, ccx + cw2, ccy - ch2 * 0.30f, ccx + cw2, ccy + ch2},
                        Design.GOLD);
            }
            if (cur) Design.mid(g, "تابع", x, cy - rr * 1.55f, Design.tiny(W) * 1.1f, Design.GOLD, true);
        }


        float bl = W * 0.055f, br = W - W * 0.055f, bt = H * 0.905f, bb = H * 0.968f;
        g.roundRect(bl, bt + H * 0.008f, br, bb + H * 0.008f, W * 0.035f, Design.alpha(Design.SHADOW, 0.55f));
        g.roundRect(bl, bt, br, bb, W * 0.035f, Design.CREAM);
        g.roundRectStroke(bl, bt, br, bb, W * 0.035f, Design.INK, Math.max(2.6f, W * 0.007f));
        Design.right(g, "نجوم العالم " + Design.ar(app.prog.starsInWorld(w)) + Design.sep() + "من " + Design.ar(n * 3),
                br - W * 0.045f, bt + (bb - bt) * 0.36f, Design.small(W), Design.INK, true);
        Design.right(g, "أكمل المرحلة التالية", br - W * 0.045f, bt + (bb - bt) * 0.70f, Design.tiny(W), Design.TXT2, false);
        Design.star(g, bl + W * 0.055f, (bt + bb) * 0.5f, W * 0.030f, Design.GOLD);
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
            Design.mid(g, line, tx, H * 0.918f, size, Design.ONBG, true);
            Design.flameIcon(g, tx - tw * 0.5f - W * 0.040f, H * 0.918f, W * 0.022f, Design.MG);
        }
        Design.mid(g, "التحديات ما تغيّر تقدمك بالمراحل", W * 0.5f, H * 0.952f, Design.tiny(W), Design.alpha(Design.ONBG, 0.78f), false);
    }

    // ---------------- settings ----------------

    private static void settings(Gfx g, App app, float W, float H) {
        int a = app.accentA();
        header(g, app, W, H, "الإعدادات", null);
        float mg = W * 0.06f;

        float[] snd = app.lay.at(Hot.SOUND), hap = app.lay.at(Hot.HAPTICS);
        Design.right(g, "الصوت", snd[0] - W * 0.045f, (snd[1] + snd[3]) * 0.5f, Design.h2(W), Design.ONBG, true);
        toggle(g, snd, app.prog.sound, a);
        Design.right(g, "الاهتزاز", hap[0] - W * 0.045f, (hap[1] + hap[3]) * 0.5f, Design.h2(W), Design.ONBG, true);
        toggle(g, hap, app.prog.haptics, a);

        // the touch scheme: two chips, the one in use filled, drawn like the play styles on the
        // home screen so a player who has seen those already knows what a chip means
        float[] cd = app.lay.at(Hot.CTL_DRAG);
        if (cd != null) {
            Design.right(g, "التحكم", cd[0] - W * 0.045f, (cd[1] + cd[3]) * 0.5f, Design.h2(W), Design.ONBG, true);
            ctlChip(g, app, Hot.CTL_STICK, Ctl.STICK, a, W);
            ctlChip(g, app, Hot.CTL_DRAG, Ctl.DRAG, a, W);
        }

        float[] sn = app.lay.at(Hot.SENS0 + 2);       // the leftmost chip: the label sits left of it
        if (sn != null) {
            Design.right(g, "الحساسية", sn[0] - W * 0.045f, (sn[1] + sn[3]) * 0.5f, Design.h2(W), Design.ONBG, true);
            for (int i = 0; i < 3; i++) sensChip(g, app, Hot.SENS0 + i, i, a, W);
        }

        Design.right(g, "الألوان", W - mg, H * Lay.SET_THEME_HEAD, Design.h2(W), Design.ONBG, true);
        Design.right(g, "تتفتح بالنجوم", W - mg, H * Lay.SET_THEME_SUB, Design.tiny(W), Design.alpha(Design.ONBG, 0.8f), false);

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
            float abh = ab[3] - ab[1];
            g.roundRect(ab[0], ab[1] + abh * 0.10f, ab[2], ab[3] + abh * 0.10f, abh * 0.42f, Design.alpha(Design.SHADOW, 0.55f));
            g.roundRect(ab[0], ab[1], ab[2], ab[3], abh * 0.42f, Design.CREAM);
            g.roundRectStroke(ab[0], ab[1], ab[2], ab[3], abh * 0.42f, Design.INK, Math.max(2.4f, abh * 0.06f));
            Design.mid(g, "كيف تلعب", (ab[0] + ab[2]) * 0.5f, (ab[1] + ab[3]) * 0.5f, Design.body(W), Design.INK, true);
        }
        Design.mid(g, "قرين ٢٫٤٫٢" + Design.sep() + "إعلانات تجريبية" + Design.sep() + "بدون شراء", W * 0.5f, H * 0.958f, Design.tiny(W), Design.alpha(0xFFFFFFFF, 0.65f), false);
    }

    /** One chip of the sensitivity switch: the same shape as the scheme chips beside it. */
    private static void sensChip(Gfx g, App app, int id, int s, int accent, float W) {
        float[] r = app.lay.at(id);
        if (r == null) return;
        boolean on = app.prog.sens == s;
        boolean pr = app.pressed == id && app.pressedT > 0;
        float h = r[3] - r[1], rad = h * 0.5f;
        g.roundRect(r[0], r[1] + h * 0.10f, r[2], r[3] + h * 0.10f, rad, Design.alpha(Design.SHADOW, 0.45f));
        g.roundRect(r[0], r[1], r[2], r[3], rad, on ? accent : Design.CREAM);
        g.roundRectStroke(r[0], r[1], r[2], r[3], rad, Design.INK, Math.max(2f, h * 0.06f) * (pr ? 1.7f : 1f));
        Design.mid(g, Ctl.sensName(s), (r[0] + r[2]) * 0.5f, (r[1] + r[3]) * 0.5f,
                fit(g, Ctl.sensName(s), Design.body(W) * 0.86f, (r[2] - r[0]) * 0.84f, true),
                on ? 0xFFFFFFFF : Design.TXT, true);
    }

    /** One chip of the touch switch: cream when it is not the scheme in use, accent when it is. */
    private static void ctlChip(Gfx g, App app, int id, int c, int accent, float W) {
        float[] r = app.lay.at(id);
        if (r == null) return;
        boolean on = app.prog.ctl == c;
        boolean pr = app.pressed == id && app.pressedT > 0;
        float h = r[3] - r[1], rad = h * 0.5f;
        g.roundRect(r[0], r[1] + h * 0.10f, r[2], r[3] + h * 0.10f, rad, Design.alpha(Design.SHADOW, 0.45f));
        g.roundRect(r[0], r[1], r[2], r[3], rad, on ? accent : Design.CREAM);
        g.roundRectStroke(r[0], r[1], r[2], r[3], rad, Design.INK, Math.max(2f, h * 0.06f) * (pr ? 1.7f : 1f));
        Design.mid(g, Ctl.name(c), (r[0] + r[2]) * 0.5f, (r[1] + r[3]) * 0.5f,
                fit(g, Ctl.name(c), Design.body(W) * 0.92f, (r[2] - r[0]) * 0.80f, true),
                on ? 0xFFFFFFFF : Design.TXT, true);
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
        Design.mid(g, Design.ar(app.prog.stars()), W * 0.355f, cy0, Design.body(W), Design.ONBG, true);
        float cw = W * 0.020f, ch = W * 0.014f, ccx = W * 0.58f;
        g.poly(new float[]{ccx - cw, cy0 + ch, ccx - cw, cy0 - ch * 0.30f, ccx - cw * 0.42f, cy0 + ch * 0.22f,
                ccx, cy0 - ch * 0.78f, ccx + cw * 0.42f, cy0 + ch * 0.22f, ccx + cw, cy0 - ch * 0.30f, ccx + cw, cy0 + ch},
                Design.GOLD);
        Design.mid(g, Design.ar(app.prog.crownCount()), W * 0.635f, cy0, Design.body(W), Design.ONBG, true);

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
        Design.mid(g, "التاج ينفتح بأخذ المسار الصعب في ٨ مراحل", W * 0.5f, H * 0.952f, Design.tiny(W), Design.alpha(0xFFFFFFFF, 0.85f), false);
    }

    // ---------------- play HUD ----------------

    private static void hud(Gfx g, App app, float W, float H) {
        Sim s = app.sim;
        float top = H * Sim.HUD_FRAC;
        float cy = top * 0.44f;

        // timer chip: the album's pink pill
        float tw = W * 0.235f, th = top * 0.56f;
        float tl = W * 0.045f, tt = cy - th * 0.5f;
        g.roundRect(tl, tt + th * 0.12f, tl + tw, tt + th + th * 0.12f, th * 0.5f, Design.alpha(Design.SHADOW, 0.55f));
        g.roundRect(tl, tt, tl + tw, tt + th, th * 0.5f, Design.PINK);
        g.roundRectStroke(tl, tt, tl + tw, tt + th, th * 0.5f, Design.INK, Math.max(2.2f, th * 0.06f));
        Design.mid(g, Design.secs(s.time), tl + tw * 0.60f, cy, Design.body(W) * 1.02f, 0xFFFFFFFF, true);
        g.arc(tl + th * 0.55f, cy, th * 0.24f, 0, 360, 0xFFFFFFFF, Math.max(2f, th * 0.055f));
        g.line(tl + th * 0.55f, cy, tl + th * 0.55f, cy - th * 0.13f, 0xFFFFFFFF, Math.max(2f, th * 0.055f));
        g.line(tl + th * 0.55f, cy, tl + th * 0.65f, cy + th * 0.05f, 0xFFFFFFFF, Math.max(2f, th * 0.055f));

        // level chip: cream with an ink label
        float pw = W * 0.31f, ph = th;
        float pl = W * 0.5f - pw * 0.5f, pt = cy - ph * 0.5f;
        g.roundRect(pl, pt + ph * 0.12f, pl + pw, pt + ph + ph * 0.12f, ph * 0.5f, Design.alpha(Design.SHADOW, 0.55f));
        g.roundRect(pl, pt, pl + pw, pt + ph, ph * 0.5f, Design.CREAM);
        g.roundRectStroke(pl, pt, pl + pw, pt + ph, ph * 0.5f, Design.INK, Math.max(2.2f, ph * 0.06f));
        String label = app.challengeMode && app.ch != null
                ? ("تحدي" + Design.sep() + Design.ar(app.ch.level + 1))
                : (Levels.WORLD_NAMES[s.level / Levels.PER_WORLD] + Design.sep() + Design.ar(s.level + 1));
        Design.mid(g, label, W * 0.5f, cy, Design.small(W) * 0.96f, Design.INK, true);

        // pause: a cream chip with ink bars
        float[] p = app.lay.at(Hot.PAUSE);
        if (p != null) {
            float pcx = (p[0] + p[2]) * 0.5f, pcy = (p[1] + p[3]) * 0.5f, pr = (p[2] - p[0]) * 0.5f;
            g.roundRect(pcx - pr, pcy - pr + pr * 0.12f, pcx + pr, pcy + pr + pr * 0.12f, pr * 0.5f, Design.alpha(Design.SHADOW, 0.55f));
            g.roundRect(pcx - pr, pcy - pr, pcx + pr, pcy + pr, pr * 0.5f, Design.CREAM);
            g.roundRectStroke(pcx - pr, pcy - pr, pcx + pr, pcy + pr, pr * 0.5f, Design.INK, Math.max(2.4f, pr * 0.08f));
            Design.pauseIcon(g, pcx, pcy, pr * 1.05f, Design.INK);
        }

        // mission strip: a cream chip on the board
        float sy = top * 1.02f, sh = H * 0.042f;
        float x0 = W * 0.06f, x1 = W * 0.94f;
        g.roundRect(x0, sy + sh * 0.12f, x1, sy + sh + sh * 0.12f, sh * 0.5f, Design.alpha(Design.SHADOW, 0.45f));
        g.roundRect(x0, sy, x1, sy + sh, sh * 0.5f, Design.CREAM);
        g.roundRectStroke(x0, sy, x1, sy + sh, sh * 0.5f, Design.INK, Math.max(2f, sh * 0.06f));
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
