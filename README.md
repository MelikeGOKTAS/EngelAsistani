\# Görme Engelliler İçin Sesli Engel Uyarı Sistemi (Android + YOLO11n)



Okul içinde yürüyen görme engelli bir bireyin önündeki engelleri (masa, sıra, dolap, kapı, merdiven, insan vb.)

telefon kamerasıyla tanıyıp \*\*Türkçe sesli uyarı\*\* veren, internet gerektirmeyen bir prototip.



> Bu bir \*\*prototiptir\*\*; beyaz baston veya rehberin yerine geçmez.



\## Ne yapar?



1\. Telefon kamerasından kare alır (CameraX).

2\. YOLO11n modeliyle (LiteRT, 320x320) 15 sınıfı bulur.

3\. Nesnenin \*\*yönünü\*\* (solunda / önünde / sağında) ve \*\*yaklaşık yakınlığını\*\* (çok yakın / yakın / orta mesafede) hesaplar.

4\. En öncelikli engeli seçer ve \*\*şablon tabanlı Türkçe cümle\*\* üretir (örn. "Dikkat, önünde dolap var, çok yakın").

5\. Cümleyi Android TextToSpeech (tr-TR) ile kulaklıktan okur.



Sınıflar: asansor, bank, cicek, cop, dolap, insan, kapi, masa, merdiven, pano, pencere, petek, sebil, sira, yangin\_sondurucu.



\## Depo yapısı



```

android-app/          Android Studio projesi (Kotlin), kaynak kod

&#x20; app/src/main/assets/okul\_model\_v4.tflite   eğitilmiş model (\~10 MB)

models/

&#x20; okul\_model\_v4.tflite

egitim\_colab.ipynb    Google Colab'de eğitim + test + tflite dışa aktarma

README.md

```



Önemli Kotlin dosyaları (`android-app/app/src/main/java/com/example/gozlukasistan/`):



\- `MainActivity.kt`: kamera, akış, sesli uyarı

\- `YoloTanimaci.kt`: model çalıştırma, kutu çözme, NMS

\- `KonumAnalizi.kt`: yön, mesafe, öncelik, cümle

\- `TurkceIsimler.kt`: sınıf adını Türkçeye çevirme

\- `KutuCizim.kt`: ekranda kutu çizme



\## Çalıştırma (Android)



1\. Android Studio'yu açın → \*\*Open\*\* → `android-app` klasörünü seçin, Gradle senkronizasyonunu bekleyin.

2\. `okul\_model\_v4.tflite` dosyasının `app/src/main/assets/` içinde olduğundan emin olun.

3\. Telefonda \*\*Geliştirici seçenekleri → USB hata ayıklama\*\*'yı açıp USB ile bağlayın.

4\. Yeşil \*\*Run ▶\*\* düğmesine basın; kamera iznini verin.



Bağımlılıklar `app/build.gradle.kts` içindedir: CameraX 1.3.4, MediaPipe tasks-vision 0.10.14, LiteRT 1.4.2.

`minSdk 24`. Test cihazı: General Mobile G314.



\## Eğitim (Google Colab, T4 GPU)



1\. Roboflow'dan YOLOv8 formatında indirilen veri zip'ini `/content/okul\_v4.zip` olarak Colab'e yükleyin.

2\. `egitim\_colab.ipynb` dosyasını Colab'de açıp hücreleri sırayla çalıştırın.

3\. Çıkan `best.tflite` dosyasını `okul\_model\_v4.tflite` adıyla uygulamanın `assets` klasörüne koyun.



Ayarlar: YOLO11n, imgsz=320, en fazla 150 epoch, patience=40, batch=16, seed=0.



\## Veri hakkında



Eğitim verisi okulda çekilen kendi fotoğraf/videolarımdır (397 görüntü: 278 eğitim / 80 doğrulama / 39 test) ve

Roboflow'da elle etiketlenmiştir. Görüntülerde kişiler/okul ortamı kullanıldı.



\## Sonuçlar



| Deneme | Görüntü (eğitim/doğrulama/test) | Sınıf | Doğrulama mAP50 | Test mAP50 |

|---|---|---|---|---|

| 1 | 228 / 65 / 32 | 14 | 0,916 | 0,913 |

| 2 | 228 / 65 / 32 | 15 (bank ayrı) | 0,873 | – |

| 3 | 278 / 80 / 39 | 15 | 0,872 | 0,889 |



Telefonda kare başına yaklaşık 250–270 ms.



\## Kaynaklar ve lisanslar



\- Ultralytics YOLO11 (AGPL-3.0), COCO ile önceden eğitilmiş `yolo11n.pt` başlangıç ağırlıkları.

\- Google MediaPipe (EfficientDet-Lite0, ilk deneme), LiteRT, AndroidX CameraX, Android TextToSpeech.

\- Roboflow (etiketleme), Google Colab (eğitim).



Bu depo Ultralytics AGPL-3.0 şartlarına tabi bir model içerir; ticari kullanım öncesinde lisansı inceleyin.

