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

        backdrop(g, app, W, H);
        seam(g, app, W, H);

        float yTop = s.yOf(Levels.LVH);
        drawDoor(g, app, axis + lv.doorU * s.halfW, lv.doorHalf * s.halfW, a, lv);
        drawDoor(g, app, axis - lv.doorU * s.halfW, lv.doorHalf * s.halfW, b, lv);
        int topLine = Design.alpha(Design.GLASS, 0.28f);
        g.line(0, yTop, axis - (lv.doorU + lv.doorHalf) * s.halfW, yTop, topLine, 2.5f);
        g.line(axis - (lv.doorU - lv.doorHalf) * s.halfW, yTop, axis + (lv.doorU - lv.doorHalf) * s.halfW, yTop, topLine, 2.5f);
        g.line(axis + (lv.doorU + lv.doorHalf) * s.halfW, yTop, W, yTop, topLine, 2.5f);

        drawChase(g, app, W, H);
        drawObs(g, app, lv.a, 1f, a, b, W, H);
        drawObs(g, app, lv.b, -1f, a, b, W, H);
        drawPickups(g, app, lv, a, b, W, H);

        for (int i = 0; i < app.fx.tn; i++) {
            int k = (app.fx.ti - 1 - i + Fx.TRAIL * 2) % Fx.TRAIL;
            float al = (1f - i / (float) app.fx.tn) * 0.20f;
            float uu = app.fx.tu[k], vv = app.fx.tv[k];
            float rr = s.r * (0.60f - i * 0.030f);
            g.radial(axis + uu * s.halfW, s.yOf(vv), rr * 1.5f, Design.alpha(a, al));
            g.radial(axis - uu * s.halfW, s.yOf(vv), rr * 1.5f, Design.alpha(b, al));
        }

        float cxA = axis + s.u * s.halfW, cxB = axis - s.u * s.halfW, cy = s.yOf(s.v);
        if (s.state == Sim.PLAY || s.state == Sim.CLEAR) {
            float sc = 1f;
            if (s.state == Sim.PLAY && app.appear > 0f) sc = 1f + app.appear * 0.55f;
            if (s.state == Sim.CLEAR) sc = Math.max(0.25f, s.timer / Sim.CLEAR_TIME) * 1.08f;
            dot(g, cxA, cy, s.r * sc, a);
            dot(g, cxB, cy, s.r * sc, b);
        }

        for (int i = 0; i < app.fx.pn; i++) {
            float al = app.fx.life[i] / app.fx.max[i];
            g.circle(app.fx.px[i], app.fx.py[i], s.r * 0.15f * (0.4f + al), Design.alpha(app.fx.col[i], al * 0.85f));
        }

        rail(g, app, W, H);
    }

    /** The tower behind the level: indigo depth, light shafts, far glass floors drifting with the climb. */
    private static void backdrop(Gfx g, App app, float W, float H) {
        Sim s = app.sim;
        g.vGrad(0, 0, W, H, 0xFF1A2350, 0xFF05070F);
        g.radial(W * 0.52f, -H * 0.02f, W * 1.30f, Design.alpha(0xFF7B63FF, 0.24f));
        g.radial(W * 0.05f, H * 0.34f, W * 0.95f, Design.alpha(app.accentA(), 0.10f));
        g.radial(W * 0.96f, H * 0.82f, W * 0.85f, Design.alpha(app.accentB(), 0.09f));
        Design.shafts(g, W, H, app.accentA());

        float step = H * 0.150f;
        float off = (s.camV * s.fieldH * 0.28f) % step;
        for (float y = H + step - off; y > -step; y -= step) {
            g.radial(W * 0.5f, y, W * 0.62f, Design.alpha(0xFFFFFFFF, 0.030f));
            g.rect(0, y, W, y + H * 0.009f, Design.alpha(0xFFFFFFFF, 0.020f));
            g.line(0, y, W, y, Design.alpha(Design.GLASS, 0.10f), 1.4f);
        }

        Design.specks(g, W, H, s.camV * H * 0.22f);
    }

    /** The mirror line, as a lit seam in glass. */
    private static void seam(Gfx g, App app, float W, float H) {
        Sim s = app.sim;
        float axis = W * 0.5f;
        g.vGrad(axis - W * 0.010f, s.topPad, axis + W * 0.010f, H, 0x22FFFFFF, 0x00FFFFFF);
        g.line(axis, s.topPad, axis, H, Design.alpha(0xFFFFFFFF, 0.22f), 1.6f);
        g.line(axis - 1.6f, s.topPad, axis - 1.6f, H, Design.alpha(app.accentA(), 0.14f), 1.2f);
        g.line(axis + 1.6f, s.topPad, axis + 1.6f, H, Design.alpha(app.accentB(), 0.14f), 1.2f);
    }

    static void dot(Gfx g, float x, float y, float r, int col) {
        Design.orb(g, x, y, r, col);
    }

    /** A door as an arch cut into the glass, glowing in the character's colour. */
    private static void drawDoor(Gfx g, App app, float x, float halfPx, int col, Levels.Lv lv) {
        Sim s = app.sim;
        float y0 = s.yOf(Levels.LVH);
        float h = s.fieldH * 0.12f;
        boolean near = Math.abs(s.u - lv.doorU) <= lv.doorHalf;
        float arch = halfPx;
        float glow = near ? 1f : 0.55f;

        g.radial(x, y0 + arch * 0.5f, halfPx * 3.2f, Design.alpha(col, 0.20f * glow));

        // body: arch on top, straight sides down to the floor of the level
        g.roundRect(x - halfPx, y0, x + halfPx, y0 + arch * 2f, arch, Design.alpha(col, 0.16f * glow));
        g.rect(x - halfPx, y0 + arch, x + halfPx, y0 + h, Design.alpha(col, 0.12f * glow));
        g.vGrad(x - halfPx, y0 + arch, x + halfPx, y0 + h, Design.alpha(col, 0.22f * glow), Design.alpha(col, 0.02f));

        // outline
        float w = Math.max(2.4f, halfPx * 0.14f);
        g.arc(x, y0 + arch, arch, 180f, 180f, Design.alpha(col, 0.90f * glow), w);
        g.line(x - halfPx, y0 + arch, x - halfPx, y0 + h, Design.alpha(col, 0.90f * glow), w);
        g.line(x + halfPx, y0 + arch, x + halfPx, y0 + h, Design.alpha(col, 0.90f * glow), w);
        g.line(x - halfPx, y0 + h, x + halfPx, y0 + h, Design.alpha(col, near ? 1f : 0.7f), w * 1.1f);

        // inner light and a dot at the centre of the arch
        g.radial(x, y0 + arch * 0.9f, halfPx * 1.1f, Design.alpha(col, 0.28f * glow));
        g.circle(x, y0 + arch * 0.95f, Math.max(1.6f, halfPx * 0.13f), Design.alpha(0xFFFFFFFF, 0.85f));
    }

    /** The rising floor: a wall of red energy with a hot top edge. */
    private static void drawChase(Gfx g, App app, float W, float H) {
        Sim s = app.sim;
        float y = s.yOf(s.chaseV);
        if (y < s.topPad - H * 0.05f || y > H + H * 0.05f) return;
        float band = s.fieldH * 0.18f;
        g.vGrad(0, y - band, W, y, Design.alpha(Design.RED, 0.0f), Design.alpha(Design.RED, 0.34f));
        g.rect(0, y - band * 0.10f, W, y, Design.alpha(Design.RED, 0.30f));
        g.radial(W * 0.5f, y, W * 0.78f, Design.alpha(Design.RED, 0.20f));
        g.line(0, y, W, y, Design.RED, 4.5f);
        g.line(0, y - 6f, W, y - 6f, Design.alpha(0xFFFFC2C8, 0.55f), 1.8f);
        float step = W * 0.055f;
        for (float x = 0f; x < W; x += step) {
            g.line(x, y - band * 0.16f, x + step * 0.42f, y - band * 0.05f, Design.alpha(0xFFFF8A95, 0.16f), 1.6f);
        }
    }

    /** One glass floor slab: a lit top surface, a ribbed glass front and a short reflection. */
    private static void slab(Gfx g, float l, float t, float r, float b, float rad) {
        float h = b - t, w = r - l;
        if (h < 1f || w < 1f) return;
        float rr = Math.min(rad * 0.55f, h * 0.18f);
        float cx = (l + r) * 0.5f;

        // the floor below catches the slab, faintly
        g.radial(cx, b + h * 0.34f, w * 0.62f, Design.alpha(0xFFBFD8FF, 0.10f));
        g.line(l + w * 0.14f, b + 1.5f, r - w * 0.14f, b + 1.5f, Design.alpha(0xFFDCEBFF, 0.18f), 1.6f);

        // glass body, light at the top and settling darker toward the floor
        g.roundRect(l, t, r, b, rr, Design.alpha(0xFF22355A, 0.95f));
        Design.glassFill(g, l, t, r, b, rr, Design.alpha(0xFF5478AE, 0.55f), Design.alpha(0xFF12203A, 0.28f));

        // lit top surface
        float topH = t + h * 0.34f;
        g.roundRect(l, t, r, topH, rr, 0xFF3C5988);
        Design.glassFill(g, l, t, r, topH, rr, Design.alpha(0xFFFFFFFF, 0.22f), Design.alpha(0xFFFFFFFF, 0.05f));
        g.line(l + rr * 0.7f, t + 1.4f, r - rr * 0.7f, t + 1.4f, Design.alpha(0xFFF6FAFF, 0.92f), Math.max(1.9f, h * 0.052f));
        g.line(l + rr * 0.7f, topH, r - rr * 0.7f, topH, Design.alpha(0xFFFFFFFF, 0.10f), 1.3f);

        // ribs down the glass front
        int ribs = Math.max(2, Math.round(w / (h * 1.35f)));
        for (int k = 1; k < ribs; k++) {
            float x = l + w * k / (float) ribs;
            g.line(x, topH + h * 0.10f, x, b - h * 0.16f, Design.alpha(0xFFFFFFFF, 0.065f), 1.4f);
        }

        // little sprouts on the top surface, as in the concept
        int sp = Math.max(2, Math.round(w / (h * 1.5f)));
        float tick = Math.max(1.3f, h * 0.032f);
        for (int k = 0; k < sp; k++) {
            float x = l + w * (k + 0.5f) / sp;
            g.line(x, t + h * 0.10f, x, t + h * 0.26f, Design.alpha(0xFF06101F, 0.30f), tick);
        }

        g.line(l + rr, b - 1.2f, r - rr, b - 1.2f, Design.alpha(0xFF06101F, 0.35f), Math.max(1.4f, h * 0.04f));
        g.line(l + rr, b - h * 0.10f, r - rr, b - h * 0.10f, Design.alpha(0xFFBFD8FF, 0.16f), 1.3f);
        g.roundRectStroke(l, t, r, b, rr, Design.alpha(Design.GLASS, 0.38f), 1.5f);
    }

    /** A moving or blinking hazard: a red energy bar with a hot core. */
    private static void energyBar(Gfx g, float l, float t, float r, float b, float rad, float k) {
        float h = b - t;
        if (h < 1f) return;
        float rr = Math.min(rad, h * 0.45f);
        g.radial((l + r) * 0.5f, (t + b) * 0.5f, Math.max(r - l, h) * 0.95f, Design.alpha(Design.RED, 0.22f * k));
        g.roundRect(l, t, r, b, rr, Design.alpha(Design.RED, 0.42f * k));
        Design.glassFill(g, l, t, r, b, rr, Design.alpha(0xFFFFB9C0, 0.34f * k), Design.alpha(0xFFB01C2C, 0.30f * k));
        g.line(l + rr, (t + b) * 0.5f, r - rr, (t + b) * 0.5f, Design.alpha(0xFFFFE9EA, 0.80f * k), Math.max(1.8f, h * 0.11f));
        g.line(l + rr, t + 1.2f, r - rr, t + 1.2f, Design.alpha(0xFFFFD5DA, 0.45f * k), 1.4f);
        g.roundRectStroke(l, t, r, b, rr, Design.alpha(0xFFFF8A95, 0.70f * k), 1.5f);
        float cr = Math.max(1.4f, h * 0.12f);
        g.circle(l + rr * 1.2f, (t + b) * 0.5f, cr, Design.alpha(0xFFFFDDE0, 0.85f * k));
        g.circle(r - rr * 1.2f, (t + b) * 0.5f, cr, Design.alpha(0xFFFFDDE0, 0.85f * k));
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
                slab(g, cxp - hw, cyp - hh, cxp + hw, cyp + hh, rad);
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
        if (s.shardsOff) return;
        for (int i = 0; i < lv.shU.length; i++) {
            if ((s.shardMask & (1 << i)) != 0) continue;
            for (int side = 1; side >= -1; side -= 2) {
                float x = axis + side * lv.shU[i] * s.halfW, y = s.yOf(lv.shV[i]);
                if (y < s.topPad - H * 0.08f || y > H + H * 0.08f) continue;
                float pulse = 1f + 0.12f * (float) Math.sin(s.time * 6.0 + i);
                g.radial(x, y, r * 3.6f * pulse, Design.alpha(0xFFCFEBFF, 0.22f));
                Design.diamond(g, x, y, r * 0.80f, Design.alpha(0xFF9FD8FF, 0.55f));
                Design.diamond(g, x, y, r * 0.52f, 0xFFEAF6FF);
                g.polyStroke(new float[]{x, y - r * 0.80f, x + r * 0.58f, y, x, y + r * 0.80f, x - r * 0.58f, y,
                        x, y - r * 0.80f}, 0xFF7FD8FF, 2.5f);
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

        g.roundRect(x - w, top, x + w, bot, w, Design.alpha(0xFFFFFFFF, 0.10f));
        g.line(x, top + w, x, bot - w, Design.alpha(0xFFFFFFFF, 0.10f), 1.2f);

        g.save();
        g.clip(x - w, fy, x + w, bot);
        g.vGrad(x - w, fy, x + w, bot, a, b);
        g.restore();
        g.roundRect(x - w, fy - w * 0.7f, x + w, fy + w * 0.7f, w * 0.7f, Design.alpha(a, 0.95f));

        for (int i = 1; i < 5; i++) {
            float ty = bot - (bot - top) * i / 5f;
            g.line(x - w * 2.4f, ty, x - w * 1.1f, ty, Design.alpha(0xFFFFFFFF, 0.22f), 1.4f);
        }

        g.radial(x, fy, w * 5f, Design.alpha(0xFFFFFFFF, 0.22f));
        g.circle(x, fy, w * 1.25f, 0xF2FFFFFF);

        Design.ratio(g, Design.ar(s.level + 1), Design.ar(Levels.ALL.length), x - w * 5.4f, top + H * 0.008f,
                Design.tiny(W) * 0.92f, Design.alpha(Design.TXT2, 0.80f), false);
    }
}
