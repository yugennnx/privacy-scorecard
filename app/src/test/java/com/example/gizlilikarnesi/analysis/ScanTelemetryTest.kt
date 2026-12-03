package com.example.gizlilikarnesi.analysis

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class ScanTelemetryTest {

    @Test
    fun `empty telemetry has zero queries and null attribution percent`() {
        val telemetry = ScanTelemetry()
        assertEquals(0, telemetry.totalQueries)
        assertNull(telemetry.attributionPercent)
    }

    @Test
    fun `calculates total queries and attribution percentage`() {
        val telemetry = ScanTelemetry(
            attributedQueries = 99,
            unattributedQueries = 1,
            dnsAnswered = 80,
            servedLocally = 15,
            blockedQueries = 5,
            averageLatencyMs = 14L
        )
        assertEquals(100, telemetry.totalQueries)
        assertEquals(99, telemetry.attributionPercent)
    }

    @Test
    fun `record conversion preserves explicit servedLocally and latency`() {
        val record = ScanRecord(
            id = "20261203-235000",
            startedAtMillis = 1000L,
            endedAtMillis = 61000L,
            observed = mapOf("com.example.game" to setOf("ads.moloco.com")),
            attributedQueries = 120,
            unattributedQueries = 0,
            dnsAnswered = 90,
            dnsFailed = 0,
            blockedQueries = 12,
            servedLocally = 18,
            averageLatencyMs = 16L
        )
        val telemetry = record.toTelemetry()
        assertEquals(120, telemetry.totalQueries)
        assertEquals(100, telemetry.attributionPercent)
        assertEquals(18, telemetry.servedLocally)
        assertEquals(12, telemetry.blockedQueries)
        assertEquals(16L, telemetry.averageLatencyMs)
    }

    @Test
    fun `legacy record without servedLocally infers local responses safely`() {
        val legacy = ScanRecord(
            id = "20261203-160057",
            startedAtMillis = 1000L,
            endedAtMillis = 61000L,
            observed = mapOf("com.spotify.music" to setOf("graph.facebook.com")),
            attributedQueries = 165,
            unattributedQueries = 0,
            dnsAnswered = 156,
            dnsFailed = 0,
            blockedQueries = 0
        )
        val telemetry = legacy.toTelemetry()
        assertEquals(9, telemetry.servedLocally)
        assertEquals(100, telemetry.attributionPercent)
    }
}
