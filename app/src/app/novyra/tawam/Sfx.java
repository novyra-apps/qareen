package app.novyra.tawam;

import android.content.Context;
import android.media.AudioAttributes;
import android.media.SoundPool;

/** Short sounds through SoundPool; one id per game event. */
final class Sfx {

    private final SoundPool pool;
    private final int[] ids = new int[11];

    Sfx(Context c) {
        if (android.os.Build.VERSION.SDK_INT >= 21) {
            pool = new SoundPool.Builder()
                    .setMaxStreams(6)
                    .setAudioAttributes(new AudioAttributes.Builder()
                            .setUsage(AudioAttributes.USAGE_GAME)
                            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                            .build())
                    .build();
        } else {
            pool = new SoundPool(6, android.media.AudioManager.STREAM_MUSIC, 0);
        }
        ids[App.SFX_TAP] = pool.load(c, R.raw.tap, 1);
        ids[App.SFX_DIE] = pool.load(c, R.raw.die, 1);
        ids[App.SFX_CLEAR] = pool.load(c, R.raw.clear, 1);
        ids[App.SFX_SHARD] = pool.load(c, R.raw.shard, 1);
        ids[App.SFX_KEY] = pool.load(c, R.raw.key, 1);
        ids[App.SFX_STAR] = pool.load(c, R.raw.star, 1);
        ids[App.SFX_UNLOCK] = pool.load(c, R.raw.unlock, 1);
        ids[App.SFX_WIN] = pool.load(c, R.raw.win, 1);
        ids[App.SFX_NEAR] = pool.load(c, R.raw.near, 1);
        ids[App.SFX_START] = pool.load(c, R.raw.start, 1);
    }

    void play(int event) {
        if (event <= 0 || event >= ids.length) return;
        int id = ids[event];
        if (id == 0) return;
        float vol = event == App.SFX_TAP ? 0.35f : (event == App.SFX_NEAR ? 0.45f : (event == App.SFX_START ? 0.60f : 0.85f));
        pool.play(id, vol, vol, 1, 0, 1f);
    }
}
