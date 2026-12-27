package app.novyra.tawam;

/** The ad switch and unit ids, with no Android imports, so the desktop preview and the test
 *  suites compile and run without the ads SDK on the classpath. */
final class AdsCfg {
    private AdsCfg() { }

    static final boolean ENABLED = true;
    /** Google's own sample banner unit: serves a test creative, earns nothing, needs no account. */
    static final String BANNER_ID = "ca-app-pub-3940256099942544/6300978111";
    /** Google's own sample interstitial unit. */
    static final String INTERSTITIAL_ID = "ca-app-pub-3940256099942544/1033173712";
    /** A full-screen ad after this many cleared levels, never on a death and never over a card. */
    static final int EVERY_CLEARS = 5;
    /** Google's sample rewarded unit: the player watches it to earn a shielded retry. */
    static final String REWARDED_ID = "ca-app-pub-3940256099942544/5224354917";
    /** How much of the screen height the in-play banner owns, so the field never runs under it. */
    static final float PLAY_INSET = 0.072f;
    /** Set by the shell when a rewarded ad is loaded and ready to show. */
    static volatile boolean rewardReady = false;
    /** True while a full-screen ad is in front, so the game knows the tap did something. */
    static volatile boolean rewardShowing = false;
}
