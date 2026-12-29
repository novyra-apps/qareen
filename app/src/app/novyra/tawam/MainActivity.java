package app.novyra.tawam;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.os.Build;
import android.os.Bundle;
import android.view.View;
import android.view.WindowManager;
import android.widget.FrameLayout;

public class MainActivity extends Activity {

    /** Where the last crash was written, in the app's own files. */
    private static final String CRASH = "crash.txt";

    private GameView view;
    private Ads ads;

    @Override protected void onCreate(Bundle b) {
        installCrashHandler();
        super.onCreate(b);
        getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
        if (Build.VERSION.SDK_INT >= 21) {
            getWindow().setStatusBarColor(0xFF05070D);
            getWindow().setNavigationBarColor(0xFF05070D);
        }
        hideBars();
        // the footer shows the version the package actually carries, never a copy of it
        try {
            Ver.NAME = getPackageManager().getPackageInfo(getPackageName(), 0).versionName;
        } catch (Throwable t) { Ver.NAME = ""; }
        view = new GameView(this);
        FrameLayout root = new FrameLayout(this);
        root.addView(view, new FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT));
        setContentView(root);
        if (AdsCfg.ENABLED) {
            ads = new Ads(this, root);
            view.ads = ads;
        }
        showLastCrash();
    }

    /** Any uncaught exception is written to a file before the process goes, so the next launch can
     *  show what happened. Nothing here may throw: it runs while the app is already falling over. */
    private void installCrashHandler() {
        try {
            final Thread.UncaughtExceptionHandler prev = Thread.getDefaultUncaughtExceptionHandler();
            Thread.setDefaultUncaughtExceptionHandler(new Thread.UncaughtExceptionHandler() {
                public void uncaughtException(Thread t, Throwable e) {
                    try {
                        java.io.StringWriter sw = new java.io.StringWriter();
                        e.printStackTrace(new java.io.PrintWriter(sw));
                        java.io.FileOutputStream f = openFileOutput(CRASH, Context.MODE_PRIVATE);
                        f.write((t.getName() + "\n" + sw.toString()).getBytes("UTF-8"));
                        f.close();
                    } catch (Throwable ignored) { }
                    if (prev != null) prev.uncaughtException(t, e);
                }
            });
        } catch (Throwable ignored) { }
    }

    /** The trace of the last crash, with a button that copies it, then the file is cleared. */
    private void showLastCrash() {
        try {
            java.io.File f = new java.io.File(getFilesDir(), CRASH);
            if (!f.exists()) return;
            java.io.FileInputStream in = new java.io.FileInputStream(f);
            byte[] buf = new byte[(int) f.length()];
            int n = in.read(buf);
            in.close();
            f.delete();
            if (n <= 0) return;
            final String body = new String(buf, 0, n, "UTF-8");
            new AlertDialog.Builder(this)
                    .setTitle("انهار التطبيق آخر مرة")
                    .setMessage(body)
                    .setPositiveButton("انسخ", new android.content.DialogInterface.OnClickListener() {
                        public void onClick(android.content.DialogInterface d, int w) { copyCrash(body); }
                    })
                    .setNegativeButton("تمام", null)
                    .show();
        } catch (Throwable ignored) { }
    }

    private void copyCrash(String body) {
        try {
            ClipboardManager cm = (ClipboardManager) getSystemService(Context.CLIPBOARD_SERVICE);
            cm.setPrimaryClip(ClipData.newPlainText("crash", body));
        } catch (Throwable ignored) { }
    }

    private void hideBars() {
        View d = getWindow().getDecorView();
        d.setSystemUiVisibility(View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY
                | View.SYSTEM_UI_FLAG_FULLSCREEN
                | View.SYSTEM_UI_FLAG_HIDE_NAVIGATION
                | View.SYSTEM_UI_FLAG_LAYOUT_STABLE
                | View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN
                | View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION);
    }

    @Override public void onWindowFocusChanged(boolean has) {
        super.onWindowFocusChanged(has);
        if (has) hideBars();
    }

    @Override protected void onPause() {
        super.onPause();
        if (view != null) view.pauseApp();
    }

    /** onPause is not enough on its own: an activity can be stopped without being destroyed, and
     *  the render thread (and the music it drives) has to be off for the whole of that time. */
    @Override protected void onStop() {
        super.onStop();
        if (view != null) view.pauseApp();
    }

    @Override protected void onDestroy() {
        if (view != null) view.destroy();
        if (ads != null) ads.destroy();
        super.onDestroy();
    }

    @Override protected void onResume() {
        super.onResume();
        if (view != null) view.resumeApp();
    }


    @Override public void onBackPressed() {
        if (view == null || !view.back()) super.onBackPressed();
    }
}
