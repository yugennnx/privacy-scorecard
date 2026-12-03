package com.example.gizlilikarnesi.analysis

/**
 * Android'de kullanicinin gizliligi acisindan kritik ("tehlikeli / calisma
 * zamani") izin gruplari ve statik + dinamik eslestirme ozeti.
 *
 * Neden onemli? Android'de bir uygulamanin icine gomulu ucuncu taraf reklam ve
 * analitik SDK'lari, ana uygulamayla AYNI surecte (ayni UID altinda) calisir;
 * dolayisiyla kullanicinin uygulamaya verdigi her izni teknik olarak paylasirlar.
 *
 * Saf Kotlin tutuldu ki PackageManager olmadan birim testleriyle dogrulanabilsin.
 */
enum class SensitivePermissionGroup(
    val title: String,
    val riskNote: String
) {
    LOCATION(
        "Konum",
        "Uygulama içindeki reklam ve analitik SDK'ları da cihaz konumuna erişebilir."
    ),
    MICROPHONE(
        "Mikrofon",
        "Ses kaydı ve ortam sesi erişimi sağlar."
    ),
    CAMERA(
        "Kamera",
        "Fotoğraf, video ve kamera akışına erişim sağlar."
    ),
    CONTACTS(
        "Rehber ve Hesaplar",
        "Kişi listesi ve hesap bilgileri sosyal eşleştirmede kullanılabilir."
    ),
    PHONE_SMS(
        "Telefon ve SMS",
        "Hat, arama durumu, telefon numarası veya mesaj erişimi sağlar."
    ),
    MEDIA_STORAGE(
        "Fotoğraf ve Medya",
        "Galerideki medya dosyalarına (ve varsa EXIF verilerine) erişim sağlar."
    ),
    NEARBY_DEVICES(
        "Yakındaki Cihazlar",
        "Bluetooth / Wi-Fi taramasıyla yakın çevre ve mağaza içi konum çıkarımı yapılabilir."
    ),
    CALENDAR_SENSORS(
        "Takvim ve Sensörler",
        "Fiziksel aktivite, vücut sensörleri veya takvim kayıtlarına erişim sağlar."
    );
}

data class GrantedPermissionItem(
    val group: SensitivePermissionGroup,
    /** Gruba ozel ek ayrinti (or. "Arka planda konum dahil"). */
    val badge: String? = null
)

data class SensitivePermissionsSummary(
    val granted: List<GrantedPermissionItem>,
    val ungrantedGroups: List<SensitivePermissionGroup>,
    val headline: String
)

object SensitivePermissions {

    private const val BACKGROUND_LOCATION = "android.permission.ACCESS_BACKGROUND_LOCATION"

    private val permissionToGroup: Map<String, SensitivePermissionGroup> = mapOf(
        // Konum
        "android.permission.ACCESS_FINE_LOCATION" to SensitivePermissionGroup.LOCATION,
        "android.permission.ACCESS_COARSE_LOCATION" to SensitivePermissionGroup.LOCATION,
        BACKGROUND_LOCATION to SensitivePermissionGroup.LOCATION,
        // Mikrofon
        "android.permission.RECORD_AUDIO" to SensitivePermissionGroup.MICROPHONE,
        // Kamera
        "android.permission.CAMERA" to SensitivePermissionGroup.CAMERA,
        // Rehber & Hesaplar
        "android.permission.READ_CONTACTS" to SensitivePermissionGroup.CONTACTS,
        "android.permission.WRITE_CONTACTS" to SensitivePermissionGroup.CONTACTS,
        "android.permission.GET_ACCOUNTS" to SensitivePermissionGroup.CONTACTS,
        // Telefon & SMS
        "android.permission.READ_PHONE_STATE" to SensitivePermissionGroup.PHONE_SMS,
        "android.permission.READ_PHONE_NUMBERS" to SensitivePermissionGroup.PHONE_SMS,
        "android.permission.CALL_PHONE" to SensitivePermissionGroup.PHONE_SMS,
        "android.permission.READ_CALL_LOG" to SensitivePermissionGroup.PHONE_SMS,
        "android.permission.READ_SMS" to SensitivePermissionGroup.PHONE_SMS,
        "android.permission.SEND_SMS" to SensitivePermissionGroup.PHONE_SMS,
        "android.permission.RECEIVE_SMS" to SensitivePermissionGroup.PHONE_SMS,
        // Fotograf, medya ve depolama
        "android.permission.READ_MEDIA_IMAGES" to SensitivePermissionGroup.MEDIA_STORAGE,
        "android.permission.READ_MEDIA_VIDEO" to SensitivePermissionGroup.MEDIA_STORAGE,
        "android.permission.READ_MEDIA_AUDIO" to SensitivePermissionGroup.MEDIA_STORAGE,
        "android.permission.ACCESS_MEDIA_LOCATION" to SensitivePermissionGroup.MEDIA_STORAGE,
        "android.permission.READ_EXTERNAL_STORAGE" to SensitivePermissionGroup.MEDIA_STORAGE,
        "android.permission.WRITE_EXTERNAL_STORAGE" to SensitivePermissionGroup.MEDIA_STORAGE,
        // Yakindaki cihazlar (Bluetooth / Wi-Fi konum cikarimi)
        "android.permission.BLUETOOTH_SCAN" to SensitivePermissionGroup.NEARBY_DEVICES,
        "android.permission.BLUETOOTH_CONNECT" to SensitivePermissionGroup.NEARBY_DEVICES,
        "android.permission.NEARBY_WIFI_DEVICES" to SensitivePermissionGroup.NEARBY_DEVICES,
        // Takvim & fiziksel sensorler
        "android.permission.ACTIVITY_RECOGNITION" to SensitivePermissionGroup.CALENDAR_SENSORS,
        "android.permission.BODY_SENSORS" to SensitivePermissionGroup.CALENDAR_SENSORS,
        "android.permission.READ_CALENDAR" to SensitivePermissionGroup.CALENDAR_SENSORS,
        "android.permission.WRITE_CALENDAR" to SensitivePermissionGroup.CALENDAR_SENSORS
    )

    /**
     * Uygulamanin manifest'inde istedigi ve kullanicinin fiilen verdigi izinleri
     * taramadaki dinamik ag bulgulariyla (`AppReport`) birlestirir.
     */
    fun analyze(
        grantedPermissions: Set<String>,
        requestedPermissions: Set<String>,
        report: AppReport
    ): SensitivePermissionsSummary {
        val grantedGroups = grantedPermissions
            .mapNotNull { permissionToGroup[it] }
            .toSet()

        val hasBackgroundLocation = BACKGROUND_LOCATION in grantedPermissions

        val grantedItems = SensitivePermissionGroup.entries
            .filter { it in grantedGroups }
            .map { group ->
                val badge = if (group == SensitivePermissionGroup.LOCATION && hasBackgroundLocation) {
                    "ARKA PLAN DAHİL"
                } else {
                    null
                }
                GrantedPermissionItem(group = group, badge = badge)
            }

        val ungrantedGroups = SensitivePermissionGroup.entries.filter { group ->
            group !in grantedGroups && requestedPermissions.any { permissionToGroup[it] == group }
        }

        val adCompanies = report.companies.values.count {
            it == TrackerCategory.ADVERTISING || it == TrackerCategory.FINGERPRINTING
        }
        val trackerCompanies = report.companies.size

        val headline = buildHeadline(
            grantedItems = grantedItems,
            adCompanies = adCompanies,
            trackerCompanies = trackerCompanies
        )

        return SensitivePermissionsSummary(
            granted = grantedItems,
            ungrantedGroups = ungrantedGroups,
            headline = headline
        )
    }

    private fun buildHeadline(
        grantedItems: List<GrantedPermissionItem>,
        adCompanies: Int,
        trackerCompanies: Int
    ): String {
        if (grantedItems.isEmpty()) {
            // Izin olmamasi "veri gitmiyor" demek degil: cihaz bilgisi ve reklam kimligi izin istemez
            return when {
                adCompanies > 0 ->
                    "Bu uygulamaya hassas bir izin verilmemiş; yine de bu taramada $adCompanies reklam şirketine " +
                        "(toplam $trackerCompanies takip şirketi) bağlandı. Cihaz bilgisi ve reklam kimliği izin gerektirmez."
                trackerCompanies > 0 ->
                    "Bu uygulamaya hassas bir izin verilmemiş; yine de bu taramada $trackerCompanies takip şirketine bağlandı."
                else ->
                    "Bu uygulamaya şu an konum, kamera, mikrofon veya rehber gibi hassas bir izin verilmemiş."
            }
        }
        val phrase = permissionPhrase(grantedItems)

        return when {
            adCompanies > 0 ->
                "Bu uygulama hem $phrase sahip hem de bu taramada $adCompanies reklam şirketine " +
                    "(toplam $trackerCompanies takip şirketi) bağlandı."
            trackerCompanies > 0 ->
                "Bu uygulama hem $phrase sahip hem de bu taramada $trackerCompanies takip şirketine bağlandı."
            else ->
                "Bu uygulamaya ${grantedItems.size} hassas izin verilmiş: ${permissionList(grantedItems)}; " +
                    "bu taramada takip şirketi görülmedi."
        }
    }

    /**
     * "sahip" fiilinden onceki ifade:
     *  1 izin   -> "Konum iznine"
     *  2-3 izin -> "Konum, Mikrofon izinlerine"
     *  4+ izin  -> "Konum, Mikrofon, Kamera dahil 5 hassas izne"
     */
    internal fun permissionPhrase(items: List<GrantedPermissionItem>): String {
        val shown = items.take(3).joinToString(", ") { it.group.title }
        return when {
            items.size == 1 -> "$shown iznine"
            items.size <= 3 -> "$shown izinlerine"
            else -> "$shown dahil ${items.size} hassas izne"
        }
    }

    /** Liste icin: en fazla 3 ad, fazlasi "(+2)" (ic ice parantez olmadan). */
    internal fun permissionList(items: List<GrantedPermissionItem>): String {
        val shown = items.take(3).joinToString(", ") { it.group.title }
        val rest = items.size - 3
        return if (rest > 0) "$shown (+$rest)" else shown
    }
}
