package app.novyra.tawam;

/** The version the settings footer shows.
 *
 *  It is never written down here: the Android shell reads it from the package manager, and the
 *  off-device tools read it from app/AndroidManifest.xml. A hard-coded string in the renderer is how
 *  2.6.0 shipped with a footer that still said 2.5.1. */
final class Ver {
    static String NAME = "";

    private Ver() { }

    /** What the footer says after the name, or an empty string when nothing is known yet. The
     *  version comes out of the package in Latin digits; the rest of the screen counts in Arabic
     *  ones, so it is written the way the rest of the game counts. */
    static String footer() {
        if (NAME.isEmpty()) return "";
        StringBuilder b = new StringBuilder(" ");
        for (int i = 0; i < NAME.length(); i++) {
            char c = NAME.charAt(i);
            if (c >= '0' && c <= '9') b.append((char) ('\u0660' + (c - '0')));
            else if (c == '.') b.append('\u066b');
            else b.append(c);
        }
        return b.toString();
    }

    /** Off-device only: the version straight out of the manifest, so a preview cannot show a version
     *  the build does not carry. Never called on a phone. */
    static void loadFromManifest(String path) {
        try {
            String s = new String(java.nio.file.Files.readAllBytes(java.nio.file.Paths.get(path)), "UTF-8");
            int i = s.indexOf("android:versionName=\"");
            if (i < 0) return;
            int from = i + "android:versionName=\"".length();
            int to = s.indexOf('"', from);
            if (to > from) NAME = s.substring(from, to);
        } catch (Throwable t) { }
    }
}
