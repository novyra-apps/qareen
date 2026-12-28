package app.novyra.tawam;

/** Every tappable thing has an id; layout places it, the renderer draws it, the app reacts to it. */
final class Hot {
    static final int NONE = 0;

    static final int HERO = 1, TILE_MAP = 2, TILE_CHAL = 3, TILE_SET = 4, TILE_HELP = 5, DAILY = 6, TWINS = 7;

    static final int BACK = 10, PAUSE = 11, RESUME = 12, RESTART = 13, MENU = 14, NEXT = 15, MAP_BTN = 16, RETRY = 17;
    static final int RETRY_NOW = 18;   // the one-tap retry inside the play field
    static final int REWARD_NOW = 19;  // watch a rewarded ad for a shielded retry

    static final int WORLD0 = 20;      // +0..4 world chips
    static final int NODE0 = 30;       // +0..9 level nodes

    static final int START = 40, CLOSE = 41;

    static final int SOUND = 50, HAPTICS = 51;
    static final int THEME0 = 60;      // +0..6 theme swatches
    static final int RESET = 70, RESET_YES = 71, RESET_NO = 72, ABOUT = 73;

    static final int CHAL0 = 80;       // +0..2 daily, +3 weekly

    static final int SKIN_BTN = 75;    // the cosmetics row in settings
    static final int CTL_DRAG = 76, CTL_STICK = 77;   // the two touch schemes, in settings
    static final int SENS0 = 96;       // +0..2 the stick's reach: calm, medium, sharp
    static final int SKIN0 = 90;       // +0..5 the twins' shapes
    static final int MODE0 = 100;      // +0..2 the play styles (normal, race, dark)

    private Hot() { }
}
