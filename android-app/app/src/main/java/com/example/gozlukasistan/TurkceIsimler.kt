package com.example.gozlukasistan
object TurkceIsimler {

    private val tablo = mapOf(
        "asansor" to "asansör",
        "bank" to "sandalye",
        "cicek" to "çiçek",
        "cop" to "çöp kutusu",
        "dolap" to "dolap",
        "insan" to "insan",
        "kapi" to "kapı",
        "masa" to "masa",
        "merdiven" to "merdiven",
        "pano" to "pano",
        "pencere" to "pencere",
        "petek" to "petek",
        "sebil" to "sebil",
        "sira" to "sıra",
        "yangin_sondurucu" to "yangın söndürücü"
    )

    fun cevir(isim: String): String {
        return tablo[isim] ?: isim
    }
}