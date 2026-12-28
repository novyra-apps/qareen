package app.novyra.tawam;

/** The music has to be silent the moment the app leaves the screen or an ad covers it, not on the
 *  next frame: the render loop is what ramps the volume, and that loop is not running then. */
public class AudioTest {

    static class Fake implements MusicCore.Player {
        boolean playing;
        float vol;
        int starts, pauses, releases;
        public void start() { playing = true; starts++; }
        public void pause() { playing = false; pauses++; }
        public boolean isPlaying() { return playing; }
        public void setVolume(float l, float r) { vol = l; }
        public void setLooping(boolean b) { }
        public void release() { releases++; }
    }

    static Fake[] players;
    static int made;
    static int fails;

    static void check(String what, boolean ok, String detail) {
        if (!ok) fails++;
        System.out.println((ok ? "  PASS  " : "  FAIL  ") + what + (detail.isEmpty() ? "" : "  (" + detail + ")"));
    }

    static MusicCore fresh() {
        made = 0;
        players = new Fake[5];
        MusicCore m = new MusicCore(new MusicCore.Maker() {
            public MusicCore.Player open(int i) {
                Fake f = new Fake();
                players[made++] = f;
                return f;
            }
        });
        m.setTrack(0);
        return m;
    }

    static void playFor(MusicCore m, float seconds) {
        for (int i = 0; i < Math.round(seconds * 60f); i++) m.update(1f / 60f, 0.55f);
    }

    public static void main(String[] a) {
        System.out.println("== music: leaving the screen ==");

        MusicCore m = fresh();
        playFor(m, 2f);
        Fake p = players[0];
        check("a running track is playing and audible", p != null && p.playing && p.vol > 0.4f,
                p == null ? "no player" : String.format("vol %.2f", p.vol));

        m.setPaused(true);
        check("pausing silences the player on the spot, without waiting for a frame", !p.playing && p.vol == 0f,
                String.format("playing %s vol %.2f", p.playing, p.vol));

        // the render thread is stopped while the app is in the background: no update() at all
        check("no frame is needed for the silence", p.pauses == 1, "pauses " + p.pauses);

        m.setPaused(false);
        playFor(m, 1f);
        check("coming back starts the loop again", p.playing && p.vol > 0.4f,
                String.format("playing %s vol %.2f", p.playing, p.vol));

        System.out.println("== music: a full-screen ad ==");
        int pausesBefore = p.pauses;
        m.silenceNow();                       // what the render loop does the frame an ad takes over
        check("an ad cuts the loop immediately", !p.playing && p.vol == 0f,
                String.format("playing %s vol %.2f", p.playing, p.vol));
        playFor(m, 0.5f);                     // the game is held behind the ad: no update() runs, but if one did
        check("the ad does not leave a frame of sound behind it", p.pauses == pausesBefore + 1, "pauses " + p.pauses);

        System.out.println("== music: the sound switch ==");
        MusicCore m2 = fresh();
        playFor(m2, 2f);
        Fake q = players[0];
        m2.setEnabled(false);
        check("turning the sound off silences what is playing", !q.playing && q.vol == 0f,
                String.format("playing %s vol %.2f", q.playing, q.vol));
        playFor(m2, 1f);
        check("and it stays silent while the switch is off", !q.playing, "playing " + q.playing);
        m2.setEnabled(true);
        playFor(m2, 1f);
        check("turning it back on fades the loop in again", q.playing && q.vol > 0.4f,
                String.format("playing %s vol %.2f", q.playing, q.vol));

        System.out.println("== music: destroy ==");
        m2.release();
        check("destroy releases every player", q.releases == 1, "releases " + q.releases);

        System.out.println(fails == 0 ? "AUDIO OK" : (fails + " FAILED"));
    }
}
