package app.novyra.tawam;

/** Where exactly does the scripted player die on a level whose route exists? */
public class Probe2 {
    static final int W = 1080, H = 2340;

    public static void main(String[] a) {
        for (int l : new int[]{8, 10, 15, 17}) {
            Sim s0 = new Sim();
            s0.layout(W, H);
            s0.setLevel(l);
            Levels.Lv lv = Levels.ALL[l];
            float[][] path = lv.hasKey()
                    ? TestAll.route(s0, Sim.START_U, Sim.START_V, true, false)
                    : TestAll.route(s0, Sim.START_U, Sim.START_V, false, false);
            if (path == null) { System.out.println("level " + (l + 1) + " no route"); continue; }
            App app = new App();
            app.layout(W, H);
            app.startLevel(l);
            Sim s = app.sim;
            s.ctl = Ctl.DRAG;
            float fx = W * 0.5f, fy = H * 0.5f;
            app.down(fx, fy);
            int deaths = s.deaths;
            StringBuilder sb = new StringBuilder();
            for (int step = 0; step < 3600 && sb.length() < 220; step++) {
                if (s.deaths != deaths) {
                    deaths = s.deaths;
                    sb.append(String.format(" u=%.3f v=%.3f", s.u, s.v));
                    app.up();
                    TestAll.tapHot(app, Hot.RETRY_NOW);
                    app.down(fx, fy);
                }
                int k = TestAll.carrotSmooth(path, s, W * 0.045f);
                float du = path[k][0] - s.tu, dv = path[k][1] - s.tv;
                float cap = 0.030f;
                if (du > cap) du = cap; else if (du < -cap) du = -cap;
                if (dv > cap) dv = cap; else if (dv < -cap) dv = -cap;
                fx += du * s.halfW / Sim.SENS;
                fy += -dv * s.fieldH / Sim.SENS;
                app.move(fx, fy);
                app.update(1f / 60f);
            }
            System.out.println("level " + (l + 1) + " deaths at:" + sb);
        }
    }
}
