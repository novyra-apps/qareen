package app.novyra.tawam;

/** Geometry for the active screen. Renderer draws from these rects and the app hit-tests the same ones,
 *  so a button can never be drawn somewhere it is not tappable. */
final class Lay {

    static final int N = Hot.MODE0 + 3;
    final float[][] r = new float[N][];
    final float[][] base = new float[N][];
    final float[][] ov = new float[N][];
    private float[][] tgt = base;
    int W = 1080, H = 2340, screen = Ui.HOME, overlay = Ui.OV_NONE, world = 0;
    /** Set by App before every build: whether the play screen shows the retry pill. */
    boolean retryShown = false;
    /** Set by App before every build: whether the result card is a lost challenge. */
    boolean failCard = false;

    void build(Ui ui, int w, int h) {
        W = w; H = h; screen = ui.screen; overlay = ui.overlay; world = ui.world;
        for (int i = 0; i < N; i++) { base[i] = null; ov[i] = null; r[i] = null; }

        // the screen underneath is always laid out, so it can still be drawn under a sheet
        tgt = base;
        if (screen == Ui.HOME) home();
        else if (screen == Ui.MAP) map();
        else if (screen == Ui.CHAL) challenges();
        else if (screen == Ui.SET) settings();
        else if (screen == Ui.HELP) help();
        else if (screen == Ui.SKIN) skins();
        else if (screen == Ui.PLAY) play();

        tgt = ov;
        if (overlay == Ui.OV_INFO) { info(); merge(); return; }
        if (overlay == Ui.OV_PAUSE) pause();
        else if (overlay == Ui.OV_CLEAR) clear();
        else if (overlay == Ui.OV_WORLD) worldCard();
        else if (overlay == Ui.OV_END) endCard();
        else if (overlay == Ui.OV_RESET) resetCard();
        merge();
    }

    private void merge() {
        for (int i = 0; i < N; i++) r[i] = ov[i] != null ? ov[i] : base[i];
    }

    float[] at(int id) { return id >= 0 && id < r.length ? r[id] : null; }

    void put(int id, float l, float t, float rr, float b) { tgt[id] = new float[]{l, t, rr, b}; }

    int hit(float x, float y) {
        float[][] src = overlay == Ui.OV_NONE ? base : ov;
        for (int i = 1; i < src.length; i++) {
            float[] q = src[i];
            if (q == null) continue;
            if (x >= q[0] && x <= q[2] && y >= q[1] && y <= q[3]) return i;
        }
        return Hot.NONE;
    }

    private float m() { return W * 0.06f; }

    private void back() {
        float s = W * 0.115f, top = H * 0.028f;
        put(Hot.BACK, W - m() - s, top, W - m(), top + s);
    }

    /** The home column: the twins own the middle, the card and the doors sit around them.
     *  Every block is a fraction of the screen, so the same column holds on a short phone. */
    static final float HOME_HERO_TOP = 0.160f, HOME_HERO_H = 0.112f, HOME_TILE_H = 0.084f;
    static final float HOME_STATS_H = 0.062f, HOME_MODE_H = 0.056f;
    static final float HOME_TWINS_V = 0.455f, HOME_TWINS_R = 0.150f;
    static final float HOME_MODE_TOP = 0.594f;
    static final float HOME_TILE_TOP = 0.672f, HOME_TILE_TOP2 = 0.766f;
    static final float HOME_STATS_TOP = 0.878f;

    private void home() {
        float mg = m();
        float heroTop = H * HOME_HERO_TOP;
        put(Hot.HERO, mg, heroTop, W - mg, heroTop + H * HOME_HERO_H);

        // the twins: the biggest thing on the screen, and a tap makes them bounce
        float cy = H * HOME_TWINS_V, r = W * HOME_TWINS_R;
        put(Hot.TWINS, W * 0.5f - W * 0.195f - r, cy - r * 1.5f, W * 0.5f + W * 0.195f + r, cy + r * 1.5f);

        // the play-style strip: three chips, one tap, remembered in the save. Right to left,
        // because the first chip is the one the eye starts on.
        float my = H * HOME_MODE_TOP, mh = H * HOME_MODE_H;
        float gap = W * 0.028f;
        float chip = (W - 2 * mg - 2 * gap) / 3f;
        for (int i = 0; i < 3; i++) {
            float x = W - mg - chip - i * (chip + gap);
            put(Hot.MODE0 + i, x, my, x + chip, my + mh);
        }
        // the four doors: two rows, the map first (top right), then settings
        float tw = (W - 2 * mg - W * 0.030f) / 2f, th = H * HOME_TILE_H;
        float y0 = H * HOME_TILE_TOP;
        put(Hot.TILE_MAP, W - mg - tw, y0, W - mg, y0 + th);
        put(Hot.TILE_CHAL, mg, y0, mg + tw, y0 + th);
        float y1 = H * HOME_TILE_TOP2;
        put(Hot.TILE_SET, W - mg - tw, y1, W - mg, y1 + th);
        put(Hot.TILE_HELP, mg, y1, mg + tw, y1 + th);
    }

    private void map() {
        back();
        int nw = Levels.WORLD_NAMES.length;
        float cw = (W - 2 * m() - (nw - 1) * W * 0.018f) / nw;
        for (int i = 0; i < nw; i++) {
            float x = m() + i * (cw + W * 0.018f);
            put(Hot.WORLD0 + i, x, H * 0.118f, x + cw, H * 0.168f);
        }
        for (int i = 0; i < Levels.PER_WORLD; i++) {
            float[] f = floorBox(W, H, i);
            put(Hot.NODE0 + i, f[0], f[1] - (f[3] - f[1]) * 0.45f, f[2], f[3] + (f[3] - f[1]) * 0.45f);
        }
    }

    private static float[][] floors;
    private static float floorsW, floorsH;

    /** One floor of the tower on the map screen: i = 0 is the lowest floor (the first level of the
     *  world), the floors get closer together and narrower toward the top so the climb reads as height.
     *  Computed once per size and shared, so a frame allocates nothing. */
    static float[] floorBox(float W, float H, int i) {
        if (floors == null || floorsW != W || floorsH != H) {
            int n = Levels.PER_WORLD;
            floors = new float[n][];
            floorsW = W; floorsH = H;
            float top = H * 0.282f, bot = H * 0.880f;
            float s0 = (bot - top) / (n - 0.09f * (n - 1));
            float y = bot, h = W * 0.060f;
            for (int k = 0; k < n; k++) {
                float half = W * (0.405f - 0.105f * k / (float) (n - 1));
                floors[k] = new float[]{W * 0.5f - half, y - h, W * 0.5f + half, y};
                y -= s0 * (1f - 0.18f * k / (n - 1));
            }
        }
        return floors[i];
    }

    private void challenges() {
        back();
        float mg = m(), h = H * 0.145f;
        for (int i = 0; i < 4; i++) {
            float y = H * 0.172f + i * (h + H * 0.019f);
            put(Hot.CHAL0 + i, mg, y, W - mg, y + h);
        }
    }

    /** Settings rows, top to bottom: sound, haptics, the touch scheme, the colours, then the
     *  three cards. The theme block sits lower than it used to so the control row has room, and
     *  every row keeps the same height and gutter as the two switches above it. */
    static final float SET_CTL_TOP = 0.306f, SET_CTL_H = 0.050f;
    static final float SET_SENS_TOP = 0.366f;
    static final float SET_THEME_HEAD = 0.458f, SET_THEME_SUB = 0.484f, SET_THEME_TOP = 0.502f;
    static final float SET_SKIN_TOP = 0.724f, SET_RESET_TOP = 0.788f, SET_ABOUT_TOP = 0.850f;

    private void settings() {
        back();
        float mg = m();
        put(Hot.SOUND, W - mg - W * 0.22f, H * 0.168f, W - mg, H * 0.218f);
        put(Hot.HAPTICS, W - mg - W * 0.22f, H * 0.238f, W - mg, H * 0.288f);
        // the touch scheme: two chips, the chosen one filled, on the same row height as the
        // switches above so the column stays on one grid
        float cw = W * 0.125f, cg = W * 0.014f;
        float cy0 = H * SET_CTL_TOP, cy1 = cy0 + H * SET_CTL_H;
        put(Hot.CTL_STICK, W - mg - cw, cy0, W - mg, cy1);
        put(Hot.CTL_DRAG, W - mg - cw - cg - cw, cy0, W - mg - cw - cg, cy1);
        // the stick's reach: three chips, calm at the longest travel
        float scw = W * 0.145f, scg = W * 0.010f;
        float sy0 = H * SET_SENS_TOP, sy1 = sy0 + H * SET_CTL_H;
        for (int i = 0; i < 3; i++) {
            float x = W - mg - scw - i * (scw + scg);
            put(Hot.SENS0 + i, x, sy0, x + scw, sy1);
        }
        float sw = (W - 2 * mg - 3 * W * 0.022f) / 4f, sh = H * 0.088f;
        for (int i = 0; i < 7; i++) {
            int cx = i % 4, cy = i / 4;
            float x = mg + cx * (sw + W * 0.022f);
            float y = H * SET_THEME_TOP + cy * (sh + H * 0.026f);
            put(Hot.THEME0 + i, x, y, x + sw, y + sh);
        }
        put(Hot.SKIN_BTN, mg, H * SET_SKIN_TOP, W - mg, H * SET_SKIN_TOP + H * 0.050f);
        put(Hot.RESET, mg, H * SET_RESET_TOP, W - mg, H * SET_RESET_TOP + H * 0.050f);
        put(Hot.ABOUT, mg, H * SET_ABOUT_TOP, W - mg, H * SET_ABOUT_TOP + H * 0.050f);
    }

    private void skins() {
        back();
        float mg = m(), gw = (W - 2 * mg - W * 0.030f) / 2f, gh = H * 0.168f;
        for (int i = 0; i < Design.SKIN_NAME.length; i++) {
            int cx = i % 2, cy = i / 2;
            float x = mg + cx * (gw + W * 0.030f);
            float y = H * 0.208f + cy * (gh + H * 0.030f);
            put(Hot.SKIN0 + i, x, y, x + gw, y + gh);
        }
    }

    private void help() {
        back();
        put(Hot.START, m(), H * 0.845f, W - m(), H * 0.910f);
    }

    private void play() {
        float s = W * 0.135f;
        put(Hot.PAUSE, W - m() - s, H * 0.016f, W - m(), H * 0.016f + s);
        // the retry sits in the field, never in the HUD band and never under the banner
        float bottom = H * 0.982f - H * AdsCfg.PLAY_INSET;
        if (retryShown) {
            put(Hot.RETRY_NOW, W * 0.24f, bottom - H * 0.132f, W * 0.76f, bottom - H * 0.080f);
            // the rewarded pill is always there: with an ad it shows one, without an ad it hands
            // out the same shield and says so. A button that only existed when an ad had loaded
            // is exactly why it looked broken.
            put(Hot.REWARD_NOW, W * 0.24f, bottom - H * 0.072f, W * 0.76f, bottom - H * 0.024f);
        }
    }

    private void info() {
        float mg = m();
        put(Hot.START, mg, H * 0.735f, W - mg, H * 0.800f);
        put(Hot.CLOSE, mg + W * 0.030f, H * 0.292f, mg + W * 0.030f + W * 0.105f, H * 0.292f + W * 0.105f);
    }

    private void pause() {
        float mg = W * 0.10f, w = W - 2 * mg;
        put(Hot.RESUME, mg, H * 0.395f, W - mg, H * 0.462f);
        put(Hot.RESTART, mg, H * 0.478f, W - mg, H * 0.545f);
        put(Hot.MAP_BTN, mg, H * 0.561f, W - mg, H * 0.628f);
    }

    private void clear() {
        float mg = W * 0.09f, w = W - 2 * mg;
        if (failCard) {
            // the retry is the one prominent button; the map is the small way out
            put(Hot.RETRY, mg, H * 0.735f, W - mg, H * 0.802f);
            put(Hot.MAP_BTN, W * 0.5f - w * 0.29f, H * 0.818f, W * 0.5f + w * 0.29f, H * 0.872f);
            return;
        }
        put(Hot.NEXT, mg, H * 0.735f, W - mg, H * 0.800f);
        put(Hot.RETRY, mg, H * 0.812f, mg + (w - W * 0.03f) / 2f, H * 0.872f);
        put(Hot.MAP_BTN, mg + (w + W * 0.03f) / 2f, H * 0.812f, W - mg, H * 0.872f);
    }

    private void worldCard() {
        float mg = W * 0.10f;
        put(Hot.NEXT, mg, H * 0.700f, W - mg, H * 0.765f);
        put(Hot.MAP_BTN, mg, H * 0.777f, W - mg, H * 0.842f);
    }

    private void endCard() {
        float mg = W * 0.10f;
        put(Hot.MAP_BTN, mg, H * 0.700f, W - mg, H * 0.765f);
    }

    private void resetCard() {
        put(Hot.RESET_YES, W * 0.09f, H * 0.545f, W * 0.47f, H * 0.612f);
        put(Hot.RESET_NO, W * 0.53f, H * 0.545f, W * 0.91f, H * 0.612f);
    }

}
