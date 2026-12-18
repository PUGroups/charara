# النقل إلى كوتلن (Kotlin / libGDX)

**الحالة:** اللعبة اليوم جافاسكربت. لم تُنقل إلى كوتلن، لكن البنية مجهّزة لذلك: النواة نقية وكل ما يخص المتصفح مفصول عنها.

## الطبقات

| الجافاسكربت | الدور | في كوتلن |
|---|---|---|
| `js/core/*` | قواعد اللعبة | وحدة `core` بلا اعتماد على libGDX (Kotlin/JVM، أو Kotlin Multiplatform للمشاركة مع iOS لاحقًا) |
| `js/data/*` | الأشياء، لوحة التروس، الألغاز | `data class` وثوابت، أو ملفات JSON تُقرأ عند التشغيل |
| `js/art/*` | رسم SVG برمجي | يُحوَّل مرة واحدة إلى PNG ويُجمع في أطلس (TexturePacker) |
| `js/view/*`, `js/main.js` | الشاشات والمدخلات والصوت | `Screen` و`Stage` في libGDX |

## قواعد النواة (تُحترم في `core` و`data`)

- لا `window` ولا DOM ولا `Date` ولا `Math.random`. الوقت يصل في `intent.now`، والعشوائية من `Rng` ببذرة.
- حالة واحدة بيانات صرفة (`GameState`) تتغير فقط عبر `Game.dispatch(state, intent): List<Event>`.
- الواجهة تقرأ الأحداث وتتفاعل معها ولا تعدّل الحالة بنفسها.
- كل ملف يبدأ بتعليق يذكر ما يقابله في كوتلن.

## خريطة الملفات

| ملف جافاسكربت | ما يقابله في كوتلن | ملاحظة |
|---|---|---|
| `core/util.js` `Rng` | `class Rng(seed: Int)` | خوارزمية mulberry32. حسابات `Int` تلتف كما في `Math.imul`؛ استعمل `ushr` بدل `>>>` |
| `core/util.js` `Text.norm` | `object Text` | نفس نطاقات الحروف في `Regex` |
| `core/geo.js` | `object Geo` | `gearPoints(r)` يعيد مضلّعًا للرسم |
| `core/gears.js` | `object Gears`، `Board`، `GearResult` | الهندسة والمحاكاة؛ `evaluate` يعيد التصادم والتوصيل والحل |
| `core/wheel.js` | `class Wheel` | السحب والنقر والتراجع، ويُنادى من `InputListener` |
| `core/lock.js` | `LockState` + `object Lock` | الأجوبة تُقارن بعد التطبيع |
| `core/game.js` | `GameState`، `sealed interface Intent`، `sealed interface Event`، `Game` | الحدث `{t:"found"}` يصبح `Event.Found` وهكذا |
| `data/*.js` | `Items`، `Board`، `Riddles` | البيانات نفسها بلا تغيير |
| `art/*.js` | أطلس PNG | انظر قسم الرسم |
| `view/stage.js` | `Stage` + `OrthographicCamera` | التحريك الأفقي = `camera.position.x`، والنقرة = `unproject` ثم `Intent.Tap(x, y, k)` |
| `view/gearsheet.js`, `view/locksheet.js`, `view/hud.js`, `view/dialogs.js` | `Screen` و`Table` في Scene2D | المنطق كله يبقى في النواة |
| `view/audio.js` | `Sound` من ملفات `.ogg` قصيرة | الملف يذكر الترددات والمدد لتسجيلها أو توليدها |
| `main.js` | `GameScreen` | حفظ التقدم: `Preferences` وتسلسل `GameState` إلى JSON |

## الإحداثيات

- المشهد 1400 × 800، ولوحة التروس 400 × 260، ومحور y في SVG لأسفل. في libGDX محور y لأعلى: اقلب y عند الرسم فقط (`y' = height - y`) ولا تغيّر البيانات ولا النواة.
- زاوية الدوران في `items.js` (`rot`) بالدرجات باتجاه عقارب الساعة في SVG؛ اعكس إشارتها عند الرسم.

## الرسم

libGDX لا يرسم SVG. الأرخص أن تُصدَّر الرسوم مرة واحدة:

1. اكتب نصًّا بسيطًا يشغّل `AL.Art.item(it)` و`AL.Art.sceneBack()` في المتصفح ويحفظ كل SVG.
2. حوّلها إلى PNG بـ resvg أو Inkscape (حجم الجهاز × 2).
3. اجمعها في أطلس واحد، والمشهد في طبقات: خلفية، آلة وباب، أشياء، مقدمة.

## الخط العربي: أهم عقبة في libGDX

`BitmapFont` في libGDX لا يشكّل الحروف العربية (الاتصال) ولا يعرف الاتجاه من اليمين لليسار. الخيارات:

- معالجة النص قبل الرسم (تشكيل + bidi، مثل ICU4J) مع خط يحوي أشكال العرض (Presentation Forms).
- أو رسم النصوص بـ Android Canvas/`StaticLayout` إلى نسيج.
- أو استعمال Compose Multiplatform (أو Android Views) للنصوص، فهو يشكّل العربية أصليًّا، ويبقى libGDX للمشهد فقط.

اللعبة كثيفة بالنصوص العربية (ألغاز وأزرار وحروف عجلة)، فهذه نقطة القرار الأولى.

## الاختبارات

انقل `web/tests/core.test.js` إلى JUnit بنفس التأكيدات. أهمها: حل لوحة التروس **وحيد** (جرّب كل توزيع للتروس الثلاثة على المسامير)، وكل جواب قابل للتكوين من حروف العجلة، ومسار لعب كامل من أول نقرة إلى فتح الباب. إن نجحت هذه في كوتلن فالنواة صحيحة.

## بناء APK

لم يُضَف ملف بناء الآن لأنه لا يوجد مشروع كوتلن. عند إنشاء مشروع Gradle للأندرويد يُضاف `.github/workflows/android.yml` يقوم بـ: سحب المستودع، إعداد JDK 17، تشغيل اختبارات النواة، `./gradlew assembleDebug`، ثم رفع الـ APK كملف ناتج للبناء.

## خطوات النقل المقترحة

1. وحدة `core` بكوتلن مع نقل الاختبارات (يوم أو يومان).
2. البيانات والأطلس.
3. شاشة المشهد ثم لوحة التروس ثم القفل.
4. الصوت والحفظ وغلاف الأندرويد.
5. ملف بناء APK.
