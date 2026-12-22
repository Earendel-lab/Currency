package com.earendel.currency.domain

object TextFit {
    const val ADVANCE_EM = 0.5f

    fun size(
        characters: Int,
        availableWidth: Float,
        maxSize: Float,
        minSize: Float
    ): Float {
        if (characters <= 0 || availableWidth <= 0f) return maxSize
        val fitted = availableWidth / (characters * ADVANCE_EM)
        return fitted.coerceIn(minSize, maxSize)
    }
}
