# Tawam 0.4 - level redesign (in progress)

Trigger: Ahmad, 6:24 PM - "تبدو مملة والمرحلة واضحة وقصيرة بدي تكون اكثر متعة".
Diagnosis: every old level had ONE opening centred on u=0.5, so holding the thumb in the middle cleared it.
A mirrored pair can only pass a symmetric opening by sitting at the centre - the geometry itself made the
levels readable and short. That is now fixed at the level-data level.

## What a level is now (50 levels, 5 worlds)
- 3 stacked rooms = 3 screens tall (LVH = 3.0 field heights), camera follows vertically.
- 6-9 gate rows per level. Each row is a physical wall with TWO mirrored openings at u~c and u~1-c,
  c drawn per row and forced to alternate sides, so the thumb has to shuttle between lanes; a row
  cannot be passed by holding the centre.
- Hazards between rows: patrolling bars (kind v), blinking full walls (kind b), spinners (kind r),
  scaled by world: 1 static+slow bars, 2 bars, 3 blink walls, 4 spinners, 5 all three.
- Key + full-width barrier in the middle room (levels 4-50): the upper half does not open until the key is taken.
- 3 shards per level (150 total) at the edge of gate windows and inside hazard lanes - risk to collect.
- A rising floor (chase wall, kind c) from the bottom: standing still loses. Speed set so it reaches the
  top at ~2.5x the optimal route time.
- par = timed BFS optimum per level (4.0-6.6 s of pure optimal movement; a real first run with hazards
  and the chase wall is 25-50 s).

Data: tools/levels50.json (50 entries, each: doorU, doorHalf, keyU/keyV, shards[3], par, world, chase, obs[]).
Generator: tools/gen50.py (solvable by construction, each level re-verified by a timed BFS over the pair
with a dwell requirement; every level in levels50.json passed).

## Java work still needed (next run)
1. Levels.java: emit the new arrays from levels50.json (genjava50.py), add fields keyU/keyV/shards/chase/LVH.
2. Sim.java: LVH height (v in 0..3), hasKey (kind 5 barrier opens on pickup), shard pickup, chase wall
   (kind 'c': v = -0.30 + speed*time), death when the chase catches the pair, door check at v > 3*0.972.
3. GameView.java: vertical camera follow (offset by player v), draw key/barrier/shards/chase floor,
   HUD shard counter, world-complete card with shard totals.
4. build.sh, test/Test.java (timed route per level incl. key + chase), APK 0.4, Drive upload, GitHub push.

## State at end of this run
- tools/levels50.json: 50 levels, all route-verified. tools/genjava50.py emits Levels.java (one method per
  level, because a single static initializer blew the 64KB <clinit> limit).
- Levels.java: new (LVH=3.0, keyU/keyV, shU/shV, chase, per-level obs incl. kind 5 barrier and kind 6 floor).
- Sim.java: done - LVH height, chase floor (own clock, resets on respawn), key pickup opening kind-5 barriers,
  shard pickups with a per-run bitmask, door at v > 3*0.972, copy() carries the new state.
- ./build.sh compiles and signs cleanly. Artifact renamed tawam-0.4-wip.apk: DO NOT SHIP - GameView still
  draws only the bottom screen and has no key/shard/floor rendering, so the player walks off-screen.
- Pre-change sources backed up at /tmp/app03 (Sim/Levels/GameView).
## Next
GameView: vertical camera (translate by (v - 0.5) * fieldH, clamp 0..LVH-1), draw key, barrier (opens when
hasKey), shards, rising floor; HUD shard counter; then test/Test.java updated for the 3-screen route + key +
chase, build, upload 0.4, push.
