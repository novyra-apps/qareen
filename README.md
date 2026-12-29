# قرين / Qareen — one thumb, two characters

*(was Tawam until 2.1. The repo is `novyra-apps/qareen` since 2.6.3; the package id
`app.novyra.tawam` and the signing key stay as they are on purpose, so every build still installs
over the last one without an uninstall.)*

Portrait one-thumb arcade game. Your finger moves the cyan character; the magenta one mirrors it
across the centre line, so dragging right sends one right and the other left. Every level is built
so a move that saves one can kill the other. Both must reach their own door at the top.

- Package `app.novyra.tawam` · versionName **2.7.1** · versionCode **42** · the app is named **قرين** · minSdk 24 · targetSdk 34 · portrait
- This README describes **2.7.1**. The "what is new" sections below run newest first, so an older
  heading is history, not the current version.
- **2.0 is the ads test build.** It carries the real Google Mobile Ads SDK with Google's sample test
  units, so it needs `INTERNET` and `ACCESS_NETWORK_STATE`. The ad-free build is 1.9 (versionCode 21).
  No purchases, no analytics of our own: the only other permission is `VIBRATE`.
- The only bundled asset is the UI font, **Baloo Bhaijaan 2** by the Baloo 2 Project Authors, used under the
  SIL Open Font License 1.1 (see `app/assets/fonts/OFL.txt`).
- Everything is drawn with Canvas (no images, no libraries) at 60 fps on a SurfaceView.
- Arabic UI, right-to-left.

## بالعربي

لعبة قرين: إصبع واحد يحرّك شخصيتين توأم، واحدة مرآة الثانية. لازم توصل الاثنين لبابهم.

- الإصدار **٢٫٧٫٠**، versionName `2.7.1`، versionCode `42`، واسم اللعبة الظاهر **قرين**، الحزمة `app.novyra.tawam`، أندرويد ٧ فأعلى (minSdk 24)، عمودي.
- المستودع صار `novyra-apps/qareen` من ٢٫٦٫٣؛ الحزمة ومفتاح التوقيع ما انلمسوا، فكل بناء بينزل فوق اللي قبله.
- هالـREADME بيوصف **٢٫٧٫١**. أقسام «ما الجديد» تحت مرتبة من الأحدث للأقدم، فعنوان نسخة قديمة هو تاريخ، مش الإصدار الحالي.
- ٥٠ مرحلة في ٥ عوالم، كل مرحلة ثلاث شاشات، جدران بفتحتين متقابلتين، عقبات متحركة، مفتاح وحاجز ذهبي، ٣ قطع، وأرضية صاعدة تطاردك.
- ثلاث مهمات لكل مرحلة: القطع الثلاث، الوقت، وبلا موت. المهمات تعطي نجوم، والنجوم تفتح الألوان.
- الشاشات: الرئيسية، الخريطة، بطاقة المرحلة، اللعب، الإيقاف، النتيجة، نهاية العالم، نهاية اللعبة، الإعدادات، طريقة اللعب.
- تحديات يومية (٣) وأسبوعية (١) على مراحل موجودة مع تعديل واحد، ولا تغيّر تقدمك.
- **٢٫٠ هو بناء الإعلانات التجريبية:** فيه Google Mobile Ads SDK الحقيقي بمعرّفات Google التجريبية، فبدّه `INTERNET` و`ACCESS_NETWORK_STATE`. النسخة بدون إعلانات هي ١٫٩ (versionCode ٢١). بدون شراء، وبدون أي تحليلات من عندنا، وباقي الصلاحيات: الاهتزاز.

**البناء** (بدون Gradle). الـSDK لحاله ما بيكفي — بدك كمان مترجم Eclipse `ecj.jar`:

- **JDK ١١+** — بس لتشغيل `java` والـ`keytool`؛ التصريف بيصير بـecj، مش بـ`javac`.
- **Android build-tools 34** — فيه `aapt2` و`d8` و`zipalign` و`apksigner`.
- **`android.jar` لـ API 34** — من مجلد `platforms/android-34` بالـSDK.
- **`ecj.jar`** — مترجم Eclipse، ملف مستقل بينزّل من `eclipse.dev/eclipse/ecj` ومو جزء من الـSDK. بدونه `build.sh` ما بيبني.

المتغيّرات اللي بيقراها `build.sh`:

| المتغيّر | شو هو |
| --- | --- |
| `BT` | مجلد build-tools 34 (مثلاً `.../build-tools/34.0.0`) |
| `AJ` | مسار `android.jar` لـ API 34 |
| `ECJ` | مسار `ecj.jar` |
| `PK8` | مفتاح التوقيع `.pk8` (مو موجود بالمستودع) |
| `PEM` | شهادة التوقيع `.pem` (مو موجودة بالمستودع) |
| `OUT` | مسار ملف الـAPK الناتج، اختياري |
| `LIBS` | مجلد فيه AARs/JARs للربط (SDK الإعلانات) |

```
BT=/path/to/build-tools/34.0.0 AJ=/path/to/android-34/android.jar ECJ=/path/to/ecj.jar \
LIBS=/path/to/aars PK8=keys/tawam.pk8 PEM=keys/tawam.cert.pem OUT=out/tawam-2.0-ads-test.apk ./build.sh
```

`LIBS` is required since 2.0: the ads SDK ships as AARs and the build links them itself (see the 2.0
section). `tools/resolve.py`-style resolution is not in the repo; the AAR set is the one Gradle would
fetch for `com.google.android.gms:play-services-ads:23.6.0`.

`build.sh` بيرفض يبني إذا اسم ملف `OUT` ما بيطابق نسخة `AndroidManifest.xml`، وبيرفض يبني إذا الخط مش جوّا الـAPK. مفتاح التوقيع وملف الـAPK مش موجودين بالمستودع.

**الاختبارات** بدون جهاز: `java -cp out/classes app.novyra.tawam.TestAll` بعد تصريف `app/src` و`test/`، و`Shots` يرسم كل الشاشات إلى صور PNG.

## ما الجديد في ٢٫٧٫١ — التطبيق بيفتح من جديد، ومهمة الوقت بقت مهمة

- **سبب الانهيار عند الإقلاع:** سطر أرقام الفريم اللي ضفته بـ٢٫٧٫٠ كان يحسب p95 بفهرس `(int)(n*0.95)-1`، وأول فريم بعد الإقلاع عنده عيّنة وحدة، فالفهرس بيطلع `-1` ويرمي `ArrayIndexOutOfBoundsException` على خيط الرسم — وأندرويد بيكتل العملية، فالتطبيق بيسكّر فورًا. صار الفهرس محمي، والمنطق انتقل لـ`FrameStats` مع اختبار على كل عدد عيّنات من ١ لـ٣٠٠ (٣٠٠/٣٠٠ ناجح).
- **معالج انهيار:** أي استثناء غير ملتقط بينكتب بملف `crash.txt` قبل ما تموت العملية، وبعدها بيفتح التطبيق حوار فيه نص الانهيار وزر «انسخ». من هلق أي انهيار بيوصل نصّه.
- **التخزين ما تغيّر:** `Progress.java` ما انلمس ولا سطر من ٢٫٦٫٣ (فرق git فاضي)، ودوال الحفظ/التحميل بـ`App.java` كمان — فبيانات ٢٫٦٫٣ بتنقرا زي ما هي.

- **مهمة الوقت كانت مجانية.** عتبتها كانت مساوية لساعة المرحلة نفسها، والساعة لما تخلص بيخلص الشوط — يعني كل من خلّص المرحلة كان لازم ياخد النجمة. صارت العتبة ٧٢٪ من الساعة: المرحلة ١٢ ساعتها ٢٠ ثانية وعتبتها ١٤٫٤، والمرحلة ٤١ ساعتها ٥٨٫٨ وعتبتها ٤٢٫٣. كل المراحل صارت عتبتها جوّا ساعتها (أعلى نسبة ٠٫٧٢).
- **الشيت صار ينزل مع الإصبع.** اضغط على الكرت نفسه (المقبض، العنوان، الحاشية) واسحب لتحت: الكرت بيتابع إصبعك، وإذا نزل أكتر من ١٦٪ من الشاشة بيسكّر، وإذا أقل بيرجع مكانه فورًا بلا أنيميشن. الضغط على زر بيمشي على الضغط زي ما هو، والضغط برّا الكرت بيسكّره.
- **قبل هيك، الضغط على الكرت نفسه (مش على زر) كان بيسكّره** — يعني المقبض ما كان إله معنى. هلق الكرت بيمسك الضغط، والستارة بس هي اللي بتسكّر.
- **الوقت بالنتيجة صار هو نفسه اللي فوق.** شريحة الوقت بالهيدر بترسم وقت الشوط المنتهي لما يكون كرت النتيجة مفتوح، فما في شاشة بتحمل رقمين.
- **الستارة كانت وما زالت على كل الشاشة.** قِسناها: كل بكسل بالستيل بيتضرب بـ٠٫٥٢ (٠٫٤٨ أسود)، الهيدر والأزرار جوّا التعتيم نفسه.

## ما الجديد في ٢٫٧ — التنقل صار تنقّل النظام، بلا أي حركة من عندنا

شلت نظام الانتقال كله. ما ضل ولا منحنى ولا مدة ولا ستارة متحركة ولا تأخير للمحتوى:

- `Motion.java` انحذف. كل شي كان يمرق منه راح: الستارة المتحركة، السحب الأفقي بين الشاشات، تكبير النوافذ، وتأخير دخول محتوى الشيت.
- ضغطة على أي زر = الشاشة الجديدة على الفريم اللي بعدها. ما في فريم واحد فيه شاشتين.
- الشيت كرت ثابت فوق الشاشة، والستارة خلفه ثابتة ٠٫٤٨ أسود. ما بترتفع ولا بتنزل ولا بتتلاشى. ضغطة برّا الكرت بتسكّره.
- كرت النتيجة بيطلع كامل من أول فريم: النجوم ما بتنبثق واحد ورا الثاني.
- الخلفية الثابتة صارت تنحفظ ببتماب وتنبلط مرة كل فريم؛ قبل كانت تنرسم مرتين كل فريم (مرة بالبتماب ومرة فوقها).
- المرحلة صارت تتحمّل قبل ما تظهر شاشة اللعب، مش بعدها.
- الرجوع: زر الرجوع أو سحبة الرجوع بترجع من كل شاشة وكل كرت. من الشاشات الفرعية للرئيسية، من اللعب لكرت الإيقاف، ومن الكرت للعب. صار `App.back()` واحد، وزر الرجوع على الشاشة والزر الفيزيائي بيمرقوا من نفس المكان.
- سطر أرقام بالـlogcat تحت وسم `QAREEN` كل ٥ ثواني: معدّل الفريم وp95 والأعلى وعدد الفريمات اللي فوق ١٦٫٧ م.ث.

الأرقام (نفس كود الرسم، متنفّذ على سطح المكتب ١٠٨٠×٢٣٤٠ بمحرك Java2D — أبطأ من Canvas على الموبايل، فالأرقام سقف مش وعد): معدّل الفريم ١٠٫٤–١٧٫٥ م.ث على شاشات القوائم، ١٦٫١ على اللعب، و١٤٫٨–٢٣٫١ على الكروت. أعلى قيمة p95 على كرت النتيجة ٤١٫٨ م.ث، وكل انتقال (ضغطة أو رجوع) بيوصل الشاشة الجديدة على أول فريم بزمن ٦٫٢–٢٢ م.ث، والفريم اللي بيبني فيه الخلفية من جديد هو الأعلى.

## ما الجديد في ٢٫٦٫٣ — كل سطح له نوعه

- **الشيت السفلي بينزل ويطلع عمودي بس**، من تحت لفوق عند الفتح ومن فوق لتحت عند الإغلاق. قبل،
  كان نفس منطق الصفحة (أفقي حسب العمق) بينطبق عليه، فكان بيّن إنه بيركب من الجنب.
- **تعتيم ورا الشيت**: طبقة سوداء ٠٫٤٨ بتطلع مع حركة الشيت وبتختفي معها، واللمس عليها بيسكّر
  الشيت — إلا كروت النتيجة، إلها أزرارها.
- **محتوى الشيت بيدخل بعد الشيت**: بيستنى ٥٠ مللي وبعدها بيرتفع رفعة صغيرة (٠٫٠٢ من الشاشة)
  خلال ١٢٠ مللي، فما بيّن إنه لصقة جاهزة.
- **الحوار (تأكيد التصفير) بيكبر مش بينزلق**: من ٠٫٩٢ لـ١ مكانه، مع نفس التعتيم.
- القاعدة صارت واحدة بالكود: صفحة كاملة = انزلاق أفقي حسب العمق، شيت = عمودي + تعتيم، حوار =
  تكبير + تعتيم.

## ما الجديد في ٢٫٦٫٢ — حركة القائمة والتنقل

- **الانتقالات صارت حركة، مش وميض.** كان كل تغيير شاشة بيمرّ بشبكة بيضاء (فيل) ٠٫٧٥، فبيحسّك
  بوميض. الفيل انشال من التنقل كله وبقي بس خفيف (٠٫٣٥) عند بداية المرحلة.
- **الشاشة القديمة بتطلع والشاشة الجديدة بتدخل مكانها.** قبل، الشاشة القديمة كانت تختفي بلحظة.
  هلق بتنزلق بالاتجاه المعاكس وتخفت تحت الجديدة، فالتغيير متداخل بدل ما يكون قطع.
- **اتجاه للحركة**: الدخول للعمق (رئيسية ← خريطة ← لعبة) بيدخل من اليمين، والرجوع بيدخل من
  اليسار — نفس الحركة معكوسة، ومدة الرجوع ١٣٠ مللي بدل ٢٠٠.
- **منحنى واحد لكل شي** (`Motion`): ease-out للدخول، ease-in للخروج، ما في شي أطول من ٢٠٠ مللي.
  الكروت والأوراق والانتقالات كلها من نفس المكان، فما في شاشة بتخترع توقيتها.
- **احترام «تقليل الحركة»**: إذا كان مقياس مدة الرسوم المتحركة بالنظام صفر أو خيار تقليل الحركة
  مفعّل، كل الانتقالات بتصير لحظية والفيل بينطفي — من غير إعادة تشغيل، بينقرأ بكل رجوع للتطبيق.

## ما الجديد في ٢٫٦٫١ — الفوتر بيقول النسخة الحقيقية

- **الفوتر ما عاد بيقول نسخة قديمة.** كان مكتوب بالرندر «٢٫٥٫١» بالثابت، فطلع ٢٫٦٫٠ بفوتر
  بيقول ٢٫٥٫١. صار الفوتر يقرأ النسخة من الـpackage manager على الجهاز، ومن المانيفست بالأدوات
  خارج الجهاز (`Ver`)، فما في نسختين بيتناقضوا.

## ما الجديد في ٢٫٦ — استقرار الإعلانات، والبوت يمشي على كل المراحل

- **الإعلانات ما بتلمس شي بعد ما التطبيق يخلص.** كان ممكن يوصل رد تحميل إعلان بعد ما تنتهي
  الشاشة، فيلمس AdView ميت. صار في علم `destroyed`: كل رد بعد الخروج بينتجاهل، والبانر بينحذف
  ويتحرّر مع الخروج.
- **البوت الآلي صار يمشي على المراحل ٤١–٦٠ كاملة.** المشكلة كانت بالاختبار مش باللعبة: هامش
  ٣٠ بكسل فوق نصف القطر كان بيخلي خانة المفتاح تقرا مسدودة، والخطة كانت بتمشي على ساعة خاصة
  فيها بينما العوائق المتحركة بتمشي على ساعة الجولة. صار البوت يعكس نموذج حركة التوأم
  (`Sim.TAU`) بدل ما يدفش الإصبع نحو نقطة، ويتبع الخطة على وقت الجولة، ويعيد التخطيط بعد الموت
  من مكان الرجوع (نقطة الحفظ وسط المرحلة).
- **كل المراحل الستين صارت مفحوصة آلياً**: مسار موجود + البوت بيوصل للأبواب، من ١ لـ٦٠.

## ما الجديد في ٢٫٥٫١ — الصوت يقف، والكروت تدخل بلا رجّة

- **الموسيقى كانت تكمل بعد ما يطلع التطبيق أو يظهر إعلان.** السبب: خفض الصوت كان بيصير بغرفة الرسم، وهاد الحلقة بتتوقف لما التطبيق يغيب أو الإعلان يغطّي. هلأ الصوت بينقطع على اللاعب نفسه لحظة `onPause`/`onStop`، وبيرجع بـ`onResume`، وبينقطع كمان لما يظهر أي إعلان كامل الشاشة (interstitial أو rewarded) وبيرجع بعده، و`onDestroy` بيفرّغ المشغّلات.
- **أنيميشن الكروت:** صارت تدخل بـ٠٫١٨ ثانية على ease-out بلا ارتداد (كانت ٠٫٢٢ مع overshoot ٢٠٪)، وتطلع بـ٠٫١٤ ثانية، والمسافة صارت ٠٫١٠ من الشاشة بدل ٠٫١٦، والكارت صار معتم بالكامل بدل ما يبان شفاف واللعب يبين من وراه.
- **انتقال الشاشات:** ٠٫١٨ ثانية ومسافة ٠٫٠٢٨ من الشاشة، ونجوم النتيجة صار ارتدادها ١٠٪ بدل ٦٠٪.
- التحكم ما انلمس.

## What is new in 2.7.1 — the app opens again, and the time mission is a mission

- **Why 2.7.0 closed at launch:** the frame-numbers line added in 2.7.0 worked out p95 with the index `(int)(n*0.95)-1`. The first frame after launch has one sample, so the index was `-1`, and reading it threw `ArrayIndexOutOfBoundsException` on the drawing thread, which Android turns into a process kill. The index is guarded now, and the arithmetic moved into `FrameStats` with a check over every sample count from 1 to 300 (300/300 pass).
- **Crash handler:** an uncaught exception is written to `crash.txt` before the process goes, and the next launch shows the trace with a copy button. From here a crash arrives as text.
- **The save format did not change:** `Progress.java` has no diff at all from 2.6.3, and neither do the save/load paths in `App.java`, so a 2.6.3 save reads exactly as it did.


- **The time mission was free.** Its goal was the level's own clock, and the run ends when that clock runs out, so every clear that happened at all collected the star. The goal is now 72% of the clock: level 12 has a 20 s clock and a 14.4 s goal, level 41 a 58.8 s clock and a 42.3 s goal. Every level's goal now sits inside its clock (worst case 0.72).
- **The sheet follows the finger.** Press the card itself (the handle, the title, the padding) and pull down: the card tracks your finger, and past 16% of the screen it closes; short of that it goes straight back where it was, with no animation. A button still acts on the press, and a press beside the card closes it.
- **Before this, a press on the card itself (not on a button) closed it**, so the handle promised something the card could not do. The card now holds the press; only the scrim closes it.
- **The result card's time is the header's time.** The timer chip draws the finished run's time while the result card is open, so one screen can no longer carry two numbers.
- **The scrim covers the whole screen and already did.** Measured: every pixel in the stills is multiplied by 0.52 (0.48 black), the header and the buttons included.

## What is new in 2.7 — navigation is the platform's, with nothing of ours on top

The whole transition system is gone. No curve, no duration, no animated scrim, no content delay:

- `Motion.java` is deleted. Everything that used to route through it went with it: the moving veil, the horizontal cross-slide between screens, the dialog scale, and the delay before a sheet's content appeared.
- A tap on any button puts the new screen on the very next frame. There is no frame that shows two screens.
- A sheet is a still card over the screen with a fixed 0.48 black scrim. It does not rise, drop or fade. A tap beside the card closes it.
- The result card is drawn complete on its first frame: the stars no longer pop in one after another.
- The still background is kept in a bitmap and blitted once a frame; it used to be drawn twice a frame (the bitmap, then the same background painted over it).
- The level is loaded before the play screen appears, not after it.
- Back: the back gesture or button leaves every screen and closes every card. A sub-screen goes to home, play opens the pause card, the pause card returns to the level. Both the on-screen arrow and the system back go through one `App.back()`.
- A frame line in logcat under the tag `QAREEN` every five seconds: average frame, p95, the highest, and how many frames went over 16.7 ms.

The numbers (the same drawing code, run off-device at 1080x2340 on Java2D, which is slower than Canvas on a phone, so these are a ceiling and not a promise): 10.4-17.5 ms average on the menu screens, 16.1 ms in play, 14.8-23.1 ms on the cards. The worst p95 is the result card at 41.8 ms. Every navigation, by tap or by back, has the new screen on the first frame at 6.2-22 ms; the frame that rebuilds the background bitmap is the expensive one.

## What is new in 2.6.3 — every surface moves its own way

- **A bottom sheet only ever moves vertically**: up from the bottom edge to open, down to close. It
  used to inherit the page rule (horizontal, by depth), which made it look like it mounted from the
  side.
- **A scrim behind the sheet**: black at 0.48, fading in and out with the sheet, and a tap on it
  closes the sheet (the result cards keep their own buttons).
- **The sheet's content follows it in**: a 50 ms beat, then a small 0.02 H rise over 120 ms, so the
  panel does not land already finished.
- **A dialog grows instead of sliding**: the reset confirmation scales 0.92 to 1 in place, over the
  same scrim.
- One rule in the code now: a full page slides horizontally by depth, a sheet rises vertically with
  a scrim, a dialog scales with a scrim.

## What is new in 2.6.2 — how the menus move

- **Transitions are a move now, not a flash.** Every screen change went through a 0.75 white veil,
  which read as a flicker. The veil is gone from navigation; a light 0.35 lift is left only at the
  start of a level.
- **The old screen leaves while the new one arrives.** It used to vanish in one frame; now it slides
  the other way and fades under the arriving screen, so a change overlaps instead of cutting.
- **Direction**: going deeper (home -> map -> play) enters from the right, coming back enters from
  the left, and the way back takes 130 ms instead of 200.
- **One curve for everything** (`Motion`): ease-out in, ease-in out, nothing longer than 200 ms.
  Cards, sheets and screens all take their timing from there.
- **"Remove animations" is honoured**: a zero animator duration scale or the accessibility toggle
  makes every transition instant and drops the veil, re-read each time the game comes back to front.

## What is new in 2.6.1 — the footer says the real version

- **The footer no longer says an old version.** The renderer had 2.5.1 written into it, so 2.6.0
  shipped with a footer reading 2.5.1. It now reads the version from the package manager on the
  phone and from the manifest in the off-device tools (`Ver`), so the two can never disagree.

## What is new in 2.6 — ads that let go, and a bot that walks every level

- **Ads stop touching the app once it is gone.** A load callback could still arrive after the
  activity was on its way out and reach a destroyed AdView. There is a `destroyed` flag now: every
  callback after that is ignored, and the banner is removed and released on the way out.
- **The bot walks levels 41-60.** The fault was in the test, not the game: a 30 px margin over the
  pair's real radius made a long level's key cell read as blocked, and the plan ran on a clock of its
  own while every moving hazard runs on the run clock. The bot now drives the pair by inverting its
  motion model (`Sim.TAU`) instead of pushing the thumb toward a point, follows the plan on the run
  clock, and replans after a death from wherever the pair comes back (a checkpoint is mid-level).
- **All sixty levels are covered**: a route exists and the bot reaches the doors, 1 through 60.

## What is new in 2.5.1 — the music stops, and the cards arrive without a wobble

- **The music kept playing after the app was closed and behind ads.** The volume ramp lives on the render thread, and that thread stops when the app leaves the screen or an ad covers it. The players are now paused and muted on the spot from `onPause`/`onStop`, resumed on `onResume`, cut for any full-screen ad (interstitial or rewarded) and restored after it, and released on `onDestroy`.
- **Card animation:** in 0.18 s on an ease-out with no overshoot (was 0.22 s with a 20% overshoot), out in 0.14 s, travel 0.10 of the screen instead of 0.16, and the card is fully opaque (it used to be half-transparent, so the field showed through the buttons).
- **Screen transitions:** 0.18 s and 0.028 of the screen; the result stars overshoot 10% instead of 60%.
- The control is untouched.

## ما الجديد في ٢٫٤٫١ — عصا عائمة: ما في شي على الشاشة إلا وقت ما تلمس

النسخة الأولى من التحكم (عصا ثابتة بقاعدة ظاهرة) ما عجبت: «التحكم صعب ومازال يغطي الشاشة». هاد اللي تغيّر:

- **العصا عائمة.** ولا عنصر ثابت على الشاشة: قبل اللمس الملعب نضيف، وأول ما ينزل الإصبع بتطلع العصا **بمركز اللمسة** وتشتغل من هناك، وأول ما يرفع بتختفي كلياً. بلا دايرة دائمة وبلا خلفية معتمة — دايرة رقيقة ومقبض بشفافية ~٣٤٪ وقت الاستعمال بس.
- **الإصبع ما بيغطي التوأم.** العصا تحت الإصبع والتوأم فوقها، وإذا الإصبع فوق توأم بينرسم باهت وبتطلع نسخة كاملة فوق الإصبع بخط وظلّ على مكانو الحقيقي.
- **الإحساس انضبط بالقياس.** جرّبت ٥ إعدادات (منطقة ميتة، مدى العصا، أقصى سرعة) على نفس المسارات بنفس اللاعب الآلي على ٢٦ مرحلة. الأفضل: **منطقة ميتة ٠٫١٢، مدى ٠٫١٥ من عرض الشاشة، سرعة ١٫٧٠/١٫١٠** وحدة بالثانية — نجح ١٤/٢٦ مقابل ١٣ و١٣ و١١ و١٣ للباقي.
- **السرعة صارت أعلى من سرعة المسار المرجعي** (١٫٧٠/١٫١٠ بدل ١٫٤٠/٠٫٩٠)، فالمراوغات الضيقة أرحم.

**القياسات (TestAll):** مركز العصا ٠٫٠٠٠ حركة · ثانية كاملة بأقصى ميل = ١٫١٠٠ مقطع · نص المدى = ٠٫٥٥٠ · أقصى يمين ٠٫٣٤٠ بكل ٠٫٢ ثانية · المرايا −٠٫٣٤٠ · رفع الإصبع ٠٫٠٠٠٠٠ · رفعة وحدة بتطلع مرحلة من ٣ مقاطع (٩ وحدات) بـ٧٫٨ ثانية و٠ رفعة · السحب القديم: ١١ سحبة و١٠ رفعات لنفس المرحلة.

## What is new in 2.4.1 — a floating stick: nothing on the screen until the thumb lands

The first control build (a fixed stick with a visible base) was rejected: "the control is hard and it still covers the screen". What changed:

- **The stick floats.** No permanent element: the field is clean until the thumb lands, the stick appears **at the touch point**, and it is gone the moment the thumb lifts. No permanent ring and no dark disc: a thin ring and a knob at about 34% while in use.
- **The thumb never covers the pair.** The stick sits under the thumb and the pair above it; if a thumb does sit on a twin, the real twin is drawn faint and a full copy appears above the thumb, joined by a line to a shadow on the real spot.
- **The feel was tuned by measurement.** Five settings (dead band, reach, top speed) over the same routes with the same scripted player on 26 levels. The winner: **dead band 0.12, reach 0.15 of the screen width, speed 1.70/1.10** field units per second — 14/26 levels against 13, 13, 11 and 13 for the rest.
- **The top speed is above the route search's** (1.70/1.10 against 1.40/0.90), so tight dodges are more forgiving than the level data assumed.

**Measured (TestAll):** stick centre 0.000 creep · one second at full tilt = 1.100 segments · half the reach = 0.550 · full tilt right 0.340 per 0.2 s · mirrored −0.340 · lift the finger 0.00000 · one hold climbs a three-segment level (9 units) in 7.8 s with 0 lifts · the old drag needs 11 strokes and 10 lifts for the same level.

## ما الجديد في ٢٫٣٫٦ — تدرّج حقيقي لنمط «ظلام»

- الشرائح انشالت بالكامل. صار لكل جهة تدرّجان خطّيان حقيقيان (linear gradient shader) متطابقان عند نقطة الوصل، فالظلام يبدأ من ‎#0B0510‎ عند حدود الملعب (٩٧٪ فوق، ٩٠٪ تحت) ويخف تدريجياً لحد النافذة الواضحة حوالين التوأمين.
- فحص بكسل على عمود واحد من فوق لتحت: أكبر فرق بين صفّين متتاليين داخل التدرّج = ٤ من ٢٥٥ (فوق وتحت). أي قفزات أكبر بالصورة هي عناصر مرسومة (خط التحذير، التوأمين) مش التدرّج.
- النافذة الواضحة ما تغيّرت: ‎(251,243,222)‎ حول التوأمين، والحدود ‎(30,24,32)‎ فوق و‎(57,51,56)‎ تحت.

## What is new in 2.3.6 — a real gradient for the dark style

- The strips are gone. Each side is now two true linear gradient shader passes, matched exactly where they meet: the dark starts at #0B0510 at the field's border (97% above, 90% below) and thins out toward the clear window around the twins.
- Pixel check down a single column: the largest difference between two neighbouring rows inside the fade is 4 of 255, top and bottom. The bigger jumps in the image are drawn elements (the warning line, the twins), not the fade.
- The clear window is unchanged: (251,243,222) around the twins, borders (30,24,32) above and (57,51,56) below.

## ما الجديد في ٢٫٣٫٥ — نمط «ظلام» صار ظلام فعلي

- **العلّة:** الظلام كان مرسوم كتلات مستطيلات شفافة فوق بعض (٣ درجات)، فطلعت باندات رمادية فاتحة وحدود حادة — والرمادي هو خليط الكريمي مع البنفسجي بنص شفافية، مش ظلام.
- **الإصلاح:** صار تدرّج حقيقي بتسعين شريحة رقيقة بلون إطار اللعبة نفسه (بنفسجي غامق جدًا ‎#170A21‎)، كل شريحة أفتح شوي كل ما قرّبت من التوأمين. الحدود صارت غامقة (٩٧٪ فوق، ٨٦٪ تحت) والتدرّج أسرع عند الحدود، فالعين بتحس ظلام فعلي، والمدى المقصود (نافذة واضحة حوالين التوأمين) ما تغيّر.
- النتيجة مقيسة بالبكسل: أعلى الملعب ‎(26,11,34)‎ ← نافذة واضحة ‎(251,243,222)‎ ← أسفل الملعب ‎(117,106,111)‎، بلا أي حدّ حاد.

## What is new in 2.3.5 — the dark style is actually dark

- **The cause:** the dark was three stacked translucent rectangles, which read as pale grey bands with hard edges; grey is what cream plus a half-transparent violet looks like, not darkness.
- **The fix:** a real ramp of ninety thin strips in the game's own near-black violet (#170A21), each one lighter as it nears the twins. The edges are deep (97% above, 86% below) and the ramp is steep at the borders, so the eye reads darkness, while the intended window around the pair is unchanged.
- Measured in pixels: the top of the field (26,11,34) → the clear window (251,243,222) → the bottom (117,106,111), with no hard edge anywhere.

## ما الجديد في ٢٫٣٫٤ — الأنماط التلاتة صارت تشتغل

- **السبب:** أزرار النمط بالرئيسية كانت توصل لفرع بالكود بيرجع بدون ما يعمل شي (فرع ثاني ميت كان فيه المعالجة). فما كان يتبدّل غير اللون… ولا حتى اللون: النمط كان ثابت على «عادي».
- **الإصلاح:** الضغط على «عادي/سباق/ظلام» بيبدّل النمط فعلاً، بيحفظه بالـsave، والمستوى الجاي بيبدأ فيه.
- **علّة تانية انكشفت:** بنمط «سباق» كانت الإعادة بتقتل اللاعب فورًا (ساعة الجولة ما كانت بتتصفّر عند الإعادة، فالهدف كان محسوب من أول المحاولة). صارت الإعادة تبدأ جولة جديدة بساعة من الصفر.
- فحص آلي جديد (٣٤ فحص): كل نمط بيتبدّل وينحفظ وينقرأ من الـsave، المستوى بيبدأ بالنمط، وكل نمط بيوصل للباب وبتطلع شاشة الفوز، وكل نمط بيموت وبيعيد بلا تعليق. وكل أبواب الرئيسية بتفتح شاشاتها والرجوع بيرجّع للرئيسية.

## What is new in 2.3.4 — the three styles actually work

- **The cause:** the style chips on the home screen reached a branch that returned without doing anything; the real handler sat in a dead duplicate block below it, so the mode never changed.
- **The fix:** tapping normal / race / dark switches the mode, saves it, and the next level starts in it.
- **A second bug it uncovered:** in race style a retry killed the player instantly, because the run clock was not reset on retry while the race goal reads that clock. A retry is now a fresh run from zero.
- A new automated check (34 checks): every style switches, saves, reads back from the save, starts the level, reaches the doors, shows the clear card, dies and retries without hanging; and every home door opens its screen with back returning home.

## ما الجديد في ٢٫٣٫٣ — زر الإعلان يشتغل، وحركة أنعم

- **زر «شاهد إعلان» صار يشتغل دايمًا:** كان الزر ما بينرسم إلا إذا كان في إعلان محمَّل، فكان يبان كأنه معطّل. صار يظهر دائمًا مع بطاقة الإعادة: إذا في إعلان بيفتحه، وإذا ما في (بلا نت أو ما في تعبئة) بيعطي نفس المكافأة — محاولة محمية ٤ ثواني — وبيكتب على الزر «حماية تجريبية — الإعلان غير متاح» وبيرفع رسالة توضّح إن الإعلان مو متاح.
- **حركة أنعم:** كل شاشة قائمة بتدخل بارتفاع خفيف وتلاشي متدرّج بدل ما تقطع؛ التوأمين بالرئيسية بيتنفّسوا وقت الانتظار، ولمّا تدوس عليهم بيعملوا قرفصة ثم نطّة بتباطؤ في النهاية ومالان خفيف وهبوط مرن؛ الضغط على أي باب بيغوّره مكانه شوي (إحساس اللمس)؛ ونجوم شاشة الفوز بتنطّ واحدة ورا التانية بترتداد بدل ما تكبر بخط مستقيم.

## What is new in 2.3.3 — the ad button works, and smoother motion

- **The rewarded button always works:** it used to be laid out only when an ad had already loaded, so it looked broken. It is always on the retry card now: with an ad it opens it, without one (no network, no fill) it hands out the same reward — a four-second shield — and the button itself says «حماية تجريبية — الإعلان غير متاح», with a message explaining why.
- **Smoother motion:** every menu screen enters with a short rise and an eased fade instead of a cut; the home twins breathe while they wait, and a tap gives them a crouch, an eased jump with a slight lean and a springy landing; a pressed door sinks a little; and the win-screen stars pop one after another with an overshoot instead of growing in a straight line.

## ما الجديد في ٢٫٣٫٢ — أبواب أحلى ومراحل أطول

- **الأبواب الأربعة بالرئيسية صار لها شكل جديد:** كل باب صار كرت كريمي فيه بلوك ملوّن بيحمل أيقونته (فيروزي للخريطة، وردي للتحديات، بنفسجي للإعدادات، ذهبي لكيف تلعب)، وسهم صغير بلون الباب على جهة الخروج، والعنوان والوصف مرتّبين على البلوك — فالأربعة بينقرأوا بلمحة.
- **المراحل صارت أطول:** العالم الخامس والسادس (المراحل ٤١–٦٠) صارت تلات مقاطع بدل مقطعين — ارتفاع العالم ٦٫٠ ← ٩٫٠ وحدات، والمرحلة ٤١ صار فيها ١٠٦ حاجز بدل ٧١، وهدف وقتها ٣٩٫٩ ← ٥٨٫٨ ث (×٢٫٨).
- **نقطة حفظ عند كل وصلة:** مو بس عند الوصلة الأولى — الموت بأي مقطع بيرجّعك لآخر وصلة عبرتها (٣٫٠٥ أو ٦٫٠٥)، والنجوم والمفتاح بيضلوا.

## What is new in 2.3.2 — better doors, longer levels

- **The four home doors got a new shape:** each is a cream card with a colour block that carries its icon (teal map, pink challenges, violet settings, gold how-to-play), a small chevron in the tile's colour on the way out, and the title and subtitle set against the block, so the four read apart at a glance.
- **Levels are longer again:** worlds five and six (levels 41–60) now stack three segments instead of two — the world is 6.0 → 9.0 units tall, level 41 carries 106 hazards instead of 71, and its time goal goes from 39.9 to 58.8 seconds (×2.8).
- **A checkpoint at every seam:** not only the first one. A death in any segment restarts at the last seam crossed (3.05 or 6.05), and the shards and the key survive.

## ما الجديد في ٢٫٣٫١ — الرئيسية «البطل بالوسط»

- **التوأمين صاروا الشخصية الرئيسية:** كبيرين في وسط الشاشة كشخصيتين حقيقيتين (بنفس شكل اللعب وأشكاله المشتراة)، وخط متقطّع بينهم يوضّح إن إصبع واحد يحرّك الاتنين.
- **بطاقة «تابع» فوقهم** بنفس زر «تابع» الأصفر، وتحتها صف النمط (عادي/سباق/ظلام) — الاختيار محفوظ مع التقدّم.
- **الأبواب الأربعة حواليهم:** الخريطة، التحديات، الإعدادات، كيف تلعب — بنفس الشبكة، والخريطة صارت تقول «ستة عوالم، ٦٠ مرحلة».
- **اللمس:** كل بطاقة وزر وشريحة نمط بتفتح شاشتها بانتقالها المعتاد؛ الضغط على التوأمين بيخليهم ينطّوا (حركة قصيرة + اهتزاز خفيف).
- **الشريط السفلي بأربع عدادات** متل ما هو: النجوم، المراحل من ٦٠، سلسلة التحديات، نجوم العالم — والأرقام كبرت لتتقرأ على ٧٢٠.

## What is new in 2.3.1 — the hero-in-the-middle home screen

- **The twins are the screen now:** two big characters in the middle, drawn with the same art and the same bought shapes as in play, with a dotted link between them that says one thumb moves both.
- **The continue card sits above them** with the same yellow «تابع» button, and the play-style row (normal / race / dark) below; the choice stays saved with progress.
- **The four doors around them:** map, challenges, settings, how to play on the same grid, and the map tile now reads «ستة عوالم، ٦٠ مرحلة».
- **Touch:** every card, chip and button opens its screen with the existing transition, and tapping the twins makes them hop (a short animation and a light tick).
- **The bottom bar keeps its four counters** — stars, levels of 60, challenge streak, world stars — with larger numbers so they read on a 720-wide screen.

## ما الجديد في ٢٫٣ — مراحل أطول، عالم «قاعة المرايا»، ونمطان

- **مراحل أطول فعلًا:** العوالم من الرابع إلى السادس (المراحل ٣١–٦٠) صارت مقطعين: ارتفاع العالم ٣٫٠ ← ٦٫٠ وحدات، عدد الحواجز يتضاعف (المرحلة ٣١: ٣٧ ← ٧١)، وفيها نقطة حفظ عند الوصلة (٣٫٠٥) — الموت في المقطع الثاني يرجّعك للوصلة، لا لأول المرحلة. هدف الوقت ×١٫٩.
- **عالم سادس «قاعة المرايا»:** عشر مراحل (٥١–٦٠) ببنية مختلفة: فواصل تمتد عرض الممر كله، وفتحة واحدة تتبدّل بين الوسط والحافتين، مع قضبان تمسح الفتحة. ليست تلوينًا لعالم قديم — الشكل نفسه جديد، ومعه اسمه ووصفه «مرايا متعاكسة» في الخريطة وشاشة نهاية العالم.
- **نمطان في الرئيسية:** «عادي»، «سباق» (هدف الوقت قانون: تجاوزه ينهي الجولة)، «ظلام» (مدى الرؤية يضيق من فوق وتحت). الاختيار من صف في الرئيسية ويُحفظ مع التقدّم.
- **إعلانات أثناء اللعب:** شريط سفلي (وحدة Google التجريبية) لا يغطي الملعب — الملعب ينتهي فوقه — وإعلان بمكافأة عند الخسارة يمنح محاولة محمية إن شئت. لا شيء يقطع اللعب من دون اختيارك، واللعبة تعمل لو فشل تحميل أي إعلان.
- **إصلاحات هذه النسخة:** بطاقة الخريطة في الرئيسية صارت تقول عدد العوالم بالكلمات («ستة عوالم، ٦٠ مرحلة») بدل رقم صغير يلتبس؛ أرقام شريط الإحصاءات كبرت ووضحت على ٧٢٠ و١٠٨٠؛ وتلاشي «ظلام» في أسفل الشاشة خفّ فبقيت الأزرار مقروءة.

## What is new in 2.3 — longer levels, the Mirror Hall, and two modes

- **Levels that are actually longer:** worlds four to six (levels 31–60) are two segments each: the world is 3.0 → 6.0 units tall, the hazards double (level 31: 37 → 71), and a checkpoint sits at the seam (3.05), so a death in the second segment restarts there, not at the bottom. The time goal is ×1.9.
- **A sixth world, «قاعة المرايا» (Mirror Hall):** ten levels (51–60) with a structure of its own — dividers across the whole lane with a single slot that alternates between the middle and the edges, plus bars sweeping the slot. Not a recolour: the shape is new, and it has its own name and note in the map and the world-end sheet.
- **Two modes on the home screen:** Normal, Race (the time goal ends the run when missed), and Dark (the visible band narrows from above and below). The picker is a row on the home screen and the choice is saved with progress.
- **Ads during play:** a bottom strip (Google test unit) that the field is laid out above, and a rewarded ad after a death that can shield the next attempt. Nothing interrupts play without your choice, and the game runs if an ad fails to load.
- **Fixed in this build:** the home map tile now says the world count in words («ستة عوالم، ٦٠ مرحلة») instead of a small digit that read wrong; the stats-bar numbers are bigger and clear at 720 and 1080; and dark mode's lower fade is gentler so the controls stay readable.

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

## ما الجديد في ١٫٣ — نهار زجاجي وإطار أخف

الشكل صار نهار بدل ليل: خلفية فاتحة دافئة من فوق ورمادية زرقا من تحت، ضوء شمس ناعم، زجاج فاتح، وألوان البيئة أقل تشبّعاً. الشخصيتان ضلّوا بنفس السماوي والوردي وبقوا أوضح شي بالشاشة، والأزرار اللي بتنضغط إلها تباين قوي.

- كل الشاشات صارت جوّا نفس البرج النهاري: جدران بتضيق لفوق، طوابق زجاج فاتح بلمعة وانعكاس، وشريط صعود.
- الخريطة نفسها: طوابق زجاج فاتح بتضيق لفوق، والطابق اللي إنت عليه مضيء بخط ملوّن والكرتين واقفين عليه.
- الأداء: الخلفية الثابتة (التدرّجات، ضوء الشمس، الطوابق البعيدة، الغبار، شريط الصعود) صارت ترسم مرة وحدة بالذاكرة وتنعرض كل إطار كصورة، بدل ما تنحسب كل إطار. الظلال والتدرّجات التقيلة انشالت من الرسم لكل إطار، والتدرّج الواحد للطابق صار ألوان مسطحة.
- عدد التدرّجات بالرسمة الوحدة نزل من ١١١ لـ ١٩ بشاشة اللعب، والرسم كله صار بلا حجز ذاكرة داخل الحلقة.
- اللعبة صارت تحدّ الإطار بـ ٦٠ بالثانية بدل ما ترسم أسرع من الشاشة.

## ما الجديد في ١٫٦ — ألبوم النجوم

الشكل بس. نصوص اللعبة، المراحل، القواعد، التحكم، وترتيب شاشة اللعب كلهم زي ما هم. اللي تغيّر إن كل شاشة صارت صفحة بألبوم نجوم: خلفية بنفسجية فيها قصاصات ملوّنة مبعثرة، تلة خضرا تحت، وبطاقات كريمي بحدّ حبر غامق وظل صلب مايل.

- الألوان: بنفسجي `#4C2270` للخلفية، كريمي `#FBF3DE` للبطاقات، حبر `#2E1533` لكل حدّ ونص أساسي، وأصفر `#F5B731` للزر الأساسي، وردي `#F2547D`، تركوازي `#25B99A`، أخضر للتلة `#2FA96B`.
- الأزرار صارت أقراص ألبوم: حدّ حبر، ظل نازل، وغطسة خفيفة وقت الضغط. الأساسي أصفر، والثانوي كريمي.
- النجوم صارت نجمة بحدّ حبر (مليانة ذهبي أو فاضية)، والقطع صارت نجوم ذهبية كمان.
- الرئيسية: العنوان «توأم» أبيض بظل بنفسجي، بطاقة «تابع/ابدأ» إلها زر أصفر كبير، تحتها شبكة بطاقات (الخريطة، التحديات، الإعدادات، كيف تلعب)، بطاقة تحدي اليوم، وشريط إحصاءات كريمي.
- الخريطة: صارت عمودين من دوائر ملصقات (٣٢٪ و٦٨٪ من العرض)، بينها خط متقطّع، وكل مرحلة إلها نجومها تحتها، والتاج على المرحلة المكلّلة، وبطاقة كريمي تحت فيها نجوم العالم.
- شاشة اللعب: نفس الترتيب بالحرف (الوقت يسار، المرحلة بالنص، الإيقاف يمين، شريط المهمات، تلميح الإصبع). اللي تغيّر إن اللوح صار كريمي بحدّ حبر والملعب كله محصور جوّاته، والخلفية بنفسجي بقصاصات، والخط بين التوأمين صار خط متقطّع، والعقبات وردي بحدّ حبر، والأبواب أقواس صفرا.
- البطاقات (المرحلة، الإيقاف، النتيجة، نهاية العالم، نهاية اللعبة، التصفير، فشل التحدي) صارت بطاقة كريمي وحدة بحدّ حبر وظل، والزر الأساسي أصفر تحتها.
- الإعدادات والتحديات وكيف تلعب وأشكال التوأم: نفس المحتوى، بطاقات كريمي، مفاتيح تركوازي بحدّ حبر، وشيب «مختار» تركوازي.
- كل شاشات البطاقات صار إلها مقبض سحب صغير فوق، وزر إغلاق دائرة كريمي بحدّ حبر.

## ما الجديد في ٢٫١ — الاسم «قرين» وأيقونة كاملة

- **الاسم الظاهر صار «قرين»**: اسم التطبيق على اللاونشر، عنوان الرئيسية، بطاقة نهاية اللعبة، وسطر الإصدار. الـ`applicationId` بضلّ `app.novyra.tawam` ومفتاح التوقيع ما انلمس، فكل بناء بينزل فوق اللي قبله. كلمة «التوأم» بتبقى بالنصوص اللي بتحكي عن الشخصيتين (تلميح «التوأم بيتبادلوا»، شاشة «أشكال التوأم») لأنها وصف للشخصيتين مش اسم اللعبة.
- **الأيقونة:** الخيار الثاني (الزوج). أيقونة adaptive بطبقتين: خلفية بنفسجية بصفحة الألبوم، وطبقة أمامية قرص كريمي بحدّ حبر فيه التوأمان وشارة النجمة — القرص جوّا المنطقة الآمنة (٦٦dp من ١٠٨dp) فما في قناع لاونشر بيقصّ منه شي. كمان `ic_launcher_round` للأجهزة القديمة، وطبقة `monochrome` للأيقونات الملوّنة بنظام أندرويد ١٣ (بمجلد `-v33` حتى ما تنقرأ على ٢٦). الأيقونات العادية (legacy) بمقاسات ٤٨/٧٢/٩٦/١٤٤/١٩٢، وأيقونة المتجر ٥١٢.
- مولّد الأيقونات `test/IconGen.java` بيرسم كل هالملفات من نفس كود اللعبة (نفس الألوان والحدّ والظل)، فالتبديل بأي وقت بيصير بكود وبينرندر من جديد.

## ما الجديد في ٢٫٠ — إعلانات Google التجريبية (بناء منفصل عن ١٫٩)

هاد بناء تجريبي منفصل، و١٫٩ (versionCode ٢١) بضلّ نسخة اللعبة بدون إعلانات.

- **الـSDK حقيقي، مش إعلان مرسوم.** Google Mobile Ads SDK (play-services-ads 23.6.0) مع معرّفات Google التجريبية: بنر `ca-app-pub-3940256099942544/6300978111` وinterstitial `ca-app-pub-3940256099942544/1033173712`، ومعرّف التطبيق التجريبي `ca-app-pub-3940256099942544~3347511713`. ما بدها حساب AdMob ولا بتربّح شي.
- **البنر بالرئيسية بس:** شريط ٣٢٠×٥٠ فوق الشريط الأخضر تحت، وبيختفي أول ما تدخل المرحلة أو أي شاشة تانية، فما بيغطّي اللعب ولا زر الإعادة.
- **الإعلان الكامل بين المراحل:** بعد كل ٥ مراحل مخلّصة، وبيطلع بعد ما تسكّر بطاقة النتيجة، واللعبة بتوقف وراه لحتى ينقفل. ما بيطلع أبداً عند الخسارة ولا فوق بطاقة.
- **التعامل مع الأخطاء:** كل نداء للـSDK مغلّف — إذا ما تحمّل إعلان (ما في نت، ما في Play Services) اللعبة بتكمل عادي وما بتوقع.
- **البناء صار يدعم AAR:** بدون Gradle، صار build.sh يفكّ كل AAR، ويصرّف موارده بـaapt2، ويدمج مانيفسته بـ`tools/merge_aar.py`، ويكدّس جراره مع `tools/dedupe_jars.py` (بيشيل الجرار اللي كل أصنافها موجودة بمكان تاني)، وبعدها d8 بيطلّع `classes.dex` و`classes2.dex` (multidex أصلي، minSdk ٢٤). متغيّر جديد: `LIBS=/path/to/aars`.

## ما الجديد في ١٫٩ — الخسارة بتحبس اللعب، مؤشر كامل، ورئيسية مرتّبة

- **الخسارة بتحبس المرحلة.** وقت تموت، الوقت والعقبات والتوأم كلهن بيوقفوا، والملعب بيعتم شوي، والشاشة بتضل واقفة على حالة الخسارة. ما في إعادة تلقائية ولا مؤقت بيرجّع المرحلة: الإعادة بس لما تضغط الزر الأصفر. الضغطة بترجّع التوأمين لتحت تماماً زي الأول، بس الساعة وعدد الموتات بيكملوا، فمهمّة الوقت ومهمّة «بلا موت» بضلّوا معناهم.
- **المؤشر الجانبي صار كامل.** شريط الصعود (نقاط + نجمة ذهبية عند ارتفاع التوأمين) كان مرسوم عند حافة اللوح فبينقصه نصّه. صار جوّا الهامش الأيمن للشاشة، كامل، وما بينقص منه شي. ورقم «١٢/٥٠» اللي كان مقصوص انشال من الملعب لأن رقم المرحلة موجود أصلاً بقرص الهيدر، وعدد المراحل الكلي عالخريطة.
- **الرئيسية انرتّبت.** خمس بلوكات (البطاقة الرئيسية، صفّين من بطاقات، تحدي اليوم، شريط الإحصاءات) على شبكة وحدة: نفس الهامش الجانبي، ونفس المسافة بين كل بلوكين، ونفس الزاوية لكل البطاقات. الفراغ الميت تحت انشال، والشريط السفلي صار أرباع متساوية بتنطبق على شبكة البطاقات فوقه. انفحصت على ٧٢٠×١٢٨٠ و١٠٨٠×١٩٢٠ و١٠٨٠×٢٣٤٠ و١٤٤٠×٣١٢٠ و٧٦٨×١٠٢٤ (تابلت ٤:٣)، وعلى الشاشات القصيرة بيصغر الخط والشريط جوّا حدوده بدل ما يتنطّ.

## ما الجديد في ١٫٨ — كل حاجز إله شكله

اللعب ما تغيّر: نفس المراحل، نفس التصادم، نفس التوقيت، نفس النصوص، ونفس ترتيب شاشة اللعب. اللي تغيّر إن كل نوع عقبة صار إله شكل بيقول شو بيعمل، بحدّ حبر وظل نازل وألوان الألبوم.

- **الحيط الثابت:** طوب حجري بحدّ حبر ومونة كريمية، مرصوف بالتبادل. بيقرأ كحيط، مش كخط.
- **الحاجز المتحرك:** شريط وردي بحدّ حبر، وعليه أسهم بيضاء بتشاور على اتجاه حركته (فوق وتحت أو يمين ويسار)، وتحته خطوط حركة خفيفة.
- **البوابة اللي بتومض:** لما تكون مسكّرة شريط وردي بلمبات حبر، ولما تكون مفتوحة عمودين حبر بلمبات صفرا خفيفة، فالفرق بين الحالتين بيبان من نظرة.
- **الحاجز الذهبي:** لوح ذهبي بحدّ حبر وعليه فتحات مفاتيح بعدد أقفاله، فبيبان إنه بدّه مفتاح.
- **الشفرات الدوّارة:** شفرة وردية بحدّ حبر، وقبّة صفرا بمركز حبر، وسهم صغير جانبي بيبيّن إنها بتلف.
- **الحيطة المفاجئة:** قبل ما تطلع، مكانها بيبين خط متقطّع حبر مع وهج أصفر ومثلث تحذير بينبض على الطرفين. ولما تسكّر بتصير شريط أصفر بخطوط حبر مائلة ومثلث تحذير على الطرفين.
- **الأرضية اللي بتطاردك:** شريط وردي بأسنان حبر على حدّه العلوي وتظليل مائل جوّاته، فبيبان إنها جاية عليك.
- **تلميح أول ظهور:** كل نوع جديد بياخد سطر واحد أول مرة يطلع، مرة وحدة بس، متل تلميحات الميكانيكا: «الحاجز الذهبي ما بيفتح غير بالمفتاح»، «الحاجز الوردي بيطلع وينزل: عدّ إيقاعه»، «البوابة اللي بتومض بتفتح وتقفل: امرق وهي فاتحة»، «الشفرات بتلف: خليك بعيد عن طرفها». النوع اللي انشرح بيتخزّن بملف الحفظ (حقل `ob`)، فما بيرجع يتكرر بعد ما تسكّر اللعبة.

## ما الجديد في ١٫٧ — خط الألبوم، إعادة أولاً، وحركة للنوافذ

اللعب ما تغيّر: نفس المراحل والقواعد والنصوص.

- **الخط:** صار خط اللعبة العربي المدوّر **Baloo Bhaijaan 2** بدل خط الجهاز، وهو مرخّص بترخيص **SIL OFL 1.1**. الملفّان `app/assets/fonts/BalooBhaijaan2-Regular.ttf` و`-Bold.ttf` (نسختان ثابتتان من الخط المتغيّر الأصلي، مصنوعتان بـfonttools)، ونص الترخيص كامل بـ`app/assets/fonts/OFL.txt`، والمصدر github.com/google/fonts/tree/main/ofl/baloobhaijaan2.
- **الإعادة عند الخسارة:** بطاقة التحدي اللي ما نجح صارت تبدأ بزر «أعد التحدي» أصفر كبير بعرض البطاقة، وضغطة وحدة بترجّع المرحلة فوراً، و«الخريطة» صارت زر ثانوي أصغر تحته. وزر الإعادة اللي بيطلع بالملعب وقت الموت صار أصفر واضح، وما يختفي لحاله — يضل لحد ما تنضغط.
- **حركة النوافذ:** كل بطاقة (المرحلة، الإيقاف، النتيجة، نهاية العالم، نهاية اللعبة، التصفير، فشل التحدي) بتطلع من تحت مع تلاشي خفيف وارتداد بسيط بـ٢٢٠ مللي، وبتنزل بنفس الطريقة لما تنقفل بـ٢٠٠ مللي، والخلفية بتعتم تدريجياً. شاشة الإعدادات كمان بتدخل من تحت. الحركة ما بتمنع أي ضغطة: أول ما تنقفل البطاقة، الشاشة اللي تحتها جاهزة فوراً.
- `build.sh` صار يرفض يبني إذا الخط مش موجود جوّا الـAPK.

## What is new in 2.1 — the name is Qareen, and a full icon set

- **The visible name is «قرين»**: the launcher label, the home title, the end-of-game card and the
  version line. The `applicationId` stays `app.novyra.tawam` and the signing key is untouched, so every
  build installs over the previous one. The word «التوأم» stays in the texts that talk about the two
  characters (the "the twins swap" tip, the "twins' shapes" screen), because there it means the pair,
  not the game.
- **The icon:** option two (the pair). An adaptive icon with two layers: a violet album-page background,
  and a foreground cream disc with an ink outline holding the twins and the star badge. The disc sits
  inside the 66dp safe circle of the 108dp canvas, so no launcher mask cuts any of it. Also
  `ic_launcher_round` for older devices and a `monochrome` layer for Android 13 themed icons (in a
  `-v33` folder so API 26 never sees it). Legacy icons at 48/72/96/144/192, plus a 512 store icon.
- `test/IconGen.java` renders all of it from the game's own drawing code (same palette, outline and
  shadow), so any change later is a code change and a re-render.

## What is new in 2.0 — Google test ads (a separate build from 1.9)

This is a separate test build. 1.9 (versionCode 21) stays the ad-free game.

- **The real SDK, not a drawn ad.** Google Mobile Ads (play-services-ads 23.6.0) with Google's sample
  units: banner `ca-app-pub-3940256099942544/6300978111`, interstitial
  `ca-app-pub-3940256099942544/1033173712`, and the sample application id
  `ca-app-pub-3940256099942544~3347511713`. No AdMob account is involved and nothing earns.
- **Banner on the home screen only.** A 320x50 strip over the green ground band at the bottom; it hides
  the moment the player leaves the home screen, so it never covers the field or the retry button.
- **A full-screen ad between levels.** After every fifth cleared level, shown once the result card is
  closed, and the game holds still behind it until it is dismissed. It never appears on a death and
  never over a card.
- **Everything is guarded.** Every SDK call is wrapped: if an ad cannot load (no network, no Play
  Services) the game carries on and does not fall over.
- **The build now handles AARs.** Without Gradle, build.sh unpacks each AAR, compiles its resources with
  aapt2, merges its manifest with `tools/merge_aar.py`, drops jars whose classes are already provided
  (`tools/dedupe_jars.py`), and d8 emits `classes.dex` and `classes2.dex` (native multidex, minSdk 24).
  New variable: `LIBS=/path/to/aars`.

## What is new in 1.9 — a death holds the level, the rail is whole, the home screen is on a grid

- **A death holds the level.** When the pair dies, the clock, the hazards and the twins all stop, the
  board dims, and the screen stays on the loss. There is no automatic restart and no timer that brings
  the level back: only the yellow retry button does. Pressing it puts the twins back at the bottom
  exactly as the old respawn did, but the run clock and the death count keep going, so the time mission
  and the no-death mission mean what they always meant.
- **The side rail is whole.** The climb rail (dots plus a gold star at the pair's height) was drawn at
  the board's edge, so half of it fell outside the clip. It now sits in the right margin of the screen,
  entirely inside it. The clipped "12/50" counter is gone from the field: the level number is already
  in the HUD pill and the total is on the map.
- **The home screen is on a grid.** Five blocks (the continue card, two rows of tiles, the daily
  challenge, the stats bar) share one column: the same side margin, the same gutter between every pair
  of blocks, and the same corner radius on every card. The dead space under the column is gone and the
  stats bar is four equal quarters that line up with the tiles above it. Rendered and checked at
  720x1280, 1080x1920, 1080x2340, 1440x3120 and 768x1024 (a 4:3 tablet), where the type and the bar
  scale down instead of running off.

## What is new in 1.8 — every hazard says what it does

The game is unchanged: same levels, same collision, same timing, same texts, same play-screen layout.
What changed is the art: each hazard kind now has a shape that says what it does, drawn in the album
style with an ink outline and a hard shadow.

- **Fixed wall:** a brick wall in ink with cream mortar in a running bond. It reads as masonry, not as a line.
- **Moving barrier:** a pink bar with an ink outline, white chevrons pointing along its travel (up/down or
  left/right) and quiet motion lines behind it.
- **Blinking gate:** closed it is a pink bar with ink lamps; open it is two ink posts with faint yellow
  lamps, so the two states are told apart at a glance.
- **Gold barrier:** a gold slab with an ink outline and one keyhole per lock, so it reads as "needs a key".
- **Spinner blades:** a pink blade with an ink outline, a yellow hub with an ink centre and a small
  rotation arrow at the side.
- **Sudden wall:** before it appears its slot shows as a dashed ink outline with a yellow glow and a
  pulsing warning triangle at both ends; once closed it is a yellow band with diagonal ink hazard
  stripes and a warning triangle at each end.
- **Chasing floor:** a pink band with ink teeth on its top edge and diagonal ink hatching inside.
- **First-appearance line:** each new hazard kind gets one line the first time it shows up, once, like
  the mechanic tips. What has been explained is stored in the save file (field `ob`), so it never comes
  back after a restart.

## What is new in 1.7 — the album face, retry first, and moving sheets

The game is unchanged: same levels, same rules, same texts.

- **The typeface.** The UI now uses **Baloo Bhaijaan 2** instead of the device font, under the **SIL Open
  Font License 1.1**. Two static instances (`app/assets/fonts/BalooBhaijaan2-Regular.ttf` and `-Bold.ttf`)
  were cut from the upstream variable font with fonttools; the full licence text ships as
  `app/assets/fonts/OFL.txt`; the source is github.com/google/fonts/tree/main/ofl/baloobhaijaan2. If the
  asset is ever missing the app falls back to the system face instead of failing, and `build.sh` refuses
  to produce an APK without it.
- **Losing leads with the retry.** A lost challenge card now opens on one full-width yellow "أعد التحدي"
  that restarts the level in a single tap; the map becomes a smaller secondary button beneath it. The
  in-field retry pill shown after a death is the same yellow primary button, and it no longer hides
  itself after a couple of seconds - it waits until it is used.
- **Moving sheets.** Every card (level briefing, pause, result, world clear, game clear, reset, challenge
  failed) rises from below with a light fade and a small bounce in 220 ms, and leaves the same way in
  200 ms while the dim fades with it. The settings screen slides its content in the same way. The motion
  never blocks input: the screen underneath is live the moment a card starts closing.

## What is new in 1.6 — the star album

Look only. The game's texts, the level data, the rules, the controls and the play-screen layout are
unchanged. What changed is that every screen is now a page in a star album: a violet field scattered with
paper confetti, a green hill along the bottom, and cream cards with an ink outline and a hard offset shadow.

- Tokens: `#4C2270` violet field, `#FBF3DE` cream card, `#2E1533` ink for every outline and the main text,
  `#F5B731` primary yellow, `#F2547D` pink, `#25B99A` teal, `#2FA96B` hill green, `#FDF6E3` text on violet.
- Buttons are album discs: ink outline, hard drop shadow, and a small dip while pressed. Primary is yellow,
  secondary cream, destructive pink.
- Stars are ink-outlined (filled gold or hollow), and the collectible shards are gold stars.
- Home: white "توأم" with a violet shadow, the resume/start hero card with one big yellow button, a grid of
  four cards (map, challenges, settings, how to play), the daily card, and a cream stats bar.
- Map: two columns of sticker circles at 32% and 68% of the width, a dashed path between them, each level's
  stars beneath it, the crown badge on crowned levels, and a cream card at the bottom for the world's stars.
- Play: the HUD layout is identical (timer left, level pill centre, pause right, mission strip, one-thumb
  hint). The board is a cream sheet with an ink outline and the field is clipped inside it, the background
  is violet with confetti, the seam between the twins is a dashed ink line, hazards are pink with an ink
  outline, and the doors are yellow arches.
- Every sheet (level briefing, pause, result, world clear, game clear, reset, challenge failed) is one cream
  card with an ink outline and offset shadow, a small grab handle at the top and a cream close chip, with the
  primary yellow button at the bottom.
- Settings, challenges, how to play and the twin shapes keep their content: cream cards, teal toggles with an
  ink outline, and a teal "مختار" chip on the chosen shape.

## What is new in 1.5 — the addictiveness pass

Rules, level data, HUD layout, palette and the 1.4 feel work are untouched.

- **A new mechanic every five levels.** Levels 1-5 teach the plain game. From level 6 the rules change
  every five levels and cycle round a little harder each time: a door that slides (6-10), a wall that
  appears across the lane with a 0.9 s warning (11-15), and the twins trading roles so the finger's
  direction inverts for 4.5 s at a time (16-20). Each one is introduced by a single line the first time
  it ever appears and by nothing else. The mechanic is a modifier on the level, not a change to it.
- **The optional hard path.** Every level carries one gold crown on the far side from its door, high up:
  a detour with real risk. Taking it marks the level crowned (a gold crown on the map, a line on the
  result card) and crowns are the only thing that opens the sixth twin shape.
- **Cosmetics for the twins.** Six shapes - glass, halo, ring, star, flame, crown - bought with stars
  (0, 10, 22, 36, 54) and, for the crown shape, with 8 crowns. Reached from Settings, and the shape
  applies everywhere the twins are drawn.
- **The daily streak.** The three daily challenges were already seeded by date so they are the same all
  day; the streak is now visible on the challenge screen, counts a day only when a challenge is finished,
  and breaks by itself when a day is missed.

## What is new in 1.4 — the feel pass

The rules, the level data, the HUD layout and the colours are untouched. What changed is how the game
answers the player:

- **A reaction to every action.** Ten synthesised effects: tap, shard, key, die, clear, star, unlock, win,
  a soft rise when a level opens (`start`), and a short rush of air when a hazard goes past with less than a
  body's width to spare (`near`). Every one of them comes with a matching haptic, from a 6 ms tick for a
  clean pass to a 26 ms thump for a death.
- **Sparks on a clean pass.** Skim a hazard without touching it and both twins throw a small burst of
  sparks. The check runs about twelve times a second against the closest live hazard.
- **One-tap retry, no card.** The "this level is hard" card is gone. Dying puts a small retry pill at the
  bottom of the field for 2.6 seconds, and after four deaths it stays until it is used. One tap restarts
  the level where it stands: no screen, no confirmation, no waiting. A drag that starts on the pill still
  drags the pair; only a tap on it retries.
- **Smooth changes.** A level or a screen change lifts in from a soft white veil over about a quarter of a
  second, cards slide up into place instead of cutting in, and a ring spreads from the finger on every tap.
  None of it blocks input: the new level is live from its first frame.
- **Music per world.** One seamless loop for each of the five worlds, crossfaded over about a second when
  the world changes. Each loop is a whole number of bars with oscillator frequencies quantised to the loop
  length, so the seam is sample-exact and the loop cannot click.

**Audio rights:** every sound and every loop is synthesised from oscillators and filtered noise by
`tools/genaudio.py` in this repo. There is no sample library, no third-party asset and nothing to license;
the generator can rebuild the two new effects and all five loops (`python3 tools/genaudio.py all`).

## What is in 1.0

- **50 levels in 5 worlds**, three screens tall, camera follows the pair. Every row is a wall with two
  mirrored openings that swap sides row to row; hazards (patrol bars, blinking walls, spinners) sit
  between rows; a key opens the gold barrier; 3 shards per level; a rising floor chases you.
- **Three missions per level**, shown before you start and marked after: collect all 3 shards, finish
  under the time goal, clear it without dying. Missions give stars (0-3); themes unlock with stars.
- **Screens**: home (continue card, world progress, daily challenge teaser), a world map that is a climb of
  ten glass floors per world, level briefing, play HUD with live mission ticks, pause, result card, world-complete
  and game-complete cards, settings, how-to-play, reset confirmation.
- **Daily and weekly challenges**: three per day plus one weekly, deterministic per date, reusing
  existing levels with one twist (fast hazards, mirrored controls, faster floor, no floor). They never
  touch campaign progress.
- Sound and haptics, both switchable.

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

## What is new in 1.3 — daylight glass, lighter frame

Day instead of night: a warm light background at the top of the tower and a cool grey-blue at the bottom, soft
sunlight, light glass, and a calmer environment. The two characters keep their cyan and rose and stay the most
saturated thing on screen; anything tappable keeps a strong contrast.

- Every screen sits in the same daylight tower: inner walls converging upward, light glass floors with a lit
  edge and a reflection, and the climb rail.
- The map is the same tower: light glass floors narrowing upward, the floor you stand on lit with a coloured
  edge and the pair standing on it.
- Performance: the static layer of a frame (the gradients, the sunlight, the far floors, the dust, the rail)
  is now rendered once into a bitmap and blitted every frame instead of being recomputed. The heavy shadow
  and gradient work is gone from the per-frame path, and a floor slab is drawn in flat tones.
- Gradient fills per frame on the play screen went from 111 to 19, the whole frame is allocation-free, and
  the render thread is capped at one frame per vsync instead of drawing faster than the display.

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

No Gradle, no AndroidX. The Android SDK alone is not enough: the build also needs the Eclipse compiler
`ecj.jar`, which ships with neither the SDK nor the JDK.

- **JDK 11+** — only to run `java` and `keytool`; sources are compiled by ecj, not by `javac`.
- **Android build-tools 34** — provides `aapt2`, `d8`, `zipalign`, `apksigner`.
- **`android.jar` for API 34** — from the SDK's `platforms/android-34`.
- **`ecj.jar`** — the Eclipse compiler, a standalone download from `eclipse.dev/eclipse/ecj`. Without it
  `build.sh` stops.

What `build.sh` reads:

| Variable | What it is |
| --- | --- |
| `BT` | build-tools 34 directory (e.g. `.../build-tools/34.0.0`) |
| `AJ` | path to `android.jar` for API 34 |
| `ECJ` | path to `ecj.jar` |
| `PK8` | signing key `.pk8` (not in this repo) |
| `PEM` | signing certificate `.pem` (not in this repo) |
| `OUT` | output APK path, optional |
| `LIBS` | directory of AARs/JARs to link (the ads SDK) |

```
BT=/path/to/build-tools/34.0.0 AJ=/path/to/android-34/android.jar ECJ=/path/to/ecj.jar \
LIBS=/path/to/aars PK8=keys/tawam.pk8 PEM=keys/tawam.cert.pem OUT=out/tawam-2.0-ads-test.apk ./build.sh
```

`LIBS` صار إلزامي من ٢٫٠: الـSDK تبع الإعلانات بيجي AARs والبناء بيربطها بنفسه (شوف قسم ٢٫٠).

**من وين بتجي الـAARs بلا Gradle:** `python3 tools/resolve_aars.py /path/to/aars` — بيمشي على POMs من
maven.google.com (وبيرجع لـrepo1.maven.org للقليل اللي هناك)، وبيحمّل شجرة `play-services-ads` كاملة
(٩٨ قطعة، ~٣٤ ميغا). بعد التنزيل في خطوتين بيدوي: خلي **نسخة وحدة لكل قطعة** (المودول بيجيب نسختين
أحياناً وaapt2 بيرفض)، واحذف `support-*` القديمة (٢٦٫١٫٠) لأنها بتتعارض مع AndroidX وقت الـlink
(«conflicting value for configuration»).

aapt2 compile/link -> ecj -> d8 -> zipalign -> apksigner. `build.sh` refuses an `OUT` name that does not
carry the manifest version, and refuses to build without the font asset inside the APK. The signing key
and the APK are not in this repo.

## Tests

```
SRC=$(find app/src -name '*.java' ! -name 'GameView.java' ! -name 'MainActivity.java' \
      ! -name 'Sfx.java' ! -name 'Music.java' ! -name 'Prefs.java' ! -name 'AndroidGfx.java' \
      ! -name 'Ads.java')   # Ads.java needs android.app and the ads SDK, so it stays out of the
                            # off-device build; the Android build compiles it with the AARs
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
