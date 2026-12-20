package app.novyra.tawam;

import android.content.Context;
import android.content.SharedPreferences;

/** Thin Android persistence around Progress. */
final class Prefs {
    private final SharedPreferences sp;

    Prefs(Context c) { sp = c.getSharedPreferences("tawam", Context.MODE_PRIVATE); }

    void load(Progress p) { p.decode(sp.getString("save", "")); }

    void save(Progress p) {
        sp.edit().putString("save", p.encode()).apply();
    }
}
