package com.pugroups.charara.logic

import java.io.InputStream
import java.net.DatagramPacket
import java.net.DatagramSocket
import java.net.InetAddress
import java.net.Socket
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

/** The same room, but its friends are real network connections (on this machine), driven by the real clock. */
class PartyNetTest {
    private val stamp = "net1"

    private class Rig(val rules: PartyRules, val stamp: String, seed: Int = 3) {
        val data = Cases.data
        val server: PartyServer = PartyServer.open(0)!!
        val room: PartyRoom
        val hub: PartyHub
        val host = PartyClient("صاحب", "", stamp)
        private val hostLink: PartyClientLink
        val links = ArrayList<PartyClientLink>()

        init {
            rules.normalize()
            val maker = PartyMaker(Cases.bank, data.quiz.flatMap { it.riddles }, rules, RaceCatalog.of(data), seed)
            room = PartyRoom(rules, maker, "غرفة", "7391", stamp, seed, PartyTiming(120, 120, 200, 200))
            hub = PartyHub(room, server)
            room.addHost("صاحب", now())
            val (a, b) = MemPipe.pair()
            hub.attachLocal(a)
            host.asHost("غرفة", "7391")
            hostLink = PartyClientLink(host, b)
        }

        fun now() = System.currentTimeMillis()

        fun pump() {
            val n = now()
            hostLink.pump(n)
            for (l in links) l.pump(n)
            hub.pump(n)
        }

        fun until(ms: Long, cond: () -> Boolean): Boolean {
            val end = now() + ms
            while (now() < end) {
                pump()
                if (cond()) return true
                Thread.sleep(3)
            }
            pump()
            return cond()
        }

        fun join(name: String, code: String = "", stampOverride: String? = null): PartyClient {
            val c = PartyClient(name, "321", stampOverride ?: stamp)
            val w = LineWire.connect("127.0.0.1", server.port)
            c.join(code)
            links.add(PartyClientLink(c, w))
            return c
        }

        fun close() { try { hub.shutdown() } finally { server.close() } }
    }

    @Test fun aWholeGameOverRealConnections() {
        val rig = Rig(PartyRules().apply { kinds = linkedSetOf(RoundKind.QUIZ, RoundKind.SCRAMBLE, RoundKind.RIDDLE); powers = true; target = 0; rounds = 5 }, stamp)
        try {
            val a = rig.join("ليلى")
            val b = rig.join("خالد")
            assertTrue(rig.until(5000) { rig.room.pending().size == 2 })
            assertTrue(rig.until(2000) { a.phase == CPhase.WAITING && b.phase == CPhase.WAITING })
            for (p in rig.room.pending().map { it.id }) assertTrue(rig.room.accept(p, rig.now()))
            assertTrue(rig.until(5000) { a.phase == CPhase.LOBBY && b.phase == CPhase.LOBBY && rig.host.players.size == 3 })
            assertTrue(rig.room.start(rig.now()))
            val all = listOf(rig.host, a, b)
            assertTrue(rig.until(60_000) {
                val s = rig.room.spec
                for (c in all) {
                    val r = c.round
                    if (s != null && r != null && c.phase == CPhase.ACTIVE && !c.answered && !c.spectating) {
                        when (r.kind) {
                            RoundKind.QUIZ, RoundKind.RIDDLE -> c.answerChoice(s.answer)
                            RoundKind.SCRAMBLE -> c.answerWord(s.word)
                            RoundKind.RACE -> c.finishRace(true)
                        }
                    }
                }
                all.all { it.phase == CPhase.ENDED }
            }, "the game did not finish: " + all.map { it.phase })
            val ends = all.map { it.end!! }
            for (e in ends) {
                assertEquals(3, e.rows.size)
                assertEquals(ends[0].rows.map { it.id to it.score }, e.rows.map { it.id to it.score })
            }
            assertEquals("rounds", ends[0].why)
            assertTrue(ends[0].rows.all { it.answered == 5 })
        } finally { rig.close() }
    }

    @Test fun aClosedConnectionLeavesTheRoom() {
        val rig = Rig(PartyRules(), stamp)
        try {
            val a = rig.join("ليلى")
            assertTrue(rig.until(5000) { rig.room.pending().size == 1 })
            assertTrue(rig.room.accept(rig.room.pending().single().id, rig.now()))
            assertTrue(rig.until(5000) { a.phase == CPhase.LOBBY })
            assertEquals(2, rig.room.joinedCount())
            rig.links[0].pipe.close()
            assertTrue(rig.until(5000) { rig.room.joinedCount() == 1 && rig.host.players.size == 1 })
            assertEquals(listOf("صاحب"), rig.host.players.map { it.name })
        } finally { rig.close() }
    }

    @Test fun aFriendIsToldWhyHeWasRefused() {
        val rig = Rig(PartyRules(), stamp)
        try {
            val old = rig.join("قديم", stampOverride = "other")
            val wrong = rig.join("مخطئ", code = "0000")
            assertTrue(rig.until(5000) { old.phase == CPhase.CLOSED && wrong.phase == CPhase.CLOSED })
            assertEquals("version", old.closedWhy)
            assertEquals("code", wrong.closedWhy)
            assertEquals(1, rig.room.joinedCount())
        } finally { rig.close() }
    }

    @Test fun anUnreachableRoomIsReportedAtOnce() {
        val s = PartyServer.open(0)!!
        val port = s.port
        s.close()
        val c = PartyClient("ليلى", "1", stamp)
        val w = LineWire.connect("127.0.0.1", port, 1500)
        c.join("")
        val link = PartyClientLink(c, w)
        val end = System.currentTimeMillis() + 4000
        while (c.phase != CPhase.CLOSED && System.currentTimeMillis() < end) { link.pump(System.currentTimeMillis()); Thread.sleep(5) }
        assertEquals(CPhase.CLOSED, c.phase)
        assertEquals("unreachable", c.closedWhy)
    }

    @Test fun garbageIsIgnoredAndEndlessTextCutsTheConnection() {
        val rig = Rig(PartyRules(), stamp)
        try {
            val s = Socket("127.0.0.1", rig.server.port)
            s.soTimeout = 100
            val out = s.getOutputStream()
            out.write("}{ not json\n\n[1,2]\n{\"t\":\"zzz\"}\n{\"t\":\"ans\",\"r\":1,\"a\":0}\n".toByteArray())
            out.write(("{\"t\":\"join\",\"ver\":" + PartyProto.VERSION + ",\"data\":\"" + stamp + "\",\"n\":\"عابر\",\"v\":\"7\",\"code\":\"\"}\n").toByteArray())
            out.flush()
            assertTrue(rig.until(5000) { rig.room.pending().size == 1 })
            assertEquals("007", rig.room.pending()[0].verify)
            val answer = readLine(s.getInputStream(), rig)
            assertTrue(answer.contains("\"wait\""), answer)

            // a second connection sends text that never ends: the room closes it
            val e = Socket("127.0.0.1", rig.server.port)
            e.soTimeout = 100
            val chunk = ByteArray(20_000) { 'a'.code.toByte() }
            var cut = false
            try { repeat(40) { e.getOutputStream().write(chunk) } } catch (x: Exception) { cut = true }
            val end = System.currentTimeMillis() + 5000
            while (!cut && System.currentTimeMillis() < end) {
                rig.pump()
                try { if (e.getInputStream().read() < 0) cut = true } catch (x: java.net.SocketTimeoutException) { } catch (x: Exception) { cut = true }
            }
            assertTrue(cut, "the connection that sent endless text is still open")
            s.close(); e.close()
        } finally { rig.close() }
    }

    private fun readLine(i: InputStream, rig: Rig): String {
        val sb = StringBuilder()
        val end = System.currentTimeMillis() + 5000
        while (System.currentTimeMillis() < end) {
            rig.pump()
            try {
                val c = i.read()
                if (c < 0 || c == '\n'.code) break
                sb.append(c.toChar())
            } catch (x: java.net.SocketTimeoutException) { }
        }
        return sb.toString()
    }

    @Test fun theServerFindsAFreePort() {
        val a = PartyServer.open(0)!!
        val b = PartyServer.open(a.port)
        try {
            assertNotNull(b)
            assertTrue(b.port != a.port)
        } finally { a.close(); b?.close() }
    }

    @Test fun theFinderListsRoomsForAFewSecondsOnly() {
        val f = PartyFinder(stamp)
        f.start()
        val sock = DatagramSocket()
        try {
            fun beacon(room: String, ver: Int, data: String, port: Int = 47813) {
                val m = PartyBeacon.message(room, port, 3, 6, false, data).toMutableMap()
                m["ver"] = ver
                val b = Json.write(m).toByteArray(Charsets.UTF_8)
                sock.send(DatagramPacket(b, b.size, InetAddress.getByName("127.0.0.1"), PartyProto.BEACON_PORT))
            }
            val end = System.currentTimeMillis() + 5000
            // wrong data version and wrong protocol are not listed; a good one is
            while (System.currentTimeMillis() < end && f.rooms(System.currentTimeMillis()).isEmpty() && !f.failed) {
                beacon("قديمة", PartyProto.VERSION, "zzz")
                beacon("بعيدة", PartyProto.VERSION + 1, stamp)
                beacon("غرفة سامي", PartyProto.VERSION, stamp)
                Thread.sleep(50)
            }
            if (f.failed) return   // this machine does not allow listening on that port: nothing to check here
            val rooms = f.rooms(System.currentTimeMillis())
            assertEquals(listOf("غرفة سامي"), rooms.map { it.name })
            assertEquals(3, rooms[0].players)
            assertEquals(6, rooms[0].max)
            assertFalse(rooms[0].locked)
            assertEquals("127.0.0.1", rooms[0].host)
            assertEquals(PartyProto.PORT, rooms[0].port)
            assertTrue(f.rooms(System.currentTimeMillis() + 10_000).isEmpty(), "a room that stopped calling is forgotten")
        } finally { sock.close(); f.stop() }
    }

    @Test fun addressesAreHandedOutWithoutErrors() {
        val a = PartyNet.localAddresses()
        for (x in a) assertTrue(Regex("\\d+\\.\\d+\\.\\d+\\.\\d+").matches(x), x)
        assertTrue(PartyNet.broadcastAddresses().isNotEmpty())
    }
}
