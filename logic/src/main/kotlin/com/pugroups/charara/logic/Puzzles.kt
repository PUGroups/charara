package com.pugroups.charara.logic

/** Settings of one colour-sorting level (tubes of water, or nuts on bolts). `spare` extra tubes can be added once. */
class StackCfg(val name: String, val colors: Int, val cap: Int, val empties: Int, val seed: Int, val scramble: Int)

class RectsCfg(val name: String, val w: Int, val h: Int, val seed: Int, val maxArea: Int)

class ArrowsCfg(val name: String, val w: Int, val h: Int, val seed: Int, val fill: Double, val minLen: Int, val maxLen: Int)

class BlocksCfg(val name: String, val target: Int, val seed: Int, val prefill: Int, val par: Int)

/** The data of all the puzzle kinds that are made from a seed. */
class Puzzles(
    val water: List<StackCfg>, val nuts: List<StackCfg>, val rects: List<RectsCfg>, val arrows: List<ArrowsCfg>,
    val blocks: List<BlocksCfg>, val pics: List<PicsCfg>, val proverbs: List<ProverbCfg>
) {
    companion object {
        private fun stack(j: J) = StackCfg(
            j["name"].str, j["colors"].int, j["cap"].int(4), j["empties"].int(2), j["seed"].int,
            j["scramble"].int(j["colors"].int * j["cap"].int(4) * 4)
        )

        fun parse(text: String): Puzzles {
            val p = J(Json.parse(text))
            return Puzzles(
                p["water"].list.map { stack(it) },
                p["nuts"].list.map { stack(it) },
                p["rects"].list.map { RectsCfg(it["name"].str, it["w"].int, it["h"].int, it["seed"].int, it["maxArea"].int(8)) },
                p["arrows"].list.map {
                    ArrowsCfg(it["name"].str, it["w"].int, it["h"].int, it["seed"].int, it["fill"].dbl(0.7), it["minLen"].int(2), it["maxLen"].int(9))
                },
                p["blocks"].list.map { BlocksCfg(it["name"].str, it["target"].int, it["seed"].int, it["prefill"].int(0), it["par"].int(20)) },
                p["pics"].list.map { l ->
                    PicsCfg(
                        l["name"].str, l["title"].str, l["w"].int, l["h"].int, l["seed"].int,
                        l["words"].list.map { x -> PicWord(x["w"].str, x["pic"].str) }
                    )
                },
                p["proverbs"].list.map { l ->
                    ProverbCfg(
                        l["name"].str, l["words"].strings(), l["icons"].strings(), l["reveal"].ints(), l["w"].int, l["h"].int,
                        l["seed"].int, l["note"].str("")
                    )
                }
            )
        }
    }
}
