package com.earendel.currency.domain

data class AmountInput(
    val text: String = "1",
    val replaceOnNextKey: Boolean = true,
    val cursor: Int = text.length
) {
    val isPlaceholder: Boolean get() = text == "0"
    val isGhost: Boolean get() = text == "1" && replaceOnNextKey
}

object AmountEditor {
    const val MAX_LENGTH = 15
    const val MAX_FRACTION_DIGITS = 8

    private val pasteable = Regex("^\\d*\\.?\\d*$")

    fun clear(): AmountInput = AmountInput(text = "0", replaceOnNextKey = true)

    fun append(state: AmountInput, key: String): AmountInput =
        if (key == ".") appendDot(state) else appendDigits(state, key)

    fun moveCursor(state: AmountInput, index: Int): AmountInput =
        state.copy(cursor = index.coerceIn(0, state.text.length), replaceOnNextKey = false)

    fun delete(state: AmountInput): AmountInput {
        if (state.replaceOnNextKey) return clear()
        if (state.cursor == 0) return state
        val next = state.text.removeRange(state.cursor - 1, state.cursor)
        if (next.isEmpty() || next == "0") return clear()
        return edited(next, state.cursor - 1)
    }

    fun fromPaste(raw: String): AmountInput? {
        val cleaned = raw.trim().replace(",", "").replace(" ", "").replace("_", "")
        if (cleaned.isEmpty() || !pasteable.matches(cleaned)) return null
        val withLeadingZero = if (cleaned.startsWith(".")) "0$cleaned" else cleaned
        val whole = withLeadingZero.substringBefore('.').trimStart('0').ifEmpty { "0" }
        val joined = if (withLeadingZero.contains('.')) {
            whole + "." + withLeadingZero.substringAfter('.')
        } else {
            whole
        }
        if (joined.length > MAX_LENGTH) return null
        if (fractionLength(joined) > MAX_FRACTION_DIGITS) return null
        return AmountInput(joined, false)
    }

    private fun appendDot(state: AmountInput): AmountInput {
        val base = if (state.replaceOnNextKey) "0" else state.text
        val at = if (state.replaceOnNextKey) base.length else state.cursor
        if (base.contains('.')) return state.copy(replaceOnNextKey = false)
        val candidate = base.substring(0, at) + "." + base.substring(at)
        if (candidate.length > MAX_LENGTH || fractionLength(candidate) > MAX_FRACTION_DIGITS) return state
        return edited(candidate, at + 1)
    }

    private fun appendDigits(state: AmountInput, digits: String): AmountInput {
        val base = if (state.replaceOnNextKey || state.text == "0") "" else state.text
        val at = if (base.isEmpty()) 0 else state.cursor
        val candidate = base.substring(0, at) + digits + base.substring(at)
        val result = edited(candidate, at + digits.length)
        if (result.text.length > MAX_LENGTH) return state
        if (fractionLength(result.text) > MAX_FRACTION_DIGITS) return state
        return result
    }

    private fun edited(candidate: String, cursor: Int): AmountInput {
        val text = normalizeLeadingZeros(candidate)
        val shifted = cursor - (candidate.length - text.length)
        return AmountInput(text, false, shifted.coerceIn(0, text.length))
    }

    private fun normalizeLeadingZeros(value: String): String {
        val whole = value.substringBefore('.').trimStart('0').ifEmpty { "0" }
        return if (value.contains('.')) whole + "." + value.substringAfter('.') else whole
    }

    private fun fractionLength(value: String): Int =
        if (value.contains('.')) value.substringAfter('.').length else 0
}
