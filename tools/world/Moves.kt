import com.pugroups.charara.logic.*
import java.io.File

/** Gives the match boards that a simple player wins too seldom some more moves (run in the project folder after make-world.py): writes moves.json. */
fun main(a:Array<String>){ val d=GameData.load{ File("assets/data/$it.json").readText() }
 val out=ArrayList<String>()
 for((i,c) in d.match.withIndex()){ if(i<53)continue
  var mv=c.moves
  while(true){ var w=0
   for(n in 0 until 12){ val s=Match.create(MatchCfg(c.name,c.w,c.h,c.kinds,mv,1000+n*37+i,c.mask,c.jelly,c.goals)); var g=0; while(s.over.isNullOrEmpty()&&g++<200){val h=Match.hint(s)?:break;Match.swap(s,h.first,h.second)}; if(s.over=="win")w++ }
   if(w>=5||mv>=c.moves+14)break; mv++ }
  if(mv!=c.moves) out.add("\"${i-53}\":$mv") }
 File("tools/world/moves.json").writeText("{${out.joinToString(",")}}\n"); println(out) }
