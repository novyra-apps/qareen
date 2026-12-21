package app.novyra.tawam;

import android.content.Context;
import android.content.SharedPreferences;

/** Save file: one string in SharedPreferences, owned by Progress. */
final class Prefs implements App.Store {

    private final SharedPreferences sp;

    Prefs(Context c) {
        sp = c.getSharedPreferences("tawam", Context.MODE_PRIVATE);
    }

    String read() { return sp.getString("save", ""); }

    @Override public void save(String s) {
        try {
            sp.edit().putString("save", s).apply();
        } catch (Throwable t) {
            // a full disk must not kill the run
        }
    }
}
