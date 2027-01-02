package com.pugroups.charara

import com.badlogic.gdx.graphics.Color
import com.pugroups.charara.logic.LevelType
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * The short lessons: for every kind of game a small moving picture of its first move, and two lines of words. The finger is only a
 * round mark of light. Everything is drawn about (cx, cy) in a field of 520 x 300.
 */
internal object HowArt {
    const val W = 520f
    const val H = 300f
    private const val LOOP = 3.8f

    fun words(t: LevelType): Pair<String, String> = when (t) {
        LevelType.MATCH3 -> "بدّل جوهرتين متجاورتين لتصفّ ثلاثًا من لون واحد." to "عدد الحركات محدود، فابدأ بما يحقق الهدف."
        LevelType.WORDS -> "مرّر إصبعك على الحروف لتكوّن كلمة، فتظهر في الشبكة." to "خمس كلمات خاطئة تُفقدك قلبًا."
        LevelType.RIDDLE -> "اقرأ اللغز، ثم كوّن الجواب من الحروف." to "خمس إجابات خاطئة تُفقدك قلبًا."
        LevelType.HIDDEN -> "ابحث في الغرفة عن الأشياء المرسومة في الأسفل والمسها." to "عشر لمسات خاطئة تُفقدك قلبًا."
        LevelType.ATTIC -> "المس الأشياء لتجمعها، ثم استعملها لتفتح الباب." to "لا خسارة هنا، وتقدّمك محفوظ."
        LevelType.WATER -> "المس أنبوبًا ثم آخر لتسكب اللون على مثله أو في أنبوب فارغ." to "لك خمس مرات تراجع إذا علقت."
        LevelType.NUTS -> "المس برغيًا ثم آخر لتنقل الصامولة إلى لونها أو إلى برغي فارغ." to "لك خمس مرات تراجع إذا علقت."
        LevelType.RECTS -> "اسحب مستطيلًا فيه رقم واحد، وعدد خلاياه يساوي الرقم." to "ثلاثة مستطيلات خاطئة تُفقدك قلبًا."
        LevelType.ARROWS -> "المس سهمًا طريقه خالٍ ليخرج في اتجاه رأسه." to "كل اصطدام يُنقص محاولة، ولك ثلاث."
        LevelType.BLOCKS -> "اسحب القطع إلى اللوحة، واملأ صفًا أو عمودًا ليختفي." to "تنتهي المحاولة إذا لم يبقَ مكان لأي قطعة."
        LevelType.PICS -> "ابحث عن كلمة كل صورة، ومرّر إصبعك على حروفها في خط مستقيم." to "خمس كلمات خاطئة تُفقدك قلبًا."
        LevelType.PROVERB -> "مرّر على حروف متجاورة لتكشف كلمات الحكمة." to "الصور تدلّك، وخمس محاولات خاطئة تُفقدك قلبًا."
        LevelType.TRIVIA -> "اقرأ السؤال والمس الجواب الصحيح." to "الخطأ الثاني يُفقدك قلبًا."
        LevelType.BUS -> "المس حافلة طريقها خالٍ لتقف في الموقف ويركب ركّاب لونها." to "المواقف ثلاثة، فلا تملأها بألوان لا ينتظرها أحد."
        LevelType.RINGS -> "أدر الحلقة بإصبعك حتى تخرج الحلقات الأخرى من فتحتها." to "خمس صدمات تُفقدك قلبًا."
        LevelType.PLANKS -> "المس برغيًا ثم ثقبًا فارغًا، فيسقط اللوح الذي لا يمسكه شيء." to "انتبه: قد يعترض برغيٌّ آخر اللوح فيبقى ويغطّي الثقوب، وتخسر إذا لم يبقَ ثقب فارغ."
        LevelType.PATH -> "ارسم الطريق بإصبعك من الكرة إلى النجمة دون أن تمسّ الجدران." to "انتبه للوقت."
        LevelType.ROPES -> "اسحب طرف الحبل إلى خطّاف فارغ حتى لا يتقاطع حبلان." to "عدد الحركات محدود."
        LevelType.BANDS -> "المس رباطًا لا شيء فوقه، واجمع ثلاثة من لون واحد." to "لا تدع الشريط يمتلئ."
        LevelType.CUBES -> "المس مكعبًا طريق سهمه خالٍ ليطير. اسحب لتدير الكتلة." to "خمس صدمات تُفقدك قلبًا."
        LevelType.WOOL -> "المس خيطًا لينتقل إلى صندوق لونه، ثلاثة خيوط لكل صندوق." to "الأوتاد قليلة، فابدأ بلون الصندوق المفتوح."
        LevelType.TILES -> "المس البلاطات المكشوفة، وثلاث متشابهات تختفي." to "لا تدع الشريط يمتلئ."
        LevelType.GOODS -> "انقل البضائع بين الرفوف، وثلاث متشابهات على رف واحد تُباع." to "عدد الحركات محدود، فلا تملأ كل الأماكن."
        LevelType.LIGHT -> "المس مرآة لتديرها، وأوصل الضوء إلى الفوانيس بألوانها." to "لونان معًا يصنعان لونًا جديدًا، وعدد التدويرات محدود."
        LevelType.LOOM -> "المس البكرات لتنسج السجادة كما في النموذج." to "كل خيط جديد يمر فوق ما سبقه، فالترتيب هو السر."
        LevelType.LOCK -> "أدر الحلقات حتى تصطف الفتحات في الأعلى ويمر المفتاح." to "جواهر الحلقة تدل على الحلقات التي تدور معها، وما على يسار الفتحة يدور بالعكس."
        LevelType.COGS -> "ركّب التروس على الأوتاد حتى تدور كل عجلات النجوم." to "ترسان متلامسان يدوران في اتجاهين متعاكسين، وعدد التركيبات محدود."
        LevelType.POT -> "اسحب قطع الجرّة إلى أماكنها حتى تكتمل." to "أدر الجرّة بإصبعك، وتتبّع خطوط الزخرفة. لإخراج قطعة اسحبها إلى الأسفل."
        LevelType.TOWER -> "ركّب البلاطات الناقصة بحيث تتطابق الألوان المتجاورة." to "أدر البرج لترى كل الجهات. لإخراج بلاطة اسحبها إلى الأسفل."
        LevelType.SAND -> "احفر في التراب طريقًا ينزل منه الرمل إلى زجاجته." to "لكل زجاجة لون عنقها، فلا تدع الألوان تختلط."
        LevelType.PORT -> "حمّل كل الصناديق على السفينة، ثم اجعلها متوازنة." to "الأثقل والأبعد عن الصاري يميل بها أكثر. المس صندوقًا على السفينة لتعيده."
        LevelType.HEAP -> "خذ من الصندوق ما لا يغطيه شيء، وثلاثة متشابهة تختفي." to "لا تدع الرف يمتلئ."
        LevelType.TILT -> "اضغط واسحب لتميل اللوحة وتتدحرج الكرة إلى الكأس." to "اجمع النجوم أولًا لتفتح الكأس، واحذر الحفر."
        LevelType.BRIDGE -> "اسحب من نقطة إلى نقطة لتضع عارضة، ثم اضغط انطلق." to "المثلثات أقوى من المربعات. المس عارضة لتزيلها."
        LevelType.SHADE -> "ابنِ أبراجًا يملأ ظلها الرسم على الجدارين معًا." to "كل برج يُلقي ظله على الجدارين، والمكعبات معدودة. اسحب لتدير الساحة."
        LevelType.FLOOR -> "اسحب بإصبعك لتتدحرج الكرة حتى الجدار وتلوّن طريقها." to "لوّن كل البلاط قبل أن تنتهي الدحرجات."
        LevelType.CANAL -> "المس الحجر ليدور، وأوصل ماء النبع إلى كل الأزهار." to "كل زهرة تريد ماء لونها، وعدد التدويرات محدود."
        else -> LandHow.of(t).let { it.words to it.rule }
    }

    private val RED = Pal.hex("#e5533f"); private val BLUE = Pal.hex("#3f86ee"); private val GREEN = Pal.hex("#43b85c")
    private val YEL = Pal.hex("#f6c21f"); private val PUR = Pal.hex("#a259e6"); private val WOOD = Pal.hex("#c98f50")
    private val CREAM = Pal.hex("#fff3da"); private val DARK = Pal.hex("#2b1a0f"); private val SLOT = Pal.hex("#3a281a")

    private fun dark(c: Color, k: Float) = mix(c, Pal.BLACK, 1f - k)
    private fun mv(u: Float, a: Float, b: Float) = Kit.smooth((u - a) / (b - a))
    private fun press(u: Float, at: Float) = (1f - kotlin.math.abs(u - at) / 0.05f).coerceIn(0f, 1f)

    fun draw(p: Painter, type: LevelType, cx: Float, cy: Float, time: Float) {
        val u = time % LOOP / LOOP
        p.rrect(cx - W / 2f, cy - H / 2f, W, H, 26f, Pal.hex("#120b06"))
        p.rrect(cx - W / 2f + 3f, cy - H / 2f + 3f, W - 6f, H - 6f, 23f, Pal.hex("#2a1c12"))
        fun x(v: Float) = cx + v
        fun y(v: Float) = cy + v
        /** The finger: a mark of light, smaller while it presses. */
        fun finger(fx: Float, fy: Float, down: Float) {
            val r = 25f - 6f * down
            if (down > 0f) p.ring(x(fx), y(fy), 28f + 16f * (1f - down), Pal.GOLD, 0.8f * down)
            p.circle(x(fx), y(fy), r + 4f, Pal.hex("#b9741a"), 0.55f)
            p.circle(x(fx), y(fy), r, Pal.WHITE, 0.62f)
            p.circle(x(fx), y(fy), r * 0.45f, Pal.GOLD, 0.9f)
        }
        fun cell(fx: Float, fy: Float, s: Float, c: Color, r: Float = 0.2f) {
            p.rrect(x(fx) - s / 2f, y(fy) - s / 2f + s * 0.05f, s, s, s * r, dark(c, 0.65f))
            p.rrect(x(fx) - s / 2f, y(fy) - s / 2f, s, s * 0.94f, s * r, c)
        }
        fun letter(s: String, fx: Float, fy: Float, size: Float, c: Color = DARK) = p.text(s, x(fx), y(fy) + 1f, size, c, Al.C, Fonts.BOLD)
        fun glow(fx: Float, fy: Float, r: Float, a: Float) { if (a > 0f) p.glow(x(fx), y(fy), r, Pal.GOLD, a.coerceIn(0f, 1f)) }

        when (type) {
            LevelType.MATCH3 -> {
                val k = mv(u, 0.28f, 0.42f); val go = mv(u, 0.5f, 0.66f)
                val g = arrayOf(intArrayOf(3, 1, 0, 4), intArrayOf(0, 0, 2, 1), intArrayOf(4, 3, 1, 2))
                for (r in 0..2) for (c in 0..3) {
                    var gx = (c - 1.5f) * 84f; var gy = (r - 1f) * 84f; var s = 72f
                    cell((c - 1.5f) * 84f, (r - 1f) * 84f, 80f, SLOT)
                    if (r == 0 && c == 2) gy += 84f * k
                    if (r == 1 && c == 2) gy -= 84f * k
                    if ((r == 1 && c < 2) || (r == 0 && c == 2)) s *= 1f - go
                    if (s > 2f) p.sprite("gem" + g[r][c], x(gx), y(gy), s)
                }
                for (i in 0..2) glow((i - 1.5f) * 84f, 0f, 80f, 0.8f * sin(go * PI.toFloat()))
                finger(42f, -84f + 84f * k, if (u in 0.2f..0.44f) 1f else 0f)
            }
            LevelType.WORDS, LevelType.RIDDLE -> {
                val ls = listOf("ق" to (0f to -62f), "م" to (84f to 0f), "ر" to (0f to 62f), "س" to (-84f to 0f))
                val riddle = type == LevelType.RIDDLE
                val oy = 45f
                if (riddle) { p.rrect(x(-230f), y(-138f), 460f, 50f, 18f, CREAM); p.text("ينير الليل ويتغيّر كل يوم", x(0f), y(-113f), 27f, DARK, Al.C, Fonts.MED) }
                val a = mv(u, 0.12f, 0.32f); val b = mv(u, 0.32f, 0.54f); val done = u > 0.58f
                val yb = if (riddle) -62f else -106f
                for (i in 0..2) { cell(62f - 62f * i, yb, 54f, if (done) YEL else SLOT); if (done) letter("قمر"[i].toString(), 62f - 62f * i, yb, 32f) }
                val s = if (riddle) 0.64f else 0.84f
                p.circle(x(0f), y(oy + (if (riddle) 24f else 0f)), 118f * s, Pal.hex("#3d2a1a"))
                fun px(i: Int) = ls[i].second.first * s
                fun py(i: Int) = ls[i].second.second * s + oy + (if (riddle) 24f else 0f)
                val fx = if (b > 0f) Kit.lerp(px(1), px(2), b) else Kit.lerp(px(0), px(1), a)
                val fy = if (b > 0f) Kit.lerp(py(1), py(2), b) else Kit.lerp(py(0), py(1), a)
                if (u > 0.1f && u < 0.72f) { if (b > 0f) Kit.capsule(p, x(px(0)), y(py(0)), x(px(1)), y(py(1)), 12f, YEL); Kit.capsule(p, x(if (b > 0f) px(1) else px(0)), y(if (b > 0f) py(1) else py(0)), x(fx), y(fy), 12f, YEL) }
                for (i in 0..3) { val on = u > 0.1f && u < 0.72f && (i == 0 || (i == 1 && a >= 1f) || (i == 2 && b >= 1f)); p.circle(x(px(i)), y(py(i)), 32f * s, if (on) YEL else Pal.hex("#cf9b33")); letter(ls[i].first, px(i), py(i), 34f * s) }
                finger(fx, fy, if (u in 0.08f..0.58f) 1f else 0f)
            }
            LevelType.PICS -> {
                p.rrect(x(-46f), y(-140f), 92f, 92f, 18f, CREAM); p.sprite("item_key", x(0f), y(-94f), 74f)
                val rows = listOf("سمفتاحر", "ندرلبكوي")
                val k = mv(u, 0.15f, 0.55f); val found = u > 0.6f
                if (u > 0.12f) Kit.capsule(p, x(87f), y(2f), x(87f - 232f * k), y(2f), 48f, if (found) GREEN else YEL, 1f)
                for (r in 0..1) for (i in 0..6) { val lx = 145f - i * 58f + (if (r == 1) 0f else 0f); letter(rows[r][i].toString(), lx, 2f + r * 62f, 36f, if (r == 0 && i in 1..5 && u > 0.12f && lx >= 87f - 232f * k - 10f) DARK else CREAM) }
                if (found) Kit.check(p, x(40f), y(-60f), 34f, GREEN)
                finger(87f - 232f * k, 2f, if (u in 0.12f..0.58f) 1f else 0f)
            }
            LevelType.PROVERB -> {
                val rows = listOf("صبر", "ظفر")
                val pts = floatArrayOf(84f, -30f, 0f, -30f, -84f, -30f)
                p.sprite("item_hourglass", x(0f), y(-104f), 74f)
                val k = mv(u, 0.15f, 0.5f) * 2f; val i0 = k.toInt().coerceAtMost(1); val f = k - i0
                val fx = Kit.lerp(pts[2 * i0], pts[2 * i0 + 2], f)
                for (r in 0..1) for (c in 0..2) cell(84f - 84f * c, -30f + 84f * r, 78f, CREAM)
                if (u > 0.12f) Kit.capsule(p, x(84f), y(-32f), x(fx), y(-32f), 52f, if (u > 0.55f) GREEN else YEL)
                for (r in 0..1) for (c in 0..2) letter(rows[r][c].toString(), 84f - 84f * c, -32f + 84f * r, 42f)
                if (u > 0.55f) p.text("صبر", x(0f), y(118f), 32f, Pal.GOLD, Al.C, Fonts.BOLD) else p.text("• • •", x(0f), y(118f), 32f, Pal.MUTED, Al.C, Fonts.BOLD)
                finger(fx, -30f, if (u in 0.12f..0.54f) 1f else 0f)
            }
            LevelType.HIDDEN, LevelType.ATTIC -> {
                val attic = type == LevelType.ATTIC
                val item = if (attic) "item_key" else "item_lantern"
                p.rrect(x(-236f), y(-10f), 472f, 12f, 4f, WOOD)
                for ((i, n) in listOf("item_book", "item_pot", "", "item_clock", "item_cup").withIndex()) if (n.isNotEmpty()) p.sprite(n, x(-176f + i * 88f), y(-52f), 80f)
                val k = mv(u, 0.42f, 0.62f)
                for (i in -1..1) { p.rrect(x(i * 96f - 42f), y(44f), 84f, 84f, 16f, SLOT) }
                if (attic) p.sprite("item_padlock", x(96f), y(86f), 66f) else { p.sprite("item_compass", x(96f), y(86f), 60f, 0.35f); p.sprite("item_mirror", x(-96f), y(86f), 60f, 0.35f) }
                if (!attic && k < 1f) p.sprite(item, x(0f), y(86f), 60f, 0.3f)
                val tx = if (attic) 96f * mv(u, 0.7f, 0.84f) else 0f
                p.sprite(item, x(tx), y(Kit.lerp(-52f, 86f, k)), Kit.lerp(80f, 62f, k) * (1f + 0.3f * sin(k * PI.toFloat())))
                glow(tx, 86f, 90f, 0.7f * sin(mv(u, if (attic) 0.8f else 0.6f, 0.95f) * PI.toFloat()))
                val a = mv(u, 0.08f, 0.32f)
                finger(Kit.lerp(170f, 0f, a), Kit.lerp(60f, -52f, a), press(u, 0.38f))
            }
            LevelType.WATER, LevelType.NUTS -> {
                val nut = type == LevelType.NUTS
                val k = mv(u, 0.5f, 0.72f)
                fun tube(tx: Float, ty: Float, cs: List<Color>) {
                    if (nut) { p.rrect(x(tx) - 6f, y(ty) - 108f, 12f, 200f, 5f, Pal.hex("#c3ccd6")); p.rrect(x(tx) - 48f, y(ty) + 88f, 96f, 14f, 6f, Pal.hex("#9aa5b1")) }
                    else { p.rrect(x(tx) - 40f, y(ty) - 104f, 80f, 206f, 22f, Pal.hex("#8fa6c4")); p.rrect(x(tx) - 34f, y(ty) - 102f, 68f, 198f, 18f, Pal.hex("#1b2838")) }
                    for ((i, c) in cs.withIndex()) if (nut) Kit.ngon(p, x(tx), y(ty) + 66f - i * 46f, 46f, 23f, 6, 0f, c) else p.rrect(x(tx) - 34f, y(ty) + 50f - i * 46f, 68f, 46f, if (i == 0) 16f else 2f, c)
                }
                val up = -16f * mv(u, 0.2f, 0.28f) * (1f - mv(u, 0.74f, 0.82f))
                val moved = k >= 1f
                tube(-90f, 14f + up, if (k > 0f) listOf(BLUE, RED) else listOf(BLUE, RED, YEL))
                tube(90f, 14f, if (moved) listOf(YEL, YEL, YEL) else listOf(YEL, YEL))
                if (k > 0f && !moved) {
                    val hx = Kit.lerp(-90f, 90f, k); val hy = -110f - 30f * sin(k * PI.toFloat())
                    if (nut) Kit.ngon(p, x(hx), y(hy), 46f, 23f, 6, 0f, YEL) else { p.rrect(x(hx) - 26f, y(hy) - 16f, 52f, 32f, 16f, YEL) }
                }
                glow(90f, 0f, 150f, 0.6f * sin(mv(u, 0.74f, 0.95f) * PI.toFloat()))
                val a = mv(u, 0.28f, 0.42f)
                finger(Kit.lerp(-90f, 90f, a), 40f, maxOf(press(u, 0.18f), press(u, 0.47f)))
            }
            LevelType.RECTS -> {
                val s = 76f; val k = mv(u, 0.2f, 0.52f); val ok = u > 0.6f
                for (r in 0..2) for (c in 0..3) p.rrect(x((c - 1.5f) * s) - 36f, y((r - 1f) * s) - 36f, 72f, 72f, 10f, CREAM)
                if (u > 0.16f) { val w = 72f + s * (if (k > 0.5f) 1f else 0f); val h = 72f + s * (if (k > 0.85f) 1f else 0f); p.rrect(x(-1.5f * s) - 36f, y(-s) - 36f, w, h, 12f, if (ok) Pal.hex("#ffb9a8") else Pal.hex("#f9dc8a")) }
                letter("4", -1.5f * s, -s, 40f); letter("3", 1.5f * s, 0f, 40f); letter("2", -0.5f * s, s, 40f)
                if (ok) Kit.check(p, x(-s), y(-0.5f * s + 4f), 40f, GREEN)
                finger(Kit.lerp(-1.5f * s, -0.5f * s, k), Kit.lerp(-s, 0f, k), if (u in 0.16f..0.56f) 1f else 0f)
            }
            LevelType.ARROWS, LevelType.CUBES -> {
                val cube = type == LevelType.CUBES
                val k = mv(u, 0.42f, 0.8f); val s = 88f
                fun arrow(ax: Float, ay: Float, dx: Float, dy: Float, a: Float) {
                    val c = if (cube) DARK else Pal.hex("#2c3a48")
                    if (cube) { p.rrect(x(ax) - 42f, y(ay) - 34f, 84f, 84f, 10f, Pal.hex("#a06a35"), a); p.rrect(x(ax) - 42f, y(ay) - 42f, 84f, 80f, 10f, Pal.hex("#e2b377"), a) }
                    else if (a > 0f) p.rrect(x(ax) - 42f, y(ay) - 42f, 84f, 84f, 12f, Pal.hex("#e2f0cb"), a)
                    if (a >= 1f) { p.line(x(ax - dx * 26f), y(ay - dy * 26f), x(ax + dx * 8f), y(ay + dy * 8f), 11f, c); Kit.arrowHead(p, x(ax + dx * 30f), y(ay + dy * 30f), dx, dy, 30f, c) }
                }
                arrow(-s, 0f, 0f, -1f, 1f); arrow(-s, s, 0f, -1f, 1f); arrow(0f, s, -1f, 0f, 1f); arrow(0f, 0f, -1f, 0f, 1f)
                if (k < 1f) arrow(s + 90f * k, 0f, 1f, 0f, if (k > 0.6f) 1f - (k - 0.6f) / 0.4f else 1f)
                val a = mv(u, 0.08f, 0.3f)
                finger(Kit.lerp(190f, s, a), Kit.lerp(100f, 6f, a), press(u, 0.38f))
            }
            LevelType.BLOCKS -> {
                val s = 56f; val k = mv(u, 0.22f, 0.5f); val go = mv(u, 0.62f, 0.78f)
                for (r in 0..2) for (c in 0..5) cell((c - 2.5f) * s, -92f + r * s, 53f, Pal.hex("#2a3a6b"))
                val a = 1f - go
                if (a > 0.02f) for (c in 0..3) cell((c - 2.5f) * s, -92f + 2 * s, 53f * a, if (c % 2 == 0) BLUE else GREEN)
                for (c in 0..1) { val tx = (c + 1.5f) * s; if (a > 0.02f) cell(Kit.lerp((c - 0.5f) * 44f, tx, k), Kit.lerp(104f, -92f + 2 * s, k), Kit.lerp(42f, 53f, k) * a, YEL) }
                for (c in 0..5) glow((c - 2.5f) * s, -92f + 2 * s, 60f, 0.8f * sin(go * PI.toFloat()))
                finger(Kit.lerp(0f, 2f * s, k), Kit.lerp(110f, -80f + 2 * s, k), if (u in 0.18f..0.52f) 1f else 0f)
            }
            LevelType.TRIVIA -> {
                p.rrect(x(-220f), y(-138f), 440f, 58f, 18f, CREAM); p.text("كم يومًا في الأسبوع؟", x(0f), y(-109f), 30f, DARK, Al.C, Fonts.MED)
                val ok = u > 0.44f
                for ((i, s) in listOf("خمسة", "سبعة", "عشرة").withIndex()) {
                    p.rrect(x(-180f), y(-62f + i * 66f), 360f, 56f, 18f, if (ok && i == 1) GREEN else Pal.hex("#4a3422")); p.text(s, x(140f), y(-34f + i * 66f), 28f, Pal.WHITE, Al.R, Fonts.MED)
                }
                if (ok) Kit.check(p, x(-140f), y(32f), 34f, Pal.WHITE)
                val a = mv(u, 0.08f, 0.34f)
                finger(Kit.lerp(190f, 20f, a), Kit.lerp(110f, 34f, a), press(u, 0.42f))
            }
            LevelType.BUS -> {
                val k = mv(u, 0.4f, 0.6f); val go = mv(u, 0.64f, 0.8f)
                for (i in 0..5) if (i > 2 || go < (i + 1) / 3f) p.rrect(x(150f - i * 46f) - 11f, y(-134f), 22f, 44f, 11f, if (i < 3) GREEN else YEL)
                for (i in -1..1) p.rrect(x(i * 100f) - 42f, y(-74f), 84f, 78f, 14f, Pal.hex("#5b6370"))
                fun bus(bx: Float, by: Float, c: Color, w: Float, h: Float) { p.rrect(x(bx) - w / 2f, y(by) - h / 2f + 5f, w, h, 16f, dark(c, 0.6f)); p.rrect(x(bx) - w / 2f, y(by) - h / 2f, w, h, 16f, c) }
                bus(-150f, 86f, YEL, 130f, 60f); Kit.arrowHead(p, x(-190f), y(86f), -1f, 0f, 30f, Pal.WHITE)
                val gy = Kit.lerp(80f, -35f, k)
                bus(0f, gy, GREEN, 66f, Kit.lerp(110f, 74f, k))
                if (k < 0.6f) Kit.arrowHead(p, x(0f), y(gy - 26f), 0f, -1f, 30f, Pal.WHITE)
                for (i in 0..2) if (go >= (i + 1) / 3f) p.circle(x(-18f + 18f * i), y(gy + 4f), 7f, Pal.WHITE)
                val a = mv(u, 0.08f, 0.3f)
                finger(Kit.lerp(170f, 0f, a), Kit.lerp(110f, 92f, a), press(u, 0.36f))
            }
            LevelType.RINGS -> {
                val turn = 180f * mv(u, 0.2f, 0.56f); val fall = mv(u, 0.62f, 0.84f)
                fun ring(rx: Float, ry: Float, gap: Float, c: Color, al: Float) {
                    for (i in 0 until 28) { val a0 = Math.toRadians((gap + 34f + i * 292f / 28f).toDouble()); val a1 = Math.toRadians((gap + 35f + (i + 1) * 292f / 28f).toDouble())
                        p.line(x(rx) + cos(a0).toFloat() * 66f, y(ry) + sin(a0).toFloat() * 66f, x(rx) + cos(a1).toFloat() * 66f, y(ry) + sin(a1).toFloat() * 66f, 17f, c, al) }
                }
                ring(62f, 0f, 90f, RED, 1f)
                p.rrect(x(-22f), y(-11f), 46f, 22f, 8f, dark(RED, 0.75f))
                if (fall < 1f) ring(-72f - 60f * fall, 70f * fall * fall, 180f + turn, BLUE, 1f - fall)
                val g = Math.toRadians((180f + turn).toDouble())
                if (u < 0.6f) finger(-72f + cos(g).toFloat() * 66f, sin(g).toFloat() * 66f, if (u in 0.16f..0.58f) 1f else 0f)
            }
            LevelType.PLANKS -> {
                val k = mv(u, 0.44f, 0.56f); val fall = mv(u, 0.6f, 0.86f)
                p.rrect(x(-230f), y(-134f), 460f, 268f, 20f, Pal.hex("#e2b877"))
                p.circle(x(130f), y(-80f), 17f, Pal.hex("#7a4f24"))
                if (fall < 1f) p.rrect(x(-150f), y(-10f + 170f * fall * fall), 190f, 52f, 12f, Pal.hex("#3f86ee"), 1f - fall)
                fun screw(sx: Float, sy: Float, s: Float) { p.circle(x(sx), y(sy) + 3f, 21f * s, Pal.hex("#6b4a1c")); p.circle(x(sx), y(sy), 20f * s, Pal.hex("#e9c983")); Kit.cross(p, x(sx), y(sy), 20f * s, Pal.hex("#6b4a1c")) }
                val up = mv(u, 0.24f, 0.3f)
                screw(Kit.lerp(-55f, 130f, k), Kit.lerp(16f, -80f, k), 1f + 0.25f * up * (1f - k))
                val a = mv(u, 0.28f, 0.4f)
                finger(Kit.lerp(-55f, 130f, a), Kit.lerp(20f, -76f, a), maxOf(press(u, 0.2f), press(u, 0.43f)))
            }
            LevelType.PATH -> {
                p.rrect(x(-230f), y(-134f), 460f, 268f, 20f, Pal.hex("#efe4c8"))
                p.rrect(x(-60f), y(-134f), 14f, 170f, 5f, WOOD); p.rrect(x(70f), y(-30f), 14f, 164f, 5f, WOOD)
                val pts = floatArrayOf(-170f, -80f, -140f, 80f, -20f, 84f, 20f, -70f, 130f, -80f, 170f, 80f)
                fun at(v: Float): Pair<Float, Float> { val q = v * 5f; val i = q.toInt().coerceAtMost(4); val f = q - i; return Kit.lerp(pts[2 * i], pts[2 * i + 2], f) to Kit.lerp(pts[2 * i + 1], pts[2 * i + 3], f) }
                val k = mv(u, 0.12f, 0.6f); val roll = mv(u, 0.66f, 0.92f)
                var l = at(0f)
                for (i in 1..40) { val v = i / 40f; if (v > k) break; val q = at(v); Kit.capsule(p, x(l.first), y(l.second), x(q.first), y(q.second), 9f, BLUE); l = q }
                p.star(x(170f), y(80f), 62f, YEL)
                val b = at(roll); p.circle(x(b.first), y(b.second), 20f, dark(RED, 0.7f)); p.circle(x(b.first), y(b.second) - 2f, 18f, RED)
                if (u < 0.66f) { val f = at(k); finger(f.first, f.second, if (u > 0.1f && u < 0.62f) 1f else 0f) }
            }
            LevelType.ROPES -> {
                val k = mv(u, 0.24f, 0.56f)
                for (r in 0..1) for (c in 0..2) p.circle(x((c - 1f) * 150f), y((r - 0.5f) * 170f), 22f, Pal.hex("#4a3826"))
                val ex = Kit.lerp(150f, -150f, k); val ey = 85f
                fun rope(x1: Float, y1: Float, x2: Float, y2: Float, c: Color) { Kit.capsule(p, x(x1), y(y1), x(x2), y(y2), 20f, dark(c, 0.7f)); Kit.capsule(p, x(x1), y(y1) - 2f, x(x2), y(y2) - 2f, 15f, c); p.circle(x(x1), y(y1), 19f, c); p.circle(x(x2), y(y2), 19f, c) }
                rope(150f, -85f, 0f, 85f, GREEN); rope(-150f, -85f, ex, ey - 40f * sin(k * PI.toFloat()), RED)
                glow(-150f, 0f, 150f, 0.5f * sin(mv(u, 0.6f, 0.9f) * PI.toFloat()))
                finger(ex, ey - 40f * sin(k * PI.toFloat()), if (u in 0.2f..0.58f) 1f else 0f)
            }
            LevelType.GOODS -> {
                val k = mv(u, 0.26f, 0.5f); val go = mv(u, 0.62f, 0.78f)
                for (r in 0..1) { p.rrect(x(-210f), y(-20f + r * 132f), 420f, 16f, 6f, WOOD); p.rrect(x(-210f), y(-4f + r * 132f), 420f, 6f, 3f, dark(WOOD, 0.6f)) }
                fun jar(jx: Float, jy: Float, c: Color, s: Float) { if (s <= 0.02f) return; p.rrect(x(jx) - 30f * s, y(jy) - 84f * s, 60f * s, 84f * s, 18f * s, dark(c, 0.7f)); p.rrect(x(jx) - 30f * s, y(jy) - 84f * s, 50f * s, 80f * s, 16f * s, c); p.rrect(x(jx) - 20f * s, y(jy) - 98f * s, 40f * s, 18f * s, 6f * s, CREAM) }
                jar(-140f, -20f, GREEN, 1f - go); jar(-60f, -20f, GREEN, 1f - go); jar(60f, 112f, RED, 1f); jar(150f, -20f, BLUE, 1f)
                jar(Kit.lerp(-100f, 20f, k), Kit.lerp(112f, -20f, k) - 30f * sin(k * PI.toFloat()), GREEN, 1f - go)
                if (go > 0f && go < 1f) glow(-60f, -60f, 130f, sin(go * PI.toFloat()))
                finger(Kit.lerp(-100f, 20f, k), Kit.lerp(70f, -62f, k), if (u in 0.18f..0.52f) 1f else 0f)
            }
            LevelType.LIGHT -> {
                val k = mv(u, 0.36f, 0.48f); val on = mv(u, 0.5f, 0.66f)
                p.rrect(x(-235f), y(66f), 50f, 50f, 12f, Pal.hex("#8a6a2c")); p.circle(x(-190f), y(91f), 14f, YEL)
                p.line(x(-180f), y(91f), x(40f), y(91f), 9f, YEL, 0.95f)
                if (on > 0f) p.line(x(40f), y(91f), x(40f), y(91f - 150f * on), 9f, YEL, 0.95f)
                val a = Math.toRadians((-45.0 + 90.0 * (1 - k)))
                val mx = cos(a).toFloat() * 42f; val my = sin(a).toFloat() * 42f
                p.circle(x(40f), y(91f), 24f, Pal.hex("#8a6a2c")); p.line(x(40f) - mx, y(91f) - my, x(40f) + mx, y(91f) + my, 11f, Pal.hex("#dff3ff"))
                glow(40f, -86f, 90f, on)
                p.rrect(x(40f) - 26f, y(-120f), 52f, 62f, 16f, Pal.hex("#8a6a2c")); p.rrect(x(40f) - 18f, y(-112f), 36f, 46f, 12f, if (on > 0.9f) YEL else Pal.hex("#5c5230"))
                val f = mv(u, 0.08f, 0.28f)
                finger(Kit.lerp(200f, 46f, f), Kit.lerp(-20f, 98f, f), press(u, 0.34f))
            }
            LevelType.LOOM -> {
                val c = listOf(RED, YEL, BLUE)
                for (i in 0..2) { p.rrect(x(-60f + i * 70f) - 24f, y(96f), 48f, 34f, 8f, dark(c[i], 0.8f)); p.rrect(x(-60f + i * 70f) - 18f, y(96f), 36f, 34f, 4f, c[i]) }
                for (i in 0..1) { p.rrect(x(-150f), y(-60f + i * 70f) - 24f, 34f, 48f, 8f, dark(c[2 - i * 2], 0.8f)); p.rrect(x(-150f), y(-60f + i * 70f) - 18f, 34f, 36f, 4f, c[2 - i * 2]) }
                val a = mv(u, 0.16f, 0.32f); val b = mv(u, 0.5f, 0.68f)
                for (i in 0..2) { val l = if (i == 0) 1f else mv(u, 0.02f, 0.1f); p.rrect(x(-60f + i * 70f) - 30f, y(70f) - 170f * l, 60f, 170f * l, 4f, c[i]) }
                if (a > 0f) p.rrect(x(-98f), y(-60f) - 30f, 216f * a, 60f, 4f, BLUE)
                if (b > 0f) p.rrect(x(10f) - 30f, y(70f) - 170f * b, 60f, 170f * b, 4f, YEL)
                finger(if (u < 0.4f) -133f else 10f, if (u < 0.4f) -52f else 118f, if (u < 0.4f) press(u, 0.14f) else press(u, 0.48f))
            }
            LevelType.LOCK -> {
                val k = mv(u, 0.24f, 0.62f); val drop = mv(u, 0.68f, 0.84f)
                val rings = listOf(104f to Pal.hex("#7f93ad"), 70f to Pal.hex("#c9a25a"))
                for ((i, r) in rings.withIndex()) {
                    p.circle(x(0f), y(0f), r.first, dark(r.second, 0.6f)); p.circle(x(0f), y(0f), r.first - 3f, r.second)
                    val a = -PI / 2 + (if (i == 0) 1.5 * (1 - k) else 0.0)
                    p.line(x(0f) + cos(a).toFloat() * (r.first - 32f), y(0f) + sin(a).toFloat() * (r.first - 32f), x(0f) + cos(a).toFloat() * (r.first + 1f), y(0f) + sin(a).toFloat() * (r.first + 1f), 24f, Pal.hex("#20242f"))
                }
                p.circle(x(0f), y(0f), 37f, Pal.hex("#20242f")); p.circle(x(0f), y(0f), 33f, if (drop > 0.95f) YEL else Pal.hex("#8a6425"))
                p.circle(x(0f), Kit.lerp(y(-126f), y(-4f), drop), 12f, YEL); p.rrect(x(0f) - 4f, Kit.lerp(y(-126f), y(-4f), drop), 8f, 30f, 3f, YEL)
                glow(0f, 0f, 120f, mv(u, 0.84f, 0.95f))
                val a = -PI / 2 + 1.5 * (1 - k) + 0.25
                finger(cos(a).toFloat() * 88f, sin(a).toFloat() * 88f, if (u in 0.18f..0.66f) 1f else 0f)
            }
            LevelType.COGS -> {
                val k = mv(u, 0.24f, 0.48f); val on = u > 0.5f
                fun gear(gx: Float, gy: Float, r: Float, a: Float, c: Color) { val n = (r / 5f).toInt(); for (i in 0 until n) { val w = a + i * 2f * PI.toFloat() / n; p.line(x(gx), y(gy), x(gx) + cos(w) * (r + 7f), y(gy) + sin(w) * (r + 7f), 9f, dark(c, 0.8f)) }; p.circle(x(gx), y(gy), r, c); p.circle(x(gx), y(gy), r * 0.3f, dark(c, 0.55f)) }
                val w = u * 9f
                gear(-130f, 0f, 50f, w, Pal.hex("#f0552f")); p.circle(x(-34f), y(0f), 9f, Pal.hex("#f2d79a"))
                gear(62f, 0f, 50f, if (on) w else 4.5f, if (on) GREEN else Pal.hex("#4d6b86"))
                gear(Kit.lerp(120f, -34f, k), Kit.lerp(100f, 0f, k), 38f, if (on) -w * 1.3f + 0.35f else 0f, Pal.hex("#e6c05a"))
                if (on) glow(62f, 0f, 100f, mv(u, 0.5f, 0.64f))
                finger(Kit.lerp(120f, -34f, k), Kit.lerp(108f, 8f, k), if (u in 0.16f..0.5f) 1f else 0f)
            }
            LevelType.POT, LevelType.TOWER -> {
                val k = mv(u, 0.24f, 0.5f); val pot = type == LevelType.POT
                val c = if (pot) listOf(Pal.hex("#f3e2bf"), Pal.hex("#e39a56"), Pal.hex("#8fd0c4")) else listOf(BLUE, YEL, RED)
                fun cell(ax: Float, ay: Float, s: Float, i: Int) {
                    val e = 32f * s
                    if (pot) { p.rrect(x(ax) - e, y(ay) - e, 2 * e, 2 * e, 5f, c[i % 3]); p.rect(x(ax) - e, y(ay) - e * 0.8f, 2 * e, e * 0.16f, dark(c[i % 3], 0.5f)); p.rect(x(ax) - e, y(ay) + e * 0.64f, 2 * e, e * 0.16f, dark(c[i % 3], 0.5f)); p.circle(x(ax), y(ay), e * 0.36f, dark(c[i % 3], 0.55f)) }
                    else { val q = c; p.quad(x(ax) - e, y(ay) - e, x(ax) + e, y(ay) - e, x(ax), y(ay), x(ax), y(ay), q[i % 3], q[i % 3], q[i % 3], q[i % 3]); p.quad(x(ax) - e, y(ay) + e, x(ax) + e, y(ay) + e, x(ax), y(ay), x(ax), y(ay), q[(i + 1) % 3], q[(i + 1) % 3], q[(i + 1) % 3], q[(i + 1) % 3])
                        p.quad(x(ax) - e, y(ay) - e, x(ax), y(ay), x(ax) - e, y(ay) + e, x(ax) - e, y(ay) + e, GREEN, GREEN, GREEN, GREEN); p.quad(x(ax) + e, y(ay) - e, x(ax), y(ay), x(ax) + e, y(ay) + e, x(ax) + e, y(ay) + e, GREEN, GREEN, GREEN, GREEN); p.circle(x(ax), y(ay), e * 0.24f, CREAM) }
                }
                p.rrect(x(-110f), y(-128f), 220f, 210f, 14f, Pal.hex("#3a2a20"))
                for (r in 0..2) for (q in 0..2) if (!(r == 1 && q == 1)) cell(-68f + q * 68f, -90f + r * 68f, 1f, r)
                cell(Kit.lerp(130f, 0f, k), Kit.lerp(110f, -22f, k), Kit.lerp(0.8f, 1f, k), 1)
                if (k >= 1f) glow(0f, -22f, 90f, mv(u, 0.5f, 0.62f) * (1f - mv(u, 0.8f, 0.95f)))
                finger(Kit.lerp(130f, 0f, k), Kit.lerp(122f, -8f, k), if (u in 0.16f..0.52f) 1f else 0f)
            }
            LevelType.SAND -> {
                val k = mv(u, 0.16f, 0.5f); val f = mv(u, 0.4f, 0.85f)
                p.rrect(x(-130f), y(-130f), 260f, 180f, 10f, Pal.hex("#b07a4c"))
                fun pt(a: Float): Pair<Float, Float> = if (a < 0.5f) Kit.lerp(-60f, 20f, a * 2f) to Kit.lerp(-80f, -20f, a * 2f) else Kit.lerp(20f, 20f, a * 2f - 1f) to Kit.lerp(-20f, 52f, a * 2f - 1f)
                for (i in 0..20) { val a = i / 20f; if (a > k) break; val (ax, ay) = pt(a); p.circle(x(ax), y(ay), 17f, Pal.hex("#3a2316")) }
                p.ellipse(x(-62f), y(-90f), 42f, 28f * (1f - 0.5f * f), Pal.hex("#ff4d5e"))
                for (i in 0..14) { val a = (i / 14f + u * 3f) % 1f; if (a < f * 1.5f && a < k) { val (ax, ay) = pt(a); p.circle(x(ax) + (i % 3 - 1) * 5f, y(ay), 6f, Pal.hex("#ff4d5e")) } }
                p.rrect(x(-14f), y(60f), 68f, 78f, 12f, Pal.hex("#dff3ff"), 0.35f); val h = 62f * f; p.rrect(x(-8f), y(132f) - h, 56f, h, 6f, Pal.hex("#ff4d5e")); p.rrect(x(0f), y(50f), 40f, 14f, 5f, Pal.hex("#ff4d5e"))
                val (ax, ay) = pt(k); finger(ax, ay + 6f, if (u in 0.12f..0.52f) 1f else 0f)
            }
            LevelType.PORT -> {
                val k = mv(u, 0.24f, 0.5f); val tilt = 12f * (1f - k)
                val a = Math.toRadians(tilt.toDouble()); val ca = cos(a).toFloat(); val sa = sin(a).toFloat()
                fun sx(ax: Float, ay: Float) = x(ax * ca - ay * sa)
                fun sy(ax: Float, ay: Float) = y(10f + ax * sa + ay * ca)
                fun q(x0: Float, y0: Float, x1: Float, y1: Float, x2: Float, x3: Float, c: Color) = p.quad(sx(x0, y0), sy(x0, y0), sx(x1, y0), sy(x1, y0), sx(x2, y1), sy(x2, y1), sx(x3, y1), sy(x3, y1), c, c, c, c)
                q(-150f, 0f, 165f, 56f, 125f, -130f, Pal.hex("#b5322e")); q(-150f, 0f, 165f, 14f, 156f, -146f, CREAM)
                q(50f, -44f, 110f, 0f, 110f, 50f, GREEN); q(-6f, -96f, 6f, 0f, 6f, -6f, WOOD)
                val bx = Kit.lerp(-150f, -80f, k); val by = Kit.lerp(104f, -22f, k) - 60f * sin(k * PI.toFloat())
                p.rect(x(-210f), y(44f), 420f, 30f, Pal.hex("#2b8db8"), 0.85f)
                if (k >= 1f) q(-110f, -44f, -50f, 0f, -50f, -110f, BLUE) else p.rrect(x(bx) - 30f, y(by) - 22f + 10f, 60f, 44f, 5f, BLUE)
                p.rrect(x(-210f), y(128f), 130f, 14f, 3f, Pal.hex("#b9ad98"))
                finger(bx, by + 20f, if (u in 0.16f..0.52f) 1f else 0f)
            }
            LevelType.HEAP -> {
                val k = mv(u, 0.24f, 0.48f); val gone = mv(u, 0.56f, 0.7f)
                p.rrect(x(-120f), y(-140f), 240f, 150f, 14f, WOOD); p.rrect(x(-106f), y(-126f), 212f, 122f, 8f, Pal.hex("#4a1c30"))
                fun gem(ax: Float, ay: Float, r: Float, c: Color) { if (r > 1f) { p.quad(x(ax), y(ay - r), x(ax + r), y(ay), x(ax), y(ay + r), x(ax - r), y(ay), c, c, c, c); p.quad(x(ax), y(ay - r * 0.5f), x(ax + r * 0.5f), y(ay), x(ax), y(ay + r * 0.5f), x(ax - r * 0.5f), y(ay), CREAM, c, c, c) } }
                gem(-60f, -60f, 30f, BLUE); gem(58f, -72f, 30f, GREEN); gem(-10f, -38f, 30f, BLUE)
                p.rrect(x(-150f), y(54f), 300f, 84f, 14f, WOOD); for (i in 0..4) p.rrect(x(-142f + i * 58f), y(62f), 52f, 68f, 8f, Pal.hex("#5a3a24"))
                val red = Pal.hex("#f0304a"); for (i in 0..1) gem(-116f + i * 58f, 96f, 24f * (1f - gone), red)
                gem(Kit.lerp(20f, 0f, k), Kit.lerp(-70f, 96f, k) - 30f * sin(k * PI.toFloat()), Kit.lerp(32f, 24f, k) * (1f - gone), red)
                if (gone in 0.01f..0.99f) glow(-58f, 96f, 110f, sin(gone * PI.toFloat()))
                finger(20f, -56f, if (u in 0.1f..0.3f) 1f else 0f)
            }
            LevelType.TILT -> {
                val k = mv(u, 0.16f, 0.46f); val q = mv(u, 0.5f, 0.78f)
                p.rrect(x(-170f), y(-130f), 340f, 190f, 12f, Pal.hex("#6b3f20")); p.rrect(x(-156f), y(-116f), 312f, 162f, 6f, Pal.hex("#e9c48d"))
                p.rect(x(-60f), y(-116f), 12f, 100f, Pal.hex("#8f5a30")); p.rect(x(50f), y(-50f), 12f, 96f, Pal.hex("#8f5a30"))
                p.circle(x(0f), y(22f), 20f, Pal.hex("#0b0806")); p.circle(x(112f), y(16f), 26f, Pal.hex("#3ddc84")); p.circle(x(112f), y(16f), 18f, Pal.hex("#1f8a5e"))
                val bx = if (k < 1f) Kit.lerp(-110f, -110f, k) else Kit.lerp(-110f, 112f, q)
                val by = if (k < 1f) Kit.lerp(-84f, 16f, k) else if (q < 0.5f) Kit.lerp(16f, -78f, q * 2f) else Kit.lerp(-78f, 16f, q * 2f - 1f)
                p.circle(x(bx) + 2f, y(by) + 4f, 18f, Pal.hex("#5d4a30"), 0.5f); p.circle(x(bx), y(by), 18f, Pal.hex("#b9c4d2")); p.circle(x(bx) - 5f, y(by) - 6f, 6f, Pal.WHITE)
                finger(if (k < 1f) 0f else 46f * minOf(1f, q * 4f), if (k < 1f) 90f + 30f * minOf(1f, k * 3f) else 96f, if (u in 0.12f..0.8f) 1f else 0f)
            }
            LevelType.BRIDGE -> {
                val a = mv(u, 0.1f, 0.24f); val b = mv(u, 0.26f, 0.4f); val go = mv(u, 0.54f, 0.86f)
                p.rect(x(-210f), y(60f), 420f, 60f, Pal.hex("#2f93b8")); for (sgn in intArrayOf(-1, 1)) p.rect(if (sgn < 0) x(-210f) else x(90f), y(10f), 120f, 120f, Pal.hex("#b98e62"))
                p.line(x(-90f), y(10f), x(90f), y(10f), 12f, Pal.hex("#8d6a42"))
                if (a > 0f) p.line(x(-90f), y(10f), x(Kit.lerp(-90f, 0f, a)), y(Kit.lerp(10f, -76f, a)), 11f, if (go > 0f) GREEN else WOOD)
                if (b > 0f) p.line(x(0f), y(-76f), x(Kit.lerp(0f, 90f, b)), y(Kit.lerp(-76f, 10f, b)), 11f, if (go > 0f) GREEN else WOOD)
                if (b >= 1f) p.line(x(0f), y(-76f), x(0f), y(10f), 11f, if (go > 0f) GREEN else WOOD)
                for ((jx, jy) in listOf(-90f to 10f, 90f to 10f, 0f to -76f, 0f to 10f)) p.circle(x(jx), y(jy), 9f, Pal.GOLD)
                val cx = Kit.lerp(-150f, 150f, go); p.rrect(x(cx) - 24f, y(-36f), 48f, 32f, 5f, Pal.hex("#d8703a")); p.circle(x(cx) - 13f, y(-2f), 9f, Pal.hex("#2f2a28")); p.circle(x(cx) + 13f, y(-2f), 9f, Pal.hex("#2f2a28"))
                if (u < 0.44f) finger(if (b > 0f) Kit.lerp(0f, 90f, b) else Kit.lerp(-90f, 0f, a), if (b > 0f) Kit.lerp(-76f, 10f, b) else Kit.lerp(10f, -76f, a), if (u > 0.06f) 1f else 0f)
            }
            LevelType.SHADE -> {
                val n = if (u < 0.2f) 0 else if (u < 0.4f) 1 else if (u < 0.6f) 2 else 3
                // two walls that meet in a corner, and the floor between them
                fun q(p0: Pair<Float, Float>, p1: Pair<Float, Float>, p2: Pair<Float, Float>, p3: Pair<Float, Float>, c: Color, al: Float = 1f) = p.quad(p0.first, p0.second, p1.first, p1.second, p2.first, p2.second, p3.first, p3.second, c, c, c, c, al)
                fun f(i: Float, j: Float, h: Float): Pair<Float, Float> = x((i + j - 2f) * 56f) to y((j - i) * 28f + 62f - h * 50f)
                q(f(0f, 0f, 0f), f(2f, 0f, 0f), f(2f, 2f, 0f), f(0f, 2f, 0f), Pal.hex("#f0dcb4"))
                val done = n == 3; val dark = Pal.hex("#3b2a5c"); val wait = Pal.hex("#b7a6d6")
                q(f(0f, 0f, 0f), f(2f, 0f, 0f), f(2f, 0f, 2f), f(0f, 0f, 2f), CREAM); q(f(2f, 0f, 0f), f(2f, 2f, 0f), f(2f, 2f, 2f), f(2f, 0f, 2f), Pal.hex("#eadfc8"))
                fun wall(i: Int, h: Int, on: Boolean, right: Boolean) { val a = i + 0.06f; val b = i + 0.94f; val l = h + 0.06f; val t1 = h + 0.94f; val c = if (on) dark else wait
                    if (right) q(f(2f, a, l), f(2f, b, l), f(2f, b, t1), f(2f, a, t1), c) else q(f(a, 0f, l), f(b, 0f, l), f(b, 0f, t1), f(a, 0f, t1), c) }
                wall(0, 0, done, false); wall(1, 0, n >= 1, false); wall(1, 1, n >= 2, false); wall(0, 0, n >= 1, true); wall(0, 1, n >= 2, true); wall(1, 0, done, true)
                fun cube(i: Float, j: Float, h: Float) { val a = i + 0.08f; val b = i + 0.92f; val g = j + 0.08f; val e = j + 0.92f
                    q(f(a, e, h), f(b, e, h), f(b, e, h + 1f), f(a, e, h + 1f), Pal.hex("#2c8c82")); q(f(a, g, h), f(a, e, h), f(a, e, h + 1f), f(a, g, h + 1f), Pal.hex("#3fb5a8")); q(f(a, g, h + 1f), f(b, g, h + 1f), f(b, e, h + 1f), f(a, e, h + 1f), Pal.hex("#7fe0d2")) }
                if (n >= 1) cube(1f, 0f, 0f); if (n >= 2) cube(1f, 0f, 1f); if (n >= 3) cube(0f, 1f, 0f)
                val (fx, fy) = if (n < 2) f(1.5f, 0.5f, n.toFloat()) else f(0.5f, 1.5f, 0f)
                finger(fx - x(0f), fy - y(0f) + 8f, if (u in 0.08f..0.7f) 1f else 0f)
            }
            LevelType.FLOOR -> {
                val a = mv(u, 0.22f, 0.4f); val b = mv(u, 0.58f, 0.74f); val s = 62f
                for (i in 0..3) { val on = a * 3f >= i - 0.1f; p.rrect(x(-124f + i * s) - 28f, y(-60f) - 28f, 56f, 56f, 6f, if (on) Pal.hex("#2fb9d6") else Pal.hex("#a89f92")) }
                for (i in 1..2) { val on = b * 2f >= i - 0.1f; p.rrect(x(-124f + 3 * s) - 28f, y(-60f + i * s) - 28f, 56f, 56f, 6f, if (on) Pal.hex("#2fb9d6") else Pal.hex("#a89f92")) }
                val cx = -124f + 3 * s * a; val cy = -60f + 2 * s * b
                p.circle(x(cx) + 2f, y(cy) + 4f, 24f, Pal.hex("#14506e"), 0.5f); p.circle(x(cx), y(cy), 24f, Pal.hex("#7be0f2")); p.circle(x(cx) - 7f, y(cy) - 8f, 7f, Pal.WHITE, 0.8f)
                if (u < 0.5f) { val f = mv(u, 0.1f, 0.24f); finger(Kit.lerp(-70f, 30f, f), 60f, if (u in 0.06f..0.26f) 1f else 0f) } else { val f = mv(u, 0.46f, 0.6f); finger(-40f, Kit.lerp(10f, 96f, f), if (u in 0.5f..0.62f) 1f else 0f) }
            }
            LevelType.CANAL -> {
                val k = mv(u, 0.34f, 0.46f); val on = mv(u, 0.5f, 0.78f)
                val water = Pal.hex("#35c4e8"); val stone = Pal.hex("#b9a98a"); val bed = Pal.hex("#5d5340")
                for (i in -1..1) p.rrect(x(i * 120f) - 57f, y(-57f), 114f, 114f, 14f, stone)
                fun arm(ax: Float, ay: Float, bx: Float, by: Float, c: Color, w: Float) = Kit.capsule(p, x(ax), y(ay), x(bx), y(by), w, c)
                arm(-120f, 0f, -66f, 0f, bed, 38f); arm(66f, 0f, 120f, 0f, bed, 38f)
                val a = PI / 2 * (1 - k); val dx = cos(a).toFloat() * 54f; val dy = sin(a).toFloat() * 54f
                arm(-dx, -dy, dx, dy, bed, 38f)
                arm(-120f, 0f, -66f, 0f, water, 26f)
                if (on > 0f) arm(-66f, 0f, Kit.lerp(-60f, 120f, on), 0f, water, 26f)
                p.circle(x(-120f), y(0f), 30f, water); p.circle(x(-120f), y(0f), 12f, Pal.WHITE, 0.8f)
                val s = 8f + 16f * mv(u, 0.76f, 0.88f)
                for (i in 0..5) { val b = PI / 3 * i; p.circle(x(120f) + cos(b).toFloat() * s, y(0f) + sin(b).toFloat() * s, s * 0.7f, RED) }
                p.circle(x(120f), y(0f), s * 0.6f, YEL)
                val f = mv(u, 0.08f, 0.26f)
                finger(Kit.lerp(190f, 0f, f), Kit.lerp(110f, 8f, f), press(u, 0.32f))
            }
            LevelType.BANDS, LevelType.WOOL, LevelType.TILES -> tray(p, type, u, ::x, ::y, ::finger, ::glow)
            else -> How(p, cx, cy, u).let { h -> LandHow.of(type).how(h) }
        }
    }

    /** Three alike taken one after the other, and gone. */
    private fun tray(p: Painter, type: LevelType, u: Float, x: (Float) -> Float, y: (Float) -> Float, finger: (Float, Float, Float) -> Unit, glow: (Float, Float, Float, Float) -> Unit) {
        val at = floatArrayOf(0.16f, 0.36f, 0.56f)
        val from = floatArrayOf(-130f, 50f, 10f, 80f, 140f, 50f)
        val go = mv(u, 0.74f, 0.86f)
        if (type == LevelType.WOOL) { p.rrect(x(-130f), y(-138f), 260f, 76f, 18f, GREEN); p.rrect(x(-122f), y(-130f), 244f, 60f, 14f, CREAM) }
        else { p.rrect(x(-204f), y(-138f), 408f, 76f, 24f, Pal.hex("#5a4630")); for (i in 0..4) p.rrect(x(-160f + i * 80f) - 34f, y(-132f), 68f, 64f, if (type == LevelType.BANDS) 32f else 14f, SLOT) }
        fun thing(fx: Float, fy: Float, s: Float, kind: Int, ring: Float) {
            if (s <= 0.02f) return
            val c = if (kind == 0) GREEN else RED
            when (type) {
                LevelType.TILES -> { p.rrect(x(fx) - 34f * s, y(fy) - 34f * s + 6f * s, 68f * s, 68f * s, 14f * s, Pal.hex("#b9a98a")); p.rrect(x(fx) - 34f * s, y(fy) - 34f * s, 68f * s, 66f * s, 14f * s, CREAM); p.sprite(if (kind == 0) "item_cup" else "item_book", x(fx), y(fy), 50f * s) }
                LevelType.WOOL -> { p.circle(x(fx), y(fy), 30f * s, c); for (i in -1..1) p.line(x(fx) - 24f * s, y(fy) + (i * 14f + 5f) * s, x(fx) + 24f * s, y(fy) + (i * 14f - 5f) * s, 3f * s, dark(c, 0.7f)) }
                else -> { val h = 62f * (1f - ring) * s; Kit.capsule(p, x(fx) - h, y(fy) - h * 0.4f, x(fx) + h, y(fy) + h * 0.4f, 46f * s, dark(c, 0.75f)); Kit.capsule(p, x(fx) - h, y(fy) - h * 0.4f, x(fx) + h, y(fy) + h * 0.4f, 39f * s, c); Kit.capsule(p, x(fx) - h, y(fy) - h * 0.4f, x(fx) + h, y(fy) + h * 0.4f, 23f * s, Pal.hex("#2a1c12")) }
            }
        }
        thing(-60f, 100f, 1f, 1, 0f); thing(-190f, 60f, 0.8f, 1, 0f)
        for (i in 0..2) {
            val k = mv(u, at[i] + 0.02f, at[i] + 0.16f)
            val tx = if (type == LevelType.WOOL) (i - 1) * 78f else -160f + i * 80f
            thing(Kit.lerp(from[2 * i], tx, k), Kit.lerp(from[2 * i + 1], -100f, k), (1f - 0.15f * k) * (1f - go), 0, k)
            if (go > 0f && go < 1f) glow(tx, -100f, 70f, sin(go * PI.toFloat()))
        }
        val i = if (u < at[0] + 0.05f) 0 else if (u < at[1] + 0.05f) 1 else 2
        val s0 = if (i == 0) 0 else i - 1
        val a = if (i == 0) 1f else mv(u, at[i - 1] + 0.05f, at[i] - 0.03f)
        finger(Kit.lerp(from[2 * s0], from[2 * i], a), Kit.lerp(from[2 * s0 + 1], from[2 * i + 1], a), at.maxOf { press(u, it) })
    }
}

/** The lesson of a kind of game: shown by itself the first time, and again from the menu of a level. The level waits meanwhile. */
class HowModal(private val type: LevelType, private val onClose: (() -> Unit)? = null) : Modal() {
    private var t = 0f
    private fun done(app: CharaApp) { app.closeModal(); onClose?.invoke() }
    override fun back(app: CharaApp) = done(app)
    override fun draw(app: CharaApp, ui: Ui, dt: Float) {
        t += dt
        val (how, rule) = HowArt.words(type)
        val card = CardLayout(620f)
        card.title(ui, app.typeLabel(type), 44f)
        card.custom(HowArt.H) { u, x, y, w -> HowArt.draw(UiPainter(u), type, x + w / 2f, y + HowArt.H / 2f, t) }
        card.para(ui, how, 28f, Pal.INK)
        card.para(ui, rule, 24f, Pal.MUTED)
        card.button("فهمت", true, enabled = t > 0.3f, icon = "check") { done(app) }
        card.draw(ui)
    }
}
