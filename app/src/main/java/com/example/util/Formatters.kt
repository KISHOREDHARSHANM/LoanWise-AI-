package com.example.util

import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.abs

object Formatters {
    private val currencyWhole = NumberFormat.getCurrencyInstance(Locale.US).apply {
        maximumFractionDigits = 0
        minimumFractionDigits = 0
    }

    private val currencyDecimals = NumberFormat.getCurrencyInstance(Locale.US).apply {
        maximumFractionDigits = 2
        minimumFractionDigits = 2
    }

    fun currency(amount: Double): String = currencyWhole.format(amount)

    fun currencyPrecise(amount: Double): String = currencyDecimals.format(amount)

    fun currencyCompact(amount: Double): String {
        val absVal = abs(amount)
        val sign = if (amount < 0) "-" else ""
        return when {
            absVal >= 1_000_000 -> "$sign$${"%.2f".format(Locale.US, absVal / 1_000_000)}M"
            absVal >= 10_000 -> "$sign$${"%.1f".format(Locale.US, absVal / 1_000)}k"
            else -> currencyWhole.format(amount)
        }
    }

    fun percent(ratio: Double, decimals: Int = 1): String =
        "%.${decimals}f%%".format(Locale.US, ratio * 100.0)

    fun metric(value: Double, decimals: Int = 3): String =
        "%.${decimals}f".format(Locale.US, value)

    fun dateTime(millis: Long): String {
        val sdf = SimpleDateFormat("MMM d, yyyy · HH:mm", Locale.US)
        return sdf.format(Date(millis))
    }

    fun dateShort(millis: Long): String {
        val sdf = SimpleDateFormat("MMM d, yyyy", Locale.US)
        return sdf.format(Date(millis))
    }

    fun fileTimestamp(millis: Long): String {
        val sdf = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US)
        return sdf.format(Date(millis))
    }
}
