package com.example.gozlukasistan
import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import org.tensorflow.lite.Interpreter
import java.io.FileInputStream
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.nio.channels.FileChannel

data class Nesne(
    val isim: String,
    val guven: Float,
    val sol: Float,
    val ust: Float,
    val sag: Float,
    val alt: Float
)

class YoloTanimaci(context: Context) {

    private val boyut = 320
    private val sinifSayisi = 15
    private val kutuSayisi = 2100
    private val guvenEsigi = 0.35f
    private val cakismaEsigi = 0.5f

    private val yorumlayici: Interpreter

    var onIslemMs = 0L
    var modelMs = 0L
    var sonIslemMs = 0L

    private val girisTamponu: ByteBuffer =
        ByteBuffer.allocateDirect(1 * 3 * boyut * boyut * 4).order(ByteOrder.nativeOrder())
    private val pikseller = IntArray(boyut * boyut)
    private val girisDizisi = FloatArray(3 * boyut * boyut)

    private val tampon: Bitmap = Bitmap.createBitmap(boyut, boyut, Bitmap.Config.ARGB_8888)
    private val tuval = Canvas(tampon)
    private val hedef = RectF()
    private val boya = Paint(Paint.FILTER_BITMAP_FLAG)

    private val cikis = Array(1) { Array(4 + sinifSayisi) { FloatArray(kutuSayisi) } }

    private val isimler = listOf(
        "asansor", "bank", "cicek", "cop", "dolap", "insan", "kapi", "masa",
        "merdiven", "pano", "pencere", "petek", "sebil", "sira", "yangin_sondurucu"
    )

    init {
        val dosya = context.assets.openFd("okul_model_v4.tflite")
        val kanal = FileInputStream(dosya.fileDescriptor).channel
        val model = kanal.map(
            FileChannel.MapMode.READ_ONLY,
            dosya.startOffset,
            dosya.declaredLength
        )
        val ayarlar = Interpreter.Options()
        ayarlar.setNumThreads(4)
        yorumlayici = Interpreter(model, ayarlar)
    }

    fun tani(resim: Bitmap): List<Nesne> {
        val t0 = System.currentTimeMillis()

        // 1) Letterbox: oranı koru, kenarları gri doldur
        val olcek = minOf(boyut.toFloat() / resim.width, boyut.toFloat() / resim.height)
        val yeniGenislik = resim.width * olcek
        val yeniYukseklik = resim.height * olcek
        val bosX = (boyut - yeniGenislik) / 2f
        val bosY = (boyut - yeniYukseklik) / 2f

        tuval.drawColor(Color.rgb(114, 114, 114))
        hedef.set(bosX, bosY, bosX + yeniGenislik, bosY + yeniYukseklik)
        tuval.drawBitmap(resim, null, hedef, boya)
        tampon.getPixels(pikseller, 0, boyut, 0, 0, boyut, boyut)

        // 2) Modelin istediği düzene diz
        val alan = boyut * boyut
        for (i in 0 until alan) {
            val p = pikseller[i]
            girisDizisi[i] = ((p shr 16) and 0xFF) / 255f
            girisDizisi[alan + i] = ((p shr 8) and 0xFF) / 255f
            girisDizisi[2 * alan + i] = (p and 0xFF) / 255f
        }
        girisTamponu.rewind()
        girisTamponu.asFloatBuffer().put(girisDizisi)
        girisTamponu.rewind()

        // 3) Modeli çalıştır
        val t1 = System.currentTimeMillis()
        yorumlayici.run(girisTamponu, cikis)
        val t2 = System.currentTimeMillis()

        // 4) Koordinatlar 0-1 arası mı yoksa piksel mi?
        var enBuyukGenislik = 0f
        for (i in 0 until kutuSayisi) {
            if (cikis[0][2][i] > enBuyukGenislik) enBuyukGenislik = cikis[0][2][i]
        }
        val carpan = if (enBuyukGenislik > 2f) 1f else boyut.toFloat()

        // 5) Adaylardan emin olanları seç
        val adaylar = mutableListOf<Nesne>()
        for (i in 0 until kutuSayisi) {
            var enIyiSinif = 0
            var enIyiPuan = 0f
            for (c in 0 until sinifSayisi) {
                val puan = cikis[0][4 + c][i]
                if (puan > enIyiPuan) {
                    enIyiPuan = puan
                    enIyiSinif = c
                }
            }
            if (enIyiPuan < guvenEsigi) continue

            val cx = cikis[0][0][i] * carpan
            val cy = cikis[0][1][i] * carpan
            val w = cikis[0][2][i] * carpan
            val h = cikis[0][3][i] * carpan

            // 320x320 alanındaki piksel konumunu, orijinal resmin yüzdesine çevir
            adaylar.add(
                Nesne(
                    isim = isimler[enIyiSinif],
                    guven = enIyiPuan,
                    sol = ((cx - w / 2 - bosX) / yeniGenislik).coerceIn(0f, 1f),
                    ust = ((cy - h / 2 - bosY) / yeniYukseklik).coerceIn(0f, 1f),
                    sag = ((cx + w / 2 - bosX) / yeniGenislik).coerceIn(0f, 1f),
                    alt = ((cy + h / 2 - bosY) / yeniYukseklik).coerceIn(0f, 1f)
                )
            )
        }

        val sonuc = cakismalariTemizle(adaylar)
        val t3 = System.currentTimeMillis()
        onIslemMs = t1 - t0
        modelMs = t2 - t1
        sonIslemMs = t3 - t2
        return sonuc
    }

    private fun cakismalariTemizle(adaylar: List<Nesne>): List<Nesne> {
        val sirali = adaylar.sortedByDescending { it.guven }
        val secilen = mutableListOf<Nesne>()
        for (aday in sirali) {
            var cakisiyor = false
            for (s in secilen) {
                if (s.isim == aday.isim && kesisimOrani(s, aday) > cakismaEsigi) {
                    cakisiyor = true
                    break
                }
            }
            if (!cakisiyor) secilen.add(aday)
            if (secilen.size >= 5) break
        }
        return secilen
    }

    private fun kesisimOrani(a: Nesne, b: Nesne): Float {
        val ortakGenislik = maxOf(0f, minOf(a.sag, b.sag) - maxOf(a.sol, b.sol))
        val ortakYukseklik = maxOf(0f, minOf(a.alt, b.alt) - maxOf(a.ust, b.ust))
        val kesisim = ortakGenislik * ortakYukseklik
        val alanA = (a.sag - a.sol) * (a.alt - a.ust)
        val alanB = (b.sag - b.sol) * (b.alt - b.ust)
        val birlesim = alanA + alanB - kesisim
        return if (birlesim <= 0f) 0f else kesisim / birlesim
    }

    fun kapat() {
        yorumlayici.close()
    }
}