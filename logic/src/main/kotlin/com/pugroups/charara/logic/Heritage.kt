package com.pugroups.charara.logic

/**
 * What stars buy on the map. A building is restored in stages and tells its story when it is whole. A mosque is never shown
 * damaged: it has story cards instead (and so have the works of nature). Each card shows a teaser before it is bought.
 */
object Heritage {
    class Card(val title: String, val teaser: String, val body: String)

    class Site(
        /** The kind of the landmark on the map. */
        val id: String, val name: String, val mosque: Boolean,
        /** Stars for one restoration stage (a building) or for one card (a mosque). */
        val price: Int,
        val cards: List<Card>
    ) {
        /** Purchases that complete the place. */
        val steps: Int get() = if (mosque) cards.size else STAGES
    }

    const val STAGES = 3

    private val andalus = listOf(
        Site("andalus.torre", "برج الذهب", false, 4, listOf(Card(
            "حارس النهر",
            "برجٌ على نهر إشبيلية… لماذا سُمّي «الذهب»؟ وما قصة السلسلة التي يُروى أنها كانت تُغلق النهر؟",
            "بناه الموحّدون نحو سنة 1220م لحماية ميناء إشبيلية على نهر الوادي الكبير. ويُروى أن سلسلة ضخمة كانت تمتد منه إلى الضفة الأخرى فتمنع السفن المغيرة. ويُرجَّح أن اسمه جاء من البريق الذهبي لملاط جدرانه حين ينعكس على الماء."
        ))),
        Site("andalus.alhambra", "قصر الحمراء", false, 8, listOf(Card(
            "الحصن الأحمر",
            "جدرانه تتكلم! عبارةٌ واحدة تتكرر فيها مئات المرات… فما هي؟",
            "بدأ بناءه محمد بن الأحمر مؤسس دولة بني نصر سنة 1238م، وسُمّي الحمراء للون أسواره. يتكرر على جدرانه شعار بني نصر «ولا غالب إلا الله»، وتزيّنها أشعار منقوشة لشعراء غرناطة مثل ابن زمرك. ومن أشهر ما فيه بهو السباع ونافورته المحمولة على اثني عشر أسداً."
        ))),
        Site("andalus.mezquita", "جامع قرطبة", true, 4, listOf(
            Card("صقر قريش يبني",
                "أميرٌ نجا وحده تقريباً وعبر الصحراء والبحر، ثم بنى جامعاً صار أعجوبة. من هو؟",
                "هو عبد الرحمن الداخل، الملقّب بصقر قريش. فرّ من الشام بعد سقوط الدولة الأموية، وأسّس إمارته في الأندلس، ثم شرع في بناء جامع قرطبة نحو سنة 785م. ووسّعه من بعده أمراء وخلفاء حتى صار من أكبر مساجد العالم."),
            Card("سرّ الأقواس المزدوجة",
                "قوسٌ فوق قوس، أحمر وأبيض… لم تكن للزينة وحدها. ما السرّ الهندسي؟",
                "كانت الأعمدة المتاحة قصيرة، فرفع المهندسون فوقها دعائم تحمل طبقتين من الأقواس، فارتفع السقف وامتلأ المكان بالنور والهواء. وتتعاقب في الأقواس حجارة بيضاء وآجرّ أحمر."),
            Card("محراب الفسيفساء",
                "فسيفساء تلمع كالذهب، ويُروى أنها وصلت هدية من بعيد. ممّن؟",
                "في عهد الخليفة الحكم المستنصر أُنشئ المحراب البديع، ويُروى أن إمبراطور بيزنطة أرسل إليه صانعاً ماهراً وأحمالاً من قطع الفسيفساء، فتعلّم منه صنّاع قرطبة وأتقنوا الصنعة.")
        )),
        Site("andalus.giralda", "صومعة إشبيلية", true, 4, listOf(
            Card("مئذنة يصعدها الفارس",
                "في داخلها طريق صاعد بدل الدرج المعتاد. كيف كان المؤذن يبلغ قمتها؟",
                "هي مئذنة جامع إشبيلية الأعظم الذي بناه الموحّدون. وبدل الدرج جُعلت في داخلها طريق صاعدة منحدرة، ويُروى أن الفارس كان يستطيع أن يصعدها راكباً."),
            Card("أخت الكتبية",
                "لها أختٌ شقيقة الطراز في مدينة مغربية مشهورة. أيّ مدينة؟",
                "إنها مراكش: فصومعة جامع الكتبية فيها من الطراز الموحّدي نفسه، ومثلها صومعة حسان في الرباط التي لم تكتمل."),
            Card("الكرات الذهبية",
                "كان على قمتها ما يلمع من مسافة بعيدة، ثم اختفى في يوم واحد. ماذا حدث؟",
                "تذكر المصادر أن المئذنة اكتملت نحو سنة 1198م وتُوّجت بكرات نحاسية مذهّبة متدرّجة تلمع من بعيد. ثم أسقطها زلزال في القرن الرابع عشر، وأضيف في القرن السادس عشر برجُ أجراس فوقها.")
        ))
    )
    val sites = andalus + HeritageWorld.sites

    fun site(id: String): Site? = sites.firstOrNull { it.id == id }

    // ---------- the album: a page for each country ----------
    const val ALBUM_COINS = 3
    const val ALBUM_STARS = 2
    private val byCountry: Map<String, List<Site>> by lazy { sites.groupBy { it.id.substringBefore('.') } }
    fun of(country: String): List<Site> = byCountry[country] ?: emptyList()
    fun complete(store: Store, s: Site): Boolean = level(store, s) >= s.steps
    fun complete(store: Store, country: String): Boolean = of(country).let { l -> l.isNotEmpty() && l.all { complete(store, it) } }

    private fun key(s: Site) = "h." + s.id

    /** Restoration stages done, or cards owned. */
    fun level(store: Store, s: Site): Int = (store.own[key(s)]?.toIntOrNull() ?: 0).coerceIn(0, s.steps)

    fun canBuy(store: Store, s: Site): Boolean = level(store, s) < s.steps && store.balance() >= s.price

    /** Buys the next stage or card. */
    fun buy(store: Store, s: Site): Boolean {
        if (!canBuy(store, s)) return false
        val next = level(store, s) + 1
        store.spent += s.price
        store.own[key(s)] = next.toString()
        return true
    }

    /** The palaces are gone: the stars that were spent furnishing them come back. True when something was returned. */
    fun refundPalaces(store: Store): Boolean {
        val old = store.own.keys.filter { !it.startsWith("h.") }
        if (old.isEmpty() && store.areas.isEmpty()) return false
        old.forEach { store.own.remove(it) }
        store.areas.clear()
        store.spent = sites.sumOf { level(store, it) * it.price }
        return true
    }
}
