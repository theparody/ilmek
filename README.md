# İlmek

Kumaşın iki yüzü arasında koşan bir yumak. Kotlin ile yazılmış yerel Android oyunu: WebView yok, oyun motoru yok, harici kitaplık yok.

Resim, ses, yazı tipi ya da model dosyası bulunmaz. Gördüğün her şekil, desen, harf ve duyduğun her nota telefonda kodla hesaplanır. Uygulamanın internet izni yoktur.

## Kurulum

[Releases](../../releases) bölümünden son `Ilmek-*.apk` dosyasını indirip aç. Android 8.0 ve üstü, OpenGL ES 3 gerekir.

## Nasıl oynanır

| Hareket | Ne yapar |
| --- | --- |
| Sola, sağa kaydır | Şerit değiştirir |
| Yukarı kaydır | Zıplar |
| Aşağı kaydır | Kumaşın öbür yüzüne dalar |
| Havadayken aşağı | Hızla iner ve dalar |

Makaradaki ip canındır, sürekli azalır; küçük yumaklarla tamamlanır. Yoldaki tebeşir çizimleri, öbür yüzde seni bekleyen engellerdir.

Bosslar: Dikiş makinesi, Dev makas, Güve kraliçesi, Kızgın ütü ve Dev kedi. Yolda bossa göre değişen şeyler çıkar (makineye iğne, kediye su balonu, makasa taş, kraliçeye naftalin, ütüye buz); topladığın bossa fırlar, canı bitince devrilir.

Alt dünyada boncuklar üç kat değerlidir; ay batınca yukarı çıkarsın.

## Kaynak haritası

`app/src/main/java/com/febihub/ilmek/`

| Dosya | İçerik |
| --- | --- |
| `Oyun.kt` | Kurallar, diyarlar, yol üretici, kayıt |
| `Sahne.kt` | O karede çizilecek nesneler ve kamera |
| `Model.kt` | Bütün 3B modeller |
| `Golge.kt` | Gölgelendiriciler: dokumalar, gök, ışık |
| `Motor.kt` | OpenGL ES 3 çizim motoru |
| `Ses.kt` | Çalgılar, ezgiler, efektler, karıştırıcı |
| `Yazi.kt` | Çizgiden harfler |
| `Arayuz.kt` | Menü, gösterge, panolar |
| `AnaEkran.kt` | Android'e dokunan tek dosya |

## Derleme

Actions kullanmadan: depoda Code > Codespaces > Create codespace on main, sonra terminalde `./apk.sh yayinla`. Yalnız APK dosyası için `./apk.sh`.

```
./gradlew :app:assembleRelease
```

`main` dalına her gönderimde GitHub Actions APK'yı derler, Android 8 ve Android 14 emülatörlerinde dokunarak oynar. Denemeler geçerse ve `versionName` daha önce yayımlanmamışsa APK kendiliğinden Releases bölümüne eklenir. Yeni sürüm için `app/build.gradle.kts` içindeki `versionCode` ve `versionName` değerlerini artır, `SURUM.md` dosyasını güncelle.

`imza/` klasöründeki anahtar herkese açıktır; imza yalnız güncellemelerin üst üste kurulabilmesi içindir, kaynağı kanıtlamaz. APK'yı yalnız bu deponun Releases bölümünden indir. Play Store'a çıkarken ayrı ve depoya konmayan bir anahtar kullan.
