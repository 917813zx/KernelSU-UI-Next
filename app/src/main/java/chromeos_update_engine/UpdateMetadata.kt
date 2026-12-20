package chromeos_update_engine

import java.io.IOException
import java.nio.charset.StandardCharsets

/**
 * Small, wire-compatible reader for the subset of update_metadata.proto used by
 * the OTA payload extractor. Keeping this parser in source avoids executing the
 * host-native protoc binary during Android/Termux builds.
 *
 * Unknown protobuf fields are skipped, so manifests produced by newer Android
 * releases remain forward-compatible as long as the fields consumed by
 * Payload.kt retain their protobuf field numbers.
 */
object UpdateMetadata {

    class ProtoBytes internal constructor(private val value: ByteArray) {
        fun toByteArray(): ByteArray = value.copyOf()

        companion object {
            internal val EMPTY = ProtoBytes(ByteArray(0))
        }
    }

    class Extent internal constructor(
        val startBlock: Long,
        val numBlocks: Long,
    ) {
        companion object {
            internal fun parse(reader: ProtoReader): Extent {
                var startBlock = 0L
                var numBlocks = 0L
                while (reader.hasRemaining()) {
                    val tag = reader.readTag()
                    when {
                        tag.fieldNumber == 1 && tag.wireType == 0 ->
                            startBlock = reader.readVarint64()
                        tag.fieldNumber == 2 && tag.wireType == 0 ->
                            numBlocks = reader.readVarint64()
                        else -> reader.skipField(tag)
                    }
                }
                return Extent(startBlock, numBlocks)
            }
        }
    }

    class PartitionInfo internal constructor(
        val size: Long,
        val hash: ProtoBytes,
        private val hashPresent: Boolean,
    ) {
        fun hasHash(): Boolean = hashPresent

        companion object {
            internal fun parse(reader: ProtoReader): PartitionInfo {
                var size = 0L
                var hash = ProtoBytes.EMPTY
                var hasHash = false
                while (reader.hasRemaining()) {
                    val tag = reader.readTag()
                    when {
                        tag.fieldNumber == 1 && tag.wireType == 0 ->
                            size = reader.readVarint64()
                        tag.fieldNumber == 2 && tag.wireType == 2 -> {
                            hash = ProtoBytes(reader.readBytes())
                            hasHash = true
                        }
                        else -> reader.skipField(tag)
                    }
                }
                return PartitionInfo(size, hash, hasHash)
            }
        }
    }

    class InstallOperation private constructor(
        private val operationType: Type,
        val dataOffset: Long,
        val dataLength: Long,
        val dstExtentsList: List<Extent>,
    ) {
        enum class Type(val number: Int) {
            REPLACE(0),
            REPLACE_BZ(1),
            MOVE(2),
            BSDIFF(3),
            SOURCE_COPY(4),
            SOURCE_BSDIFF(5),
            ZERO(6),
            DISCARD(7),
            REPLACE_XZ(8),
            PUFFDIFF(9),
            BROTLI_BSDIFF(10),
            ZUCCHINI(11),
            LZ4DIFF_BSDIFF(12),
            LZ4DIFF_PUFFDIFF(13),
            REPLACE_ZSTD(14),
            ;

            companion object {
                internal fun fromNumber(number: Int): Type =
                    entries.firstOrNull { it.number == number }
                        ?: throw IOException("Unknown InstallOperation.Type value: $number")
            }
        }

        val dstExtentsCount: Int
            get() = dstExtentsList.size

        fun getType(): Type = operationType

        fun getDstExtents(index: Int): Extent = dstExtentsList[index]

        companion object {
            internal fun parse(reader: ProtoReader): InstallOperation {
                var operationType: Type? = null
                var dataOffset = 0L
                var dataLength = 0L
                val dstExtents = ArrayList<Extent>()

                while (reader.hasRemaining()) {
                    val tag = reader.readTag()
                    when {
                        tag.fieldNumber == 1 && tag.wireType == 0 ->
                            operationType = Type.fromNumber(reader.readVarint32())
                        tag.fieldNumber == 2 && tag.wireType == 0 ->
                            dataOffset = reader.readVarint64()
                        tag.fieldNumber == 3 && tag.wireType == 0 ->
                            dataLength = reader.readVarint64()
                        tag.fieldNumber == 6 && tag.wireType == 2 ->
                            dstExtents += Extent.parse(reader.readSubReader())
                        else -> reader.skipField(tag)
                    }
                }

                return InstallOperation(
                    operationType ?: throw IOException("InstallOperation is missing required type"),
                    dataOffset,
                    dataLength,
                    dstExtents,
                )
            }
        }
    }

    class PartitionUpdate internal constructor(
        val partitionName: String,
        val newPartitionInfo: PartitionInfo,
        val operationsList: List<InstallOperation>,
    ) {
        val operationsCount: Int
            get() = operationsList.size

        companion object {
            internal fun parse(reader: ProtoReader): PartitionUpdate {
                var partitionName: String? = null
                var newPartitionInfo = PartitionInfo(0L, ProtoBytes.EMPTY, false)
                val operations = ArrayList<InstallOperation>()

                while (reader.hasRemaining()) {
                    val tag = reader.readTag()
                    when {
                        tag.fieldNumber == 1 && tag.wireType == 2 ->
                            partitionName = reader.readString()
                        tag.fieldNumber == 7 && tag.wireType == 2 ->
                            newPartitionInfo = PartitionInfo.parse(reader.readSubReader())
                        tag.fieldNumber == 8 && tag.wireType == 2 ->
                            operations += InstallOperation.parse(reader.readSubReader())
                        else -> reader.skipField(tag)
                    }
                }

                return PartitionUpdate(
                    partitionName ?: throw IOException("PartitionUpdate is missing required partition_name"),
                    newPartitionInfo,
                    operations,
                )
            }
        }
    }

    class DeltaArchiveManifest private constructor(
        val blockSize: Int,
        val partitionsList: List<PartitionUpdate>,
    ) {
        companion object {
            @JvmStatic
            @Throws(IOException::class)
            fun parseFrom(bytes: ByteArray): DeltaArchiveManifest {
                val reader = ProtoReader(bytes)
                var blockSize = 4096
                val partitions = ArrayList<PartitionUpdate>()

                while (reader.hasRemaining()) {
                    val tag = reader.readTag()
                    when {
                        tag.fieldNumber == 3 && tag.wireType == 0 ->
                            blockSize = reader.readVarint32()
                        tag.fieldNumber == 13 && tag.wireType == 2 ->
                            partitions += PartitionUpdate.parse(reader.readSubReader())
                        else -> reader.skipField(tag)
                    }
                }

                if (blockSize <= 0) {
                    throw IOException("Invalid DeltaArchiveManifest block_size: $blockSize")
                }
                return DeltaArchiveManifest(blockSize, partitions)
            }
        }
    }

    internal data class FieldTag(val fieldNumber: Int, val wireType: Int)

    internal class ProtoReader(
        private val bytes: ByteArray,
        private var position: Int = 0,
        private val limit: Int = bytes.size,
    ) {
        fun hasRemaining(): Boolean = position < limit

        fun readTag(): FieldTag {
            if (!hasRemaining()) throw IOException("Unexpected end of protobuf message")
            val rawTag = readVarint32()
            if (rawTag == 0) throw IOException("Invalid protobuf tag 0")
            val fieldNumber = rawTag ushr 3
            val wireType = rawTag and 0x07
            if (fieldNumber == 0) throw IOException("Invalid protobuf field number 0")
            return FieldTag(fieldNumber, wireType)
        }

        fun readVarint32(): Int = readVarint64().toInt()

        fun readVarint64(): Long {
            var result = 0L
            var shift = 0
            while (shift < 64) {
                if (position >= limit) throw IOException("Truncated protobuf varint")
                val value = bytes[position++].toInt() and 0xff
                if (shift == 63 && (value and 0x7e) != 0) {
                    throw IOException("Protobuf varint exceeds 64 bits")
                }
                result = result or ((value and 0x7f).toLong() shl shift)
                if ((value and 0x80) == 0) return result
                shift += 7
            }
            throw IOException("Malformed protobuf varint")
        }

        fun readBytes(): ByteArray {
            val length = readVarint32()
            if (length < 0) throw IOException("Invalid negative protobuf length")
            requireAvailable(length)
            return bytes.copyOfRange(position, position + length).also { position += length }
        }

        fun readString(): String = String(readBytes(), StandardCharsets.UTF_8)

        fun readSubReader(): ProtoReader {
            val length = readVarint32()
            if (length < 0) throw IOException("Invalid negative protobuf message length")
            requireAvailable(length)
            val end = position + length
            return ProtoReader(bytes, position, end).also { position = end }
        }

        fun skipField(tag: FieldTag) {
            when (tag.wireType) {
                0 -> readVarint64()
                1 -> skipRawBytes(8)
                2 -> {
                    val length = readVarint32()
                    if (length < 0) throw IOException("Invalid negative protobuf field length")
                    skipRawBytes(length)
                }
                3 -> skipGroup(tag.fieldNumber)
                4 -> throw IOException("Unexpected protobuf end-group tag")
                5 -> skipRawBytes(4)
                else -> throw IOException("Invalid protobuf wire type: ${tag.wireType}")
            }
        }

        private fun skipGroup(groupFieldNumber: Int) {
            while (hasRemaining()) {
                val tag = readTag()
                if (tag.wireType == 4) {
                    if (tag.fieldNumber != groupFieldNumber) {
                        throw IOException("Mismatched protobuf end-group tag")
                    }
                    return
                }
                skipField(tag)
            }
            throw IOException("Unterminated protobuf group")
        }

        private fun skipRawBytes(length: Int) {
            if (length < 0) throw IOException("Invalid negative protobuf skip length")
            requireAvailable(length)
            position += length
        }

        private fun requireAvailable(length: Int) {
            if (length > limit - position) throw IOException("Truncated protobuf field")
        }
    }
}
