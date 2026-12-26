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

        // the field never draws above its own top edge: the HUD band stays clean
        g.save();
        g.clip(0f, s.topPad, W, H);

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
        g.vGrad(0, 0, W, H, Design.BG1, Design.BG0);
        g.radial(W * 0.52f, -H * 0.05f, W * 1.25f, Design.alpha(0xFFFFE9B8, 0.50f));
        g.radial(W * 0.05f, H * 0.34f, W * 0.95f, Design.alpha(app.accentA(), 0.07f));
        g.radial(W * 0.96f, H * 0.84f, W * 0.85f, Design.alpha(0xFF8FA6B8, 0.14f));
        Design.shafts(g, W, H, app.accentA());
        Design.specks(g, W, H, 0f);
        seam(g, app, W, H);
    }

    /** The far floors drifting past as the pair climbs: two cheap strokes each, no gradients. */
    static void motion(Gfx g, App app, float W, float H) {
        Sim s = app.sim;
        float step = H * 0.150f;
        float off = (s.camV * s.fieldH * 0.28f) % step;
        for (float y = H + step - off; y > -step; y -= step) {
            g.rect(0, y, W, y + H * 0.005f, Design.alpha(0xFFFFFFFF, 0.30f));
            g.line(0, y, W, y, Design.alpha(Design.GLASS, 0.16f), 1.4f);
        }
    }

    /** The mirror line, as a lit seam in glass. */
    private static void seam(Gfx g, App app, float W, float H) {
        Sim s = app.sim;
        float axis = W * 0.5f;
        g.vGrad(axis - W * 0.010f, s.topPad, axis + W * 0.010f, H, Design.alpha(Design.TXT, 0.13f), 0x00FFFFFF);
        g.line(axis, s.topPad, axis, H, Design.alpha(0xFFFFFFFF, 0.22f), 1.6f);
        g.line(axis - 1.6f, s.topPad, axis - 1.6f, H, Design.alpha(app.accentA(), 0.14f), 1.2f);
        g.line(axis + 1.6f, s.topPad, axis + 1.6f, H, Design.alpha(app.accentB(), 0.14f), 1.2f);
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

        g.radial(x, y0 + arch * 0.8f, halfPx * 2.6f, Design.alpha(col, 0.26f * glow));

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

        // a bright dot at the centre of the arch
        g.circle(x, y0 + arch * 0.95f, Math.max(1.8f, halfPx * 0.15f), Design.alpha(0xFFFFFFFF, 0.90f));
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

    /** A moving or blinking hazard: a red energy bar with a hot core. */
    private static void energyBar(Gfx g, float l, float t, float r, float b, float rad, float k) {
        float h = b - t;
        if (h < 1f) return;
        float rr = Math.min(rad, h * 0.45f);
        g.radial((l + r) * 0.5f, (t + b) * 0.5f, Math.max(r - l, h) * 0.95f, Design.alpha(Design.RED, 0.22f * k));
        g.roundRect(l, t, r, b, rr, Design.alpha(Design.RED, 0.92f * k));
        Design.glassFill(g, l, t, r, b, rr, Design.alpha(0xFFFFC9CF, 0.55f * k), Design.alpha(0xFFA81C28, 0.45f * k));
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
                Design.diamond(g, x, y, r * 0.95f, Design.alpha(0xFFDCEBF5, 0.22f));
                Design.diamond(g, x, y, r * 0.80f, Design.alpha(0xFF5FA8C8, 0.55f));
                Design.diamond(g, x, y, r * 0.52f, 0xFFFFFFFF);
                g.polyStroke(new float[]{x, y - r * 0.80f, x + r * 0.58f, y, x, y + r * 0.80f, x - r * 0.58f, y,
                        x, y - r * 0.80f}, 0xFF3F8FB0, 2.5f);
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

        g.roundRect(x - w, top, x + w, bot, w, Design.alpha(Design.GLASS, 0.25f));
        g.line(x, top + w, x, bot - w, Design.alpha(0xFFFFFFFF, 0.60f), 1.2f);

        g.save();
        g.clip(x - w, fy, x + w, bot);
        g.vGrad(x - w, fy, x + w, bot, a, b);
        g.restore();
        g.roundRect(x - w, fy - w * 0.7f, x + w, fy + w * 0.7f, w * 0.7f, Design.alpha(a, 0.95f));

        for (int i = 1; i < 5; i++) {
            float ty = bot - (bot - top) * i / 5f;
            g.line(x - w * 2.4f, ty, x - w * 1.1f, ty, Design.alpha(Design.GLASS, 0.40f), 1.4f);
        }

        g.radial(x, fy, w * 5f, Design.alpha(0xFFFFFFFF, 0.55f));
        g.circle(x, fy, w * 1.25f, 0xFFFFFFFF);

        Design.ratio(g, Design.ar(s.level + 1), Design.ar(Levels.ALL.length), x - w * 5.4f, top + H * 0.008f,
                Design.tiny(W) * 0.92f, Design.alpha(Design.TXT2, 0.80f), false);
    }
}
