package com.pugroups.charara

/** How far each landmark reaches from its base point: left, right, top (negative) and bottom. Written by `tools/mappreview bounds`. */
internal object LandmarkBounds {
    val all: Map<String, FloatArray> = mapOf(
        "andalus.torre" to floatArrayOf(-43f, 42f, -199f, -1f),
        "andalus.giralda" to floatArrayOf(-30f, 29f, -283f, -1f),
        "andalus.mezquita" to floatArrayOf(-131f, 124f, -221f, 19f),
        "andalus.alhambra" to floatArrayOf(-181f, 181f, -163f, 17f),
        "algeria.casbah" to floatArrayOf(-180f, 192f, -217f, 23f),
        "algeria.mosque" to floatArrayOf(-130f, 132f, -357f, -1f),
        "algeria.timgad" to floatArrayOf(-149f, 142f, -130f, 10f),
        "algeria.mansourah" to floatArrayOf(-150f, 80f, -199f, 7f),
        "algeria.constantine" to floatArrayOf(-168f, 179f, -178f, 9f),
        "algeria.mzab" to floatArrayOf(-220f, 224f, -310f, 18f),
        "egypt.qaitbay" to floatArrayOf(-164f, 163f, -216f, 27f),
        "egypt.tulun" to floatArrayOf(-191f, 124f, -235f, 8f),
        "egypt.azhar" to floatArrayOf(-120f, 119f, -242f, -1f),
        "egypt.citadel" to floatArrayOf(-159f, 158f, -278f, -1f),
        "egypt.pyramids" to floatArrayOf(-230f, 229f, -144f, 25f),
        "sham.sidon" to floatArrayOf(-182f, 127f, -148f, 27f),
        "sham.krak" to floatArrayOf(-162f, 175f, -276f, 21f),
        "sham.palmyra" to floatArrayOf(-179f, 234f, -130f, 10f),
        "sham.aleppo" to floatArrayOf(-232f, 231f, -251f, 20f),
        "sham.umayyadTop" to floatArrayOf(-193f, 192f, -256f, 24f),
        "palestine.acre" to floatArrayOf(-198f, 181f, -215f, 26f),
        "palestine.hisham" to floatArrayOf(-262f, 253f, -138f, 15f),
        "palestine.ibrahimi" to floatArrayOf(-201f, 200f, -238f, 13f),
        "palestine.damascus" to floatArrayOf(-246f, 244f, -235f, 13f),
        "palestine.aqsa" to floatArrayOf(-316f, 346f, -296f, 33f),
        "gaza.port" to floatArrayOf(-192f, 219f, -167f, 27f),
        "gaza.basha" to floatArrayOf(-243f, 243f, -136f, 12f),
        "gaza.hashim" to floatArrayOf(-161f, 154f, -215f, 13f),
        "gaza.omari" to floatArrayOf(-231f, 238f, -315f, 12f)
    )

    fun of(kind: String): FloatArray = all[kind] ?: floatArrayOf(-120f, 120f, -200f, 20f)
}
