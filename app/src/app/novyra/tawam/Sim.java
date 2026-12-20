package app.novyra.tawam;

/** Pure game state and rules: no Android dependencies, so it can be tested on a plain JVM. */
final class Sim {

    static final int PLAY = 0, DIE = 1, CLEAR = 2;
    static final int EV_NONE = 0, EV_DIE = 1, EV_CLEAR = 2;

    static final float TAU = 0.034f;
    static final float SENS = 1.16f;
    static final float START_U = 0.5f, START_V = 0.055f;
    static final float DIE_TIME = 0.15f, CLEAR_TIME = 0.52f;
    static final float TOP_PAD_FRAC = 0.085f;

    float halfW, fieldH, r, uMin, uMax, vMin, vMax, topPad;

    float u = START_U, v = START_V, tu = START_U, tv = START_V;
    int level = 0, state = PLAY;
    float timer = 0f, time = 0f;
    int event = EV_NONE;

    void layout(int W, int H) {
        halfW = W * 0.5f;
        topPad = H * TOP_PAD_FRAC;
        fieldH = H - topPad;
        r = W * 0.026f;
        float ru = r / halfW, rv = r / fieldH;
        uMin = ru; uMax = 1f - ru;
        vMin = rv; vMax = 1f - rv;
    }

    void step(float dt) {
        time += dt;
        event = EV_NONE;
        if (state == PLAY) {
            float k = 1f - (float) Math.exp(-dt / TAU);
            u += (tu - u) * k;
            v += (tv - v) * k;
            clampPos();
            if (hit()) {
                state = DIE;
                timer = DIE_TIME;
                event = EV_DIE;
            } else {
                Levels.Lv lv = Levels.ALL[level];
                if (v > 0.972f && Math.abs(u - lv.doorU) <= lv.doorHalf) {
                    state = CLEAR;
                    timer = CLEAR_TIME;
                    event = EV_CLEAR;
                }
            }
        } else if (state == DIE) {
            timer -= dt;
            if (timer <= 0f) respawn();
        } else if (state == CLEAR) {
            timer -= dt;
            if (timer <= 0f) {
                level = (level + 1) % Levels.ALL.length;
                respawn();
            }
        }
    }

    void drag(float dxPx, float dyPx) {
        if (state != PLAY) return;
        tu += dxPx * SENS / halfW;
        tv += -dyPx * SENS / fieldH;
        clampTarget();
    }

    void nudgeRetry() { if (state == DIE) timer = Math.min(timer, 0.03f); }

    void respawn() {
        u = tu = START_U;
        v = tv = START_V;
        state = PLAY;
        timer = 0f;
    }

    private void clampPos() {
        if (u < uMin) u = uMin; else if (u > uMax) u = uMax;
        if (v < vMin) v = vMin; else if (v > vMax) v = vMax;
    }

    private void clampTarget() {
        if (tu < uMin) tu = uMin; else if (tu > uMax) tu = uMax;
        if (tv < vMin) tv = vMin; else if (tv > vMax) tv = vMax;
    }

    boolean hit() {
        Levels.Lv lv = Levels.ALL[level];
        return hits(lv.a) || hits(lv.b);
    }

    private boolean hits(Levels.Ob[] arr) {
        for (int i = 0; i < arr.length; i++) {
            Levels.Ob o = arr[i];
            float ou = o.u, ov = o.v;
            if (o.kind == 1) ou += o.amp * (float) Math.sin(6.2831853 * time / o.period + o.phase);
            else if (o.kind == 2) ov += o.amp * (float) Math.sin(6.2831853 * time / o.period + o.phase);
            else if (o.kind == 3 && (float) Math.sin(6.2831853 * time / o.period + o.phase) <= 0.30f) continue;
            if (hitsOne(ou, ov, o)) return true;
        }
        return false;
    }

    /** Circle (this character, radius r) against one rounded box, in normalised half-space units. */
    boolean hitsOne(float ou, float ov, Levels.Ob o) {
        float dx = Math.abs(u - ou) * halfW - o.w * halfW * 0.5f;
        float dy = Math.abs(v - ov) * fieldH - o.h * fieldH * 0.5f;
        if (dx < 0 && dy < 0) return true;
        float cx = dx > 0 ? dx : 0f, cy = dy > 0 ? dy : 0f;
        return cx * cx + cy * cy < r * r;
    }

    float yOf(float vv) { return topPad + (1f - vv) * fieldH; }

    Sim copy() {
        Sim s = new Sim();
        s.halfW = halfW; s.fieldH = fieldH; s.r = r; s.topPad = topPad;
        s.uMin = uMin; s.uMax = uMax; s.vMin = vMin; s.vMax = vMax;
        s.u = u; s.v = v; s.tu = tu; s.tv = tv;
        s.level = level; s.state = state; s.timer = timer; s.time = time; s.event = event;
        return s;
    }
}
