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
import com.pugroups.charara.logic.PearlsLand
import com.pugroups.charara.logic.FalajLand
import com.pugroups.charara.logic.IncenseLand
import com.pugroups.charara.logic.SaltLand
import com.pugroups.charara.logic.PerfumeLand
import com.pugroups.charara.logic.MosaicLand
import com.pugroups.charara.logic.TrucksLand
import com.pugroups.charara.logic.TerracesLand
import com.pugroups.charara.logic.FerryLand
import com.pugroups.charara.logic.MillLand
import com.pugroups.charara.logic.OasisLand
import com.pugroups.charara.logic.VatsLand
import com.pugroups.charara.logic.DomesLand
import com.pugroups.charara.logic.LanesLand
import com.pugroups.charara.logic.TrainLand
import com.pugroups.charara.logic.DrumsLand
import com.pugroups.charara.logic.PetraLand
import com.pugroups.charara.logic.SpheresLand
import kotlin.math.PI
import kotlin.math.abs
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
internal class LandInfo(val color: String, val words: String, val rule: String, val view: (GameApi, Land) -> GameView, val live: ((GameApi, Int, Int) -> GameView)? = null, val how: How.() -> Unit)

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
        put(LevelType.PEARLS, LandInfo("#56c0da", "اسحب لتغوص السلة وتجمع اللآلئ، ثم عد بها إلى السطح.", "لكل غوصة هواء محدود، ويتجدد كلما صعدت.", { a, l -> PearlsView(a, l as PearlsLand) }) {
            box(0f, 20f, 380f, 240f, c("#1f7a9e"), 12f); box(0f, -84f, 380f, 14f, c("#9fe4f2"), 4f); val k = mv(0.1f, 0.42f); val b = mv(0.5f, 0.85f); val y = if (b > 0f) lerp(90f, -60f, b) else lerp(-60f, 90f, k); line(0f, -84f, 0f, y, 3f, c("#f0e0b8")); box(0f, -98f, 90f, 18f, c("#8a5230"), 8f); if (k < 1f) { dot(0f, 104f, 20f, c("#e8a8b8")); dot(0f, 98f, 10f, Pal.WHITE) }; box(0f, y, 38f, 30f, c("#d9a04a"), 9f); if (k >= 1f) dot(0f, y - 12f, 9f, Pal.WHITE); for (i in 0..7) box(-140f + i * 40f, -126f, 32f, 12f, if (i < 8 - (if (b > 0f) 4f + b * 4f else k * 4f)) Pal.WHITE else c("#0c3c58"), 4f); finger(90f, y, u in 0.08f..0.87f) })
        put(LevelType.FALAJ, LandInfo("#2f9e8a", "المس منبعًا ليجري الماء بين البوابات إلى أحد الأحواض.", "كل بوابة تنقلب بعد أن يمرّ بها الماء. أعطِ كل حوض نصيبه تمامًا.", { a, l -> FalajView(a, l as FalajLand) }) {
            val k = mv(0.25f, 0.65f); fun gate(x: Float, y: Float, left: Boolean) { line(x - 26f, y + (if (left) -14f else 14f) * -1f, x + 26f, y + (if (left) -14f else 14f), 11f, if (left) c("#2f9e8a") else c("#d9803a")); dot(x, y, 9f, c("#6b4a2c")) }; box(0f, -108f, 60f, 30f, c("#8f8478"), 8f); gate(0f, -50f, k < 0.35f); gate(-64f, 14f, k >= 0.7f); gate(64f, 14f, true); for (i in 0..2) { box(-128f + i * 128f, 100f, 82f, 50f, c("#b9704a"), 6f); if (i != 1 || k >= 1f) box(-128f + i * 128f, 106f, 66f, 30f, c("#39a9dc"), 4f) }
            val f = k * 3f; val (x, y) = if (f < 1f) 0f to lerp(-90f, -64f, f) else if (f < 2f) lerp(0f, -64f, f - 1f) to lerp(-64f, 0f, f - 1f) else lerp(-64f, 0f, f - 2f) to lerp(0f, 90f, f - 2f); if (k in 0.01f..0.99f) dot(x, y, 14f, c("#5cc8f0")); finger(0f, -96f, u in 0.14f..0.28f) })
        put(LevelType.INCENSE, LandInfo("#b9603a", "ضع الأوزان حتى يتوازن كيس البخور.", "يمكن أن تضع وزنًا بجانب الكيس أيضًا. المس الوزن لتنقله.", { a, l -> IncenseView(a, l as IncenseLand) }) {
            val k = mv(0.35f, 0.6f); val d = 20f * (1f - k); line(0f, -80f, 0f, 90f, 10f, c("#c98a3a")); line(-120f, -80f + d, 120f, -80f - d, 9f, c("#c98a3a")); for (e in intArrayOf(-1, 1)) { val y = 40f - e * d; line(e * 120f, -80f - e * d, e * 165f, y, 3f, c("#a8702a")); line(e * 120f, -80f - e * d, e * 75f, y, 3f, c("#a8702a")); box(e * 120f, y + 4f, 112f, 12f, c("#c98a3a"), 5f) }; dot(-120f, 16f + d, 28f, c("#c9a878")); box(lerp(60f, 120f, k), lerp(112f, 22f, k), 46f, 36f, c("#e0a83a"), 8f); num("7", lerp(60f, 120f, k), lerp(112f, 22f, k), 26f, c("#3a2208")); finger(lerp(60f, 120f, k), lerp(124f, 34f, k), u in 0.24f..0.62f) })
        put(LevelType.SALT, LandInfo("#8fd6dc", "اسحب في أي اتجاه لتنزلق البلورات، والمتشابهتان تتحدان في بلورة أكبر.", "كوّن البلورة المطلوبة قبل أن تنتهي الحركات.", { a, l -> SaltView(a, l as SaltLand) }) {
            val k = mv(0.3f, 0.5f); for (i in 0..3) box(-120f + i * 80f, -20f, 74f, 74f, c("#8fd6dc"), 12f); fun cr(x: Float, v: String, col: String, q: Float = 1f) { box(x, -24f, 50f * q, 50f * q, c(col), 10f); num(v, x, -24f, 26f, c("#1c3a4a")) }; if (k < 1f) { cr(lerp(-120f, 120f, k), "4", "#bfe6ee"); cr(lerp(40f, 120f, k), "4", "#bfe6ee") } else cr(120f, "8", "#7fd0e8", 1f + 0.25f * sin(mv(0.5f, 0.62f) * PI.toFloat())); finger(lerp(-60f, 90f, k), 80f, u in 0.24f..0.52f) })
        put(LevelType.PERFUME, LandInfo("#9a5ad0", "اختر الزيوت بالترتيب لتكتشف خلطة العطر السرية.", "نقطة صفراء: زيت في مكانه. نقطة بيضاء: زيت موجود في غير مكانه.", { a, l -> PerfumeView(a, l as PerfumeLand) }) {
            val o = PerfumeView.OILS; fun row(y: Float, v: IntArray, n: Int, a: Int, b: Int) { box(0f, y, 360f, 62f, c("#a8703f"), 12f); for (i in 0..2) { dot(-130f + i * 72f, y, 25f, c("#4a2a16")); if (i < n) dot(-130f + i * 72f, y, 21f, o[v[i]]) }; if (n == 3) for (i in 0 until a + b) dot(100f + i * 30f, y, 11f, if (i < a) c("#ffc93c") else Pal.WHITE) }; row(40f, intArrayOf(0, 1, 2), 3, 1, 1); val n = (mv(0.15f, 0.7f) * 3.2f).toInt().coerceAtMost(3); row(-32f, intArrayOf(0, 2, 3), n, 3, 0); for (i in 0..3) dot(-90f + i * 60f, 116f, 20f, o[i]); finger(-90f + intArrayOf(0, 2, 3, 3)[minOf(3, n)] * 60f, 122f, u in 0.12f..0.7f) })
        put(LevelType.MOSAIC, LandInfo("#1f8fb8", "اختر بلاطة ثم المس مكانها في الجدار.", "لا يتكرر لون ولا شكل في صف ولا عمود، ولا توجد بلاطتان متطابقتان.", { a, l -> MosaicView(a, l as MosaicLand) }) {
            val t3 = listOf("#1f8fb8", "#d9573a", "#3f9e5a"); val k = mv(0.35f, 0.58f); fun tile(col: Int, sh: Int, x: Float, y: Float) { box(x, y, 66f, 66f, c(t3[col]), 7f); when (sh) { 0 -> box(x, y, 32f, 32f, Pal.WHITE, 2f); 1 -> { dot(x, y, 18f, Pal.WHITE); dot(x, y, 9f, c(t3[col])) }; else -> { box(x, y, 38f, 12f, Pal.WHITE, 2f); box(x, y, 12f, 38f, Pal.WHITE, 2f) } } }; for (i in 0..8) { val x = -72f + i % 3 * 72f; val y = -84f + i / 3 * 72f; box(x, y, 66f, 66f, c("#8a6a42"), 6f); if (i != 4) tile((i % 3 + i / 3) % 3, (i % 3 + 2 * (i / 3)) % 3, x, y) }; tile(2, 0, lerp(150f, 0f, k), lerp(90f, -12f, k)); finger(lerp(150f, 0f, k), lerp(104f, 4f, k), u in 0.28f..0.6f) })
        put(LevelType.TRUCKS, LandInfo("#e0342a", "اسحب الشاحنات إلى الأمام والخلف لتفتح الطريق للحمراء.", "كل شاحنة تسير في خطها فقط، وكل سحبة حركة.", { a, l -> TrucksView(a, l as TrucksLand) }) {
            val a = mv(0.2f, 0.42f); val b = mv(0.55f, 0.85f); box(0f, 0f, 300f, 210f, c("#8f8a80"), 8f); box(150f, 0f, 12f, 66f, c("#39d07a"), 2f); box(44f, lerp(0f, -50f, a), 54f, 108f, c("#2f86d9"), 10f); box(-100f, 74f, 108f, 50f, c("#3fa35a"), 10f); box(lerp(-84f, 130f, b), 0f, 108f, 50f, c("#e0342a"), 10f); box(lerp(-84f, 130f, b) + 30f, 0f, 20f, 38f, c("#22303c"), 4f); finger(if (u < 0.5f) 44f else lerp(-84f, 130f, b), if (u < 0.5f) lerp(20f, -40f, a) else 16f, u in 0.16f..0.44f || u in 0.52f..0.86f) })
        put(LevelType.TERRACES, LandInfo("#7fba4e", "اسحب الماء من النبع على كل المدرجات دون أن تترك واحدًا.", "مرّ بالأحجار بترتيب أرقامها، والرقم الأخير هو النهاية.", { a, l -> TerracesView(a, l as TerracesLand) }) {
            val p = intArrayOf(0, 1, 2, 6, 5, 4, 8, 9, 10, 11, 7, 3); val f = mv(0.1f, 0.85f) * 11f; fun x(i: Int): Float { return -105f + i % 4 * 70f }
            fun y(i: Int): Float { return -70f + i / 4 * 70f }
            for (i in 0..11) box(x(i), y(i), 64f, 64f, if (p.indexOf(i) <= f) c("#4ac0e8") else c("#8fc85a"), 9f); for (i in 1..11) if (i <= f) line(x(p[i - 1]), y(p[i - 1]), x(p[i]), y(p[i]), 15f, c("#9fe6fa")); for ((i, n) in listOf(0 to "1", 4 to "2", 3 to "3")) { dot(x(i), y(i), 22f, c("#f2ead8")); num(n, x(i), y(i), 28f, c("#4a3418")) }; val i = minOf(10, f.toInt()); finger(lerp(x(p[i]), x(p[i + 1]), f - i), lerp(y(p[i]), y(p[i + 1]), f - i), u in 0.08f..0.87f) })
        put(LevelType.FERRY, LandInfo("#3a9ab8", "حمّل القارب بالبضائع وانقلها كلها إلى الضفة الأخرى.", "بضائع لا تتجاور: لا تتركها معًا على ضفة بلا قارب. ويمكن أن تعيد بضاعة معك.", { a, l -> FerryView(a, l as FerryLand) }) {
            val k = mv(0.4f, 0.75f); box(0f, 0f, 380f, 130f, c("#3aa0c0"), 0f); box(0f, 100f, 380f, 70f, c("#c9955e"), 8f); box(0f, -100f, 380f, 70f, c("#c9955e"), 8f); val y = lerp(40f, -40f, k); box(0f, y, 150f, 40f, c("#d9703a"), 18f); dot(-110f, 96f, 21f, c("#b9603a")); dot(110f, 96f, 21f, c("#ff8a2a")); box(0f, if (u < 0.3f) 96f else y, 42f, 32f, Pal.WHITE, 5f); finger(0f, if (u < 0.34f) 104f else 130f, u in 0.18f..0.3f || u in 0.36f..0.42f) })
        put(LevelType.MILL, LandInfo("#8a9a5a", "اسحب ليتدحرج الحجر على الأرض، وأوقفه في الحفرة الخضراء.", "يجب أن يقف الحجر في الحفرة، ولا يخرج عن البلاط.", { a, l -> MillView(a, l as MillLand) }) {
            for (i in 0..14) box(-140f + i % 5 * 70f, -56f + i / 5 * 66f, 66f, 62f, if ((i % 5 + i / 5) % 2 == 0) c("#e0cba0") else c("#d2b988"), 5f); dot(70f, 10f, 27f, c("#39d07a")); dot(70f, 10f, 22f, c("#3a4424")); val a = mv(0.2f, 0.36f); val b = mv(0.5f, 0.66f); if (a < 0.5f) { box(-140f, -10f, 58f, 96f, c("#b8b0a4"), 10f) } else if (b < 0.5f) box(-35f, 4f, 128f, 54f, c("#b8b0a4"), 10f) else box(70f, -10f, 58f, 96f, c("#b8b0a4"), 10f); finger(lerp(-40f, 40f, if (u < 0.45f) a else b), 112f, u in 0.16f..0.38f || u in 0.46f..0.68f) })
        put(LevelType.OASIS, LandInfo("#4f9a3a", "ازرع نخلة بجانب كل بئر: فوقها أو تحتها أو على أحد جانبيها.", "لا تتلامس نخلتان حتى بالزوايا، والأرقام عدد النخيل في كل صف وعمود.", { a, l -> OasisView(a, l as OasisLand) }) {
            val k = mv(0.42f, 0.58f); for (i in 0..8) box(-50f + i % 3 * 72f, -50f + i / 3 * 72f, 68f, 68f, if (i % 2 == 0) c("#f4d79a") else c("#eccb88"), 7f); for (i in 0..2) { num("${intArrayOf(1, 0, 1)[i]}", -50f + i * 72f, -108f, 32f, c("#fff0d0")); num("${intArrayOf(1, 0, 1)[i]}", -116f, -50f + i * 72f, 32f, c("#fff0d0")) }; fun well(x: Float, y: Float) { dot(x, y, 24f, c("#b9a080")); dot(x, y, 16f, c("#2f9fd0")) }; fun palm(x: Float, y: Float, q: Float) { for (a in 0..6) line(x, y, x + cos(a * 0.9f) * 30f * q, y + sin(a * 0.9f) * 30f * q, 9f * q, c("#3f9a3e")); dot(x, y, 7f * q, c("#9a6a3a")) }; well(22f, -50f); well(94f, 22f); palm(-50f, -50f, 1f); if (k > 0f) palm(94f, 94f, k); finger(94f, 104f, u in 0.34f..0.5f) })
        fun live(t: LevelType, color: String, words: String, rule: String, view: (GameApi, Int, Int) -> GameView, how: How.() -> Unit) = put(t, LandInfo(color, words, rule, { _, _ -> error("$t runs against the clock") }, view, how))
        live(LevelType.HELIX, "#d9a25c", "اسحب لتدير البرج حتى تسقط الكرة من الفتحات.", "لا تدع الكرة تهبط على جزء أحمر. لك ثلاث محاولات.", { a, k, s -> HelixView(a, k, s) }) {
            val k = mv(0.3f, 0.5f); val f = mv(0.5f, 0.66f); box(0f, 0f, 50f, 250f, c("#b9784a"), 4f); for (i in 0..2) { val y = -50f + i * 76f; val sh = (1f - k) * 90f * (if (i == 0) 1f else 0.3f); box(-100f + sh, y, 110f, 20f, c("#d9a25c"), 8f); box(100f + sh, y, 110f, 20f, if (i == 1) c("#f2401e") else c("#d9a25c"), 8f) }; val b = abs(sin(u * 22f)) * 30f; dot(0f, lerp(-78f - b, -2f - b * 0.5f, f), 17f, c("#2f8fe0")); finger(lerp(60f, -60f, k), 116f, u in 0.24f..0.52f) }
        live(LevelType.NILES, "#2f6fd9", "المس البوابات لتوجّه كل قارب إلى المرفأ الذي يحمل لونه.", "المرفأ الخطأ يُنقص محاولة، ولك ثلاث.", { a, k, s -> NilesView(a, k, s) }) {
            val k = mv(0.4f, 0.9f); val turn = u > 0.34f; line(0f, -130f, 0f, -20f, 46f, c("#2f93c0")); line(0f, -20f, -90f, 50f, 46f, c("#2f93c0")); line(0f, -20f, 90f, 50f, 46f, c("#2f93c0")); line(-90f, 50f, -90f, 110f, 46f, c("#2f93c0")); line(90f, 50f, 90f, 110f, 46f, c("#2f93c0")); box(-90f, 116f, 70f, 22f, c("#2f6fd9"), 5f); box(90f, 116f, 70f, 22f, c("#f4f0e6"), 5f); line(0f, -20f, if (turn) 24f else -24f, 14f, 10f, c("#f2c75a"))
            val y = lerp(-110f, 96f, k); val x = if (y < -20f) 0f else if (y < 50f) (y + 20f) / 70f * 90f else 90f; box(x, y, 24f, 38f, c("#f4f0e6"), 10f); finger(0f, -8f, u in 0.26f..0.4f) }
        live(LevelType.DHOWS, "#1f8fb5", "المس يمين القارب أو يساره ليغيّر مساره ويتفادى الصخور.", "الأعلام الذهبية تزيد الريح. لك ثلاث محاولات.", { a, k, s -> DhowsView(a, k, s) }) {
            val k = mv(0.4f, 0.55f); box(0f, 0f, 300f, 270f, c("#1f8fb5"), 10f); for (e in intArrayOf(-1, 1)) for (i in 0..4) box(e * 50f, -110f + (i * 60f + u * 240f) % 280f, 5f, 26f, c("#8fd6ea"), 2f); val y = -130f + u * 260f; dot(0f, y, 34f, c("#6b5a4e")); dot(-5f, y - 6f, 22f, c("#8a7664")); val x = lerp(0f, 98f, k); box(x, 74f, 42f, 84f, c("#8a5230"), 18f); line(x - 30f, 90f, x + 30f, 46f, 20f, c("#fff8ea")); finger(98f, 40f, u in 0.34f..0.48f) }
        live(LevelType.SKY, "#e0a850", "المس الشاشة لتضع الطابق المتأرجح فوق البرج.", "ما يخرج عن الحافة ينكسر، والمطابق تمامًا يوسّع البرج. لك ثلاث محاولات.", { a, k, s -> SkyView(a, k, s) }) {
            val drop = mv(0.5f, 0.56f); val x = if (u < 0.5f) 130f * sin(u * 12.56f + 1.57f) else 22f; for (i in 0..3) box(0f, 110f - i * 34f, 150f, 31f, if (i % 2 == 0) c("#2f9fc0") else c("#8fcbe0"), 3f); val y = lerp(-46f, -26f, drop); if (drop < 1f) box(x, y, 150f, 31f, c("#f2f6f8"), 3f) else { box(11f, -26f, 128f, 31f, c("#f2f6f8"), 3f); val f = mv(0.56f, 0.85f); box(87f + f * 30f, -26f + f * f * 180f, 22f, 31f, c("#f2f6f8"), 3f, 1f - f) }; finger(0f, 120f, u in 0.44f..0.54f) }
        live(LevelType.BALLOONS, "#e0402e", "اضغط ليشتعل الموقد فيعلو المنطاد، وارفع إصبعك ليهبط.", "مرّ بين المداخن والغيوم. لك ثلاث محاولات.", { a, k, s -> BalloonsView(a, k, s) }) {
            val x = 190f - u * 380f; val y = 10f - 60f * sin(u * 6.28f - 1.2f); line(x, 140f, x, 40f, 50f, c("#ecd0a8")); dot(x, 40f, 26f, c("#8f6a50")); for (i in -1..1) dot(x + i * 28f, -128f, 28f, Pal.WHITE); dot(-50f, y - 14f, 32f, c("#e0402e")); box(-50f, y - 14f, 20f, 60f, c("#ffe0a0"), 10f); box(-50f, y + 34f, 20f, 15f, c("#a8703a"), 3f); val up = cos(u * 6.28f - 1.2f) > 0f; if (up) dot(-50f, y + 20f, 7f, c("#ffb02a")); finger(110f, 106f, up) }
        live(LevelType.KITES, "#3d8fe0", "اسحب بإصبعك لتطير الطائرة داخل الحلقات القادمة.", "الريح تدفعها يمينًا ويسارًا. لك ثلاث محاولات.", { a, k, s -> KitesView(a, k, s) }) {
            val f = (u * 2f) % 1f; val first = u < 0.5f; val rx = if (first) -80f else 90f; val ry = if (first) -30f else 20f; val q = 0.25f + 0.75f * f; p.ring(cx + rx * q, cy + ry * q, 62f * q, c("#ffc93c")); p.ring(cx + rx * q, cy + ry * q, 56f * q, c("#ffc93c")); val s = mv(0.05f, 0.35f); val z = mv(0.55f, 0.85f); val x = lerp(lerp(40f, -80f, s), 90f, z); val y = lerp(lerp(30f, -30f, s), 20f, z); p.ellipse(cx + x, cy + y, 48f, 15f, c("#e0402e"), 1f); p.ellipse(cx + x, cy + y, 34f, 8f, c("#ffd24a"), 1f); line(x, y - 20f, x, y + 30f, 4f, c("#8a5a2a")); line(x - 22f, y + 26f, x + 22f, y + 26f, 9f, c("#2f6fd0")); finger(x, y + 74f, true) }
        live(LevelType.DRUMS, "#e0a021", "اسمع إيقاع الطبول ثم أعده بالترتيب نفسه.", "يزيد الإيقاع ضربة كل مرة. لك ثلاث محاولات.", { a, k, s -> DrumsPlayView(a, k, s) }) {
            val cols = listOf("#d9402e", "#2f86d9", "#3fa35a"); val seq = floatArrayOf(0.1f, 0.24f, 0.55f, 0.72f); val who = intArrayOf(0, 2, 0, 2); for (i in 0..2) { val hit = seq.indices.firstOrNull { who[it] == i && u - seq[it] in 0f..0.1f }; val x = -120f + i * 120f; val g = if (hit != null) 1f - (u - seq[hit]) / 0.1f else 0f; glow(x, 0f, 90f, g); dot(x, 14f, 48f, c(cols[i])); dot(x, 0f, 45f, if (hit != null) Pal.WHITE else c("#f6e6c8")); dot(x, 0f, 20f, c("#e0c89a")) }; num(if (u < 0.42f) "اسمع" else "دورك", 0f, -108f, 34f, Pal.GOLD); if (u > 0.45f) finger(lerp(-120f, 120f, mv(0.6f, 0.7f)), 20f, u in 0.53f..0.6f || u in 0.7f..0.78f) }
    }
}
