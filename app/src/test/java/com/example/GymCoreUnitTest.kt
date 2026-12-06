package com.example

import com.example.core.CouponCalculator
import com.example.core.GymFormatter
import com.example.core.RotatingQrEngine
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class GymCoreUnitTest {

    @Test
    fun couponCalculator_appliesPercentageAndGstCorrectly() {
        val copper15 = CouponCalculator.calculate(basePriceInr = 10000L, gstPercent = 18L, rawCoupon = " copper15 ")
        assertEquals(1500L, copper15.discountInr)
        assertEquals(8500L, copper15.taxableAmountInr)
        assertEquals(1530L, copper15.gstInr)
        assertEquals(10030L, copper15.totalAmountInr)
        assertEquals("COPPER15", copper15.appliedCode)

        val invalid = CouponCalculator.calculate(basePriceInr = 3499L, gstPercent = 18L, rawCoupon = "ANNUAL500")
        assertEquals(0L, invalid.discountInr)
        assertEquals("", invalid.appliedCode)
    }

    @Test
    fun rotatingQrEngine_verifiesValidTokenAndRejectsTamperingAndCrossTenant() {
        val nowMs = 1_765_000_000_000L
        val token = RotatingQrEngine.currentToken(
            userId = "user_1",
            tenantId = "aurelia_1",
            branchId = "blr_1",
            nowMillis = nowMs,
        )

        val valid = RotatingQrEngine.verifyToken(
            payload = token.payload,
            expectedTenantId = "aurelia_1",
            expectedBranchId = "blr_1",
            expectedUserId = "user_1",
            nowMillis = nowMs + 5_000L,
        )
        assertTrue(valid.isSuccess)

        val crossTenant = RotatingQrEngine.verifyToken(
            payload = token.payload,
            expectedTenantId = "copperforge_2",
            expectedBranchId = "blr_1",
            expectedUserId = "user_1",
            nowMillis = nowMs,
        )
        assertTrue(crossTenant.isFailure)

        val branchMismatch = RotatingQrEngine.verifyToken(
            payload = token.payload,
            expectedTenantId = "aurelia_1",
            expectedBranchId = "mum_2",
            expectedUserId = "user_1",
            nowMillis = nowMs,
        )
        assertTrue(branchMismatch.isFailure)

        val expired = RotatingQrEngine.verifyToken(
            payload = token.payload,
            expectedTenantId = "aurelia_1",
            expectedBranchId = "blr_1",
            expectedUserId = "user_1",
            nowMillis = nowMs + 120_000L,
        )
        assertTrue(expired.isFailure)
    }

    @Test
    fun formatter_formatsInrWithIndianGrouping() {
        assertEquals("₹24,999", GymFormatter.formatInr(24999L))
        assertEquals("₹6,48,500", GymFormatter.formatInr(648500L))
    }
}
