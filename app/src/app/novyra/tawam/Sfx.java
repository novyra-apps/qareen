package app.novyra.tawam;

import android.content.Context;
import android.media.AudioAttributes;
import android.media.SoundPool;

final class Sfx {
    private final SoundPool pool;
    private final int dieId, clearId, tickId, unlockId;

    Sfx(Context c) {
        SoundPool.Builder b = new SoundPool.Builder();
        b.setMaxStreams(6);
        b.setAudioAttributes(new AudioAttributes.Builder()
                .setUsage(AudioAttributes.USAGE_GAME)
                .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                .build());
        pool = b.build();
        dieId = pool.load(c, R.raw.die, 1);
        clearId = pool.load(c, R.raw.clear, 1);
        tickId = pool.load(c, R.raw.tick, 1);
        unlockId = pool.load(c, R.raw.unlock, 1);
    }

    void die() { pool.play(dieId, 0.85f, 0.85f, 1, 0, 1f); }
    void clear() { pool.play(clearId, 0.8f, 0.8f, 2, 0, 1f); }
    void tick() { pool.play(tickId, 0.5f, 0.5f, 3, 0, 1f); }
    void unlock() { pool.play(unlockId, 0.85f, 0.85f, 4, 0, 1f); }
}
