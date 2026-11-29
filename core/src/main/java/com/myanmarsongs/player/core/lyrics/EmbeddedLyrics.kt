package com.myanmarsongs.player.core.lyrics

import java.io.DataInputStream
import java.io.InputStream
import java.nio.ByteBuffer
import java.nio.ByteOrder

// MediaMetadataRetriever exposes no public lyrics key. Read ID3v2 ULT/USLT frames
// (MP3) and native FLAC Vorbis comments directly. Bound reads and ignore unsupported
// frames so a broken tag, large cover, or unsupported container cannot block playback.
internal object EmbeddedLyrics {
    private const val MAX_BYTES = 8 * 1024 * 1024

    fun read(source: InputStream): String? {
        val input = DataInputStream(source.buffered())
        val magic = ByteArray(4).also(input::readFully)
        return when {
            magic.toString(Charsets.US_ASCII) == "fLaC" -> flac(input)
            magic.copyOf(3).toString(Charsets.US_ASCII) == "ID3" -> id3(input, magic[3].toInt())
            else -> null
        }
    }

    private fun id3(input: DataInputStream, version: Int): String? {
        if (version !in 2..4) return null
        input.readUnsignedByte()
        val flags = input.readUnsignedByte()
        if (version == 2 && flags and 0x40 != 0) return null
        val size = number(ByteArray(4).also(input::readFully), 0, 4, true)
        if (size !in 1..MAX_BYTES) return null
        val raw = ByteArray(size).also(input::readFully)
        val data = if (version < 4 && flags and 0x80 != 0) unsync(raw) else raw
        var pos = 0
        if (version >= 3 && flags and 0x40 != 0) {
            if (data.size < 4) return null
            val ext = number(data, 0, 4, version == 4)
            if (ext !in 1..data.size) return null
            pos = ext + if (version == 3) 4 else 0
        }
        val short = version == 2
        val header = if (short) 6 else 10
        while (pos <= data.size - header && data[pos] != 0.toByte()) {
            val idSize = if (short) 3 else 4
            val id = String(data, pos, idSize, Charsets.US_ASCII)
            val length = number(data, pos + idSize, idSize, version == 4)
            val format = if (short) 0 else data[pos + 9].toInt() and 255
            pos += header
            if (length !in 1..(data.size - pos)) return null
            if (id == "USLT" || id == "ULT") {
                val simple = format == 0 || (version == 4 && format == 2)
                if (simple) {
                    val frame = data.copyOfRange(pos, pos + length)
                    val body = if (version == 4 && (format and 2 != 0 || flags and 0x80 != 0)) unsync(frame) else frame
                    decodeLyrics(body)?.let { return it }
                }
            }
            pos += length
        }
        return null
    }

    private fun number(bytes: ByteArray, start: Int, count: Int, syncSafe: Boolean): Int {
        var value = 0L
        for (i in start until start + count) {
            val byte = bytes[i].toInt() and 255
            if (syncSafe && byte > 127) return -1
            value = (value shl (if (syncSafe) 7 else 8)) + byte
        }
        return if (value <= Int.MAX_VALUE) value.toInt() else -1
    }

    private fun unsync(data: ByteArray): ByteArray {
        val out = ByteArray(data.size)
        var i = 0
        var n = 0
        while (i < data.size) {
            val b = data[i++]
            out[n++] = b
            if (b == (-1).toByte() && i < data.size && data[i] == 0.toByte()) i++
        }
        return out.copyOf(n)
    }

    private fun decodeLyrics(frame: ByteArray): String? {
        if (frame.size < 6) return null
        val charset = when (frame[0].toInt()) {
            0 -> Charsets.ISO_8859_1
            1 -> Charsets.UTF_16
            2 -> Charsets.UTF_16BE
            3 -> Charsets.UTF_8
            else -> return null
        }
        val width = if (charset == Charsets.UTF_16 || charset == Charsets.UTF_16BE) 2 else 1
        var i = 4 // encoding byte and three-byte language precede the description
        while (i <= frame.size - width) {
            if (frame[i] == 0.toByte() && (width == 1 || frame[i + 1] == 0.toByte())) {
                i += width
                val decoded = String(frame, i, frame.size - i, charset)
                return decoded.trimEnd('\u0000').trim().takeIf { it.isNotEmpty() }
            }
            i += width
        }
        return null
    }

    private fun flac(input: DataInputStream): String? {
        var remaining = MAX_BYTES
        while (remaining >= 4) {
            val type = input.readUnsignedByte()
            val size = number(ByteArray(3).also(input::readFully), 0, 3, false)
            remaining -= 4
            if (size > remaining) return null
            remaining -= size
            if (type and 127 == 4) {
                val buffer = ByteBuffer.wrap(ByteArray(size).also(input::readFully)).order(ByteOrder.LITTLE_ENDIAN)
                fun field(): String? {
                    if (buffer.remaining() < 4) return null
                    val n = buffer.int
                    if (n !in 0..buffer.remaining()) return null
                    return ByteArray(n).also { buffer.get(it) }.toString(Charsets.UTF_8)
                }
                field() ?: return null // vendor
                if (buffer.remaining() < 4) return null
                val count = buffer.int
                if (count !in 0..buffer.remaining() / 4) return null
                repeat(count) {
                    val tag = field() ?: return null
                    val key = tag.substringBefore('=')
                    if (key.equals("LYRICS", true) || key.equals("UNSYNCEDLYRICS", true)) {
                        tag.substringAfter('=', "").trim().takeIf { it.isNotEmpty() }?.let { return it }
                    }
                }
            } else {
                var left = size
                while (left > 0) {
                    val skipped = input.skipBytes(left)
                    if (skipped == 0) return null
                    left -= skipped
                }
            }
            if (type and 128 != 0) break
        }
        return null
    }
}
