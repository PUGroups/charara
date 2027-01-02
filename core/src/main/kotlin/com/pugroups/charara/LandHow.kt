package com.pugroups.charara

import com.badlogic.gdx.graphics.Color
import com.pugroups.charara.logic.CarveLand
import com.pugroups.charara.logic.GorgeLand
import com.pugroups.charara.logic.Land
import com.pugroups.charara.logic.LevelType
import com.pugroups.charara.logic.NetsLand
import com.pugroups.charara.logic.NoriaLand
import com.pugroups.charara.logic.PyramidLand
import com.pugroups.charara.logic.ShibamLand
import com.pugroups.charara.logic.VatsLand
import com.pugroups.charara.logic.DomesLand
import com.pugroups.charara.logic.LanesLand
import com.pugroups.charara.logic.TrainLand
import com.pugroups.charara.logic.DrumsLand
import com.pugroups.charara.logic.PetraLand
import com.pugroups.charara.logic.SpheresLand
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/** The little moving picture of a lesson: 0, 0 is its middle, u runs from 0 to 1. */
internal class How(val p: Painter, val cx: Float, val cy: Float, val u: Float) {
    fun c(s: String): Color = Pal.hex(s)
    fun mv(a: Float, b: Float) = Kit.smooth((u - a) / (b - a))
    fun lerp(a: Float, b: Float, k: Float) = a + (b - a) * k
    /** A box round (x, y). */
    fun box(x: Float, y: Float, w: Float, h: Float, col: Color, r: Float = 6f, a: Float = 1f) = p.rrect(cx + x - w / 2f, cy + y - h / 2f, w, h, r, col, a)
    fun dot(x: Float, y: Float, r: Float, col: Color, a: Float = 1f) = p.circle(cx + x, cy + y, r, col, a)
    fun line(x: Float, y: Float, a: Float, b: Float, w: Float, col: Color, al: Float = 1f) = p.line(cx + x, cy + y, cx + a, cy + b, w, col, al)
    fun num(s: String, x: Float, y: Float, size: Float, col: Color = Pal.WHITE) = p.text(s, cx + x, cy + y + 1f, size, col, Al.C, Fonts.BOLD)
    fun glow(x: Float, y: Float, r: Float, a: Float) { if (a > 0f) p.glow(cx + x, cy + y, r, Pal.GOLD, a.coerceIn(0f, 1f)) }
    fun finger(x: Float, y: Float, down: Boolean) { val r = if (down) 19f else 25f; if (down) p.ring(cx + x, cy + y, 30f, Pal.GOLD, 0.8f); p.circle(cx + x, cy + y, r + 4f, c("#b9741a"), 0.55f); p.circle(cx + x, cy + y, r, Pal.WHITE, 0.62f); p.circle(cx + x, cy + y, r * 0.45f, Pal.GOLD, 0.9f) }
}

/** What the screens have to know of a game that belongs to one country. */
internal class LandInfo(val color: String, val words: String, val rule: String, val view: (GameApi, Land) -> GameView, val how: How.() -> Unit)

internal object LandHow {
    fun of(t: LevelType): LandInfo = all.getValue(t)
    private val all: Map<LevelType, LandInfo> = HashMap<LevelType, LandInfo>().apply {
        put(LevelType.CARVE, LandInfo("#c9543a", "المس مسمارًا لتدور القطع الأربع حوله، حتى تكتمل النجمة.", "القطع تدور مع عقارب الساعة، وعدد الحركات محدود.", { a, l -> CarveView(a, l as CarveLand) }) {
            val k = mv(0.3f, 0.55f); val q = (1f - k) * PI.toFloat() / 2f; val tone = listOf("#1f8f8a", "#f2c75a", "#c9543a", "#2b5f9e")
            for (i in 0..3) { val a = -q + i * PI.toFloat() / 2f - 2.356f; val x = cos(a) * 78f; val y = sin(a) * 78f; box(x, y, 104f, 104f, c(tone[i]), 8f); dot(x * 0.5f, y * 0.5f, 22f, c("#f6ecd6")) }
            dot(0f, 0f, 34f, c("#f6ecd6")); dot(0f, 0f, 16f, Pal.GOLD); glow(0f, 0f, 150f, mv(0.55f, 0.65f) * (1f - mv(0.8f, 0.95f))); finger(0f, 14f, u in 0.22f..0.4f) })
        put(LevelType.GORGE, LandInfo("#d98a2b", "أدر الجسور حتى تعبر العربة من صخرة إلى صخرة إلى العلم.", "الجسور المتشابهة لونًا تدور معًا. المس العربة لتسير.", { a, l -> GorgeView(a, l as GorgeLand) }) {
            val k = mv(0.2f, 0.38f); val go = mv(0.55f, 0.8f); for (i in 0..2) { dot(-130f + i * 130f, 30f, 46f, c("#a9835a")); dot(-130f + i * 130f, 24f, 40f, c("#8fbf5e")) }
            val a = (1f - k) * -1.57f; line(-130f, 24f, -130f + cos(a) * 130f, 24f + sin(a) * 130f, 20f, c("#d9483a")); line(0f, 24f, 130f, 24f, 20f, c("#2f86d9")); line(130f, 24f, 130f, -50f, 5f, Pal.WHITE); box(150f, -40f, 40f, 24f, c("#39b06a"), 2f)
            box(lerp(-130f, 130f, go), 16f, 44f, 30f, c("#f2b431"), 6f); finger(if (u < 0.45f) -130f else lerp(-130f, 0f, mv(0.42f, 0.5f)), 50f, u in 0.14f..0.3f || u in 0.5f..0.58f) })
        put(LevelType.PYRAMID, LandInfo("#d9a441", "اختر حجرًا ثم المس مكانه: كل حجر مجموع الحجرين تحته.", "ثلاثة أخطاء تُنهي المحاولة.", { a, l -> PyramidView(a, l as PyramidLand) }) {
            val k = mv(0.3f, 0.55f); fun st(s: String, x: Float, y: Float, al: Float = 1f) { box(x, y, 96f, 60f, c("#f2cf86"), 6f, al); num(s, x, y, 34f, c("#4a2a10")) }
            st("2", -100f, 20f); st("3", 0f, 20f); st("1", 100f, 20f); st("4", 50f, -46f); box(-50f, -46f, 92f, 56f, c("#8a6a44"), 6f); st("5", lerp(120f, -50f, k), lerp(104f, -46f, k)); finger(lerp(120f, -50f, k), lerp(120f, -30f, k), u in 0.24f..0.58f) })
        put(LevelType.NORIA, LandInfo("#39a9dc", "املأ حوضًا من النهر، أو صُبّ حوضًا في آخر، حتى يبقى المقدار المطلوب.", "المس المصدر ثم مكان الصبّ. وإلى النهر يُفرَّغ الحوض.", { a, l -> NoriaView(a, l as NoriaLand) }) {
            val k = mv(0.4f, 0.62f); fun tank(x: Float, cap: Float, v: Float, s: String) { box(x, 90f - cap * 20f, 92f, cap * 40f + 8f, c("#d9a06a"), 6f); box(x, 90f - cap * 20f - 3f, 78f, cap * 40f, c("#2a1c12"), 4f); if (v > 0f) p.rect(cx + x - 39f, cy + 87f - v * 40f, 78f, v * 40f, c("#39a9dc")); num(s, x, 112f, 24f) }
            tank(-80f, 5f, 5f - 3f * k, if (k >= 1f) "2" else "5"); tank(80f, 3f, 3f * k, "3"); finger(if (u < 0.34f) -80f else 80f, 30f, u in 0.16f..0.26f || u in 0.38f..0.46f); glow(-80f, 50f, 90f, mv(0.64f, 0.72f) * (1f - mv(0.85f, 0.97f))) })
        put(LevelType.NETS, LandInfo("#e0803a", "ارسم بالخيط على كل الفتحات دون أن تمرّ على واحدة مرتين.", "ارجع خطوة لتفكّ آخر خيط، وكل خطوة تُحسب.", { a, l -> NetsView(a, l as NetsLand) }) {
            val pt = listOf(-100f to 60f, -100f to -70f, 100f to -70f, 100f to 60f, -100f to 60f, 100f to -70f); for (i in 1 until pt.size) line(pt[i - 1].first, pt[i - 1].second, pt[i].first, pt[i].second, 6f, c("#e9dcc0"), 0.5f)
            val f = mv(0.1f, 0.85f) * 5f; for (i in 1..5) { val k = (f - i + 1).coerceIn(0f, 1f); if (k > 0f) line(pt[i - 1].first, pt[i - 1].second, lerp(pt[i - 1].first, pt[i].first, k), lerp(pt[i - 1].second, pt[i].second, k), 11f, c("#f2932e")) }
            for (q in pt) dot(q.first, q.second, 13f, c("#c98a52")); val i = minOf(4, f.toInt()); val k = f - i; finger(lerp(pt[i].first, pt[i + 1].first, k), lerp(pt[i].second, pt[i + 1].second, k), u in 0.08f..0.88f) })
        put(LevelType.SHIBAM, LandInfo("#c8955e", "اختر ارتفاعًا ثم المس قطعة أرض لتبني برجًا.", "لا يتكرر ارتفاع في صف ولا عمود. والرقم عند الطرف عدد الأبراج التي تُرى من هناك.", { a, l -> ShibamView(a, l as ShibamLand) }) {
            val k = mv(0.34f, 0.55f); val h = floatArrayOf(1f, 3f * k, 2f); num("2", -176f, 60f, 40f, c("#fff3d6")); line(-150f, 60f, -126f, 60f, 6f, Pal.GOLD)
            for (i in 0..2) { box(-70f + i * 90f, 88f, 80f, 14f, c("#c9935c"), 4f); val q = h[i] * 50f; if (q > 1f) { box(-70f + i * 90f, 82f - q / 2f, 62f, q, c("#c8955e"), 4f); box(-70f + i * 90f, 82f - q, 66f, 10f, c("#f8f0e0"), 3f) } }; finger(20f, 92f, u in 0.24f..0.4f) })
        put(LevelType.VATS, LandInfo("#d9402e", "اختر صبغة لتنتشر من الحوض العلوي إلى كل حوض يشبهها.", "اجعل الأحواض كلها بلون واحد قبل أن تنتهي الحركات.", { a, l -> VatsView(a, l as VatsLand) }) {
            val g = intArrayOf(0, 1, 1, 2, 0, 1, 2, 2, 2, 1, 0, 0); val a = u > 0.3f; val b = u > 0.62f; for (i in 0..11) { val x = -105f + i % 4 * 70f; val y = -80f + i / 4 * 62f; val first = i == 0 || i == 4; val two = i in intArrayOf(1, 2, 5); val three = i in intArrayOf(3, 6, 7, 8)
                val v = if (b && (first || two || three)) 2 else if (a && (first || two)) 1 else g[i]; dot(x, y, 29f, c("#e6d2b4")); dot(x, y, 24f, VatsView.DYES[v]) }
            for (i in 0..2) dot(-60f + i * 60f, 122f, 20f, VatsView.DYES[i]); finger(if (u < 0.45f) 0f else 60f, 126f, u in 0.22f..0.34f || u in 0.54f..0.66f) })
        put(LevelType.DOMES, LandInfo("#1f6fd0", "المس قبة لتنقلب هي وجاراتها من الأبيض إلى الأزرق.", "اجعل القباب كلها زرقاء، وعدد اللمسات محدود.", { a, l -> DomesView(a, l as DomesLand) }) {
            val on = u > 0.45f; for (i in 0..8) { val x = -90f + i % 3 * 90f; val y = -84f + i / 3 * 84f; val cross = i in intArrayOf(1, 3, 4, 5, 7); val blue = !cross || on; box(x, y + 18f, 66f, 34f, c("#fbf8f0"), 4f); dot(x, y, 25f, if (blue) c("#1f6fd0") else c("#cfd8de")) }; finger(0f, 10f, u in 0.34f..0.48f) })
        put(LevelType.LANES, LandInfo("#b98a5a", "المس قطعة بجانب الفراغ لتنزلق إليه، حتى يمرّ الضوء من المصباح إلى الساحة.", "عدد الحركات محدود.", { a, l -> LanesView(a, l as LanesLand) }) {
            val k = mv(0.3f, 0.45f); val lit = u > 0.48f; box(0f, 0f, 300f, 110f, c("#2a1c14"), 8f); fun lane(x: Float, y: Float, l: Boolean) { box(x, y, 92f, 92f, c("#c9a878"), 6f); box(x, y, 92f, 26f, if (l) c("#ffd060") else c("#5a4030"), 2f) }
            lane(-98f, 0f, true); lane(lerp(0f, 0f, k), lerp(98f, 0f, k), lit); lane(98f, 0f, lit); dot(-175f, 0f, 16f, c("#ffd060")); dot(175f, 0f, 16f, if (lit) c("#ffd060") else c("#4a4038")); if (lit) glow(175f, 0f, 60f, 0.8f); finger(0f, 104f, u in 0.22f..0.36f) })
        put(LevelType.TRAIN, LandInfo("#c9302a", "اسحب ليسير القطار خطوة، واجمع العربات بترتيب أرقامها، ثم اخرج من البوابة.", "لا يمرّ القطار على عرباته ولا على الكثبان.", { a, l -> TrainView(a, l as TrainLand) }) {
            val f = mv(0.15f, 0.8f) * 4f; fun at(q: Float): Pair<Float, Float> = if (q < 2f) -120f + q * 80f to 30f else 40f + (q - 2f) * 80f to 30f
            for (i in 0..3) box(-120f + i * 80f, 30f, 76f, 76f, c("#e6b878"), 6f); if (f < 1f) { box(-40f, 30f, 56f, 36f, c("#2f86d9"), 6f); num("1", -40f, 30f, 28f) }; if (f < 2f) { box(40f, 30f, 56f, 36f, c("#e0a021"), 6f); num("2", 40f, 30f, 28f) }
            val g = minOf(3f, f); val n = g.toInt().coerceAtMost(2); for (i in 1..n) { val (x, y) = at(g - i); box(x, y, 56f, 36f, if (i == n) c("#2f86d9") else c("#e0a021"), 6f) }; val (x, y) = at(g); box(x, y, 62f, 42f, c("#c9302a"), 8f); dot(x + 20f, y, 8f, Pal.GOLD); line(160f, 0f, 160f, 60f, 8f, c("#39d07a")); finger(lerp(-60f, 90f, mv(0.15f, 0.8f)), 110f, u in 0.12f..0.82f) })
        put(LevelType.COLUMNS, LandInfo("#c9b183", "المس قاعدة لترفع أعلى قطعة، ثم المس قاعدة أخرى لتضعها.", "لا توضع قطعة عريضة فوق أضيق منها. رتّبها كما في الرسم.", { a, l -> DrumsView(a, l as DrumsLand) }) {
            val k = mv(0.36f, 0.6f); for (i in 0..2) box(-130f + i * 130f, 92f, 116f, 12f, c("#a89a84"), 3f); box(-130f, 68f, 104f, 32f, c("#e8d2a0"), 6f); box(0f, 68f, 84f, 32f, c("#e8d2a0"), 6f); box(lerp(-130f, 0f, k), 34f - 80f * sin(k * PI.toFloat()), 58f, 32f, c("#f6e2b4"), 6f); finger(if (u < 0.32f) -130f else 0f, 104f, u in 0.14f..0.24f || u in 0.34f..0.42f) })
        put(LevelType.PETRA, LandInfo("#d2805e", "أزل الرمل بالفرشاة دون أن تلمس خانة فيها شق.", "الرقم عدد الشقوق في الخانات الثماني حوله. ثلاثة أخطاء تُنهي المحاولة.", { a, l -> PetraView(a, l as PetraLand) }) {
            val open = u > 0.4f; for (i in 0..8) { val x = -76f + i % 3 * 76f; val y = -76f + i / 3 * 76f; val sand = i == 2 || (i == 0 && !open); box(x, y, 72f, 72f, if (sand) c("#f0cf92") else c("#e09a78"), 10f); if (!sand && i != 6 && i != 0 && i != 3) num("1", x, y, 38f, c("#1f5fa8")); if (i == 2) { line(x - 10f, y + 20f, x - 10f, y - 20f, 4f, Pal.WHITE); box(x + 4f, y - 12f, 26f, 16f, c("#d9302a"), 2f) } }; finger(-76f, -60f, u in 0.3f..0.44f) })
        put(LevelType.SPHERES, LandInfo("#2fa8c0", "ضع الكرات في الكفتين بعدد متساوٍ واضغط زِن، لتعرف الكرة المختلفة.", "حين تعرفها اضغط «هذه هي» ثم المسها. الحركات قليلة.", { a, l -> SpheresView(a, l as SpheresLand) }) {
            val k = mv(0.4f, 0.55f) * 20f; line(0f, -70f, 0f, 90f, 10f, c("#e2b65c")); line(-120f, -70f - k, 120f, -70f + k, 9f, c("#e2b65c")); for (e in intArrayOf(-1, 1)) { val y = 40f + e * k; line(e * 120f, -70f + e * k, e * 160f, y, 3f, c("#b98a3a")); line(e * 120f, -70f + e * k, e * 80f, y, 3f, c("#b98a3a")); box(e * 120f, y + 4f, 110f, 12f, c("#e2b65c"), 5f); for (i in 0..1) { dot(e * 120f - 20f + i * 40f, y - 18f, 18f, if (e == 1 && i == 0 && u > 0.6f) Pal.GOLD else c("#3f8fe0")) } }; if (u > 0.6f) glow(100f, 40f, 60f, 0.7f); finger(100f, 64f, u in 0.66f..0.8f) })
    }
}
