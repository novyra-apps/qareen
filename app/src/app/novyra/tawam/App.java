package app.novyra.tawam;

/** The whole game flow: screens, taps, the running level, missions, challenges and saving.
 *  Pure Java; the Android view only forwards touches and draws what this class exposes. */
final class App {

    static final int SFX_NONE = 0, SFX_TAP = 1, SFX_DIE = 2, SFX_CLEAR = 3, SFX_SHARD = 4, SFX_KEY = 5,
            SFX_STAR = 6, SFX_UNLOCK = 7, SFX_WIN = 8, SFX_NEAR = 9, SFX_START = 10;
    static final int VIB_NONE = 0, VIB_TAP = 1, VIB_DIE = 2, VIB_CLEAR = 3, VIB_STAR = 4, VIB_NEAR = 5;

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
    /** How long the twins keep hopping after a tap on them. */
    static final float TWINS_T = 0.62f;
    float twinsT = 0f;
    /** How long the rewarded pill waits for an ad before it hands out the demo shield. */
    static final float REWARD_WAIT = 2.0f, REWARD_WAIT_READY = 8.0f;
    float rewardWait = 0f;
    int pressed = Hot.NONE;
    String toast;
    float lastX, lastY;
    boolean dragging = false;
    private float downX, downY;
    private boolean moved = false;

    /** A soft white veil over a change of screen or level: it lifts in about a quarter of a
     *  second while the new screen is already live, so the change is smooth but never waits. */
    float veil = 0f;
    /** The ring that spreads from the finger on every tap. */
    float rippleT = 0f, rippleX = 0f, rippleY = 0f;
    /** The one line a new mechanic gets the first time it appears, and nothing else. */
    String tip;
    float tipT = 0f;

    /** The one-tap retry that replaces the old "this level is hard" card. */
    boolean retryShown = false, retrySticky = false;
    float retryT = 0f;
    /** Set when a full-screen ad is due; the shell clears it once it has been shown. */
    boolean adPending = false;
    /** Set when the player asked for the rewarded ad; the shell shows it and clears this. */
    boolean wantReward = false;
    private int clearsForAd = 0;
    private int lastOverlay = Ui.OV_NONE;
    float overlayT = 1f;
    /** The sheet sliding away after it was closed, and how far it has gone. */
    int overlayOut = Ui.OV_NONE;
    float outT = 0f;
    /** How far a menu screen has slid into place: 0 on entry, 1 settled. */
    float screenT = 1f;
    /** The screen that is on its way out, and how long it has been going: a navigation draws the
     *  old screen sliding away under the new one instead of cutting to it. -1 means none. */
    int prevScreen = -1;
    float exitT = 0f;
    /** +1 when going deeper into the game, -1 when coming back: the direction of the move. */
    int inDir = 1;

    // ---------------- lifecycle ----------------

    void layout(int W, int H) {
        sim.layout(W, H);
        lay.retryShown = retryShown;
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
        if (tipT > 0f) tipT = Math.max(0f, tipT - dt);
        if (pressedT > 0f) { pressedT -= dt; if (pressedT <= 0f) pressed = Hot.NONE; }
        if (twinsT > 0f) twinsT = Math.max(0f, twinsT - dt);
        if (rewardWait > 0f) {
            if (AdsCfg.rewardShowing) rewardWait = REWARD_WAIT_READY;   // the ad is in front: keep waiting
            else {
                rewardWait -= dt;
                if (rewardWait <= 0f) {
                    rewardWait = 0f;
                    wantReward = false;
                    rewardContinue();     // the same reward, granted without an ad
                    toast("الإعلان غير متاح — المحاولة المحمية انمنحت");
                }
            }
        }
        if (rippleT > 0f) rippleT = Math.max(0f, rippleT - dt);
        if (veil > 0f) veil = Math.max(0f, veil - dt * 3.6f);
        if (appear > 0f) appear = Math.max(0f, appear - dt * 3.2f);
        if (ui.overlay != lastOverlay) { lastOverlay = ui.overlay; overlayT = 0f; } else overlayT += dt;
        if (overlayOut != Ui.OV_NONE) { outT += dt; if (outT >= 0.14f) overlayOut = Ui.OV_NONE; }
        if (screenT < 1f) screenT = Math.min(1f, screenT + dt / Motion.dur(Motion.IN));
        if (prevScreen >= 0) {
            exitT += dt;
            if (exitT >= Motion.dur(Motion.OUT)) prevScreen = -1;
        }
        if (ui.overlay == Ui.OV_CLEAR) clearAnim = Math.min(1f, clearAnim + dt * 2.2f);
        // the retry pill stays until it is used: a dead level never waits on a hidden button
        if (retryShown) retryT += dt;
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
            // one tap on the retry pill starts the level again, with no card in the way;
            // after four deaths it stays put until it is used
            retryShown = true;
            retryT = 0f;
            if (sim.deaths >= 4) retrySticky = true;
            rebuild();
        } else if (sim.event == Sim.EV_SHARD) {
            sfx = SFX_SHARD;
            vib = VIB_STAR;
        } else if (sim.event == Sim.EV_KEY) {
            sfx = SFX_KEY;
            vib = VIB_STAR;
        } else if (sim.event == Sim.EV_CROWN) {
            float xa = sim.halfW + sim.u * sim.halfW, xb = sim.halfW - sim.u * sim.halfW, y = sim.yOf(sim.v);
            fx.burst(xa, y, Design.GOLD, 14, 0.42f, lay.W);
            fx.burst(xb, y, Design.GOLD, 14, 0.42f, lay.W);
            sfx = SFX_STAR;
            vib = VIB_CLEAR;
        } else if (sim.event == Sim.EV_NEAR) {
            // a clean pass: sparks on both twins and a soft tick
            float xa = sim.halfW + sim.u * sim.halfW, xb = sim.halfW - sim.u * sim.halfW, y = sim.yOf(sim.v);
            fx.burst(xa, y, 0xFFFFFFFF, 5, 0.26f, lay.W);
            fx.burst(xb, y, 0xFFFFFFFF, 5, 0.26f, lay.W);
            fx.burst(xa, y, accentA(), 4, 0.20f, lay.W);
            fx.burst(xb, y, accentB(), 4, 0.20f, lay.W);
            sfx = SFX_NEAR;
            vib = VIB_NEAR;
        } else if (sim.event == Sim.EV_CLEAR) {
            onClear();
        }
        if (before == Sim.DIE && sim.state == Sim.PLAY) appear = 1f;
    }

    /** What the rewarded ad buys: the same restart, plus four seconds where nothing can kill the
     *  pair. It is a head start, not a skip: the level still has to be played. */
    void rewardContinue() {
        retryLevel();
        sim.shieldT = 4f;
        toast = "حماية ٤ ثواني";
        toastT = 1.8f;
        rebuild();
    }

    /** One tap on the retry pill: the level starts again from the bottom, exactly as the automatic
     *  respawn used to do it. The run clock and the death count keep going, so the time mission and
     *  the no-death mission mean what they always meant. */
    void retryLevel() {
        sim.respawn();
        // a retry is a fresh attempt, so the run clock starts again too. Without this the race
        // style killed the player the instant they retried, because its goal reads the clock.
        sim.time = 0f;
        sim.chaseStart = 0f;
        retryShown = false;
        retrySticky = false;
        retryT = 0f;
        appear = 1f;
        fx.reset();
        rebuild();
    }

    private void onClear() {
        runCleared = true;
        clearTime = sim.time;
        clearShards = sim.runShards;
        clearDeaths = sim.deaths;
        clearAnim = 0f;
        if (sim.hasCrown) prog.markCrown(sim.level);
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
        // a full-screen ad every few levels, on the way out of a cleared level, never on a death
        if (AdsCfg.ENABLED) {
            clearsForAd++;
            if (clearsForAd % AdsCfg.EVERY_CLEARS == 0) adPending = true;
        }
        ui.overlay = Ui.OV_CLEAR;
        rebuild();
        persist();
    }

    // ---------------- touch ----------------

    void down(float x, float y) {
        if (ui.screen == Ui.PLAY && ui.overlay == Ui.OV_NONE) {
            downX = x; downY = y;
            moved = false;
            lastX = x; lastY = y;
            dragging = true;
            hint = 0f;
            return;
        }
        tap(x, y);
    }

    void move(float x, float y) {
        if (!dragging || ui.screen != Ui.PLAY || ui.overlay != Ui.OV_NONE) { lastX = x; lastY = y; return; }
        float dx = x - lastX;
        sim.drag(sim.effMirror() ? -dx : dx, y - lastY);
        lastX = x; lastY = y;
        float mx = x - downX, my = y - downY;
        if (mx * mx + my * my > lay.W * lay.W * 0.0004f) moved = true;
    }

    void up() {
        dragging = false;
        // a finger that went down on the retry pill and did not drag is a retry, not a move
        if (!moved && retryShown && ui.screen == Ui.PLAY && ui.overlay == Ui.OV_NONE
                && lay.hit(downX, downY) == Hot.RETRY_NOW) {
            rippleX = downX; rippleY = downY; rippleT = 0.30f;
            retryLevel();
        }
    }

    void tap(float x, float y) {
        int id = lay.hit(x, y);
        if (id == Hot.NONE) {
            // a tap that misses every button, with a sheet open, lands on the scrim behind it: the
            // sheet closes, the way a bottom sheet is expected to. The result cards keep their own
            // buttons, so a tap beside them changes nothing.
            if (ui.overlay == Ui.OV_INFO || ui.overlay == Ui.OV_PAUSE || ui.overlay == Ui.OV_RESET) {
                closeOverlay();
            }
            return;
        }
        rippleX = x; rippleY = y; rippleT = 0.30f;
        press(id);
        act(id);
        rebuild();
    }

    /** Relayout, telling the layout whether the retry pill is on screen. */
    void rebuild() {
        lay.retryShown = retryShown;
        lay.failCard = ui.overlay == Ui.OV_CLEAR && challengeMode && ch != null && !challengeWon;
        lay.build(ui, lay.W, lay.H);
    }

    /** How far a sheet has slid into place: 0 just opened, 1 settled, a little past it at the end. */
    /** A card settles in 0.18 s on a plain ease-out: fast off the mark, no overshoot, so the
     *  player reads it as the panel arriving rather than as the screen jumping. */
    float sheetIn() {
        return Motion.out(Motion.progress(overlayT, Motion.IN));
    }

    /** How far a closed sheet has slid away: 0 as it starts, 1 when it is gone. */
    /** And it leaves in 0.14 s on an ease-in, so the dismissal is quicker than the arrival. */
    float sheetOut() {
        return Motion.in(Motion.progress(outT, Motion.OUT));
    }

    /** How far the content inside an open sheet has come in: it starts a beat after the sheet
     *  itself, so the panel arrives first and what is on it follows. */
    float sheetContentIn() {
        float t = overlayT - Motion.CONTENT_DELAY;
        return Motion.out(Motion.progress(t < 0f ? 0f : t, Motion.CONTENT));
    }

    /** How far a menu screen has slid into place. */
    float screenIn() {
        return Motion.out(Motion.progress(screenT, Motion.IN));
    }

    /** How far the screen that is leaving has gone: 0 as it starts, 1 when it is gone. */
    float screenOut() {
        return Motion.in(Motion.progress(exitT, Motion.OUT));
    }

    /** Close the open sheet with its slide-away animation instead of a hard cut. */
    void closeOverlay() {
        if (ui.overlay == Ui.OV_NONE) return;
        overlayOut = ui.overlay;
        outT = 0f;
        ui.overlay = Ui.OV_NONE;
    }

    /** Which world's music should be playing: the level in play, the world on show otherwise. */
    int musicWorld() {
        int w = ui.screen == Ui.PLAY ? sim.level / Levels.PER_WORLD : ui.world;
        return Math.max(0, Math.min(Levels.WORLD_NAMES.length - 1, w));
    }

    private void go(int screen) { go(screen, 1); }

    /** A change of screen: the old one leaves the way the new one came in from, so going in and
     *  coming back are mirror images of each other. No white veil here any more: a menu change is a
     *  move, not a flash. */
    private void go(int screen, int dir) {
        if (ui.screen == screen) return;
        prevScreen = ui.screen;
        exitT = 0f;
        inDir = dir;
        ui.screen = screen;
        overlayOut = Ui.OV_NONE;
        screenT = 0f;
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
            else if (id == Hot.TILE_MAP) { go(Ui.MAP); ui.world = prog.nextLevel() / Levels.PER_WORLD; }
            else if (id == Hot.TILE_CHAL) { go(Ui.CHAL); }
            else if (id == Hot.TILE_SET) { go(Ui.SET); }
            else if (id == Hot.TILE_HELP) { go(Ui.HELP); }
            else if (id == Hot.DAILY) { go(Ui.CHAL); }
            else if (id == Hot.TWINS) { twinsT = TWINS_T; }
            else if (id >= Hot.MODE0 && id <= Hot.MODE0 + 2) {
                // the three play styles: the tap switches the mode, saves it, and the next level
                // starts in it (startLevel copies prog.mode into the sim)
                int m = id - Hot.MODE0;
                if (prog.mode != m) { prog.mode = m; sfx = SFX_UNLOCK; toast(Modes.name(m) + "، " + Modes.note(m)); }
                persist();
                rebuild();
            }
            return;
        }
        if (id == Hot.BACK) {
            if (ui.screen == Ui.PLAY) { ui.overlay = Ui.OV_PAUSE; return; }
            go(Ui.HOME, -1);
            return;
        }
        if (ui.screen == Ui.MAP) {
            if (id >= Hot.WORLD0 && id < Hot.WORLD0 + Levels.WORLD_NAMES.length) {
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
            if (id == Hot.SKIN_BTN) { go(Ui.SKIN); return; }
            if (id == Hot.RESET) { ui.overlay = Ui.OV_RESET; return; }
            if (id == Hot.ABOUT) { go(Ui.HELP); return; }
            return;
        }
        if (ui.screen == Ui.SKIN) {
            if (id >= Hot.SKIN0 && id < Hot.SKIN0 + Design.SKIN_NAME.length) {
                int i = id - Hot.SKIN0;
                if (!prog.skinUnlocked(i)) { toast("بدها " + prog.skinNeedText(i)); return; }
                prog.skin = i;
                persist();
                sfx = SFX_UNLOCK;
                return;
            }
            return;
        }
        if (ui.screen == Ui.HELP) {
            if (id == Hot.START || id == Hot.BACK) { go(Ui.HOME, -1); return; }
            return;
        }
        if (ui.screen == Ui.PLAY) {
            if (id == Hot.PAUSE) { ui.overlay = Ui.OV_PAUSE; return; }
            if (id == Hot.RETRY_NOW) { retryLevel(); return; }
            if (id == Hot.REWARD_NOW) {
                // the tap always ends somewhere: an ad if one is loaded, a labelled demo shield
                // if not. A button that quietly does nothing is the one thing this may never be.
                wantReward = true;
                rewardWait = AdsCfg.rewardReady ? REWARD_WAIT_READY : REWARD_WAIT;
                toast(AdsCfg.rewardReady ? "جاري تحضير الإعلان…" : "الإعلان غير متاح — حماية تجريبية");
                return;
            }
            return;
        }
    }

    /** Only for the off-device checks: a tap at a point, with no drag. */
    void tapAtTest(float x, float y) { tap(x, y); }

    private void overlayAction(int id) {
        if (ui.overlay == Ui.OV_INFO) {
            if (id == Hot.START) { challengeMode = false; ch = null; startLevel(ui.level); return; }
            if (id == Hot.CLOSE) { closeOverlay(); return; }
            return;
        }
        if (ui.overlay == Ui.OV_PAUSE) {
            if (id == Hot.RESUME) { closeOverlay(); return; }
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
                overlayOut = Ui.OV_NONE;
                go(Ui.HOME, -1);
                toast("انصفّر التقدم");
                return;
            }
            if (id == Hot.RESET_NO) { closeOverlay(); return; }
            return;
        }
    }

    private void toMap() {
        go(Ui.MAP, -1);
        ui.world = sim.level / Levels.PER_WORLD;
        ui.overlay = Ui.OV_NONE;
        overlayOut = Ui.OV_NONE;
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
        if (ui.screen == Ui.PLAY) go(Ui.MAP, -1);
        ui.overlay = Ui.OV_INFO;
        rebuild();
    }

    void startLevel(int lvl) {
        if (lvl < 0) lvl = 0;
        if (lvl >= Levels.ALL.length) lvl = Levels.ALL.length - 1;
        ui.level = lvl;
        ui.world = lvl / Levels.PER_WORLD;
        go(Ui.PLAY);
        ui.overlay = Ui.OV_NONE;
        overlayOut = Ui.OV_NONE;
        sim.setLevel(lvl);
        sim.mode = prog.mode;
        Challenge.apply(sim, challengeMode ? ch : null);
        runCleared = false;
        newBest = false;
        challengeWon = false;
        clearAnim = 0f;
        appear = 1f;
        // a level change gets a light lift from the background, never a white flash, and nothing at
        // all when the system asks for less motion
        veil = Motion.reduced ? 0f : 0.35f;
        retryShown = false;
        retrySticky = false;
        retryT = 0f;
        sfx = SFX_START;
        fx.reset();
        hint = (lvl < 3 && prog.opened < 6) ? 1f : 0f;
        // a new mechanic gets one line, the first time it ever appears, and no other tutorial
        int m = sim.mech;
        int hz = Levels.newHazardFor(lvl, prog);
        if (m != Mechanic.NONE && !prog.mechSeen(m)) {
            prog.markMech(m);
            tip = Mechanic.line(m);
            tipT = 4.4f;
        } else if (hz > 0) {
            prog.markObs(hz);
            tip = Mechanic.obsLine(hz);
            tipT = 4.4f;
        } else {
            tip = null;
            tipT = 0f;
        }
        prog.opened++;
        prog.lastLevel = lvl;
        persist();
        rebuild();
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
