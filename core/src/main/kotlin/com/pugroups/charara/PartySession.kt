package com.pugroups.charara

import com.pugroups.charara.logic.LineWire
import com.pugroups.charara.logic.MemPipe
import com.pugroups.charara.logic.PPhase
import com.pugroups.charara.logic.PartyBeacon
import com.pugroups.charara.logic.PartyClient
import com.pugroups.charara.logic.PartyClientLink
import com.pugroups.charara.logic.PartyHub
import com.pugroups.charara.logic.PartyMaker
import com.pugroups.charara.logic.PartyNet
import com.pugroups.charara.logic.PartyProto
import com.pugroups.charara.logic.PartyRoom
import com.pugroups.charara.logic.PartyRules
import com.pugroups.charara.logic.PartyServer
import com.pugroups.charara.logic.PartyTiming
import com.pugroups.charara.logic.RaceCatalog
import com.pugroups.charara.logic.Rng

/** What only the phone itself can do. The Android launcher gives the real one; the desktop and the screenshot runs use this one. */
open class Platform {
    /** Lets the Wi-Fi chip pass broadcast packets (so that rooms can be heard); off again when the friends challenge is left. */
    open fun wifiBroadcast(on: Boolean) {}

    /** Keeps the screen from going dark while a room is open or joined (a sleeping phone drops out of the game). */
    open fun keepAwake(on: Boolean) {}

    /** Reminds the player after `delayMs` that a heart is back; 0 cancels the reminder. */
    open fun heartReminder(delayMs: Long) {}

    /** Opens the phone's mail app with a letter ready to be sent by the player; false when there is none. Nothing is sent by the game itself. */
    open fun writeMail(to: String, subject: String, body: String): Boolean = false

    /** The version of the game and the phone it runs on, for a report. */
    open val about: String get() = "desktop"

    /** True in a build made for trying the game out (a debug APK, the desktop): only there the menu can open every level. */
    open val trial: Boolean get() = false
}

/**
 * One visit to the friends challenge: the owner's room (with its network side and its call-out on the Wi-Fi), a practice room with
 * computer players only, or a friend's phone joined to somebody else's room. The screen asks it to [pump] on every frame.
 */
class PartySession private constructor(
    val app: CharaApp, val mode: Mode, val client: PartyClient, private val link: PartyClientLink,
    val room: PartyRoom?, private val hub: PartyHub?, private val server: PartyServer?
) {
    enum class Mode { HOST, SOLO, GUEST }

    val isHost: Boolean get() = room != null
    var closed = false
        private set
    /** The addresses of this phone on the Wi-Fi, to tell the friends who cannot find the room. */
    val addresses: List<String> = if (mode == Mode.HOST) PartyNet.localAddresses() else emptyList()
    val port: Int get() = server?.port ?: 0

    private var beacon: PartyBeacon? = null
    @Volatile private var beaconInfo: Map<String, Any?> = emptyMap()
    private var lastBeacon = -10_000L
    private val extra = ArrayList<PartyClientLink>()

    private fun startBeacon() {
        val r = room ?: return
        val srv = server ?: return
        val b = PartyBeacon { beaconInfo }
        beaconInfo = PartyBeacon.message(r.roomName, srv.port, r.joinedCount(), r.rules.maxPlayers, false, r.stamp)
        b.start()
        beacon = b
    }

    /** Moves everything along: call it on every frame. */
    fun pump() {
        if (closed) return
        val now = app.nowMs()
        link.pump(now)
        hub?.pump(now)
        link.pump(now)
        for (l in extra) l.pump(now)
        val r = room
        if (r != null && beacon != null && now - lastBeacon >= 700L) {
            lastBeacon = now
            beaconInfo = PartyBeacon.message(r.roomName, port, r.joinedCount(), r.rules.maxPlayers, r.locked || r.phase != PPhase.LOBBY, r.stamp)
        }
    }

    /** Leaves (a friend) or closes the room (the owner): everyone is told. */
    fun close() {
        if (closed) return
        closed = true
        beacon?.stop()
        if (hub != null) hub.shutdown()
        else {
            client.leave()
            for (l in client.takeOut()) link.pipe.send(l)
            link.pipe.close()
        }
        if (mode != Mode.SOLO) { app.platform.wifiBroadcast(false); app.platform.keepAwake(false) }
    }

    /** For the screenshot runs: a phone in the room that asks to come in, as a friend's would. */
    fun addDemoFriend(name: String, verify: String): PartyClient? {
        val h = hub ?: return null
        val c = PartyClient(name, verify, client.stamp)
        val (a, b) = MemPipe.pair()
        h.add(a, app.nowMs())
        c.join("")
        extra.add(PartyClientLink(c, b))
        return c
    }

    companion object {
        private fun seed(): Int = (System.nanoTime() xor (System.currentTimeMillis() * 31L)).toInt()

        private fun make(app: CharaApp, rules: PartyRules, solo: Boolean, seed: Int): PartySession? {
            rules.normalize()
            val name = app.partyName()
            val bank = app.partyBank()
            val stamp = app.partyStamp()
            val maker = PartyMaker(bank, app.data.quiz.flatMap { it.riddles }, rules, RaceCatalog.of(app.data), seed)
            val server = if (solo) null else PartyServer.open(PartyProto.PORT)
            if (!solo && server == null) return null
            val code = (1000 + Rng(seed xor 0x5bd1).int(9000)).toString()
            val roomName = "غرفة " + name
            val room = PartyRoom(rules, maker, roomName, code, stamp, seed)
            val hub = PartyHub(room, server)
            room.addHost(name, app.nowMs())
            val (a, b) = MemPipe.pair()
            hub.attachLocal(a)
            val client = PartyClient(name, "", stamp)
            client.asHost(roomName, code)
            val s = PartySession(app, if (solo) Mode.SOLO else Mode.HOST, client, PartyClientLink(client, b), room, hub, server)
            if (!solo) {
                app.platform.wifiBroadcast(true)
                app.platform.keepAwake(true)
                s.startBeacon()
            }
            s.pump()
            return s
        }

        /** The owner opens a room on the Wi-Fi. Null when this phone cannot listen for friends. */
        fun host(app: CharaApp, rules: PartyRules, seed: Int = seed()): PartySession? = make(app, rules, false, seed)

        /** A room with computer players only, to practise. */
        fun solo(app: CharaApp, rules: PartyRules, bots: Int, seed: Int = seed()): PartySession {
            val s = make(app, rules.copy().also { it.maxPlayers = maxOf(it.maxPlayers, bots + 1) }, true, seed)!!
            repeat(bots) { s.room!!.addBot(app.nowMs()) }
            s.pump()
            return s
        }

        /** A friend joins somebody's room: connects in the background and asks to come in. */
        fun guest(app: CharaApp, host: String, port: Int, code: String): PartySession {
            val stamp = app.partyStamp()
            val verify = (100 + java.util.Random().nextInt(900)).toString()
            val client = PartyClient(app.partyName(), verify, stamp)
            val wire = LineWire.connect(host, port)
            client.join(code)
            app.platform.wifiBroadcast(true)
            app.platform.keepAwake(true)
            return PartySession(app, Mode.GUEST, client, PartyClientLink(client, wire), null, null, null)
        }
    }
}
