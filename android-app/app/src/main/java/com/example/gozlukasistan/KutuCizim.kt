package com.example.gozlukasistan

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.util.AttributeSet
import android.view.View

class KutuCizim(context: Context, attrs: AttributeSet?) : View(context, attrs) {

    private var nesneler: List<Nesne> = emptyList()
    private var resimGenislik = 1
    private var resimYukseklik = 1

    private val cizgi = Paint().apply {
        color = Color.GREEN
        style = Paint.Style.STROKE
        strokeWidth = 6f
    }

    private val yazi = Paint().apply {
        color = Color.GREEN
        style = Paint.Style.FILL
        textSize = 42f
    }

    fun guncelle(yeniNesneler: List<Nesne>, genislik: Int, yukseklik: Int) {
        nesneler = yeniNesneler
        resimGenislik = genislik
        resimYukseklik = yukseklik
        invalidate()
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)

        // Kamera görüntüsü ekranı doldurmak için büyütülüp ortadan kırpılıyor.
        // Kutuları aynı büyütme ve kaydırmayla çiziyoruz.
        val olcek = maxOf(width.toFloat() / resimGenislik, height.toFloat() / resimYukseklik)
        val kaymaX = (width - resimGenislik * olcek) / 2f
        val kaymaY = (height - resimYukseklik * olcek) / 2f

        for (n in nesneler) {
            val sol = n.sol * resimGenislik * olcek + kaymaX
            val ust = n.ust * resimYukseklik * olcek + kaymaY
            val sag = n.sag * resimGenislik * olcek + kaymaX
            val alt = n.alt * resimYukseklik * olcek + kaymaY

            canvas.drawRect(sol, ust, sag, alt, cizgi)
            canvas.drawText("${n.isim} %${(n.guven * 100).toInt()}", sol, ust - 10f, yazi)
        }
    }
}