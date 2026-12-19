package com.pugroups.charara.logic

import kotlin.system.exitProcess

/** Runs every suite and prints the differences; used from the command line (the Gradle tests call the same functions). */
fun main(args: Array<String>) {
    var bad = 0
    for ((name, run) in Cases.all()) {
        if (args.isNotEmpty() && !args.contains(name)) continue
        val t = System.currentTimeMillis()
        val diffs = try { run() } catch (e: Throwable) { listOf("crashed: $e\n" + e.stackTrace.take(12).joinToString("\n") { "      at $it" }) }
        println((if (diffs.isEmpty()) "ok   " else "FAIL ") + name + " (" + (System.currentTimeMillis() - t) + " ms)")
        for (m in diffs.take(12)) println("   " + m.replace("\n", "\n   "))
        if (diffs.isNotEmpty()) bad++
    }
    if (bad > 0) { println("$bad suite(s) differ"); exitProcess(1) }
    println("all suites identical to the web game")
}
