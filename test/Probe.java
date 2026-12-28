package app.novyra.tawam;

public class Probe {
    public static void main(String[] a) {
        int W = 1080, H = 2340;
        Sim s0 = new Sim();
        s0.layout(W, H);
        s0.setLevel(0);
        float[][] path = TestAll.route(s0, Sim.START_U, Sim.START_V, false, false);
        App app = new App();
        app.layout(W, H);
        app.prog.ctl = Ctl.STICK;
        app.startLevel(0);
        Sim s = app.sim;
        float fx = W * 0.5f, fy = H * 0.62f;
        app.down(fx, fy);
        System.out.println("base=" + s.stickBaseX + "," + s.stickBaseY + " R=" + s.stickR + " ctl=" + s.ctl + " worldH=" + s.worldH);
        for (int i = 0; i < 240; i++) {
            int k = TestAll.carrot(path, s, W * 0.045f);
            float du = path[k][0] - s.tu, dv = path[k][1] - s.tv;
            float cap = 0.016f;
            if (du > cap) du = cap; else if (du < -cap) du = -cap;
            if (dv > cap) dv = cap; else if (dv < -cap) dv = -cap;
            float ux = du * 60f / Sim.STICK_MAXU, uy = -dv * 60f / Sim.STICK_MAXV;
            if (ux > 1f) ux = 1f; else if (ux < -1f) ux = -1f;
            if (uy > 1f) uy = 1f; else if (uy < -1f) uy = -1f;
            if (Math.abs(ux) > 1e-3f) ux = (ux < 0f ? -1f : 1f) * (Sim.STICK_DEAD + Math.abs(ux) * (1f - Sim.STICK_DEAD));
            if (Math.abs(uy) > 1e-3f) uy = (uy < 0f ? -1f : 1f) * (Sim.STICK_DEAD + Math.abs(uy) * (1f - Sim.STICK_DEAD));
            fx = s.stickBaseX + (s.effMirror() ? -ux : ux) * s.stickR;
            fy = s.stickBaseY + uy * s.stickR;
            app.move(fx, fy);
            app.update(1f / 60f);
            if (s.state == Sim.DIE) {
                System.out.println("DIED at i=" + i + " u=" + s.u + " v=" + s.v + " time=" + s.time);
                for (Levels.Ob o : s.obsA) {
                    if (Math.abs(s.v - o.v) < 0.15f)
                        System.out.println("  A kind=" + o.kind + " u=" + o.u + " v=" + o.v + " w=" + o.w + " h=" + o.h);
                }
                for (Levels.Ob o : s.obsB) {
                    if (Math.abs(s.v - o.v) < 0.15f)
                        System.out.println("  B kind=" + o.kind + " u=" + o.u + " v=" + o.v + " w=" + o.w + " h=" + o.h);
                }
                return;
            }
            if (i % 20 == 0)
                System.out.printf("i=%d carrot=(%.2f,%.2f) tu=%.2f tv=%.2f u=%.2f v=%.2f want=(%.2f,%.2f) live=(%.2f,%.2f) state=%d%n",
                        i, path[k][0], path[k][1], s.tu, s.tv, s.u, s.v, s.stickWantDx, s.stickWantDy, s.stickDx, s.stickDy, s.state);
        }
    }
}
