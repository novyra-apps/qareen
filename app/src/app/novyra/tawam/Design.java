package app.novyra.tawam;

/** One visual system for the whole game: palette, type scale, cards, pills, icons. */
final class Design {

    static final int BG0 = 0xFF04060D, BG1 = 0xFF121A3C;
    static final int SURF = 0xFF141E38, SURF2 = 0xFF1A2646, SURF3 = 0xFF223055;
    static final int LINE = 0xFF2A3A5C, LINE2 = 0xFF3D527E;
    static final int TXT = 0xFFF4F8FF, TXT2 = 0xFFA6B6D4, MUTED = 0xFF6A7A99, DIS = 0xFF2A3550;
    static final int CY = 0xFF35E0D0, MG = 0xFFFF3D8B, GOLD = 0xFFFFC64A, RED = 0xFFFF4A5E, GREEN = 0xFF4ADE80;
    /** Light for glass edges, reflections and the tower's shafts. */
    static final int GLASS = 0xFFC9DEFF;

    /** Theme accent pairs: {cyan, magenta} first, then six unlocked alternates. */
    static final int[][] TH = {
        {0xFF35E0D0, 0xFFFF3D8B},
        {0xFFFFA23C, 0xFFB06BFF},
        {0xFF63E67A, 0xFF2FBEE8},
        {0xFF8FD8FF, 0xFFE8F4FF},
        {0xFFFF7A45, 0xFFFFD84A},
        {0xFFFFD166, 0xFFFFF3D6},
        {0xFFB98CFF, 0xFFFF7AD9}
    };
    static final String[] TH_NAME = {"نيون", "غروب", "غابة", "جليد", "جمر", "ذهب", "بنفسج"};
    /** Stars needed to unlock each theme. Theme 0 is always open. */
    static final int[] TH_NEED = {0, 6, 18, 36, 60, 90, 120};

    static final char[] AR = {'\u0660','\u0661','\u0662','\u0663','\u0664','\u0665','\u0666','\u0667','\u0668','\u0669'};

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

    static void screen(Gfx g, float W, float H, int accent) {
        g.vGrad(0, 0, W, H, BG1, BG0);
        g.radial(W * 0.54f, -H * 0.03f, W * 1.30f, alpha(0xFF7B63FF, 0.22f));
        g.radial(W * 0.04f, H * 0.44f, W * 0.95f, alpha(accent, 0.10f));
        g.radial(W * 0.96f, H * 0.90f, W * 0.80f, alpha(0xFFFFFFFF, 0.045f));
        shafts(g, W, H, accent);
        specks(g, W, H, 0f);
    }

    /** Light shafts from above, the tower's signature. Soft, so text stays readable on top. */
    static void shafts(Gfx g, float W, float H, int accent) {
        beam(g, W * 0.02f, W * 0.34f, W * 0.20f, W * 0.62f, 0f, H, 0xFFFFFFFF, 0.075f);
        beam(g, W * 0.46f, W * 0.18f, W * 0.62f, W * 0.30f, 0f, H, 0xFFFFFFFF, 0.045f);
        beam(g, W * 0.84f, W * 0.14f, W * 1.04f, W * 0.26f, 0f, H * 0.92f, accent, 0.070f);
    }

    /** One tapered beam drawn in stacked slices, fading out on the way down. */
    static void beam(Gfx g, float x0, float w0, float x1, float w1, float y0, float y1, int color, float a) {
        int layers = 10;
        for (int i = 0; i < layers; i++) {
            float f0 = i / (float) layers, f1 = (i + 1) / (float) layers;
            float ya = y0 + (y1 - y0) * f0, yb = y0 + (y1 - y0) * f1;
            float xa0 = x0 + (x1 - x0) * f0, xa1 = x0 + w0 + (x1 + w1 - x0 - w0) * f0;
            float xb0 = x0 + (x1 - x0) * f1, xb1 = x0 + w0 + (x1 + w1 - x0 - w0) * f1;
            g.poly(new float[]{xa0, ya, xa1, ya, xb1, yb, xb0, yb}, alpha(color, a * (1f - f0) * 0.55f));
        }
    }

    /** Deterministic specks of dust or far-off light, so the tower never reads as flat black. */
    static void specks(Gfx g, float W, float H, float scroll) {
        for (int i = 0; i < 54; i++) {
            float x = hash(i * 7 + 1) * W;
            float y = (hash(i * 13 + 5) * H + scroll) % H;
            if (y < 0f) y += H;
            float r = W * (0.0015f + hash(i * 29 + 3) * 0.0028f);
            g.circle(x, y, r, alpha(0xFFFFFFFF, 0.07f + hash(i * 37 + 11) * 0.20f));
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
        g.roundRect(l, t + h * 0.035f, r, b + h * 0.055f, rad, alpha(0xFF02040A, 0.30f * k));
        g.roundRect(l, t, r, b, rad, alpha(0xFF121C34, 0.88f * k));
        glassFill(g, l, t, r, b, rad, alpha(0xFFFFFFFF, 0.075f * k), alpha(0xFFFFFFFF, 0.010f * k));
        g.radial(l + (r - l) * 0.20f, t + h * 0.10f, (r - l) * 0.85f, alpha(accent, 0.10f * k));
        g.roundRectStroke(l, t, r, b, rad, alpha(GLASS, 0.20f * k), 1.4f);
        g.line(l + rad * 0.8f, t + 1.2f, r - rad * 0.8f, t + 1.2f, alpha(0xFFFFFFFF, 0.22f * k), 1.6f);
    }

    /** Glossy glass sphere: dark base, light from the top left, specular dot, rim light. */
    static void orb(Gfx g, float x, float y, float r, int col) {
        g.radial(x, y, r * 3.6f, alpha(col, 0.22f));
        g.circle(x, y, r, dark(col, 0.50f));
        g.radial(x - r * 0.26f, y - r * 0.28f, r * 1.55f, alpha(mix(col, 0xFFFFFFFF, 0.55f), 0.90f));
        g.circle(x, y, r, alpha(col, 0.55f));
        g.radial(x - r * 0.30f, y - r * 0.34f, r * 1.10f, alpha(mix(col, 0xFFFFFFFF, 0.80f), 0.75f));
        g.arc(x, y, r * 0.94f, 20f, 130f, alpha(0xFFFFFFFF, 0.30f), Math.max(1.5f, r * 0.12f));
        g.arc(x, y, r * 1.10f, 0f, 360f, alpha(col, 0.40f), Math.max(1.4f, r * 0.08f));
        g.circle(x - r * 0.32f, y - r * 0.38f, r * 0.22f, alpha(0xFFFFFFFF, 0.88f));
    }

    static void dim(Gfx g, float W, float H) {
        g.rect(0, 0, W, H, 0xE005070D);
    }

    static void star(Gfx g, float cx, float cy, float rad, int color) {
        float[] p = new float[20];
        for (int i = 0; i < 10; i++) {
            double a = -Math.PI / 2 + i * Math.PI / 5;
            float rr = (i % 2 == 0) ? rad : rad * 0.46f;
            p[i * 2] = cx + (float) Math.cos(a) * rr;
            p[i * 2 + 1] = cy + (float) Math.sin(a) * rr;
        }
        g.poly(p, color);
    }

    static void diamond(Gfx g, float cx, float cy, float rad, int color) {
        g.poly(new float[]{cx, cy - rad, cx + rad * 0.72f, cy, cx, cy + rad, cx - rad * 0.72f, cy}, color);
    }

    static void check(Gfx g, float cx, float cy, float s, int color, float w) {
        g.polyStroke(new float[]{cx - s * 0.5f, cy + s * 0.02f, cx - s * 0.12f, cy + s * 0.42f, cx + s * 0.55f, cy - s * 0.42f}, color, w);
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
        g.poly(new float[]{cx - s * 0.42f, cy - s * 0.62f, cx + s * 0.62f, cy, cx - s * 0.42f, cy + s * 0.62f}, color);
    }

    static void pauseIcon(Gfx g, float cx, float cy, float s, int color) {
        float w = s * 0.20f;
        g.roundRect(cx - s * 0.42f, cy - s * 0.55f, cx - s * 0.42f + w, cy + s * 0.55f, w * 0.5f, color);
        g.roundRect(cx + s * 0.22f, cy - s * 0.55f, cx + s * 0.22f + w, cy + s * 0.55f, w * 0.5f, color);
    }

    /** Back chevron for a right-to-left screen: points right. */
    static void backIcon(Gfx g, float cx, float cy, float s, int color, float w) {
        g.polyStroke(new float[]{cx - s * 0.26f, cy - s * 0.42f, cx + s * 0.24f, cy, cx - s * 0.26f, cy + s * 0.42f}, color, w);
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
