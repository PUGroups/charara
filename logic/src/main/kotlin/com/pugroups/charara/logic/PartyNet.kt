package com.pugroups.charara.logic

import java.io.BufferedReader
import java.io.BufferedWriter
import java.io.InputStreamReader
import java.io.OutputStreamWriter
import java.net.DatagramPacket
import java.net.DatagramSocket
import java.net.Inet4Address
import java.net.InetAddress
import java.net.InetSocketAddress
import java.net.NetworkInterface
import java.net.ServerSocket
import java.net.Socket
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.ConcurrentLinkedQueue
import java.util.concurrent.LinkedBlockingQueue

/** A two-way line pipe (one JSON message per line). Reading never blocks: [poll] returns null when nothing has arrived. */
interface PartyPipe {
    fun send(line: String)
    fun poll(): String?
    /** False when the other end has gone and everything that had arrived has been read. */
    val open: Boolean
    /** Closes after everything already sent has gone out. */
    fun close()
}

/** An in-memory pipe: the owner's own phone talks to its room through one, and so do the tests. */
class MemPipe private constructor(private val rx: ConcurrentLinkedQueue<String>, private val tx: ConcurrentLinkedQueue<String>, private val shut: BooleanArray) : PartyPipe {
    override fun send(line: String) { if (!shut[0]) tx.add(line) }
    override fun poll(): String? = rx.poll()
    override val open: Boolean get() = !(shut[0] && rx.isEmpty())
    override fun close() { shut[0] = true }

    companion object {
        fun pair(): Pair<MemPipe, MemPipe> {
            val a = ConcurrentLinkedQueue<String>()
            val b = ConcurrentLinkedQueue<String>()
            val shut = BooleanArray(1)
            return Pair(MemPipe(a, b, shut), MemPipe(b, a, shut))
        }
    }
}

/**
 * A pipe over a TCP socket. Two small threads read and write, so the game never waits for the network: what is read is put
 * in a queue that [poll] empties. [connect] returns at once and connects in the background.
 */
class LineWire private constructor() : PartyPipe {
    private class Item(val line: String?)

    private val inbox = ConcurrentLinkedQueue<String>()
    private val outq = LinkedBlockingQueue<Item>()
    @Volatile private var alive = true
    @Volatile private var sock: Socket? = null

    override val open: Boolean get() = alive || inbox.isNotEmpty()

    override fun send(line: String) { if (alive) outq.add(Item(line)) }
    override fun poll(): String? = inbox.poll()
    override fun close() { outq.add(Item(null)) }

    /** The connection is up: the machine on the other end, as an address. */
    val remote: String get() = (sock?.inetAddress?.hostAddress) ?: ""

    private fun run(s: Socket) {
        sock = s
        try { s.tcpNoDelay = true } catch (e: Exception) { }
        val reader = Thread {
            try {
                val r = BufferedReader(InputStreamReader(s.getInputStream(), Charsets.UTF_8))
                while (true) {
                    val line = readLine(r) ?: break
                    if (line.isNotEmpty()) inbox.add(line)
                }
            } catch (e: Exception) { }
            alive = false
            try { s.close() } catch (e: Exception) { }
        }
        reader.isDaemon = true
        reader.name = "party-read"
        reader.start()
        val writer = Thread {
            try {
                val w = BufferedWriter(OutputStreamWriter(s.getOutputStream(), Charsets.UTF_8))
                while (true) {
                    val it = outq.take()
                    val line = it.line ?: break
                    w.write(line)
                    w.write("\n")
                    w.flush()
                }
            } catch (e: Exception) { }
            try { s.close() } catch (e: Exception) { }
            alive = false
        }
        writer.isDaemon = true
        writer.name = "party-write"
        writer.start()
    }

    companion object {
        const val MAX_LINE = 200_000

        /** One line, but never more than [MAX_LINE] characters: a phone that sends endless text is cut off, not listened to. */
        private fun readLine(r: BufferedReader): String? {
            val sb = StringBuilder()
            while (true) {
                val c = r.read()
                if (c < 0) return if (sb.isEmpty()) null else sb.toString()
                if (c == '\n'.code) return sb.toString()
                if (c != '\r'.code) {
                    sb.append(c.toChar())
                    if (sb.length > MAX_LINE) throw java.io.IOException("line too long")
                }
            }
        }

        /** A socket the server has accepted. */
        fun wrap(s: Socket): LineWire = LineWire().also { it.run(s) }

        /** Connects to a room in the background; the first lines sent wait until the connection is up. */
        fun connect(host: String, port: Int, timeoutMs: Int = 3500): LineWire {
            val w = LineWire()
            val t = Thread {
                val s = Socket()
                try {
                    s.connect(InetSocketAddress(host, port), timeoutMs)
                    if (!w.alive) { s.close(); return@Thread }
                    w.run(s)
                } catch (e: Exception) {
                    w.alive = false
                    try { s.close() } catch (e2: Exception) { }
                }
            }
            t.isDaemon = true
            t.name = "party-connect"
            t.start()
            return w
        }
    }
}

/** Waits for friends on a port: every connection that arrives is queued for [PartyHub.add]. */
class PartyServer private constructor(private val ss: ServerSocket) {
    private val accepted = ConcurrentLinkedQueue<LineWire>()
    @Volatile private var running = true
    val port: Int get() = ss.localPort

    init {
        val t = Thread {
            while (running) {
                try {
                    val s = ss.accept()
                    accepted.add(LineWire.wrap(s))
                } catch (e: Exception) {
                    if (!running) break
                }
            }
        }
        t.isDaemon = true
        t.name = "party-accept"
        t.start()
    }

    fun poll(): LineWire? = accepted.poll()

    fun close() {
        running = false
        try { ss.close() } catch (e: Exception) { }
    }

    companion object {
        /** Opens the preferred port or, when it is busy, one of the next few (0 = any free port). Null when none is free. */
        fun open(preferred: Int): PartyServer? {
            for (k in 0 until (if (preferred == 0) 1 else 10)) {
                try {
                    val ss = ServerSocket()
                    ss.reuseAddress = true
                    ss.bind(InetSocketAddress(if (preferred == 0) 0 else preferred + k))
                    return PartyServer(ss)
                } catch (e: Exception) { }
            }
            return null
        }
    }
}

/** Joins a [PartyRoom] to its connections: the owner's own pipe (connection 0) and the friends' sockets. Call [pump] every frame. */
class PartyHub(val room: PartyRoom, private val server: PartyServer? = null) {
    private val pipes = LinkedHashMap<Int, PartyPipe>()
    private var next = 1

    fun attachLocal(pipe: PartyPipe) { pipes[0] = pipe }

    fun add(pipe: PartyPipe, now: Long): Int {
        val c = next++
        pipes[c] = pipe
        room.connect(c, now)
        return c
    }

    fun pump(now: Long) {
        while (true) {
            val w = server?.poll() ?: break
            add(w, now)
        }
        for ((c, pipe) in pipes.entries.toList()) {
            while (true) {
                val line = pipe.poll() ?: break
                room.onMessage(c, line, now)
            }
            if (c != 0 && !pipe.open) {
                room.onDisconnect(c, now)
                pipes.remove(c)
            }
        }
        room.tick(now)
        for (o in room.drain()) {
            val p = pipes[o.conn] ?: continue
            if (o.line.isNotEmpty()) p.send(o.line)
            if (o.close) p.close()
        }
    }

    /** Closes the room and every connection. */
    fun shutdown() {
        room.close()
        for (o in room.drain()) {
            val p = pipes[o.conn] ?: continue
            if (o.line.isNotEmpty()) p.send(o.line)
        }
        for (p in pipes.values) p.close()
        pipes.clear()
        server?.close()
    }
}

/** Moves lines between a [PartyClient] and its pipe. */
class PartyClientLink(val client: PartyClient, val pipe: PartyPipe) {
    fun pump(now: Long) {
        while (true) {
            val l = pipe.poll() ?: break
            client.onMessage(l, now)
        }
        client.tick(now)
        for (l in client.takeOut()) pipe.send(l)
        if (!pipe.open) client.markLost()
    }
}

/** A room found on the network. */
class FoundRoom(val name: String, val host: String, val port: Int, val players: Int, val max: Int, val locked: Boolean, var seen: Long)

object PartyNet {
    /** The addresses of this phone on the networks it is joined to (Wi-Fi first), to show the owner of a room. */
    fun localAddresses(): List<String> {
        val out = ArrayList<Pair<Int, String>>()
        try {
            for (ni in NetworkInterface.getNetworkInterfaces()) {
                if (!ni.isUp || ni.isLoopback || ni.isVirtual) continue
                for (a in ni.inetAddresses) {
                    if (a is Inet4Address && !a.isLoopbackAddress && !a.isLinkLocalAddress) {
                        val rank = if (ni.name.startsWith("wlan") || ni.name.startsWith("ap") || ni.name.startsWith("en")) 0 else 1
                        out.add(Pair(rank, a.hostAddress ?: continue))
                    }
                }
            }
        } catch (e: Exception) { }
        return out.sortedBy { it.first }.map { it.second }.distinct()
    }

    /** Broadcast addresses of the networks this phone is on, and the general one. */
    fun broadcastAddresses(): List<InetAddress> {
        val out = LinkedHashSet<InetAddress>()
        try {
            for (ni in NetworkInterface.getNetworkInterfaces()) {
                if (!ni.isUp || ni.isLoopback) continue
                for (ia in ni.interfaceAddresses) ia.broadcast?.let { out.add(it) }
            }
        } catch (e: Exception) { }
        try { out.add(InetAddress.getByName("255.255.255.255")) } catch (e: Exception) { }
        return out.toList()
    }
}

/** Calls out the room on the local network once a second, so that friends' phones can list it. */
class PartyBeacon(private val info: () -> Map<String, Any?>) {
    @Volatile private var running = false
    private var thread: Thread? = null

    fun start() {
        if (running) return
        running = true
        val t = Thread {
            var sock: DatagramSocket? = null
            try {
                sock = DatagramSocket()
                sock.broadcast = true
                while (running) {
                    val bytes = Json.write(info()).toByteArray(Charsets.UTF_8)
                    for (a in PartyNet.broadcastAddresses()) {
                        try { sock.send(DatagramPacket(bytes, bytes.size, a, PartyProto.BEACON_PORT)) } catch (e: Exception) { }
                    }
                    try { Thread.sleep(1000) } catch (e: InterruptedException) { break }
                }
            } catch (e: Exception) { }
            try { sock?.close() } catch (e: Exception) { }
        }
        t.isDaemon = true
        t.name = "party-beacon"
        t.start()
        thread = t
    }

    fun stop() {
        running = false
        thread?.interrupt()
        thread = null
    }

    companion object {
        fun message(room: String, port: Int, players: Int, max: Int, locked: Boolean, stamp: String): Map<String, Any?> = mapOf(
            "app" to "qasr", "ver" to PartyProto.VERSION, "data" to stamp, "room" to room, "port" to port, "n" to players, "max" to max,
            "lock" to (if (locked) 1 else 0)
        )
    }
}

/** Listens for beacons: [rooms] lists the rooms heard in the last few seconds. */
class PartyFinder(private val stamp: String) {
    private val found = ConcurrentHashMap<String, FoundRoom>()
    @Volatile private var running = false
    private var thread: Thread? = null
    @Volatile var failed = false
        private set

    fun start() {
        if (running) return
        running = true
        val t = Thread {
            var sock: DatagramSocket? = null
            try {
                sock = DatagramSocket(null)
                sock.reuseAddress = true
                sock.bind(InetSocketAddress(PartyProto.BEACON_PORT))
                sock.soTimeout = 500
                val buf = ByteArray(2048)
                while (running) {
                    val p = DatagramPacket(buf, buf.size)
                    try { sock.receive(p) } catch (e: java.net.SocketTimeoutException) { continue }
                    try {
                        val j = J(Json.parse(String(p.data, 0, p.length, Charsets.UTF_8)))
                        if (j["app"].str("") != "qasr" || j["ver"].int(0) != PartyProto.VERSION || j["data"].str("") != stamp) continue
                        val host = p.address.hostAddress ?: continue
                        val port = j["port"].int(PartyProto.PORT)
                        found["$host:$port"] = FoundRoom(
                            j["room"].str(""), host, port, j["n"].int(1), j["max"].int(6), j["lock"].int(0) != 0, System.currentTimeMillis()
                        )
                    } catch (e: Exception) { }
                }
            } catch (e: Exception) {
                failed = true
            }
            try { sock?.close() } catch (e: Exception) { }
        }
        t.isDaemon = true
        t.name = "party-finder"
        t.start()
        thread = t
    }

    fun stop() {
        running = false
        thread?.interrupt()
        thread = null
        found.clear()
    }

    fun rooms(nowMs: Long): List<FoundRoom> {
        found.entries.removeIf { nowMs - it.value.seen > 4500L }
        return found.values.sortedBy { it.name }
    }
}
