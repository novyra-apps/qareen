package app.novyra.tawam;

/** Off-device test suite: every level, every mission, every screen transition, the save file,
 *  the unlock rules and the challenges. */
public class TestAll {

    static final int W = 1080, H = 2340;
    static int fails = 0, checks = 0;

    static void check(String name, boolean ok, String detail) {
        checks++;
        if (!ok) fails++;
        System.out.println((ok ? "  PASS  " : "  FAIL  ") + name + (detail == null || detail.isEmpty() ? "" : "  " + detail));
    }

    static final int NU = 61, NV = 121, NT = 420;
    static final float DT = 0.05f, MAXU = 1.4f, MAXV = 0.9f;

    static int iu(float u, Sim s) { return Math.round((u - s.uMin) / (s.uMax - s.uMin) * (NU - 1)); }
    static int iv(float v, Sim s) { return Math.round((v - s.vMin) / (s.vMax - s.vMin) * (NV - 1)); }
    static float uOf(int i, Sim s) { return s.uMin + (s.uMax - s.uMin) * i / (NU - 1f); }
    static float vOf(int j, Sim s) { return s.vMin + (s.vMax - s.vMin) * j / (NV - 1f); }

    static float[][] route(Sim base, float su, float sv, boolean wantKey, boolean keyState) {
        // a two-segment level is twice the climb, so the search gets twice the horizon
        final int NT2 = Math.round(NT * (base.worldH / Levels.LVH));
        Sim p = base.copy();
        p.r = base.r + 16f;
        p.hasKey = keyState;
        Levels.Lv lv = Levels.ALL[base.level];
        boolean[] free = new boolean[NU * NV * NT2];
        for (int t = 0; t < NT2; t++) {
            p.time = t * DT;
            float floorV = -0.30f + lv.chase * p.chaseScale * (t * DT) + 0.04f;
            for (int i = 0; i < NU; i++) {
                p.u = uOf(i, base);
                for (int j = 0; j < NV; j++) {
                    p.v = vOf(j, base);
                    free[(t * NU + i) * NV + j] = p.v > floorV && !p.hit();
                }
            }
        }
        int[] parent = new int[NU * NV * NT2];
        java.util.Arrays.fill(parent, -2);
        int si = iu(su, base), sj = iv(sv, base);
        if (!free[si * NV + sj]) {
            int best = -1, bestD = 1 << 30;
            for (int i = 0; i < NU; i++) for (int j = 0; j < NV; j++) {
                if (!free[i * NV + j]) continue;
                int d = (i - si) * (i - si) + (j - sj) * (j - sj);
                if (d < bestD) { bestD = d; best = i * NV + j; }
            }
            if (best < 0 || bestD > 400) return null;
            si = best / NV; sj = best % NV;
        }
        int[] q = new int[NU * NV * NT2];
        int head = 0, tail = 0;
        int start = si * NV + sj;
        q[tail++] = start;
        parent[start] = -1;
        int goal = -1;
        int maxDu = Math.max(1, Math.round(MAXU * DT / ((base.uMax - base.uMin) / (NU - 1f))));
        int maxDv = Math.max(1, Math.round(MAXV * DT / ((base.vMax - base.vMin) / (NV - 1f))));
        while (head < tail) {
            int cur = q[head++];
            int t = cur / (NU * NV), rest = cur % (NU * NV), i = rest / NV, j = rest % NV;
            if (wantKey) {
                if (Math.abs(uOf(i, base) - lv.keyU) <= 0.035f && Math.abs(vOf(j, base) - lv.keyV) <= 0.035f) { goal = cur; break; }
            } else if (j >= NV - 1 && Math.abs(uOf(i, base) - lv.doorU) <= lv.doorHalf) { goal = cur; break; }
            if (t + 1 >= NT2) continue;
            for (int di = -maxDu; di <= maxDu; di++) {
                int a2 = i + di;
                if (a2 < 0 || a2 >= NU) continue;
                for (int dj = -maxDv; dj <= maxDv; dj++) {
                    int b2 = j + dj;
                    if (b2 < 0 || b2 >= NV) continue;
                    int nxt = ((t + 1) * NU + a2) * NV + b2;
                    if (parent[nxt] != -2 || !free[nxt]) continue;
                    if (t + 2 < NT2 && !free[((t + 2) * NU + a2) * NV + b2]) continue;
                    boolean segOk = true;
                    p.time = (t + 1) * DT;
                    float u0 = uOf(i, base), v0 = vOf(j, base), u1 = uOf(a2, base), v1 = vOf(b2, base);
                    for (int f = 1; f <= 3; f++) {
                        float fr = f / 3f;
                        p.u = u0 + (u1 - u0) * fr;
                        p.v = v0 + (v1 - v0) * fr;
                        if (p.v <= -0.30f + lv.chase * p.chaseScale * ((t + 1) * DT) + 0.04f || p.hit()) { segOk = false; break; }
                    }
                    if (!segOk) continue;
                    parent[nxt] = cur;
                    q[tail++] = nxt;
                }
            }
        }
        if (goal < 0) return null;
        int n = 0;
        for (int c = goal; c != -1; c = parent[c]) n++;
        float[][] path = new float[n][];
        int c = goal;
        for (int k = n - 1; k >= 0; k--) {
            int t = c / (NU * NV), rest = c % (NU * NV), i = rest / NV, j = rest % NV;
            path[k] = new float[]{uOf(i, base), vOf(j, base)};
            c = parent[c];
        }
        return path;
    }

    static int carrot(float[][] path, Sim s, float ahead) {
        float bestD = 1e18f;
        int bestSeg = 0;
        float bestT = 0f;
        for (int i = 0; i < path.length - 1; i++) {
            float ax = path[i][0], ay = path[i][1], bx = path[i + 1][0], by = path[i + 1][1];
            float vx = bx - ax, vy = by - ay;
            float len2 = vx * vx + vy * vy;
            float t = len2 <= 1e-6f ? 0f : ((s.u - ax) * vx + (s.v - ay) * vy) / len2;
            if (t < 0f) t = 0f;
            if (t > 1f) t = 1f;
            float qx = ax + vx * t, qy = ay + vy * t;
            float d = (s.u - qx) * (s.u - qx) + (s.v - qy) * (s.v - qy);
            if (d < bestD) { bestD = d; bestSeg = i; bestT = t; }
        }
        float acc = 0f;
        int i = bestSeg;
        while (i < path.length - 1) {
            float ax = path[i][0], ay = path[i][1], bx = path[i + 1][0], by = path[i + 1][1];
            float segLen = (float) Math.hypot((bx - ax) * s.halfW, (by - ay) * s.fieldH);
            float remain = segLen * (1f - bestT);
            if (acc + remain >= ahead) return i + 1;
            acc += remain;
            bestT = 0f;
            i++;
        }
        return path.length - 1;
    }

    static boolean play(App app, int lvl, float[][] path, float[] outTime) {
        app.challengeMode = false;
        app.startLevel(lvl);
        Sim s = app.sim;
        for (int attempt = 0; attempt < 8; attempt++) {
            float fx = W * 0.5f, fy = H * 0.5f;
            app.down(fx, fy);
            int step = 0, total = 0;
            int deaths = s.deaths;
            while (total < Math.round(60 * 60 * (s.worldH / Levels.LVH))) {
                total++;
                if (app.ui.overlay == Ui.OV_CLEAR) { outTime[0] = app.clearTime; app.up(); return true; }
                if (s.deaths != deaths) {
                    // died: the level holds until the retry pill is pressed, then the route
                    // starts again from the bottom
                    deaths = s.deaths;
                    step = 0;
                    app.up();
                    tapHot(app, Hot.RETRY_NOW);
                    // the thumb stays where it was: a player does not move it to press a
                    // full-width button that is already under the finger
                    app.down(fx, fy);
                }
                int kc = carrot(path, s, W * 0.045f);
                int k = kc;
                float du = path[k][0] - s.tu, dv = path[k][1] - s.tv;
                float cap = 0.030f;
                if (du > cap) du = cap; else if (du < -cap) du = -cap;
                if (dv > cap) dv = cap; else if (dv < -cap) dv = -cap;
                fx += du * s.halfW / Sim.SENS * (s.mirror ? -1f : 1f);
                fy += -dv * s.fieldH / Sim.SENS;
                app.move(fx, fy);
                app.update(1f / 60f);
                step++;
            }
        }
        outTime[0] = 0f;
        return false;
    }

    static void tapHot(App app, int id) {
        float[] r = app.lay.at(id);
        if (r == null) throw new IllegalStateException("no hotspot " + id);
        app.tap((r[0] + r[2]) * 0.5f, (r[1] + r[3]) * 0.5f);
    }

    static boolean hasHot(App app, int id) { return app.lay.at(id) != null; }

    static void forceClear(App app) {
        Sim s = app.sim;
        Levels.Lv lv = Levels.ALL[s.level];
        s.hasKey = true;
        s.u = lv.doorU; s.tu = lv.doorU;
        s.v = Levels.LVH * 0.985f; s.tv = Levels.LVH * 0.99f;
        app.update(1f / 60f);
    }

    public static void main(String[] args) {
        System.out.println("== layout: every screen and sheet fits, no two buttons overlap ==");
        App app = new App();
        app.layout(W, H);
        int[][] screens = {
            {Ui.HOME, Ui.OV_NONE}, {Ui.MAP, Ui.OV_NONE}, {Ui.CHAL, Ui.OV_NONE}, {Ui.SET, Ui.OV_NONE},
            {Ui.HELP, Ui.OV_NONE}, {Ui.PLAY, Ui.OV_NONE}, {Ui.MAP, Ui.OV_INFO}, {Ui.PLAY, Ui.OV_PAUSE},
            {Ui.PLAY, Ui.OV_CLEAR}, {Ui.PLAY, Ui.OV_WORLD}, {Ui.PLAY, Ui.OV_END}, {Ui.SET, Ui.OV_RESET}
        };
        for (int[] sc : screens) {
            app.ui.screen = sc[0];
            app.ui.overlay = sc[1];
            app.lay.build(app.ui, W, H);
            int bad = 0, over = 0, n = 0;
            float[][] act = app.ui.overlay == Ui.OV_NONE ? app.lay.base : app.lay.ov;
            for (int i = 1; i < Lay.N; i++) {
                float[] a = act[i];
                if (a == null) continue;
                n++;
                if (a[0] < -1 || a[1] < -1 || a[2] > W + 1 || a[3] > H + 1 || a[2] - a[0] < 20 || a[3] - a[1] < 20) bad++;
                for (int j = i + 1; j < Lay.N; j++) {
                    float[] b = act[j];
                    if (b == null) continue;
                    if (a[0] < b[2] - 2 && b[0] < a[2] - 2 && a[1] < b[3] - 2 && b[1] < a[3] - 2) over++;
                }
            }
            check("screen " + sc[0] + "/" + sc[1] + " layout", bad == 0 && over == 0 && n > 0,
                    n + " buttons, " + bad + " out of bounds, " + over + " overlaps");
        }

        System.out.println("== flow: home -> map -> briefing -> play -> pause -> result -> world -> end ==");
        app = new App();
        app.layout(W, H);
        check("starts on home", app.ui.screen == Ui.HOME && app.ui.overlay == Ui.OV_NONE, "");
        tapHot(app, Hot.HERO);
        check("continue opens the level briefing", app.ui.overlay == Ui.OV_INFO && app.ui.level == 0, "level " + (app.ui.level + 1));
        check("briefing shows a start button", hasHot(app, Hot.START), "");
        tapHot(app, Hot.CLOSE);
        check("close returns without starting", app.ui.overlay == Ui.OV_NONE && app.ui.screen == Ui.HOME, "");
        tapHot(app, Hot.TILE_MAP);
        check("map opens on the current world", app.ui.screen == Ui.MAP && app.ui.world == 0, "");
        tapHot(app, Hot.NODE0 + 1);
        check("a locked level cannot be opened", app.ui.overlay == Ui.OV_NONE && app.toast != null, "");
        tapHot(app, Hot.NODE0);
        check("level 1 opens its briefing", app.ui.overlay == Ui.OV_INFO && app.ui.level == 0, "");
        tapHot(app, Hot.START);
        check("start enters play", app.ui.screen == Ui.PLAY && app.ui.overlay == Ui.OV_NONE && app.sim.level == 0, "");
        tapHot(app, Hot.PAUSE);
        check("pause opens", app.ui.overlay == Ui.OV_PAUSE, "");
        tapHot(app, Hot.RESUME);
        check("resume closes", app.ui.overlay == Ui.OV_NONE, "");
        tapHot(app, Hot.PAUSE);
        tapHot(app, Hot.RESTART);
        check("restart puts the run back at the start", app.sim.time < 0.1f && app.sim.state == Sim.PLAY, "");
        forceClear(app);
        check("reaching the doors opens the result card", app.ui.overlay == Ui.OV_CLEAR, "");
        check("result card has next, retry and map", hasHot(app, Hot.NEXT) && hasHot(app, Hot.RETRY) && hasHot(app, Hot.MAP_BTN), "");
        check("level 1 is saved as cleared", app.prog.isCleared(0) && app.prog.isUnlocked(1), "");
        tapHot(app, Hot.NEXT);
        check("next starts level 2", app.sim.level == 1 && app.ui.overlay == Ui.OV_NONE, "");
        app.startLevel(9);
        forceClear(app);
        tapHot(app, Hot.NEXT);
        check("finishing a world shows the world card", app.ui.overlay == Ui.OV_WORLD, "");
        tapHot(app, Hot.NEXT);
        check("world card continues into the next world", app.sim.level == 10 && app.ui.screen == Ui.PLAY, "");
        app.startLevel(49);
        forceClear(app);
        tapHot(app, Hot.NEXT);
        check("finishing level 50 shows the ending", app.ui.overlay == Ui.OV_END, "");
        tapHot(app, Hot.MAP_BTN);
        check("ending returns to the map", app.ui.screen == Ui.MAP && app.ui.overlay == Ui.OV_NONE, "");

        System.out.println("== flow: settings, themes, reset ==");
        app = new App();
        app.layout(W, H);
        app.ui.screen = Ui.SET;
        app.lay.build(app.ui, W, H);
        boolean before = app.prog.sound;
        tapHot(app, Hot.SOUND);
        check("sound toggles", app.prog.sound != before, "");
        tapHot(app, Hot.HAPTICS);
        check("haptics toggle", !app.prog.haptics, "");
        tapHot(app, Hot.THEME0 + 1);
        check("a locked theme refuses and explains", app.prog.theme == 0 && app.toast != null, "");
        for (int i = 0; i < 4; i++) { app.prog.markCleared(i); app.prog.set(i, Missions.SHARDS); app.prog.set(i, Missions.NODEATH); }
        app.lay.build(app.ui, W, H);
        tapHot(app, Hot.THEME0 + 1);
        check("theme 2 opens at 8 stars", app.prog.theme == 1, "stars=" + app.prog.stars());
        tapHot(app, Hot.RESET);
        check("reset asks first", app.ui.overlay == Ui.OV_RESET, "");
        tapHot(app, Hot.RESET_NO);
        check("cancel keeps the save", app.prog.clearedCount() == 4 && app.ui.overlay == Ui.OV_NONE, "");
        tapHot(app, Hot.RESET);
        tapHot(app, Hot.RESET_YES);
        check("confirm wipes progress", app.prog.clearedCount() == 0 && app.prog.stars() == 0 && app.ui.screen == Ui.HOME, "");

        System.out.println("== save / resume across a restart ==");
        App a1 = new App();
        a1.layout(W, H);
        for (int i = 0; i < 17; i++) a1.prog.markCleared(i);
        a1.prog.set(3, Missions.SHARDS);
        a1.prog.set(3, Missions.TIME);
        a1.prog.best[3] = 21.4f;
        a1.prog.shards[3] = 3;
        a1.prog.theme = 2;
        a1.prog.sound = false;
        a1.prog.challengeDoneAdd("d100i0", 100);
        a1.prog.challengeStreak = 3;
        a1.prog.lastLevel = 17;
        String saved = a1.save();
        App a2 = new App();
        a2.layout(W, H);
        a2.load(saved);
        check("cleared levels survive a restart", a2.prog.clearedCount() == 17 && a2.prog.isCleared(16), "");
        check("missions survive", a2.prog.starsOf(3) == 2 && a2.prog.has(3, Missions.TIME), "");
        check("best time survives", Math.abs(a2.prog.best[3] - 21.4f) < 0.02f, "" + a2.prog.best[3]);
        check("theme and sound survive", a2.prog.theme == 2 && !a2.prog.sound, "");
        check("challenge record survives", a2.prog.challengeDone("d100i0") && a2.prog.challengeStreak == 3, "");
        check("resume points at the right level", a2.prog.nextLevel() == 17, "" + a2.prog.nextLevel());
        check("save is a single line", saved.indexOf('\n') < 0, saved.length() + " chars");
        Progress corrupt = new Progress();
        corrupt.load("v2;c=oops;t=bad;ch=;zz=1");
        check("a corrupt save does not crash the game", corrupt.cleared == 0 && corrupt.best[0] == 0f, "");

        System.out.println("== challenges: deterministic, applicable, honest ==");
        Progress p = new Progress();
        for (int i = 0; i < 20; i++) p.markCleared(i);
        Challenge.C[] d1 = Challenge.daily(p, 20000);
        Challenge.C[] d2 = Challenge.daily(p, 20000);
        boolean same = true;
        for (int i = 0; i < 3; i++) same &= d1[i].level == d2[i].level && d1[i].twist == d2[i].twist && d1[i].goal == d2[i].goal;
        check("same day gives the same three challenges", same, "");
        boolean differ = false;
        Challenge.C[] d3 = Challenge.daily(p, 20001);
        for (int i = 0; i < 3; i++) differ |= d1[i].level != d3[i].level || d1[i].twist != d3[i].twist;
        check("a new day gives a new set", differ, "");
        boolean inRange = true, unlocked = true;
        for (int day = 20000; day < 20060; day++) {
            Challenge.C[] d = Challenge.daily(p, day);
            for (int i = 0; i < 3; i++) {
                inRange &= d[i].level >= 0 && d[i].level < Levels.ALL.length;
                unlocked &= p.isUnlocked(d[i].level);
            }
        }
        check("challenge levels are always in range and open", inRange && unlocked, "");
        Sim s = new Sim();
        s.layout(W, H);
        Challenge.C fast = new Challenge.C();
        fast.twist = Challenge.TW_FAST;
        Challenge.apply(s, fast);
        check("a fast challenge speeds the hazards", s.hazardScale > 1f, "" + s.hazardScale);
        Challenge.C mir = new Challenge.C();
        mir.twist = Challenge.TW_MIRROR;
        Challenge.apply(s, mir);
        check("a mirror challenge flips the drag", s.mirror, "");
        float u0 = s.u;
        s.drag(100f, 0f);
        check("sim still reports the drag it is given", s.tu > u0, "");
        Challenge.C calm = new Challenge.C();
        calm.twist = Challenge.TW_CALM;
        Challenge.apply(s, calm);
        check("a calm challenge stops the rising floor", s.chaseScale == 0f, "");
        Challenge.C goal = new Challenge.C();
        goal.goal = Challenge.GO_TIME;
        goal.t = 12f;
        check("a time goal is judged on the real time", !Challenge.done(goal, 3, 13f, 0) && Challenge.done(goal, 0, 11f, 2), "");

        System.out.println("== touch: the mirror flag inverts the finger ==");
        App ta = new App();
        ta.layout(W, H);
        ta.startLevel(0);
        float uBefore = ta.sim.u;
        ta.down(W * 0.5f, H * 0.5f);
        ta.move(W * 0.5f + 120f, H * 0.5f);
        ta.up();
        check("plain drag right pushes u up", ta.sim.tu > uBefore, String.format("%.3f", ta.sim.tu));
        ta.startLevel(0);
        ta.sim.mirror = true;
        uBefore = ta.sim.u;
        ta.down(W * 0.5f, H * 0.5f);
        ta.move(W * 0.5f + 120f, H * 0.5f);
        ta.up();
        check("mirrored drag right pushes u down", ta.sim.tu < uBefore, String.format("%.3f", ta.sim.tu));

        System.out.println("== every level: route, playthrough through the real touch code, missions ==");
        int routed = 0, cleared = 0, goalOk = 0;
        float worst = 0f;
        StringBuilder slow = new StringBuilder();
        for (int l = 0; l < Levels.ALL.length; l++) {
            Sim s0 = new Sim();
            s0.layout(W, H);
            s0.level = l;
            s0.respawn();
            Levels.Lv lv = Levels.ALL[l];
            float[][] path;
            if (lv.hasKey()) {
                float[][] p1 = route(s0, Sim.START_U, Sim.START_V, true, false);
                float[][] p2 = p1 == null ? null : route(s0, lv.keyU, lv.keyV, false, true);
                if (p1 == null || p2 == null) path = null;
                else {
                    path = new float[p1.length + p2.length - 1][];
                    System.arraycopy(p1, 0, path, 0, p1.length);
                    System.arraycopy(p2, 1, path, p1.length, p2.length - 1);
                }
            } else {
                path = route(s0, Sim.START_U, Sim.START_V, false, false);
            }
            if (path == null) {
                check("level " + (l + 1) + " has a route", false, "NO ROUTE");
                continue;
            }
            routed++;
            App ga = new App();
            ga.layout(W, H);
            float[] t = new float[1];
            boolean ok = play(ga, l, path, t);
            if (!ok) {
                check("level " + (l + 1) + " can be played to the doors", false, "");
                continue;
            }
            cleared++;
            boolean missionsMatch = true;
            for (int k = 0; k < 3; k++) {
                boolean expect = Missions.met(k, l, ga.clearShards, ga.clearTime, ga.clearDeaths);
                missionsMatch &= expect == ga.missionNow[k];
            }
            if (!missionsMatch) check("level " + (l + 1) + " missions match the run", false, "");
            if (!ga.prog.isCleared(l)) check("level " + (l + 1) + " is recorded as cleared", false, "");
            if (ga.clearTime <= Missions.goal(l)) goalOk++;
            else slow.append(l + 1).append("(").append(String.format("%.1f", ga.clearTime)).append(">").append(String.format("%.1f", Missions.goal(l))).append(") ");
            if (ga.clearTime > worst) worst = ga.clearTime;
        }
        check("all 50 levels have a timed route", routed == Levels.ALL.length, routed + "/50");
        check("all 50 levels are playable through App.down/move", cleared == Levels.ALL.length, cleared + "/50");
        check("the time mission is reachable on every level", goalOk == Levels.ALL.length,
                goalOk + "/50; over goal: " + (slow.length() == 0 ? "none" : slow.toString()));
        System.out.println("  slowest scripted run: " + String.format("%.1fs", worst));

        System.out.println("== content sanity ==");
        int shardBad = 0, parBad = 0;
        for (int l = 0; l < Levels.ALL.length; l++) {
            Levels.Lv lv = Levels.ALL[l];
            if (lv.shU.length != 3) shardBad++;
            for (int i = 0; i < lv.shU.length; i++) {
                if (lv.shU[i] < 0f || lv.shU[i] > 1f || lv.shV[i] < 0f || lv.shV[i] > Levels.LVH) shardBad++;
            }
            if (Missions.goal(l) < lv.par * 2f || Missions.goal(l) > lv.par * 14f) parBad++;
        }
        check("every level has three shards inside the field", shardBad == 0, "" + shardBad);
        check("every time goal sits in a sane band around par", parBad == 0, "" + parBad);
        check("five worlds of ten", Levels.ALL.length == 50 && Levels.PER_WORLD == 10, "");

        System.out.println();
        System.out.println(checks + " checks, " + fails + " failures");
        System.out.println(fails == 0 ? "ALL TESTS PASSED" : "TESTS FAILED");
        if (fails > 0) System.exit(1);
    }
}
