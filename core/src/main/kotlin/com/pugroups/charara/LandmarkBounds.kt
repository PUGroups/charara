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
        "sham.umayyad" to floatArrayOf(-158f, 157f, -210f, 19f),
        "sham.rock" to floatArrayOf(-202f, 201f, -205f, 17f)
    )

    fun of(kind: String): FloatArray = all[kind] ?: floatArrayOf(-120f, 120f, -200f, 20f)
}
