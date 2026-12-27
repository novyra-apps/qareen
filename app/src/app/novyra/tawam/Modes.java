package app.novyra.tawam;

/** The play styles a level can be run in. Same levels, different pressure. */
final class Modes {
    private Modes() { }

    static final int NORMAL = 0, RACE = 1, DARK = 2;

    static String name(int m) {
        if (m == RACE) return "سباق";
        if (m == DARK) return "ظلام";
        return "عادي";
    }

    static String note(int m) {
        if (m == RACE) return "الوقت بيقتل: إذا خلص هدف الوقت بتموت";
        if (m == DARK) return "بتشوف حواليك بس";
        return "اللعبة كما هي";
    }
}
