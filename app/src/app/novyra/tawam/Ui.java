package app.novyra.tawam;

/** Which screen is showing, which sheet is on top of it, and what the player is looking at. */
final class Ui {

    static final int HOME = 0, MAP = 1, CHAL = 2, SET = 3, HELP = 4, PLAY = 5;
    static final int OV_NONE = 0, OV_INFO = 1, OV_PAUSE = 2, OV_CLEAR = 3, OV_WORLD = 4, OV_END = 5,
            OV_RESET = 6, OV_STUCK = 7;

    int screen = HOME, overlay = OV_NONE;
    int world = 0, level = 0, chal = -1;
    boolean chalWeekly = false;

    void reset() { overlay = OV_NONE; }
}
