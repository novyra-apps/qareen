package app.novyra.tawam;

/** How the thumb steers the pair. Two schemes, one switch in settings.
 *
 *  DRAG  — the old one: the pair follows the finger's own movement (delta), wherever it is on
 *          the field. The finger has to keep travelling, so a long climb costs a few strokes and
 *          a lift between each one.
 *  STICK — a base that never moves, sitting in the bottom band of the field. The direction and
 *          strength come from where the finger is relative to that base, so holding it still keeps
 *          the pair walking: one hold climbs a whole level, and the thumb never covers the twins.
 */
final class Ctl {
    static final int DRAG = 0, STICK = 1;

    private Ctl() { }

    static String name(int c) { return c == STICK ? "عصا" : "سحب"; }

    /** One line under the name: what the scheme actually does, in a few words. */
    static String note(int c) {
        return c == STICK ? "الإصبع تحت، والاتجاه من إزاحته" : "التوأم يمشي مع حركة الإصبع";
    }

    static int clamp(int c) { return c == STICK ? STICK : DRAG; }

    /** The stick's reach, in the player's words: calm is the longest travel, sharp the shortest. */
    static String sensName(int s) {
        return s == 0 ? "منخفضة" : (s == 2 ? "عالية" : "متوسطة");
    }
}
