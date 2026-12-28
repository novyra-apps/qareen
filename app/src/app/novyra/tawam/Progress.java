package app.novyra.tawam;

import java.util.HashSet;

/** Everything the player keeps: cleared levels, missions, best times, shards, themes, challenge runs.
 *  Pure Java with an explicit text form so save/resume can be tested off-device. */
final class Progress {

    static final int M_SHARDS = 0, M_TIME = 1, M_NODEATH = 2;

    long cleared;                      // bit i = level i finished at least once (50 levels needs a long)
    final int[] mission = new int[Levels.ALL.length];   // 3 bits per level
    final float[] best = new float[Levels.ALL.length];
    final int[] shards = new int[Levels.ALL.length];
    int theme = 0;
    boolean sound = true, haptics = true;
    final HashSet<String> challenges = new HashSet<String>();
    int challengeStreak = 0, lastChallengeDay = -1;
    int lastLevel = 0;                 // where "continue" points, for resume after a restart
    int opened = 0;                    // levels ever opened (for the how-to card)
    long crowns = 0;                   // bit i = level i's optional hard path was taken
    int skin = 0;                      // which shape the twins wear
    int mechSeen = 0;                  // bit m = mechanic m has been introduced already
    int obsSeen = 0;                   // bit k = hazard kind k has been explained already
    int mode = Modes.NORMAL;           // the play style the player picked
    int ctl = Ctl.STICK;               // how the thumb steers: a relative drag or a stick
    int sens = 1;                      // the stick's reach: 0 calm, 1 medium, 2 sharp

    boolean isCleared(int lvl) { return (cleared & (1L << lvl)) != 0; }

    void markCleared(int lvl) { cleared |= (1L << lvl); }

    boolean isUnlocked(int lvl) { return lvl == 0 || isCleared(lvl - 1); }

    boolean has(int lvl, int kind) { return (mission[lvl] & (1 << kind)) != 0; }

    void set(int lvl, int kind) { mission[lvl] |= (1 << kind); }

    int starsOf(int lvl) {
        int n = 0;
        for (int k = 0; k < 3; k++) if (has(lvl, k)) n++;
        return n;
    }

    int stars() {
        int n = 0;
        for (int i = 0; i < Levels.ALL.length; i++) n += starsOf(i);
        return n;
    }

    int clearedCount() {
        int n = 0;
        for (int i = 0; i < Levels.ALL.length; i++) if (isCleared(i)) n++;
        return n;
    }

    int starsInWorld(int w) {
        int n = 0;
        for (int i = w * Levels.PER_WORLD; i < (w + 1) * Levels.PER_WORLD; i++) n += starsOf(i);
        return n;
    }

    boolean worldUnlocked(int w) { return w == 0 || isCleared(w * Levels.PER_WORLD - 1); }

    int worldCleared(int w) {
        int n = 0;
        for (int i = w * Levels.PER_WORLD; i < (w + 1) * Levels.PER_WORLD; i++) if (isCleared(i)) n++;
        return n;
    }

    boolean allCleared() { return clearedCount() == Levels.ALL.length; }

    boolean themeUnlocked(int i) { return stars() >= Design.TH_NEED[i]; }

    boolean obsSeen(int kind) { return kind > 0 && kind < 31 && (obsSeen & (1 << kind)) != 0; }

    void markObs(int kind) { if (kind > 0 && kind < 31) obsSeen |= (1 << kind); }

    boolean hasCrown(int lvl) { return (crowns & (1L << lvl)) != 0; }

    void markCrown(int lvl) { crowns |= (1L << lvl); }

    int crownCount() {
        int n = 0;
        for (int i = 0; i < Levels.ALL.length; i++) if (hasCrown(i)) n++;
        return n;
    }

    boolean mechSeen(int m) { return m > 0 && (mechSeen & (1 << m)) != 0; }

    void markMech(int m) { if (m > 0) mechSeen |= (1 << m); }

    /** A skin is bought with stars, except the crown set, which only the hard paths open. */
    boolean skinUnlocked(int i) {
        if (i == Design.SKIN_CROWN) return crownCount() >= Design.SKIN_CROWNS;
        return stars() >= Design.SKIN_NEED[i];
    }

    String skinNeedText(int i) {
        if (i == Design.SKIN_CROWN) return Design.ar(Design.SKIN_CROWNS) + " تاج";
        return Design.ar(Design.SKIN_NEED[i]) + " نجمة";
    }

    /** The streak as it stands today: a missed day breaks it before the next run does. */
    int liveStreak() {
        if (lastChallengeDay < 0) return 0;
        long today = Challenge.today();
        return lastChallengeDay >= today - 1 ? challengeStreak : 0;
    }

    boolean streakToday() { return lastChallengeDay == Challenge.today(); }

    int themeStarsNeeded(int i) { return Design.TH_NEED[i]; }

    int nextLevel() {
        for (int i = 0; i < Levels.ALL.length; i++) if (!isCleared(i)) return i;
        return Levels.ALL.length - 1;
    }

    boolean challengeDone(String key) { return challenges.contains(key); }

    void challengeDoneAdd(String key, int day) {
        if (challenges.add(key)) {
            if (lastChallengeDay == day - 1 || lastChallengeDay == day) {
                if (lastChallengeDay == day - 1) challengeStreak++;
            } else {
                challengeStreak = 1;
            }
            if (lastChallengeDay < day) lastChallengeDay = day;
        }
    }

    /** Record a finished run; returns true when the run set a new best time. */
    boolean finish(int lvl, float time, int shardCount, int deaths, boolean challenge) {
        boolean newBest = false;
        if (!challenge) {
            if (!isCleared(lvl)) markCleared(lvl);
            if (shardCount >= 3) set(lvl, M_SHARDS);
            if (deaths == 0) set(lvl, M_NODEATH);
            if (time <= Missions.goal(lvl)) set(lvl, M_TIME);
            if (shardCount > shards[lvl]) shards[lvl] = shardCount;
            if (best[lvl] <= 0f || time < best[lvl]) { best[lvl] = time; newBest = true; }
            if (lvl == lastLevel) lastLevel = Math.min(Levels.ALL.length - 1, lvl + 1);
        }
        return newBest;
    }

    // ---- save format: one line, versioned, all fields optional on load ----
    String save() {
        StringBuilder b = new StringBuilder();
        b.append("v2;c=").append(cleared);
        b.append(";m=");
        for (int i = 0; i < mission.length; i++) { if (i > 0) b.append(','); b.append(mission[i]); }
        b.append(";t=");
        for (int i = 0; i < best.length; i++) { if (i > 0) b.append(','); b.append(Math.round(best[i] * 100f)); }
        b.append(";s=");
        for (int i = 0; i < shards.length; i++) { if (i > 0) b.append(','); b.append(shards[i]); }
        b.append(";th=").append(theme).append(";so=").append(sound ? 1 : 0).append(";ha=").append(haptics ? 1 : 0);
        b.append(";lp=").append(lastLevel).append(";op=").append(opened);
        b.append(";cs=").append(challengeStreak).append(";cd=").append(lastChallengeDay);
        b.append(";cr=").append(crowns).append(";sk=").append(skin).append(";ms=").append(mechSeen);
        b.append(";ob=").append(obsSeen).append(";md=").append(mode);
        b.append(";ct=").append(ctl).append(";sn=").append(sens);
        b.append(";ch=");
        boolean first = true;
        for (String k : challenges) { if (!first) b.append(','); b.append(k); first = false; }
        return b.toString();
    }

    void load(String s) {
        if (s == null || s.length() == 0) return;
        String[] parts = s.split(";");
        for (String p : parts) {
            int eq = p.indexOf('=');
            if (eq <= 0) continue;
            String k = p.substring(0, eq), v = p.substring(eq + 1);
            try {
                if (k.equals("c")) cleared = Long.parseLong(v);
                else if (k.equals("th")) theme = Integer.parseInt(v);
                else if (k.equals("so")) sound = "1".equals(v);
                else if (k.equals("ha")) haptics = "1".equals(v);
                else if (k.equals("lp")) lastLevel = Integer.parseInt(v);
                else if (k.equals("op")) opened = Integer.parseInt(v);
                else if (k.equals("cs")) challengeStreak = Integer.parseInt(v);
                else if (k.equals("cd")) lastChallengeDay = Integer.parseInt(v);
                else if (k.equals("cr")) crowns = Long.parseLong(v);
                else if (k.equals("sk")) skin = Integer.parseInt(v);
                else if (k.equals("ms")) mechSeen = Integer.parseInt(v);
                else if (k.equals("ob")) obsSeen = Integer.parseInt(v);
                else if (k.equals("md")) mode = Integer.parseInt(v);
                else if (k.equals("ct")) ctl = Ctl.clamp(Integer.parseInt(v));
                else if (k.equals("sn")) sens = Sim.clampSens(Integer.parseInt(v));
                else if (k.equals("m")) {
                    String[] a = v.split(",");
                    for (int i = 0; i < a.length && i < mission.length; i++) mission[i] = Integer.parseInt(a[i]);
                } else if (k.equals("t")) {
                    String[] a = v.split(",");
                    for (int i = 0; i < a.length && i < best.length; i++) best[i] = Integer.parseInt(a[i]) / 100f;
                } else if (k.equals("s")) {
                    String[] a = v.split(",");
                    for (int i = 0; i < a.length && i < shards.length; i++) shards[i] = Integer.parseInt(a[i]);
                } else if (k.equals("ch") && v.length() > 0) {
                    String[] a = v.split(",");
                    for (int i = 0; i < a.length; i++) if (a[i].length() > 0) challenges.add(a[i]);
                }
            } catch (NumberFormatException e) {
                // a corrupt field is skipped, the rest still loads
            }
        }
        if (theme < 0 || theme >= Design.TH.length) theme = 0;
        if (lastLevel < 0 || lastLevel >= Levels.ALL.length) lastLevel = 0;
        if (skin < 0 || skin >= Design.SKIN_NAME.length) skin = 0;
        ctl = Ctl.clamp(ctl);
        sens = Sim.clampSens(sens);
    }
}
