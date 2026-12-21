package app.novyra.tawam;

/** Pure save/progression logic: no Android, so it can be tested on a plain JVM. */
final class Progress {

    static final int TOTAL = Levels.ALL.length;
    static final int[] THEME_AT = {4, 9, 19, 29, 39, 49};   // clears needed to unlock themes 1..6
    static final int THEMES = 7;

    long cleared = 0L;
    float[] best = new float[TOTAL];      // best time attack run per level, 0 = none
    int theme = 0;
    boolean sound = true;
    boolean haptics = true;

    boolean isCleared(int i) { return i >= 0 && i < TOTAL && (cleared & (1L << i)) != 0; }

    void markCleared(int i) { if (i >= 0 && i < TOTAL) cleared |= (1L << i); }

    int clearedCount() { return Long.bitCount(cleared); }

    boolean isUnlocked(int i) { return i == 0 || isCleared(i - 1); }

    int nextLevel() {
        for (int i = 0; i < TOTAL; i++) if (!isCleared(i)) return i;
        return TOTAL - 1;
    }

    int worldOf(int i) { return i / Levels.PER_WORLD; }

    boolean worldUnlocked(int w) { return w >= 0 && w < 5 && isUnlocked(w * Levels.PER_WORLD); }

    int worldsUnlocked() {
        int n = 1;
        while (n < 5 && worldUnlocked(n)) n++;
        return n;
    }

    int themesUnlocked() {
        int n = 1;
        int c = clearedCount();
        for (int k = 0; k < THEME_AT.length; k++) if (c >= THEME_AT[k]) n = k + 2;
        return Math.min(n, THEMES);
    }

    boolean themeUnlocked(int t) { return t < themesUnlocked(); }

    int themeNeededFor(int t) { return t <= 0 ? 0 : THEME_AT[t - 1]; }

    /** 0 none, 1 cleared, 2 silver, 3 gold. */
    int medal(int i) {
        if (!isCleared(i)) return 0;
        if (best[i] <= 0f) return 1;
        float par = Levels.ALL[i].par;
        if (best[i] <= par * 1.30f) return 3;
        if (best[i] <= par * 1.85f) return 2;
        return 1;
    }

    int medals(int kind) {
        int n = 0;
        for (int i = 0; i < TOTAL; i++) if (medal(i) >= kind) n++;
        return n;
    }

    /** Records a run; returns true when it beat the stored best. */
    boolean recordTime(int i, float t) {
        if (i < 0 || i >= TOTAL || t <= 0f) return false;
        if (best[i] <= 0f || t < best[i]) { best[i] = t; return true; }
        return false;
    }

    String unlockNote(int levelJustCleared) {
        int n = clearedCount();
        int t = themesUnlocked() - 1;
        if (t > 0 && n == THEME_AT[t - 1]) return "فتحت نمط ألوان جديد";
        if (levelJustCleared + 1 < TOTAL && (levelJustCleared + 1) % Levels.PER_WORLD == 0) {
            int w = (levelJustCleared + 1) / Levels.PER_WORLD;
            if (w < Levels.WORLD_NAMES.length) return "فتحت عالم: " + Levels.WORLD_NAMES[w];
        }
        return null;
    }

    String encode() {
        StringBuilder b = new StringBuilder();
        b.append(cleared).append('|').append(theme).append('|').append(sound ? 1 : 0).append('|').append(haptics ? 1 : 0).append('|');
        for (int i = 0; i < TOTAL; i++) {
            if (i > 0) b.append(',');
            if (best[i] > 0f) b.append(Math.round(best[i] * 100f));
        }
        return b.toString();
    }

    void decode(String s) {
        if (s == null || s.length() == 0) return;
        try {
            String[] p = s.split("\\|", -1);
            if (p.length >= 4) {
                cleared = Long.parseLong(p[0]);
                theme = Math.max(0, Math.min(THEMES - 1, Integer.parseInt(p[1])));
                sound = "1".equals(p[2]);
                haptics = "1".equals(p[3]);
            }
            if (p.length >= 5 && p[4].length() > 0) {
                String[] t = p[4].split(",");
                for (int i = 0; i < Math.min(t.length, TOTAL); i++) {
                    if (t[i].length() == 0) continue;
                    best[i] = Integer.parseInt(t[i]) / 100f;
                }
            }
        } catch (Exception e) { cleared = 0; theme = 0; sound = true; haptics = true; }
        if (theme >= themesUnlocked()) theme = 0;
    }
}
