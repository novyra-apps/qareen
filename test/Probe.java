package app.novyra.tawam;

/** Is the level itself playable? Same bot, same route, but the mechanic switched off. */
public class Probe {
    static final int W = 1080, H = 2340;

    public static void main(String[] a) {
        for (int l = 8; l < 20; l++) {
            Sim s0 = new Sim();
            s0.layout(W, H);
            s0.setLevel(l);
            Levels.Lv lv = Levels.ALL[l];
            float[][] path;
            if (lv.hasKey()) {
                float[][] p1 = TestAll.route(s0, Sim.START_U, Sim.START_V, true, false);
                float[][] p2 = p1 == null ? null : TestAll.route(s0, lv.keyU, lv.keyV, false, true);
                if (p1 == null || p2 == null) { System.out.println("level " + (l + 1) + ": no route"); continue; }
                path = new float[p1.length + p2.length - 1][];
                System.arraycopy(p1, 0, path, 0, p1.length);
                System.arraycopy(p2, 1, path, p1.length, p2.length - 1);
            } else {
                path = TestAll.route(s0, Sim.START_U, Sim.START_V, false, false);
            }
            if (path == null) { System.out.println("level " + (l + 1) + ": no route"); continue; }
            float[] t = new float[1];
            App a1 = new App();
            a1.layout(W, H);
            boolean withMech = TestAll.play(a1, l, path, t);
            App a2 = new App();
            a2.layout(W, H);
            a2.startLevel(l);
            a2.sim.mech = Mechanic.NONE;
            a2.sim.wallSolid = false;
            a2.sim.swapOn = false;
            boolean noMech = TestAll.playNoStart(a2, path, t);
            System.out.printf("level %d (mech %d): with the mechanic %s, geometry alone %s%n",
                    l + 1, s0.mech, withMech ? "cleared in " + String.format("%.1f", t[0]) + "s" : "FAILED",
                    noMech ? "cleared in " + String.format("%.1f", t[0]) + "s" : "FAILED");
        }
    }
}
