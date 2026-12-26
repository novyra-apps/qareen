# توأم / Tawam — one thumb, two characters

Portrait one-thumb arcade game. Your finger moves the cyan character; the magenta one mirrors it
across the centre line, so dragging right sends one right and the other left. Every level is built
so a move that saves one can kill the other. Both must reach their own door at the top.

- Package `app.novyra.tawam` · versionName **1.2** · versionCode **13** · minSdk 24 · targetSdk 34 · portrait
- No ads, no purchases, no network, no analytics. Only permission: `VIBRATE`. Free assets only.
- Everything is drawn with Canvas (no images, no libraries) at 60 fps on a SurfaceView.
- Arabic UI, right-to-left.

## بالعربي

لعبة توأم: إصبع واحد يحرّك شخصيتين، واحدة مرآة الثانية. لازم توصل الاثنين لبابهم.

- الإصدار **١٫٢**، versionName `1.2`، versionCode `13`، الحزمة `app.novyra.tawam`، أندرويد ٧ فأعلى (minSdk 24)، عمودي.
- ٥٠ مرحلة في ٥ عوالم، كل مرحلة ثلاث شاشات، جدران بفتحتين متقابلتين، عقبات متحركة، مفتاح وحاجز ذهبي، ٣ قطع، وأرضية صاعدة تطاردك.
- ثلاث مهمات لكل مرحلة: القطع الثلاث، الوقت، وبلا موت. المهمات تعطي نجوم، والنجوم تفتح الألوان.
- الشاشات: الرئيسية، الخريطة، بطاقة المرحلة، اللعب، الإيقاف، النتيجة، نهاية العالم، نهاية اللعبة، الإعدادات، طريقة اللعب.
- تحديات يومية (٣) وأسبوعية (١) على مراحل موجودة مع تعديل واحد، ولا تغيّر تقدمك.
- بدون إعلانات، بدون شراء، بدون إنترنت. الصلاحية الوحيدة: الاهتزاز.

**البناء** (بدون Gradle): يحتاج JDK ١١+، build-tools 34، ملف `android.jar` لـ API 34، ومترجم `ecj.jar`:

```
BT=/path/to/build-tools/34.0.0 AJ=/path/to/android-34/android.jar ECJ=/path/to/ecj.jar \
PK8=keys/tawam.pk8 PEM=keys/tawam.cert.pem ./build.sh
```

مفتاح التوقيع وملف APK غير موجودين في المستودع. الخطوات بالتفصيل في القسم الإنجليزي تحت.

**الاختبارات** بدون جهاز: `java -cp out/classes app.novyra.tawam.TestAll` بعد تصريف `app/src` و`test/`، و`Shots` يرسم كل الشاشات إلى صور PNG.

## ما الجديد في ١٫١ — برج الزجاج

اللعبة نفسها والقواعد والتحكم وترتيب الشاشات ما تغيّرت. اللي تغيّر هو الشكل:

- المراحل صارت جوّا برج زجاجي: أرضيات زجاجية مضاءة من فوق مع انعكاس تحت كل أرضية، وأعمدة ضوء نازلة من الأعلى، وغبار ضوء في الخلفية.
- الشخصيتان صارتا كرتين زجاجيتين لامعتين بنفس السماوي والوردي، وكل وحدة إلها هالة بلونها.
- الأبواب صارت أقواس زجاجية مضيئة بلون الشخصية، والعقبات المتحركة صارت أعمدة طاقة حمرا بقلب مضيء، والأرضية الصاعدة جدار طاقة أحمر.
- شريط تقدّم عمودي عاليمين بيبيّن كم طلعت بالمرحلة، وتحته رقم المرحلة من ٥٠.
- القوائم والبطاقات صارت زجاج مصنفر: حواف مضيئة وتدرّج خفيف.

## ما الجديد في ١٫٢ — اللعبة كلها داخل البرج

الشكل صار هو عالم اللعبة، مو بس خلفية لشاشة اللعب. القواعد والتحكم وترتيب شاشة اللعب ما تغيّرت.

- الخريطة صارت صعود بالبرج: كل مرحلة طابق زجاجي، الطوابق تتضيّق وتتقارب كل ما طلعت، والأرضية اللي إنت واقف عليها فيها الكرتين وعلامة «تابع». تحتك طابق العالم اللي خلص، وفوقك طابق العالم الجاي، فالتقدّم بينقرأ كطلوع.
- شريط صعود عاليمين بعرض الشاشة كلها، عليه علامة لكل طابق ونقطة بمكانك، من أول الشاشة لآخرها.
- كل الشاشات (الرئيسية، التحديات، الإعدادات، طريقة اللعب، والبطاقات) صارت جوّا نفس البرج: جدران داخلية بتضيق لفوق، طوابق زجاجية بعيدة بلمعة وانعكاس، ونفس الضوء النازل من فوق.
- الرئيسية إلها شريط الصعود كمان، بيبيّن كم مرحلة خلّصت من ٥٠.

## What is in 1.0

- **50 levels in 5 worlds**, three screens tall, camera follows the pair. Every row is a wall with two
  mirrored openings that swap sides row to row; hazards (patrol bars, blinking walls, spinners) sit
  between rows; a key opens the gold barrier; 3 shards per level; a rising floor chases you.
- **Three missions per level**, shown before you start and marked after: collect all 3 shards, finish
  under the time goal, clear it without dying. Missions give stars (0-3); themes unlock with stars.
- **Screens**: home (continue card, world progress, daily challenge teaser), a world map that is a climb of
  ten glass floors per world, level briefing, play HUD with live mission ticks, pause, result card, world-complete
  and game-complete cards, settings, how-to-play, reset confirmation, "stuck?" card after 4 deaths.
- **Daily and weekly challenges**: three per day plus one weekly, deterministic per date, reusing
  existing levels with one twist (fast hazards, mirrored controls, faster floor, no floor). They never
  touch campaign progress.
- Sound (8 generated effects) and haptics, both switchable.

## What is new in 1.1 — the glass tower

Same game, same rules, same controls and the same screen layout. Only the look changed:

- Levels are now inside a glass tower: lit glass floors with a reflection under each one, light shafts
  from above, and drifting specks of light in the depth behind them.
- Both characters are glossy glass orbs in the same cyan and magenta, each with its own halo.
- Doors are glowing glass arches in the character's colour, moving hazards are red energy bars with a
  hot core, and the rising floor is a wall of red energy.
- A vertical progress rail on the right shows how far up the level the pair has climbed, with the
  level count (n of 50) beside its top.
- Menus and cards are frosted glass: lit edges, a soft gradient, a shadow under each panel.

## What is new in 1.2 — the whole game inside the tower

The tower is now the game's world, not just a backdrop for the play screen. The rules, the controls and
the play HUD are untouched.

- The map is a climb up the building: every level is a glass floor, the floors narrow and tighten as you
  go up, and the floor you stand on carries the two orbs and a "continue" mark. The world below shows as a
  faint floor under your feet and the next world as one overhead, so progress reads as height.
- A climb rail runs the full height of the right edge, ticked once per floor, with the dot at your place.
- Every screen (home, challenges, settings, how-to-play, and all the cards) now sits inside the same
  tower: inner walls converging upward, far glass floors with a lit edge and a reflection, the same light
  from above.
- The home screen carries the climb rail too, showing how many of the 50 levels are behind you.

## Architecture

| Layer | Files | Notes |
|---|---|---|
| Rules | `Sim`, `Levels`, `Goals`, `Missions`, `Challenge`, `Progress` | pure Java, no Android imports |
| Flow | `App`, `Ui`, `Lay`, `Hot` | screens, taps, save file, run results |
| Drawing | `Gfx` (interface), `Design`, `Renderer`, `Sheets`, `Field`, `Fx` | one visual system, one renderer |
| Android | `GameView`, `AndroidGfx`, `MainActivity`, `Sfx`, `Prefs` | render thread, touch, sound, vibration |
| Off-device | `test/DesktopGfx`, `test/Shots`, `test/TestAll` | Java2D renderer for PNG previews + the suite |

`Lay` places every button once; `Renderer` draws from those same rects and `App` hit-tests them, so a
button can never be drawn where it is not tappable. `Gfx` has two implementations: Android Canvas and
Java2D, which is how every screen is rendered to PNG and inspected without a phone.

## Build

Needs JDK 11+, Android build-tools 34, `android.jar` (API 34), and the Eclipse compiler `ecj.jar`.
No Gradle, no AndroidX.

```
BT=/path/to/build-tools/34.0.0 AJ=/path/to/android-34/android.jar ECJ=/path/to/ecj.jar \
PK8=keys/tawam.pk8 PEM=keys/tawam.cert.pem ./build.sh
```

aapt2 compile/link -> ecj -> d8 -> zipalign -> apksigner. The signing key is not in this repo.

## Tests

```
SRC=$(find app/src -name '*.java' ! -name 'GameView.java' ! -name 'MainActivity.java' \
      ! -name 'Sfx.java' ! -name 'Prefs.java' ! -name 'AndroidGfx.java')
java -jar $ECJ -source 8 -target 8 -encoding UTF-8 -d out/classes $SRC \
     test/DesktopGfx.java test/Shots.java test/TestAll.java
java -cp out/classes app.novyra.tawam.TestAll          # the suite
java -Djava.awt.headless=true -cp out/classes app.novyra.tawam.Shots out/shots   # PNGs of every screen
```

- `TestAll`: layout bounds/overlaps for all 13 screen states, the whole tap flow (home -> map ->
  briefing -> play -> pause -> result -> world card -> ending), settings/theme/reset, save and resume
  across a restart (including a corrupt save), challenge determinism and modifiers, mirror touch
  mapping, and for every level a timed BFS route plus a playthrough driven through `App.down/move`.
- `Shots`: renders all 15 screen states to PNG through the same `Renderer` the phone uses.

Levels come from `tools/levels50.json`; `Goals.java` holds the per-level time goal.
