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
import com.google.android.gms.ads.rewarded.RewardItem;
import com.google.android.gms.ads.rewarded.RewardedAd;
import com.google.android.gms.ads.rewarded.RewardedAdLoadCallback;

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
    private RewardedAd reward;
    private boolean bannerWanted;
    private boolean loadingFull, loadingReward;
    /** Set when the player finished a rewarded ad: the shell turns it into the reward. */
    volatile boolean rewardEarned;
    /** True while a full-screen ad is in front: the game holds still behind it. */
    volatile boolean holding;
    /** The activity is gone. A load callback or a queued view change can still arrive after that,
     *  and touching a view or a destroyed AdView then takes the app down on the way out. */
    private volatile boolean destroyed;

    Ads(Activity a, FrameLayout r) {
        act = a;
        root = r;
        try {
            MobileAds.initialize(act);
        } catch (Throwable t) { }
        preloadFull();
        preloadReward();
    }

    /** Called from the render thread. Never touches a View directly. */
    void tick(boolean wantBanner) {
        if (destroyed) return;
        if (wantBanner != bannerWanted) {
            bannerWanted = wantBanner;
            act.runOnUiThread(new Runnable() { public void run() { applyBanner(); } });
        }
    }

    /** The rewarded ad the player asked for by tapping the pill. Never shown on its own. */
    void showRewarded() {
        if (destroyed) return;
        act.runOnUiThread(new Runnable() {
            public void run() {
                if (destroyed) return;
                try {
                    if (reward == null) { AdsCfg.rewardShowing = false; preloadReward(); return; }
                    final RewardedAd ad = reward;
                    reward = null;
                    AdsCfg.rewardReady = false;
                    AdsCfg.rewardShowing = true;
                    holding = true;
                    ad.setFullScreenContentCallback(new com.google.android.gms.ads.FullScreenContentCallback() {
                        @Override public void onAdDismissedFullScreenContent() { holding = false; AdsCfg.rewardShowing = false; preloadReward(); }
                        @Override public void onAdFailedToShowFullScreenContent(com.google.android.gms.ads.AdError e) {
                            holding = false;
                            AdsCfg.rewardShowing = false;
                            preloadReward();
                        }
                    });
                    ad.show(act, new com.google.android.gms.ads.OnUserEarnedRewardListener() {
                        @Override public void onUserEarnedReward(RewardItem item) { rewardEarned = true; }
                    });
                } catch (Throwable t) { holding = false; AdsCfg.rewardShowing = false; }
            }
        });
    }

    private void preloadReward() {
        if (destroyed || reward != null || loadingReward) return;
        loadingReward = true;
        try {
            RewardedAd.load(act, AdsCfg.REWARDED_ID, new AdRequest.Builder().build(),
                    new RewardedAdLoadCallback() {
                        @Override public void onAdLoaded(RewardedAd ad) {
                            if (destroyed) return;
                            reward = ad;
                            loadingReward = false;
                            AdsCfg.rewardReady = true;
                        }
                        @Override public void onAdFailedToLoad(LoadAdError e) {
                            if (destroyed) return;
                            reward = null;
                            loadingReward = false;
                            AdsCfg.rewardReady = false;
                        }
                    });
        } catch (Throwable t) { loadingReward = false; }
    }

    private void applyBanner() {
        if (destroyed) return;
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
        if (destroyed || full != null || loadingFull) return;
        loadingFull = true;
        try {
            InterstitialAd.load(act, INTERSTITIAL_ID, new AdRequest.Builder().build(),
                    new InterstitialAdLoadCallback() {
                        @Override public void onAdLoaded(InterstitialAd ad) { if (destroyed) return; full = ad; loadingFull = false; }
                        @Override public void onAdFailedToLoad(LoadAdError e) { if (destroyed) return; full = null; loadingFull = false; }
                    });
        } catch (Throwable t) { loadingFull = false; }
    }

    void showInterstitial() {
        if (destroyed) return;
        act.runOnUiThread(new Runnable() {
            public void run() {
                if (destroyed) return;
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
                } catch (Throwable t) { holding = false; AdsCfg.rewardShowing = false; }
            }
        });
    }

    /** The activity is on its way out: stop touching views, release the banner and drop the loaded
     *  ads. Anything that arrives after this is ignored instead of reaching a dead activity. */
    void destroy() {
        destroyed = true;
        holding = false;
        AdsCfg.rewardShowing = false;
        AdsCfg.rewardReady = false;
        try {
            if (banner != null) {
                root.removeView(banner);
                banner.destroy();
            }
        } catch (Throwable t) { }
        banner = null;
        full = null;
        reward = null;
    }
}
