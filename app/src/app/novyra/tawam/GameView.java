package app.novyra.tawam;

import android.content.Context;
import android.os.Build;
import android.os.VibrationEffect;
import android.os.Vibrator;
import android.view.MotionEvent;
import android.view.SurfaceHolder;
import android.view.SurfaceView;

/** Android shell: a render thread, touch forwarding and the sound/vibration output.
 *  All game rules and all drawing live in App and Renderer. */
public class GameView extends SurfaceView implements SurfaceHolder.Callback, Runnable {

    private final SurfaceHolder holder;
    private final App app = new App();
    private final Prefs prefs;
    private Sfx sfx;
    private Music music;
    /** True while a full-screen ad is in front and the music has already been cut for it. */
    private boolean musicHeld;
    private Vibrator vib;
    private Thread thread;
    private volatile boolean running;
    private volatile boolean paused;
    private AndroidGfx gfx;
    private android.graphics.Bitmap bgBmp;
    private android.graphics.Canvas bgCanvas;
    private AndroidGfx bgGfx;
    private long bgKey = Long.MIN_VALUE;
    /** Set by the activity when ads are in the build. */
    Ads ads;
    /** Frame cost of the last 300 frames on the drawing thread, and when to log the next summary. */
    private final long[] ft = new long[300];
    private int ftN, ftI;
    private long ftNextLog;

    public GameView(Context c) {
        super(c);
        holder = getHolder();
        holder.addCallback(this);
        setFocusable(true);
        setKeepScreenOn(true);
        AndroidGfx.loadFonts(c);
        prefs = new Prefs(c);
        app.store = prefs;
        app.load(prefs.read());
        try { sfx = new Sfx(c); } catch (Throwable t) { sfx = null; }
        try { music = new Music(c); } catch (Throwable t) { music = null; }
        try { vib = (Vibrator) c.getSystemService(Context.VIBRATOR_SERVICE); } catch (Throwable t) { vib = null; }
    }

    @Override public void surfaceCreated(SurfaceHolder h) { start(); }

    @Override public void surfaceChanged(SurfaceHolder h, int format, int w, int hh) {
        app.layout(w, hh);
        app.lay.build(app.ui, w, hh);
    }

    @Override public void surfaceDestroyed(SurfaceHolder h) { stop(); }

    public void start() {
        if (thread == null) {
            running = true;
            thread = new Thread(this, "tawam");
            thread.start();
        }
    }

    public void stop() {
        if (music != null) music.silenceNow();
        running = false;
        Thread t = thread;
        thread = null;
        if (t != null) {
            try { t.join(500); } catch (InterruptedException e) { }
        }
    }

    void pauseApp() {
        paused = true;
        prefs.save(app.save());
        if (music != null) music.setPaused(true);
    }

    void resumeApp() {
        paused = false;
        if (music != null) music.setPaused(false);
    }

    /** Release the audio players; called when the activity is going away for good. */
    void destroy() { if (music != null) music.release(); }

    public boolean back() { return app.back(); }

    @Override public void run() {
        long last = System.nanoTime();
        while (running) {
            long now = System.nanoTime();
            float dt = (now - last) / 1e9f;
            last = now;
            if (dt < 0f) dt = 0f;
            if (dt > 0.05f) dt = 0.05f;
            if (ads != null) {
                // the banner lives on the home screen and inside the play screen, in the strip the
                // field leaves for it; never over a card
                boolean wantBanner = app.ui.overlay == Ui.OV_NONE
                        && (app.ui.screen == Ui.HOME || app.ui.screen == Ui.PLAY);
                ads.tick(wantBanner);
                if (app.adPending) { app.adPending = false; ads.showInterstitial(); }
                if (app.wantReward) { app.wantReward = false; ads.showRewarded(); }
                if (ads.rewardEarned) { ads.rewardEarned = false; app.rewardContinue(); }
            } else {
                app.adPending = false;
                app.wantReward = false;
            }
            boolean hold = ads != null && ads.holding;
            if (music != null && hold != musicHeld) {
                musicHeld = hold;
                // an ad covers the game: the loop has to stop now, not on the next frame, because
                // update() does not run while it is in front
                if (hold) music.silenceNow();
            }
            if (!paused && !hold) {
                app.update(dt);
                output();
                if (music != null) {
                    music.setEnabled(app.prog.sound);
                    music.setTrack(app.musicWorld());
                    music.update(dt, musicLevel());
                }
            }
            android.graphics.Canvas c = null;
            try {
                c = holder.lockCanvas();
                if (c != null) {
                    if (gfx == null) gfx = new AndroidGfx(c);
                    paintFrame(gfx, c);
                    Renderer.draw(gfx, app);
                }
            } catch (Throwable t) {
                try { Thread.sleep(8); } catch (InterruptedException e) { }
            } finally {
                if (c != null) {
                    try { holder.unlockCanvasAndPost(c); } catch (Throwable t) { }
                }
            }
            frameCost(System.nanoTime() - now);
            // hold the loop to one frame per vsync: without this the thread can spin a second frame
            // into the same refresh, which shows up as uneven motion and costs battery
            long spent = (System.nanoTime() - now) / 1000000L;
            if (spent < 16L) {
                try { Thread.sleep(16L - spent); } catch (InterruptedException e) { }
            }
        }
    }

    /** What one frame cost on the drawing thread, logged every five seconds. The UI thread never
     *  draws, so a slow frame cannot hold up a touch; these numbers say how slow the drawing gets. */
    private void frameCost(long ns) {
        ft[ftI] = ns;
        ftI = (ftI + 1) % ft.length;
        if (ftN < ft.length) ftN++;
        long nowMs = System.currentTimeMillis();
        if (nowMs < ftNextLog) return;
        ftNextLog = nowMs + 5000L;
        if (ftN <= 0) return;
        long[] a = java.util.Arrays.copyOf(ft, ftN);
        java.util.Arrays.sort(a);
        long sum = 0;
        for (long v : a) sum += v;
        int jank = 0;
        for (long v : a) if (v > 16666667L) jank++;
        android.util.Log.i("QAREEN", String.format(java.util.Locale.US,
                "frames=%d avg=%.1fms p95=%.1fms max=%.1fms jank=%d(>16.7ms)",
                a.length, sum / 1e6 / a.length, a[(int) (a.length * 0.95f) - 1] / 1e6, a[a.length - 1] / 1e6, jank));
    }

    /** Draw the static background once into a bitmap, then blit it. Everything that never moves for
     *  this screen, size, theme and progress is drawn here, so a normal frame is one bitmap plus the
     *  few things that actually animate. */
    private void paintFrame(AndroidGfx g, android.graphics.Canvas c) {
        int w = getWidth(), h = getHeight();
        if (w <= 0 || h <= 0) { app.bgCached = false; return; }
        if (bgBmp == null || bgBmp.getWidth() != w || bgBmp.getHeight() != h) {
            bgBmp = android.graphics.Bitmap.createBitmap(w, h, android.graphics.Bitmap.Config.ARGB_8888);
            bgCanvas = new android.graphics.Canvas(bgBmp);
            if (bgGfx == null) bgGfx = new AndroidGfx(bgCanvas); else bgGfx.setCanvas(bgCanvas);
            bgKey = Long.MIN_VALUE;
        }
        long key = Renderer.bgKey(app);
        if (key != bgKey) {
            Renderer.background(bgGfx, app);
            bgKey = key;
        }
        c.drawBitmap(bgBmp, 0f, 0f, null);
        app.bgCached = true;
    }

    /** Play whatever the frame asked for. */
    private void output() {
        if (app.sfx != App.SFX_NONE) {
            if (app.prog.sound && sfx != null) sfx.play(app.sfx);
            app.sfx = App.SFX_NONE;
        }
        if (app.vib != App.VIB_NONE) {
            if (app.prog.haptics) buzz(app.vib);
            app.vib = App.VIB_NONE;
        }
    }

    /** Music sits under the effects: quieter in the menus, quieter still behind a card. */
    private float musicLevel() {
        if (app.ui.overlay != Ui.OV_NONE) return 0.30f;
        return app.ui.screen == Ui.PLAY ? 0.55f : 0.42f;
    }

    private void buzz(int kind) {
        if (vib == null || !vib.hasVibrator()) return;
        try {
            if (Build.VERSION.SDK_INT >= 26) {
                if (kind == App.VIB_DIE) vib.vibrate(VibrationEffect.createOneShot(26, 90));
                else if (kind == App.VIB_CLEAR) vib.vibrate(VibrationEffect.createWaveform(new long[]{0, 12, 45, 22}, -1));
                else if (kind == App.VIB_STAR) vib.vibrate(VibrationEffect.createOneShot(10, 60));
                else if (kind == App.VIB_NEAR) vib.vibrate(VibrationEffect.createOneShot(6, 35));
                else vib.vibrate(VibrationEffect.createOneShot(8, 40));
            } else {
                if (kind == App.VIB_CLEAR) vib.vibrate(new long[]{0, 12, 45, 22}, -1);
                else vib.vibrate(kind == App.VIB_DIE ? 26 : 9);
            }
        } catch (Throwable t) { }
    }

    @Override public boolean onTouchEvent(MotionEvent e) {
        float x = e.getX(), y = e.getY();
        switch (e.getActionMasked()) {
            case MotionEvent.ACTION_DOWN:
                app.down(x, y);
                return true;
            case MotionEvent.ACTION_MOVE:
                app.move(x, y);
                return true;
            case MotionEvent.ACTION_UP:
            case MotionEvent.ACTION_CANCEL:
                app.up();
                return true;
            default:
                return true;
        }
    }
}
