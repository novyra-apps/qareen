package app.novyra.tawam;

/** Every card that sits on top of a screen: level briefing, pause, result, world and game endings. */
final class Sheets {

    private Sheets() { }

    private static void sheet(Gfx g, float W, float H, float top, float bottom, int accent) {
        Design.dim(g, W, H);
        float mg = W * 0.055f;
        g.roundRect(mg, top, W - mg, bottom, W * 0.052f, Design.SURF);
        g.roundRectStroke(mg, top, W - mg, bottom, W * 0.052f, Design.LINE, 1.5f);
        g.radial(W * 0.5f, top, W * 0.8f, Design.alpha(accent, 0.10f));
        g.roundRect(mg + W * 0.30f, top + H * 0.010f, W - mg - W * 0.30f, top + H * 0.016f, H * 0.004f, Design.alpha(Design.TXT, 0.18f));
    }

    private static void missionRow(Gfx g, App app, float W, float x, float y, int kind, int lvl, boolean done, boolean known) {
        float size = Design.body(W);
        float icx = x - W * 0.030f;
        if (done) {
            g.circle(icx, y, W * 0.030f, Design.alpha(Design.GREEN, 0.18f));
            Design.check(g, icx, y, W * 0.034f, Design.GREEN, W * 0.007f);
        } else {
            g.circle(icx, y, W * 0.030f, 0x14FFFFFF);
            g.arc(icx, y, W * 0.030f, 0, 360, 0xFF33415C, 1.5f);
            if (kind == Missions.SHARDS) Design.diamond(g, icx, y, W * 0.014f, 0xFF6B7C99);
            else if (kind == Missions.TIME) Design.clockIcon(g, icx, y, W * 0.030f, 0xFF6B7C99, 2f);
            else Design.star(g, icx, y, W * 0.014f, 0xFF6B7C99);
        }
        Design.right(g, Missions.title(kind), x - W * 0.062f, y - W * 0.012f, size, done ? Design.TXT : Design.TXT2, true);
        Design.right(g, Missions.detail(kind, lvl), x - W * 0.062f, y + W * 0.030f, Design.small(W) * 0.92f, Design.MUTED, false);
    }

    // ---------------- level briefing ----------------

    static void info(Gfx g, App app, float W, float H) {
        int a = app.accentA();
        sheet(g, W, H, H * 0.255f, H * 0.845f, a);
        float mg = W * 0.055f;
        int lvl = app.ui.level;
        int w = lvl / Levels.PER_WORLD;
        float x = W - mg - W * 0.055f;

        Design.right(g, Levels.WORLD_NAMES[w] + Design.sep() + Levels.WORLD_NOTES[w], x, H * 0.302f, Design.small(W), Design.TXT2, false);
        Design.right(g, "المرحلة " + Design.ar(lvl + 1), x, H * 0.358f, Design.h1(W) * 1.10f, Design.TXT, true);
        float[] cl = app.lay.at(Hot.CLOSE);
        if (cl != null) {
            float cx = (cl[0] + cl[2]) * 0.5f, cy = (cl[1] + cl[3]) * 0.5f, r = (cl[2] - cl[0]) * 0.5f;
            g.circle(cx, cy, r * 0.82f, 0x14FFFFFF);
            Design.cross(g, cx, cy, r * 0.9f, Design.TXT2, 2f);
        }

        Renderer.stars(g, W * 0.30f, H * 0.375f, W * 0.030f, W * 0.075f, app.prog.starsOf(lvl), 3, Design.GOLD);

        Design.right(g, "المهمات", x, H * 0.432f, Design.h2(W), Design.TXT, true);
        for (int k = 0; k < 3; k++) {
            missionRow(g, app, W, x, H * 0.482f + k * H * 0.062f, k, lvl, app.prog.has(lvl, k), true);
        }

        float lineY = H * 0.688f;
        g.line(mg + W * 0.06f, lineY, W - mg - W * 0.06f, lineY, Design.LINE, 1.2f);
        Design.right(g, "أفضل وقت", x, lineY + H * 0.022f, Design.small(W), Design.TXT2, false);
        Design.left(g, app.prog.best[lvl] > 0f ? Design.secs(app.prog.best[lvl]) + " ث" : "-",
                mg + W * 0.06f, lineY + H * 0.022f, Design.body(W), Design.TXT, true);

        Renderer.pill(g, app.lay.at(Hot.START), "ابدأ", 0, a, app.pressed == Hot.START && app.pressedT > 0, W);
    }

    // ---------------- pause ----------------

    static void pause(Gfx g, App app, float W, float H) {
        int a = app.accentA();
        sheet(g, W, H, H * 0.330f, H * 0.690f, a);
        Design.mid(g, "متوقف", W * 0.5f, H * 0.392f, Design.h1(W) * 1.1f, Design.TXT, true);
        Design.mid(g, "المرحلة " + Design.ar(app.sim.level + 1) + " · " + Design.secs(app.sim.time) + " ث",
                W * 0.5f, H * 0.440f, Design.small(W), Design.TXT2, false);
        Renderer.pill(g, app.lay.at(Hot.RESUME), "تابع", 0, a, app.pressed == Hot.RESUME && app.pressedT > 0, W);
        Renderer.pill(g, app.lay.at(Hot.RESTART), "أعد المرحلة", 1, a, app.pressed == Hot.RESTART && app.pressedT > 0, W);
        Renderer.pill(g, app.lay.at(Hot.MAP_BTN), "الخريطة", 1, a, app.pressed == Hot.MAP_BTN && app.pressedT > 0, W);
    }

    // ---------------- result ----------------

    static void clear(Gfx g, App app, float W, float H) {
        int a = app.accentA();
        boolean chal = app.challengeMode && app.ch != null;
        boolean win = chal && app.challengeWon;
        int accent = chal ? (win ? Design.GREEN : Design.RED) : a;
        sheet(g, W, H, H * 0.160f, H * 0.900f, accent);

        float cx = W * 0.5f;
        Design.mid(g, chal ? (win ? "نجحت التحدي" : "التحدي ما نجح") : "أحسنت",
                cx, H * 0.218f, Design.h1(W) * 1.15f, Design.TXT, true);
        Design.mid(g, chal ? (app.ch.title + Design.sep() + app.ch.note) : ("المرحلة " + Design.ar(app.sim.level + 1)),
                cx, H * 0.262f, Design.small(W), Design.TXT2, false);

        if (!chal) {
            int earned = 0;
            for (int k = 0; k < 3; k++) if (app.missionNow[k]) earned++;
            float pop = Math.min(1f, app.clearAnim * 1.6f);
            for (int k = 0; k < 3; k++) {
                float sx = cx + (k - 1) * W * 0.175f;
                float sy = H * 0.335f - (k == 1 ? H * 0.014f : 0f);
                float rad = W * (k == 1 ? 0.052f : 0.040f);
                boolean got = app.missionNow[k];
                float scale = got ? 0.4f + 0.6f * Math.min(1f, Math.max(0f, pop * 3f - k * 0.6f)) : 1f;
                if (got) {
                    g.radial(sx, sy, rad * 3f, Design.alpha(Design.GOLD, 0.22f));
                    Design.star(g, sx, sy, rad * scale, Design.GOLD);
                } else {
                    Design.star(g, sx, sy, rad, 0xFF1B2740);
                    g.polyStroke(Renderer.starPts(sx, sy, rad), 0xFF35435F, 1.5f);
                }
            }
            Design.mid(g, Design.ar(earned) + " من " + Design.ar(3) + " مهمات", cx, H * 0.415f, Design.small(W), Design.TXT2, false);

            float x = W * 0.945f - W * 0.055f;
            for (int k = 0; k < 3; k++) {
                missionRow(g, app, W, x, H * 0.485f + k * H * 0.062f, k, app.sim.level, app.missionNow[k], true);
            }
            g.line(W * 0.11f, H * 0.685f, W * 0.89f, H * 0.685f, Design.LINE, 1.2f);
            Design.right(g, app.newBest ? "أفضل وقت جديد" : "وقتك", x, H * 0.712f, Design.small(W),
                    app.newBest ? Design.GOLD : Design.TXT2, app.newBest);
            Design.left(g, Design.secs(app.clearTime) + " ث", W * 0.11f, H * 0.712f, Design.body(W), Design.TXT, true);
            if (!app.newBest && app.prog.best[app.sim.level] > 0f) {
                Design.left(g, "أفضل " + Design.secs(app.prog.best[app.sim.level]), W * 0.11f + W * 0.155f, H * 0.712f,
                        Design.small(W), Design.TXT2, false);
            }
        } else {
            Design.mid(g, Challenge.goalText(app.ch), cx, H * 0.360f, Design.body(W), Design.TXT2, false);
            Design.mid(g, "وقتك " + Design.secs(app.clearTime) + " ث" + Design.sep() + "قطع " + Design.ar(app.clearShards),
                    cx, H * 0.405f, Design.body(W), Design.TXT, true);
            if (win) {
                g.circle(cx, H * 0.500f, W * 0.075f, Design.alpha(Design.GREEN, 0.16f));
                Design.check(g, cx, H * 0.500f, W * 0.085f, Design.GREEN, W * 0.010f);
            } else {
                g.circle(cx, H * 0.500f, W * 0.075f, Design.alpha(Design.RED, 0.14f));
                Design.cross(g, cx, H * 0.500f, W * 0.075f, Design.RED, W * 0.010f);
            }
        }

        Renderer.pill(g, app.lay.at(Hot.NEXT), chal ? "تمام" : "التالي", 0, accent,
                app.pressed == Hot.NEXT && app.pressedT > 0, W);
        Renderer.pill(g, app.lay.at(Hot.RETRY), chal ? "أعد التحدي" : "أعد المحاولة", 1, accent,
                app.pressed == Hot.RETRY && app.pressedT > 0, W);
        Renderer.pill(g, app.lay.at(Hot.MAP_BTN), "الخريطة", 1, accent,
                app.pressed == Hot.MAP_BTN && app.pressedT > 0, W);
    }

    // ---------------- world finished ----------------

    static void world(Gfx g, App app, float W, float H) {
        int a = app.accentA();
        int w = app.sim.level / Levels.PER_WORLD;
        sheet(g, W, H, H * 0.220f, H * 0.870f, a);
        float cx = W * 0.5f;
        Design.mid(g, "خلصت العالم " + Design.ar(w + 1), cx, H * 0.300f, Design.h1(W), Design.TXT, true);
        Design.mid(g, Levels.WORLD_NAMES[w], cx, H * 0.350f, Design.titleSize(W) * 0.8f, a, true);
        Renderer.stars(g, cx, H * 0.430f, W * 0.036f, W * 0.095f, Math.min(3, Math.round(app.prog.starsInWorld(w) / (float) Levels.PER_WORLD)), 3, Design.GOLD);
        Design.mid(g, Design.ar(app.prog.starsInWorld(w)) + " من " + Design.ar(Levels.PER_WORLD * 3) + " نجمة",
                cx, H * 0.490f, Design.body(W), Design.TXT2, false);
        if (w + 1 < Levels.WORLD_NAMES.length) {
            Design.mid(g, "التالي: " + Levels.WORLD_NAMES[w + 1], cx, H * 0.560f, Design.h2(W), Design.TXT, true);
            Design.mid(g, Levels.WORLD_NOTES[w + 1], cx, H * 0.600f, Design.small(W), Design.TXT2, false);
        } else {
            Design.mid(g, "باقي التحديات اليومية", cx, H * 0.570f, Design.h2(W), Design.TXT2, false);
        }
        Renderer.pill(g, app.lay.at(Hot.NEXT), w + 1 < Levels.WORLD_NAMES.length ? "العالم التالي" : "تمام", 0, a,
                app.pressed == Hot.NEXT && app.pressedT > 0, W);
        Renderer.pill(g, app.lay.at(Hot.MAP_BTN), "الخريطة", 1, a, app.pressed == Hot.MAP_BTN && app.pressedT > 0, W);
    }

    // ---------------- game finished ----------------

    static void end(Gfx g, App app, float W, float H) {
        int a = app.accentA();
        sheet(g, W, H, H * 0.300f, H * 0.800f, a);
        float cx = W * 0.5f;
        Design.trophyIcon(g, cx, H * 0.372f, W * 0.075f, Design.GOLD);
        Design.mid(g, "خلصت توأم", cx, H * 0.452f, Design.h1(W) * 1.1f, Design.TXT, true);
        Design.mid(g, "٥٠ مرحلة · ٥ عوالم", cx, H * 0.494f, Design.body(W), Design.TXT2, false);
        Design.star(g, cx - W * 0.14f, H * 0.570f, W * 0.034f, Design.GOLD);
        Design.mid(g, Design.ar(app.prog.stars()), cx + W * 0.02f, H * 0.570f, Design.h1(W), Design.TXT, true);
        Design.mid(g, "من " + Design.ar(Levels.ALL.length * 3) + " نجمة", cx, H * 0.620f, Design.small(W), Design.TXT2, false);
        Renderer.pill(g, app.lay.at(Hot.MAP_BTN), "الخريطة", 0, a, app.pressed == Hot.MAP_BTN && app.pressedT > 0, W);
    }

    // ---------------- confirm reset ----------------

    static void reset(Gfx g, App app, float W, float H) {
        sheet(g, W, H, H * 0.400f, H * 0.650f, Design.RED);
        float cx = W * 0.5f;
        Design.mid(g, "تصفير كل التقدم؟", cx, H * 0.465f, Design.h1(W) * 1.05f, Design.TXT, true);
        Renderer.wrapRight(g, "رح تخسر المراحل والنجوم والأوقات والتحديات. ما في رجعة.",
                W * 0.89f, H * 0.505f, Design.small(W), Design.TXT2, W * 0.72f, H * 0.030f);
        Renderer.pill(g, app.lay.at(Hot.RESET_YES), "نعم، صفّر", 3, Design.RED, app.pressed == Hot.RESET_YES && app.pressedT > 0, W);
        Renderer.pill(g, app.lay.at(Hot.RESET_NO), "إلغاء", 1, Design.RED, app.pressed == Hot.RESET_NO && app.pressedT > 0, W);
    }

    // ---------------- stuck ----------------

    static void stuck(Gfx g, App app, float W, float H) {
        int a = app.accentA();
        sheet(g, W, H, H * 0.400f, H * 0.690f, a);
        float cx = W * 0.5f;
        Design.mid(g, "المرحلة صعبة؟", cx, H * 0.462f, Design.h1(W) * 1.02f, Design.TXT, true);
        Renderer.wrapRight(g, "جرّب تمشي عالفتحة اليمين أول، وارجع للثانية بعد ما تعدّي القضيب. الأرضية ما بتستنى.",
                W * 0.89f, H * 0.505f, Design.small(W), Design.TXT2, W * 0.72f, H * 0.030f);
        Renderer.pill(g, app.lay.at(Hot.RETRY), "أعد المحاولة", 0, a, app.pressed == Hot.RETRY && app.pressedT > 0, W);
        Renderer.pill(g, app.lay.at(Hot.MAP_BTN), "الخريطة", 1, a, app.pressed == Hot.MAP_BTN && app.pressedT > 0, W);
    }
}
