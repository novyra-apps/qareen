package app.novyra.tawam;

/** Plain-JVM harness over the shipped rules (Sim + Levels): every level has a real timed route, and the
 *  state machine (death, retry, clear, advance) behaves as the design says. */
public class Test {

    static final int W = 1080, H = 2340;
    static int fails = 0;

    static void check(String name, boolean ok, String detail) {
        System.out.println((ok ? "  PASS  " : "  FAIL  ") + name + (detail.isEmpty() ? "" : "  " + detail));
        if (!ok) fails++;
    }

    static final int NU = 21, NV = 41, NT = 220;   // u cells, v cells, time steps
    static final float DT = 0.05f;                 // 20 Hz planner
    static final float MAXU = 1.8f, MAXV = 1.2f;   // generous human finger speed (units/second)

    static int iu(float u, Sim s) { return Math.round((u - s.uMin) / (s.uMax - s.uMin) * (NU - 1)); }
    static int iv(float v, Sim s) { return Math.round((v - s.vMin) / (s.vMax - s.vMin) * (NV - 1)); }
    static float uOf(int i, Sim s) { return s.uMin + (s.uMax - s.uMin) * i / (NU - 1f); }
    static float vOf(int j, Sim s) { return s.vMin + (s.vMax - s.vMin) * j / (NV - 1f); }

    /** Timed BFS: returns a route as {u,v} pairs, or null. */
    static float[][] route(Sim base) {
        Sim p = base.copy();
        p.r = base.r + 12f;     // plan with margin so the follower cannot clip corners
        boolean[] free = new boolean[NU * NV * NT];
        for (int t = 0; t < NT; t++) {
            p.time = t * DT;
            for (int i = 0; i < NU; i++) {
                p.u = uOf(i, base);
                for (int j = 0; j < NV; j++) {
                    p.v = vOf(j, base);
                    free[(t * NU + i) * NV + j] = !p.hit();
                }
            }
        }
        int[] parent = new int[NU * NV * NT];
        java.util.Arrays.fill(parent, -2);
        int si = iu(Sim.START_U, base), sj = iv(Sim.START_V, base);
        if (!free[(0 * NU + si) * NV + sj]) return null;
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
            if (j >= NV - 1 && Math.abs(uOf(i, base) - lv.doorU) <= lv.doorHalf) { goal = cur; break; }
            if (t + 1 >= NT) continue;
            for (int di = -maxDu; di <= maxDu; di++) {
                int a = i + di;
                if (a < 0 || a >= NU) continue;
                for (int dj = -maxDv; dj <= maxDv; dj++) {
                    int b = j + dj;
                    if (b < 0 || b >= NV) continue;
                    int nxt = ((t + 1) * NU + a) * NV + b;
                    if (parent[nxt] != -2 || !free[nxt]) continue;
                    float u0 = uOf(i, base), v0 = vOf(j, base);
                    float u1 = uOf(a, base), v1 = vOf(b, base);
                    boolean segOk = true;
                    p.time = (t + 1) * DT;
                    for (int f = 1; f <= 3; f++) {
                        float fr = f / 3f;
                        p.u = u0 + (u1 - u0) * fr;
                        p.v = v0 + (v1 - v0) * fr;
                        if (p.hit()) { segOk = false; break; }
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
    static boolean debug = Boolean.getBoolean("dbg");
    static boolean replay(int lvl, float[][] path) {
        Sim s = new Sim();
        s.layout(W, H);
        s.level = lvl;
        s.respawn();
        int k = 0;
        for (int step = 0; step < 60 * 25; step++) {
            int kt = Math.min(path.length - 1, (int) (step / (DT * 60f)));
            int kNear = k;
            float bestD = 1e9f;
            for (int q = Math.max(0, k - 2); q < Math.min(path.length, k + 10); q++) {
                float du2 = s.u - path[q][0], dv2 = s.v - path[q][1];
                float d2 = du2 * du2 * 4f + dv2 * dv2;
                if (d2 < bestD) { bestD = d2; kNear = q; }
            }
            k = Math.min(kt, Math.min(path.length - 1, kNear + 2));
            float[] wp = path[k];
            s.tu = wp[0];
            s.tv = wp[1];
            s.step(1f / 60f);
            if (s.state == Sim.DIE) { if (debug) System.out.printf("    died at u=%.3f v=%.3f step=%d k=%d%n", s.u, s.v, step, k); return false; }
            if (s.state == Sim.CLEAR) return true;
            float du = s.u - wp[0], dv = s.v - wp[1];
            if (du * du * 4f + dv * dv < 0.0004f && k < path.length - 1) k++;
        }
        return false;
    }

    public static void main(String[] a) {
        System.out.println("== every level has a timed route, replayed through the shipped rules ==");
        for (int l = 0; l < Levels.ALL.length; l++) {
            Sim s = new Sim();
            s.layout(W, H);
            s.level = l;
            s.respawn();
            float[][] path = route(s);
            boolean ok = path != null && replay(l, path);
            check("level " + (l + 1), ok, path == null ? "NO ROUTE" : (ok ? ("route=" + path.length + " waypoints") : "ROUTE DIES"));
        }

        System.out.println("== state machine ==");
        Sim s = new Sim();
        s.layout(W, H);
        s.level = 0;
        s.respawn();
        s.u = 0.525f; s.v = 0.45f; s.tu = 0.525f; s.tv = 0.45f;
        s.step(1f / 60f);
        check("collision kills instantly", s.state == Sim.DIE, "");
        float t = 0f;
        while (s.state == Sim.DIE && t < 1f) { s.step(1f / 60f); t += 1f / 60f; }
        check("death -> playable under 0.5s", s.state == Sim.PLAY && t <= 0.5f, String.format("%.3fs", t));
        check("respawn resets both characters", Math.abs(s.u - Sim.START_U) < 1e-6 && Math.abs(s.v - Sim.START_V) < 1e-6, "");

        Levels.Lv lv0 = Levels.ALL[0];
        s.state = Sim.PLAY;
        s.u = lv0.doorU; s.v = 0.98f; s.tu = lv0.doorU; s.tv = 0.99f;
        s.step(1f / 60f);
        check("both doors reached clears the level", s.state == Sim.CLEAR, "");
        t = 0f;
        while (s.level == 0 && t < 2f) { s.step(1f / 60f); t += 1f / 60f; }
        check("clear advances to the next level", s.level == 1, String.format("after %.2fs", t));

        System.out.println("== touch mapping ==");
        Sim d = new Sim();
        d.layout(W, H);
        d.respawn();
        float u0 = d.u;
        d.drag(100f, 0f);
        check("finger right moves the follower right", d.tu > u0, String.format("tu %.3f -> %.3f", u0, d.tu));
        d.drag(0f, -200f);
        check("finger up moves both up", d.tv > Sim.START_V, String.format("tv=%.3f", d.tv));

        System.out.println(fails == 0 ? "ALL TESTS PASSED" : (fails + " FAILURES"));
        if (fails > 0) System.exit(1);
    }
}
