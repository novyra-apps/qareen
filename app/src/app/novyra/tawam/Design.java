package app.novyra.tawam;

/** One visual system for the whole game: palette, type scale, cards, pills, icons. */
final class Design {

    /** Daylight glass: a warm sky at the top of the tower and cool shade at the bottom. */
    static final int BG0 = 0xFFC9D8E6, BG1 = 0xFFFDF9F1;
    static final int SURF = 0xFFF8F6F0, SURF2 = 0xFFEFECE4, SURF3 = 0xFFE4E0D6;
    static final int LINE = 0xFFDCD8CE, LINE2 = 0xFFBFBAAE;
    static final int TXT = 0xFF243039, TXT2 = 0xFF5C6873, MUTED = 0xFF8D98A2, DIS = 0xFFC8CED4;
    static final int CY = 0xFF0E9B90, MG = 0xFFDD4E7C, GOLD = 0xFFE0A020, RED = 0xFFD4503F, GREEN = 0xFF2E9C5C;
    /** Cool glass edges, ribs and reflections: reads as glass on a light background. */
    static final int GLASS = 0xFF7E93A6;

    /** Theme accent pairs: {cyan, magenta} first, then six unlocked alternates. */
    static final int[][] TH = {
        {0xFF0E9B90, 0xFFDD4E7C},
        {0xFFE07A32, 0xFF7B5BD6},
        {0xFF2E9C5C, 0xFF1E8FB0},
        {0xFF3B7CB0, 0xFF6E7A88},
        {0xFFD9552C, 0xFFB98A1E},
        {0xFFB07A16, 0xFF8A6A32},
        {0xFF7455B8, 0xFFB84584}
    };
    static final String[] TH_NAME = {"نيون", "غروب", "غابة", "جليد", "جمر", "ذهب", "بنفسج"};
    /** Stars needed to unlock each theme. Theme 0 is always open. */
    static final int[] TH_NEED = {0, 6, 18, 36, 60, 90, 120};

    static final char[] AR = {'\u0660','\u0661','\u0662','\u0663','\u0664','\u0665','\u0666','\u0667','\u0668','\u0669'};

    /** Scratch geometry, reused by every shape helper so a frame allocates nothing. */
    private static final float[] PTS = new float[24];
    private static final float[] STAR = new float[20];

    private Design() { }

    /** Wrap a numeric string so it keeps left-to-right order inside an Arabic line. */
    static String ltr(String s) { return "\u200E" + s + "\u200E"; }

    static String sep() { return "\u060C "; }

    static String ar(int n) {
        String s = Integer.toString(n);
        StringBuilder b = new StringBuilder(s.length());
        for (int i = 0; i < s.length(); i++) {
            char c = s.charAt(i);
            b.append(c >= '0' && c <= '9' ? AR[c - '0'] : c);
        }
        return b.toString();
    }

    /** Seconds with Arabic digits: ١٢٫٤ under a minute, ١:٠٥ above. */
    static String secs(float t) {
        if (t <= 0f) return "—";
        if (t < 60f) {
            int w = (int) t;
            int d = Math.round((t - w) * 10f);
            if (d == 10) { w++; d = 0; }
            return ar(w) + "\u066B" + ar(d);
        }
        int m = (int) (t / 60f);
        int s = (int) (t - m * 60f);
        return ar(m) + ":" + (s < 10 ? "\u0660" : "") + ar(s);
    }

    static int alpha(int color, float a) {
        int al = (int) (a * 255f);
        if (al < 0) al = 0;
        if (al > 255) al = 255;
        return (al << 24) | (color & 0x00FFFFFF);
    }

    static int mix(int a, int b, float f) {
        int aa = (int) (((a >> 24) & 0xFF) + (((b >> 24) & 0xFF) - ((a >> 24) & 0xFF)) * f);
        int ar = (int) (((a >> 16) & 0xFF) + (((b >> 16) & 0xFF) - ((a >> 16) & 0xFF)) * f);
        int ag = (int) (((a >> 8) & 0xFF) + (((b >> 8) & 0xFF) - ((a >> 8) & 0xFF)) * f);
        int ab = (int) ((a & 0xFF) + ((b & 0xFF) - (a & 0xFF)) * f);
        return (aa << 24) | (ar << 16) | (ag << 8) | ab;
    }

    static int dark(int c, float f) { return mix(c, 0xFF000000, f); }

    // ---- the twins' shapes: what stars (and the crowns) buy ----
    static final String[] SKIN_NAME = {"زجاج", "هالة", "حلقة", "نجمة", "شعلة", "تاج"};
    static final int[] SKIN_NEED = {0, 10, 22, 36, 54, 0};
    static final int SKIN_CROWN = 5, SKIN_CROWNS = 8;

    // ---- type ----
    static float titleSize(float W) { return W * 0.098f; }
    static float h1(float W) { return W * 0.062f; }
    static float h2(float W) { return W * 0.046f; }
    static float body(float W) { return W * 0.038f; }
    static float small(float W) { return W * 0.031f; }
    static float tiny(float W) { return W * 0.026f; }

    static void text(Gfx g, String s, float x, float y, float size, int color, int align, boolean bold) {
        g.text(s, x, y, size, color, align, bold);
    }

    /** Text centred on (cx, cy) vertically as well as horizontally. */
    /** A of B in Arabic reading order (a on the right, b on the left), drawn piece by piece so no
     *  bidirectional reordering can swap the two numbers. */
    static void ratio(Gfx g, String a, String b, float cx, float cy, float size, int color, boolean bold) {
        float wa = g.textW(a, size, bold), wb = g.textW(b, size, bold);
        float bar = size * 0.20f, gap = size * 0.26f;
        float total = wa + wb + bar + gap * 2f;
        float left = cx - total * 0.5f;
        g.text(b, left, cy + size * 0.355f, size, color, Gfx.LEFT, bold);
        float lx = left + wb + gap;
        g.line(lx, cy - size * 0.32f, lx + bar, cy + size * 0.32f, color, Math.max(1.2f, size * 0.085f));
        g.text(a, lx + bar + gap, cy + size * 0.355f, size, color, Gfx.LEFT, bold);
    }

    static void mid(Gfx g, String s, float cx, float cy, float size, int color, boolean bold) {
        g.text(s, cx, cy + size * 0.355f, size, color, Gfx.CENTER, bold);
    }

    static void left(Gfx g, String s, float x, float cy, float size, int color, boolean bold) {
        g.text(s, x, cy + size * 0.355f, size, color, Gfx.LEFT, bold);
    }

    static void right(Gfx g, String s, float x, float cy, float size, int color, boolean bold) {
        g.text(s, x, cy + size * 0.355f, size, color, Gfx.RIGHT, bold);
    }

    // ---- surfaces ----
    static void card(Gfx g, float l, float t, float r, float b, float rad, int fill, int stroke) {
        g.roundRect(l, t, r, b, rad, fill);
        if (stroke != 0) g.roundRectStroke(l, t, r, b, rad, stroke, Math.max(1.5f, (r - l) * 0.005f));
    }

    static void screen(Gfx g, float W, float H, int accent) { screenStatic(g, W, H, accent, accent, 0.5f); }

    /** Everything that does not move: gradients, sun light, shafts, the tower, dust. Drawn once into a
     *  cached layer on the phone and once per frame off-device. */
    static void screenStatic(Gfx g, float W, float H, int accent, int accent2, float climb) {
        g.vGrad(0, 0, W, H, BG1, BG0);
        g.radial(W * 0.52f, -H * 0.06f, W * 1.25f, alpha(0xFFFFE9B8, 0.55f));      // sun pooling at the top
        g.radial(W * 0.05f, H * 0.42f, W * 0.95f, alpha(accent, 0.07f));
        g.radial(W * 0.95f, H * 0.93f, W * 0.85f, alpha(0xFF8FA6B8, 0.16f));       // cool shade at the floor
        shafts(g, W, H, accent);
        tower(g, W, H, accent, accent2, climb);
        specks(g, W, H, 0f);
    }

    /** The building every screen sits inside: inner walls converging upward, far glass floors stacking
     *  away from the player, and the climb rail on the right. Pass a negative climb to leave the rail out. */
    static void tower(Gfx g, float W, float H, int accent, int accent2, float climb) {
        g.line(W * 0.01f, H * 1.02f, W * 0.115f, -H * 0.03f, alpha(GLASS, 0.22f), 2.2f);
        g.line(W * 0.99f, H * 1.02f, W * 0.885f, -H * 0.03f, alpha(GLASS, 0.22f), 2.2f);
        int n = 5;
        for (int i = 0; i < n; i++) {
            float t = i / (float) (n - 1);
            float y = H * (1.00f - 0.94f * t);
            float half = W * (0.42f - 0.12f * t);
            farFloor(g, W * 0.5f - half, y, W * 0.5f + half, 0.30f + 0.25f * (1f - t));
        }
        if (climb >= 0f) climbRail(g, W * 0.966f, H * 0.115f, H * 0.895f, climb, accent, accent2, null);
    }

    /** A far floor seen edge-on: a lit line, a soft glow and a faint reflection below it. */
    static void farFloor(Gfx g, float l, float y, float r, float k) {
        float w = r - l;
        if (w < 4f) return;
        g.line(l, y, r, y, alpha(GLASS, 0.30f * k), 1.6f);
        g.rect(l, y, r, y + Math.max(2f, w * 0.009f), alpha(0xFFFFFFFF, 0.85f * k));
        g.line(l + w * 0.05f, y + w * 0.020f, r - w * 0.05f, y + w * 0.020f, alpha(GLASS, 0.16f * k), 1.2f);
        g.line(l + w * 0.10f, y + w * 0.036f, r - w * 0.10f, y + w * 0.036f, alpha(GLASS, 0.08f * k), 1.2f);
    }

    /** The climb rail: how far up the tower the player is, with a tick for every floor passed. */
    static void climbRail(Gfx g, float x, float top, float bot, float frac, int ca, int cb, float[] ticks) {
        float w = Math.max(2.0f, (bot - top) * 0.0085f);
        float f = Math.max(0f, Math.min(1f, frac));
        float fy = bot - (bot - top) * f;
        g.roundRect(x - w, top, x + w, bot, w, alpha(GLASS, 0.22f));
        g.line(x, top + w, x, bot - w, alpha(0xFFFFFFFF, 0.55f), 1.2f);
        g.save();
        g.clip(x - w, fy, x + w, bot);
        g.vGrad(x - w, fy, x + w, bot, ca, cb);
        g.restore();
        if (ticks != null) {
            for (int i = 0; i < ticks.length; i++) {
                float ty = ticks[i];
                if (ty < top || ty > bot) continue;
                boolean passed = ty >= fy - 1f;
                g.line(x - w * 2.6f, ty, x - w * 1.1f, ty, alpha(passed ? ca : GLASS, passed ? 0.85f : 0.35f), 1.5f);
            }
        } else {
            for (int i = 1; i < 5; i++) {
                float ty = bot - (bot - top) * i / 5f;
                g.line(x - w * 2.4f, ty, x - w * 1.1f, ty, alpha(GLASS, 0.35f), 1.4f);
            }
        }
        g.roundRect(x - w, fy - w * 0.7f, x + w, fy + w * 0.7f, w * 0.7f, alpha(ca, 0.95f));
        g.radial(x, fy, w * 5f, alpha(0xFFFFFFFF, 0.55f));
        g.circle(x, fy, w * 1.25f, 0xFFFFFFFF);
    }

    /** A glass floor slab: a lit top surface, a ribbed glass front and a short reflection. */
    static void slab(Gfx g, float l, float t, float r, float b, float rad) {
        float h = b - t, w = r - l;
        if (h < 1f || w < 1f) return;
        float rr = Math.min(rad * 0.55f, h * 0.18f);
        float cx = (l + r) * 0.5f;

        // the floor below catches the slab, faintly
        g.line(l + w * 0.10f, b + h * 0.30f, r - w * 0.10f, b + h * 0.30f, alpha(GLASS, 0.12f), h * 0.34f);
        g.line(l + w * 0.14f, b + 1.5f, r - w * 0.14f, b + 1.5f, alpha(0xFFFFFFFF, 0.85f), 1.6f);

        // light glass body in flat tones: no gradient, so a floor costs no shader
        g.roundRect(l, t, r, b, rr, alpha(0xFFC6D6E4, 0.97f));
        g.rect(l, t + h * 0.40f, r, t + h * 0.70f, alpha(0xFFAEC3D6, 0.60f));

        // lit top surface
        float topH = t + h * 0.34f;
        g.roundRect(l, t, r, topH, rr, alpha(0xFFF0F7FC, 0.99f));
        g.line(l + rr * 0.7f, t + 1.4f, r - rr * 0.7f, t + 1.4f, alpha(0xFFFFFFFF, 0.98f), Math.max(1.9f, h * 0.052f));
        g.line(l + rr * 0.7f, topH, r - rr * 0.7f, topH, alpha(GLASS, 0.30f), 1.3f);

        // ribs down the glass front
        int ribs = Math.max(2, Math.round(w / (h * 1.35f)));
        for (int k = 1; k < ribs; k++) {
            float x = l + w * k / (float) ribs;
            g.line(x, topH + h * 0.10f, x, b - h * 0.16f, alpha(GLASS, 0.16f), 1.4f);
        }

        // little sprouts on the top surface, as in the concept
        int sp = Math.max(2, Math.round(w / (h * 1.5f)));
        float tick = Math.max(1.3f, h * 0.032f);
        for (int k = 0; k < sp; k++) {
            float x = l + w * (k + 0.5f) / sp;
            g.line(x, t + h * 0.10f, x, t + h * 0.26f, alpha(0xFF6E8398, 0.28f), tick);
        }

        g.line(l + rr, b - 1.2f, r - rr, b - 1.2f, alpha(GLASS, 0.45f), Math.max(1.4f, h * 0.04f));
        g.roundRectStroke(l, t, r, b, rr, alpha(GLASS, 0.75f), 1.6f);
    }

    /** Light shafts from above, the tower's signature. Soft, so text stays readable on top. */
    static void shafts(Gfx g, float W, float H, int accent) {
        beam(g, W * 0.02f, W * 0.34f, W * 0.20f, W * 0.62f, 0f, H, 0xFFFFFDF4, 0.55f);
        beam(g, W * 0.46f, W * 0.18f, W * 0.62f, W * 0.30f, 0f, H, 0xFFFFFDF4, 0.32f);
        beam(g, W * 0.84f, W * 0.14f, W * 1.04f, W * 0.26f, 0f, H * 0.92f, 0xFFFFF6E4, 0.30f);
    }

    /** One tapered beam drawn in stacked slices, fading out on the way down. */
    static void beam(Gfx g, float x0, float w0, float x1, float w1, float y0, float y1, int color, float a) {
        int layers = 8;
        for (int i = 0; i < layers; i++) {
            float f0 = i / (float) layers, f1 = (i + 1) / (float) layers;
            float ya = y0 + (y1 - y0) * f0, yb = y0 + (y1 - y0) * f1;
            float xa0 = x0 + (x1 - x0) * f0, xa1 = x0 + w0 + (x1 + w1 - x0 - w0) * f0;
            float xb0 = x0 + (x1 - x0) * f1, xb1 = x0 + w0 + (x1 + w1 - x0 - w0) * f1;
            PTS[0] = xa0; PTS[1] = ya; PTS[2] = xa1; PTS[3] = ya;
            PTS[4] = xb1; PTS[5] = yb; PTS[6] = xb0; PTS[7] = yb;
            g.poly(PTS, 8, alpha(color, a * (1f - f0) * 0.55f));
        }
    }

    /** Deterministic specks of dust or far-off light, so the tower never reads as flat black. */
    static void specks(Gfx g, float W, float H, float scroll) {
        for (int i = 0; i < 32; i++) {
            float x = hash(i * 7 + 1) * W;
            float y = (hash(i * 13 + 5) * H + scroll) % H;
            if (y < 0f) y += H;
            float r = W * (0.0015f + hash(i * 29 + 3) * 0.0028f);
            g.circle(x, y, r, alpha(0xFF6E8398, 0.06f + hash(i * 37 + 11) * 0.12f));
        }
    }

    static float hash(int n) {
        int h = n * 374761393 + 668265263;
        h = (h ^ (h >> 13)) * 1274126177;
        return ((h ^ (h >> 16)) & 0x7FFFFFFF) / (float) 0x7FFFFFFF;
    }

    /** A vertical gradient that respects a rounded rect: two clipped passes cover all but the corners. */
    static void glassFill(Gfx g, float l, float t, float r, float b, float rad, int top, int bottom) {
        g.save();
        g.clipRound(l, t, r, b, rad);
        g.vGrad(l, t, r, b, top, bottom);
        g.restore();
    }

    /** Frosted glass panel: soft shadow, translucent body, a lit top edge and an accent glow. */
    static void panel(Gfx g, float l, float t, float r, float b, float rad, int accent, float k) {
        float h = b - t;
        g.roundRect(l, t + h * 0.040f, r, b + h * 0.060f, rad, alpha(0xFF5A6B7A, 0.14f * k));
        g.roundRect(l, t, r, b, rad, alpha(0xFFFFFFFF, 0.965f * k));
        glassFill(g, l, t, r, b, rad, alpha(0xFFFFFFFF, 0.75f * k), alpha(0xFFEDF3F8, 0.55f * k));
        g.radial(l + (r - l) * 0.22f, t + h * 0.10f, (r - l) * 0.85f, alpha(accent, 0.07f * k));
        g.roundRectStroke(l, t, r, b, rad, alpha(GLASS, 0.32f * k), 1.4f);
        g.line(l + rad * 0.8f, t + 1.2f, r - rad * 0.8f, t + 1.2f, alpha(0xFFFFFFFF, 0.95f * k), 1.6f);
    }

    /** Glossy glass sphere: dark base, light from the top left, specular dot, rim light. */
    static void orb(Gfx g, float x, float y, float r, int col) { orb(g, x, y, r, col, 0); }

    /** The same twin in one of the six shapes the stars buy. The colour never changes. */
    static void orb(Gfx g, float x, float y, float r, int col, int style) {
        if (style == 1) {
            g.radial(x, y, r * 4.4f, alpha(col, 0.26f));
            g.arc(x, y, r * 1.55f, 0f, 360f, alpha(col, 0.55f), Math.max(1.4f, r * 0.10f));
            g.arc(x, y, r * 1.90f, 0f, 360f, alpha(0xFFFFFFFF, 0.45f), Math.max(1.2f, r * 0.07f));
        }
        g.radial(x, y, r * 3.2f, alpha(col, 0.20f));
        g.circle(x, y, r * 1.06f, alpha(0xFF5A6B7A, 0.16f));
        g.circle(x, y, r, dark(col, 0.18f));
        g.radial(x - r * 0.28f, y - r * 0.30f, r * 1.45f, alpha(mix(col, 0xFFFFFFFF, 0.62f), 0.90f));
        g.arc(x, y, r * 1.04f, 0f, 360f, alpha(col, 0.55f), Math.max(1.4f, r * 0.09f));
        g.circle(x - r * 0.30f, y - r * 0.36f, r * 0.24f, alpha(0xFFFFFFFF, 0.95f));

        if (style == 2) {
            g.arc(x, y, r * 0.70f, 0f, 360f, alpha(0xFFFFFFFF, 0.85f), Math.max(1.6f, r * 0.13f));
            g.circle(x, y, r * 0.16f, alpha(0xFFFFFFFF, 0.95f));
        } else if (style == 3) {
            star(g, x, y, r * 0.62f, alpha(0xFFFFFFFF, 0.92f));
        } else if (style == 4) {
            float fy = y - r * 1.30f, s = r * 0.62f;
            g.poly(new float[]{x, fy - s, x + s * 0.62f, fy + s * 0.55f, x, fy + s * 0.20f, x - s * 0.62f, fy + s * 0.55f},
                    alpha(mix(col, 0xFFFFD9A0, 0.45f), 0.95f));
            g.circle(x, fy + s * 0.45f, s * 0.34f, alpha(0xFFFFFFFF, 0.85f));
        } else if (style == 5) {
            float cy = y - r * 1.45f, w = r * 0.78f, h = r * 0.52f;
            g.poly(new float[]{x - w, cy + h, x - w, cy - h * 0.30f, x - w * 0.45f, cy + h * 0.25f,
                    x, cy - h * 0.70f, x + w * 0.45f, cy + h * 0.25f, x + w, cy - h * 0.30f, x + w, cy + h},
                    GOLD);
            g.circle(x, cy + h * 0.30f, r * 0.10f, alpha(0xFFFFFFFF, 0.9f));
        }
    }

    static void dim(Gfx g, float W, float H) {
        // overscanned: cards slide in, and the dim must not leave a bright strip behind
        g.rect(0, -H * 0.06f, W, H * 1.06f, alpha(0xFF2A3640, 0.44f));
    }

    static void star(Gfx g, float cx, float cy, float rad, int color) {
        g.poly(starPts(cx, cy, rad), color);
    }

    /** Star outline into the shared scratch array. Consumed immediately by the next draw call. */
    static float[] starPts(float cx, float cy, float rad) {
        for (int i = 0; i < 10; i++) {
            double a = -Math.PI / 2 + i * Math.PI / 5;
            float rr = (i % 2 == 0) ? rad : rad * 0.46f;
            STAR[i * 2] = cx + (float) Math.cos(a) * rr;
            STAR[i * 2 + 1] = cy + (float) Math.sin(a) * rr;
        }
        return STAR;
    }

    static void diamond(Gfx g, float cx, float cy, float rad, int color) {
        PTS[0] = cx; PTS[1] = cy - rad; PTS[2] = cx + rad * 0.72f; PTS[3] = cy;
        PTS[4] = cx; PTS[5] = cy + rad; PTS[6] = cx - rad * 0.72f; PTS[7] = cy;
        g.poly(PTS, 8, color);
    }

    static void check(Gfx g, float cx, float cy, float s, int color, float w) {
        PTS[0] = cx - s * 0.5f; PTS[1] = cy + s * 0.02f;
        PTS[2] = cx - s * 0.12f; PTS[3] = cy + s * 0.42f;
        PTS[4] = cx + s * 0.55f; PTS[5] = cy - s * 0.42f;
        g.polyStroke(PTS, 6, color, w);
    }

    static void cross(Gfx g, float cx, float cy, float s, int color, float w) {
        g.line(cx - s * 0.4f, cy - s * 0.4f, cx + s * 0.4f, cy + s * 0.4f, color, w);
        g.line(cx + s * 0.4f, cy - s * 0.4f, cx - s * 0.4f, cy + s * 0.4f, color, w);
    }

    static void lock(Gfx g, float cx, float cy, float s, int color) {
        g.roundRect(cx - s * 0.32f, cy - s * 0.06f, cx + s * 0.32f, cy + s * 0.42f, s * 0.10f, color);
        g.arc(cx, cy - s * 0.08f, s * 0.22f, 180f, 180f, color, s * 0.11f);
    }

    static void ring(Gfx g, float cx, float cy, float rad, float frac, int color, float w, int track) {
        g.arc(cx, cy, rad, 0f, 360f, track, w);
        if (frac > 0f) g.arc(cx, cy, rad, -90f, 360f * Math.min(1f, frac), color, w);
    }

    static void playIcon(Gfx g, float cx, float cy, float s, int color) {
        PTS[0] = cx - s * 0.42f; PTS[1] = cy - s * 0.62f; PTS[2] = cx + s * 0.62f; PTS[3] = cy;
        PTS[4] = cx - s * 0.42f; PTS[5] = cy + s * 0.62f;
        g.poly(PTS, 6, color);
    }

    static void pauseIcon(Gfx g, float cx, float cy, float s, int color) {
        float w = s * 0.20f;
        g.roundRect(cx - s * 0.42f, cy - s * 0.55f, cx - s * 0.42f + w, cy + s * 0.55f, w * 0.5f, color);
        g.roundRect(cx + s * 0.22f, cy - s * 0.55f, cx + s * 0.22f + w, cy + s * 0.55f, w * 0.5f, color);
    }

    /** Back chevron for a right-to-left screen: points right. */
    static void backIcon(Gfx g, float cx, float cy, float s, int color, float w) {
        PTS[0] = cx - s * 0.26f; PTS[1] = cy - s * 0.42f; PTS[2] = cx + s * 0.24f; PTS[3] = cy;
        PTS[4] = cx - s * 0.26f; PTS[5] = cy + s * 0.42f;
        g.polyStroke(PTS, 6, color, w);
    }

    static void clockIcon(Gfx g, float cx, float cy, float s, int color, float w) {
        g.arc(cx, cy, s * 0.52f, 0f, 360f, color, w);
        g.line(cx, cy, cx, cy - s * 0.30f, color, w);
        g.line(cx, cy, cx + s * 0.24f, cy + s * 0.10f, color, w);
    }

    static void gearIcon(Gfx g, float cx, float cy, float s, int color) {
        g.arc(cx, cy, s * 0.52f, 0f, 360f, color, s * 0.22f);
        for (int i = 0; i < 6; i++) {
            double a = i * Math.PI / 3.0;
            float x1 = cx + (float) Math.cos(a) * s * 0.58f, y1 = cy + (float) Math.sin(a) * s * 0.58f;
            float x2 = cx + (float) Math.cos(a) * s * 0.82f, y2 = cy + (float) Math.sin(a) * s * 0.82f;
            g.line(x1, y1, x2, y2, color, s * 0.20f);
        }
        g.circle(cx, cy, s * 0.17f, color);
    }

    static void trophyIcon(Gfx g, float cx, float cy, float s, int color) {
        g.roundRect(cx - s * 0.42f, cy - s * 0.55f, cx + s * 0.42f, cy + s * 0.05f, s * 0.18f, color);
        g.rect(cx - s * 0.10f, cy + s * 0.02f, cx + s * 0.10f, cy + s * 0.34f, color);
        g.roundRect(cx - s * 0.34f, cy + s * 0.34f, cx + s * 0.34f, cy + s * 0.52f, s * 0.08f, color);
        g.arc(cx - s * 0.44f, cy - s * 0.26f, s * 0.20f, 90f, 180f, color, s * 0.10f);
        g.arc(cx + s * 0.44f, cy - s * 0.26f, s * 0.20f, -90f, 180f, color, s * 0.10f);
    }

    static void mapIcon(Gfx g, float cx, float cy, float s, int color) {
        g.polyStroke(new float[]{cx - s * 0.62f, cy - s * 0.42f, cx - s * 0.20f, cy - s * 0.58f, cx + s * 0.20f, cy - s * 0.42f,
                cx + s * 0.62f, cy - s * 0.58f, cx + s * 0.62f, cy + s * 0.44f, cx + s * 0.20f, cy + s * 0.58f,
                cx - s * 0.20f, cy + s * 0.42f, cx - s * 0.62f, cy + s * 0.58f, cx - s * 0.62f, cy - s * 0.42f}, color, s * 0.10f);
        g.line(cx - s * 0.20f, cy - s * 0.52f, cx - s * 0.20f, cy + s * 0.44f, color, s * 0.09f);
        g.line(cx + s * 0.20f, cy - s * 0.44f, cx + s * 0.20f, cy + s * 0.52f, color, s * 0.09f);
    }

    static void helpIcon(Gfx g, float cx, float cy, float s, int color) {
        g.arc(cx, cy, s * 0.52f, 0f, 360f, color, s * 0.11f);
        g.text("؟", cx, cy + s * 0.26f, s * 0.78f, color, Gfx.CENTER, true);
    }

    static void flameIcon(Gfx g, float cx, float cy, float s, int color) {
        g.poly(new float[]{cx, cy - s * 0.58f, cx + s * 0.34f, cy - s * 0.10f, cx + s * 0.42f, cy + s * 0.26f,
                cx + s * 0.20f, cy + s * 0.56f, cx - s * 0.20f, cy + s * 0.56f, cx - s * 0.42f, cy + s * 0.24f,
                cx - s * 0.26f, cy - s * 0.12f}, color);
    }
}
