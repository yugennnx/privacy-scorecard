package com.example.gizlilikarnesi.analysis

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class SensitivePermissionsTest {

    private fun sampleReport(companies: Map<String, TrackerCategory>): AppReport = AppReport(
        packageName = "com.example.weather",
        grade = if (companies.isEmpty()) 'A' else 'F',
        score = companies.values.sumOf { it.weight },
        companies = companies,
        trackerOwners = emptyMap(),
        allDomains = emptySet()
    )

    @Test
    fun `deduplicates fine and coarse location and highlights ad companies`() {
        val report = sampleReport(
            mapOf(
                "Google" to TrackerCategory.ADVERTISING,
                "AppLovin" to TrackerCategory.ADVERTISING,
                "Adjust" to TrackerCategory.ANALYTICS
            )
        )
        val granted = setOf(
            "android.permission.ACCESS_FINE_LOCATION",
            "android.permission.ACCESS_COARSE_LOCATION",
            "android.permission.RECORD_AUDIO"
        )
        val requested = granted + "android.permission.CAMERA"

        val summary = SensitivePermissions.analyze(granted, requested, report)

        assertEquals(
            listOf(SensitivePermissionGroup.LOCATION, SensitivePermissionGroup.MICROPHONE),
            summary.granted.map { it.group }
        )
        assertEquals(listOf(SensitivePermissionGroup.CAMERA), summary.ungrantedGroups)
        assertTrue(summary.headline.contains("Konum, Mikrofon"))
        assertTrue(summary.headline.contains("2 reklam şirketine"))
        assertTrue(summary.headline.contains("toplam 3 takip şirketi"))
    }

    @Test
    fun `marks background location badge when granted`() {
        val report = sampleReport(emptyMap())
        val granted = setOf(
            "android.permission.ACCESS_FINE_LOCATION",
            "android.permission.ACCESS_BACKGROUND_LOCATION"
        )
        val summary = SensitivePermissions.analyze(granted, granted, report)

        assertEquals(1, summary.granted.size)
        assertEquals("ARKA PLAN DAHİL", summary.granted.first().badge)
    }

    @Test
    fun `handles apps with no granted sensitive permissions`() {
        val report = sampleReport(mapOf("Unity" to TrackerCategory.ADVERTISING))
        val requested = setOf("android.permission.INTERNET", "android.permission.CAMERA")

        val summary = SensitivePermissions.analyze(emptySet(), requested, report)

        assertTrue(summary.granted.isEmpty())
        assertEquals(listOf(SensitivePermissionGroup.CAMERA), summary.ungrantedGroups)
        assertTrue(summary.headline.contains("hassas bir izin verilmemiş"))
        // Izin yok ama reklam sirketi var: bu da manşette söylenir
        assertTrue(summary.headline.contains("yine de bu taramada 1 reklam şirketine"))
    }

    @Test
    fun `headline uses singular and plural suffix correctly`() {
        val report = sampleReport(mapOf("AppLovin" to TrackerCategory.ADVERTISING))
        val one = SensitivePermissions.analyze(setOf("android.permission.CAMERA"), emptySet(), report)
        assertTrue(one.headline.contains("hem Kamera iznine sahip"))

        val two = SensitivePermissions.analyze(
            setOf("android.permission.CAMERA", "android.permission.RECORD_AUDIO"), emptySet(), report
        )
        assertTrue(two.headline.contains("hem Mikrofon, Kamera izinlerine sahip"))
    }

    @Test
    fun `more than three permissions are summarised without nested parentheses`() {
        val granted = setOf(
            "android.permission.RECORD_AUDIO",
            "android.permission.CAMERA",
            "android.permission.READ_CONTACTS",
            "android.permission.READ_PHONE_STATE",
            "android.permission.READ_MEDIA_IMAGES"
        )
        // Instagram'daki gercek durum: 5 izin, ucuncu taraf takip yok
        val noTrackers = SensitivePermissions.analyze(granted, granted, sampleReport(emptyMap()))
        assertEquals(
            "Bu uygulamaya 5 hassas izin verilmiş: Mikrofon, Kamera, Rehber ve Hesaplar (+2); " +
                "bu taramada takip şirketi görülmedi.",
            noTrackers.headline
        )

        val withAds = SensitivePermissions.analyze(granted, granted, sampleReport(mapOf("Unity" to TrackerCategory.ADVERTISING)))
        assertTrue(withAds.headline.contains("Mikrofon, Kamera, Rehber ve Hesaplar dahil 5 hassas izne sahip"))
    }
}
