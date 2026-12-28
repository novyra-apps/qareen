package app.novyra.tawam;

/** Sweeps the stick's reach: same routes, same bot, and how fine the steering is for a thumb. */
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

        for (int s = 0; s < 3; s++) {
            Sim probe = new Sim();
            probe.layout(W, H);
            probe.sens = s;
            float reach = probe.reachPx(W);
            double deg = Math.toDegrees(Math.atan2(10.0, 0.5 * reach));
            int cleared = 0;
            float total = 0f;
            StringBuilder failed = new StringBuilder();
            for (int l = from; l < to; l++) {
                if (paths[l - from] == null) continue;
                App app = new App();
                app.layout(W, H);
                app.prog.ctl = Ctl.STICK;
                app.prog.sens = s;
                float[] t = new float[1];
                if (TestAll.play(app, l, paths[l - from], t)) { cleared++; total += t[0]; }
                else failed.append(l + 1).append(' ');
            }
            System.out.printf("%s: reach %.3fW = %.0f px, twitch at half tilt = %.1f deg, cleared %d/%d, total %.1fs, failed: %s%n",
                    Ctl.sensName(s), Sim.STICK_REACH[s], reach, deg, cleared, to - from, total, failed);
        }
    }
}
