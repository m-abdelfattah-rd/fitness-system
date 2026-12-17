package com.mohammad.sport

import com.mohammad.sport.domain.Barcode
import com.mohammad.sport.domain.RateLimiter
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class OffBarcodeTest {
    @Test fun validEan13Checksum() { assertTrue(Barcode.normalize("4006381333931") != null) }
    @Test fun invalidChecksumRejected() { assertFalse(Barcode.normalize("4006381333932") != null) }
    @Test fun rateLimiterBlocksAfterLimit() {
        var now = 0L
        val limiter = RateLimiter(2) { now }
        assertTrue(limiter.tryAcquire()); assertTrue(limiter.tryAcquire()); assertFalse(limiter.tryAcquire())
        now = 61_000L; assertTrue(limiter.tryAcquire())
    }
}
