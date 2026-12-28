package app.novyra.tawam;

/** Pure game state and rules: no Android dependencies, so it can be tested on a plain JVM. */
final class Sim {

    static final int PLAY = 0, DIE = 1, CLEAR = 2;
    static final int EV_NONE = 0, EV_DIE = 1, EV_CLEAR = 2, EV_SHARD = 3, EV_KEY = 4, EV_NEAR = 5, EV_CROWN = 6;

    static final float TAU = 0.034f;
    static final float SENS = 1.16f;

    // ---- the stick: it appears under the thumb, nowhere else, and is gone the moment the thumb is ----
    /** Full-tilt speed of the pair, in field units per second: the same limits the level routes
     *  were proven clearable within, so a stick player can make every timed goal a drag player can. */
    static float STICK_MAXU = 1.25f, STICK_MAXV = 0.80f;
    /** The part of the reach that does nothing, so a resting thumb does not creep. */
    static float STICK_DEAD = 0.06f;
    /** How far the thumb travels from where it landed to full tilt, as a fraction of the screen
     *  width: calm, medium, sharp. A longer reach is a finer one — a twitch of the thumb turns the
     *  pair by a smaller angle — so the calm setting is the longest. */
    static final float[] STICK_REACH = {0.34f, 0.28f, 0.22f};
    /** How fast the stick may swing from one direction to another, in full deflections per second.
     *  Without it a thumb that crosses the centre line snaps the pair the other way in one frame. */
    static float STICK_SLEW = 10.0f;
    /** How much of the pair's own radius has to be inside a hazard before it counts as a hit: the
     *  first brush of an edge is not a death, a real overlap is. */
    static float HIT_R = 0.35f;
    static final float START_U = 0.5f, START_V = 0.055f;
    static final float DIE_TIME = 0.15f, CLEAR_TIME = 0.52f;
    /** The play field starts where the HUD band ends, so nothing in the field can ever draw over the
     *  timer, the level pill or the pause button. The HUD keeps its own, unchanged band. */
    static final float TOP_PAD_FRAC = 0.1287f;
    static final float HUD_FRAC = 0.085f;

    float halfW, fieldH, r, uMin, uMax, vMin, vMax, topPad, botPad;
    /** How tall this level is: a long level is two segments stacked. */
    float worldH = Levels.LVH;
    /** Where a death restarts from inside a long level, or -1 when there is no checkpoint yet. */
    float checkpointV = -1f;
    /** This level's obstacles and shards, composed for a long level. */
    Levels.Ob[] obsA, obsB;
    float[] shU, shV;
    /** Seconds of grace after a rewarded retry: nothing can kill the pair while it runs. */
    float shieldT = 0f;
    /** Which play style this run uses (see Modes). */
    int mode = Modes.NORMAL;

    /** Which touch scheme this run uses (see Ctl). */
    int ctl = Ctl.STICK;
    /** The stick's reach in screen pixels, and the point the current touch started on: the stick is
     *  floating, so that point is wherever the thumb landed and it moves with every new touch. */
    float stickR, stickBaseX, stickBaseY;
    /** Which sensitivity the player picked: 0 calm (longest reach), 1 medium, 2 sharp. */
    int sens = 1;
    /** Where the thumb is asking for, before the swing limiter: the drawn stick follows this. */
    float stickWantDx, stickWantDy;
    /** A finger is holding the stick, and where it is asking the pair to go: -1..1 each, screen axes. */
    boolean stickOn;
    float stickDx, stickDy;

    float u = START_U, v = START_V, tu = START_U, tv = START_V;
    int level = 0, state = PLAY;
    float timer = 0f, time = 0f;
    int event = EV_NONE;
    boolean hasKey = false;
    int shardMask = 0;          // bit i = shard i of this level taken on the current run
    float chaseV = -1f;         // world v of the rising floor
    int runShards = 0, deaths = 0, shardTotal = 0;
    /** Seconds of quiet before the next near miss can be reported, so one squeeze of an
     *  edge is one spark instead of a stream of them. */
    float nearCd = 0f;
    /** The near-miss test is cheap but not free, so it runs about twelve times a second
     *  rather than every frame; at 60 fps that is a fifth of the cost and it feels the same. */
    float nearScan = 0f;

    // ---- the mechanic of this level, and the optional hard path ----
    int mech = Mechanic.NONE;
    boolean swapOn = false, wallSolid = false;
    float swapFlash = 0f;              // counts down after each role swap, for the cue
    float crownU, crownV;              // the hard path's crown, opposite the door and high up
    boolean hasCrown = false;

    // challenge modifiers (campaign leaves these at their defaults)
    float hazardScale = 1f, chaseScale = 1f;
    boolean mirror = false, shardsOff = false;

    void layout(int W, int H) {
        halfW = W * 0.5f;
        topPad = H * TOP_PAD_FRAC;
        // the in-play banner owns a strip at the bottom: the field ends above it, so nothing
        // the player must see or touch is ever under an ad
        botPad = H * AdsCfg.PLAY_INSET;
        fieldH = H - topPad - botPad;
        r = W * 0.026f;
        float ru = r / halfW, rv = r / fieldH;
        uMin = ru; uMax = 1f - ru;
        vMin = rv; vMax = worldH - rv;
        stickR = reachPx(W);
        stickBaseX = W * 0.5f;
        stickBaseY = topPad + fieldH * 0.75f;
    }

    /** Clock the hazards move on, so a challenge can speed them up without touching the run timer. */
    float hz() { return time * hazardScale; }

    void step(float dt) {
        ensure();
        event = EV_NONE;
        if (state == PLAY) {
            // the run clock belongs to the live level: a death holds it, so a frozen level
            // really is frozen (hazards, chase floor and timer all read this)
            time += dt;
            updateMech(dt);
            if (ctl == Ctl.STICK) stickStep(dt);
            if (shieldT > 0f) shieldT = Math.max(0f, shieldT - dt);
            // a long level saves the run at the seam: the second segment is its own attempt
            if (Levels.isLong(level)) {
                // every seam saves the run: on a three-segment floor a death late in the climb
                // restarts at the last seam crossed, not at the bottom
                float seam = ((float) Math.floor((v - 0.05f) / Levels.LVH)) * Levels.LVH + 0.05f;
                if (seam > checkpointV && seam < worldH - 0.20f) checkpointV = seam;
            }
            float k = 1f - (float) Math.exp(-dt / TAU);
            u += (tu - u) * k;
            v += (tv - v) * k;
            clampPos();
            camV = Math.max(0f, Math.min(worldH - 1f, v - 0.55f));
            Levels.Lv lvl = Levels.ALL[level];
            chaseV = -0.30f + lvl.chase * chaseScale * (time - chaseStart);
            boolean shielded = shieldT > 0f;
            // race: the time goal is the law. Miss it and the run ends there.
            if (mode == Modes.RACE && time > Missions.goal(level)) { die(); return; }
            if (!shielded && v < chaseV + (r / fieldH) * 1.2f) {
                die();
            } else {
                pickups(lvl);
                if (!shielded && (hit() || wallHit())) die();
                else if (v > worldH * 0.972f && Math.abs(u - doorU()) <= lvl.doorHalf) {
                    state = CLEAR;
                    timer = CLEAR_TIME;
                    event = EV_CLEAR;
                } else {
                    // survived a squeeze: the spark and the tick are the reward for a clean pass
                    if (nearCd > 0f) nearCd -= dt;
                    nearScan -= dt;
                    if (nearScan <= 0f) {
                        nearScan = 0.08f;
                        if (nearCd <= 0f && event == EV_NONE && clearance() < r * 0.85f) {
                            nearCd = 0.5f;
                            event = EV_NEAR;
                        }
                    }
                }
            }
        } else if (state == DIE) {
            // the level holds on the death: no timer, no respawn, nothing moves. The retry
            // button is the only way on, so a death is a decision the player makes, not a hitch.
        } else if (state == CLEAR) {
            timer -= dt;
        }
    }

    /** Run the level's mechanic for this frame: the door slides, the wall opens and closes,
     *  the twins trade roles. All three are driven by the run clock, so they replay exactly. */
    private void updateMech(float dt) {
        if (swapFlash > 0f) swapFlash = Math.max(0f, swapFlash - dt);
        if (mech == Mechanic.SWAP) {
            boolean on = (time % 9f) >= 4.5f;
            if (on != swapOn) { swapOn = on; swapFlash = 0.9f; }
        } else if (swapOn) {
            swapOn = false;
        }
        wallSolid = mech == Mechanic.WALL && (time % 4.4f) >= 2.6f;
    }

    /** Where the door actually is this frame. A moving door slides, and stays inside the field. */
    float doorU() {
        Levels.Lv lv = Levels.ALL[level];
        if (mech != Mechanic.DOOR) return lv.doorU;
        float t = 1f + Mechanic.tier(level) * 0.5f;
        float amp = 0.080f * t;
        float period = 7.6f / t;
        float u = lv.doorU + amp * (float) Math.sin(6.2831853 * time / period);
        float lim = 1f - lv.doorHalf - 0.015f;
        return Math.max(-lim, Math.min(lim, u));
    }

    /** Everything that would end the run this frame: a hazard, or the wall while it is closed.
     *  One call for anything that plans a route or drives a run. */
    boolean blocked() { return hit() || wallHit(); }

    /** True when the finger's direction is currently inverted, by a challenge or by the swap. */
    boolean effMirror() { return mirror ^ swapOn; }

    /** The wall that appears across the pair's lane. Solid for 1.8 s of every 4.4 s. */
    float wallV() { return worldH * 0.55f; }

    private boolean wallHit() {
        if (!wallSolid) return false;
        return Math.abs(v - wallV()) <= r / fieldH + 0.018f;
    }

    private void die() {
        state = DIE;
        timer = DIE_TIME;
        event = EV_DIE;
        deaths++;
    }

    // ---------------- the stick ----------------

    /** The thumb went down: the stick is born there. Nothing is drawn on the field until this
     *  happens, and the base is wherever the thumb chose, so it is always under the hand. */
    void stickDown(float x, float y) {
        stickOn = true;
        stickBaseX = Math.max(stickR, Math.min(halfW * 2f - stickR, x));
        stickBaseY = Math.max(topPad + stickR, Math.min(topPad + fieldH - stickR, y));
        stickDx = 0f;
        stickDy = 0f;
    }

    /** The reach of the stick in pixels for the chosen sensitivity. */
    float reachPx(float W) { return Math.min(W * STICK_REACH[clampSens(sens)], fieldH * 0.34f); }

    static int clampSens(int s) { return s < 0 ? 0 : (s > 2 ? 2 : s); }

    /** A new sensitivity takes effect on the spot. */
    void setSens(int s) {
        int c = clampSens(s);
        if (c == sens) return;
        sens = c;
        stickR = reachPx(halfW * 2f);
    }

    /** The thumb moved: the offset from where it landed is direction and strength. */
    void stickTo(float x, float y) {
        if (!stickOn) return;
        stickWantDx = axis((x - stickBaseX) / stickR);
        stickWantDy = axis((y - stickBaseY) / stickR);
    }

    /** One axis of the stick: clamped to the reach, with a dead band at the centre so a resting
     *  thumb does not creep. The axes are read apart, so a diagonal is as fast as a drag's: a round
     *  gate would have cost a third of the speed on every corner, and the level routes are timed
     *  against full speed on both axes at once. */
    private static float axis(float d) {
        if (d > 1f) d = 1f; else if (d < -1f) d = -1f;
        float a = Math.abs(d);
        if (a <= STICK_DEAD) return 0f;
        float m = (a - STICK_DEAD) / (1f - STICK_DEAD);
        return d < 0f ? -m : m;
    }

    /** The finger lifted: the pair stops where it is, and the base is free for the next hold. */
    void stickUp() {
        stickOn = false;
        stickDx = 0f;
        stickDy = 0f;
        stickWantDx = 0f;
        stickWantDy = 0f;
    }

    /** One frame of stick: the pair's target moves at the speed the thumb asks for, so holding the
     *  same spot keeps it walking instead of running out of screen. */
    private void stickStep(float dt) {
        if (!stickOn) return;
        // the swing limiter: the pair leans into a new direction instead of snapping to it
        float max = STICK_SLEW * dt;
        stickDx += clampTo(stickWantDx - stickDx, max);
        stickDy += clampTo(stickWantDy - stickDy, max);
        float mx = effMirror() ? -stickDx : stickDx;
        tu += mx * STICK_MAXU * dt;
        tv += -stickDy * STICK_MAXV * dt;
        clampTarget();
    }

    private static float clampTo(float d, float max) {
        if (d > max) return max;
        if (d < -max) return -max;
        return d;
    }

    void drag(float dxPx, float dyPx) {
        if (state != PLAY) return;
        tu += dxPx * SENS / halfW;
        tv += -dyPx * SENS / fieldH;
        clampTarget();
    }

    void respawn() {
        shieldT = 0f;
        // a long level restarts from its checkpoint once the first segment is behind the player
        boolean fromCheck = checkpointV > 0f;
        float rv2 = fromCheck ? checkpointV : START_V;
        nearCd = 0f;
        nearScan = 0f;
        hasCrown = false;
        swapOn = false;
        wallSolid = false;
        swapFlash = 0f;
        u = tu = START_U;
        v = tv = rv2;
        state = PLAY;
        timer = 0f;
        stickUp();
        if (!fromCheck) { hasKey = false; shardMask = 0; }
        chaseStart = time;
        chaseV = fromCheck ? rv2 - 0.45f : -0.30f;
        camV = Math.max(0f, Math.min(worldH - 1f, rv2 - 0.55f));
    }

    float chaseStart = 0f;
    float camV = 0f;            // bottom edge of the visible screen, in level v units

    /** Key and shard pickups for the current frame. */
    private void pickups(Levels.Lv lv) {
        if (lv.hasKey() && !hasKey && Math.abs(u - lv.keyU) <= 0.06f && Math.abs(v - lv.keyV) <= 0.055f) {
            hasKey = true;
            event = EV_KEY;
        }
        // the optional hard path: a crown on the far side, high up, on the way to the door
        if (!hasCrown && Math.abs(u - crownU) <= 0.07f && Math.abs(v - crownV) <= 0.06f) {
            hasCrown = true;
            event = EV_CROWN;
        }
        if (shardsOff) return;
        for (int i = 0; i < shU.length; i++) {
            if ((shardMask & (1 << i)) != 0) continue;
            if (Math.abs(u - shU[i]) <= 0.06f && Math.abs(v - shV[i]) <= 0.055f) {
                shardMask |= (1 << i);
                runShards++;
                event = EV_SHARD;
            }
        }
    }

    /** One segment's obstacles, then the same again a segment higher, without the key barrier. */
    private static Levels.Ob[] stack(Levels.Ob[] src, int segs) {
        int n = src.length;
        Levels.Ob[] out = new Levels.Ob[n * segs];
        int k = 0;
        for (int i = 0; i < n; i++) {
            Levels.Ob o = src[i];
            if (o.kind == 6) continue;                     // the chase floor is one thing, not three
            out[k++] = o;
        }
        for (int s = 1; s < segs; s++) {
            for (int i = 0; i < n; i++) {
                Levels.Ob o = src[i];
                if (o.kind == 5 || o.kind == 6) continue;  // no second barrier, no second floor
                out[k++] = new Levels.Ob(o.u, o.v + Levels.LVH * s, o.w, o.h, o.kind, o.amp, o.period, o.phase);
            }
        }
        Levels.Ob[] fit = new Levels.Ob[k];
        System.arraycopy(out, 0, fit, 0, k);
        return fit;
    }

    /** Fresh run on level i: timers, shards, key and counters all reset. */
    void setLevel(int i) {
        level = i;
        mech = Mechanic.of(i);
        Levels.Lv lv = Levels.ALL[i];
        worldH = Levels.heightOf(i);
        checkpointV = -1f;
        // a long level is the same level twice: the second segment is the first one lifted by a
        // whole segment, minus the key barrier (the key is taken in the first half) and with the
        // last shard moved up, so the three shards are still three
        if (Levels.isLong(i)) {
            obsA = stack(lv.a, Levels.segs(i));
            obsB = stack(lv.b, Levels.segs(i));
            shU = lv.shU.clone();
            shV = lv.shV.clone();
            if (shV.length > 0) shV[shV.length - 1] = Math.min(worldH - 0.18f, shV[shV.length - 1] + Levels.LVH * (Levels.segs(i) - 1));
        } else {
            obsA = lv.a;
            obsB = lv.b;
            shU = lv.shU;
            shV = lv.shV;
        }
        vMax = worldH - r / fieldH;
        crownV = worldH * 0.80f;
        float cu = -lv.doorU;
        crownU = Math.max(uMin + 0.07f, Math.min(uMax - 0.07f, cu));
        hasCrown = false;
        shardTotal = shU.length;
        time = 0f;
        chaseStart = 0f;
        deaths = 0;
        runShards = 0;
        respawn();
    }

    private void clampPos() {
        if (u < uMin) u = uMin; else if (u > uMax) u = uMax;
        if (v < vMin) v = vMin; else if (v > vMax) v = vMax;
    }

    private void clampTarget() {
        if (tu < uMin) tu = uMin; else if (tu > uMax) tu = uMax;
        if (tv < vMin) tv = vMin; else if (tv > vMax) tv = vMax;
    }

    /** The level's own arrays, for callers that set `level` directly instead of calling setLevel. */
    private void ensure() { if (obsA == null) setLevel(level); }

    boolean hit() {
        ensure();
        return hits(obsA) || hits(obsB);
    }

    private boolean hits(Levels.Ob[] arr) {
        for (int i = 0; i < arr.length; i++) {
            Levels.Ob o = arr[i];
            if (o.kind == 5 && hasKey) continue;   // barrier opens once the key is taken
            if (o.kind == 6) continue;             // rising floor is handled by the chase check
            float ou = o.u, ov = o.v;
            if (o.kind == 1) ou += o.amp * (float) Math.sin(6.2831853 * hz() / o.period + o.phase);
            else if (o.kind == 2) ov += o.amp * (float) Math.sin(6.2831853 * hz() / o.period + o.phase);
            else if (o.kind == 3 && (float) Math.sin(6.2831853 * hz() / o.period + o.phase) <= 0.30f) continue;
            if (hitsOne(ou, ov, o)) return true;
        }
        return false;
    }

    /** How many pixels of air are left between the character and the closest live hazard.
     *  Negative means it is already touching one. One side is enough: the level is mirrored. */
    float clearance() {
        Levels.Lv lv = Levels.ALL[level];
        float best = Float.MAX_VALUE;
        best = Math.min(best, clearance(obsA));
        best = Math.min(best, clearance(obsB));
        return best == Float.MAX_VALUE ? 9999f : best;
    }

    private float clearance(Levels.Ob[] arr) {
        float best = Float.MAX_VALUE;
        for (int i = 0; i < arr.length; i++) {
            Levels.Ob o = arr[i];
            if (o.kind == 5 && hasKey) continue;
            if (o.kind == 6) continue;
            float ou = o.u, ov = o.v;
            if (o.kind == 1) ou += o.amp * (float) Math.sin(6.2831853 * hz() / o.period + o.phase);
            else if (o.kind == 2) ov += o.amp * (float) Math.sin(6.2831853 * hz() / o.period + o.phase);
            else if (o.kind == 3 && (float) Math.sin(6.2831853 * hz() / o.period + o.phase) <= 0.30f) continue;
            float gap;
            if (o.kind == 4) {
                float th = o.phase + 6.2831853f * hz() / o.period;
                float cs = (float) Math.cos(th), sn = (float) Math.sin(th);
                float dx = (u - ou) * halfW, dy = (v - ov) * fieldH;
                float lx = dx * cs + dy * sn;
                float ly = -dx * sn + dy * cs;
                float bl = o.w * halfW, hh = o.h * halfW * 0.5f;
                float ex = Math.max(Math.max(-lx, lx - bl), 0f);
                float ey = Math.max(Math.abs(ly) - hh, 0f);
                gap = (float) Math.sqrt(ex * ex + ey * ey) - r;
            } else {
                float dx = Math.abs(u - ou) * halfW - o.w * halfW * 0.5f;
                float dy = Math.abs(v - ov) * fieldH - o.h * fieldH * 0.5f;
                float cx = dx > 0 ? dx : 0f, cy = dy > 0 ? dy : 0f;
                gap = (float) Math.sqrt(cx * cx + cy * cy) - r;
            }
            if (gap < best) best = gap;
        }
        return best;
    }

    /** Circle (this character, radius r) against one box, in normalised half-space units. */
    boolean hitsOne(float ou, float ov, Levels.Ob o) {
        if (o.kind == 4) {
            float th = o.phase + 6.2831853f * hz() / o.period;
            float cs = (float) Math.cos(th), sn = (float) Math.sin(th);
            float dx = (u - ou) * halfW, dy = (v - ov) * fieldH;
            float lx = dx * cs + dy * sn;
            float ly = -dx * sn + dy * cs;
            float bl = o.w * halfW, hh = o.h * halfW * 0.5f;
            float ex = Math.max(Math.max(-lx, lx - bl), 0f);
            float ey = Math.max(Math.abs(ly) - hh, 0f);
            float rr = r * HIT_R;
            return ex * ex + ey * ey < rr * rr;
        }
        float dx = Math.abs(u - ou) * halfW - o.w * halfW * 0.5f;
        float dy = Math.abs(v - ov) * fieldH - o.h * fieldH * 0.5f;
        if (dx < 0 && dy < 0) return true;
        float cx = dx > 0 ? dx : 0f, cy = dy > 0 ? dy : 0f;
        float rr = r * HIT_R;
        return cx * cx + cy * cy < rr * rr;
    }

    float yOf(float vv) { return topPad + (1f - (vv - camV)) * fieldH; }

    Sim copy() {
        Sim s = new Sim();
        s.halfW = halfW; s.fieldH = fieldH; s.r = r; s.topPad = topPad;
        s.uMin = uMin; s.uMax = uMax; s.vMin = vMin; s.vMax = vMax;
        s.u = u; s.v = v; s.tu = tu; s.tv = tv;
        s.level = level; s.state = state; s.timer = timer; s.time = time; s.event = event;
        s.hasKey = hasKey; s.shardMask = shardMask; s.chaseV = chaseV; s.chaseStart = chaseStart;
        s.runShards = runShards; s.deaths = deaths; s.shardTotal = shardTotal; s.camV = camV;
        s.nearCd = nearCd; s.nearScan = nearScan;
        s.mech = mech; s.swapOn = swapOn; s.wallSolid = wallSolid; s.swapFlash = swapFlash;
        s.crownU = crownU; s.crownV = crownV; s.hasCrown = hasCrown;
        s.hazardScale = hazardScale; s.chaseScale = chaseScale; s.mirror = mirror; s.shardsOff = shardsOff;
        s.worldH = worldH; s.checkpointV = checkpointV; s.botPad = botPad; s.shieldT = shieldT;
        s.mode = mode;
        s.obsA = obsA; s.obsB = obsB; s.shU = shU; s.shV = shV;
        return s;
    }
}
