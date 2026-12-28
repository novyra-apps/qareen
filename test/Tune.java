package app.novyra.tawam;

/** Sweeps the stick's feel: same routes, same bot, different numbers. Prints cleared levels and time. */
public class Tune {
    static final int W = 1080, H = 2340;

    public static void main(String[] a) {
        int from = 0, to = 20;
        if (a.length >= 2) { from = Integer.parseInt(a[0]); to = Integer.parseInt(a[1]); }

        float[][][] paths = new float[to - from][][];
        for (int l = from; l < to; l++) {
            Sim s0 = new Sim();
            s0.layout(W, H);
            s0.setLevel(l);
            Levels.Lv lv = Levels.ALL[l];
            if (lv.hasKey()) {
                float[][] p1 = TestAll.route(s0, Sim.START_U, Sim.START_V, true, false);
                float[][] p2 = p1 == null ? null : TestAll.route(s0, lv.keyU, lv.keyV, false, true);
                if (p1 != null && p2 != null) {
                    float[][] path = new float[p1.length + p2.length - 1][];
                    System.arraycopy(p1, 0, path, 0, p1.length);
                    System.arraycopy(p2, 1, path, p1.length, p2.length - 1);
                    paths[l - from] = path;
                }
            } else {
                paths[l - from] = TestAll.route(s0, Sim.START_U, Sim.START_V, false, false);
            }
        }

        float[][] cfg = {
            {0.14f, 0.130f, 1.40f, 0.90f},
            {0.10f, 0.170f, 1.55f, 1.00f},
            {0.18f, 0.110f, 1.25f, 0.80f},
            {0.12f, 0.150f, 1.70f, 1.10f},
            {0.08f, 0.200f, 1.40f, 0.90f},
        };
        for (int c = 0; c < cfg.length; c++) {
            Sim.STICK_DEAD = cfg[c][0];
            Sim.STICK_R_FRAC = cfg[c][1];
            Sim.STICK_MAXU = cfg[c][2];
            Sim.STICK_MAXV = cfg[c][3];
            int cleared = 0;
            float total = 0f;
            StringBuilder failed = new StringBuilder();
            for (int l = from; l < to; l++) {
                if (paths[l - from] == null) continue;
                App app = new App();
                app.layout(W, H);
                app.prog.ctl = Ctl.STICK;
                float[] t = new float[1];
                if (TestAll.play(app, l, paths[l - from], t)) { cleared++; total += t[0]; }
                else failed.append(l + 1).append(' ');
            }
            System.out.printf("cfg%d dead=%.2f reach=%.3f maxU=%.2f maxV=%.2f -> cleared %d/%d, total %.1fs, failed: %s%n",
                    c + 1, cfg[c][0], cfg[c][1], cfg[c][2], cfg[c][3], cleared, to - from, total, failed);
        }
    }
}
