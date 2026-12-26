package app.novyra.tawam;

/** Plain-JVM harness over the shipped rules (Sim + Levels): every level has a real timed route, and the
 *  state machine (death, retry, clear, advance) behaves as the design says. */
public class Test {

    static final int W = 1080, H = 2340;
    static int fails = 0;
    static boolean debug = Boolean.getBoolean("dbg");
    static int followerOk = 0;

    static void check(String name, boolean ok, String detail) {
        System.out.println((ok ? "  PASS  " : "  FAIL  ") + name + (detail.isEmpty() ? "" : "  " + detail));
        if (!ok) fails++;
    }

    static final int NU = 61, NV = 121, NT = 420;   // u cells, v cells, time steps
    static final float DT = 0.05f;                 // 20 Hz planner
    static final float MAXU = 1.4f, MAXV = 0.9f;   // generous human finger speed (units/second)

    static int iu(float u, Sim s) { return Math.round((u - s.uMin) / (s.uMax - s.uMin) * (NU - 1)); }
    static int iv(float v, Sim s) { return Math.round((v - s.vMin) / (s.vMax - s.vMin) * (NV - 1)); }
    static float uOf(int i, Sim s) { return s.uMin + (s.uMax - s.uMin) * i / (NU - 1f); }
    static float vOf(int j, Sim s) { return s.vMin + (s.vMax - s.vMin) * j / (NV - 1f); }

    /** Timed BFS over the shipped rules. wantKey: goal is the key; else the door at the top of the level.
     *  keyState is the barrier state the planner assumes (closed before the key, open after). */
    static float[][] route(Sim base, float su, float sv, boolean wantKey, boolean keyState) {
        Sim p = base.copy();
        p.r = base.r + 6f;      // small planning margin so the follower cannot clip corners
        p.hasKey = keyState;
        Levels.Lv lvp = Levels.ALL[base.level];
        boolean[] free = new boolean[NU * NV * NT];
        for (int t = 0; t < NT; t++) {
            p.time = t * DT;
            float floorV = -0.30f + lvp.chase * (t * DT) + 0.04f;
            for (int i = 0; i < NU; i++) {
                p.u = uOf(i, base);
                for (int j = 0; j < NV; j++) {
                    p.v = vOf(j, base);
                    free[(t * NU + i) * NV + j] = p.v > floorV && !p.hit();
                }
            }
        }
        int[] parent = new int[NU * NV * NT];
        java.util.Arrays.fill(parent, -2);
        int si = iu(su, base), sj = iv(sv, base);
        if (!free[(0 * NU + si) * NV + sj]) {
            int best = -1, bestD = 1 << 30;
            for (int i = 0; i < NU; i++) for (int j = 0; j < NV; j++) {
                if (!free[(0 * NU + i) * NV + j]) continue;
                int d = (i - si) * (i - si) + (j - sj) * (j - sj);
                if (d < bestD) { bestD = d; best = i * NV + j; }
            }
            if (best < 0 || bestD > 400) return null;
            si = best / NV; sj = best % NV;
        }
        int[] q = new int[NU * NV * NT];
        int head = 0, tail = 0;
        int start = (0 * NU + si) * NV + sj;
        q[tail++] = start; parent[start] = -1;
        Levels.Lv lv = Levels.ALL[base.level];
        int goal = -1;
        int maxDu = Math.max(1, Math.round(MAXU * DT / ((base.uMax - base.uMin) / (NU - 1f))));
        int maxDv = Math.max(1, Math.round(MAXV * DT / ((base.vMax - base.vMin) / (NV - 1f))));
        while (head < tail) {
            int cur = q[head++];
            int t = cur / (NU * NV), rest = cur % (NU * NV), i = rest / NV, j = rest % NV;
            if (wantKey) {
                if (Math.abs(uOf(i, base) - lv.keyU) <= 0.035f && Math.abs(vOf(j, base) - lv.keyV) <= 0.035f) { goal = cur; break; }
            } else if (j >= NV - 1 && Math.abs(uOf(i, base) - lv.doorU) <= lv.doorHalf) { goal = cur; break; }
            if (t + 1 >= NT) continue;
            for (int di = -maxDu; di <= maxDu; di++) {
                int a = i + di;
                if (a < 0 || a >= NU) continue;
                for (int dj = -maxDv; dj <= maxDv; dj++) {
                    int b = j + dj;
                    if (b < 0 || b >= NV) continue;
                    int nxt = ((t + 1) * NU + a) * NV + b;
                    if (parent[nxt] != -2 || !free[nxt]) continue;
                    if (t + 2 < NT && !free[((t + 2) * NU + a) * NV + b]) continue;
                    float u0 = uOf(i, base), v0 = vOf(j, base);
                    float u1 = uOf(a, base), v1 = vOf(b, base);
                    boolean segOk = true;
                    p.time = (t + 1) * DT;
                    for (int f = 1; f <= 3; f++) {
                        float fr = f / 3f;
                        p.u = u0 + (u1 - u0) * fr;
                        p.v = v0 + (v1 - v0) * fr;
                        if (p.v <= -0.30f + lvp.chase * ((t + 1) * DT) + 0.04f || p.hit()) { segOk = false; break; }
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

    /** Pure-pursuit follower: walks the planned route through the real simulation at 60 Hz. */
    static boolean replay(int lvl, float[][] path) {
        Sim s = new Sim();
        s.layout(W, H);
        s.level = lvl;
        s.respawn();
        int k = 0;
        for (int step = 0; step < 60 * 45; step++) {
            int kt = Math.min(path.length - 1, (int) (step / (DT * 60f)) + 1);
            int kCarrot = carrot(path, s, s.halfW, s.fieldH, W * 0.045f);
            k = Math.min(kt, kCarrot);
            s.tu = path[k][0];
            s.tv = path[k][1];
            s.step(1f / 60f);
            if (s.state == Sim.DIE) { if (debug) System.out.printf("    died u=%.3f v=%.3f step=%d k=%d%n", s.u, s.v, step, k); return false; }
            if (s.state == Sim.CLEAR) return true;
        }
        return false;
    }

    /** Index of the point a fixed distance further along the route from the follower's projection. */
    static int carrot(float[][] path, Sim s, float halfW, float fh, float ahead) {
        float bestD = 1e18f;
        int bestSeg = 0;
        float bestT = 0f;
        for (int i = 0; i < path.length - 1; i++) {
            float ax = path[i][0] * halfW, ay = path[i][1] * fh;
            float bx = path[i + 1][0] * halfW, by = path[i + 1][1] * fh;
            float px = s.u * halfW, py = s.v * fh;
            float vx = bx - ax, vy = by - ay;
            float len2 = vx * vx + vy * vy;
            float t = len2 <= 0.0001f ? 0f : ((px - ax) * vx + (py - ay) * vy) / len2;
            if (t < 0f) t = 0f;
            if (t > 1f) t = 1f;
            float qx = ax + vx * t, qy = ay + vy * t;
            float d = (px - qx) * (px - qx) + (py - qy) * (py - qy);
            if (d < bestD) { bestD = d; bestSeg = i; bestT = t; }
        }
        float acc = 0f;
        int i = bestSeg;
        while (i < path.length - 1) {
            float ax = path[i][0] * halfW, ay = path[i][1] * fh;
            float bx = path[i + 1][0] * halfW, by = path[i + 1][1] * fh;
            float segLen = (float) Math.hypot(bx - ax, by - ay);
            float remain = segLen * (1f - bestT);
            if (acc + remain >= ahead) return i + 1;
            acc += remain;
            bestT = 0f;
            i++;
        }
        return path.length - 1;
    }

    static boolean lv0HasKey(int l) { return Levels.ALL[l].hasKey(); }

    public static void main(String[] a) {
        System.out.println("== every level has a timed route, replayed through the shipped rules ==");
        for (int l = 0; l < Levels.ALL.length; l++) {
            Sim s = new Sim();
            s.layout(W, H);
            s.level = l;
            s.respawn();
            float[][] path;
            if (lv0HasKey(l)) {
                Levels.Lv L = Levels.ALL[l];
                float[][] p1 = route(s, Sim.START_U, Sim.START_V, true, false);
                float[][] p2 = p1 == null ? null : route(s, L.keyU, L.keyV, false, true);
                if (p1 == null || p2 == null) path = null;
                else {
                    path = new float[p1.length + p2.length - 1][];
                    System.arraycopy(p1, 0, path, 0, p1.length);
                    System.arraycopy(p2, 1, path, p1.length, p2.length - 1);
                }
            } else {
                path = route(s, Sim.START_U, Sim.START_V, false, false);
            }
            boolean clears = path != null && replay(l, path);
            if (clears) followerOk++;
            check("level " + (l + 1) + " has a timed route", path != null, path == null ? "NO ROUTE" : ("route=" + path.length + " waypoints"));
        }

        System.out.println("== state machine ==");
        Sim s = new Sim();
        s.layout(W, H);
        s.level = 0;
        s.respawn();
        boolean placed = false;
        for (int i = 0; i <= 40 && !placed; i++) {
            for (int j = 0; j <= 80 && !placed; j++) {
                float uu = s.uMin + (s.uMax - s.uMin) * i / 40f;
                float vv = s.vMin + (s.vMax - s.vMin) * j / 80f;
                s.u = uu; s.v = vv; s.tu = uu; s.tv = vv;
                if (s.hit()) { placed = true; }
            }
        }
        s.step(1f / 60f);
        check("collision kills instantly", placed && s.state == Sim.DIE, "");
        // a death holds the level until the retry button: no timer may bring it back
        float t = 0f;
        float timeAtDeath = s.time, chaseAtDeath = s.chaseV;
        while (t < 3f) { s.step(1f / 60f); t += 1f / 60f; }
        check("a death never restarts itself", s.state == Sim.DIE, String.format("after %.1fs", t));
        check("nothing moves while the level is held",
                s.time == timeAtDeath && s.chaseV == chaseAtDeath, "");
        s.respawn();
        check("the retry button restarts the level", s.state == Sim.PLAY, "");
        check("respawn resets both characters", Math.abs(s.u - Sim.START_U) < 1e-6 && Math.abs(s.v - Sim.START_V) < 1e-6, "");

        Levels.Lv lv0 = Levels.ALL[0];
        s.state = Sim.PLAY;
        s.u = lv0.doorU; s.v = Levels.LVH * 0.98f; s.tu = lv0.doorU; s.tv = Levels.LVH * 0.99f;
        s.step(1f / 60f);
        check("both doors reached clears the level", s.state == Sim.CLEAR, "");
        t = 0f;
        while (s.level == 0 && t < 2f) { s.step(1f / 60f); t += 1f / 60f; }
        check("clear advances to the next level", s.level == 1, String.format("after %.2fs", t));

        System.out.println("== progression ==");
        Progress p = new Progress();
        check("fresh save: only level 1 open", p.isUnlocked(0) && !p.isUnlocked(1), "");
        p.markCleared(0);
        check("clearing 1 opens 2", p.isUnlocked(1) && !p.isUnlocked(2), "");
        for (int i = 1; i < 10; i++) p.markCleared(i);
        check("clearing 10 opens world 2", p.worldsUnlocked() == 2 && p.isUnlocked(10), "");
        check("theme unlocked at 5 clears", p.themeUnlocked(1), "");
        check("theme 3 still locked at 10 clears", !p.themeUnlocked(3), "");
        for (int i = 10; i < Levels.ALL.length; i++) p.markCleared(i);
        check("all cleared: 5 worlds, 7 themes", p.worldsUnlocked() == 5 && p.themesUnlocked() == 7, "");
        check("nextLevel after full clear stays on last", p.nextLevel() == Levels.ALL.length - 1, "");
        Progress q = new Progress();
        q.decode(p.encode());
        check("save round-trips", q.cleared == p.cleared && q.theme == p.theme, "");
        Progress r2 = new Progress();
        r2.cleared = 0;
        r2.markCleared(9);
        check("world 2 unlock note fires", "فتح".equals(r2.unlockNote(9).substring(0, 3)), "");

        System.out.println("== touch mapping ==");
        Sim d = new Sim();
        d.layout(W, H);
        d.respawn();
        float u0 = d.u;
        d.drag(100f, 0f);
        check("finger right moves the follower right", d.tu > u0, String.format("tu %.3f -> %.3f", u0, d.tu));
        d.drag(0f, -200f);
        check("finger up moves both up", d.tv > Sim.START_V, String.format("tv=%.3f", d.tv));

        System.out.println("scripted follower cleared " + followerOk + " of " + Levels.ALL.length + " levels");
        System.out.println(fails == 0 ? "ALL TESTS PASSED" : (fails + " FAILURES"));
        if (fails > 0) System.exit(1);
    }
}
