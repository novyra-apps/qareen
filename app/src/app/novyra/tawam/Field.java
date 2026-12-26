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
        g.clip(bm + W * 0.004f, s.topPad + H * 0.012f, W - bm - W * 0.004f, H * 0.982f);

        float yTop = s.yOf(Levels.LVH);
        float doorU = s.doorU();
        drawDoor(g, app, axis + doorU * s.halfW, lv.doorHalf * s.halfW, a, doorU, lv.doorHalf);
        drawDoor(g, app, axis - doorU * s.halfW, lv.doorHalf * s.halfW, b, doorU, lv.doorHalf);
        int topLine = Design.alpha(Design.GLASS, 0.28f);
        g.line(0, yTop, axis - (doorU + lv.doorHalf) * s.halfW, yTop, topLine, 2.5f);
        g.line(axis - (doorU - lv.doorHalf) * s.halfW, yTop, axis + (doorU - lv.doorHalf) * s.halfW, yTop, topLine, 2.5f);
        g.line(axis + (doorU + lv.doorHalf) * s.halfW, yTop, W, yTop, topLine, 2.5f);

        drawChase(g, app, W, H);
        if (s.mech == Mechanic.WALL) drawWall(g, app, W, H);
        drawObs(g, app, lv.a, 1f, a, b, W, H);
        drawObs(g, app, lv.b, -1f, a, b, W, H);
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
        if (s.state == Sim.PLAY || s.state == Sim.CLEAR) {
            float sc = 1f;
            if (s.state == Sim.PLAY && app.appear > 0f) sc = 1f + app.appear * 0.55f;
            if (s.state == Sim.CLEAR) sc = Math.max(0.25f, s.timer / Sim.CLEAR_TIME) * 1.08f;
            int skin = app.prog.skin;
            dot(g, cxA, cy, s.r * sc, a, skin);
            dot(g, cxB, cy, s.r * sc, b, skin);
        }

        for (int i = 0; i < app.fx.pn; i++) {
            float al = app.fx.life[i] / app.fx.max[i];
            g.circle(app.fx.px[i], app.fx.py[i], s.r * 0.15f * (0.4f + al), Design.alpha(app.fx.col[i], al * 0.85f));
        }

        rail(g, app, W, H);
        g.restore();
    }

    /** The tower behind the level: indigo depth, light shafts, dust. Nothing here moves, so the phone
     *  renders it once into a cached layer and blits it every frame. */
    static void staticBack(Gfx g, App app, float W, float H) {
        Sim s = app.sim;
        g.vGrad(0, 0, W, H, Design.BG1, Design.BG0);
        Design.confetti(g, W, H, app.accentA(), app.accentB());

        // the level is played on a cream board set into the violet, as in the album
        float m = W * 0.045f;
        float top = s.topPad + H * 0.012f, bot = H * 0.982f;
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
        float y0 = s.yOf(Levels.LVH);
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

    /** The wall that appears: a glass gate that warns, closes, then opens again. */
    private static void drawWall(Gfx g, App app, float W, float H) {
        Sim s = app.sim;
        float y = s.yOf(s.wallV());
        if (y < s.topPad - H * 0.1f || y > H + H * 0.1f) return;
        float h = s.fieldH * 0.030f;
        float phase = s.time % 4.4f;
        float warn = phase > 1.70f && phase < 2.60f ? (phase - 1.70f) / 0.90f : (s.wallSolid ? 1f : 0f);
        if (!s.wallSolid) {
            g.roundRectStroke(0, y - h * 0.5f, W, y + h * 0.5f, h * 0.35f,
                    Design.alpha(Design.RED, 0.16f + 0.34f * warn), 1.6f + 1.4f * warn);
            for (float x = W * 0.06f; x < W; x += W * 0.12f) {
                g.line(x, y - h * 0.20f, x + W * 0.05f, y + h * 0.20f,
                        Design.alpha(Design.RED, 0.10f + 0.25f * warn), 1.4f);
            }
            return;
        }
        g.radial(W * 0.5f, y, W * 0.70f, Design.alpha(Design.RED, 0.18f));
        g.roundRect(0, y - h * 0.5f, W, y + h * 0.5f, h * 0.35f, Design.alpha(Design.RED, 0.30f));
        Design.glassFill(g, 0, y - h * 0.5f, W, y + h * 0.5f, h * 0.35f,
                Design.alpha(0xFFFFC9CF, 0.42f), Design.alpha(0xFFA81C28, 0.22f));
        g.roundRectStroke(0, y - h * 0.5f, W, y + h * 0.5f, h * 0.35f, Design.alpha(0xFFFF8A95, 0.85f), 2.2f);
        g.line(0, y, W, y, Design.alpha(0xFFFFE9EA, 0.75f), Math.max(1.6f, h * 0.16f));
    }

    /** The rising floor: a wall of red energy with a hot top edge. */
    private static void drawChase(Gfx g, App app, float W, float H) {
        Sim s = app.sim;
        float y = s.yOf(s.chaseV);
        if (y < s.topPad - H * 0.05f || y > H + H * 0.05f) return;
        float band = s.fieldH * 0.16f;
        g.rect(0, y, W, y + band, Design.alpha(Design.PINK, 0.85f));
        g.line(0, y, W, y, Design.INK, 4f);
    }

    /** A moving or blinking hazard: a red energy bar with a hot core. */
    private static void energyBar(Gfx g, float l, float t, float r, float b, float rad, float k) {
        float h = b - t;
        if (h < 1f) return;
        float rr = Math.min(rad, h * 0.45f);
        g.roundRect(l, t + h * 0.14f, r, b + h * 0.14f, rr, Design.alpha(Design.SHADOW, 0.45f * k));
        g.roundRect(l, t, r, b, rr, Design.PINK);
        g.roundRectStroke(l, t, r, b, rr, Design.INK, Math.max(2.4f, h * 0.10f));
        g.line(l + rr * 0.9f, (t + b) * 0.5f, r - rr * 0.9f, (t + b) * 0.5f,
                Design.alpha(0xFFFFFFFF, 0.85f * k), Math.max(2f, h * 0.16f));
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
                g.radial(bl * 0.5f, 0, bl * 0.8f, Design.alpha(Design.RED, 0.22f));
                g.roundRect(0, -th2 * 0.5f, bl, th2 * 0.5f, th2 * 0.5f, Design.alpha(Design.RED, 0.55f));
                Design.glassFill(g, 0, -th2 * 0.5f, bl, th2 * 0.5f, th2 * 0.5f,
                        Design.alpha(0xFFFFC9CE, 0.40f), Design.alpha(0xFFFF3B4E, 0.15f));
                g.roundRectStroke(0, -th2 * 0.5f, bl, th2 * 0.5f, th2 * 0.5f, Design.alpha(0xFFFF9AA4, 0.85f), 1.8f);
                g.circle(0, 0, th2 * 0.92f, 0xFF2A1220);
                g.circle(0, 0, th2 * 0.62f, Design.RED);
                g.circle(0, 0, th2 * 0.26f, 0xFFFFE2E5);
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
                // the gold barrier: glass with a gold frame
                g.radial(cxp, cyp, Math.max(hw, hh) * 2.2f, Design.alpha(Design.GOLD, 0.18f));
                g.roundRect(cxp - hw, cyp - hh, cxp + hw, cyp + hh, rad, Design.alpha(Design.GOLD, 0.18f));
                Design.glassFill(g, cxp - hw, cyp - hh, cxp + hw, cyp + hh, rad,
                        Design.alpha(0xFFFFE9AE, 0.28f), Design.alpha(Design.GOLD, 0.10f));
                g.roundRectStroke(cxp - hw, cyp - hh, cxp + hw, cyp + hh, rad, Design.GOLD, 3.2f);
                for (int k = 1; k < 4; k++) {
                    float xx = cxp - hw + k * (hw * 2f / 4f);
                    g.line(xx, cyp - hh * 0.62f, xx, cyp + hh * 0.62f, Design.alpha(Design.GOLD, 0.30f), 2f);
                }
                g.line(cxp - hw + rad * 0.6f, cyp - hh + 2f, cxp + hw - rad * 0.6f, cyp - hh + 2f,
                        Design.alpha(0xFFFFF3D0, 0.55f), 2f);
            } else if (open) {
                g.roundRectStroke(cxp - hw, cyp - hh, cxp + hw, cyp + hh, rad, Design.alpha(Design.RED, 0.28f), 1.8f);
            } else if (o.kind == 1 || o.kind == 2) {
                energyBar(g, cxp - hw, cyp - hh, cxp + hw, cyp + hh, rad, 1f);
            } else {
                Design.slab(g, cxp - hw, cyp - hh, cxp + hw, cyp + hh, rad);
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
        for (int i = 0; i < lv.shU.length; i++) {
            if ((s.shardMask & (1 << i)) != 0) continue;
            for (int side = 1; side >= -1; side -= 2) {
                float x = axis + side * lv.shU[i] * s.halfW, y = s.yOf(lv.shV[i]);
                if (y < s.topPad - H * 0.08f || y > H + H * 0.08f) continue;
                Design.star(g, x, y, r * 0.92f, Design.GOLD);
            }
        }
    }

    /** The rail on the right: how far up this level the pair has climbed, and the level count. */
    private static void rail(Gfx g, App app, float W, float H) {
        Sim s = app.sim;
        int a = app.accentA(), b = app.accentB();
        float x = W * 0.958f;
        float top = s.topPad + H * 0.085f;
        float bot = H * 0.905f;
        float w = Math.max(2.2f, W * 0.008f);
        float frac = Math.max(0f, Math.min(1f, s.v / Levels.LVH));
        float fy = bot - (bot - top) * frac;

        for (float ty = top; ty < bot; ty += w * 4.2f) {
            g.roundRect(x - w * 0.5f, ty, x + w * 0.5f, Math.min(bot, ty + w * 1.8f), w * 0.5f, Design.alpha(Design.INK, 0.35f));
        }
        Design.star(g, x, fy, w * 2.6f, Design.GOLD);

        Design.ratio(g, Design.ar(s.level + 1), Design.ar(Levels.ALL.length), x - w * 5.4f, top + H * 0.008f,
                Design.tiny(W) * 0.92f, Design.alpha(Design.TXT2, 0.80f), false);
    }
}
