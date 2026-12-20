# توأم / Tawam — one thumb, two characters

A portrait one-thumb arcade game. Your finger moves one character; the other moves in the
opposite direction across the mirror line. Every level is built so that a move that saves one
of them can kill the other. Both must reach their own door at the top to clear the level.

- Package: `app.novyra.tawam`
- 12 hand-built levels, instant retry (0.15 s), level counter, no menus, no text screens
- No ads, no purchases, no analytics, no network, no permissions except `VIBRATE`
- Portrait, 60 fps, SurfaceView renderer, everything drawn with Canvas (no assets, no libraries)

## How it plays

- Hold and drag anywhere. The right character (cyan) follows your finger; the left one (magenta)
  mirrors it across the centre line, so dragging right sends the cyan one right and the magenta
  one left. Vertical movement is shared: both climb together.
- Touching an obstacle kills both; the level restarts in 0.15 s from the bottom, no screens.
- Both characters must be inside the two coloured door slots at the top at the same time.
- Level 8 is two full-width gates that blink out of phase; levels 6+ add moving bars.

Internally the level is a half-space `(u, v)` in `[0,1]²`, where `u` is distance from the mirror
line. The player steers one point; obstacle set `A` is drawn in the right half and set `B` in the
left half, mirrored. That keeps the collision maths identical for both characters.

## Build

Needs: JDK 11+, Android build-tools 34, `android.jar` for API 34, and the Eclipse compiler
(`ecj.jar`) because no JDK `javac` is assumed. No Gradle, no AndroidX.

```
./build.sh          # aapt2 compile/link -> ecj -> d8 -> zipalign -> apksigner
```

`build.sh` expects `BT` (build-tools), `AJ` (android.jar), `ECJ` and `keys/tawam.pk8` +
`keys/tawam.cert.pem` (the signing key is not in this repo).

## Levels

`tools/genlevels.py` holds the level data and validates it: it builds a clearance field and runs a
maximin path search from the start to the door at several phases of every moving obstacle. It
writes `app/src/app/novyra/tawam/Levels.java`.

`test/Test.java` is a plain-JVM harness over the shipped `Sim` + `Levels`: it plans a timed route
through every level (20 Hz BFS with a speed limit and segment checks), replays it through the real
simulation at 60 Hz, and checks death/retry/clear/advance timings.

```
java -cp build/classes:build/testclasses app.novyra.tawam.Test
```
