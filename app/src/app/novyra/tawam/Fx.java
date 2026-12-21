package app.novyra.tawam;

/** Trails and sparks. Pure data so the same motion shows up in previews and on the phone. */
final class Fx {

    static final int TRAIL = 12;
    final float[] tu = new float[TRAIL], tv = new float[TRAIL];
    int tn = 0, ti = 0;

    static final int PMAX = 260;
    final float[] px = new float[PMAX], py = new float[PMAX], pvx = new float[PMAX], pvy = new float[PMAX];
    final float[] life = new float[PMAX], max = new float[PMAX];
    final int[] col = new int[PMAX];
    int pn = 0;

    void push(float u, float v) {
        tu[ti] = u; tv[ti] = v;
        ti = (ti + 1) % TRAIL;
        if (tn < TRAIL) tn++;
    }

    void clearTrail() { tn = 0; ti = 0; }

    void burst(float x, float y, int color, int n, float speed, float W) {
        for (int i = 0; i < n && pn < PMAX; i++) {
            int k = pn++;
            px[k] = x; py[k] = y;
            float a = (float) (Math.random() * 6.2831853);
            float s = (float) (0.25 + Math.random() * 0.75) * speed * W;
            pvx[k] = (float) Math.cos(a) * s;
            pvy[k] = (float) Math.sin(a) * s;
            max[k] = 0.26f + (float) Math.random() * 0.34f;
            life[k] = max[k];
            col[k] = color;
        }
    }

    void update(float dt) {
        int i = 0;
        while (i < pn) {
            life[i] -= dt;
            if (life[i] <= 0f) {
                int last = --pn;
                px[i] = px[last]; py[i] = py[last]; pvx[i] = pvx[last]; pvy[i] = pvy[last];
                life[i] = life[last]; max[i] = max[last]; col[i] = col[last];
                continue;
            }
            px[i] += pvx[i] * dt;
            py[i] += pvy[i] * dt;
            float damp = 1f - 3.0f * dt;
            pvx[i] *= damp; pvy[i] *= damp;
            i++;
        }
    }

    void reset() { pn = 0; tn = 0; ti = 0; }
}
