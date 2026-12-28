package app.novyra.tawam;

/** The part of the music that decides what should be audible: no Android in here, so a test can
 *  drive it with stand-in players.
 *
 *  Volume is ramped in update(), which runs on the render thread. That thread does not run while
 *  the app is in the background or a full-screen ad is in front, so anything that must actually
 *  stop the sound has to reach the players here: silenceNow(). */
final class MusicCore {

    /** The slice of a media player this class needs. */
    interface Player {
        void start();
        void pause();
        boolean isPlaying();
        void setVolume(float l, float r);
        void setLooping(boolean b);
        void release();
    }

    interface Maker { Player open(int index); }

    static final int TRACKS = 5;
    /** How fast one track fades out and the next fades in, in volume per second. */
    static final float RAMP = 0.9f;

    private final Player[] mp = new Player[TRACKS];
    private final float[] vol = new float[TRACKS];
    private final Maker maker;
    private int want = -1;
    private boolean on = true, paused = false, broken = false;

    MusicCore(Maker m) {
        maker = m;
    }

    void setEnabled(boolean enabled) {
        on = enabled;
        if (!enabled) silenceNow();
    }

    /** True while the app is in the background. Silences on the spot, not on the next frame. */
    void setPaused(boolean p) {
        paused = p;
        if (p) silenceNow();
    }

    boolean isPaused() { return paused; }

    /** Stop every player now. Called on pause, on stop, and while a full-screen ad is in front. */
    void silenceNow() {
        for (int i = 0; i < mp.length; i++) {
            vol[i] = 0f;
            Player p = mp[i];
            if (p == null) continue;
            try {
                p.setVolume(0f, 0f);
                if (p.isPlaying()) p.pause();
            } catch (Throwable t) {
                // a player that refuses to pause must not take the frame down with it
            }
        }
    }

    void setTrack(int world) {
        if (world < 0 || world >= TRACKS) world = 0;
        if (world == want) return;
        want = world;
    }

    /** Ramp every track toward its target volume; start and stop players as they cross zero. */
    void update(float dt, float level) {
        if (broken) return;
        for (int i = 0; i < mp.length; i++) {
            float target = (on && !paused && i == want) ? level : 0f;
            float v = vol[i];
            if (v < target) v = Math.min(target, v + dt * RAMP);
            else if (v > target) v = Math.max(target, v - dt * RAMP);
            vol[i] = v;
            if (v <= 0.002f && mp[i] == null) continue;
            if (mp[i] == null) {
                if (target <= 0f) continue;
                if (!open(i)) continue;
            }
            Player p = mp[i];
            try {
                if (v > 0.002f) {
                    if (!p.isPlaying()) p.start();
                    p.setVolume(v, v);
                } else if (p.isPlaying()) {
                    p.setVolume(0f, 0f);
                    p.pause();
                }
            } catch (Throwable t) {
                // a player that refuses to start must not take the frame down with it
            }
        }
    }

    private boolean open(int i) {
        try {
            Player p = maker.open(i);
            if (p == null) { broken = true; return false; }
            p.setLooping(true);
            p.setVolume(0f, 0f);
            mp[i] = p;
            return true;
        } catch (Throwable t) {
            broken = true;
            return false;
        }
    }

    void release() {
        for (int i = 0; i < mp.length; i++) {
            if (mp[i] == null) continue;
            try { mp[i].release(); } catch (Throwable t) { }
            mp[i] = null;
            vol[i] = 0f;
        }
    }
}
