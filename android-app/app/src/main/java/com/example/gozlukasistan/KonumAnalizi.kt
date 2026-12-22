package com.example.gozlukasistan
object KonumAnalizi {

    // Kamera ayarı: kalibrasyonla düzeltilecek
    private const val ODAK = 0.8f
    private const val ADIM_METRE = 0.7f

    // Mesafe sınırları (metre)
    private const val COK_YAKIN_M = 2.0f
    private const val YAKIN_M = 3.5f
    private const val ORTA_M = 7.0f

    // Ekranı üç dikey bölgeye ayıran çizgiler
    private const val SOL_SINIR = 0.33f
    private const val SAG_SINIR = 0.67f

    // Tabloda olmayan nesneler için varsayılan gerçek boy (metre)
    private const val VARSAYILAN_BOY = 0.5f

    // Nesnelerin tipik gerçek boyları (metre)

    private val boyTablosu = mapOf(
        "bank" to 0.9f,
        "asansor" to 2.1f, "cicek" to 0.5f, "cop" to 0.6f, "dolap" to 1.8f,
        "insan" to 1.7f, "kapi" to 2.0f, "masa" to 0.75f, "merdiven" to 1.5f,
        "pano" to 1.0f, "pencere" to 1.2f, "petek" to 0.6f, "sebil" to 1.1f,
        "sira" to 0.8f, "yangin_sondurucu" to 0.5f
    )

    // Nesne türüne göre önem puanı (listede yoksa 1)
    private val onemTablosu = mapOf(
        "bank" to 3,
        "merdiven" to 5, "insan" to 4, "dolap" to 3, "kapi" to 3, "masa" to 3,
        "sira" to 3, "sebil" to 3, "asansor" to 2, "cop" to 2, "cicek" to 2,
        "yangin_sondurucu" to 2, "petek" to 2, "pano" to 1, "pencere" to 1
    )

    fun yon(n: Nesne): String {
        val merkezX = (n.sol + n.sag) / 2f
        return when {
            merkezX < SOL_SINIR -> "solunda"
            merkezX > SAG_SINIR -> "sağında"
            else -> "önünde"
        }
    }

    // Tahmini mesafe (metre): gerçek boy x odak / kutunun yüksekliği
    fun mesafe(n: Nesne): Float {
        val boy = boyTablosu[n.isim] ?: VARSAYILAN_BOY
        val yukseklik = (n.alt - n.ust).coerceAtLeast(0.02f)
        return boy * ODAK / yukseklik
    }

    fun adimSayisi(n: Nesne): Int {
        return maxOf(1, Math.round(mesafe(n) / ADIM_METRE))
    }

    // 3 = çok yakın, 2 = yakın, 1 = orta, 0 = uzak
    fun yakinlik(n: Nesne): Int {
        val m = mesafe(n)
        return when {
            m < COK_YAKIN_M -> 3
            m < YAKIN_M -> 2
            m < ORTA_M -> 1
            else -> 0
        }
    }

    fun yakinlikYazisi(seviye: Int): String {
        return when (seviye) {
            3 -> "çok yakın"
            2 -> "yakın"
            1 -> "orta mesafede"
            else -> "uzakta"
        }
    }

    // Çok yakınsa veya tam önünde ve yakınsa acil
    fun acilMi(n: Nesne): Boolean {
        val seviye = yakinlik(n)
        return seviye == 3 || (seviye >= 2 && yon(n) == "önünde")
    }

    private fun puan(n: Nesne): Int {
        val onem = onemTablosu[n.isim] ?: 1
        val ortada = if (yon(n) == "önünde") 5 else 0
        return yakinlik(n) * 10 + ortada + onem
    }

    // Söylenmeye değer en öncelikli nesneyi seç; hiçbiri değilse null
    fun enOncelikli(nesneler: List<Nesne>): Nesne? {
        return nesneler
            .filter { yakinlik(it) >= 1 }
            .maxByOrNull { puan(it) }
    }

    fun cumle(n: Nesne): String {
        val isim = TurkceIsimler.cevir(n.isim)
        val yon = yon(n)
        val mesafe = yakinlikYazisi(yakinlik(n))
        return if (acilMi(n)) {
            "Dikkat, $yon $isim var, $mesafe"
        } else {
            "${yon.replaceFirstChar { it.uppercase() }} $isim var, $mesafe"
        }
    }
}