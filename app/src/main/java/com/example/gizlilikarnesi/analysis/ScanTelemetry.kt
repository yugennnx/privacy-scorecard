package com.example.gizlilikarnesi.analysis

/**
 * DNS yakalama ve yonlendirme katmaninin canli telemetri verisi.
 *
 * Tarama sirasinda her sorguda ve her upstream yanitinda [ScanResults] uzerinden
 * ekrana yayinlanir; tarama bittiginde ise [ScanRecord] icinden uretilir.
 */
data class ScanTelemetry(
    val attributedQueries: Int = 0,
    val unattributedQueries: Int = 0,
    val dnsAnswered: Int = 0,
    val dnsFailed: Int = 0,
    val servedLocally: Int = 0,
    val blockedQueries: Int = 0,
    val averageLatencyMs: Long = 0L,
    val lastDomain: String? = null,
    val lastBlocked: Boolean = false
) {
    val totalQueries: Int get() = attributedQueries + unattributedQueries

    /** Sorgularin yuzde kacinin bir uygulamaya basariyla atandigi (sorgu yoksa null). */
    val attributionPercent: Int?
        get() = if (totalQueries > 0) (attributedQueries * 100) / totalQueries else null
}

/**
 * Kaydedilmis bir taramadan telemetri ozetini uretir.
 * Eski kayitlarda `servedLocally` alani yoksa toplam sorgu ile upstream/engel
 * farkindan guvenli sekilde turetilir.
 */
fun ScanRecord.toTelemetry(): ScanTelemetry {
    val total = attributedQueries + unattributedQueries
    val inferredLocal = if (servedLocally > 0) {
        servedLocally
    } else {
        (total - dnsAnswered - dnsFailed - blockedQueries).coerceAtLeast(0)
    }
    return ScanTelemetry(
        attributedQueries = attributedQueries,
        unattributedQueries = unattributedQueries,
        dnsAnswered = dnsAnswered,
        dnsFailed = dnsFailed,
        servedLocally = inferredLocal,
        blockedQueries = blockedQueries,
        averageLatencyMs = averageLatencyMs
    )
}
