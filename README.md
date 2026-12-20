# توأم / Tawam — one thumb, two characters

Portrait one-thumb arcade game. Your finger moves the cyan character; the magenta one mirrors it
across the centre line, so dragging right sends one right and the other left. Every level is built
so a move that saves one can kill the other. Both must reach their own door at the top.

- Package: `app.novyra.tawam` · versionName 0.2 · minSdk 24 · targetSdk 34 · portrait
- No ads, no purchases, no analytics, no network, no permissions except `VIBRATE`
- Everything drawn with Canvas, no assets or libraries; 60 fps SurfaceView renderer

## Content

- 40 levels in 4 worlds of 10. World 1 static walls, world 2 moving bars, world 3 blinking gates,
  world 4 everything at once. A world unlocks when the previous one is finished.
- 6 colour themes; a new one unlocks every few levels (5, 10, 20, 30, 40 clears).
- Menus: home (continue / levels / settings), level select with world tabs and locks, settings
  (sound, haptics, theme, reset progress), in-game pause, level-clear card with unlock notes.
- Progress saved locally (SharedPreferences): cleared levels, theme, sound and haptics.

## How it plays

Hold and drag anywhere. Vertical movement is shared, horizontal is mirrored. Touching an obstacle
kills both; the level restarts from the bottom in 0.15 s with no screen in between. Both characters
must be inside the two coloured door slots at the top at the same time.

Internally a level is a half-space `(u, v)` in `[0,1]²` where `u` is distance from the mirror line.
The player steers one point; obstacle set `A` is drawn in the right half, set `B` in the left half,
mirrored. Collision maths is then identical for both characters.

## Build

Needs a JDK 11+, Android build-tools 34, `android.jar` for API 34 and the Eclipse compiler
(`ecj.jar`); no Gradle, no AndroidX, no `javac` required.

```
./build.sh    # aapt2 compile/link -> ecj -> d8 -> zipalign -> apksigner
```

`build.sh` expects `BT`, `AJ`, `ECJ` and `keys/tawam.pk8` + `keys/tawam.cert.pem` (the signing key
is not in this repo; a backup lives in the Drive folder next to the APKs).

## Levels and tests

`tools/gen40.py` generates the 40 levels and validates each one: it builds a clearance field, runs a
maximin path search at several phases of every moving obstacle, and runs a time-aware reachability
search (15 s horizon, speed limit 1.8 u/s horizontal and 1.2 u/s vertical, 0.2 s dwell) from the
start to the door. Only levels that pass are written out; `tools/genjava40.py` emits `Levels.java`.

`test/Test.java` is a plain-JVM harness over the shipped `Sim`, `Levels` and `Progress`:

```
java -cp build/classes:build/testclasses app.novyra.tawam.Test
```

It checks that every level has a timed route replayed through the real simulation, that collision,
death, retry (0.167 s), clear and advance behave, that the unlock chain and save round-trip are
correct, and it reports how many levels a scripted follower clears (34 of 40; the rest are
gate-timing misses of the blind follower, not of the geometry).
