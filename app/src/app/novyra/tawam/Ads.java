package app.novyra.tawam;

import android.app.Activity;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.FrameLayout;

import com.google.android.gms.ads.AdRequest;
import com.google.android.gms.ads.AdSize;
import com.google.android.gms.ads.AdView;
import com.google.android.gms.ads.LoadAdError;
import com.google.android.gms.ads.MobileAds;
import com.google.android.gms.ads.interstitial.InterstitialAd;
import com.google.android.gms.ads.interstitial.InterstitialAdLoadCallback;

/** Ads, test units only.
 *
 *  The unit ids below are Google's own sample ids, which serve test creatives without an AdMob
 *  account and without earning anything. Nothing here is a placeholder drawn by the game: this is
 *  the real Google Mobile Ads SDK, loaded from the AARs in build/lib.
 *
 *  Everything is wrapped: an ad that cannot load must never take the game down with it.
 */
final class Ads {

    static final String BANNER_ID = AdsCfg.BANNER_ID;
    static final String INTERSTITIAL_ID = AdsCfg.INTERSTITIAL_ID;

    private final Activity act;
    private final FrameLayout root;
    private AdView banner;
    private InterstitialAd full;
    private boolean bannerWanted;
    private boolean loadingFull;
    /** True while a full-screen ad is in front: the game holds still behind it. */
    volatile boolean holding;

    Ads(Activity a, FrameLayout r) {
        act = a;
        root = r;
        try {
            MobileAds.initialize(act);
        } catch (Throwable t) { }
        preloadFull();
    }

    /** Called from the render thread. Never touches a View directly. */
    void tick(boolean wantBanner, boolean askFull) {
        if (wantBanner != bannerWanted) {
            bannerWanted = wantBanner;
            act.runOnUiThread(new Runnable() { public void run() { applyBanner(); } });
        }
        if (askFull) showFull();
    }

    private void applyBanner() {
        try {
            if (bannerWanted) {
                if (banner == null) {
                    banner = new AdView(act);
                    banner.setAdUnitId(BANNER_ID);
                    banner.setAdSize(AdSize.BANNER);
                    FrameLayout.LayoutParams lp = new FrameLayout.LayoutParams(
                            ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
                    lp.gravity = Gravity.BOTTOM | Gravity.CENTER_HORIZONTAL;
                    banner.setLayoutParams(lp);
                    banner.loadAd(new AdRequest.Builder().build());
                    root.addView(banner);
                }
                banner.setVisibility(View.VISIBLE);
            } else if (banner != null) {
                banner.setVisibility(View.GONE);
            }
        } catch (Throwable t) {
            if (banner != null) { try { root.removeView(banner); } catch (Throwable t2) { } banner = null; }
        }
    }

    private void preloadFull() {
        if (full != null || loadingFull) return;
        loadingFull = true;
        try {
            InterstitialAd.load(act, INTERSTITIAL_ID, new AdRequest.Builder().build(),
                    new InterstitialAdLoadCallback() {
                        @Override public void onAdLoaded(InterstitialAd ad) { full = ad; loadingFull = false; }
                        @Override public void onAdFailedToLoad(LoadAdError e) { full = null; loadingFull = false; }
                    });
        } catch (Throwable t) { loadingFull = false; }
    }

    private void showFull() {
        act.runOnUiThread(new Runnable() {
            public void run() {
                try {
                    if (full == null) { preloadFull(); return; }
                    final InterstitialAd ad = full;
                    full = null;
                    holding = true;
                    ad.setFullScreenContentCallback(new com.google.android.gms.ads.FullScreenContentCallback() {
                        @Override public void onAdDismissedFullScreenContent() { holding = false; preloadFull(); }
                        @Override public void onAdFailedToShowFullScreenContent(com.google.android.gms.ads.AdError e) {
                            holding = false;
                            preloadFull();
                        }
                    });
                    ad.show(act);
                } catch (Throwable t) { holding = false; }
            }
        });
    }
}
