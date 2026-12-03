package com.example.gizlilikarnesi.analysis

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class EncryptedDnsTest {

    @Test
    fun bilinenSifreliDnsSaglayicilariHerUygulamadaBulunur() {
        // Genis testte Hepsiburada'nin gercek adreslerinden bir kesit
        val hepsiburada = listOf("mobileapi.hepsiburada.com", "cloudflare-dns.com", "securepubads.g.doubleclick.net")
        assertEquals(mapOf("cloudflare-dns.com" to "Cloudflare"), EncryptedDns.detect(hepsiburada))

        // Baska bir uygulama, baska saglayicilar: alt adresler de yakalanir
        val baska = listOf("dns.google", "mozilla.cloudflare-dns.com", "dns10.quad9.net", "api.oyun.com")
        val sonuc = EncryptedDns.detect(baska)
        assertEquals("Google Public DNS", sonuc["dns.google"])
        assertEquals("Cloudflare", sonuc["mozilla.cloudflare-dns.com"])
        assertEquals("Quad9", sonuc["dns10.quad9.net"])
        assertEquals(3, sonuc.size)
    }

    @Test
    fun siradanAdreslerSifreliDnsSayilmaz() {
        assertTrue(EncryptedDns.detect(listOf("www.google.com", "cloudflare.com", "cdn.cloudflare.net", "nodns.google.com.tr")).isEmpty())
        // Benzer ama farkli ad: etiket sinirinda arandigi icin eslesmez
        assertNull(EncryptedDns.providerOf("fakecloudflare-dns.com"))
        assertNull(EncryptedDns.providerOf("dns.google.evil.com"))
    }
}
