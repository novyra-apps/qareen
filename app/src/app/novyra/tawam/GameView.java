package app.novyra.tawam;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RadialGradient;
import android.graphics.RectF;
import android.graphics.Shader;
import android.os.Build;
import android.os.VibrationEffect;
import android.os.Vibrator;
import android.view.MotionEvent;
import android.view.SurfaceHolder;
import android.view.SurfaceView;

public class GameView extends SurfaceView implements SurfaceHolder.Callback, Runnable {

    static final int SCR_MENU = 0, SCR_LEVELS = 1, SCR_SETTINGS = 2, SCR_PLAY = 3;
    static final int OV_NONE = 0, OV_PAUSE = 1, OV_CLEAR = 2, OV_RESET = 3, OV_WORLD = 4, OV_END = 5;

    static final int BG = 0xFF090B10;
    static final int CARD = 0xFF121722;
    static final int CARD_2 = 0xFF1A2130;
    static final int LINE = 0xFF2A3444;
    static final int TXT = 0xFFF2F5FA;
    static final int TXT_DIM = 0xFF8C97A8;
    static final int DANGER = 0xFFFF5A6E;
    static final int GOLD = 0xFFFFC94A;
    static final int SILVER = 0xFFC6D0DE;
    static final int BRONZE = 0xFFC08A5A;

    static final int[] TH_A = {0xFF25E3D3, 0xFFFF9F45, 0xFF7BE86B, 0xFF7FD8FF, 0xFFFF5A3C, 0xFFFFD166, 0xFFB98CFF};
    static final int[] TH_B = {0xFFFF3D8B, 0xFFA66BFF, 0xFF21C7C7, 0xFFEAF6FF, 0xFFFFC93C, 0xFFF4F1EA, 0xFFFF7AD9};
    static final String[] TH_NAME = {"نيون", "غروب", "غابة", "جليد", "نار", "ذهب", "بنفسج"};

    private static final char[] AR = {'\u0660','\u0661','\u0662','\u0663','\u0664','\u0665','\u0666','\u0667','\u0668','\u0669'};

    private final SurfaceHolder holder;
    private Thread thread;
    private volatile boolean running;

    private int W = 1080, H = 2340;
    private float axis;

    private final Sim sim = new Sim();
    private final Progress prog = new Progress();
    private Prefs prefs;
    private Sfx sfx;
    private Vibrator vib;

    private int screen = SCR_MENU, overlay = OV_NONE, tab = 0;
    private int colA = TH_A[0], colB = TH_B[0];
    private float uiTime = 0f;
    private boolean taMode = false;
    private int worldDone = 0;

    private float appear = 1f, dieFlash = 0f, shake = 0f, hitstop = 0f, clearT = 0f, levelIn = 0f, hint = 1f;
    private boolean touched = false;
    private String clearNote = null;
    private float clearTime = 0f;
    private boolean clearBest = false;
    private float toastT = 0f;
    private String toast = null;
    private int pressedId = -1;
    private float pressedT = 0f;

    private static final int TRAIL = 10;
    private final float[] trU = new float[TRAIL], trV = new float[TRAIL];
    private int trN = 0, trI = 0;

    private static final int PMAX = 220;
    private final float[] pxs = new float[PMAX], pys = new float[PMAX];
    private final float[] pvxs = new float[PMAX], pvys = new float[PMAX];
    private final float[] plife = new float[PMAX], pmax = new float[PMAX];
    private final int[] pcol = new int[PMAX];
    private int pn = 0;

    private final Paint pFill = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint pStroke = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint pText = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint pGlow = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Path pPath = new Path();
    private Shader glowA, glowB;

    private final RectF bContinue = new RectF(), bLevelsBtn = new RectF(), bTimeBtn = new RectF(), bSettingsBtn = new RectF();
    private final RectF bBack = new RectF(), bPause = new RectF();
    private final RectF[] bTab = {new RectF(), new RectF(), new RectF(), new RectF(), new RectF()};
    private final RectF[] bCell = new RectF[10];
    private final RectF bSound = new RectF(), bHaptics = new RectF(), bReset = new RectF();
    private final RectF[] bSw = {new RectF(), new RectF(), new RectF(), new RectF(), new RectF(), new RectF(), new RectF()};
    private final RectF bNext = new RectF(), bToMenu = new RectF(), bResume = new RectF(),
            bRestart = new RectF(), bPauseMenu = new RectF(), bYes = new RectF(), bNo = new RectF();
    private final RectF rTmp = new RectF();

    public GameView(Context c) {
        super(c);
        holder = getHolder();
        holder.addCallback(this);
        setFocusable(true);
        setKeepScreenOn(true);
        for (int i = 0; i < 10; i++) bCell[i] = new RectF();
        pFill.setStyle(Paint.Style.FILL);
        pStroke.setStyle(Paint.Style.STROKE);
        pStroke.setStrokeWidth(3f);
        pText.setTextAlign(Paint.Align.CENTER);
        pGlow.setStyle(Paint.Style.FILL);
        prefs = new Prefs(c);
        prefs.load(prog);
        applyTheme();
        try { sfx = new Sfx(c); } catch (Throwable t) { sfx = null; }
        try { vib = (Vibrator) c.getSystemService(Context.VIBRATOR_SERVICE); } catch (Throwable t) { vib = null; }
    }

    private void applyTheme() {
        colA = TH_A[Math.max(0, Math.min(TH_A.length - 1, prog.theme))];
        colB = TH_B[Math.max(0, Math.min(TH_B.length - 1, prog.theme))];
        glowA = new RadialGradient(0f, 0f, Math.max(1f, sim.r * 3.0f), (colA & 0x00FFFFFF) | 0x7A000000, colA & 0x00FFFFFF, Shader.TileMode.CLAMP);
        glowB = new RadialGradient(0f, 0f, Math.max(1f, sim.r * 3.0f), (colB & 0x00FFFFFF) | 0x7A000000, colB & 0x00FFFFFF, Shader.TileMode.CLAMP);
    }

    public void start() {
        if (thread == null) {
            running = true;
            Thread t = new Thread(this, "tawam");
            thread = t;
            t.start();
        }
    }

    public void stop() {
        running = false;
        Thread t = thread;
        thread = null;
        if (t != null) { try { t.join(400); } catch (InterruptedException e) { } }
    }

    private boolean isCurrentThread() { return Thread.currentThread() == thread; }

    @Override public void surfaceCreated(SurfaceHolder h) { if (getWidth() > 0) layout(getWidth(), getHeight()); start(); }
    @Override public void surfaceChanged(SurfaceHolder h, int f, int w, int hh) { layout(w, hh); }
    @Override public void surfaceDestroyed(SurfaceHolder h) { stop(); }

    private void layout(int w, int h) {
        W = w; H = h;
        axis = W * 0.5f;
        sim.layout(W, H);
        buildUi();
        applyTheme();
    }

    private void buildUi() {
        float m = W * 0.07f;
        float bw = W - 2 * m;
        bContinue.set(m, H * 0.420f, m + bw, H * 0.497f);
        bLevelsBtn.set(m, H * 0.512f, m + bw, H * 0.583f);
        bTimeBtn.set(m, H * 0.598f, m + bw, H * 0.669f);
        bSettingsBtn.set(m, H * 0.684f, m + bw, H * 0.755f);

        bBack.set(W - m - W * 0.20f, H * 0.040f, W - m, H * 0.092f);
        float tw = (bw - 4 * W * 0.02f) / 5f;
        for (int i = 0; i < 5; i++) {
            float x = m + i * (tw + W * 0.02f);
            bTab[i].set(x, H * 0.125f, x + tw, H * 0.180f);
        }
        float cw = (bw - 4 * W * 0.022f) / 5f;
        float ch = H * 0.118f;
        for (int i = 0; i < 10; i++) {
            int cx = i % 5, cy = i / 5;
            float x = m + cx * (cw + W * 0.022f);
            float y = H * 0.255f + cy * (ch + H * 0.045f);
            bCell[i].set(x, y, x + cw, y + ch);
        }

        bSound.set(W - m - W * 0.20f, H * 0.175f, W - m, H * 0.235f);
        bHaptics.set(W - m - W * 0.20f, H * 0.265f, W - m, H * 0.325f);
        float sw = (bw - 3 * W * 0.020f) / 4f;
        for (int i = 0; i < 7; i++) {
            int cx = i % 4, cy = i / 4;
            float x = m + cx * (sw + W * 0.020f);
            float y = H * 0.430f + cy * (H * 0.100f);
            bSw[i].set(x, y, x + sw, y + H * 0.080f);
        }
        bReset.set(m + bw * 0.2f, H * 0.760f, m + bw * 0.8f, H * 0.815f);

        bPause.set(W - m - W * 0.085f, H * 0.018f, W - m, H * 0.068f);

        bNext.set(W * 0.20f, H * 0.560f, W * 0.80f, H * 0.626f);
        bToMenu.set(W * 0.30f, H * 0.640f, W * 0.70f, H * 0.684f);
        bResume.set(W * 0.18f, H * 0.400f, W * 0.82f, H * 0.468f);
        bRestart.set(W * 0.18f, H * 0.482f, W * 0.82f, H * 0.550f);
        bPauseMenu.set(W * 0.18f, H * 0.564f, W * 0.82f, H * 0.632f);
        bYes.set(W * 0.18f, H * 0.520f, W * 0.47f, H * 0.588f);
        bNo.set(W * 0.53f, H * 0.520f, W * 0.82f, H * 0.588f);
    }

    @Override
    public void run() {
        long last = System.nanoTime();
        while (running && isCurrentThread()) {
            long now = System.nanoTime();
            float dt = (now - last) / 1e9f;
            last = now;
            if (dt < 0f) dt = 0f;
            if (dt > 0.05f) dt = 0.05f;
            update(dt);
            Canvas c = null;
            try {
                c = holder.lockCanvas();
                if (c != null) render(c);
            } catch (Throwable t) {
                try { Thread.sleep(8); } catch (InterruptedException e) { }
            } finally {
                if (c != null) { try { holder.unlockCanvasAndPost(c); } catch (Throwable t) { } }
            }
        }
    }

    private void update(float dt) {
        if (glowA == null && getWidth() > 0) layout(getWidth(), getHeight());
        uiTime += dt;
        if (dieFlash > 0) dieFlash = Math.max(0f, dieFlash - dt * 4.0f);
        if (shake > 0) shake = Math.max(0f, shake - dt * 26f);
        if (pressedT > 0) { pressedT -= dt; if (pressedT <= 0) pressedId = -1; }
        if (toastT > 0) toastT = Math.max(0f, toastT - dt);
        if (appear > 0) appear = Math.max(0f, appear - dt * 4.0f);
        updateParticles(dt);

        if (screen != SCR_PLAY) { levelIn = 0f; return; }

        levelIn += dt;
        if (hint > 0 && (touched || levelIn > 2.6f)) hint = Math.max(0f, hint - dt * 1.4f);

        if (overlay == OV_CLEAR) {
            clearT += dt;
            if (clearNote == null && clearT > 1.8f) advance();
            return;
        }
        if (overlay != OV_NONE) return;

        if (hitstop > 0) { hitstop -= dt; return; }

        int before = sim.level;
        int beforeState = sim.state;
        sim.step(dt);
        pushTrail();

        if (sim.event == Sim.EV_DIE) {
            dieFlash = 1f; shake = 1f; hitstop = 0.045f;
            burst(axis + sim.u * sim.halfW, sim.yOf(sim.v), colA, 18, 0.6f);
            burst(axis - sim.u * sim.halfW, sim.yOf(sim.v), colB, 18, 0.6f);
            if (prog.haptics) buzz(24);
            if (prog.sound && sfx != null) sfx.die();
        } else if (sim.event == Sim.EV_CLEAR) {
            Levels.Lv lv = Levels.ALL[sim.level];
            burst(axis + lv.doorU * sim.halfW, sim.topPad, colA, 24, 0.8f);
            burst(axis - lv.doorU * sim.halfW, sim.topPad, colB, 24, 0.8f);
            if (prog.haptics) buzzClear();
            if (prog.sound && sfx != null) sfx.clear();
            clearTime = sim.time;
            clearBest = false;
            if (taMode) clearBest = prog.recordTime(sim.level, clearTime);
            prog.markCleared(sim.level);
            clearNote = taMode ? null : prog.unlockNote(sim.level);
            if (clearNote != null) { if (prog.sound && sfx != null) sfx.unlock(); if (prog.haptics) buzzClear(); }
            prefs.save(prog);
            overlay = OV_CLEAR;
            clearT = 0f;
        }
        if (beforeState == Sim.DIE && sim.state == Sim.PLAY) appear = 1f;
        if (sim.level != before) { levelIn = 0f; appear = 1f; pn = 0; trN = 0; }
    }

    private void pushTrail() {
        trU[trI] = sim.u; trV[trI] = sim.v;
        trI = (trI + 1) % TRAIL;
        if (trN < TRAIL) trN++;
    }

    private void startLevel(int i) {
        sim.setLevel(Math.max(0, Math.min(Levels.ALL.length - 1, i)));
        sim.time = 0f;
        screen = SCR_PLAY; overlay = OV_NONE;
        levelIn = 0f; appear = 1f; hint = 1f; touched = false; pn = 0; trN = 0; trI = 0;
        clearNote = null;
    }

    private void advance() {
        int nxt = sim.level + 1;
        if (nxt >= Levels.ALL.length) { overlay = OV_END; return; }
        if (nxt % Levels.PER_WORLD == 0) { worldDone = nxt / Levels.PER_WORLD - 1; overlay = OV_WORLD; return; }
        startLevel(nxt);
    }

    private void afterWorld() {
        int nxt = sim.level + 1;
        if (nxt >= Levels.ALL.length) { overlay = OV_END; return; }
        startLevel(nxt);
    }

    private void toMenu() { screen = SCR_MENU; overlay = OV_NONE; taMode = false; }
    private void toast(String s) { toast = s; toastT = 2.0f; }

    public boolean handleBack() {
        if (overlay == OV_RESET) { overlay = OV_NONE; return true; }
        if (overlay == OV_WORLD || overlay == OV_END) { toMenu(); return true; }
        if (overlay == OV_CLEAR) { toMenu(); return true; }
        if (overlay == OV_PAUSE) { overlay = OV_NONE; return true; }
        if (screen == SCR_PLAY) { overlay = OV_PAUSE; return true; }
        if (screen == SCR_LEVELS || screen == SCR_SETTINGS) { toMenu(); return true; }
        return false;
    }

    private float lastX, lastY;
    private boolean dragging = false;

    @Override
    public boolean onTouchEvent(MotionEvent e) {
        float x = e.getX(), y = e.getY();
        if (e.getActionMasked() == MotionEvent.ACTION_DOWN) {
            if (screen != SCR_PLAY) { if (tapUi(x, y)) return true; }
            else if (overlay == OV_NONE && bPause.contains(x, y)) {
                overlay = OV_PAUSE;
                if (prog.haptics) buzz(10);
                return true;
            } else if (overlay != OV_NONE) { if (tapUi(x, y)) return true; }
            if (screen == SCR_PLAY && overlay == OV_NONE) {
                touched = true;
                lastX = x; lastY = y; dragging = true;
                sim.nudgeRetry();
            }
            return true;
        }
        if (e.getActionMasked() == MotionEvent.ACTION_MOVE && dragging) {
            if (overlay == OV_NONE) sim.drag(x - lastX, y - lastY);
            lastX = x; lastY = y;
            return true;
        }
        if (e.getActionMasked() == MotionEvent.ACTION_UP || e.getActionMasked() == MotionEvent.ACTION_CANCEL) {
            dragging = false;
            return true;
        }
        return true;
    }

    private boolean tapUi(float x, float y) {
        if (overlay == OV_CLEAR) {
            if (bToMenu.contains(x, y)) { toMenu(); return true; }
            if (bNext.contains(x, y)) { advance(); return true; }
            if (clearNote == null) { advance(); return true; }
            return true;
        }
        if (overlay == OV_WORLD) {
            if (bToMenu.contains(x, y)) { toMenu(); return true; }
            if (bNext.contains(x, y)) { afterWorld(); return true; }
            return true;
        }
        if (overlay == OV_END) {
            if (bNext.contains(x, y) || bToMenu.contains(x, y)) { toMenu(); return true; }
            return true;
        }
        if (overlay == OV_PAUSE) {
            if (bResume.contains(x, y)) { overlay = OV_NONE; press(1); return true; }
            if (bRestart.contains(x, y)) { overlay = OV_NONE; startLevel(sim.level); press(2); return true; }
            if (bPauseMenu.contains(x, y)) { toMenu(); press(3); return true; }
            return true;
        }
        if (overlay == OV_RESET) {
            if (bYes.contains(x, y)) {
                prog.cleared = 0;
                prog.theme = 0;
                for (int i = 0; i < prog.best.length; i++) prog.best[i] = 0f;
                applyTheme(); prefs.save(prog); overlay = OV_NONE; toast("انصفّر التقدم"); return true;
            }
            if (bNo.contains(x, y)) { overlay = OV_NONE; return true; }
            return true;
        }
        if (screen == SCR_MENU) {
            if (bContinue.contains(x, y)) { press(10); taMode = false; startLevel(prog.nextLevel()); return true; }
            if (bLevelsBtn.contains(x, y)) { press(11); taMode = false; screen = SCR_LEVELS; tab = prog.worldOf(prog.nextLevel()); return true; }
            if (bTimeBtn.contains(x, y)) {
                if (prog.clearedCount() == 0) { toast("أكمل مستوى أول"); return true; }
                press(13); taMode = true; screen = SCR_LEVELS; tab = prog.worldOf(prog.nextLevel()); return true;
            }
            if (bSettingsBtn.contains(x, y)) { press(12); screen = SCR_SETTINGS; return true; }
            return false;
        }
        if (screen == SCR_LEVELS) {
            if (bBack.contains(x, y)) { press(20); toMenu(); return true; }
            for (int i = 0; i < 5; i++) {
                if (bTab[i].contains(x, y)) {
                    if (!prog.worldUnlocked(i)) { toast("أكمل العالم السابق أول"); return true; }
                    tab = i; press(30 + i); return true;
                }
            }
            for (int i = 0; i < 10; i++) {
                if (bCell[i].contains(x, y)) {
                    int lvl = tab * Levels.PER_WORLD + i;
                    if (!prog.isUnlocked(lvl)) { toast("أكمل اللي قبلو أول"); return true; }
                    if (taMode && !prog.isCleared(lvl)) { toast("ضد الساعة بس عالمراحل المكتملة"); return true; }
                    press(40 + i);
                    startLevel(lvl);
                    return true;
                }
            }
            return false;
        }
        if (screen == SCR_SETTINGS) {
            if (bBack.contains(x, y)) { press(20); toMenu(); return true; }
            if (bSound.contains(x, y)) { prog.sound = !prog.sound; prefs.save(prog); press(50); return true; }
            if (bHaptics.contains(x, y)) { prog.haptics = !prog.haptics; prefs.save(prog); press(51); if (prog.haptics) buzz(12); return true; }
            for (int i = 0; i < 7; i++) {
                if (bSw[i].contains(x, y)) {
                    if (!prog.themeUnlocked(i)) { toast("أكمل " + ar(prog.themeNeededFor(i)) + " مراحل"); return true; }
                    prog.theme = i; applyTheme(); prefs.save(prog); press(60 + i); return true;
                }
            }
            if (bReset.contains(x, y)) { overlay = OV_RESET; press(70); return true; }
            return false;
        }
        return false;
    }

    private void press(int id) { pressedId = id; pressedT = 0.12f; if (prog.haptics) buzz(8); }

    private void buzz(long ms) {
        if (vib == null || !vib.hasVibrator()) return;
        try {
            if (Build.VERSION.SDK_INT >= 26) vib.vibrate(VibrationEffect.createOneShot(ms, VibrationEffect.DEFAULT_AMPLITUDE));
            else vib.vibrate(ms);
        } catch (Throwable t) { }
    }

    private void buzzClear() {
        if (vib == null || !vib.hasVibrator()) return;
        try {
            if (Build.VERSION.SDK_INT >= 26) vib.vibrate(VibrationEffect.createWaveform(new long[]{0, 14, 55, 26}, -1));
            else vib.vibrate(new long[]{0, 14, 55, 26}, -1);
        } catch (Throwable t) { }
    }

    private void burst(float x, float y, int col, int n, float spd) {
        for (int i = 0; i < n && pn < PMAX; i++) {
            int k = pn++;
            pxs[k] = x; pys[k] = y;
            float a = (float) (Math.random() * 6.2831853);
            float s = (float) (Math.random() * spd) * W * 0.5f;
            pvxs[k] = (float) Math.cos(a) * s;
            pvys[k] = (float) Math.sin(a) * s;
            pmax[k] = 0.28f + (float) Math.random() * 0.34f;
            plife[k] = pmax[k];
            pcol[k] = col;
        }
    }

    private void updateParticles(float dt) {
        int i = 0;
        while (i < pn) {
            plife[i] -= dt;
            if (plife[i] <= 0f) {
                int last = --pn;
                pxs[i] = pxs[last]; pys[i] = pys[last];
                pvxs[i] = pvxs[last]; pvys[i] = pvys[last];
                plife[i] = plife[last]; pmax[i] = pmax[last]; pcol[i] = pcol[last];
                continue;
            }
            pxs[i] += pvxs[i] * dt;
            pys[i] += pvys[i] * dt;
            float damp = 1f - 3.2f * dt;
            pvxs[i] *= damp; pvys[i] *= damp;
            i++;
        }
    }

    // ---------- drawing helpers ----------
    private void text(Canvas c, String s, float x, float y, float size, int color, Paint.Align al) {
        pText.setTextSize(size);
        pText.setColor(color);
        pText.setTextAlign(al);
        c.drawText(s, x, y, pText);
    }

    private void round(Canvas c, RectF r, float rad, int fill, int stroke, float sw) {
        if (fill != 0) { pFill.setColor(fill); c.drawRoundRect(r, rad, rad, pFill); }
        if (stroke != 0) { pStroke.setColor(stroke); pStroke.setStrokeWidth(sw); c.drawRoundRect(r, rad, rad, pStroke); }
    }

    private void button(Canvas c, RectF r, String label, int style, int id) {
        boolean pressed = (pressedId == id);
        float rad = r.height() * 0.32f;
        int accent = colA;
        if (style == 0) {
            round(c, r, rad, pressed ? darken(accent, 0.75f) : accent, 0, 0);
            text(c, label, r.centerX(), r.centerY() + r.height() * 0.16f, r.height() * 0.36f, 0xFF07100F, Paint.Align.CENTER);
        } else if (style == 1) {
            round(c, r, rad, pressed ? CARD_2 : CARD, LINE, 2.5f);
            text(c, label, r.centerX(), r.centerY() + r.height() * 0.16f, r.height() * 0.34f, TXT, Paint.Align.CENTER);
        } else if (style == 2) {
            text(c, label, r.centerX(), r.centerY() + r.height() * 0.16f, r.height() * 0.34f, DANGER, Paint.Align.CENTER);
        } else {
            round(c, r, rad, 0x33FF5A6E, DANGER, 2.5f);
            text(c, label, r.centerX(), r.centerY() + r.height() * 0.16f, r.height() * 0.34f, DANGER, Paint.Align.CENTER);
        }
    }

    private static int darken(int col, float f) {
        int a = (col >>> 24) & 0xFF;
        int r = (int) (((col >> 16) & 0xFF) * f);
        int g = (int) (((col >> 8) & 0xFF) * f);
        int b = (int) ((col & 0xFF) * f);
        return (a << 24) | (r << 16) | (g << 8) | b;
    }

    private void star(Canvas c, float cx, float cy, float rad, int color) {
        pPath.reset();
        for (int i = 0; i < 10; i++) {
            double a = -Math.PI / 2 + i * Math.PI / 5;
            float rr = (i % 2 == 0) ? rad : rad * 0.45f;
            float px = cx + (float) Math.cos(a) * rr;
            float py = cy + (float) Math.sin(a) * rr;
            if (i == 0) pPath.moveTo(px, py); else pPath.lineTo(px, py);
        }
        pPath.close();
        pFill.setColor(color);
        c.drawPath(pPath, pFill);
    }

    private void lockIcon(Canvas c, float cx, float cy, float s, int color) {
        pStroke.setColor(color); pStroke.setStrokeWidth(s * 0.13f);
        rTmp.set(cx - s * 0.30f, cy - s * 0.10f, cx + s * 0.30f, cy + s * 0.42f);
        pFill.setColor(color);
        c.drawRoundRect(rTmp, s * 0.10f, s * 0.10f, pFill);
        RectF a = new RectF(cx - s * 0.20f, cy - s * 0.44f, cx + s * 0.20f, cy + s * 0.02f);
        c.drawArc(a, 180f, 180f, false, pStroke);
    }

    private String ar(int n) {
        String s = Integer.toString(n);
        StringBuilder b = new StringBuilder(s.length());
        for (int i = 0; i < s.length(); i++) {
            char ch = s.charAt(i);
            b.append(ch >= '0' && ch <= '9' ? AR[ch - '0'] : ch);
        }
        return b.toString();
    }

    /** Seconds as Arabic digits, one decimal; minutes when long. */
    private String fmt(float t) {
        if (t <= 0f) return "—";
        if (t < 60f) {
            int whole = (int) t;
            int dec = (int) Math.round((t - whole) * 10);
            if (dec == 10) { whole++; dec = 0; }
            return ar(whole) + "٫" + ar(dec);
        }
        int mins = (int) (t / 60f);
        int secs = (int) (t - mins * 60f);
        return ar(mins) + ":" + (secs < 10 ? "٠" : "") + ar(secs);
    }

    private static int medalColor(int m) { return m == 3 ? GOLD : (m == 2 ? SILVER : BRONZE); }

    // ---------- render ----------
    private void render(Canvas c) {
        c.drawColor(BG);
        if (screen == SCR_MENU) drawMenu(c);
        else if (screen == SCR_LEVELS) drawLevels(c);
        else if (screen == SCR_SETTINGS) drawSettings(c);
        else drawPlay(c);

        if (overlay == OV_PAUSE) drawPause(c);
        else if (overlay == OV_CLEAR) drawClear(c);
        else if (overlay == OV_RESET) drawReset(c);
        else if (overlay == OV_WORLD) drawWorld(c);
        else if (overlay == OV_END) drawEnd(c);

        if (toastT > 0f && toast != null) {
            float a = Math.min(1f, toastT / 0.4f);
            float w = Math.min(W * 0.88f, toast.length() * W * 0.042f + W * 0.10f);
            rTmp.set(axis - w / 2, H * 0.90f, axis + w / 2, H * 0.90f + H * 0.055f);
            pFill.setColor(((int) (a * 0xEE) << 24) | 0x00141A24);
            c.drawRoundRect(rTmp, H * 0.014f, H * 0.014f, pFill);
            text(c, toast, axis, H * 0.90f + H * 0.037f, W * 0.036f, ((int) (a * 255) << 24) | 0x00F2F5FA, Paint.Align.CENTER);
        }
    }

    private void dim(Canvas c) {
        pFill.setColor(0xD406080C);
        c.drawRect(0, 0, W, H, pFill);
    }

    private void drawMenu(Canvas c) {
        float ph = uiTime * 0.6f;
        float ux = 0.5f + 0.16f * (float) Math.sin(ph);
        float uy = 0.72f + 0.04f * (float) Math.sin(ph * 1.7f);
        float x1 = axis + ux * sim.halfW, x2 = axis - ux * sim.halfW, yy = sim.topPad + (1 - uy) * sim.fieldH;
        drawGlowDot(c, x1, yy, colA, 0.85f);
        drawGlowDot(c, x2, yy, colB, 0.85f);

        text(c, "توأم", axis, H * 0.105f, W * 0.140f, TXT, Paint.Align.CENTER);
        text(c, "شخصيتان بإصبع واحد", axis, H * 0.145f, W * 0.038f, TXT_DIM, Paint.Align.CENTER);

        int next = prog.nextLevel();
        String cont = prog.clearedCount() == 0 ? "ابدأ" : ("تابع — " + ar(next + 1));
        button(c, bContinue, cont, 0, 10);
        button(c, bLevelsBtn, "المراحل", 1, 11);
        boolean ta = prog.clearedCount() > 0;
        button(c, bTimeBtn, "ضد الساعة", ta ? 1 : 2, 13);
        button(c, bSettingsBtn, "الإعدادات", 1, 12);

        int gold = prog.medals(3), silver = prog.medals(2);
        float y = H * 0.815f;
        float span = W * 0.30f;
        star(c, axis - span, y - W * 0.012f, W * 0.020f, GOLD);
        text(c, ar(gold), axis - span + W * 0.055f, y, W * 0.038f, TXT, Paint.Align.LEFT);
        star(c, axis + span * 0.15f, y - W * 0.012f, W * 0.020f, SILVER);
        text(c, ar(silver), axis + span * 0.15f + W * 0.055f, y, W * 0.038f, TXT, Paint.Align.LEFT);

        text(c, "أكملت " + ar(prog.clearedCount()) + " من " + ar(Levels.ALL.length),
                axis, H * 0.880f, W * 0.034f, TXT_DIM, Paint.Align.CENTER);
    }

    private void drawGlowDot(Canvas c, float x, float y, int col, float scale) {
        float rr = sim.r * scale;
        int id = c.save();
        c.translate(x, y);
        pGlow.setShader(col == colA ? glowA : glowB);
        c.drawCircle(0f, 0f, rr * 3.0f, pGlow);
        pGlow.setShader(null);
        pFill.setColor(col);
        c.drawCircle(0f, 0f, rr, pFill);
        pFill.setColor(0x33FFFFFF);
        c.drawCircle(-rr * 0.28f, -rr * 0.30f, rr * 0.34f, pFill);
        c.restoreToCount(id);
    }

    private void drawLevels(Canvas c) {
        text(c, taMode ? "ضد الساعة" : "المراحل", W * 0.07f, H * 0.075f, W * 0.062f, TXT, Paint.Align.LEFT);
        button(c, bBack, "رجوع", 1, 20);

        for (int i = 0; i < 5; i++) {
            boolean unl = prog.worldUnlocked(i);
            boolean act = (tab == i);
            round(c, bTab[i], bTab[i].height() * 0.34f, act ? darken(colA, 0.85f) : CARD, act ? 0 : LINE, 2f);
            text(c, ar(i + 1) + " " + Levels.WORLD_NAMES[i], bTab[i].centerX(), bTab[i].centerY() + bTab[i].height() * 0.18f,
                    bTab[i].height() * 0.30f, act ? 0xFF07100F : (unl ? TXT : TXT_DIM), Paint.Align.CENTER);
            if (!unl) lockIcon(c, bTab[i].right - bTab[i].height() * 0.26f, bTab[i].centerY(), bTab[i].height() * 0.30f, 0x99FFFFFF);
        }

        text(c, Levels.WORLD_NOTES[tab], axis, H * 0.213f, W * 0.034f, TXT_DIM, Paint.Align.CENTER);

        for (int i = 0; i < 10; i++) {
            int lvl = tab * Levels.PER_WORLD + i;
            RectF r = bCell[i];
            boolean cleared = prog.isCleared(lvl);
            boolean unl = prog.isUnlocked(lvl) && (!taMode || cleared);
            float rad = r.height() * 0.26f;
            if (cleared) {
                round(c, r, rad, darken(colA, 0.22f), darken(colA, 0.55f), 2f);
                text(c, ar(lvl + 1), r.centerX(), r.centerY() - r.height() * 0.02f, r.height() * 0.30f, colA, Paint.Align.CENTER);
                int m = prog.medal(lvl);
                if (m > 0) star(c, r.right - r.height() * 0.20f, r.top + r.height() * 0.20f, r.height() * 0.10f, medalColor(m));
                if (prog.best[lvl] > 0f) {
                    text(c, fmt(prog.best[lvl]), r.centerX(), r.bottom - r.height() * 0.14f, r.height() * 0.17f, 0xCCFFFFFF, Paint.Align.CENTER);
                }
            } else if (unl) {
                round(c, r, rad, CARD, LINE, 2.5f);
                text(c, ar(lvl + 1), r.centerX(), r.centerY() + r.height() * 0.16f, r.height() * 0.34f, TXT, Paint.Align.CENTER);
            } else {
                round(c, r, rad, 0xFF0D1119, 0xFF1B2230, 2f);
                lockIcon(c, r.centerX(), r.centerY(), r.height() * 0.30f, 0xFF44506A);
            }
        }
        text(c, "العالم " + ar(tab + 1) + " من " + ar(Levels.WORLD_NAMES.length), axis, H * 0.600f, W * 0.034f, TXT_DIM, Paint.Align.CENTER);
        String foot = taMode
                ? ("ميداليات: " + ar(prog.medals(1)) + " من " + ar(Levels.ALL.length))
                : ("أكملت " + ar(prog.clearedCount()) + " من " + ar(Levels.ALL.length));
        text(c, foot, axis, H * 0.900f, W * 0.034f, 0xFF5A6478, Paint.Align.CENTER);
    }

    private void drawSettings(Canvas c) {
        text(c, "الإعدادات", W * 0.07f, H * 0.075f, W * 0.062f, TXT, Paint.Align.LEFT);
        button(c, bBack, "رجوع", 1, 20);

        text(c, "الصوت", W * 0.07f, H * 0.212f, W * 0.044f, TXT, Paint.Align.LEFT);
        toggle(c, bSound, prog.sound);
        text(c, "الاهتزاز", W * 0.07f, H * 0.302f, W * 0.044f, TXT, Paint.Align.LEFT);
        toggle(c, bHaptics, prog.haptics);

        text(c, "الألوان", W * 0.07f, H * 0.395f, W * 0.044f, TXT, Paint.Align.LEFT);

        for (int i = 0; i < 7; i++) {
            RectF r = bSw[i];
            boolean unl = prog.themeUnlocked(i);
            boolean sel = (prog.theme == i);
            round(c, r, r.height() * 0.28f, sel ? CARD_2 : CARD, sel ? TH_A[i] : LINE, sel ? 3.5f : 2f);
            float cy = r.top + r.height() * 0.34f;
            pFill.setColor(unl ? TH_A[i] : 0xFF2A3346); c.drawCircle(r.left + r.width() * 0.30f, cy, r.height() * 0.13f, pFill);
            pFill.setColor(unl ? TH_B[i] : 0xFF2A3346); c.drawCircle(r.left + r.width() * 0.52f, cy, r.height() * 0.13f, pFill);
            text(c, unl ? TH_NAME[i] : ("أكمل " + ar(prog.themeNeededFor(i))),
                    r.left + r.width() * 0.52f, r.bottom - r.height() * 0.13f, r.height() * 0.22f,
                    unl ? TXT : TXT_DIM, Paint.Align.CENTER);
            if (!unl) lockIcon(c, r.right - r.height() * 0.24f, cy, r.height() * 0.22f, 0xFF44506A);
        }

        button(c, bReset, "تصفير التقدم", 2, 70);
        text(c, "توأم ٠٫٤", axis, H * 0.930f, W * 0.030f, 0xFF39435A, Paint.Align.CENTER);
    }

    private void toggle(Canvas c, RectF r, boolean on) {
        float rad = r.height() * 0.5f;
        round(c, r, rad, on ? darken(colA, 0.55f) : CARD, on ? colA : LINE, 2.5f);
        float kx = on ? r.right - r.height() * 0.5f : r.left + r.height() * 0.5f;
        pFill.setColor(on ? colA : 0xFF5A6478);
        c.drawCircle(kx, r.centerY(), r.height() * 0.36f, pFill);
    }

    private void drawPlay(Canvas c) {
        int id = c.save();
        if (shake > 0f) {
            float s = shake * W * 0.012f;
            c.translate((float) (Math.random() - 0.5) * s, (float) (Math.random() - 0.5) * s);
        }
        drawField(c);
        c.restoreToCount(id);

        int w = sim.level / Levels.PER_WORLD;
        int inWorld = sim.level % Levels.PER_WORLD + 1;
        text(c, ar(inWorld) + " من " + ar(Levels.PER_WORLD), axis, sim.topPad * 0.46f, W * 0.040f, 0xCCFFFFFF, Paint.Align.CENTER);
        int got = 0;
        for (int i = 0; i < sim.shardTotal; i++) if ((sim.shardMask & (1 << i)) != 0) got++;
        text(c, "\u25C6 " + ar(got) + "/" + ar(sim.shardTotal), axis, sim.topPad * 0.735f, W * 0.030f,
                got > 0 ? 0xFFEAF6FF : 0x66FFFFFF, Paint.Align.CENTER);
        if (Levels.ALL[sim.level].hasKey()) {
            int kc = sim.hasKey ? GOLD : 0x55FFC94A;
            text(c, "\u26BF", axis + W * 0.30f, sim.topPad * 0.735f, W * 0.030f, kc, Paint.Align.CENTER);
        }
        if (taMode) {
            text(c, fmt(sim.time), axis, sim.topPad * 0.80f, W * 0.032f, colA, Paint.Align.CENTER);
        } else {
            text(c, Levels.WORLD_NAMES[w], axis, sim.topPad * 0.80f, W * 0.030f, 0x77FFFFFF, Paint.Align.CENTER);
        }

        round(c, bPause, bPause.height() * 0.32f, 0x22000000, 0x33FFFFFF, 2f);
        pFill.setColor(0xCCFFFFFF);
        float bx = bPause.centerX(), by = bPause.centerY(), bh = bPause.height() * 0.34f, bw2 = bPause.width() * 0.11f;
        c.drawRect(bx - bw2 * 2.0f, by - bh, bx - bw2 * 0.6f, by + bh, pFill);
        c.drawRect(bx + bw2 * 0.6f, by - bh, bx + bw2 * 2.0f, by + bh, pFill);

        if (hint > 0f && sim.level < 3) {
            text(c, "اسحب بإصبعك لتحريك الاثنين", axis, H * 0.925f, W * 0.033f, ((int) (hint * 0x88) << 24) | 0x00FFFFFF, Paint.Align.CENTER);
        }
        if (dieFlash > 0f) {
            pFill.setColor(((int) (dieFlash * 0x1E) << 24) | 0x00FFFFFF);
            c.drawRect(0, 0, W, H, pFill);
        }
    }

    private void drawField(Canvas c) {
        Levels.Lv lv = Levels.ALL[sim.level];
        float halfW = sim.halfW, topPad = sim.topPad, u = sim.u, v = sim.v;

        pStroke.setColor(0x12FFFFFF); pStroke.setStrokeWidth(1.5f);
        c.drawLine(axis, topPad, axis, H, pStroke);
        pStroke.setStrokeWidth(3f);

        float yTop = sim.yOf(Levels.LVH);
        float dIn = lv.doorU - lv.doorHalf, dOut = lv.doorU + lv.doorHalf;
        float ax1 = axis + dIn * halfW, ax2 = axis + dOut * halfW;
        float bx1 = axis - dOut * halfW, bx2 = axis - dIn * halfW;
        pStroke.setColor(0x55FFFFFF); pStroke.setStrokeWidth(3f); pStroke.setStrokeCap(Paint.Cap.ROUND);
        c.drawLine(0, yTop, bx1, yTop, pStroke);
        c.drawLine(bx2, yTop, ax1, yTop, pStroke);
        c.drawLine(ax2, yTop, W, yTop, pStroke);
        pStroke.setStrokeCap(Paint.Cap.BUTT);

        drawDoor(c, axis + lv.doorU * halfW, lv.doorHalf * halfW, colA, lv);
        drawDoor(c, axis - lv.doorU * halfW, lv.doorHalf * halfW, colB, lv);

        drawChase(c);
        drawObs(c, lv.a, 1f);
        drawObs(c, lv.b, -1f);
        drawPickups(c, lv);

        for (int i = 0; i < trN; i++) {
            int k = (trI - 1 - i + TRAIL * 2) % TRAIL;
            float a = (1f - i / (float) trN) * 0.30f;
            float uu = trU[k], vv = trV[k];
            pFill.setColor(((int) (a * 255) << 24) | (colA & 0x00FFFFFF));
            c.drawCircle(axis + uu * halfW, sim.yOf(vv), sim.r * (0.75f - i * 0.03f), pFill);
            pFill.setColor(((int) (a * 255) << 24) | (colB & 0x00FFFFFF));
            c.drawCircle(axis - uu * halfW, sim.yOf(vv), sim.r * (0.75f - i * 0.03f), pFill);
        }

        float cxA = axis + u * halfW, cxB = axis - u * halfW, cy = sim.yOf(v);
        if (sim.state == Sim.PLAY || sim.state == Sim.CLEAR) {
            float scale = 1f;
            if (sim.state == Sim.PLAY && appear > 0f) scale = 1f + appear * 0.5f;
            if (sim.state == Sim.CLEAR) scale = Math.max(0.2f, sim.timer / Sim.CLEAR_TIME) * 1.05f;
            drawGlowDot(c, cxA, cy, colA, scale);
            drawGlowDot(c, cxB, cy, colB, scale);
        }

        for (int i = 0; i < pn; i++) {
            float a = plife[i] / pmax[i];
            int col = pcol[i];
            pFill.setColor((col & 0x00FFFFFF) | ((int) (a * 200) << 24));
            c.drawCircle(pxs[i], pys[i], sim.r * 0.16f * (0.4f + a), pFill);
        }
    }

    private void drawDoor(Canvas c, float x, float halfPx, int col, Levels.Lv lv) {
        float y0 = sim.yOf(Levels.LVH);
        float h = sim.fieldH * 0.13f;
        boolean near = Math.abs(sim.u - lv.doorU) <= lv.doorHalf;
        int base = near ? 0x8A : 0x40;
        int rgb = col & 0x00FFFFFF;
        int bands = 7;
        float bh = h / bands;
        for (int i = 0; i < bands; i++) {
            float f = 1f - i / (float) bands;
            pFill.setColor(((int) (base * f * f) << 24) | rgb);
            rTmp.set(x - halfPx, y0 + i * bh, x + halfPx, y0 + (i + 1) * bh);
            c.drawRect(rTmp, pFill);
        }
        pStroke.setColor(((near ? 0xDD : 0x77) << 24) | rgb);
        pStroke.setStrokeWidth(near ? 4f : 3f);
        c.drawLine(x - halfPx, y0, x + halfPx, y0, pStroke);
        pStroke.setStrokeWidth(3f);
    }

    private void drawObs(Canvas c, Levels.Ob[] arr, float side) {
        for (int i = 0; i < arr.length; i++) {
            Levels.Ob o = arr[i];
            if (o.kind == 6) continue;                        // rising floor drawn once, in drawChase
            if (o.kind == 5 && sim.hasKey) continue;          // barrier opens once the key is taken
            float ou = o.u, ov = o.v;
            boolean open = false;
            if (o.kind == 1) ou += o.amp * (float) Math.sin(6.2831853 * sim.time / o.period + o.phase);
            else if (o.kind == 2) ov += o.amp * (float) Math.sin(6.2831853 * sim.time / o.period + o.phase);
            else if (o.kind == 3) open = (float) Math.sin(6.2831853 * sim.time / o.period + o.phase) <= 0.30f;

            if (o.kind == 4) {
                float th = o.phase + 6.2831853f * sim.time / o.period;
                float bl = o.w * sim.halfW, th2 = o.h * sim.halfW;
                int id = c.save();
                if (side < 0) { c.translate(axis, 0); c.scale(-1f, 1f); c.translate(-axis, 0); }
                c.translate(axis + ou * sim.halfW, sim.yOf(ov));
                c.rotate((float) Math.toDegrees(th));
                rTmp.set(0, -th2 * 0.5f, bl, th2 * 0.5f);
                pFill.setColor(0xFF1B2230);
                c.drawRoundRect(rTmp, th2 * 0.5f, th2 * 0.5f, pFill);
                pStroke.setColor(0xFF3B4A63);
                c.drawRoundRect(rTmp, th2 * 0.5f, th2 * 0.5f, pStroke);
                pFill.setColor(0xFF3B4A63);
                c.drawCircle(0f, 0f, th2 * 0.9f, pFill);
                c.restoreToCount(id);
                continue;
            }

            float cxp = axis + side * ou * sim.halfW;
            float cyp = sim.yOf(ov);
            float hw = o.w * sim.halfW * 0.5f;
            float hh = o.h * sim.fieldH * 0.5f;
            rTmp.set(cxp - hw, cyp - hh, cxp + hw, cyp + hh);
            float rad = Math.min(hw, hh) * 0.55f;
            if (open) {
                pStroke.setColor(0x30FF6FA5); pStroke.setStrokeWidth(2f);
                c.drawRoundRect(rTmp, rad, rad, pStroke);
                pStroke.setStrokeWidth(3f);
            } else if (o.kind == 5) {
                pFill.setColor(0x33FFC94A);
                c.drawRoundRect(rTmp, rad, rad, pFill);
                pStroke.setColor(0xFFFFC94A);
                pStroke.setStrokeWidth(3.5f);
                c.drawRoundRect(rTmp, rad, rad, pStroke);
                pStroke.setStrokeWidth(3f);
            } else {
                pFill.setColor(0xFF1B2230);
                c.drawRoundRect(rTmp, rad, rad, pFill);
                pStroke.setColor(0xFF3B4A63);
                c.drawRoundRect(rTmp, rad, rad, pStroke);
            }
        }
    }

    /** Rising floor: a hot band that never stops, drawn once across the whole width. */
    private void drawChase(Canvas c) {
        float y = sim.yOf(sim.chaseV);
        if (y < sim.topPad - 40f || y > H + 40f) return;
        float band = sim.fieldH * 0.16f;
        pFill.setColor(0x33FF3D5A);
        c.drawRect(0, y - band, W, y, pFill);
        pFill.setColor(0x66FF3D5A);
        c.drawRect(0, y - band * 0.35f, W, y, pFill);
        pStroke.setColor(0xFFFF3D5A);
        pStroke.setStrokeWidth(5f);
        c.drawLine(0, y, W, y, pStroke);
        pStroke.setStrokeWidth(3f);
    }

    /** Key and shards: the key opens the gold barrier, shards are the risky collectible. */
    private void drawPickups(Canvas c, Levels.Lv lv) {
        float r = sim.r * 0.95f;
        if (lv.hasKey() && !sim.hasKey) {
            for (int side = 1; side >= -1; side -= 2) {
                float x = axis + side * lv.keyU * sim.halfW, y = sim.yOf(lv.keyV);
                if (y < sim.topPad - 40f || y > H + 40f) continue;
                float pulse = 1f + 0.08f * (float) Math.sin(sim.time * 5.0);
                pFill.setColor(0x33FFC94A);
                c.drawCircle(x, y, r * 1.9f * pulse, pFill);
                pStroke.setColor(GOLD);
                pStroke.setStrokeWidth(4f);
                c.drawCircle(x - r * 0.35f, y, r * 0.62f, pStroke);
                c.drawLine(x + r * 0.2f, y, x + r * 1.15f, y, pStroke);
                c.drawLine(x + r * 1.15f, y, x + r * 1.15f, y + r * 0.5f, pStroke);
                c.drawLine(x + r * 0.72f, y, x + r * 0.72f, y + r * 0.38f, pStroke);
                pStroke.setStrokeWidth(3f);
            }
        }
        for (int i = 0; i < lv.shU.length; i++) {
            if ((sim.shardMask & (1 << i)) != 0) continue;
            for (int side = 1; side >= -1; side -= 2) {
                float x = axis + side * lv.shU[i] * sim.halfW, y = sim.yOf(lv.shV[i]);
                if (y < sim.topPad - 40f || y > H + 40f) continue;
                float pulse = 1f + 0.12f * (float) Math.sin(sim.time * 6.0 + i);
                pFill.setColor(0x22FFFFFF);
                c.drawCircle(x, y, r * 1.7f * pulse, pFill);
                pPath.reset();
                pPath.moveTo(x, y - r * 0.75f);
                pPath.lineTo(x + r * 0.62f, y);
                pPath.lineTo(x, y + r * 0.75f);
                pPath.lineTo(x - r * 0.62f, y);
                pPath.close();
                pFill.setColor(0xE6EAF6FF);
                c.drawPath(pPath, pFill);
                pStroke.setColor(0xFF7FD8FF);
                pStroke.setStrokeWidth(2.5f);
                c.drawPath(pPath, pStroke);
                pStroke.setStrokeWidth(3f);
            }
        }
    }

    private void drawPause(Canvas c) {
        dim(c);
        text(c, "متوقف", axis, H * 0.330f, W * 0.070f, TXT, Paint.Align.CENTER);
        button(c, bResume, "تابع", 0, 1);
        button(c, bRestart, "أعد المستوى", 1, 2);
        button(c, bPauseMenu, "القائمة", 1, 3);
    }

    private void drawClear(Canvas c) {
        dim(c);
        text(c, "أحسنت", axis, H * 0.320f, W * 0.085f, TXT, Paint.Align.CENTER);
        text(c, "المستوى " + ar(sim.level + 1) + " من " + ar(Levels.ALL.length), axis, H * 0.378f, W * 0.040f, TXT_DIM, Paint.Align.CENTER);

        if (taMode) {
            text(c, "وقتك " + fmt(clearTime) + " ث", axis, H * 0.440f, W * 0.052f, colA, Paint.Align.CENTER);
            if (clearBest) text(c, "أفضل وقت جديد", axis, H * 0.487f, W * 0.036f, GOLD, Paint.Align.CENTER);
            else text(c, "أفضل " + fmt(prog.best[sim.level]) + " ث", axis, H * 0.487f, W * 0.036f, TXT_DIM, Paint.Align.CENTER);
            int m = prog.medal(sim.level);
            if (m > 0) star(c, axis, H * 0.530f, W * 0.030f, medalColor(m));
        } else if (clearNote != null) {
            text(c, clearNote, axis, H * 0.455f, W * 0.044f, colA, Paint.Align.CENTER);
        }
        button(c, bNext, "التالي", 0, 80);
        button(c, bToMenu, "القائمة", 1, 81);
    }

    private void drawWorld(Canvas c) {
        dim(c);
        int w = Math.max(0, Math.min(Levels.WORLD_NAMES.length - 1, worldDone));
        text(c, "خلصت العالم " + ar(w + 1), axis, H * 0.300f, W * 0.062f, TXT, Paint.Align.CENTER);
        text(c, Levels.WORLD_NAMES[w], axis, H * 0.360f, W * 0.090f, colA, Paint.Align.CENTER);
        int nw = w + 1;
        if (nw < Levels.WORLD_NAMES.length) {
            text(c, "التالي: " + Levels.WORLD_NAMES[nw], axis, H * 0.430f, W * 0.042f, TXT_DIM, Paint.Align.CENTER);
            text(c, Levels.WORLD_NOTES[nw], axis, H * 0.475f, W * 0.036f, TXT_DIM, Paint.Align.CENTER);
        } else {
            text(c, "خلصت كل العوالم", axis, H * 0.430f, W * 0.042f, TXT_DIM, Paint.Align.CENTER);
        }
        button(c, bNext, "التالي", 0, 82);
        button(c, bToMenu, "القائمة", 1, 83);
    }

    private void drawEnd(Canvas c) {
        dim(c);
        text(c, "خلصت توأم", axis, H * 0.270f, W * 0.090f, TXT, Paint.Align.CENTER);
        text(c, "٥٠ مستوى و٥ عوالم", axis, H * 0.330f, W * 0.040f, TXT_DIM, Paint.Align.CENTER);

        int gold = prog.medals(3), silver = prog.medals(2), any = prog.medals(1);
        float y = H * 0.400f;
        star(c, axis - W * 0.20f, y, W * 0.026f, GOLD);
        text(c, ar(gold), axis - W * 0.20f, y + H * 0.055f, W * 0.050f, TXT, Paint.Align.CENTER);
        star(c, axis, y, W * 0.026f, SILVER);
        text(c, ar(silver), axis, y + H * 0.055f, W * 0.050f, TXT, Paint.Align.CENTER);
        star(c, axis + W * 0.20f, y, W * 0.026f, BRONZE);
        text(c, ar(any), axis + W * 0.20f, y + H * 0.055f, W * 0.050f, TXT, Paint.Align.CENTER);

        text(c, "المراحل المكتملة " + ar(prog.clearedCount()) + " من " + ar(Levels.ALL.length),
                axis, H * 0.510f, W * 0.036f, TXT_DIM, Paint.Align.CENTER);
        button(c, bNext, "القائمة", 0, 84);
        text(c, "تقدر تعيد أي مستوى ضد الساعة", axis, H * 0.700f, W * 0.032f, TXT_DIM, Paint.Align.CENTER);
    }

    private void drawReset(Canvas c) {
        dim(c);
        text(c, "تصفير كل التقدم؟", axis, H * 0.430f, W * 0.055f, TXT, Paint.Align.CENTER);
        text(c, "رح تخسر المراحل والأوقات والميداليات", axis, H * 0.478f, W * 0.034f, TXT_DIM, Paint.Align.CENTER);
        button(c, bYes, "نعم، صفّر", 3, 90);
        button(c, bNo, "إلغاء", 1, 91);
    }
}
