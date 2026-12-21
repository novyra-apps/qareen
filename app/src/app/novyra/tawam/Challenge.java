package app.novyra.tawam;

/** Daily and weekly challenges: existing levels replayed with one twist, picked deterministically by date
 *  so the set is reproducible and testable. */
final class Challenge {

    static final int TW_NORMAL = 0, TW_FAST = 1, TW_MIRROR = 2, TW_RUSH = 3, TW_CALM = 4;
    static final int GO_CLEAR = 0, GO_TIME = 1, GO_SHARDS = 2;

    static final String[] TW_NAME = {"عادي", "مخاطر سريعة", "تحكم معكوس", "أرضية مسرعة", "بلا مطاردة"};
    static final String[] TW_NOTE = {
        "نفس المرحلة بدون تعديل",
        "القضبان تتحرك أسرع بـ٤٠٪",
        "السحب معكوس: يمين تصير شمال",
        "الأرضية الصاعدة أسرع بـ٥٠٪",
        "الأرضية الصاعدة واقفة"
    };

    static final class C {
        int level, twist, goal;
        float t;                 // time target for GO_TIME
        String key;              // stable id for saving completion
        String title, note;
    }

    private Challenge() { }

    static long today() { return System.currentTimeMillis() / 86400000L; }

    static int weekOf(long day) { return (int) ((day + 4) / 7); }

    private static int rnd(int seed) {
        int x = seed * 1664525 + 1013904223;
        x ^= (x >>> 15);
        x *= 1103515245;
        x ^= (x >>> 13);
        return x & 0x7FFFFFFF;
    }

    private static int top(Progress p) {
        int n = 0;
        for (int i = 0; i < Levels.ALL.length; i++) if (p.isUnlocked(i)) n = i;
        return Math.max(9, n);
    }

    static C[] daily(Progress p, long day) {
        int max = top(p);
        C[] out = new C[3];
        for (int i = 0; i < 3; i++) {
            int h = rnd((int) (day % 100000L) * 31 + i * 977 + 7);
            C c = new C();
            c.level = h % (max + 1);
            c.twist = (i == 0) ? TW_NORMAL : 1 + (h / 7) % 4;
            int g = (h / 13) % 3;
            if (c.twist == TW_NORMAL && g == GO_SHARDS) g = GO_CLEAR;
            c.goal = g;
            Levels.Lv lv = Levels.ALL[c.level];
            if (g == GO_TIME) c.t = Math.max(6f, Math.round(lv.par * 3.2f * 2f) / 2f);
            c.key = "d" + day + "i" + i;
            c.title = "تحدي اليوم " + Design.ar(i + 1);
            c.note = TW_NAME[c.twist];
            out[i] = c;
        }
        return out;
    }

    static C weekly(Progress p, int week) {
        int max = top(p);
        int h = rnd(week * 7919 + 13);
        C c = new C();
        c.level = (h / 3) % (max + 1);
        c.twist = (h % 2 == 0) ? TW_FAST : TW_RUSH;
        c.goal = (h % 5 == 0) ? GO_SHARDS : GO_TIME;
        Levels.Lv lv = Levels.ALL[c.level];
        if (c.goal == GO_TIME) c.t = Math.max(8f, Math.round(lv.par * 4.0f * 2f) / 2f);
        c.key = "w" + week;
        c.title = "تحدي الأسبوع";
        c.note = TW_NAME[c.twist];
        return c;
    }

    static void apply(Sim s, C c) {
        s.hazardScale = 1f;
        s.chaseScale = 1f;
        s.mirror = false;
        s.shardsOff = false;
        if (c == null) return;
        if (c.twist == TW_FAST) s.hazardScale = 1.4f;
        else if (c.twist == TW_MIRROR) s.mirror = true;
        else if (c.twist == TW_RUSH) s.chaseScale = 1.5f;
        else if (c.twist == TW_CALM) s.chaseScale = 0f;
    }

    static boolean done(C c, int shards, float time, int deaths) {
        if (c.goal == GO_CLEAR) return true;
        if (c.goal == GO_SHARDS) return shards >= 2;
        return time > 0f && time <= c.t;
    }

    static String goalText(C c) {
        if (c.goal == GO_CLEAR) return "أكمل المرحلة";
        if (c.goal == GO_SHARDS) return "اجمع قطعتين على الأقل";
        return "أكملها بأقل من " + Design.secs(c.t) + " ث";
    }
}
