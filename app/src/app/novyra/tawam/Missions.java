package app.novyra.tawam;

/** The three objectives of every level. Each one is checked from the finished run's real numbers. */
final class Missions {

    static final int SHARDS = 0, TIME = 1, NODEATH = 2;

    private Missions() { }

    /** The level's own clock: the run ends when this runs out. A two-segment level is twice the
     *  climb, so the clock is stretched with it. */
    static float limit(int lvl) {
        int segs = Levels.segs(lvl);
        return Goals.T[lvl] * (segs == 1 ? 1f : (segs == 2 ? 1.9f : 2.8f));
    }

    /** The time to beat. The limit itself cannot be the goal: the run ends when the clock reaches
     *  it, so a goal set there was met by every clear that happened at all. Three quarters of the
     *  clock leaves room to play well and still miss it. */
    static float goal(int lvl) { return limit(lvl) * 0.72f; }

    static String title(int kind) {
        if (kind == SHARDS) return "اجمع القطع الثلاث";
        if (kind == TIME) return "أكمل بسرعة";
        return "بلا موت";
    }

    static String detail(int kind, int lvl) {
        if (kind == SHARDS) return "ثلاث قطع مبعثرة بين المخاطر";
        if (kind == TIME) return "أقل من " + Design.secs(goal(lvl)) + " ثانية";
        return "أكمل المرحلة من أول محاولة";
    }

    static boolean met(int kind, int lvl, int shards, float time, int deaths) {
        if (kind == SHARDS) return shards >= 3;
        if (kind == TIME) return time > 0f && time <= goal(lvl);
        return deaths == 0;
    }
}
