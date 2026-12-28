package app.novyra.tawam;

/** Draws one level inside the glass tower: stacked glass floors with reflections, light shafts from
 *  above, glossy orbs, red energy hazards, and a rail on the right that shows the climb. */
final class Field {

    private Field() { }

    static void draw(Gfx g, App app, float W, float H) {
        Sim s = app.sim;
        Levels.Lv lv = Levels.ALL[s.level];
        int a = app.accentA(), b = app.accentB();
        float axis = W * 0.5f;

        if (!app.bgCached) staticBack(g, app, W, H);
        motion(g, app, W, H);

        // everything in the level is clipped to the board, so nothing can spill onto the violet
        // or up into the HUD band
        float bm = W * 0.045f;
        g.save();
        g.clip(bm + W * 0.004f, s.topPad + H * 0.012f, W - bm - W * 0.004f, H * 0.982f - s.botPad);

        float yTop = s.yOf(s.worldH);
        float doorU = s.doorU();
        drawDoor(g, app, axis + doorU * s.halfW, lv.doorHalf * s.halfW, a, doorU, lv.doorHalf);
        drawDoor(g, app, axis - doorU * s.halfW, lv.doorHalf * s.halfW, b, doorU, lv.doorHalf);
        int topLine = Design.alpha(Design.GLASS, 0.28f);
        g.line(0, yTop, axis - (doorU + lv.doorHalf) * s.halfW, yTop, topLine, 2.5f);
        g.line(axis - (doorU - lv.doorHalf) * s.halfW, yTop, axis + (doorU - lv.doorHalf) * s.halfW, yTop, topLine, 2.5f);
        g.line(axis + (doorU + lv.doorHalf) * s.halfW, yTop, W, yTop, topLine, 2.5f);

        drawChase(g, app, W, H);
        if (s.mech == Mechanic.WALL) drawWall(g, app, W, H);
        drawObs(g, app, s.obsA, 1f, a, b, W, H);
        drawObs(g, app, s.obsB, -1f, a, b, W, H);
        drawPickups(g, app, lv, a, b, W, H);

        for (int i = 0; i < app.fx.tn; i++) {
            int k = (app.fx.ti - 1 - i + Fx.TRAIL * 2) % Fx.TRAIL;
            float al = (1f - i / (float) app.fx.tn) * 0.20f;
            float uu = app.fx.tu[k], vv = app.fx.tv[k];
            float rr = s.r * (0.52f - i * 0.030f);
            g.circle(axis + uu * s.halfW, s.yOf(vv), rr, Design.alpha(a, al * 1.6f));
            g.circle(axis - uu * s.halfW, s.yOf(vv), rr, Design.alpha(b, al * 1.6f));
        }

        float cxA = axis + s.u * s.halfW, cxB = axis - s.u * s.halfW, cy = s.yOf(s.v);
        // a thumb resting on a twin hides it. The twin under the finger is drawn faint, and the
        // touch pass at the end of the frame draws a lifted copy above the thumb instead.
        boolean covA = app.fingerOn && s.state == Sim.PLAY && near(app.fingerX, app.fingerY, cxA, cy, s.r * COVER_R);
        boolean covB = app.fingerOn && s.state == Sim.PLAY && near(app.fingerX, app.fingerY, cxB, cy, s.r * COVER_R);
        if (s.state == Sim.PLAY || s.state == Sim.CLEAR) {
            float sc = 1f;
            if (s.state == Sim.PLAY && app.appear > 0f) sc = 1f + app.appear * 0.55f;
            if (s.state == Sim.CLEAR) sc = Math.max(0.25f, s.timer / Sim.CLEAR_TIME) * 1.08f;
            int skin = app.prog.skin;
            dot(g, cxA, cy, s.r * sc, covA ? Design.alpha(a, 0.34f) : a, skin);
            dot(g, cxB, cy, s.r * sc, covB ? Design.alpha(b, 0.34f) : b, skin);
        }

        for (int i = 0; i < app.fx.pn; i++) {
            float al = app.fx.life[i] / app.fx.max[i];
            g.circle(app.fx.px[i], app.fx.py[i], s.r * 0.15f * (0.4f + al), Design.alpha(app.fx.col[i], al * 0.85f));
        }

        // dark: the player sees a window around the pair and nothing else
        if (s.mode == Modes.DARK && s.state == Sim.PLAY) {
            float py = s.yOf(s.v), win = H * 0.18f;
            float top = s.topPad + H * 0.012f, bot = H * 0.982f - s.botPad;
            // the dark above falls away hard, the dark below stays light: the bottom of the field
            // is where the thumb and the retry buttons live, and they must stay readable
            // one true gradient each way, not stacked bands: the steps read as grey stripes on a
            // cream board. The colour is the violet-black of the frame, so the dark looks like the
            // dark of the app rather than a grey veil, and the window around the pair stays clear.
            int dark = 0xFF0B0510;
            // the window is the middle of the field, not the exact pixel the player is on: the
            // camera keeps them near the middle anyway, and this way the fade covers the same
            // part of the field on every level, empty or full
            float cyWin = (top + bot) * 0.5f;
            float upTop = Math.max(top, cyWin - win);
            float dnBot = Math.min(bot, cyWin + win);
            // two linear gradients a side, joined where the alpha is already low: the border goes
            // dark fast, the last stretch into the window is gentle, and the join is invisible
            // because both sides of it carry the same alpha. No flat strip, so no scanlines.
            float upMid = top + (upTop - top) * 0.58f;
            float dnMid = dnBot + (bot - dnBot) * 0.58f;
            if (upTop > top) {
                g.vGrad(0, top, W, upMid, Design.alpha(dark, 0.97f), Design.alpha(dark, 0.22f));
                g.vGrad(0, upMid, W, upTop, Design.alpha(dark, 0.22f), Design.alpha(dark, 0.00f));
            }
            if (dnBot < bot) {
                g.vGrad(0, dnBot, W, dnMid, Design.alpha(dark, 0.00f), Design.alpha(dark, 0.24f));
                g.vGrad(0, dnMid, W, bot, Design.alpha(dark, 0.24f), Design.alpha(dark, 0.90f));
            }
        }
        // the death holds here: the board dims and the twins are gone, so the frozen level
        // reads as stopped rather than as a level that is still running
        if (s.state == Sim.DIE) {
            float m2 = W * 0.045f;
            g.roundRect(m2, s.topPad + H * 0.012f, W - m2, H * 0.982f - s.botPad, W * 0.055f, Design.alpha(Design.INK, 0.12f));
        }
        // the thumb: the stick it is holding, and a lifted copy of any twin it is covering
        touch(g, app, cxA, cxB, cy, covA, covB);
        g.restore();
        rail(g, app, W, H);
    }

    /** How near a thumb has to be, in twin radii, to hide a twin, and how far the lifted copy rises,
     *  as a fraction of the field height: enough to clear the thumb, well inside a shard's reach. */
    static final float COVER_R = 2.05f, GHOST_LIFT = 0.085f;

    private static boolean near(float ax, float ay, float bx, float by, float d) {
        float dx = ax - bx, dy = ay - by;
        return dx * dx + dy * dy <= d * d;
    }

    /** The control drawn where the thumb is: the stick's base and knob, a ring on the finger, and a
     *  full copy of a twin the thumb is covering, raised clear of it. Nothing here changes the level;
     *  it only lets the player see the thumb and the pair at the same time. */
    private static void touch(Gfx g, App app, float cxA, float cxB, float cy, boolean covA, boolean covB) {
        Sim s = app.sim;
        if (s.state != Sim.PLAY) return;
        float lw = Math.max(2f, s.r * 0.09f);
        if (s.ctl == Ctl.STICK) {
            // the stick exists only while the thumb is down, and only where it landed: nothing on
            // the field before the touch, nothing after the lift, and no dark disc over the level
            if (s.stickOn) {
                int ring = Design.alpha(Design.INK, 0.34f);
                g.circle(s.stickBaseX, s.stickBaseY, s.stickR, Design.alpha(Design.INK, 0.05f));
                g.arc(s.stickBaseX, s.stickBaseY, s.stickR, 0f, 360f, ring, lw);
                float kx = s.stickBaseX + s.stickDx * s.stickR * 0.62f;
                float ky = s.stickBaseY + s.stickDy * s.stickR * 0.62f;
                float kr = s.stickR * 0.30f;
                g.circle(kx, ky, kr, Design.alpha(Design.INK, 0.18f));
                g.arc(kx, ky, kr, 0f, 360f, Design.alpha(Design.INK, 0.34f), lw);
            }
            if (!app.fingerOn) return;
            if (covA) ghost(g, app, cxA, cy, s.r, app.accentA());
            if (covB) ghost(g, app, cxB, cy, s.r, app.accentB());
            return;
        }
        if (!app.fingerOn) return;
        // the thumb itself: a ring where it sits, so a drag has a visible centre
        g.circle(app.fingerX, app.fingerY, s.r * 0.92f, Design.alpha(Design.ONBG, 0.13f));
        g.arc(app.fingerX, app.fingerY, s.r * 0.92f, 0f, 360f, Design.alpha(Design.INK, 0.26f), Math.max(1.6f, s.r * 0.07f));
        if (covA) ghost(g, app, cxA, cy, s.r, app.accentA());
        if (covB) ghost(g, app, cxB, cy, s.r, app.accentB());
    }

    /** The covered twin: a shadow on its real spot, a thin line up, and a full copy above the thumb,
     *  so the copy is never mistaken for the place the twin is actually at. */
    private static void ghost(Gfx g, App app, float x, float y, float r, int col) {
        Sim s = app.sim;
        float gy = Math.min(y, app.fingerY) - s.fieldH * GHOST_LIFT;
        float top = s.topPad + r * 1.2f;
        if (gy < top) gy = top;
        g.circle(x, y + r * 0.55f, r * 0.92f, Design.alpha(Design.SHADOW, 0.28f));
        g.line(x, y - r, x, gy + r, Design.alpha(Design.INK, 0.22f), Math.max(1.4f, r * 0.10f));
        Design.orb(g, x, gy, r, Design.alpha(col, 0.94f), app.prog.skin);
    }

    /** The tower behind the level: indigo depth, light shafts, dust. Nothing here moves, so the phone
     *  renders it once into a cached layer and blits it every frame. */
    static void staticBack(Gfx g, App app, float W, float H) {
        Sim s = app.sim;
        g.vGrad(0, 0, W, H, Design.BG1, Design.BG0);
        Design.confetti(g, W, H, app.accentA(), app.accentB());

        // the level is played on a cream board set into the violet, as in the album
        float m = W * 0.045f;
        float top = s.topPad + H * 0.012f, bot = H * 0.982f - s.botPad;
        g.roundRect(m, top + H * 0.008f, W - m, bot + H * 0.008f, W * 0.055f, Design.alpha(Design.SHADOW, 0.55f));
        g.roundRect(m, top, W - m, bot, W * 0.055f, Design.CREAM);
        g.roundRectStroke(m, top, W - m, bot, W * 0.055f, Design.INK, Math.max(3f, W * 0.007f));
        seam(g, app, W, H);
    }

    /** The far floors drifting past as the pair climbs: two cheap strokes each, no gradients. */
    static void motion(Gfx g, App app, float W, float H) { }

    /** The mirror line, as a lit seam in glass. */
    private static void seam(Gfx g, App app, float W, float H) {
        Sim s = app.sim;
        float axis = W * 0.5f, y = s.yOf(s.v);
        float dash = W * 0.016f;
        for (float x = axis - W * 0.34f; x < axis + W * 0.34f; x += dash * 1.9f) {
            g.roundRect(x, y - W * 0.003f, Math.min(axis + W * 0.34f, x + dash), y + W * 0.003f,
                    W * 0.003f, Design.alpha(Design.INK, 0.45f));
        }
    }

    static void dot(Gfx g, float x, float y, float r, int col, int style) {
        Design.orb(g, x, y, r, col, style);
    }

    /** A door as an arch cut into the glass, glowing in the character's colour. */
    private static void drawDoor(Gfx g, App app, float x, float halfPx, int col, float doorU, float doorHalf) {
        Sim s = app.sim;
        float y0 = s.yOf(s.worldH);
        float h = s.fieldH * 0.12f;
        boolean near = Math.abs(s.u - doorU) <= doorHalf;
        float arch = halfPx;
        float glow = near ? 1f : 0.55f;

        float w = Math.max(2.6f, halfPx * 0.13f);
        g.roundRect(x - halfPx, y0, x + halfPx, y0 + arch * 2f, arch, Design.YEL);
        g.rect(x - halfPx, y0 + arch, x + halfPx, y0 + h, Design.alpha(Design.YEL, 0.55f));
        g.arc(x, y0 + arch, arch - w * 0.5f, 180f, 180f, Design.INK, w);
        g.line(x - halfPx, y0 + arch, x - halfPx, y0 + h, Design.INK, w);
        g.line(x + halfPx, y0 + arch, x + halfPx, y0 + h, Design.INK, w);
        g.line(x - halfPx, y0 + h, x + halfPx, y0 + h, Design.INK, w * 1.1f);
        g.circle(x, y0 + arch * 0.95f, Math.max(2f, halfPx * 0.16f), Design.alpha(0xFFFFFFFF, near ? 0.95f : 0.70f));
    }

    /** The wall that appears: a hazard gate that warns first, closes, then opens again.
     *  Nothing about it is timed here; it only draws what the sim already decided. */
    private static void drawWall(Gfx g, App app, float W, float H) {
        Sim s = app.sim;
        float y = s.yOf(s.wallV());
        if (y < s.topPad - H * 0.1f || y > H + H * 0.1f) return;
        float h = s.fieldH * 0.030f;
        float phase = s.time % 4.4f;
        float warn = phase > 1.70f && phase < 2.60f ? (phase - 1.70f) / 0.90f : (s.wallSolid ? 1f : 0f);
        float th = h * 1.05f;   // the warning sign's radius

        if (!s.wallSolid) {
            // an empty slot with the sign at both ends: the warning is the whole message
            float dash = W * 0.028f;
            for (float x = W * 0.05f; x < W - dash; x += dash * 2f) {
                g.roundRect(x, y - h * 0.07f, Math.min(W - W * 0.05f, x + dash), y + h * 0.07f, h * 0.07f,
                        Design.alpha(Design.INK, 0.16f + 0.34f * warn));
            }
            float pulse = 0.55f + 0.45f * (float) Math.abs(Math.sin(phase * 6.0f));
            float lit = 0.45f + 0.55f * Math.max(warn, pulse * 0.7f);
            if (warn > 0.02f) {
                g.roundRect(0, y - h * 0.5f, W, y + h * 0.5f, h * 0.30f, Design.alpha(Design.YEL, 0.10f + 0.22f * warn));
            }
            warnSign(g, W * 0.14f, y, th, lit);
            warnSign(g, W * 0.86f, y, th, lit);
            return;
        }
        // closed: ink band with the album's warning stripes, and a sign on each end
        float rr = h * 0.30f;
        g.roundRect(0, y - h * 0.5f + h * 0.14f, W, y + h * 0.5f + h * 0.14f, rr, Design.alpha(Design.SHADOW, 0.45f));
        g.roundRect(0, y - h * 0.5f, W, y + h * 0.5f, rr, Design.YEL);
        g.save();
        g.clip(0, y - h * 0.5f, W, y + h * 0.5f);
        for (float x = -h; x < W + h; x += h * 0.9f) {
            g.poly(new float[]{x, y + h * 0.5f, x + h * 0.45f, y + h * 0.5f, x + h * 0.95f, y - h * 0.5f,
                    x + h * 0.5f, y - h * 0.5f}, Design.alpha(Design.INK, 0.82f));
        }
        g.restore();
        g.roundRectStroke(0, y - h * 0.5f, W, y + h * 0.5f, rr, Design.INK, Math.max(2.4f, h * 0.14f));
        warnSign(g, W * 0.14f, y, th * 1.15f, 1f);
        warnSign(g, W * 0.86f, y, th * 1.15f, 1f);
    }

    /** A yellow triangle with an ink mark inside: the album's "watch out". */
    private static void warnSign(Gfx g, float x, float y, float r, float k) {
        float[] p = {x, y - r, x + r * 0.92f, y + r * 0.72f, x - r * 0.92f, y + r * 0.72f};
        g.poly(p, 6, Design.alpha(Design.INK, 0.35f * k));
        float[] q = {x, y - r * 0.92f, x + r * 0.84f, y + r * 0.62f, x - r * 0.84f, y + r * 0.62f};
        g.poly(q, 6, Design.alpha(Design.YEL, k));
        g.polyStroke(q, 6, Design.alpha(Design.INK, k), Math.max(1.8f, r * 0.16f));
        g.line(x, y - r * 0.30f, x, y + r * 0.16f, Design.alpha(Design.INK, k), Math.max(1.8f, r * 0.16f));
        g.circle(x, y + r * 0.38f, Math.max(1.2f, r * 0.09f), Design.alpha(Design.INK, k));
    }

    /** The rising floor: a band of teeth that keeps coming. */
    private static void drawChase(Gfx g, App app, float W, float H) {
        Sim s = app.sim;
        float y = s.yOf(s.chaseV);
        if (y < s.topPad - H * 0.05f || y > H + H * 0.05f) return;
        float band = s.fieldH * 0.16f;
        g.rect(0, y, W, y + band, Design.PINK);
        g.save();
        g.clip(0, y, W, y + band);
        float d = W * 0.055f;
        for (float x = -d; x < W + d; x += d) {
            g.poly(new float[]{x, y + band, x + d * 0.5f, y + band, x + d * 0.5f + band * 0.55f, y,
                    x + d * 0.5f + band * 0.55f - d * 0.5f, y}, Design.alpha(Design.INK, 0.22f));
        }
        g.restore();
        // the teeth on the edge, so the hazard points at the player
        float tw = W * 0.035f;
        for (float x = 0f; x < W + tw; x += tw * 2f) {
            g.poly(new float[]{x, y, x + tw, y, x + tw * 0.5f, y - tw * 0.85f}, Design.INK);
        }
        g.line(0, y, W, y, Design.INK, 3f);
    }

    /** A solid wall: ink brick with cream mortar, so it reads as "this does not move". */
    private static void brickWall(Gfx g, float l, float t, float r, float b, float rad) {
        float w = r - l, h = b - t;
        if (w < 1f || h < 1f) return;
        float rr = Math.min(rad, Math.min(w, h) * 0.30f);
        float ink = Math.max(1.6f, Math.min(w, h) * 0.10f);
        g.roundRect(l, t + h * 0.10f, r, b + h * 0.10f, rr, Design.alpha(Design.SHADOW, 0.42f));
        g.roundRect(l, t, r, b, rr, Design.INK);
        g.save();
        g.clipRound(l, t, r, b, rr);
        // a running bond: courses of bricks, each course offset by half a brick
        float cell = Math.max(9f, Math.min(w, h) * 0.42f);
        int rows = Math.max(3, Math.min(7, Math.round(h / cell)));
        int cols = Math.max(1, Math.round(w / cell));
        float ch = h / rows, cw = w / cols;
        float mortar = Math.max(1.1f, Math.min(ch, cw) * 0.11f);
        for (int i = 1; i < rows; i++) {
            g.rect(l, t + i * ch - mortar * 0.5f, r, t + i * ch + mortar * 0.5f, Design.alpha(Design.CREAM, 0.28f));
        }
        for (int i = 0; i < rows; i++) {
            for (int j = 0; j <= cols; j++) {
                float jx = l + cw * (j + (i % 2 == 0 ? 0f : 0.5f));
                if (jx < l + cw * 0.18f || jx > r - cw * 0.18f) continue;
                g.rect(jx - mortar * 0.5f, t + i * ch, jx + mortar * 0.5f, t + (i + 1) * ch,
                        Design.alpha(Design.CREAM, 0.28f));
            }
        }
        g.restore();
        g.roundRectStroke(l, t, r, b, rr, Design.INK, ink);
        g.line(l + rr * 0.8f, t + ink * 0.7f, r - rr * 0.8f, t + ink * 0.7f, Design.alpha(Design.CREAM, 0.35f), ink * 0.8f);
    }

    /** A hazard that moves: the album's pink bar, with arrows and a track that say which way. */
    private static void movingBar(Gfx g, float l, float t, float r, float b, float rad, boolean vertical) {
        float w = r - l, h = b - t;
        if (w < 1f || h < 1f) return;
        float rr = Math.min(rad, Math.min(w, h) * 0.45f);
        float ink = Math.max(2.2f, Math.min(w, h) * 0.12f);
        g.roundRect(l, t + h * 0.12f, r, b + h * 0.12f, rr, Design.alpha(Design.SHADOW, 0.42f));
        g.roundRect(l, t, r, b, rr, Design.PINK);
        g.roundRectStroke(l, t, r, b, rr, Design.INK, ink);
        float cx = (l + r) * 0.5f, cy = (t + b) * 0.5f;
        float s = Math.min(w, h) * 0.26f;
        if (vertical) {
            chevron(g, cx, t + s * 1.35f, s, -1, Design.alpha(0xFFFFFFFF, 0.92f));
            chevron(g, cx, b - s * 1.35f, s, 1, Design.alpha(0xFFFFFFFF, 0.92f));
        } else {
            chevron(g, l + s * 1.35f, cy, s, -2, Design.alpha(0xFFFFFFFF, 0.92f));
            chevron(g, r - s * 1.35f, cy, s, 2, Design.alpha(0xFFFFFFFF, 0.92f));
        }
    }

    /** A chevron pointing along a hazard's travel: dir -1 up, 1 down, -2 left, 2 right. */
    private static void chevron(Gfx g, float x, float y, float s, int dir, int col) {
        float w = s * 0.62f;
        if (dir == -1) g.poly(new float[]{x - w, y + s * 0.42f, x + w, y + s * 0.42f, x, y - s * 0.50f}, col);
        else if (dir == 1) g.poly(new float[]{x - w, y - s * 0.42f, x + w, y - s * 0.42f, x, y + s * 0.50f}, col);
        else if (dir == -2) g.poly(new float[]{x + s * 0.42f, y - w, x + s * 0.42f, y + w, x - s * 0.50f, y}, col);
        else g.poly(new float[]{x - s * 0.42f, y - w, x - s * 0.42f, y + w, x + s * 0.50f, y}, col);
    }

    /** A keyhole, the album's way of saying "this one wants the key". */
    private static void keyhole(Gfx g, float x, float y, float r, int col) {
        g.circle(x, y - r * 0.28f, r * 0.62f, col);
        g.poly(new float[]{x - r * 0.30f, y + r * 0.02f, x + r * 0.30f, y + r * 0.02f,
                x + r * 0.46f, y + r * 0.92f, x - r * 0.46f, y + r * 0.92f}, col);
    }

    /** A gate that opens and closes: two lamps show whether it is passable right now. */
    private static void gateBar(Gfx g, float l, float t, float r, float b, float rad, boolean open) {
        float w = r - l, h = b - t;
        if (w < 1f || h < 1f) return;
        float rr = Math.min(rad, Math.min(w, h) * 0.45f);
        float ink = Math.max(2.2f, Math.min(w, h) * 0.12f);
        if (!open) {
            g.roundRect(l, t + h * 0.12f, r, b + h * 0.12f, rr, Design.alpha(Design.SHADOW, 0.42f));
            g.roundRect(l, t, r, b, rr, Design.PINK);
            g.roundRectStroke(l, t, r, b, rr, Design.INK, ink);
        } else {
            // open: the posts stay, the barrier is gone - the gap is the message
            float pw = Math.max(2.6f, Math.min(w, h) * 0.22f);
            g.roundRect(l, t, l + pw, b, pw * 0.4f, Design.alpha(Design.INK, 0.45f));
            g.roundRect(r - pw, t, r, b, pw * 0.4f, Design.alpha(Design.INK, 0.45f));
        }
        float lr = Math.max(2.2f, Math.min(w, h) * 0.15f);
        float ly = t + lr * 1.6f;
        g.circle(l + lr * 1.7f, ly, lr, Design.alpha(open ? Design.YEL : Design.INK, open ? 0.55f : 1f));
        g.circle(r - lr * 1.7f, ly, lr, Design.alpha(open ? Design.YEL : Design.INK, open ? 0.55f : 1f));
    }

    /** The path a hazard travels, as a quiet dashed line: it says "this comes and goes". */
    private static void dashes(Gfx g, float x0, float y0, float x1, float y1, boolean vertical, float d) {
        if (vertical) {
            if (y1 <= y0) return;
            for (float y = y0; y < y1; y += d * 2f) {
                g.roundRect(x0 - d * 0.14f, y, x0 + d * 0.14f, Math.min(y1, y + d), d * 0.14f,
                        Design.alpha(Design.INK, 0.13f));
            }
        } else {
            if (x1 <= x0) return;
            for (float x = x0; x < x1; x += d * 2f) {
                g.roundRect(x, y0 - d * 0.14f, Math.min(x1, x + d), y0 + d * 0.14f, d * 0.14f,
                        Design.alpha(Design.INK, 0.13f));
            }
        }
    }

    private static void drawObs(Gfx g, App app, Levels.Ob[] arr, float side, int ca, int cb, float W, float H) {
        Sim s = app.sim;
        float axis = W * 0.5f;
        for (int i = 0; i < arr.length; i++) {
            Levels.Ob o = arr[i];
            if (o.kind == 6) continue;
            if (o.kind == 5 && s.hasKey) continue;
            float ou = o.u, ov = o.v;
            boolean open = false;
            if (o.kind == 1) ou += o.amp * (float) Math.sin(6.2831853 * s.hz() / o.period + o.phase);
            else if (o.kind == 2) ov += o.amp * (float) Math.sin(6.2831853 * s.hz() / o.period + o.phase);
            else if (o.kind == 3) open = (float) Math.sin(6.2831853 * s.hz() / o.period + o.phase) <= 0.30f;

            if (o.kind == 4) {
                float th = o.phase + 6.2831853f * s.hz() / o.period;
                float bl = o.w * s.halfW, th2 = o.h * s.halfW;
                g.save();
                if (side < 0) { g.translate(axis, 0); g.scale(-1f, 1f); g.translate(-axis, 0); }
                g.translate(axis + ou * s.halfW, s.yOf(ov));
                g.rotate((float) Math.toDegrees(th));
                g.roundRect(0, -th2 * 0.5f + th2 * 0.16f, bl, th2 * 0.5f + th2 * 0.16f, th2 * 0.5f,
                        Design.alpha(Design.SHADOW, 0.40f));
                g.roundRect(0, -th2 * 0.5f, bl, th2 * 0.5f, th2 * 0.5f, Design.PINK);
                g.roundRectStroke(0, -th2 * 0.5f, bl, th2 * 0.5f, th2 * 0.5f, Design.INK,
                        Math.max(2.2f, th2 * 0.16f));
                g.circle(bl * 0.52f, 0, th2 * 0.20f, Design.alpha(0xFFFFFFFF, 0.85f));
                // the hub, and an arrow around it that says the thing turns
                g.circle(0, 0, th2 * 1.02f, Design.INK);
                g.circle(0, 0, th2 * 0.66f, Design.YEL);
                g.circle(0, 0, th2 * 0.24f, Design.alpha(Design.INK, 0.85f));
                g.arc(0, 0, th2 * 1.42f, 40f, 120f, Design.alpha(Design.INK, 0.55f), Math.max(1.8f, th2 * 0.16f));
                float ax = (float) Math.cos(Math.toRadians(40f)) * th2 * 1.42f;
                float ay = (float) Math.sin(Math.toRadians(40f)) * th2 * 1.42f;
                g.poly(new float[]{ax - th2 * 0.30f, ay - th2 * 0.10f, ax + th2 * 0.34f, ay - th2 * 0.02f,
                        ax + th2 * 0.06f, ay + th2 * 0.40f}, Design.alpha(Design.INK, 0.55f));
                g.restore();
                continue;
            }

            float cxp = axis + side * ou * s.halfW;
            float cyp = s.yOf(ov);
            float hw = o.w * s.halfW * 0.5f;
            float hh = o.h * s.fieldH * 0.5f;
            if (cyp + hh < s.topPad - H * 0.1f || cyp - hh > H + H * 0.1f) continue;
            float rad = Math.min(hw, hh) * 0.5f;

            if (o.kind == 5) {
                // the locked gate: a gold slab with keyholes, so it reads as "find the key"
                float rr2 = Math.min(rad, hh * 0.55f);
                g.radial(cxp, cyp, Math.max(hw, hh) * 2.0f, Design.alpha(Design.GOLD, 0.16f));
                g.roundRect(cxp - hw, cyp - hh + hh * 0.16f, cxp + hw, cyp + hh + hh * 0.16f, rr2,
                        Design.alpha(Design.SHADOW, 0.35f));
                g.roundRect(cxp - hw, cyp - hh, cxp + hw, cyp + hh, rr2, Design.alpha(0xFFFFE3A8, 0.92f));
                g.roundRectStroke(cxp - hw, cyp - hh, cxp + hw, cyp + hh, rr2, Design.INK, Math.max(2.4f, hh * 0.16f));
                int kn = Math.max(1, Math.min(4, Math.round(hw / Math.max(1f, hh * 2.6f))));
                float step = hw * 2f / kn;
                for (int k = 0; k < kn; k++) {
                    keyhole(g, cxp - hw + step * (k + 0.5f), cyp, hh * 0.52f, Design.INK);
                }
            } else if (o.kind == 3) {
                gateBar(g, cxp - hw, cyp - hh, cxp + hw, cyp + hh, rad, open);
            } else if (o.kind == 1 || o.kind == 2) {
                // the track first, so the bar reads as something that travels it
                float pad = Math.min(hw, hh) * 0.55f;
                if (o.kind == 2) {
                    float y0 = s.yOf(o.v - o.amp), y1 = s.yOf(o.v + o.amp);
                    dashes(g, cxp, Math.min(y0, y1) + pad, cxp, Math.max(y0, y1) - pad, true, Math.max(3f, hw * 0.55f));
                } else {
                    float x0 = axis + side * (o.u - o.amp) * s.halfW, x1 = axis + side * (o.u + o.amp) * s.halfW;
                    dashes(g, Math.min(x0, x1) + pad, cyp, Math.max(x0, x1) - pad, cyp, false, Math.max(3f, hh * 0.35f));
                }
                movingBar(g, cxp - hw, cyp - hh, cxp + hw, cyp + hh, rad, o.kind == 2);
            } else {
                brickWall(g, cxp - hw, cyp - hh, cxp + hw, cyp + hh, rad);
            }
        }
    }

    private static void drawPickups(Gfx g, App app, Levels.Lv lv, int ca, int cb, float W, float H) {
        Sim s = app.sim;
        float axis = W * 0.5f, r = s.r * 0.92f;
        if (lv.hasKey() && !s.hasKey) {
            for (int side = 1; side >= -1; side -= 2) {
                float x = axis + side * lv.keyU * s.halfW, y = s.yOf(lv.keyV);
                if (y < s.topPad - H * 0.08f || y > H + H * 0.08f) continue;
                float pulse = 1f + 0.10f * (float) Math.sin(s.time * 5.0);
                g.radial(x, y, r * 4.2f * pulse, Design.alpha(Design.GOLD, 0.24f));
                g.arc(x - r * 0.42f, y, r * 0.62f, 0, 360, Design.GOLD, 4f);
                g.line(x + r * 0.16f, y, x + r * 1.2f, y, Design.GOLD, 4f);
                g.line(x + r * 1.2f, y, x + r * 1.2f, y + r * 0.52f, Design.GOLD, 4f);
                g.line(x + r * 0.76f, y, x + r * 0.76f, y + r * 0.4f, Design.GOLD, 4f);
            }
        }
        // the optional hard path: a gold crown on the far side, high up
        if (!s.hasCrown) {
            for (int side = 1; side >= -1; side -= 2) {
                float x = axis + side * s.crownU * s.halfW, y = s.yOf(s.crownV);
                if (y > s.topPad - H * 0.08f && y < H + H * 0.08f) {
                    float pulse = 1f + 0.10f * (float) Math.sin(s.time * 4.2);
                    g.radial(x, y, r * 3.6f * pulse, Design.alpha(Design.GOLD, 0.30f));
                    g.arc(x, y, r * 1.15f, 0f, 360f, Design.alpha(Design.GOLD, 0.85f), 2.4f);
                    float w = r * 0.72f, hh = r * 0.48f;
                    g.poly(new float[]{x - w, y + hh, x - w, y - hh * 0.35f, x - w * 0.42f, y + hh * 0.22f,
                            x, y - hh * 0.78f, x + w * 0.42f, y + hh * 0.22f, x + w, y - hh * 0.35f, x + w, y + hh},
                            Design.GOLD);
                }
            }
        }
        if (s.shardsOff) return;
        for (int i = 0; i < s.shU.length; i++) {
            if ((s.shardMask & (1 << i)) != 0) continue;
            for (int side = 1; side >= -1; side -= 2) {
                float x = axis + side * s.shU[i] * s.halfW, y = s.yOf(s.shV[i]);
                if (y < s.topPad - H * 0.08f || y > H + H * 0.08f) continue;
                Design.star(g, x, y, r * 0.92f, Design.GOLD);
            }
        }
    }

    /** The climb rail: how far up this level the pair has climbed. It sits in the violet margin to the
     *  right of the board, entirely inside the screen, so nothing of it is ever cut off. */
    private static void rail(Gfx g, App app, float W, float H) {
        Sim s = app.sim;
        float board = W * 0.045f;                       // the board's own margin
        float x = W - board * 0.55f;                     // halfway between the board edge and the screen edge
        float top = s.topPad + H * 0.055f;
        float bot = H * 0.895f - s.botPad;
        float w = Math.max(2.0f, W * 0.007f);
        float frac = Math.max(0f, Math.min(1f, s.v / s.worldH));
        float fy = bot - (bot - top) * frac;

        for (float ty = top; ty < bot; ty += w * 4.2f) {
            g.roundRect(x - w * 0.5f, ty, x + w * 0.5f, Math.min(bot, ty + w * 1.8f), w * 0.5f,
                    Design.alpha(Design.ONBG, 0.42f));
        }
        Design.star(g, x, fy, w * 2.4f, Design.GOLD);
    }
}
