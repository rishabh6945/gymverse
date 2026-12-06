package com.example.core

import java.security.MessageDigest
import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone

object GymFormatter {
    private val indianLocale: Locale = Locale.forLanguageTag("en-IN")
    private val istTimeZone: TimeZone = TimeZone.getTimeZone("Asia/Kolkata")

    fun formatInr(amountInr: Long): String {
        val sign = if (amountInr < 0) "-" else ""
        val digits = kotlin.math.abs(amountInr).toString()
        val formatted = if (digits.length <= 3) {
            digits
        } else {
            val lastThree = digits.takeLast(3)
            val rest = digits.dropLast(3)
            val groupedRest = rest.reversed().chunked(2).joinToString(",").reversed()
            "$groupedRest,$lastThree"
        }
        return "${sign}₹$formatted"
    }

    fun formatDateTimeIst(epochMillis: Long): String {
        if (epochMillis <= 0L) return "Pending"
        val sdf = SimpleDateFormat("dd MMM yyyy, hh:mm a", indianLocale)
        sdf.timeZone = istTimeZone
        return "${sdf.format(Date(epochMillis))} IST"
    }

    fun formatShortDateIst(epochMillis: Long): String {
        if (epochMillis <= 0L) return "—"
        val sdf = SimpleDateFormat("dd MMM yyyy", indianLocale)
        sdf.timeZone = istTimeZone
        return sdf.format(Date(epochMillis))
    }

    fun daysRemaining(endEpochMillis: Long, nowMillis: Long = System.currentTimeMillis()): Long {
        val diff = endEpochMillis - nowMillis
        if (diff <= 0L) return 0L
        return (diff / (24L * 60L * 60L * 1000L))
    }
}

object CouponCalculator {
    data class PriceBreakdown(
        val baseAmountInr: Long,
        val discountInr: Long,
        val taxableAmountInr: Long,
        val gstInr: Long,
        val totalAmountInr: Long,
        val appliedCode: String,
    )

    fun calculate(basePriceInr: Long, gstPercent: Long, rawCoupon: String): PriceBreakdown {
        val code = rawCoupon.trim().uppercase(Locale.ROOT)
        val discount = when (code) {
            "COPPER15" -> (basePriceInr * 15L) / 100L
            "WELCOME10" -> (basePriceInr * 10L) / 100L
            "ANNUAL500" -> if (basePriceInr >= 4000L) 500L else 0L
            else -> 0L
        }.coerceAtMost(basePriceInr)
        val taxable = (basePriceInr - discount).coerceAtLeast(0L)
        val gst = (taxable * gstPercent) / 100L
        return PriceBreakdown(
            baseAmountInr = basePriceInr,
            discountInr = discount,
            taxableAmountInr = taxable,
            gstInr = gst,
            totalAmountInr = taxable + gst,
            appliedCode = if (discount > 0L) code else "",
        )
    }
}

object RotatingQrEngine {
    const val WINDOW_SECONDS = 30L

    data class RotatingToken(
        val payload: String,
        val nonce: String,
        val windowEpoch: Long,
        val secondsRemaining: Long,
        val progress: Float,
    )

    fun currentToken(
        userId: String,
        tenantId: String,
        branchId: String,
        nowMillis: Long = System.currentTimeMillis(),
    ): RotatingToken {
        val nowSeconds = nowMillis / 1000L
        val windowEpoch = nowSeconds / WINDOW_SECONDS
        val elapsedInWindow = nowSeconds % WINDOW_SECONDS
        val secondsRemaining = WINDOW_SECONDS - elapsedInWindow
        val progress = secondsRemaining.toFloat() / WINDOW_SECONDS.toFloat()
        val nonce = computeDigest("${userId}:${tenantId}:${branchId}:$windowEpoch")
        val payload = "GV1|$tenantId|$branchId|$userId|$windowEpoch|$nonce"
        return RotatingToken(
            payload = payload,
            nonce = nonce,
            windowEpoch = windowEpoch,
            secondsRemaining = secondsRemaining,
            progress = progress.coerceIn(0f, 1f),
        )
    }

    fun verifyToken(
        payload: String,
        expectedTenantId: String,
        expectedBranchId: String,
        expectedUserId: String,
        nowMillis: Long = System.currentTimeMillis(),
    ): Result<RotatingToken> {
        val parts = payload.split("|")
        if (parts.size != 6 || parts[0] != "GV1") {
            return Result.failure(IllegalArgumentException("Invalid Gymverse QR format."))
        }
        val tenantId = parts[1]
        val branchId = parts[2]
        val userId = parts[3]
        val windowStr = parts[4]
        val nonce = parts[5]
        if (tenantId != expectedTenantId) {
            return Result.failure(IllegalArgumentException("Cross-tenant QR pass rejected."))
        }
        if (branchId != expectedBranchId) {
            return Result.failure(IllegalArgumentException("Branch mismatch on QR pass."))
        }
        if (userId != expectedUserId) {
            return Result.failure(IllegalArgumentException("Pass holder identity mismatch."))
        }
        val windowEpoch = windowStr.toLongOrNull()
            ?: return Result.failure(IllegalArgumentException("Corrupted QR window."))
        val currentWindow = (nowMillis / 1000L) / WINDOW_SECONDS
        if (kotlin.math.abs(currentWindow - windowEpoch) > 1L) {
            return Result.failure(IllegalArgumentException("QR token expired. Please refresh pass."))
        }
        val expectedNonce = computeDigest("${userId}:${tenantId}:${branchId}:$windowEpoch")
        if (nonce != expectedNonce) {
            return Result.failure(IllegalArgumentException("QR signature verification failed."))
        }
        return Result.success(
            RotatingToken(
                payload = payload,
                nonce = nonce,
                windowEpoch = windowEpoch,
                secondsRemaining = WINDOW_SECONDS - ((nowMillis / 1000L) % WINDOW_SECONDS),
                progress = 1f,
            )
        )
    }

    private fun computeDigest(input: String): String {
        val bytes = MessageDigest.getInstance("SHA-256").digest(input.toByteArray())
        return bytes.take(6).joinToString("") { "%02X".format(it) }
    }
}
