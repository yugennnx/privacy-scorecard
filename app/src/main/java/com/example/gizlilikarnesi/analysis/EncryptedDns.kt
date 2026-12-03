package com.example.gizlilikarnesi.analysis

/**
 * "Bu uygulama sifreli DNS kullaniyor mu?" tespiti (her uygulama icin).
 *
 * Neden onemli? Gizlilik Karnesi uygulamalarin bagliliklarini DNS sorgularindan
 * gorur. Bir uygulama kendi icinde sifreli DNS (DNS-over-HTTPS / DNS-over-TLS)
 * kullanirsa, o yoldan sordugu adresler bize hic ugramaz; uygulamanin bazi
 * baglantilari listede eksik kalir ve notu gercekte oldugundan iyi gorunebilir.
 *
 * Nasil anliyoruz? Sifreli DNS sunucusuna baglanabilmek icin uygulamanin once
 * o sunucunun adini (or. "cloudflare-dns.com") NORMAL DNS ile sormasi gerekir.
 * Bu sorgu bize ugrar; bilinen sifreli DNS saglayicilarindan birinin adini
 * goruyorsak uygulamayi isaretleriz.
 *
 * Sinir: Uygulama sifreli DNS sunucusuna dogrudan IP ile (or. 1.1.1.1)
 * baglaniyorsa bu tespit de calismaz. Bu yuzden uyari "kullaniyor" der,
 * "kullanmiyor" demeyiz.
 */
object EncryptedDns {

    /** Bilinen DoH/DoT sunucu adlari -> saglayici. Sonek eslestirme ile aranir. */
    private val providers: Map<String, String> = mapOf(
        "cloudflare-dns.com" to "Cloudflare",
        "dns.google" to "Google Public DNS",
        "dns.google.com" to "Google Public DNS",
        "quad9.net" to "Quad9",
        "doh.opendns.com" to "OpenDNS",
        "doh.familyshield.opendns.com" to "OpenDNS",
        "dns.adguard.com" to "AdGuard DNS",
        "adguard-dns.com" to "AdGuard DNS",
        "dns.nextdns.io" to "NextDNS",
        "doh.cleanbrowsing.org" to "CleanBrowsing",
        "dns.alidns.com" to "AliDNS",
        "doh.pub" to "DNSPod",
        "dns.sb" to "DNS.SB",
        "dns.controld.com" to "Control D",
        "freedns.controld.com" to "Control D",
        "dns.mullvad.net" to "Mullvad DNS",
        "doh.xfinity.com" to "Xfinity",
        "doh.360.cn" to "360 Secure DNS",
        "dns.twnic.tw" to "TWNIC"
    )

    /** Uygulamanin sordugu adreslerden sifreli DNS'e ait olanlar -> saglayici. */
    fun detect(domains: Collection<String>): Map<String, String> =
        domains.mapNotNull { d -> providerOf(d)?.let { d to it } }
            .sortedBy { it.first }
            .toMap()

    fun providerOf(domain: String): String? {
        var candidate = domain.lowercase().trimEnd('.')
        while (true) {
            providers[candidate]?.let { return it }
            val dot = candidate.indexOf('.')
            if (dot < 0) return null
            candidate = candidate.substring(dot + 1)
        }
    }
}
