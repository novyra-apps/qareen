package app.novyra.tawam;

import android.app.Activity;
import android.os.Build;
import android.os.Bundle;
import android.provider.Settings;
import android.view.View;
import android.view.WindowManager;
import android.widget.FrameLayout;

public class MainActivity extends Activity {

    private GameView view;
    private Ads ads;

    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
        if (Build.VERSION.SDK_INT >= 21) {
            getWindow().setStatusBarColor(0xFF05070D);
            getWindow().setNavigationBarColor(0xFF05070D);
        }
        hideBars();
        readMotion();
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
        readMotion();
        if (view != null) view.resumeApp();
    }

    /** The system's "remove animations" setting, read every time the game comes back to the front so
     *  a change in settings takes effect without a restart. A zero animator duration scale is what
     *  the accessibility toggle and the developer setting both write, and it is the one signal every
     *  Android version the game supports carries. */
    private void readMotion() {
        boolean off = false;
        try {
            float scale = Settings.Global.getFloat(getContentResolver(),
                    Settings.Global.ANIMATOR_DURATION_SCALE, 1f);
            if (scale == 0f) off = true;
        } catch (Throwable t) { }
        Motion.reduced = off;
    }

    @Override public void onBackPressed() {
        if (view == null || !view.back()) super.onBackPressed();
    }
}
