package app.novyra.tawam;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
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

    private static final int BG = 0xFF0A0C11;
    private static final int COL_A = 0xFF25E3D3;   // right character, follows the finger
    private static final int COL_B = 0xFFFF3D8B;   // left character, mirrors it

    private final SurfaceHolder holder;
    private Thread thread;
    private volatile boolean running;

    private int W = 1080, H = 1920;
    private float axis;

    private final Sim sim = new Sim();
    private float appear = 1f, dieFlash = 0f, levelIn = 0f, hint = 1f;
    private boolean touched = false;
    private float lastX, lastY;
    private boolean dragging = false;

    private Sfx sfx;
    private Vibrator vib;

    private static final int PMAX = 200;
    private final float[] pxs = new float[PMAX], pys = new float[PMAX];
    private final float[] pvxs = new float[PMAX], pvys = new float[PMAX];
    private final float[] plife = new float[PMAX], pmax = new float[PMAX];
    private final int[] pcol = new int[PMAX];
    private int pn = 0;

    private final Paint pOb = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint pObStroke = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint pGhost = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint pWall = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint pAxis = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint pChar = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint pGlow = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint pText = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint pFill = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final RectF rect = new RectF();
    private final RectF rect2 = new RectF();
    private Shader glowA, glowB;

    private static final char[] AR = {'\u0660','\u0661','\u0662','\u0663','\u0664','\u0665','\u0666','\u0667','\u0668','\u0669'};

    public GameView(Context c) {
        super(c);
        holder = getHolder();
        holder.addCallback(this);
        setFocusable(true);
        setKeepScreenOn(true);
        pOb.setStyle(Paint.Style.FILL);
        pOb.setColor(0xFF1B2230);
        pObStroke.setStyle(Paint.Style.STROKE);
        pObStroke.setStrokeWidth(2.5f);
        pObStroke.setColor(0xFF3B4A63);
        pGhost.setStyle(Paint.Style.STROKE);
        pGhost.setStrokeWidth(2f);
        pWall.setStyle(Paint.Style.STROKE);
        pWall.setStrokeWidth(3f);
        pWall.setStrokeCap(Paint.Cap.ROUND);
        pWall.setColor(0x55FFFFFF);
        pAxis.setStrokeWidth(1.5f);
        pAxis.setColor(0x12FFFFFF);
        pChar.setStyle(Paint.Style.FILL);
        pGlow.setStyle(Paint.Style.FILL);
        pFill.setStyle(Paint.Style.FILL);
        pText.setColor(0x77FFFFFF);
        pText.setTextAlign(Paint.Align.CENTER);
        try { sfx = new Sfx(c); } catch (Throwable t) { sfx = null; }
        try { vib = (Vibrator) c.getSystemService(Context.VIBRATOR_SERVICE); } catch (Throwable t) { vib = null; }
    }

    public void start() {
        if (thread == null) {
            running = true;
            thread = new Thread(this, "tawam");
            thread.start();
        }
    }

    public void stop() {
        running = false;
        Thread t = thread;
        thread = null;
        if (t != null) { try { t.join(400); } catch (InterruptedException e) { } }
    }

    private boolean isCurrentThread() { return Thread.currentThread() == thread; }

    @Override public void surfaceCreated(SurfaceHolder h) {
        if (getWidth() > 0) layout(getWidth(), getHeight());
        start();
    }
    @Override public void surfaceChanged(SurfaceHolder h, int f, int w, int hh) { layout(w, hh); }
    @Override public void surfaceDestroyed(SurfaceHolder h) { stop(); }

    private void layout(int w, int h) {
        W = w; H = h;
        axis = W * 0.5f;
        sim.layout(W, H);
        pText.setTextSize(W * 0.038f);
        glowA = new RadialGradient(0f, 0f, sim.r * 3.0f, (COL_A & 0x00FFFFFF) | 0x7A000000, COL_A & 0x00FFFFFF, Shader.TileMode.CLAMP);
        glowB = new RadialGradient(0f, 0f, sim.r * 3.0f, (COL_B & 0x00FFFFFF) | 0x7A000000, COL_B & 0x00FFFFFF, Shader.TileMode.CLAMP);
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
        if (dieFlash > 0) dieFlash = Math.max(0f, dieFlash - dt * 4.5f);
        if (appear > 0) appear = Math.max(0f, appear - dt * 4.0f);
        levelIn += dt;
        if (hint > 0 && (touched || levelIn > 2.4f)) hint = Math.max(0f, hint - dt * 1.5f);

        int before = sim.level;
        int beforeState = sim.state;
        sim.step(dt);

        if (sim.event == Sim.EV_DIE) {
            dieFlash = 1f;
            burst(axis + sim.u * sim.halfW, sim.yOf(sim.v), COL_A, 16, 0.55f);
            burst(axis - sim.u * sim.halfW, sim.yOf(sim.v), COL_B, 16, 0.55f);
            buzz(22);
            if (sfx != null) sfx.die();
        } else if (sim.event == Sim.EV_CLEAR) {
            Levels.Lv lv = Levels.ALL[sim.level];
            burst(axis + lv.doorU * sim.halfW, sim.topPad, COL_A, 22, 0.7f);
            burst(axis - lv.doorU * sim.halfW, sim.topPad, COL_B, 22, 0.7f);
            buzzClear();
            if (sfx != null) sfx.clear();
        }
        if (beforeState == Sim.DIE && sim.state == Sim.PLAY) appear = 1f;
        if (sim.level != before) { levelIn = 0f; appear = 1f; pn = 0; }
        updateParticles(dt);
    }

    @Override
    public boolean onTouchEvent(MotionEvent e) {
        switch (e.getActionMasked()) {
            case MotionEvent.ACTION_DOWN:
                touched = true;
                dragging = true;
                lastX = e.getX(); lastY = e.getY();
                sim.nudgeRetry();
                return true;
            case MotionEvent.ACTION_MOVE:
                if (!dragging) return true;
                float x = e.getX(), y = e.getY();
                sim.drag(x - lastX, y - lastY);
                lastX = x; lastY = y;
                return true;
            case MotionEvent.ACTION_UP:
            case MotionEvent.ACTION_CANCEL:
                dragging = false;
                return true;
        }
        return super.onTouchEvent(e);
    }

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

    private void render(Canvas c) {
        c.drawColor(BG);
        Levels.Lv lv = Levels.ALL[sim.level];
        float halfW = sim.halfW, fieldH = sim.fieldH, topPad = sim.topPad, r = sim.r;
        float u = sim.u, v = sim.v;

        c.drawLine(axis, topPad, axis, H, pAxis);

        float dIn = lv.doorU - lv.doorHalf, dOut = lv.doorU + lv.doorHalf;
        float ax1 = axis + dIn * halfW, ax2 = axis + dOut * halfW;
        float bx1 = axis - dOut * halfW, bx2 = axis - dIn * halfW;
        c.drawLine(0, topPad, bx1, topPad, pWall);
        c.drawLine(bx2, topPad, ax1, topPad, pWall);
        c.drawLine(ax2, topPad, W, topPad, pWall);

        drawDoor(c, axis + lv.doorU * halfW, lv.doorHalf * halfW, COL_A, lv);
        drawDoor(c, axis - lv.doorU * halfW, lv.doorHalf * halfW, COL_B, lv);

        drawObs(c, lv.a, 1f);
        drawObs(c, lv.b, -1f);

        float cxA = axis + u * halfW, cxB = axis - u * halfW, cy = sim.yOf(v);
        if (sim.state == Sim.PLAY || sim.state == Sim.CLEAR) {
            float scale = 1f;
            if (sim.state == Sim.PLAY && appear > 0f) scale = 1f + appear * 0.5f;
            if (sim.state == Sim.CLEAR) scale = Math.max(0.2f, sim.timer / Sim.CLEAR_TIME) * 1.05f;
            drawChar(c, cxA, cy, COL_A, scale);
            drawChar(c, cxB, cy, COL_B, scale);
        }

        for (int i = 0; i < pn; i++) {
            float a = plife[i] / pmax[i];
            int col = pcol[i];
            pFill.setColor((col & 0x00FFFFFF) | ((int) (a * 200) << 24));
            c.drawCircle(pxs[i], pys[i], r * 0.16f * (0.4f + a), pFill);
        }

        pText.setColor(0x77FFFFFF);
        pText.setTextSize(W * 0.038f);
        c.drawText(ar(sim.level + 1) + " / " + ar(Levels.ALL.length), axis, topPad * 0.62f, pText);

        if (hint > 0f) {
            pText.setColor(((int) (hint * 0x80) << 24) | 0x00FFFFFF);
            pText.setTextSize(W * 0.033f);
            c.drawText("اسحب بإصبعك لتحريك الاثنين", axis, H * 0.925f, pText);
            pText.setTextSize(W * 0.038f);
        }

        if (dieFlash > 0f) {
            c.drawColor(((int) (dieFlash * 0x1E) << 24) | 0x00FFFFFF);
        }
    }

    private void drawDoor(Canvas c, float x, float halfPx, int col, Levels.Lv lv) {
        float y0 = sim.topPad;
        float h = sim.fieldH * 0.13f;
        boolean near = Math.abs(sim.u - lv.doorU) <= lv.doorHalf;
        int base = near ? 0x8A : 0x40;
        int rgb = col & 0x00FFFFFF;
        int bands = 7;
        float bh = h / bands;
        for (int i = 0; i < bands; i++) {
            float f = 1f - i / (float) bands;
            pFill.setColor(((int) (base * f * f) << 24) | rgb);
            rect2.set(x - halfPx, y0 + i * bh, x + halfPx, y0 + (i + 1) * bh);
            c.drawRect(rect2, pFill);
        }
        pWall.setColor(((near ? 0xDD : 0x77) << 24) | rgb);
        pWall.setStrokeWidth(near ? 4f : 3f);
        c.drawLine(x - halfPx, y0, x + halfPx, y0, pWall);
        pWall.setStrokeWidth(3f);
        pWall.setColor(0x55FFFFFF);
    }

    private void drawObs(Canvas c, Levels.Ob[] arr, float side) {
        for (int i = 0; i < arr.length; i++) {
            Levels.Ob o = arr[i];
            float ou = o.u, ov = o.v;
            boolean open = false;
            if (o.kind == 1) ou += o.amp * (float) Math.sin(6.2831853 * sim.time / o.period + o.phase);
            else if (o.kind == 2) ov += o.amp * (float) Math.sin(6.2831853 * sim.time / o.period + o.phase);
            else if (o.kind == 3) open = (float) Math.sin(6.2831853 * sim.time / o.period + o.phase) <= 0f;
            float cxp = axis + side * ou * sim.halfW;
            float cyp = sim.yOf(ov);
            float hw = o.w * sim.halfW * 0.5f;
            float hh = o.h * sim.fieldH * 0.5f;
            rect.set(cxp - hw, cyp - hh, cxp + hw, cyp + hh);
            float rad = Math.min(hw, hh) * 0.55f;
            if (open) {
                pGhost.setColor(0x30FF6FA5);
                c.drawRoundRect(rect, rad, rad, pGhost);
            } else {
                c.drawRoundRect(rect, rad, rad, pOb);
                c.drawRoundRect(rect, rad, rad, pObStroke);
            }
        }
    }

    private void drawChar(Canvas c, float x, float y, int col, float scale) {
        float rr = sim.r * scale;
        int id = c.save();
        c.translate(x, y);
        pGlow.setShader(col == COL_A ? glowA : glowB);
        c.drawCircle(0f, 0f, rr * 3.0f, pGlow);
        pGlow.setShader(null);
        pChar.setColor(col);
        c.drawCircle(0f, 0f, rr, pChar);
        pChar.setColor(0x33FFFFFF);
        c.drawCircle(-rr * 0.28f, -rr * 0.30f, rr * 0.34f, pChar);
        c.restoreToCount(id);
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
}
