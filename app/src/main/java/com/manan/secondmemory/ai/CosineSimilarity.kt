package com.manan.secondmemory.ai

import kotlin.math.sqrt

object CosineSimilarity {

    fun calculate(
        a: FloatArray,
        b: FloatArray
    ): Float {

        require(a.size == b.size) {
            "Vectors must have the same dimensions"
        }

        if (a.isEmpty()) {
            return 0f
        }

        var dotProduct = 0.0
        var magnitudeA = 0.0
        var magnitudeB = 0.0

        for (i in a.indices) {

            dotProduct +=
                a[i].toDouble() * b[i].toDouble()

            magnitudeA +=
                a[i].toDouble() * a[i].toDouble()

            magnitudeB +=
                b[i].toDouble() * b[i].toDouble()
        }

        val denominator =
            sqrt(magnitudeA) * sqrt(magnitudeB)

        if (denominator == 0.0) {
            return 0f
        }

        return (dotProduct / denominator).toFloat()
    }
}