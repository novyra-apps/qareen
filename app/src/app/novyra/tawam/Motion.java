package app.novyra.tawam;

/** One place for how everything moves.
 *
 *  Every transition in the game is a short, eased move with the same shape: a fast ease-out going
 *  in, a slightly quicker ease-in going out, and nothing longer than a fifth of a second. Two
 *  things come out of here rather than out of each screen: the curve, so no screen can invent its
 *  own timing, and `reduced`, so the system's "remove animations" setting can flatten every move in
 *  one place.
 */
final class Motion {

    /** The system's "remove animations" setting. The Android shell sets it from the accessibility
     *  manager and the animator duration scale; the off-device tools leave it off unless a test
     *  turns it on. */
    static boolean reduced = false;

    /** Going in: 200 ms. Coming back: 130 ms, because a dismissal that takes as long as an arrival
     *  feels like the app is thinking about it. */
    static final float IN = 0.20f, OUT = 0.13f;

    /** How far a menu screen travels as it comes in, as a fraction of the width. */
    static final float SLIDE = 0.055f;

    /** How far a sheet travels as it rises: vertical only, a fraction of the height. A sheet comes
     *  up from the bottom edge of the screen, it never comes in from the side. */
    static final float RISE = 0.16f;

    /** The content inside a sheet waits this long after the sheet starts moving, then rises the
     *  last little way on its own: a panel that is already finished when it lands reads as a
     *  screenshot rather than as a surface that arrived. */
    static final float CONTENT_DELAY = 0.05f;
    static final float CONTENT = 0.12f;
    static final float CONTENT_RISE = 0.02f;

    /** How dark the screen goes behind a sheet or a dialog. */
    static final float SCRIM = 0.48f;

    private Motion() { }

    /** The length of a move, or almost nothing when the system asks for no animation. */
    static float dur(float base) { return reduced ? 0.0001f : base; }

    static float clamp01(float k) { return k < 0f ? 0f : (k > 1f ? 1f : k); }

    /** Fast off the mark, settling into place: the curve every arrival uses. */
    static float out(float k) {
        float u = 1f - clamp01(k);
        return 1f - u * u * u;
    }

    /** The same shape backwards, for anything leaving. */
    static float in(float k) {
        float c = clamp01(k);
        return c * c;
    }

    /** Progress of a move that started `elapsed` seconds ago and lasts `base` seconds. */
    static float progress(float elapsed, float base) {
        return clamp01(elapsed / dur(base));
    }
}
