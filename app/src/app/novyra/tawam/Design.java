package app.novyra.tawam;

/** One visual system for the whole game: palette, type scale, cards, pills, icons. */
final class Design {

    /** Star album: a deep violet stage, a green hill at the bottom, cream sticker cards with a
     *  hard dark outline, and one loud accent colour per idea. */
    static final int BG0 = 0xFF4C2270, BG1 = 0xFF65339B;
    static final int SURF = 0xFFFBF3DE, SURF2 = 0xFFF3E7CB, SURF3 = 0xFFE8D9B4;
    static final int LINE = 0xFF2E1533, LINE2 = 0xFF43214C;
    static final int TXT = 0xFF2E1533, TXT2 = 0xFF6B4A78, MUTED = 0xFF8A6F94, DIS = 0xFFB9A8BF;
    static final int CY = 0xFF25B99A, MG = 0xFFF2547D, GOLD = 0xFFF5B731, RED = 0xFFF2547D, GREEN = 0xFF25B99A;
    static final int GLASS = 0xFF2E1533;

    // the album's own colours
    static final int INK = 0xFF2E1533;          // every outline and every dark label
    static final int CREAM = 0xFFFBF3DE;        // every card
    static final int CREAM2 = 0xFFF3E7CB;       // an inner well on a card
    static final int YEL = 0xFFFFC22E;          // the one primary button
    static final int PINK = 0xFFF2547D, TEAL = 0xFF25B99A, BLUE = 0xFF3C8DF5, VIOLET = 0xFFA66BE8;
    static final int HILL = 0xFF2FA96B;         // the green ground under every screen
    static final int ONBG = 0xFFFDF6E3;         // text that sits on the violet
    static final int SHADOW = 0xFF3A1A50;       // the hard offset under a card or a button

    /** Theme accent pairs: {teal, gold} first, then six unlocked alternates. */
    static final int[][] TH = {
        {0xFF25B99A, 0xFFF5B731},
        {0xFFF2547D, 0xFF3C8DF5},
        {0xFFA66BE8, 0xFFF5B731},
        {0xFF25B99A, 0xFFF2547D},
        {0xFFFFC22E, 0xFFF2547D},
        {0xFF3C8DF5, 0xFF25B99A},
        {0xFFF5B731, 0xFFA66BE8}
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

    /** Everything that does not move: the violet stage, the green hill under it, confetti, and the
     *  few shapes that give the album its depth. Drawn once into a cached layer on the phone. */
    static void screenStatic(Gfx g, float W, float H, int accent, int accent2, float climb) {
        g.vGrad(0, 0, W, H, BG1, BG0);
        g.radial(W * 0.18f, H * 0.06f, W * 0.75f, alpha(0xFF8A55C0, 0.35f));
        hill(g, W, H);
        confetti(g, W, H, accent, accent2);
    }

    /** The green ground: a wide rounded hill across the bottom of every screen. */
    static void hill(Gfx g, float W, float H) {
        float top = H * 0.905f;
        g.roundRect(-W * 0.30f, top, W * 1.30f, H * 1.30f, H * 0.085f, HILL);
        g.roundRect(-W * 0.30f, top - H * 0.012f, W * 1.30f, top + H * 0.010f, H * 0.012f, alpha(0xFF3BC07C, 0.85f));
    }

    /** Scattered squares, the album's paper confetti. Deterministic, so the screen never flickers. */
    static void confetti(Gfx g, float W, float H, int a, int b) {
        int[] cols = {a, b, PINK, YEL, VIOLET, TEAL};
        for (int i = 0; i < 14; i++) {
            float x = hash(i * 17 + 3) * W;
            float y = hash(i * 23 + 7) * H * 0.86f;
            float s2 = W * (0.010f + hash(i * 31 + 5) * 0.010f);
            g.save();
            g.translate(x, y);
            g.rotate(hash(i * 41 + 9) * 70f - 35f);
            g.rect(-s2 * 0.5f, -s2 * 0.5f, s2 * 0.5f, s2 * 0.5f, alpha(cols[i % cols.length], 0.85f));
            g.restore();
        }
    }

    /** Kept for the callers that used to draw the tower; the album has no tower. */
    static void tower(Gfx g, float W, float H, int accent, int accent2, float climb) { }

    /** Kept for the callers that used to stack far floors. */
    static void farFloor(Gfx g, float l, float y, float r, float k) { }

    /** A short rail of dashes, used on the map between two levels. */
    static void climbRail(Gfx g, float x, float top, float bot, float frac, int ca, int cb, float[] ticks) {
        float w = Math.max(2.0f, (bot - top) * 0.010f);
        for (float y = top; y < bot; y += w * 3.4f) {
            g.roundRect(x - w * 0.5f, y, x + w * 0.5f, Math.min(bot, y + w * 1.6f), w * 0.5f, alpha(ONBG, 0.55f));
        }
    }

    /** A floor: a dark ink bar with a cream lip on top and a hard shadow under it. */
    static void slab(Gfx g, float l, float t, float r, float b, float rad) {
        float h = b - t, w = r - l;
        if (h < 1f || w < 1f) return;
        float rr = Math.min(rad, h * 0.42f);
        g.roundRect(l, t + h * 0.16f, r, b + h * 0.16f, rr, alpha(SHADOW, 0.55f));
        g.roundRect(l, t, r, b, rr, INK);
        g.line(l + rr * 0.7f, t + Math.max(1.4f, h * 0.10f), r - rr * 0.7f, t + Math.max(1.4f, h * 0.10f),
                alpha(CREAM, 0.30f), Math.max(1.4f, h * 0.10f));
    }

    /** Kept for the callers that used to draw light shafts. */
    static void shafts(Gfx g, float W, float H, int accent) { }

    /** A few soft dots far behind the play, so a big violet field is not flat. */
    static void specks(Gfx g, float W, float H, float scroll) {
        for (int i = 0; i < 18; i++) {
            float x = hash(i * 7 + 1) * W;
            float y = (hash(i * 13 + 5) * H + scroll) % H;
            if (y < 0f) y += H;
            float r = W * (0.0016f + hash(i * 29 + 3) * 0.0030f);
            g.circle(x, y, r, alpha(0xFFFFFFFF, 0.06f + hash(i * 37 + 11) * 0.10f));
        }
    }

    static float hash(int n) {
        int h = n * 374761393 + 668265263;
        h = (h ^ (h >> 13)) * 1274126177;
        return ((h ^ (h >> 16)) & 0x7FFFFFFF) / (float) 0x7FFFFFFF;
    }

    /** Kept: a flat fill inside a rounded rect, for the callers that asked for a gradient. */
    static void glassFill(Gfx g, float l, float t, float r, float b, float rad, int top, int bottom) {
        g.roundRect(l, t, r, b, rad, top);
    }

    /** The album card: cream, a hard dark outline, and a solid shadow stepped down behind it. */
    static void panel(Gfx g, float l, float t, float r, float b, float rad, int accent, float k) {
        float h = b - t;
        float step = Math.max(4f, h * 0.055f);
        g.roundRect(l, t + step, r, b + step, rad, alpha(SHADOW, 0.55f * Math.min(1f, k)));
        g.roundRect(l, t, r, b, rad, CREAM);
        g.roundRectStroke(l, t, r, b, rad, INK, Math.max(2.5f, h * 0.022f));
        if (accent != 0) g.roundRect(l, t, r, b, rad, alpha(accent, 0.06f * k));
    }

    /** A twin: a flat sticker disc with a dark outline, a face, and its shape on top. */
    static void orb(Gfx g, float x, float y, float r, int col) { orb(g, x, y, r, col, 0); }

    static void orb(Gfx g, float x, float y, float r, int col, int style) {
        float lw = Math.max(2.2f, r * 0.13f);
        // shadow, then the disc, then the outline: the album's sticker
        g.circle(x, y + r * 0.16f, r * 1.02f, alpha(SHADOW, 0.45f));
        g.circle(x, y, r, col);
        g.circle(x, y, r, 0);
        g.arc(x, y, r - lw * 0.5f, 0f, 360f, INK, lw);

        // the face: two eyes and a small smile
        float ex = r * 0.30f, ey = -r * 0.06f, er = Math.max(1.4f, r * 0.085f);
        g.circle(x - ex, y + ey, er, INK);
        g.circle(x + ex, y + ey, er, INK);
        g.arc(x, y + r * 0.10f, r * 0.30f, 20f, 140f, INK, Math.max(1.6f, r * 0.10f));

        // the shape on top, which is what the stars buy; style -1 draws none of it
        if (style < 0) return;
        float cy = y - r * 1.32f;
        if (style == 0) {
            float s2 = r * 0.34f;
            g.poly(new float[]{x, cy - s2, x + s2, cy, x, cy + s2, x - s2, cy}, alpha(CREAM, 0.98f));
            g.polyStroke(new float[]{x, cy - s2, x + s2, cy, x, cy + s2, x - s2, cy, x, cy - s2}, INK, Math.max(1.6f, r * 0.08f));
        } else if (style == 1) {
            g.arc(x, cy + r * 0.30f, r * 0.62f, 180f, 180f, CREAM, Math.max(2.4f, r * 0.13f));
        } else if (style == 2) {
            g.arc(x, cy + r * 0.42f, r * 0.34f, 0f, 360f, CREAM, Math.max(2.4f, r * 0.13f));
            g.arc(x, cy + r * 0.42f, r * 0.34f, 0f, 360f, INK, Math.max(1.2f, r * 0.05f));
        } else if (style == 3) {
            star(g, x, cy + r * 0.26f, r * 0.46f, GOLD);
        } else if (style == 4) {
            float s2 = r * 0.44f;
            g.poly(new float[]{x, cy - s2 * 0.2f, x + s2 * 0.7f, cy + s2 * 0.9f, x, cy + s2 * 0.5f, x - s2 * 0.7f, cy + s2 * 0.9f},
                    PINK);
            g.polyStroke(new float[]{x, cy - s2 * 0.2f, x + s2 * 0.7f, cy + s2 * 0.9f, x, cy + s2 * 0.5f, x - s2 * 0.7f, cy + s2 * 0.9f,
                    x, cy - s2 * 0.2f}, INK, Math.max(1.4f, r * 0.06f));
        } else {
            float w = r * 0.46f, h2 = r * 0.30f;
            g.poly(new float[]{x - w, cy + h2 * 1.4f, x - w, cy - h2 * 0.4f, x - w * 0.45f, cy + h2 * 0.35f,
                    x, cy - h2, x + w * 0.45f, cy + h2 * 0.35f, x + w, cy - h2 * 0.4f, x + w, cy + h2 * 1.4f},
                    GOLD);
            g.polyStroke(new float[]{x - w, cy + h2 * 1.4f, x - w, cy - h2 * 0.4f, x - w * 0.45f, cy + h2 * 0.35f,
                    x, cy - h2, x + w * 0.45f, cy + h2 * 0.35f, x + w, cy - h2 * 0.4f, x + w, cy + h2 * 1.4f},
                    INK, Math.max(1.4f, r * 0.06f));
        }
    }

    static void dim(Gfx g, float W, float H) { dim(g, W, H, 1f); }

    /** The screen behind a sheet or a dialog: near-black, so the panel reads as a surface lying on
     *  top of the screen instead of as part of it. */
    static void scrim(Gfx g, float W, float H, float k) {
        if (k <= 0.004f) return;
        g.rect(0, -H * 0.06f, W, H * 1.06f, alpha(0xFF000000, Motion.SCRIM * Math.min(1f, k)));
    }

    static void dim(Gfx g, float W, float H, float k) {
        // overscanned: cards slide in, and the dim must not leave a bright strip behind
        if (k <= 0.004f) return;
        g.rect(0, -H * 0.06f, W, H * 1.06f, alpha(0xFF2C0F42, 0.62f * Math.min(1f, k)));
    }

    static void star(Gfx g, float cx, float cy, float rad, int color) {
        float lw = Math.max(1.6f, rad * 0.20f);
        float[] pts = starPts(cx, cy, rad);
        g.poly(pts, color);
        float[] closed = new float[22];
        System.arraycopy(pts, 0, closed, 0, 20);
        closed[20] = pts[0]; closed[21] = pts[1];
        g.polyStroke(closed, INK, lw);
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
