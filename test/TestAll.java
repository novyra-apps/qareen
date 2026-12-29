package app.novyra.tawam;

/** Off-device test suite: every level, every mission, every screen transition, the save file,
 *  the unlock rules and the challenges. */
public class TestAll {

    static final int W = 1080, H = 2340;
    static int fails = 0, checks = 0;

    /** Only the level section, for a slice of levels, so a slow suite can be run in pieces. */
    static void playRange(String[] args) {
        System.out.println("== levels " + (Integer.parseInt(args[0]) + 1) + ".." + args[1] + ": route and playthrough ==");
        int from = Integer.parseInt(args[0]), to = Integer.parseInt(args[1]);
        int routed = 0, cleared = 0, dragToo = 0;
        StringBuilder stuck = new StringBuilder();
        for (int l = from; l < to; l++) {
            Sim s0 = new Sim();
            s0.layout(W, H);
            s0.setLevel(l);
            Levels.Lv lv = Levels.ALL[l];
            float[][] path;
            if (lv.hasKey()) {
                float[][] p1 = routeAuto(s0, Sim.START_U, Sim.START_V, true, false);
                float[][] p2 = p1 == null ? null : routeToDoors(s0, lv.keyU, lv.keyV);
                if (p1 == null || p2 == null) path = null;
                else {
                    path = new float[p1.length + p2.length - 1][];
                    System.arraycopy(p1, 0, path, 0, p1.length);
                    System.arraycopy(p2, 1, path, p1.length, p2.length - 1);
                }
            } else {
                path = routeAuto(s0, Sim.START_U, Sim.START_V, false, false);
            }
            if (path == null) { check("level " + (l + 1) + " has a route", false, "NO ROUTE"); continue; }
            routed++;
            App ga = new App();
            ga.layout(W, H);
            float[] t = new float[1];
            boolean ok = play(ga, l, path, t);
            if (!ok) {
                App gd = new App();
                gd.layout(W, H);
                boolean okDrag = play(gd, l, path, t);
                if (okDrag) dragToo++;
                stuck.append(l + 1).append(okDrag ? "(drag ok) " : "(both) ");
                check("level " + (l + 1) + " can be played to the doors", false, "the drag run failed");
                continue;
            }
            cleared++;
            if (ga.clearTime <= Missions.goal(l)) System.out.println("  PASS  level " + (l + 1) + " cleared in " + String.format("%.1f", ga.clearTime) + "s of " + String.format("%.1f", Missions.goal(l)));
            else System.out.println("  note  level " + (l + 1) + " cleared in " + String.format("%.1f", ga.clearTime) + "s, over the " + String.format("%.1f", Missions.goal(l)) + " goal");
        }
        check("levels " + (from + 1) + ".." + to + " have a route", routed == to - from, routed + "/" + (to - from));
        check("levels " + (from + 1) + ".." + to + " are playable", cleared == to - from,
                cleared + "/" + (to - from) + (stuck.length() == 0 ? "" : "; failed: " + stuck + "; drag clears " + dragToo + " of them"));
        System.out.println(checks + " checks, " + fails + " failures");
        if (fails > 0) System.exit(1);
    }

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

    /** The margin the route search gives the pair over its real radius. A plan with margin is a
     *  safer plan, but the key of a long level is placed close to a hazard on purpose: with the full
     *  margin that cell reads as blocked and the whole level looks unreachable. So the search tries
     *  the comfortable margin first and only relaxes it when it has to (see routeAuto). */
    static final float[] PADS = {30f, 14f, 6f, 0f};

    static float[][] route(Sim base, float su, float sv, boolean wantKey, boolean keyState) {
        return route(base, su, sv, wantKey, keyState, 30f, 0f);
    }

    static float[][] route(Sim base, float su, float sv, boolean wantKey, boolean keyState, float pad) {
        return route(base, su, sv, wantKey, keyState, pad, 0f);
    }

    /** The route at the first margin that finds one, and the margin it took. */
    static float[][] routeAuto(Sim base, float su, float sv, boolean wantKey, boolean keyState) {
        return routeAuto(base, su, sv, wantKey, keyState, 0f);
    }

    /** The route at the first margin that finds one. t0 is the run clock the level is already at
     *  (the second phase of a key level is planned the moment the key is taken, not at the start),
     *  because every moving hazard is where the run clock says it is, not where a plan-local clock
     *  would put it. */
    /** The margin that last found a route: the next search on the same level starts there instead of
     *  paying for the comfortable margins again (a long level's search is seconds, not milliseconds). */
    static float lastPad = PADS[0];

    static float[][] routeAuto(Sim base, float su, float sv, boolean wantKey, boolean keyState, float t0) {
        float[] order = new float[PADS.length];
        order[0] = lastPad;
        int n = 1;
        for (float pad : PADS) if (pad != lastPad) order[n++] = pad;
        for (int k = 0; k < n; k++) {
            float pad = order[k];
            float[][] r = route(base, su, sv, wantKey, keyState, pad, t0);
            if (r != null) { lastPad = pad; return r; }
        }
        return null;
    }

    static float[][] route(Sim base, float su, float sv, boolean wantKey, boolean keyState, float pad, float t0) {
        // a two-segment level is twice the climb, so the search gets twice the horizon
        // A long level needs more time than a short one, but not one horizon per segment: the pair
        // climbs the whole three-segment floor in about ten seconds, so two horizons is already
        // generous, and the search space is the price of every extra step.
        final int NT2 = Math.round(NT * Math.min(2f, base.worldH / Levels.LVH));
        Sim p = base.copy();
        p.r = base.r + pad;
        p.hasKey = keyState;
        Levels.Lv lv = Levels.ALL[base.level];
        // Cheap first pass: if the key's own cell is never free at any moment, no search will find
        // it, and a failed search costs a full sweep of the space (seconds on a long level). This
        // makes trying a tighter margin almost free.
        if (wantKey) {
            boolean any = false;
            for (int t = 0; t < NT2 && !any; t++) {
                p.time = t0 + t * DT;
                float floorV = -0.30f + lv.chase * p.chaseScale * (t * DT) + 0.04f;
                p.wallSolid = p.mech == Mechanic.WALL && ((t0 + t * DT) % 4.4f) >= 2.6f;
                for (int i = 0; i < NU && !any; i++) {
                    float u = uOf(i, base);
                    if (Math.abs(u - lv.keyU) > 0.060f) continue;
                    for (int j = 0; j < NV && !any; j++) {
                        float v = vOf(j, base);
                        if (Math.abs(v - lv.keyV) > 0.055f) continue;
                        p.u = u; p.v = v;
                        if (v > floorV && !p.blocked()) any = true;
                    }
                }
            }
            if (!any) return null;
        }
        boolean[] free = new boolean[NU * NV * NT2];
        for (int t = 0; t < NT2; t++) {
            p.time = t0 + t * DT;
            float floorV = -0.30f + lv.chase * p.chaseScale * (t * DT) + 0.04f;
            // the wall keeps its own clock, and it kills while it is closed: the plan has to know
            p.wallSolid = p.mech == Mechanic.WALL && ((t0 + t * DT) % 4.4f) >= 2.6f;
            for (int i = 0; i < NU; i++) {
                p.u = uOf(i, base);
                for (int j = 0; j < NV; j++) {
                    p.v = vOf(j, base);
                    free[(t * NU + i) * NV + j] = p.v > floorV && !p.blocked();
                }
            }
        }
        int[] parent = new int[NU * NV * NT2];
        java.util.Arrays.fill(parent, -2);
        int si = iu(su, base), sj = iv(sv, base);
        if (si < 0) si = 0; else if (si >= NU) si = NU - 1;
        if (sj < 0) sj = 0; else if (sj >= NV) sj = NV - 1;
        // The search starts where the pair actually is, even when that exact grid cell reads as
        // blocked: the grid is coarse (0.075 of the field between rows, about 140 px), and a pair
        // standing in the gap between two hazards can sit in a cell the grid calls occupied. Moving
        // the start to a neighbouring cell made the plan describe a way from somewhere the pair was
        // not, and the bot walked into the hazard it was standing next to.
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
                // the game itself picks the key up from this far away (Sim.pickups), so the plan may
                // aim at that same window instead of squeezing into the exact cell
                if (Math.abs(uOf(i, base) - lv.keyU) <= 0.060f && Math.abs(vOf(j, base) - lv.keyV) <= 0.055f) { goal = cur; break; }
            } else if (j >= NV - 1) {
                p.time = t0 + t * DT;
                if (Math.abs(uOf(i, base) - p.doorU()) <= lv.doorHalf) { goal = cur; break; }
            }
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
                    p.time = t0 + (t + 1) * DT;
                    p.wallSolid = p.mech == Mechanic.WALL && ((t0 + (t + 1) * DT) % 4.4f) >= 2.6f;
                    float u0 = uOf(i, base), v0 = vOf(j, base), u1 = uOf(a2, base), v1 = vOf(b2, base);
                    for (int f = 1; f <= 6; f++) {
                        float fr = f / 6f;
                        p.u = u0 + (u1 - u0) * fr;
                        p.v = v0 + (v1 - v0) * fr;
                        if (p.v <= -0.30f + lv.chase * p.chaseScale * ((t + 1) * DT) + 0.04f || p.blocked()) { segOk = false; break; }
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
            // the plan's own clock for this node: the route is a route through time, and a moving
            // hazard is only where the plan says it is at the moment the plan gets there
            path[k] = new float[]{uOf(i, base), vOf(j, base), t0 + t * DT};
            c = parent[c];
        }
        return path;
    }

    /** True when the straight line from (ax,ay) to (bx,by) stays off the obstacles. */
    static boolean clearLine(Sim s, float ax, float ay, float bx, float by) {
        float su = s.u, sv = s.v;
        int n = 8 + (int) (Math.hypot((bx - ax) * s.halfW, (by - ay) * s.fieldH) / 6f);
        boolean ok = true;
        for (int i = 1; i <= n; i++) {
            float t = (float) i / n;
            s.u = ax + (bx - ax) * t;
            s.v = ay + (by - ay) * t;
            if (s.hit()) { ok = false; break; }
        }
        s.u = su;
        s.v = sv;
        return ok;
    }

    /** The carrot, pulled straight: the farthest path node the pair can see, so the bot does not cut a
     *  corner into an obstacle the way a fixed lookahead makes it do. */
    static int carrotSmooth(float[][] path, Sim s, float ahead) {
        int near = carrot(path, s, ahead);
        int far = near;
        float acc = 0f;
        for (int i = near; i < path.length && i < near + 24; i++) {
            acc += (float) Math.hypot((path[i][0] - s.u) * s.halfW, (path[i][1] - s.v) * s.fieldH);
            if (acc > ahead * 4f) break;
            if (clearLine(s, s.u, s.v, path[i][0], path[i][1])) far = i; else break;
        }
        return far;
    }

    static int carrot(float[][] path, Sim s, float ahead) {
        return carrot(path, s, ahead, 0);
    }

    /** The same, but only looking at the path from `from` on: the bot's target can only move up the
     *  route, never back down it. On a long level the way to the key and the way from the key to the
     *  doors run close together, and a global nearest-point search made the bot climb to the key, turn
     *  round, climb again and never arrive. */
    static int carrot(float[][] path, Sim s, float ahead, int from) {
        if (from >= path.length - 1) return path.length - 1;
        float bestD = 1e18f;
        int bestSeg = from;
        float bestT = 0f;
        for (int i = from; i < path.length - 1; i++) {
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

    /** Where on the route the pair is right now, used after a respawn (which can be at a checkpoint
     *  in the middle of a long level) so the bot rejoins the route there instead of at its start. */
    static int nearestIndex(float[][] path, Sim s) {
        float bestD = 1e18f;
        int bestSeg = 0;
        for (int i = 0; i < path.length - 1; i++) {
            float ax = path[i][0], ay = path[i][1], bx = path[i + 1][0], by = path[i + 1][1];
            float vx = bx - ax, vy = by - ay;
            float len2 = vx * vx + vy * vy;
            float t = len2 <= 1e-6f ? 0f : ((s.u - ax) * vx + (s.v - ay) * vy) / len2;
            if (t < 0f) t = 0f;
            if (t > 1f) t = 1f;
            float qx = ax + vx * t, qy = ay + vy * t;
            float d = (s.u - qx) * (s.u - qx) + (s.v - qy) * (s.v - qy);
            if (d < bestD) { bestD = d; bestSeg = i; }
        }
        return bestSeg;
    }

    static final boolean TRACE = System.getenv("TRACE") != null;

    /** True when the route just ahead runs through a hazard as the hazards stand right now.
     *  The plan is a route through time: it counted on a moving hazard being somewhere else when the
     *  pair gets there. A bot that is a little faster or slower than the plan walks into it, so it
     *  waits for the gap instead, the way a player does. */
    static boolean aheadBlocked(Sim s, float[][] path, int idx) {
        Sim p = s.copy();
        float u0 = s.u, v0 = s.v;
        int n = Math.min(path.length - 1, idx + 12);
        for (int i = idx + 1; i <= n; i++) {
            for (int f = 1; f <= 6; f++) {
                float fr = f / 3f;
                p.u = u0 + (path[i][0] - u0) * fr;
                p.v = v0 + (path[i][1] - v0) * fr;
                if (p.blocked()) return true;
            }
        }
        return false;
    }

    /** The way from the key to the doors. A key can sit inside the sweep of a moving hazard, so the
     *  first moment tried may be one where the pair is standing in it and cannot leave: the plan is
     *  tried again a few tenths of a second later, the way a player waits for the gap. */
    static float[][] routeToDoors(Sim s, float keyU, float keyV) {
        for (float t0 : new float[]{0f, 0.3f, 0.6f, 0.9f, 1.2f, 1.5f, 1.8f, 2.1f}) {
            float[][] r = routeAuto(s, keyU, keyV, false, true, t0);
            if (r != null) return r;
        }
        return null;
    }

    /** The plan from wherever the pair is now: to the key if the level has one and it is not in
     *  hand, otherwise to the doors. Used at the start, when the key is taken, and after a death. */
    static float[][] planFrom(Sim s, int lvl) {
        Levels.Lv lv = Levels.ALL[lvl];
        if (lv.hasKey() && !s.hasKey) return routeAuto(s, s.u, s.v, true, false, s.time);
        return routeAuto(s, s.u, s.v, false, s.hasKey, s.time);
    }

    static boolean play(App app, int lvl, float[][] path, float[] outTime) {
        final float[][] firstPath = path;
        app.challengeMode = false;
        app.startLevel(lvl);
        Sim s = app.sim;
        for (int attempt = 0; attempt < 2; attempt++) {
            long attT0 = System.currentTimeMillis();
            float fx = W * 0.5f, fy = H * 0.5f;
            app.down(fx, fy);
            int step = 0, total = 0, frame = 0;
            int idx = nearestIndex(path, s);
            float phaseT0 = 0f;
            boolean keyPhase = false, needPlan = false;
            int deaths = s.deaths;
            while (total < Math.round(60 * 60 * (s.worldH / Levels.LVH))) {
                total++;
                if (app.ui.overlay == Ui.OV_CLEAR) { outTime[0] = app.clearTime; app.up(); if (TRACE) System.out.println("    cleared lvl " + (lvl+1) + " attempt " + attempt + " in " + (System.currentTimeMillis() - attT0) + "ms"); return true; }
                if (TRACE && total % 600 == 0) System.out.println("    trace lvl " + (lvl+1) + " t=" + total + " v=" + String.format("%.2f", s.v) + " u=" + String.format("%.2f", s.u) + " idx=" + idx + " hasKey=" + s.hasKey + " chase=" + String.format("%.2f", s.chaseV));
                if (s.deaths != deaths) {
                    if (TRACE) System.out.println("    death lvl " + (lvl+1) + " t=" + total + " v=" + String.format("%.2f", s.v) + " u=" + String.format("%.2f", s.u) + " idx=" + idx + " hit=" + s.hit() + " chase=" + String.format("%.2f", s.chaseV));
                    // died: the level holds until the retry pill is pressed, then the route
                    // starts again from the bottom
                    deaths = s.deaths;
                    step = 0;
                    app.up();
                    tapHot(app, Hot.RETRY_NOW);
                    // the thumb stays where it was: a player does not move it to press a
                    // full-width button that is already under the finger
                    app.down(fx, fy);
                    frame = 0;
                    keyPhase = false;
                    phaseT0 = 0f;
                    needPlan = true;
                }
                // a player waits under the wall while it is closed instead of walking into it
                if (s.mech == Mechanic.WALL && s.wallSolid && s.v < s.wallV() && s.v > s.wallV() - 0.30f) {
                    app.move(W * 0.5f, H * 0.5f);
                    app.update(1f / 60f);
                    step++;
                    continue;
                }
                // the route index only moves forward, except when the pair is clearly behind it:
                // a respawn at the bottom of a long level (or at a checkpoint) puts it back there
                if (needPlan && s.state == Sim.PLAY) {
                    // back on the floor after a death: a checkpoint respawn starts in the middle of
                    // the level, so the plan has to start there too, on the run clock as it is now
                    needPlan = false;
                    float[][] np = planFrom(s, lvl);
                    if (TRACE) System.out.println("    replan-after-death lvl " + (lvl+1) + " from (" + String.format("%.2f,%.2f", s.u, s.v) + ") t=" + String.format("%.2f", s.time) + " -> " + (np == null ? "NULL" : np.length + " nodes"));
                    if (np != null) { path = np; idx = 0; }
                }
                if (!keyPhase && s.hasKey && Levels.ALL[lvl].hasKey()) {
                    // the key is in hand: plan the rest of the level from here, on the run clock, so
                    // every moving hazard is where the plan thinks it is
                    keyPhase = true;
                    phaseT0 = s.time;
                    float[][] p2 = routeAuto(s, s.u, s.v, false, true, s.time);
                    if (p2 != null) {
                        path = p2; idx = 0;
                        if (TRACE) {
                            StringBuilder b = new StringBuilder();
                            for (int q = 0; q < Math.min(6, p2.length); q++) b.append(String.format("(%.3f,%.3f@%.2f) ", p2[q][0], p2[q][1], p2[q][2]));
                            System.out.println("    replan lvl " + (lvl+1) + " at t=" + String.format("%.2f", s.time) + " from (" + String.format("%.3f,%.3f", s.u, s.v) + ") nodes=" + p2.length + " head=" + b);
                        }
                    }
                }
                float elapsed = s.time;
                // Follow the plan on its own clock, and aim at the point the plan is at right now,
                // interpolated between the two nodes it sits between: aiming at whole nodes made the
                // thumb jump a cell at a time, and a jump cuts the corner the plan was steering round.
                int kc = idx;
                while (kc < path.length - 1 && path[kc][2] < elapsed) kc++;
                if (kc - 1 > idx) idx = kc - 1;
                int ka = Math.max(0, kc - 1), kb = kc;
                float ta = path[ka][2], tb = path[kb][2];
                // the pair chases its target through a first-order lag (Sim.TAU), so it sits about
                // TAU behind wherever the thumb points. Aim TAU ahead of the plan's clock and the lag
                // cancels, instead of leaving the pair a fraction of a cell below the route.
                float f = tb > ta ? (elapsed - ta) / (tb - ta) : 1f;
                if (f < 0f) f = 0f; else if (f > 1f) f = 1f;
                float wantU = path[ka][0] + (path[kb][0] - path[ka][0]) * f;
                float wantV = path[ka][1] + (path[kb][1] - path[ka][1]) * f;
                // Drive the pair by inverting its own motion model instead of nudging the thumb and
                // hoping: the pair moves a fraction k of the way to its target each frame, so aiming
                // the target at v + (want - v)/k lands it on the plan's point next frame. A bot that
                // only pushes toward the point lags behind it by a fraction of a cell, and that lag
                // is what kept clipping the hazard the plan was steering round.
                float k = 1f - (float) Math.exp(-(1f / 60f) / Sim.TAU);
                float wantTu = s.u + (wantU - s.u) / k;
                float wantTv = s.v + (wantV - s.v) / k;
                float dtu = wantTu - s.tu, dtv = wantTv - s.tv;
                float stepU = 0.060f, stepV = 0.060f;
                if (dtu > stepU) dtu = stepU; else if (dtu < -stepU) dtu = -stepU;
                if (dtv > stepV) dtv = stepV; else if (dtv < -stepV) dtv = -stepV;
                fx += dtu * s.halfW / Sim.SENS * (s.effMirror() ? -1f : 1f);
                fy += -dtv * s.fieldH / Sim.SENS;
                app.move(fx, fy);
                app.update(1f / 60f);
                step++; frame++;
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
        // a long level is two or three segments tall, so the door is at the top of worldH, not LVH
        s.v = s.worldH * 0.985f; s.tv = s.worldH * 0.99f;
        app.update(1f / 60f);
        // the clear card is laid out on the frame after the overlay opens, so the hotspots the
        // suite taps are the ones the player would see, not the previous screen's
        app.update(1f / 60f);
    }

    public static void main(String[] args) {
        Ver.loadFromManifest("app/AndroidManifest.xml");
        if (args.length >= 2) { playRange(args); return; }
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
        app.startLevel(Levels.ALL.length - 1);
        forceClear(app);
        tapHot(app, Hot.NEXT);
        check("finishing the last level shows the ending", app.ui.overlay == Ui.OV_END, "level " + Levels.ALL.length);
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
        int routed = 0, cleared = 0, goalOk = 0, dragToo = 0;
        float worst = 0f;
        StringBuilder slow = new StringBuilder();
        StringBuilder stuck = new StringBuilder();
        int from = 0, to = Levels.ALL.length;
        if (args.length >= 2) { from = Integer.parseInt(args[0]); to = Math.min(Levels.ALL.length, Integer.parseInt(args[1])); }
        for (int l = from; l < to; l++) {
            Sim s0 = new Sim();
            s0.layout(W, H);
            // setLevel builds the level now: a bare `level = l` left the obstacle arrays null, and
            // the first hit() inside the route search then built them lazily, which reset hasKey
            // and made every key level look like it had no route
            s0.setLevel(l);
            Levels.Lv lv = Levels.ALL[l];
            float[][] path;
            if (lv.hasKey()) {
                float[][] p1 = routeAuto(s0, Sim.START_U, Sim.START_V, true, false);
                float[][] p2 = p1 == null ? null : routeToDoors(s0, lv.keyU, lv.keyV);
                if (p1 == null || p2 == null) path = null;
                else {
                    path = new float[p1.length + p2.length - 1][];
                    System.arraycopy(p1, 0, path, 0, p1.length);
                    System.arraycopy(p2, 1, path, p1.length, p2.length - 1);
                }
            } else {
                path = routeAuto(s0, Sim.START_U, Sim.START_V, false, false);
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
                // the same scripted player, same route, with the old scheme: a level that fails both
                // is the bot's limit, not the control's
                App gd = new App();
                gd.layout(W, H);
                boolean okDrag = play(gd, l, path, t);
                if (okDrag) dragToo++;
                stuck.append(l + 1).append(okDrag ? "(drag ok)" : "(both)").append(' ');
                check("level " + (l + 1) + " can be played to the doors", false, "the drag run failed");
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
        check("all levels have a timed route", routed == to - from, routed + "/" + (to - from));
        check("all levels are playable through App.down/move", cleared == to - from,
                cleared + "/" + (to - from) + (stuck.length() == 0 ? "" : "; failed: " + stuck + (dragToo > 0 ? ("; of those the drag clears " + dragToo) : "")));
        check("the time mission is reachable on every level", goalOk == Levels.ALL.length,
                goalOk + "/" + Levels.ALL.length + "; over goal: " + (slow.length() == 0 ? "none" : slow.toString()));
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
        check("six worlds of ten", Levels.ALL.length == 60 && Levels.PER_WORLD == 10, "" + Levels.ALL.length);

        System.out.println();
        System.out.println(checks + " checks, " + fails + " failures");
        System.out.println(fails == 0 ? "ALL TESTS PASSED" : "TESTS FAILED");
        if (fails > 0) System.exit(1);
    }
}
