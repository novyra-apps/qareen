package app.novyra.tawam;

/** The whole game flow: screens, taps, the running level, missions, challenges and saving.
 *  Pure Java; the Android view only forwards touches and draws what this class exposes. */
final class App {

    static final int SFX_NONE = 0, SFX_TAP = 1, SFX_DIE = 2, SFX_CLEAR = 3, SFX_SHARD = 4, SFX_KEY = 5,
            SFX_STAR = 6, SFX_UNLOCK = 7, SFX_WIN = 8;
    static final int VIB_NONE = 0, VIB_TAP = 1, VIB_DIE = 2, VIB_CLEAR = 3, VIB_STAR = 4;

    interface Store { void save(String s); }

    final Sim sim = new Sim();
    final Progress prog = new Progress();
    final Ui ui = new Ui();
    final Lay lay = new Lay();
    final Fx fx = new Fx();

    Store store;
    int sfx = SFX_NONE, vib = VIB_NONE;

    /** True while the host draws a cached background layer underneath the frame. */
    boolean bgCached = false;

    boolean challengeMode = false;
    Challenge.C ch;
    Challenge.C[] dailyCache;
    long dailyDay = -1;

    boolean runCleared = false, newBest = false, challengeWon = false;
    float clearTime = 0f;
    int clearShards = 0, clearDeaths = 0;
    final boolean[] missionNow = new boolean[3];
    final boolean[] missionBefore = new boolean[3];

    float clock = 0f, appear = 1f, hint = 1f, clearAnim = 0f, toastT = 0f, pressedT = 0f;
    int pressed = Hot.NONE;
    String toast;
    boolean stuckShown = false;
    float lastX, lastY;
    boolean dragging = false;

    // ---------------- lifecycle ----------------

    void layout(int W, int H) {
        sim.layout(W, H);
        lay.build(ui, W, H);
    }

    void load(String saved) {
        prog.load(saved);
        ui.screen = Ui.HOME;
        ui.overlay = Ui.OV_NONE;
        ui.world = prog.nextLevel() / Levels.PER_WORLD;
    }

    String save() { return prog.save(); }

    private void persist() { if (store != null) store.save(prog.save()); }

    // ---------------- per-frame ----------------

    void update(float dt) {
        clock += dt;
        if (toastT > 0f) toastT = Math.max(0f, toastT - dt);
        if (pressedT > 0f) { pressedT -= dt; if (pressedT <= 0f) pressed = Hot.NONE; }
        if (appear > 0f) appear = Math.max(0f, appear - dt * 3.2f);
        if (ui.overlay == Ui.OV_CLEAR) clearAnim = Math.min(1f, clearAnim + dt * 2.2f);
        if (ui.screen != Ui.PLAY || ui.overlay != Ui.OV_NONE) { hint = Math.max(0f, hint - dt * 0.8f); return; }

        int before = sim.state;
        sim.step(dt);
        fx.update(dt);
        if (sim.state == Sim.PLAY) fx.push(sim.u, sim.v);
        if (sim.event == Sim.EV_DIE) {
            fx.burst(sim.halfW + sim.u * sim.halfW, sim.yOf(sim.v), accentA(), 16, 0.5f, lay.W);
            fx.burst(sim.halfW - sim.u * sim.halfW, sim.yOf(sim.v), accentB(), 16, 0.5f, lay.W);
            sfx = SFX_DIE;
            vib = VIB_DIE;
            appear = 1f;
            if (!stuckShown && sim.deaths >= 4 && !challengeMode) {
                stuckShown = true;
                ui.overlay = Ui.OV_STUCK;
                lay.build(ui, lay.W, lay.H);
            }
        } else if (sim.event == Sim.EV_SHARD) {
            sfx = SFX_SHARD;
            vib = VIB_STAR;
        } else if (sim.event == Sim.EV_KEY) {
            sfx = SFX_KEY;
            vib = VIB_STAR;
        } else if (sim.event == Sim.EV_CLEAR) {
            onClear();
        }
        if (before == Sim.DIE && sim.state == Sim.PLAY) appear = 1f;
    }

    private void onClear() {
        runCleared = true;
        clearTime = sim.time;
        clearShards = sim.runShards;
        clearDeaths = sim.deaths;
        clearAnim = 0f;
        if (challengeMode && ch != null) {
            challengeWon = Challenge.done(ch, clearShards, clearTime, clearDeaths);
            if (challengeWon) {
                prog.challengeDoneAdd(ch.key, (int) Challenge.today());
                sfx = SFX_WIN;
                vib = VIB_CLEAR;
            } else {
                sfx = SFX_CLEAR;
                vib = VIB_CLEAR;
            }
        } else {
            for (int k = 0; k < 3; k++) {
                missionBefore[k] = prog.has(sim.level, k);
                missionNow[k] = Missions.met(k, sim.level, clearShards, clearTime, clearDeaths);
            }
            newBest = prog.finish(sim.level, clearTime, clearShards, clearDeaths, false);
            int gained = 0;
            for (int k = 0; k < 3; k++) if (missionNow[k] && !missionBefore[k]) gained++;
            sfx = gained > 0 ? SFX_STAR : SFX_CLEAR;
            vib = VIB_CLEAR;
        }
        ui.overlay = Ui.OV_CLEAR;
        lay.build(ui, lay.W, lay.H);
        persist();
    }

    // ---------------- touch ----------------

    void down(float x, float y) {
        if (ui.screen == Ui.PLAY && ui.overlay == Ui.OV_NONE) {
            lastX = x; lastY = y;
            dragging = true;
            sim.nudgeRetry();
            hint = 0f;
            return;
        }
        tap(x, y);
    }

    void move(float x, float y) {
        if (!dragging || ui.screen != Ui.PLAY || ui.overlay != Ui.OV_NONE) { lastX = x; lastY = y; return; }
        float dx = x - lastX;
        sim.drag(sim.mirror ? -dx : dx, y - lastY);
        lastX = x; lastY = y;
    }

    void up() { dragging = false; }

    void tap(float x, float y) {
        int id = lay.hit(x, y);
        if (id == Hot.NONE) return;
        press(id);
        act(id);
        lay.build(ui, lay.W, lay.H);
    }

    private void press(int id) {
        pressed = id;
        pressedT = 0.13f;
        sfx = SFX_TAP;
        vib = VIB_TAP;
    }

    private void toast(String s) { toast = s; toastT = 1.9f; }

    // ---------------- actions ----------------

    private void act(int id) {
        if (ui.overlay != Ui.OV_NONE) { overlayAction(id); return; }
        if (ui.screen == Ui.HOME) {
            if (id == Hot.HERO) openInfo(prog.nextLevel());
            else if (id == Hot.TILE_MAP) { ui.screen = Ui.MAP; ui.world = prog.nextLevel() / Levels.PER_WORLD; }
            else if (id == Hot.TILE_CHAL) { ui.screen = Ui.CHAL; }
            else if (id == Hot.TILE_SET) { ui.screen = Ui.SET; }
            else if (id == Hot.TILE_HELP) { ui.screen = Ui.HELP; }
            else if (id == Hot.DAILY) { ui.screen = Ui.CHAL; }
            return;
        }
        if (id == Hot.BACK) {
            if (ui.screen == Ui.PLAY) { ui.overlay = Ui.OV_PAUSE; return; }
            ui.screen = Ui.HOME;
            return;
        }
        if (ui.screen == Ui.MAP) {
            if (id >= Hot.WORLD0 && id < Hot.WORLD0 + 5) {
                int w = id - Hot.WORLD0;
                if (!prog.worldUnlocked(w)) { toast("أكمل العالم السابق أول"); return; }
                ui.world = w;
                return;
            }
            if (id >= Hot.NODE0 && id < Hot.NODE0 + 10) {
                int lvl = ui.world * Levels.PER_WORLD + (id - Hot.NODE0);
                if (!prog.isUnlocked(lvl)) { toast("أكمل المرحلة السابقة أول"); return; }
                openInfo(lvl);
                return;
            }
            return;
        }
        if (ui.screen == Ui.CHAL) {
            if (id >= Hot.CHAL0 && id < Hot.CHAL0 + 4) {
                Challenge.C[] d = daily();
                Challenge.C c = (id == Hot.CHAL0 + 3) ? weekly() : d[id - Hot.CHAL0];
                if (prog.challengeDone(c.key)) { toast("خلصت هالتحدي"); return; }
                ch = c;
                challengeMode = true;
                ui.chal = id - Hot.CHAL0;
                ui.chalWeekly = id == Hot.CHAL0 + 3;
                startLevel(c.level);
                return;
            }
            return;
        }
        if (ui.screen == Ui.SET) {
            if (id == Hot.SOUND) { prog.sound = !prog.sound; persist(); return; }
            if (id == Hot.HAPTICS) { prog.haptics = !prog.haptics; persist(); if (prog.haptics) vib = VIB_TAP; return; }
            if (id >= Hot.THEME0 && id < Hot.THEME0 + Design.TH.length) {
                int i = id - Hot.THEME0;
                if (!prog.themeUnlocked(i)) { toast("تحتاج " + Design.ar(prog.themeStarsNeeded(i)) + " نجمة"); return; }
                prog.theme = i;
                persist();
                return;
            }
            if (id == Hot.RESET) { ui.overlay = Ui.OV_RESET; return; }
            if (id == Hot.ABOUT) { ui.screen = Ui.HELP; return; }
            return;
        }
        if (ui.screen == Ui.HELP) {
            if (id == Hot.START || id == Hot.BACK) { ui.screen = Ui.HOME; return; }
            return;
        }
        if (ui.screen == Ui.PLAY) {
            if (id == Hot.PAUSE) { ui.overlay = Ui.OV_PAUSE; return; }
            return;
        }
    }

    private void overlayAction(int id) {
        if (ui.overlay == Ui.OV_INFO) {
            if (id == Hot.START) { challengeMode = false; ch = null; startLevel(ui.level); return; }
            if (id == Hot.CLOSE) { ui.overlay = Ui.OV_NONE; return; }
            return;
        }
        if (ui.overlay == Ui.OV_PAUSE) {
            if (id == Hot.RESUME) { ui.overlay = Ui.OV_NONE; return; }
            if (id == Hot.RESTART) { startLevel(sim.level); return; }
            if (id == Hot.MAP_BTN) { toMap(); return; }
            return;
        }
        if (ui.overlay == Ui.OV_CLEAR) {
            if (id == Hot.RETRY) { startLevel(sim.level); return; }
            if (id == Hot.MAP_BTN) { toMap(); return; }
            if (id == Hot.NEXT) { next(); return; }
            return;
        }
        if (ui.overlay == Ui.OV_WORLD) {
            if (id == Hot.NEXT) { next(); return; }
            if (id == Hot.MAP_BTN) { toMap(); return; }
            return;
        }
        if (ui.overlay == Ui.OV_END) {
            if (id == Hot.MAP_BTN) { toMap(); return; }
            return;
        }
        if (ui.overlay == Ui.OV_RESET) {
            if (id == Hot.RESET_YES) {
                prog.cleared = 0;
                for (int i = 0; i < prog.mission.length; i++) prog.mission[i] = 0;
                for (int i = 0; i < prog.best.length; i++) { prog.best[i] = 0f; prog.shards[i] = 0; }
                prog.challenges.clear();
                prog.challengeStreak = 0;
                prog.lastLevel = 0;
                prog.opened = 0;
                persist();
                ui.overlay = Ui.OV_NONE;
                ui.screen = Ui.HOME;
                toast("انصفّر التقدم");
                return;
            }
            if (id == Hot.RESET_NO) { ui.overlay = Ui.OV_NONE; return; }
            return;
        }
        if (ui.overlay == Ui.OV_STUCK) {
            if (id == Hot.RETRY) { stuckShown = false; startLevel(sim.level); return; }
            if (id == Hot.MAP_BTN) { toMap(); return; }
            return;
        }
    }

    private void toMap() {
        ui.screen = Ui.MAP;
        ui.world = sim.level / Levels.PER_WORLD;
        ui.overlay = Ui.OV_NONE;
        challengeMode = false;
        ch = null;
    }

    private void next() {
        int lvl = sim.level;
        if (challengeMode) { toMap(); return; }
        if (ui.overlay == Ui.OV_WORLD) { startLevel(lvl + 1); return; }
        if (lvl + 1 >= Levels.ALL.length) { ui.overlay = Ui.OV_END; return; }
        if ((lvl + 1) % Levels.PER_WORLD == 0) { ui.overlay = Ui.OV_WORLD; return; }
        startLevel(lvl + 1);
    }

    void openInfo(int lvl) {
        ui.level = lvl;
        ui.world = lvl / Levels.PER_WORLD;
        ui.screen = ui.screen == Ui.PLAY ? Ui.MAP : ui.screen;
        ui.overlay = Ui.OV_INFO;
        lay.build(ui, lay.W, lay.H);
    }

    void startLevel(int lvl) {
        if (lvl < 0) lvl = 0;
        if (lvl >= Levels.ALL.length) lvl = Levels.ALL.length - 1;
        ui.level = lvl;
        ui.world = lvl / Levels.PER_WORLD;
        ui.screen = Ui.PLAY;
        ui.overlay = Ui.OV_NONE;
        sim.setLevel(lvl);
        Challenge.apply(sim, challengeMode ? ch : null);
        runCleared = false;
        newBest = false;
        challengeWon = false;
        clearAnim = 0f;
        appear = 1f;
        fx.reset();
        stuckShown = false;
        hint = (lvl < 3 && prog.opened < 6) ? 1f : 0f;
        prog.opened++;
        prog.lastLevel = lvl;
        persist();
        lay.build(ui, lay.W, lay.H);
    }

    // ---------------- challenges ----------------

    Challenge.C[] daily() {
        long d = Challenge.today();
        if (dailyCache == null || dailyDay != d) {
            dailyCache = Challenge.daily(prog, d);
            dailyDay = d;
        }
        return dailyCache;
    }

    Challenge.C weekly() { return Challenge.weekly(prog, Challenge.weekOf(Challenge.today())); }

    // ---------------- view helpers ----------------

    int accentA() { return Design.TH[Math.max(0, Math.min(Design.TH.length - 1, prog.theme))][0]; }

    int accentB() { return Design.TH[Math.max(0, Math.min(Design.TH.length - 1, prog.theme))][1]; }

    float progressOfWorld() {
        int n = prog.worldCleared(ui.world);
        return n / (float) Levels.PER_WORLD;
    }
}
