package com.example.gozlukasistan
import android.Manifest
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.Matrix
import android.os.Bundle
import android.widget.TextView
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.camera.core.CameraSelector
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.ImageProxy
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.core.content.ContextCompat
import java.util.concurrent.ExecutorService
import java.util.concurrent.Executors
import android.speech.tts.TextToSpeech
import java.util.Locale
import android.view.WindowManager
class MainActivity : AppCompatActivity() {

    private lateinit var previewView: PreviewView
    private lateinit var sonucYazi: TextView
    private lateinit var kutuCizim: KutuCizim
    private lateinit var analizIsParcacigi: ExecutorService
    private var yolo: YoloTanimaci? = null
    private var konusma: TextToSpeech? = null
    private var konusmaHazir = false
    private var sonSoylenen = ""
    private var sonSoylenenZaman = 0L
    private var oncekiAday = ""
    private var ardisikSayac = 0
    private val izinIstegi = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { verildi ->
        if (verildi) {
            kameraBaslat()
        } else {
            Toast.makeText(this, "Kamera izni gerekli", Toast.LENGTH_LONG).show()
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)

        previewView = findViewById(R.id.onizleme)
        sonucYazi = findViewById(R.id.sonucYazi)
        kutuCizim = findViewById(R.id.kutuCizim)
        konusma = TextToSpeech(this) { durum ->
            if (durum == TextToSpeech.SUCCESS) {
                val sonuc = konusma?.setLanguage(Locale("tr", "TR"))
                if (sonuc == TextToSpeech.LANG_MISSING_DATA ||
                    sonuc == TextToSpeech.LANG_NOT_SUPPORTED
                ) {
                    Toast.makeText(this, "Türkçe ses yüklü değil", Toast.LENGTH_LONG).show()
                } else {
                    konusmaHazir = true
                    konusma?.speak(
                        "Merhaba, sesli uyarı sistemi hazır",
                        TextToSpeech.QUEUE_FLUSH,
                        null,
                        "hosgeldin"
                    )
                }
            } else {
                Toast.makeText(this, "Konuşma motoru başlatılamadı", Toast.LENGTH_LONG).show()
            }
        }

        analizIsParcacigi = Executors.newSingleThreadExecutor()

        try {
            yolo = YoloTanimaci(this)
        } catch (e: Exception) {
            Toast.makeText(this, "Model yüklenemedi: ${e.message}", Toast.LENGTH_LONG).show()
        }

        val izinVar = ContextCompat.checkSelfPermission(
            this, Manifest.permission.CAMERA
        ) == PackageManager.PERMISSION_GRANTED

        if (izinVar) {
            kameraBaslat()
        } else {
            izinIstegi.launch(Manifest.permission.CAMERA)
        }
    }

    private fun kameraBaslat() {
        val saglayiciGelecek = ProcessCameraProvider.getInstance(this)

        saglayiciGelecek.addListener({
            val saglayici = saglayiciGelecek.get()

            val onizleme = Preview.Builder().build()
            onizleme.setSurfaceProvider(previewView.surfaceProvider)

            val analiz = ImageAnalysis.Builder()
                .setOutputImageFormat(ImageAnalysis.OUTPUT_IMAGE_FORMAT_RGBA_8888)
                .setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST)
                .build()
            analiz.setAnalyzer(analizIsParcacigi) { kare -> kareyiIsle(kare) }

            saglayici.unbindAll()
            saglayici.bindToLifecycle(
                this,
                CameraSelector.DEFAULT_BACK_CAMERA,
                onizleme,
                analiz
            )
        }, ContextCompat.getMainExecutor(this))
    }

    private fun kareyiIsle(kare: ImageProxy) {
        try {
            val baslangic = System.currentTimeMillis()

            val ham = kare.toBitmap()
            val matris = Matrix()
            matris.postRotate(kare.imageInfo.rotationDegrees.toFloat())
            val resim = Bitmap.createBitmap(ham, 0, 0, ham.width, ham.height, matris, true)
            val hazirlamaMs = System.currentTimeMillis() - baslangic

            val nesneler = yolo?.tani(resim) ?: emptyList()
            sesliUyar(nesneler)
            val satirlar = nesneler.map { n ->
                "${n.isim} %${(n.guven * 100).toInt()} | ${KonumAnalizi.yon(n)} | ${"%.1f".format(KonumAnalizi.mesafe(n))} m"
            }

            val sure = System.currentTimeMillis() - baslangic
            val metin = if (satirlar.isEmpty()) {
                "Nesne yok  (${sure} ms)"
            } else {
                satirlar.joinToString("\n") + "\n(${sure} ms)"
            }

            val detay = "kare: ${hazirlamaMs} | ön: ${yolo?.onIslemMs} | model: ${yolo?.modelMs} | son: ${yolo?.sonIslemMs}"
            val resimG = resim.width
            val resimY = resim.height
            runOnUiThread {
                sonucYazi.text = metin + "\n" + detay
                kutuCizim.guncelle(nesneler, resimG, resimY)
            }
        } finally {
            kare.close()
        }
    }
    private fun sesliUyar(nesneler: List<Nesne>) {
        if (!konusmaHazir) return

        val nesne = KonumAnalizi.enOncelikli(nesneler)
        if (nesne == null) {
            oncekiAday = ""
            ardisikSayac = 0
            return
        }

        // Aynı nesne arka arkaya 3 karede görülmeden konuşma
        val aday = nesne.isim
        if (aday == oncekiAday) {
            ardisikSayac++
        } else {
            oncekiAday = aday
            ardisikSayac = 1
        }
        if (ardisikSayac < 3) return

        val acil = KonumAnalizi.acilMi(nesne)
        val anahtar = "${nesne.isim}-${KonumAnalizi.yon(nesne)}-${KonumAnalizi.yakinlik(nesne)}"
        val degisti = anahtar != sonSoylenen
        val gecen = System.currentTimeMillis() - sonSoylenenZaman

        val bekleme = when {
            acil && degisti -> 2500L
            acil -> 4000L
            degisti -> 3000L
            else -> 10000L
        }
        if (gecen < bekleme) return
        if (konusma?.isSpeaking == true && !acil) return

        sonSoylenen = anahtar
        sonSoylenenZaman = System.currentTimeMillis()
        konusma?.speak(KonumAnalizi.cumle(nesne), TextToSpeech.QUEUE_FLUSH, null, "uyari")
    }
    override fun onDestroy() {
        super.onDestroy()
        analizIsParcacigi.shutdown()
        yolo?.kapat()
        konusma?.stop()
        konusma?.shutdown()
    }
}