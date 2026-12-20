package com.pugroups.charara

/** All the landmarks by name; `draw` puts one at (bx, by) at any scale. */
internal object Landmarks {
    val all: LinkedHashMap<String, (Painter, Float, Float) -> Unit> = linkedMapOf(
        "andalus.torre" to LandmarksAndalus::torreDelOro,
        "andalus.giralda" to LandmarksAndalus::giralda,
        "andalus.mezquita" to LandmarksAndalus::mezquita,
        "andalus.alhambra" to LandmarksAndalus::alhambra,
        "algeria.casbah" to LandmarksAlgeria::casbah,
        "algeria.mosque" to LandmarksAlgeria::greatMosque,
        "algeria.timgad" to LandmarksAlgeria::timgad,
        "algeria.mansourah" to LandmarksAlgeria::mansourah,
        "algeria.constantine" to LandmarksAlgeria::constantine,
        "algeria.mzab" to LandmarksAlgeria::mzab,
        "egypt.qaitbay" to LandmarksEgypt::qaitbay,
        "egypt.tulun" to LandmarksEgypt::ibnTulun,
        "egypt.azhar" to LandmarksEgypt::alAzhar,
        "egypt.citadel" to LandmarksEgypt::citadel,
        "egypt.pyramids" to LandmarksEgypt::pyramids,
        "sham.sidon" to LandmarksSham::seaCastle,
        "sham.krak" to LandmarksSham::krak,
        "sham.palmyra" to LandmarksSham::palmyra,
        "sham.aleppo" to LandmarksSham::aleppo,
        "sham.umayyadTop" to { p: Painter, x: Float, y: Float -> LandmarksSham.umayyad(Scaled(p, x, y, 1.22f), x, y) },
        "palestine.acre" to LandmarksPalestine::acre,
        "palestine.hisham" to LandmarksPalestine::hisham,
        "palestine.ibrahimi" to LandmarksPalestine::ibrahimi,
        "palestine.damascus" to LandmarksPalestine::damascusGate,
        "palestine.aqsa" to LandmarksHoly::aqsa,
        "saudi.kaaba" to LandmarksHoly::kaaba,
        "iraq.malwiya" to LandmarksIraq::malwiya,
        "iraq.mustansiriya" to LandmarksIraq::mustansiriya,
        "iraq.ukhaidir" to LandmarksIraq::ukhaidir,
        "iraq.roundCity" to LandmarksIraq::roundCity,
        "yemen.shibam" to LandmarksYemen::shibam,
        "yemen.sanaa" to LandmarksYemen::sanaa,
        "yemen.marib" to LandmarksYemen::marib,
        "yemen.darAlHajar" to LandmarksYemen::darAlHajar,
        "morocco.aitBenhaddou" to LandmarksMorocco::aitBenhaddou,
        "morocco.qarawiyyin" to LandmarksMorocco::qarawiyyin,
        "morocco.koutoubia" to LandmarksMorocco::koutoubia,
        "morocco.hassanTower" to LandmarksMorocco::hassanTower,
        "morocco.hassanII" to LandmarksMorocco::hassanII,
        "tunisia.ribat" to LandmarksTunisia::ribat,
        "tunisia.sidiBouSaid" to LandmarksTunisia::sidiBouSaid,
        "tunisia.zaytuna" to LandmarksTunisia::zaytuna,
        "tunisia.kairouan" to LandmarksTunisia::kairouan,
        "saudi.jeddah" to LandmarksSaudi::jeddah,
        "saudi.hegra" to LandmarksSaudi::hegra,
        "saudi.diriyah" to LandmarksSaudi::diriyah,
        "gaza.port" to LandmarksGaza::port,
        "gaza.basha" to LandmarksGaza::qasrAlBasha,
        "gaza.hashim" to LandmarksGaza::sayyidHashim,
        "gaza.omari" to LandmarksGaza::omari
    )

    fun draw(p: Painter, kind: String, bx: Float, by: Float, s: Float = 1f) {
        val f = all[kind] ?: return
        if (s == 1f) f(p, bx, by) else f(Scaled(p, bx, by, s), bx, by)
    }
}

/** Public door to the landmarks for the desktop map preview tool. */
object LandmarksAll {
    fun names(): List<String> = Landmarks.all.keys.toList()
    fun draw(p: Painter, kind: String, bx: Float, by: Float, s: Float = 1f) = Landmarks.draw(p, kind, bx, by, s)
}
