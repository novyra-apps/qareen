package app.novyra.tawam;

/** Draws one level: walls, doors, hazards, pickups, the rising floor, both characters and their trail. */
final class Field {

    private Field() { }

    static void draw(Gfx g, App app, float W, float H) {
        Sim s = app.sim;
        Levels.Lv lv = Levels.ALL[s.level];
        int a = app.accentA(), b = app.accentB();
        float axis = W * 0.5f;

        g.vGrad(0, 0, W, H, 0xFF0A1120, 0xFF05070D);
        g.radial(axis, s.topPad, W * 0.9f, Design.alpha(a, 0.10f));

        for (int i = 0; i < 14; i++) {
            float gx = W * (0.04f + i * 0.072f);
            for (int j = 0; j < 26; j++) {
                float gy = s.topPad + j * (H - s.topPad) / 26f + (i % 2) * (H - s.topPad) / 52f;
                g.circle(gx, gy, W * 0.0028f, 0x14FFFFFF);
            }
        }

        // mirror line
        for (int i = 0; i < 26; i++) {
            float y0 = s.topPad + i * (H - s.topPad) / 26f;
            g.rect(axis - 1.2f, y0, axis + 1.2f, y0 + (H - s.topPad) / 40f, 0x18FFFFFF);
        }

        float yTop = s.yOf(Levels.LVH);
        drawDoor(g, app, axis + lv.doorU * s.halfW, lv.doorHalf * s.halfW, a, lv);
        drawDoor(g, app, axis - lv.doorU * s.halfW, lv.doorHalf * s.halfW, b, lv);
        g.line(0, yTop, axis - (lv.doorU + lv.doorHalf) * s.halfW, yTop, 0x44FFFFFF, 3f);
        g.line(axis - (lv.doorU - lv.doorHalf) * s.halfW, yTop, axis + (lv.doorU - lv.doorHalf) * s.halfW, yTop, 0x44FFFFFF, 3f);
        g.line(axis + (lv.doorU + lv.doorHalf) * s.halfW, yTop, W, yTop, 0x44FFFFFF, 3f);

        drawChase(g, app, W, H);
        drawObs(g, app, lv.a, 1f, a, b, W, H);
        drawObs(g, app, lv.b, -1f, a, b, W, H);
        drawPickups(g, app, lv, a, b, W, H);

        for (int i = 0; i < app.fx.tn; i++) {
            int k = (app.fx.ti - 1 - i + Fx.TRAIL * 2) % Fx.TRAIL;
            float al = (1f - i / (float) app.fx.tn) * 0.26f;
            float uu = app.fx.tu[k], vv = app.fx.tv[k];
            g.circle(axis + uu * s.halfW, s.yOf(vv), s.r * (0.72f - i * 0.028f), Design.alpha(a, al));
            g.circle(axis - uu * s.halfW, s.yOf(vv), s.r * (0.72f - i * 0.028f), Design.alpha(b, al));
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
    }

    static void dot(Gfx g, float x, float y, float r, int col) {
        g.radial(x, y, r * 3.2f, Design.alpha(col, 0.42f));
        g.circle(x, y, r, col);
        g.circle(x - r * 0.26f, y - r * 0.30f, r * 0.30f, 0x66FFFFFF);
        g.arc(x, y, r * 1.5f, 0, 360, Design.alpha(col, 0.5f), Math.max(1.5f, r * 0.10f));
    }

    private static void drawDoor(Gfx g, App app, float x, float halfPx, int col, Levels.Lv lv) {
        Sim s = app.sim;
        float y0 = s.yOf(Levels.LVH);
        float h = s.fieldH * 0.12f;
        boolean near = Math.abs(s.u - lv.doorU) <= lv.doorHalf;
        int bands = 8;
        for (int i = 0; i < bands; i++) {
            float f = 1f - i / (float) bands;
            float al = (near ? 0.55f : 0.26f) * f * f;
            g.rect(x - halfPx, y0 + i * (h / bands), x + halfPx, y0 + (i + 1) * (h / bands), Design.alpha(col, al));
        }
        g.line(x - halfPx, y0, x + halfPx, y0, Design.alpha(col, near ? 0.95f : 0.6f), near ? 4.5f : 3f);
        if (near) g.radial(x, y0 + h * 0.3f, halfPx * 2.2f, Design.alpha(col, 0.22f));
    }

    private static void drawChase(Gfx g, App app, float W, float H) {
        Sim s = app.sim;
        float y = s.yOf(s.chaseV);
        if (y < s.topPad - H * 0.05f || y > H + H * 0.05f) return;
        float band = s.fieldH * 0.18f;
        g.vGrad(0, y - band, W, y, Design.alpha(Design.RED, 0.0f), Design.alpha(Design.RED, 0.30f));
        g.rect(0, y - band * 0.16f, W, y, Design.alpha(Design.RED, 0.38f));
        g.line(0, y, W, y, Design.RED, 4f);
        g.radial(W * 0.5f, y, W * 0.7f, Design.alpha(Design.RED, 0.16f));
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
                g.roundRect(0, -th2 * 0.5f, bl, th2 * 0.5f, th2 * 0.5f, 0xFF243350);
                g.roundRectStroke(0, -th2 * 0.5f, bl, th2 * 0.5f, th2 * 0.5f, 0xFF4A5F86, 2f);
                g.circle(0, 0, th2 * 0.85f, 0xFF34486B);
                g.circle(0, 0, th2 * 0.35f, 0xFF6E86B4);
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
                g.roundRect(cxp - hw, cyp - hh, cxp + hw, cyp + hh, rad, Design.alpha(Design.GOLD, 0.20f));
                g.roundRectStroke(cxp - hw, cyp - hh, cxp + hw, cyp + hh, rad, Design.GOLD, 3.5f);
                for (int k = 1; k < 4; k++) {
                    float xx = cxp - hw + k * (hw * 2f / 4f);
                    g.line(xx, cyp - hh * 0.6f, xx, cyp + hh * 0.6f, Design.alpha(Design.GOLD, 0.25f), 2f);
                }
            } else if (open) {
                g.roundRectStroke(cxp - hw, cyp - hh, cxp + hw, cyp + hh, rad, 0x33FF6FA5, 2f);
            } else {
                boolean hot = o.kind == 1 || o.kind == 2;
                int fill = hot ? 0xFF3A2436 : 0xFF22304A;
                int edge = hot ? 0xFFC87E9C : 0xFF4A5F86;
                g.roundRect(cxp - hw, cyp - hh, cxp + hw, cyp + hh, rad, fill);
                g.roundRectStroke(cxp - hw, cyp - hh, cxp + hw, cyp + hh, rad, edge, 2f);
                g.line(cxp - hw + rad, cyp - hh + 2f, cxp + hw - rad, cyp - hh + 2f, 0x33FFFFFF, 2f);
                if (hot) {
                    for (int s2 = 0; s2 < 3; s2++) {
                        float xx = cxp - hw * 0.5f + s2 * hw * 0.5f;
                        g.line(xx, cyp - hh * 0.55f, xx, cyp + hh * 0.55f, 0x33FFFFFF, 1.5f);
                    }
                }
                if (o.kind == 3) {
                    g.radial(cxp, cyp, Math.max(hw, hh) * 1.8f, Design.alpha(Design.RED, 0.12f));
                }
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
                g.radial(x, y, r * 4.2f * pulse, Design.alpha(Design.GOLD, 0.22f));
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
                g.radial(x, y, r * 3.4f * pulse, 0x33CFEBFF);
                Design.diamond(g, x, y, r * 0.78f, 0xFFEAF6FF);
                Design.diamond(g, x, y, r * 0.78f, 0x00000000);
                g.polyStroke(new float[]{x, y - r * 0.78f, x + r * 0.56f, y, x, y + r * 0.78f, x - r * 0.56f, y,
                        x, y - r * 0.78f}, 0xFF7FD8FF, 2.5f);
            }
        }
    }
}
