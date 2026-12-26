package app.novyra.tawam;

/** One new rule every five levels, so the play never settles for long. The level data is
 *  untouched: a mechanic is a modifier on top of the level the player already knows. */
final class Mechanic {

    static final int NONE = 0, DOOR = 1, WALL = 2, SWAP = 3;

    private Mechanic() { }

    /** Levels 1-5 teach the plain game. From level 6 the rules change every five levels:
     *  a moving door, then a wall that appears, then the twins trading roles, and round again
     *  a little harder each time the cycle comes back. */
    static int of(int lvl) {
        if (lvl < 5) return NONE;
        return 1 + ((lvl - 5) / 5) % 3;
    }

    /** 0 on the first pass through the cycle, 1 and 2 when it comes round again. */
    static int tier(int lvl) {
        if (lvl < 5) return 0;
        return Math.min(2, (lvl - 5) / 15);
    }

    static String title(int m) {
        if (m == DOOR) return "باب متحرك";
        if (m == WALL) return "جدار يظهر";
        if (m == SWAP) return "تبديل الأدوار";
        return "";
    }

    /** The one line a hazard kind gets the first time it shows up, and only that once. */
    static String obsLine(int kind) {
        if (kind == 2) return "الحاجز الوردي بيطلع وينزل: عدّ إيقاعه";
        if (kind == 3) return "البوابة اللي بتومض بتفتح وتقفل: امرق وهي فاتحة";
        if (kind == 4) return "الشفرات بتلف: خليك بعيد عن طرفها";
        if (kind == 5) return "الحاجز الذهبي ما بيفتح غير بالمفتاح";
        return "";
    }

    /** The single line shown the first time the mechanic appears. There is no other tutorial. */
    static String line(int m) {
        if (m == DOOR) return "الباب بيتحرك: الحقو قبل ما يبعد";
        if (m == WALL) return "جدار بيطلع فجأة: استنى اللحظة الصح";
        if (m == SWAP) return "التوأم بيتبادلوا: سحبك بينعكس";
        return "";
    }
}
