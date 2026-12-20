package app.novyra.tawam;

/** Pure save/progression logic: no Android, so it can be tested on a plain JVM. */
final class Progress {

    static final int TOTAL = Levels.ALL.length;
    static final int[] THEME_AT = {4, 9, 19, 29, 39};   // clears needed to unlock themes 1..5
    static final int THEMES = 6;

    long cleared = 0L;
    int theme = 0;
    boolean sound = true;
    boolean haptics = true;

    boolean isCleared(int i) { return i >= 0 && i < TOTAL && (cleared & (1L << i)) != 0; }

    void markCleared(int i) { if (i >= 0 && i < TOTAL) cleared |= (1L << i); }

    int clearedCount() { return Long.bitCount(cleared); }

    boolean isUnlocked(int i) { return i == 0 || isCleared(i - 1); }

    /** First level not yet cleared, so «continue» always resumes at the frontier. */
    int nextLevel() {
        for (int i = 0; i < TOTAL; i++) if (!isCleared(i)) return i;
        return TOTAL - 1;
    }

    int worldOf(int i) { return i / Levels.PER_WORLD; }

    boolean worldUnlocked(int w) { return isUnlocked(w * Levels.PER_WORLD); }

    int worldsUnlocked() {
        int n = 1;
        while (n < 4 && worldUnlocked(n)) n++;
        return n;
    }

    int themesUnlocked() {
        int n = 1;
        int c = clearedCount();
        for (int k = 0; k < THEME_AT.length; k++) if (c >= THEME_AT[k]) n = k + 2;
        return n;
    }

    boolean themeUnlocked(int t) { return t < themesUnlocked(); }

    int themeNeededFor(int t) { return t <= 0 ? 0 : THEME_AT[t - 1]; }

    /** Called after a clear: returns a short Arabic unlock note, or null. */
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

    String encode() { return cleared + "|" + theme + "|" + (sound ? 1 : 0) + "|" + (haptics ? 1 : 0); }

    void decode(String s) {
        if (s == null || s.length() == 0) return;
        try {
            String[] p = s.split("\\|");
            if (p.length >= 4) {
                cleared = Long.parseLong(p[0]);
                theme = Math.max(0, Math.min(THEMES - 1, Integer.parseInt(p[1])));
                sound = "1".equals(p[2]);
                haptics = "1".equals(p[3]);
            }
        } catch (Exception e) { cleared = 0; theme = 0; sound = true; haptics = true; }
        if (theme >= themesUnlocked()) theme = 0;
    }
}
