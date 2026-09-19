package com.manan.secondmemory.ai

import java.nio.ByteBuffer
import java.nio.ByteOrder

object VectorSerializer {

    fun floatArrayToByteArray(
        vector: FloatArray
    ): ByteArray {

        val buffer =
            ByteBuffer
                .allocate(vector.size * Float.SIZE_BYTES)
                .order(ByteOrder.LITTLE_ENDIAN)

        vector.forEach { value ->
            buffer.putFloat(value)
        }

        return buffer.array()
    }

    fun byteArrayToFloatArray(
        bytes: ByteArray
    ): FloatArray {

        require(
            bytes.size % Float.SIZE_BYTES == 0
        ) {
            "Invalid embedding byte array size"
        }

        val buffer =
            ByteBuffer
                .wrap(bytes)
                .order(ByteOrder.LITTLE_ENDIAN)

        val vector =
            FloatArray(
                bytes.size / Float.SIZE_BYTES
            )

        for (i in vector.indices) {
            vector[i] = buffer.getFloat()
        }

        return vector
    }
}