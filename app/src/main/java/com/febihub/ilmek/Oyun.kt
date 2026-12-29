package com.febihub.ilmek

import kotlin.math.*
import kotlin.random.Random

// ===== Oyun: diyarlar, kurallar, yol üretici =====

const val LW = 2.0
/** bir diyarın uzunluğu */
const val BL = 300.0

/** cetvel rampanın boyu; alt dünyada kalınabilen süre (sn) */
const val RAMPA = 4.5
const val AY = 11.0

/** ad, desen numarası, yol renkleri (ön/arka), yorgan renkleri (ön/arka), gök tepe ve ufuk, müzik, köken ses (sent) */
class Diyar(val ad: String, val desen: Int, yo: IntArray, ya: IntArray, qo: IntArray, qa: IntArray, tepe: Int, ufuk: Int, val ezgi: Int, val kok: Double, val tel: Int, val uzun: List<Tur>, val kisa: List<Tur>, val tepeler: List<String>) {
    val yol = arrayOf(Array(5) { hx(yo[it]) }, Array(5) { hx(ya[it]) })
    val tepeR = DoubleArray(24).also { for (i in 0..3) { hx(qo[i]).copyInto(it, i * 3); hx(qa[i]).copyInto(it, 12 + i * 3) } }
    /** güneş, ay, ortam ön/arka, yer ön/arka, ufuk ön/arka, tepe ön/arka */
    val gok = DoubleArray(30).also {
        val h = hx(ufuk); val t = hx(tepe)
        hx(0xfff0d2).kat(2.05).copyInto(it, 0); hx(0x8fa8ff).kat(.95).copyInto(it, 3)
        v3(t[0] * .32 + .2, t[1] * .32 + .18, t[2] * .32 + .17).copyInto(it, 6); v3(.10, .12, .30).copyInto(it, 9)
        v3(t[0] * .08 + .17, t[1] * .08 + .11, t[2] * .08 + .08).copyInto(it, 12); v3(.09, .05, .16).copyInto(it, 15)
        h.copyInto(it, 18); hx(0x33285f).copyInto(it, 21); t.copyInto(it, 24); hx(0x0d1033).copyInto(it, 27)
    }
}

/** Engel türleri: yarım en, boy, yarım derinlik */
enum class Tur(val w: Double, val h: Double, val d: Double) {
    MAKARA(.8, 2.1, .6), MAKAS(.6, 2.3, .35), DUGME(.9, 1.9, .25), KULAH(.85, 2.2, .65), UTU(1.75, 1.9, .5), MEZURA(3.1, 3.1, .2), HALKA(.7, 1.8, .35), GUVE(.85, 2.2, .3),
    SISLER(.8, 2.1, .5), SEPET(.88, 2.0, .7), PUSKUL(.7, 2.1, .5), PATI(.85, 2.4, .7), DEVPATI(3.1, 2.8, 1.0), /** kızgın ütünün buharı */ BUHAR(.85, 3.4, .5), DEVBUHAR(3.1, 3.4, .5),
    IGNELER(.85, .95, .3), YUKSUK(.7, 1.0, .6), KANCA(1.7, .85, .2), FERMUAR(3.1, .75, .35), SILINDIR(.95, 1.0, .45), PONPONLAR(.85, .85, .4), KOZA(.88, .95, .45),
    DELIK(0.0, 0.0, 0.0),
    /** üstünde koşulan uzun kumaş yığını */ BALYA(.95, 1.9, 8.0)
}
enum class Es { BONCUK, IPLIK, MIKNATIS, NAZAR, DEV, SIRMA, HALI, SANDIK, /** bossa fırlatılan şey; türü bossa göre değişir */ TOPLU }

object Dunya {
    private fun c(vararg a: Int) = a
    private fun u(vararg a: Tur) = a.toList()
    val D = listOf(
        Diyar("Kilim Yolu", 0, c(0x9e2430, 0x24356b, 0xe8a52e, 0xf1e4c8, 0x1f8a80), c(0x191a3f, 0x2a2468, 0xe2a63c, 0x9fe8df, 0xc43c78), c(0x8fb573, 0xe2b757, 0xf0dfb4, 0x5f9d86), c(0x27306b, 0x3a2b73, 0x1f3f6b, 0x4b2a6b), 0x59c0c4, 0xf6e6b8, 0, 0.0, 0, u(Tur.MAKARA, Tur.MAKAS), u(Tur.IGNELER, Tur.YUKSUK), listOf("topuz", "makara", "dugme", "topuz")),
        Diyar("Kot Vadisi", 1, c(0x355a92, 0x284779, 0xf09a35, 0xd3e0ee, 0xc77b45), c(0x121c36, 0x1a2a52, 0x4fd6e4, 0x7fa8ff, 0xf0b04a), c(0xe0c288, 0xc99a55, 0x9fbfd4, 0xeddcb4), c(0x1d2c52, 0x2a3b6e, 0x18405a, 0x37305f), 0x3f9fe0, 0xf9deb0, 1, 200.0, 0, u(Tur.DUGME, Tur.MAKARA), u(Tur.IGNELER, Tur.YUKSUK), listOf("dugme", "topuz", "makara", "dugme")),
        Diyar("Örgü Yaylası", 2, c(0x1c6650, 0x174f45, 0xc42f38, 0xf4efe2, 0xe0b04a), c(0x0f2b38, 0x12384a, 0x46dba6, 0xb8f5e0, 0xf26b8a), c(0xe3ecf2, 0xb9d5e6, 0x93bcd6, 0xf0d3cf), c(0x1b3a5a, 0x24497a, 0x2e3f7c, 0x1a5260), 0x4f9fd6, 0xf3dcd8, 2, -200.0, 1, u(Tur.KULAH, Tur.SISLER), u(Tur.PONPONLAR, Tur.IGNELER), listOf("kulah", "ponpon", "kulah", "topuz")),
        Diyar("Dantel Bahçesi", 3, c(0x8b2f63, 0x6f2a68, 0xf5b8c8, 0xfbf3ea, 0xf0c25a), c(0x230f36, 0x35164f, 0xff7fc8, 0xf3b6ff, 0x8fe6ff), c(0xf3b9c5, 0xb9dfbd, 0xf9deae, 0xe48ea6), c(0x47205c, 0x2d2a6b, 0x5c2458, 0x263f6e), 0xee8fae, 0xfde6c0, 3, 300.0, 1, u(Tur.MAKAS, Tur.DUGME), u(Tur.YUKSUK, Tur.PONPONLAR), listOf("ponpon", "topuz", "dugme", "ponpon")),
        Diyar("Kanaviçe Çayırı", 6, c(0xa5743f, 0x2f7d52, 0xc93038, 0xf6e3a1, 0x3a5fb0), c(0x2a1c3a, 0x2fae8a, 0xff6f91, 0xffd88a, 0x7fa0ff), c(0x9cc46a, 0xcfdc7a, 0x74ab5c, 0xf3e3a0), c(0x1c4a4a, 0x24375f, 0x2b5a48, 0x3a2c64), 0x7cc7ea, 0xfbf0c4, 4, 0.0, 0, u(Tur.MAKAS, Tur.SISLER), u(Tur.IGNELER, Tur.YUKSUK), listOf("topuz", "ponpon", "kulah", "topuz")),
        Diyar("Yama Şehri", 4, c(0x2c7583, 0xd9562f, 0xefba45, 0xf4ead2, 0x3d5296), c(0x161a3c, 0x2c1c4d, 0x3d2f8f, 0xa878ea, 0x1b5a70), c(0xf2a05c, 0x62b08f, 0xe65f38, 0xf4d65a), c(0x3a1f5c, 0x1f3a6b, 0x5a2450, 0x1b4a5a), 0xf79a4a, 0xfde2ac, 1, -400.0, 0, u(Tur.MAKARA, Tur.MAKAS, Tur.DUGME, Tur.KULAH), u(Tur.IGNELER, Tur.PONPONLAR, Tur.YUKSUK), listOf("kulah", "makara", "ponpon", "dugme")),
        Diyar("İpek Yolu", 7, c(0x5b2470, 0x1e7f8c, 0xe9a93a, 0xf6e8d0, 0xd5486a), c(0x1d0f38, 0x233a7a, 0xe58be0, 0xffe0a0, 0x35c9c4), c(0xe9c79a, 0xd99a6a, 0xf3e0bd, 0xc77f5a), c(0x3b2358, 0x233463, 0x51284f, 0x1f4a5c), 0xe08a5c, 0xfbe3b4, 5, 500.0, 2, u(Tur.MAKARA, Tur.PUSKUL), u(Tur.KOZA, Tur.IGNELER), listOf("makara", "topuz", "cam", "makara")),
        Diyar("Payet Sarayı", 5, c(0x159a9e, 0x6d4cc9, 0xf4c23f, 0xf4f0ff, 0xe85a9b), c(0x0c2444, 0x3c1670, 0x2fe3c8, 0xbfb0ff, 0xff5fa8), c(0xcdb9ee, 0xa9dedb, 0xf6cfe0, 0xf9ebc0), c(0x2c1f5e, 0x1a3a66, 0x4a1f5c, 0x1d4f5e), 0x8a74e6, 0xfbd3e4, 6, 100.0, 1, u(Tur.DUGME, Tur.MAKAS), u(Tur.YUKSUK, Tur.IGNELER), listOf("cam", "topuz", "dugme", "cam")),
        Diyar("Hasır Adası", 8, c(0xa56d30, 0x7f4f22, 0xb5332f, 0xf2e2ba, 0x2c7f77), c(0x2b1d3f, 0x3a2350, 0xf0a04a, 0xffe2a8, 0x3fc7c0), c(0xf0d58c, 0x8fcfb2, 0xe6bb66, 0x6fb8c4), c(0x203f63, 0x2f2f6b, 0x1a5563, 0x46306a), 0x3fb8c9, 0xfcedc2, 0, 300.0, 2, u(Tur.SEPET, Tur.MAKARA), u(Tur.YUKSUK, Tur.PONPONLAR), listOf("sepet", "topuz", "ponpon", "sepet")),
        Diyar("Saray Halısı", 9, c(0x14365c, 0x8c1f35, 0xe3b04b, 0xf3e6cc, 0xc4495a), c(0x120f33, 0x3d1550, 0xf2c25e, 0xbfe6ff, 0xff6f8f), c(0xc96a4a, 0xe0a85c, 0x8f3f4f, 0xf0cf96), c(0x3a1a4a, 0x2a2560, 0x521f45, 0x1f3f63), 0xd9695a, 0xfbd9a8, 7, 0.0, 2, u(Tur.PUSKUL, Tur.MAKAS), u(Tur.YUKSUK, Tur.KOZA), listOf("puskul", "cam", "topuz", "puskul")))

    /** iplikler: ad, üç renk, fiyat */
    class Ip(val ad: String, a: Int, b: Int, c: Int, val f: Int) { val r = listOf(hx(a), hx(b), hx(c)) }
    val IPL = listOf(Ip("Kök boya", 0xd3303a, 0xf4e9d2, 0xf0a51e, 0), Ip("Çivit", 0x2f55c4, 0xe8edf6, 0x58b8ee, 400), Ip("Karpuz", 0x2f9a4c, 0xf2f0dc, 0xf0556b, 700), Ip("Arı", 0xf6b81c, 0x2a2028, 0xfbe08a, 1100),
        Ip("Lavanta", 0x8f6bd6, 0xf3e6ff, 0xf59ac0, 1600), Ip("Nane", 0x3cc3a1, 0xf2fbf3, 0x2a7f8c, 1900), Ip("Gelin teli", 0xe9b64a, 0xfff0bd, 0xfafafa, 2600), Ip("Gece", 0x241d4f, 0x6fe0e8, 0xc65be0, 3200), Ip("Narçiçeği", 0xf2603c, 0xffd9b8, 0x9c1f3f, 3800))
    class Sapka(val ad: String, val f: Int)
    val SAPKA = listOf(Sapka("Şapkasız", 0), Sapka("Bere", 300), Sapka("Hasır şapka", 600), Sapka("Fes", 900), Sapka("Pervane", 1400), Sapka("Kedi kulağı", 1800), Sapka("Silindir", 2400), Sapka("Taç", 4000))
    class Guc(val ad: String, val a: String)
    val GUC = listOf(Guc("Sıkı sarım", "İp daha yavaş biter"), Guc("Mıknatıs", "Boncukları çeker"), Guc("Dev yumak", "Engelleri ezer"), Guc("Sırma", "İki kat puan"),
        Guc("Uçan halı", "Yolun üstünden uçar"), Guc("Uğurlu başlangıç", "Koşuya nazar boncuğuyla başlama şansı"), Guc("Bereket", "Bazı boncuklar iki sayılır"))
    val BED = intArrayOf(120, 300, 650, 1300, 2400)
    class GorevT(val k: Char, val t: String, val n: Int)
    val GOR = listOf(GorevT('d', "Tek koşuda % metre koş", 400), GorevT('b', "Tek koşuda % boncuk topla", 80), GorevT('f', "Tek koşuda % kez öbür yüze dal", 8), GorevT('p', "Tek koşuda % kez iğne deliğinden geç", 2),
        GorevT('k', "Dev yumakla % engel ez", 5), GorevT('t', "Çarpmadan % metre koş", 300), GorevT('m', "Dikiş makinesini % kez atlat", 1), GorevT('h', "Uçan halıda % boncuk topla", 20), GorevT('c', "Kediden % kez kaç", 1), GorevT('o', "Tek koşuda % boss atlat", 2))
}
class Gorev(i: Int) {
    private val g = Dunya.GOR[i % Dunya.GOR.size]; private val v = i / Dunya.GOR.size
    val k = g.k; val n = if (g.k == 'm' || g.k == 'c') 1 + v else if (g.k == 'o') 2 + v else (g.n * (1 + v * .5)).roundToInt(); val t = g.t.replace("%", n.toString()); val o = 60 + 40 * v
}

/** Kalıcı kayıt */
class Kayit {
    var e = 0L; var z = 0.0; var p = 0L; var g = IntArray(7); var k = 1; var r = 0; var hk = 1; var h = 0; var m = intArrayOf(0, 1, 2)
    var o = false; var d = false; var q = 0; var muzik = true; var efekt = true; var titre = true; var gunG = 0; var gunE = 0L; var kosu = 0
    /** gösterilen dalış ipucu sayısı */ var dl = 0
    /** en iyi koşuların kumaşları: "puan;gün;ilmekler" */
    var ar = ArrayList<String>()
    fun yaz() = listOf("e" to e, "z" to z, "p" to p, "g" to g.joinToString(","), "k" to k, "r" to r, "hk" to hk, "h" to h, "m" to m.joinToString(","), "o" to o, "d" to d, "q" to q, "mu" to muzik, "ef" to efekt, "ti" to titre, "gg" to gunG, "ge" to gunE, "ks" to kosu, "dl" to dl, "ar" to ar.joinToString("|"))
        .joinToString("\n") { "${it.first}=${it.second}" }
    fun oku(s: String) {
        for (l in s.lines()) try {
            val v = l.substringAfter('=')
            when (l.substringBefore('=')) {
                "e" -> e = v.toLong(); "z" -> z = v.toDouble(); "p" -> p = v.toLong(); "k" -> k = v.toInt() or 1; "hk" -> hk = v.toInt() or 1
                "r" -> r = kis(v.toInt(), 0, Dunya.IPL.size - 1); "h" -> h = kis(v.toInt(), 0, Dunya.SAPKA.size - 1)
                "g" -> v.split(",").forEachIndexed { i, x -> if (i < g.size) g[i] = kis(x.toInt(), 0, 5) }
                "m" -> v.split(",").map { it.toInt() }.let { if (it.size == 3) m = it.toIntArray() }
                "o" -> o = v == "true"; "d" -> d = v == "true"; "q" -> q = v.toInt(); "mu" -> muzik = v == "true"; "ef" -> efekt = v == "true"; "ti" -> titre = v == "true"
                "gg" -> gunG = v.toInt(); "ge" -> gunE = v.toLong(); "ks" -> kosu = v.toInt(); "dl" -> dl = v.toInt(); /* 1.4 sürümünden kalan kaykaylar boncuğa döner */ "ky" -> p += 250L * max(0, v.toInt()); "ar" -> ar = ArrayList(v.split("|").filter { it.count { c -> c == ';' } == 2 })
            }
        } catch (_: Exception) {}
    }
}

class Savrul(val a: Double, var b: Double, val c: Double, val q: Double) { var x = 0.0; var y = 0.0; var z = 0.0; var r = 0.0 }
class Engel(val m: Tur, val x: Double, val z: Double, val s: Int, val f: Double, val c: Renk) {
    var w = m.w; var h = m.h; var d = m.d
    /** oyuncuya doğru yuvarlanma */ var k = 0.0
    /** yandaki şeritten kayarak gelme */ var xr = 0.0
    var yok = false; var ok = false; var sira = 0
    /** balyanın önünde cetvelden rampa var mı */ var rampa = false
    /** hangi bossun engeli (0 hiçbiri) */ var bos = 0; var dogum = -1.0; var ses = -9.0; var ez: Savrul? = null
}
class Esya(val m: Es, var x: Double, var y: Double, var z: Double, var s: Int, val f: Double) { var al = false; /** fırlatılacak şey hangi boss için: m iğne, c su balonu, x taş, g naftalin, u buz */ var tur = 'm' }
class Parca(val m: Int, var x: Double, var y: Double, var z: Double, val a: Double, var b: Double, val c: Double, var r: Double, val q: Double, var t: Double, val k: Renk, val s: Double)
class Iz(val x0: Double, val z0: Double, val x1: Double, val z1: Double, val s: Int)
class Dalga(val z: Double, val a: Int, val b: Int) { var t = 0.0; val r get() = 60 * t + 170 * t * t }
class Olay { /** x makas, g güve kraliçesi, u ütü */ var tur = ' '; var t = 9.0; var a = 0.0; var x = 0.0; var y = 3.0; var z = 0.0; var son = 0.0; var n = 0; val q = ArrayList<Engel>()
    /** can, tam can, son vuruştan beri geçen süre, kaçıncı boss */ var can = 0; var can0 = 0; var vt = 9.0; var no = 0 }
/** bossa uçan iğne */ class Atis(val x: Double, val y: Double, val tur: Char) { var t = 0.0 }
/** yenilip düşen boss */ class Yikik(val e: Olay) { var t = 0.0 }
class Oyuncu(var dt: Double, val kz: Double) {
    var x = 0.0; var l = 0; var y = 0.0; var vy = 0.0; var g = 40.0; var s = 0; var ip = 100.0; var inv = 0.0; var dal = 0.0; var buf = -9.0; var faz = 0.0; var eg = 0.0
    var kal = 0; var big = 0.0; var bigR = 0.0; var mag = 0.0; var x2 = 0.0; var kb = 0; var olu = 0.0; var yon = PI; var yv = 0.0; var sq = 0.0; var son = 0.0; var xs = Double.NaN
    var gt = 0; var dr = 0; var bs = 0; var dus = false; var dv = false; var gd = false; var di = false; var rk = false; var yr = false; var gs = 0
    /** zıplama numarası: başladığı an, süresi, türü */ var zt = -9.0; var zs = .6; var zn = 0; /** zafer anındaki kısa ağır çekim */ var zaf = 0.0
    /** ayak bastığı yükseklik */ var zem = 0.0
    /** alt dünyada kalma süresi (1 dolunay) */ var ay = 1.0; var ayAc = false
    /** koşu nasıl bitti: 0 ip bitti, 1 çarptı, 2 yırtığa düştü */ var neden = 0
    val yerde get() = p0 && vy == 0.0; private val p0 get() = y <= zem + .02
    var hal = 0.0; var halR = 0.0; val yuk get() = 4.3 * halR * halR * (3 - 2 * halR)
}
class Sayac { var d = 0.0; var b = 0; var f = 0; var p = 0; var k = 0; var t = 0.0; var tt = 0.0; var m = 0; var c = 0; var h = 0; var o = 0; var pu = 0.0
    fun al(q: Char): Double = when (q) { 'd' -> d; 'b' -> b.toDouble(); 'f' -> f.toDouble(); 'p' -> p.toDouble(); 'k' -> k.toDouble(); 't' -> t; 'm' -> m.toDouble(); 'h' -> h.toDouble(); 'o' -> o.toDouble(); else -> c.toDouble() } }
class Uretec { var z = 30.0; var l = 0; var s = 0; var a = 0; var n = 0; var m = 'k'; var ip = 110.0; var gu = 230.0; var mk = 430.0; var z0 = 0.0; var kac = 0; var gz = 0.0; var sn = 150.0; val cv = ArrayList<Char>(); var dv = false
    /** şimdiki bossun sıra sayısı ve zorluğu (0 ilk boss, 1 en zor) */ var bn = 11; var bz = 0.0 }
class Adim(val z: Double, val sn: Double, val kosul: () -> Boolean, val ok: String, val t: String, val yavas: Boolean = true)
enum class St { MENU, KOS, DUR, SON, DUKKAN, ARSIV, AYAR }

class Oyun(val ses: Ses, val titresim: (LongArray) -> Unit, val sakla: (String) -> Unit) {
    val ky = Kayit()
    var st = St.MENU; var pz = 0.0; var hz = 0.0; var sr = 0.0; var zm = 1.0; var ss = 0.0; var bek = 0.0
    lateinit var p: Oyuncu; lateinit var S: Sayac; private lateinit var ur: Uretec
    var ob = ArrayList<Engel>(); var it = ArrayList<Esya>(); var fx = ArrayList<Parca>(); val iz = ArrayDeque<Iz>(); var ol = ArrayList<IntArray>(); private var olZ = 0.0
    var dl: Dalga? = null; var mk = Olay(); var kd = Olay(); /** makas, güve ya da ütü */ var bs = Olay()
    /** ekrandaki boss: adı, başladığı ve biteceği yer */ var bosAd = ""; var bosS = 0.0; var bosE = 1.0; private val ds = ArrayDeque<DoubleArray>(); private var og: List<Adim>? = null; private var ogi = 0
    val vig = DoubleArray(4); var biT = 0; var dalKam = 0.0; var gunluk = false
    /** atölyede denenen iplik ve şapka */ var denIp = -1; var denS = -1; private var yol = Random(1)
    private var sonSn = 0; private var dalIp = false
    val ogretide get() = og != null
    val atis = ArrayList<Atis>(); var yikik: Yikik? = null; private var bosNo = 0; /** bossun girişinden beri geçen süre */ var bosT = 99.0; var bosCan = 0; var bosCan0 = 1
    /** sinematik başlık: boss ya da diyar adı */ var kart = ""; var kartAlt = ""; var kartNo = 0; var kartBos = false
    // arayüze mesajlar
    var bildirim = ""; var bildirimNo = 0; var ipuc = ""; var ipucOk = ""
    /** ekran değişince artar; arayüz kaydırmayı sıfırlar */ var ekranNo = 0
    val ipRenk get() = Dunya.IPL[if (denIp >= 0) denIp else ky.r].r; val sapkaNo get() = if (denS >= 0) denS else ky.h

    fun dif(z: Double) = 1 - exp(-max(z, 0.0) / 2400); /** koşu hızı: ilk yarım kilometrede belirgin, sonra yavaşlayarak artar */ fun hizZ(z: Double) = 13.5 + 18.5 * (1 - exp(-max(z, 0.0) / 1300))
    fun und(z: Double) = sin(z * .07) * .4 + sin(z * .031 + 1) * .6
    fun bio(z: Double) = floor(max(z, 0.0) / BL).toInt() % Dunya.D.size
    fun kat() = (1 + min(7, p.kb / 30)) * (if (p.x2 > 0) 2 else 1)
    fun kaydet() = sakla(ky.yaz())
    fun bildir(s: String) { bildirim = s; bildirimNo++ }
    fun ipucu(s: String = "", k: String = "") { ipuc = s; ipucOk = k }

    private fun koy(m: Tur, l: Double, z: Double, s: Int, a: Engel.() -> Unit = {}): Engel { val e = Engel(m, l * LW, z, s, yol.nextDouble() * 9, Rk.RE[yol.nextInt(6)]); e.a(); ob.add(e); return e }
    private fun esya(m: Es, x: Double, y: Double, z: Double, s: Int) = it.add(Esya(m, x, y, z, s, yol.nextDouble() * 6))

    fun yeni() {
        pz = 0.0; hz = 0.0; zm = 1.0; ss = 0.0; ds.clear(); atis.clear(); yikik = null; bosNo = 0; bosT = 99.0; ob = ArrayList(); it = ArrayList(); fx = ArrayList(); iz.clear(); ol = ArrayList(); olZ = 0.0; dl = null
        p = Oyuncu(sr, ky.z); S = Sayac(); ur = Uretec(); bs = Olay(); bosAd = ""; mk = Olay(); kd = Olay(); og = null; yol = Random(if (gunluk) gun() * 7919L else System.nanoTime())
        if (!ky.o) ogretici(); while (ur.z < 160) sira()
    }
    /** bugünün numarası: günün kilimi herkes için aynı yoldur */
    fun gun(): Int { val t = java.util.Calendar.getInstance(); return t.get(java.util.Calendar.YEAR) * 10000 + (t.get(java.util.Calendar.MONTH) + 1) * 100 + t.get(java.util.Calendar.DAY_OF_MONTH) }

    // ----- yol üretici: her sırada en az bir güvenli geçit bırakır -----
    private fun ogretici() {
        koy(Tur.MAKARA, 0.0, 48.0, 0); koy(Tur.FERMUAR, 0.0, 84.0, 0); koy(Tur.MEZURA, 0.0, 122.0, 0); koy(Tur.MEZURA, 0.0, 166.0, 1); koy(Tur.MAKARA, -1.0, 166.0, 0); koy(Tur.MAKARA, 0.0, 166.0, 0)
        for (q in listOf(intArrayOf(52, 76, -1, 0), intArrayOf(126, 146, 0, 1), intArrayOf(170, 190, 1, 0))) { var z = q[0].toDouble(); while (z < q[1]) { esya(Es.BONCUK, q[2] * LW, .7, z, q[3]); z += 1.8 } }
        esya(Es.IPLIK, LW, .95, 208.0, 0)
        og = listOf(Adim(48.0, .62, { p.l != 0 }, "<>", "Sola ya da sağa kaydır"), Adim(84.0, .42, { p.vy > 0 || p.s == 1 }, "^", "Yukarı kaydır, zıpla"),
            Adim(122.0, .55, { p.s == 1 }, "_", "Yol kapalı!|Aşağı kaydır, öbür yüze dal"), Adim(166.0, 1.35, { p.l == 1 }, ">", "Çizimler öbür yüzdeki engeller.|Sağdaki boş şeride geç"),
            Adim(166.0, .62, { p.s == 0 }, "_", "Şimdi aşağı kaydır, geri dal"), Adim(208.0, 2.2, { pz > 207 }, "", "Makaradaki ip senin canın.|Küçük yumakları topla", false))
        ogi = 0; ur.z = 214.0; ur.l = 1; ur.ip = 300.0
    }
    private fun r() = yol.nextDouble()
    private fun yan() = if (yol.nextBoolean()) 1 else -1
    private fun sira() {
        val d = dif(ur.z); val v = hizZ(ur.z); val q = min(1.0, .35 + ur.z / 700); var a = 0; var dv = false; var l = ur.l; var s = ur.s
        val uzunGece = s == 1 && ur.z - ur.gz > v * 5.2
        if (--ur.n < 0) {
            val r = r()
            if (ur.z > ur.mk) { // her boss sırayla gelir, sıra her koşuda karışır
                if (ur.cv.isEmpty()) ur.cv.addAll("mcxgu".toList().shuffled(Random(yol.nextLong())))
                ur.m = ur.cv.removeAt(0); ur.kac++; ur.bz = 1 - exp(-(ur.kac - 1) / 3.5); ur.n = (if (ur.m == 'm') 13 else 11) + (7 * ur.bz).roundToInt(); ur.bn = ur.n; ur.mk = ur.z + 760 }
            else if (s == 0 && ur.a == 0 && ur.z > 130 && r < .27) { balyalar(v, d); return }
            else { ur.m = if (ur.z < 200 || r < .55 || s == 1 && r >= .74) 'k' else if (r < .74) 'd' else if (r < .86) 's' else 'h'; ur.n = if (ur.m == 'k') 5 + yol.nextInt(4) else 3 + yol.nextInt(3) }
            ur.z0 = ur.z
        }
        val m = ur.m; val z = ur.z + v * (if (m in "mcxgu") 1 - .15 * ur.bz else 1.0) * (when (m) { 'm' -> .86; 'c', 'u' -> if (ur.dv) 1.25 else .98; 'x' -> 1.04; 'g' -> .96; else -> max(kar(1.2, .7, d), if (ur.dv) 1.3 else 0.0) }); val B = Dunya.D[bio(z)]; val r = r()
        when (m) {
            'k' -> { if (uzunGece || r < .26 && ur.z > 110) { s = s xor 1; dv = r() < .8 } else if (r < .54) a = 1 else if (r < .64) a = 2; if (r() < .62) l = kis(l + yan(), -1, 1) }
            'd' -> { s = s xor 1; dv = true; if (r() < .3) l = kis(l + yan(), -1, 1); if (d > .35 && r() < .2) a = 1 }
            's' -> l = if (l != 0) 0 else yan()
            'h' -> { a = 2; if (r() < .4) l = kis(l + yan(), -1, 1) }
            'm' -> if (r() < .85) l = if (l != 0) 0 else yan()
            'x' -> { if (r < .5) a = 2 else l = if (l != 0) -l else yan(); if (a == 0 && l == 0) l = yan() }
            'g' -> { if (r < .36) a = 1 else l = if (l != 0) 0 else yan() }
            'c', 'u' -> { if (uzunGece || r < .46) { s = s xor 1; dv = true; if (r() < .25) l = kis(l + yan(), -1, 1) } else l = if (l != 0) 0 else yan() }
        }
        if (dv) a = 0; ur.dv = dv; val ilkOb = ob.size
        if (ur.s == 0 && s == 1) ur.gz = z
        if (m == 'd' && ur.n == 0) ds.add(doubleArrayOf(ur.z0, z))
        if (m == 'm') {
            if (mk.z == 0.0 || ur.n == ur.bn - 1) { mk.z = z; mk.son = 0.0 }
            (-1..1).filter { it != l && (it == ur.l || r() < .35 + .4 * d + .3 * ur.bz) }.forEachIndexed { n, i -> mk.q.add(koy(Tur.HALKA, i.toDouble(), z + n * .01, 2) { yok = true; sira = n }) }
            if (ur.n == 0) mk.son = z
        } else if (m == 'x') {
            if (bs.z == 0.0) { bs.z = z; bs.tur = 'x' }
            val e = Engel(Tur.DELIK, if (a == 2) 0.0 else -l * LW * .685, z, 2, 0.0, Rk.BE); e.w = if (a == 2) 3.75 else 2.4; e.d = (if (a == 2) kis(v * .27, 3.6, 7.0) else kis(v * .3, 4.0, 8.0)) / 2; e.yok = true; ob.add(e)
            if (ur.n == 0) bs.son = z
        } else if (m == 'g') {
            if (bs.z == 0.0) { bs.z = z; bs.tur = 'g' }
            for (i in -1..1) if (a == 1) koy(Tur.KOZA, i.toDouble(), z, 2) { k = .35; yok = true } else if (i != l && (i == ur.l || r() < .4 + .4 * d + .3 * ur.bz)) koy(if (r() < .6) Tur.KOZA else Tur.GUVE, i.toDouble(), z, 2) { if (this.m == Tur.KOZA) k = .35; yok = true }
            if (ur.n == 0) bs.son = z
        } else if (m == 'u') {
            if (bs.z == 0.0) { bs.z = z; bs.tur = 'u' }
            if (dv) koy(Tur.DEVBUHAR, 0.0, z, s xor 1) { ok = true } else for (i in -1..1) if (i != l && (i == ur.l || r() < .35 + .4 * d + .3 * ur.bz)) koy(Tur.BUHAR, i.toDouble(), z, s)
            if (ur.n == 0) bs.son = z
        } else if (m == 'c') {
            if (kd.z == 0.0 || ur.n == ur.bn - 1) { kd.z = z; kd.son = 0.0 }
            if (dv) koy(Tur.DEVPATI, 0.0, z, s xor 1) { ok = true } else for (i in -1..1) if (i != l && (i == ur.l || r() < .3 + .4 * d + .3 * ur.bz)) koy(Tur.PATI, i.toDouble(), z, s)
            if (ur.n == 0) kd.son = z
        } else {
            val c = Array(2) { y -> IntArray(3) { n -> if (y == s && n - 1 == l) (if (a == 1) 1 else 0) else { val e = r(); if (e < (if (y == s) .32 + .33 * d else .28 + .3 * d) * q) 2 else if (e < (.55 + .35 * d) * q) 1 else 0 } } }
            // dalınan yüz o sırada bomboş: hangi şeritten dalınsa güvenli
            if (dv) { c[s xor 1].fill(2); c[s].fill(0) }; if (m == 's') for (i in 0..2) c[s][i] = if (i - 1 == l) 0 else 2
            if (!dv && l != ur.l && r() < .8) c[s][ur.l + 1] = 2; if (a == 1 && r() < .45) c[s].fill(1)
            if (a == 2) {
                val u = kis(v * .27, 3.6, 7.4) / 2; val w = if (r() < .5) 3 else 2; val x = if (w == 3) 0.0 else if (l != 0) l * .5 else yan() * .5
                for (y in c) for (i in 0..2) if (abs(i - 1 - x) < w / 2.0) y[i] = 0
                val e = Engel(Tur.DELIK, if (w == 3) 0.0 else x * LW * 1.37, z, 2, 0.0, Rk.BE); e.w = if (w == 3) 3.75 else 2.4; e.d = u; ob.add(e)
            }
            for (y in 0..1) {
                val R = c[y]
                if (R[0] != 0 && R[0] == R[1] && R[1] == R[2] && r() < .8) koy(if (R[0] == 2) Tur.MEZURA else Tur.FERMUAR, 0.0, z, y) { ok = R[0] == 2 && y != s }
                else {
                    var i = 0
                    while (i < 3) {
                        if (R[i] != 0) {
                            if (i < 2 && R[i] == R[i + 1] && r() < .6) { koy(if (R[i] == 2) Tur.UTU else Tur.KANCA, i - .5, z, y); i++ }
                            else if (R[i] == 1 && z > 650 && r() < .3) koy(if (B.desen == 7) Tur.KOZA else Tur.SILINDIR, i - 1.0, z, y) { k = .35 }
                            else {
                                val t = if (R[i] == 2 && y == 1 && z > 800 && r() < .28) Tur.GUVE else (if (R[i] == 2) B.uzun else B.kisa).let { it[yol.nextInt(it.size)] }
                                val j = i - 1 + yan(); val kay = (t == Tur.DUGME || t == Tur.GUVE) && abs(j) < 2 && R[j + 1] == 0 && z > 500; val n = i
                                koy(t, i - 1.0, z, y) { if (kay) xr = (j - n + 1) * LW }
                            }
                        }
                        i++
                    }
                }
            }
        }
        // boncuk dizisi güvenli yolu izler
        val boss = m in "mcxgu"; val h = v * kar(.64, .55, d) * .46; fun y(o: Double) = if (o < h) .7 + 2.05 * (1 - (o / h) * (o / h)) else .7
        if (boss) for (i in ilkOb until ob.size) ob[i].bos = ur.kac
        val igne = boss && ur.n in 2..ur.bn - 1; val ip = z > ur.ip && !boss; val gu = z > ur.gu && !boss
        if (r() < .68 || ip || gu || igne) {
            val n = ((z - ur.z) / 1.8).toInt()
            for (i in 0 until n) {
                val e = ur.z + .9 + i * 1.8; val t = (e - ur.z) / (z - ur.z); val k = if (t < .45) ur.s else s; if (ur.s != s && abs(t - .45) < .07) continue
                val x = kar(ur.l.toDouble(), l.toDouble(), yum(.3, .62, t)) * LW
                if (igne && i == (n * .72).toInt()) { esya(Es.TOPLU, x, max(if (ur.a != 0) y(e - ur.z) else .7, if (a != 0) y(z - e) else .7) + .35, e, k); it.last().tur = m; continue }
                if (igne && abs(i - (n * .72).toInt()) == 1) continue
                if (i == (n * .72).toInt() && (ip || gu)) {
                    if (gu) { ur.gu = z + 270 + r() * 120; esya(listOf(Es.MIKNATIS, Es.NAZAR, Es.DEV, Es.SIRMA, Es.HALI)[yol.nextInt(5)], x, 1.0, e, k) } else { ur.ip = z + 125 + r() * 45; esya(Es.IPLIK, x, .95, e, k) }
                    continue
                }
                esya(Es.BONCUK, x, max(if (ur.a != 0) y(e - ur.z) else .7, if (a != 0) y(z - e) else .7), e, k)
            }
        }
        if (!boss && z > ur.sn) sandik((ur.z + z) / 2, l, s)
        ur.z = z; ur.l = l; ur.s = s; ur.a = a
        izle?.invoke(z, l, s, a, m); if (m == 'x' && a == 0) izle?.invoke(z + 4, l, s, 0, m)
    }
    /** sandık hep alt dünyada durur; üstten altın işareti görünür */
    private fun sandik(z: Double, l: Int, s: Int) { ur.sn = z + 170 + r() * 90; esya(Es.SANDIK, (if (s == 1 || r() < .5) l else kis(l + yan(), -1, 1)) * LW, 0.0, z, 1) }
    /** kumaş balyaları: aradan koş, cetvelden tırmanıp üstünden git ya da boş alt dünyaya dal */
    private fun balyalar(v: Double, d: Double) {
        repeat(1 + yol.nextInt(if (d > .2) 3 else 2)) {
            val on = ur.z + v * .98; val boy = 2.0 * (kis(v * .62, 8.0, 14.0)).roundToInt(); val l = if (r() < .6) kis(ur.l + yan(), -1, 1) else ur.l; val son = on + boy; var ust = 9
            for (i in -1..1) if (i != l) {
                val q = r(); if (q > .88) continue
                koy(Tur.BALYA, i.toDouble(), (on + son) / 2, 0) { this.d = boy / 2.0; rampa = q < .56 }; if (q < .56) ust = i
            }
            val h = Tur.BALYA.h; var e = ur.z + 2.0
            while (e < son - 1) {
                val t = yum(ur.z + 2, on - 1.5, e); if (ust != 9) { val y = if (e < on) 0.0 else h * min(1.0, (e - on) / RAMPA); esya(Es.BONCUK, kar(ur.l.toDouble(), ust.toDouble(), t) * LW, y + .7, e, 0) }
                else esya(Es.BONCUK, kar(ur.l.toDouble(), l.toDouble(), t) * LW, .7, e, 0); e += 1.8 }
            val g = yol.nextInt(3) - 1; e = on; while (e < son) { esya(Es.BONCUK, g * LW, .7, e, 1); e += 1.8 }
            if (on > ur.sn) sandik(son - 3, g, 1)
            izle?.invoke(on, l, 0, 0, 'v'); izle?.invoke(son, l, 0, 0, 'v'); ur.z = son; ur.l = l; ur.s = 0; ur.a = 0; ur.m = 'k'; ur.n = 1
        }
    }
    /** denemeler için: üretilen güvenli yolu bildirir */
    var izle: ((Double, Int, Int, Int, Char) -> Unit)? = null

    // ----- hareketler ve kurallar -----
    private fun tit(vararg n: Long) { if (ky.titre) titresim(n) }
    fun sac(n: Int, x: Double, y: Double, z: Double, g: Double, m: Int, c: () -> Renk) { repeat(n) { fx.add(Parca(m, x, y, z, rast(-g, g), rast(g * .4, g * 1.5), rast(-g * .4, g) + hz * .7, rast(6.0), rast(-9.0, 9.0), rast(.5, 1.1), c(), rast(.6, 1.3))) } }
    private fun onunde(sn: Double) = ob.any { o -> !o.yok && o.ez == null && o.m != Tur.DELIK && o.m != Tur.BALYA && (o.s == p.s || o.s == 2) && o.h > p.y && abs(o.x - p.x) < o.w + .3 && o.z - pz > -.2 && o.z - pz < hz * sn }
    private fun tamam(t: String, n: Int) { if (n == 50) S.p++; p.kb += if (n > 30) 6 else 3; S.pu += n * kat(); ses.tam(); bildir(t + " +" + n * kat()) }
    private fun zipla() { val t = kar(.64, .55, dif(pz)); p.g = 8 * 2.3 / t / t; p.vy = 4 * 2.3 / t; p.y = max(p.y, p.zem + .03); p.sq = -.35; p.zt = sr; p.zs = t; p.zn = (p.zn + 1) % 4; ses.zipla(); sac(3, p.x, .1, pz, 2.0, 1) { Rk.YU } }
    fun dal(sessiz: Boolean = false) {
        if (sr - p.dt < .42 || p.halR > .1) return
        val k = p.big <= 0 && onunde(.4); val koru = if (sr - p.dt > 1.1) .6 else .26; p.dt = sr; p.s = p.s xor 1; p.dal = .36; p.y = 0.0; p.vy = 0.0; p.zem = 0.0; p.inv = max(p.inv, koru); S.f++
        dl = Dalga(pz, p.s xor 1, p.s); if (!sessiz) { ses.dal(p.s); tit(12) }; sac(10, p.x, .2, pz, 5.0, 0) { sec(Rk.RE) }; dalKam = 1.0
        if (k) tamam("İğne deliği!", 50); ol.add(intArrayOf(p.l, p.s, 2, bio(pz)))
    }
    /** l sol, r sağ, u yukarı, d aşağı */
    fun hamle(a: Char) {
        if (st != St.KOS || p.olu > 0 || bek > 0) return
        when (a) {
            'l', 'r' -> { val n = kis(p.l + (if (a == 'l') -1 else 1), -1, 1); if (n != p.l) { if (p.big <= 0 && p.halR < .1 && og == null && onunde(.24)) tamam("Kıl payı", 20); p.l = n; ses.serit(n) } }
            'u' -> if (p.halR < .1) { if (p.yerde && !p.dus) zipla() else p.buf = sr }
            'd' -> if (p.halR < .1) { if (!p.yerde) { p.vy = -34.0; p.dv = true } else if (!p.dus) dal() }
        }
    }
    private fun carp(o: Engel?, n: Double, yan: Boolean = false) {
        if (p.inv > 0 || p.olu > 0) return
        if (og != null) { p.inv = 1.0; ss = .3; ses.carp(); return }
        S.tt = 0.0; p.kb = 0; ss = 1.0; tit(60); p.inv = 1.35; ol.add(intArrayOf(p.l, p.s, 1, bio(pz)))
        if (o != null) ezil(o)
        if (p.kal > 0 && o != null) { p.kal--; ses.nazar(); bildir("Nazar çatladı!"); sac(16, p.x, 1.3, pz, 7.0, 2) { sec(NZ) }; p.inv = 1.0; return }
        ses.carp()
        if (o?.m == Tur.GUVE) bildir("Güve ipini kemirdi"); if (o?.m == Tur.BUHAR || o?.m == Tur.DEVBUHAR) bildir("Buhar yaktı!"); if (o?.m == Tur.PATI || o?.m == Tur.DEVPATI) { bildir("Kedi yakaladı!"); ses.miyav(1.35) }
        p.ip -= n
        p.yv = if (yan) .45 else .75; sac(16, p.x, 1.0, pz, 7.0, 0) { sec(ipRenk) }; vig[0] = .7; vig[1] = .1; vig[2] = .1; vig[3] = .75
        if (p.ip <= 0 && p.olu == 0.0) olum()
    }
    private fun ezil(o: Engel) { if (o.m == Tur.BALYA) return; if (o.m != Tur.PATI && o.m != Tur.DEVPATI && o.m != Tur.BUHAR && o.m != Tur.DEVBUHAR) o.ez = Savrul(rast(-7.0, 7.0) + (o.x - p.x) * 4, rast(7.0, 12.0), hz * 1.25 + rast(4.0), rast(-9.0, 9.0)) else o.yok = true }
    private fun olum() { p.neden = if (p.dus || p.y < -1) 2 else if (p.inv > 1.3) 1 else 0; p.ip = 0.0; p.olu = .001; p.big = 0.0; p.mag = 0.0; p.x2 = 0.0; p.kal = 0; p.hal = 0.0; ses.dusus(p.neden); tit(0, 40, 60, 120); zm = .45 }

    private fun guncelle(gt: Double) {
        val kos = st == St.KOS; var hedef = 1.0
        og?.let { l ->
            if (!kos) return@let
            val o = l.getOrNull(ogi)
            if (o != null) {
                val u = o.z - pz
                if (o.kosul()) { ogi++; ipucu() } else if (u < hz * o.sn + 1.2) { if (!o.yavas) { if (!p.gd) { p.gd = true; p.ip = 48.0 } } else hedef = .04; ipucu(o.t, o.ok) } else if (u < hz * (o.sn + .8)) ipucu(o.t, o.ok)
            } else if (pz > 209) { og = null; ky.o = true; kaydet(); ipucu(); bildir("Artık hazırsın!") }
        }
        if (p.zaf > 0) { p.zaf -= gt; hedef = min(hedef, .55) }
        if (p.olu > 0) hedef = if (p.olu < .5) .4 else 1.0
        zm += (hedef - zm) * (1 - exp(-gt * (if (hedef < .1) 16 else 9))); val dt = gt * zm; sr += dt
        if (kos) { val h = if (p.olu > 0) 0.0 else hizZ(pz) * (if (p.big > 0) 1.35 else if (p.hal > 0) 1.2 else 1.0) * (1 - p.yv * .55); p.yv = max(0.0, p.yv - dt * .85); hz += (h - hz) * (1 - exp(-dt * (if (p.olu > 0) 5 else 4))); pz += hz * dt }
        val v = hz
        // süreler
        p.inv -= dt; p.dal = max(0.0, p.dal - dt); if (p.big > 0) { p.big -= dt; if (p.big <= 0) { p.inv = 1.2; ses.kon() } }; p.mag = max(0.0, p.mag - dt); p.x2 = max(0.0, p.x2 - dt)
        if (kos && p.olu == 0.0) { val e = listOf(p.mag, p.big, p.x2, p.hal).filter { it > 0 && it < 3 }.minOrNull(); val n = if (e == null) 0 else ceil(e).toInt(); if (n != sonSn) { sonSn = n; if (n > 0) ses.saat() } }
        if (p.hal > 0) { p.hal = max(0.0, p.hal - dt); p.halR = min(1.0, p.halR + dt * 1.9) } else if (p.halR > 0) { p.halR -= dt * 1.7; p.inv = max(p.inv, .9); if (p.halR <= 0) { p.halR = 0.0; p.sq = .4; ses.kon(); sac(5, p.x, .1, pz, 3.0, 1) { Rk.YU } } }
        if (kos && p.olu == 0.0) {
            // ay: alt dünyada azalır, üstte dolar
            if (og == null) { if (p.s == 1 && p.halR < .1) p.ay = max(0.0, p.ay - dt / AY) else p.ay = min(1.0, p.ay + dt / 4.5)
                if (p.ay <= 0 && p.yerde && !p.dus && p.halR <= 0) { p.ay = .35; dal(); p.inv = max(p.inv, 1.3); bildir("Ay battı, yukarı!") } }
        }
        p.bigR += ((if (p.big > 0) 1 else 0) - p.bigR) * (1 - exp(-dt * 8))
        val px = p.x; p.x += (p.l * LW - p.x) * (1 - exp(-dt * (15 + v * .25))); p.eg += ((p.x - px) / max(dt, 1e-4) * .045 - p.eg) * (1 - exp(-gt * 14)); if (p.eg.isNaN()) p.eg = 0.0
        p.faz += dt * (5.5 + v * .3) * PI * .62; p.sq += (0 - p.sq) * (1 - exp(-gt * 9)); p.yon += ((if (kos && p.olu < .4) 0.0 else PI) - p.yon) * (1 - exp(-gt * (if (p.olu > 0) 11 else if (kos) 7 else 5)))
        if (kos && p.olu == 0.0) kosu(dt, v)
        it.removeAll { o -> o.al || o.z <= pz - 9 }; ob.removeAll { o -> o.z + (if (o.m == Tur.BALYA) o.d else 0.0) <= pz - 9 || (o.ez?.let { it.y < -9 } ?: false) }
        for (o in ob) o.ez?.let { e -> e.b -= 30 * dt; e.x += e.a * dt; e.y += e.b * dt; e.z += e.c * dt; e.r += e.q * dt }
        for (q in fx) { q.t -= dt; q.b -= (if (q.m == 1) 4 else 16) * dt; q.x += q.a * dt; q.y += q.b * dt; q.z += q.c * dt; q.r += q.q * dt; if (q.y < .05 && q.b < 0) { q.b *= -.35; q.y = .05 } }
        fx.removeAll { q -> q.t <= 0 }; while (fx.size > 220) fx.removeAt(0)
        dl?.let { d -> d.t += dt; if (d.t > 1.1) dl = null }
        if (pz - p.son > .95) {
            if (kos && p.y <= .1 && p.zem < .1 && !p.dus && p.dal == 0.0 && p.halR < .1) { iz.add(Iz(if (p.xs.isNaN()) p.x else p.xs, p.son, p.x, pz - .35, p.s)); if (iz.size > 14) iz.removeFirst() }
            p.xs = p.x; p.son = pz
        }
        olaylar(dt, kos, v); atislar(dt)
        while (kos && ur.z < pz + 150) sira()
        if (kos && p.olu == 0.0 && pz > olZ) { olZ = pz + 14; ol.add(intArrayOf(p.l, p.s, 0, bio(pz))) }
        if (kos && bio(pz) != biT) { biT = bio(pz); kartGoster(Dunya.D[biT].ad, "", false) }
        if (kos && p.kz > 200 && !p.rk && !gunluk && pz > p.kz) { p.rk = true; bildir("Yeni rekor mesafe!"); ses.rekor(); sac(26, p.x, 2.4, pz + 3, 9.0, 0) { sec(Rk.RE) } }
        if (kos && ds.isNotEmpty() && pz > ds.first()[1] + 1) { val d = ds.removeFirst(); if (S.tt > d[1] - d[0] + 4) tamam("Dikiş tamam", 100) }
        if (kos && (sr * 3).toInt() != p.gs) { p.gs = (sr * 3).toInt(); ky.m.forEachIndexed { j, i -> val g = Gorev(i); if (p.gt shr j and 1 == 0 && S.al(g.k) >= g.n) { p.gt = p.gt or (1 shl j); bildir("Görev tamam +" + g.o); ses.rekor() } } }
        if (kos && og == null && !ky.d) { val o = ob.find { it.m == Tur.DELIK && !it.yok && it.z + it.d > pz }; if (o != null && o.z - o.d - pz < hz * 1.2) { p.di = true; ipucu("Yırtık!|Üstünden zıpla", "^") } else if (p.di) { ky.d = true; kaydet(); ipucu() } }
        if (kos && og == null && ky.dl < 3 && p.olu == 0.0) {
            val o = ob.find { it.ok && it.s == p.s && it.ez == null && it.z > pz && it.z - pz < hz * 1.5 }
            if (o != null) { if (!dalIp) { dalIp = true; ipucu("Buradan atlanmaz.|Aşağı kaydır, " + (if (p.s == 0) "alt dünyaya dal" else "üst dünyaya çık"), "_") } } else if (dalIp) { dalIp = false; ky.dl++; kaydet(); ipucu() }
        }
        if (p.olu > 0) { p.olu += gt; if (p.olu > 1.75 && kos) bitir() }
        ss = max(0.0, ss - gt * 2.6); vig[3] = max(0.0, vig[3] - gt * 1.4); dalKam = max(0.0, dalKam - gt * 2.5)
    }
    private fun kosu(dt: Double, v: Double) {
        val uc = p.halR > .12
        val dl2 = !uc && ob.any { o -> o.m == Tur.DELIK && !o.yok && abs(o.z - pz) < o.d - .3 && abs(p.x - o.x) < o.w - .15 }
        zemin()
        if (!p.yerde || p.dus) {
            p.vy -= p.g * dt; p.y += p.vy * dt
            if (p.dus) { if (p.y < -2.3) { p.dus = false; p.vy = 16.0; p.inv = 0.0; val k = p.kal; p.kal = 0; carp(null, 28.0); if (p.olu == 0.0) { p.kal = k; bildir("İpin seni çekti") } } }
            else if (p.y <= p.zem && p.vy < 0) {
                if (dl2 && p.zem < .1 && p.big <= 0) { if (p.inv > 0) { p.y = .01; p.vy = 11.0 } else { p.dus = true; p.vy = min(p.vy, -9.0) } }
                else { p.y = p.zem; p.vy = 0.0; p.sq = .4; ses.kon(); sac(4, p.x, p.zem + .1, pz, 2.4, 1) { Rk.YU }; if (p.dv) dal() else if (sr - p.buf < .2) zipla(); p.dv = false }
            }
        } else if (dl2 && p.big <= 0 && p.inv < .1 && p.dal == 0.0) { p.dus = true; p.vy = -7.0; p.g = 40.0 }
        val m = v * dt; S.d = pz; S.pu += m * kat(); S.tt += m; S.t = max(S.t, S.tt)
        if (og == null && p.big <= 0 && p.hal <= 0) { p.ip -= dt * (1.1 + 1.2 * dif(pz) + pz / 9e3) * (1 - .09 * ky.g[0]); if (p.ip <= 0) olum() }
        if (!uc) for (o in ob) {
            if (o.yok || o.ez != null || o.m == Tur.DELIK || o.m == Tur.BALYA) continue
            if (o.s != 2 && o.s != p.s || p.dal > .12) continue
            val u = o.z + o.k * kis(o.z - pz, 0.0, 30.0) - pz
            if (abs(u) < o.d + .34) {
                val x = abs(o.x - p.x)
                if (p.big > 0) { if (x < o.w + 1) { ezil(o); S.k++; S.pu += 25 * kat(); p.kb += 2; ss = .45; ses.ez(); sac(9, o.x, 1.0, o.z, 8.0, 0) { o.c }; tit(15) } }
                else if (x < o.w + .34 && p.y < o.h - .18 && p.inv <= 0) { val y = x > o.w * .55 && abs(p.l * LW - p.x) > .5; carp(o, if (y) 18.0 else 34.0, y) }
            }
        }
        var n = 0
        while (n < it.size) {
            val o = it[n++]; var u = o.z - pz
            if (p.mag > 0 && o.m == Es.BONCUK && u > -1 && u < 13) { val k = 1 - exp(-dt * (if (u < 8) 16 else 7)); o.x += (p.x - o.x) * k; o.y += (p.y + p.yuk + .8 - o.y) * k; o.z -= u * k * .55; if (u < 8) o.s = p.s; u = o.z - pz }
            if (abs(u) < .55 + v * .012 + p.bigR && abs(o.x - p.x) < .95 + p.bigR && abs(o.y - p.y - p.yuk - .8) < 1.25 + p.bigR && (o.s == p.s || o.s == 2)) { o.al = true; al(o) }
        }
    }
    /** ayağın altındaki balya: tırman, üstünde koş, yandan çarparsan geri sek */
    private fun zemin() {
        val once = p.zem; var zem = 0.0
        if (p.halR <= .12 && !p.dus) for (o in ob) {
            if (o.m != Tur.BALYA || o.s != p.s || abs(o.z - pz) > o.d + .2 || abs(o.x - p.x) > o.w + .25) continue
            val h = if (o.rampa) o.h * kis((pz - o.z + o.d) / RAMPA, 0.0, 1.0) else o.h
            if (p.y >= h - .5) { zem = max(zem, h); continue }
            if (abs(p.l * LW - o.x) < .5 && abs(p.l * LW - p.x) > .5 && p.dal == 0.0 && p.big <= 0) { p.l = kis(p.l + (if (o.x > p.x) -1 else 1), -1, 1); if (p.inv <= 0) carp(o, 14.0, true); continue }
            if (abs(p.l * LW - o.x) >= .5 && abs(o.x - p.x) > .5) continue
            if (p.big <= 0 && p.inv <= 0 && p.dal == 0.0) carp(o, 34.0)
            if (p.olu == 0.0) { p.y = h; p.vy = 0.0; zem = max(zem, h) }
        }
        p.zem = zem
        if (p.vy == 0.0 && !p.dus && (p.y < zem || zem > 0 && once > 0 && p.y - zem < .3)) p.y = zem
    }
    private fun olaylar(dt: Double, kos: Boolean, v: Double) {
        // dikiş makinesi: iğne şeritlere ilmek atar
        if (mk.z > 0 && pz + 75 > mk.z && kos) {
            val mz = pz + 30; mk.a += ((if (mk.son > 0 && mz > mk.son + 2) 0 else 1) - mk.a) * (1 - exp(-dt * 3.2))
            if (mk.n == 0) { mk.n = 1; bosGir(mk, "Dikiş makinesi") }
            val q = mk.q.firstOrNull()
            if (q != null) {
                mk.x += (q.x - mk.x) * (1 - exp(-dt * 17)); val u = (q.z - (1 - q.sira) * 2.4) - mz; mk.y += ((if (u < v * .07) -.25 else 2.6) - mk.y) * (1 - exp(-dt * 30))
                if (u <= 0) { mk.q.removeAt(0); q.yok = false; q.dogum = sr; mk.y = -.3; ses.igne(q.x); ss = max(ss, .18); sac(5, q.x, .2, q.z, 4.0, 0) { Rk.KI }; tit(8) }
            } else mk.y += (2.6 - mk.y) * (1 - exp(-dt * 9))
            if (mk.son > 0 && pz > mk.son + 3) { val e = mk; mk = Olay(); mk.a = e.a; mk.x = e.x; S.m++; odul("Makine kaçtı +") }
        } else mk.a += (0 - mk.a) * (1 - exp(-dt * 3))
        // makas yolu keser, kraliçe koza bırakır, ütü buhar püskürtür
        bs.t += dt
        if (bs.z > 0 && pz + 95 > bs.z && kos) {
            bs.a += ((if (bs.son > 0 && pz > bs.son - 6) 0 else 1) - bs.a) * (1 - exp(-dt * 2.6))
            if (bs.n == 0) { bs.n = 1; when (bs.tur) { 'x' -> { bosGir(bs, "Dev makas"); ses.makas(0.0) }; 'g' -> { bosGir(bs, "Güve kraliçesi"); ses.kanat() }; else -> { bosGir(bs, "Kızgın ütü"); ses.buhar(0.0, true) } } }
            val ileri = if (bs.tur == 'x') 34.0 else if (bs.tur == 'g') 42.0 else 27.0; var hx = bs.x; var yakin = 1e9
            for (o in ob) {
                val bz = o.z + o.k * kis(o.z - pz, 0.0, 30.0) - pz; val benim = when (bs.tur) { 'x' -> o.m == Tur.DELIK && o.yok; 'g' -> o.yok && (o.m == Tur.KOZA || o.m == Tur.GUVE); else -> (o.m == Tur.BUHAR || o.m == Tur.DEVBUHAR) && o.dogum < 0 && o.s == p.s }
                if (!benim || o.ez != null || bz < 0) continue
                if (bz < yakin) { yakin = bz; hx = o.x }
                if (bz < ileri) { o.yok = false; o.dogum = sr; bs.t = 0.0
                    when (bs.tur) { 'x' -> { ses.makas(o.x * .3); ses.ez(); ss = max(ss, .3); tit(14); sac(12, o.x, .3, o.z, 6.0, 0) { sec(Rk.RE) } }; 'g' -> { ses.koza(o.x) }; else -> { ses.buhar(o.x, o.m == Tur.DEVBUHAR); ss = max(ss, .16); tit(8) } } }
            }
            bs.x += (hx - bs.x) * (1 - exp(-dt * 9))
            if (bs.son > 0 && pz > bs.son + 4) { val e = bs; bs = Olay(); bs.tur = e.tur; bs.a = e.a; bs.x = e.x; odul(when (e.tur) { 'x' -> "Makas kaçtı +"; 'g' -> "Kraliçe kaçtı +"; else -> "Ütü kaçtı +" }) }
        } else bs.a += (0 - bs.a) * (1 - exp(-dt * 2.5))
        // üst çubuk
        val e = if (mk.z > 0 && mk.a > .4) mk else if (kd.z > 0 && kd.a > .4) kd else if (bs.z > 0 && bs.a > .4) bs else null
        if (e != null && kos) { bosAd = if (e === mk) "Dikiş makinesi" else if (e === kd) "Dev kedi" else when (bs.tur) { 'x' -> "Dev makas"; 'g' -> "Güve kraliçesi"; else -> "Kızgın ütü" }; if (bosS != e.z) { bosS = e.z; bosE = e.z + v * 12 }; if (e.son > 0) bosE = e.son; bosCan = e.can; bosCan0 = max(1, e.can0) } else bosAd = ""
        // kedi: patiler yukarıdan iner
        if (kd.z > 0 && pz + 95 > kd.z && kos) {
            kd.a += ((if (kd.son > 0 && pz > kd.son - 8) 0 else 1) - kd.a) * (1 - exp(-dt * 2.4)); kd.x += (p.x * 1.3 - kd.x) * (1 - exp(-dt * 2))
            if (kd.n == 0) { kd.n = 1; bosGir(kd, "Dev kedi"); ses.miyav(1.0) }
            for (o in ob) if ((o.m == Tur.PATI || o.m == Tur.DEVPATI) && o.dogum < 0 && o.z - pz < 28) { o.dogum = sr; if (o.s == p.s) { ses.pati(o.x, o.m == Tur.DEVPATI); ss = max(ss, if (o.m == Tur.DEVPATI) .42 else .2); tit(if (o.m == Tur.DEVPATI) 25 else 10); sac(if (o.m == Tur.DEVPATI) 14 else 6, o.x, .2, o.z, 5.0, 1) { Rk.YU } } }
            if (kd.son > 0 && pz > kd.son + 3) { val e = kd; kd = Olay(); kd.a = e.a; kd.x = e.x; S.c++; odul("Kedi sıkılıp gitti +"); ses.miyav(.8) }
        } else kd.a += (0 - kd.a) * (1 - exp(-dt * 2))
    }
    private fun kartGoster(ad: String, alt: String, bos: Boolean) { kart = ad; kartAlt = alt; kartBos = bos; kartNo++ }
    private fun bosGir(e: Olay, ad: String) { bosNo++; e.can0 = min(11, (5 + .85 * (bosNo - 1)).toInt()); e.can = e.can0; e.no = bosNo; bosT = 0.0; ses.bosGir(); tit(30, 60, 30); kartGoster(ad, when (bosTur(e)) { 'm' -> "İğneleri topla, makineye fırlat"; 'c' -> "Su balonlarını topla, kediyi ıslat"; 'x' -> "Taşları topla, makası körelt"; 'g' -> "Naftalinleri topla, kraliçeyi kov"; else -> "Buzları topla, ütüyü soğut" }, true) }
    private fun bosTur(e: Olay) = if (e === mk) 'm' else if (e === kd) 'c' else e.tur
    /** sahnedeki boss */ private fun bosu() = if (mk.z > 0 && mk.n > 0) mk else if (kd.z > 0 && kd.n > 0) kd else if (bs.z > 0 && bs.n > 0) bs else null
    /** bossun gövdesi: x, y, oyuncudan uzaklık */
    fun bosYer(e: Olay) = if (e === mk) v3(mk.x, 6.5, 30.0) else if (e === kd) v3(kd.x, 4.5, 58.0) else when (e.tur) { 'x' -> v3(e.x * .8, 8.6, 34.0); 'g' -> v3(e.x * .7, 7.6, 42.0); else -> v3(e.x * .75, 6.2, 28.0) }
    private fun atislar(dt: Double) {
        bosT += dt; for (e in listOf(mk, kd, bs)) e.vt += dt; yikik?.let { it.t += dt; if (it.t > 1.8) yikik = null }
        val e = bosu(); if (atis.isEmpty()) return; if (e == null) { atis.clear(); return }
        val v = atis.toList(); for (a in v) { a.t += dt / .42; if (a.t >= 1) { atis.remove(a); if (e.can > 0) vurul(e) } }
    }
    private fun vurul(e: Olay) {
        val h = bosYer(e); e.can--; e.vt = 0.0; ss = max(ss, .35); tit(18); S.pu += 100 * kat(); ses.vurus(1 - e.can.toDouble() / e.can0)
        val bt = bosTur(e); if (bt == 'm') sac(16, h[0], h[1], pz + h[2] - 2, 9.0, 0) { sec(Rk.RE) } else sac(26, h[0], h[1], pz + h[2] - 2, 10.0, if (bt == 'g') 1 else 2) { when (bt) { 'c' -> SU; 'x' -> TAS; 'g' -> Rk.YU; else -> BUZ } }; ses.isabet(bt)
        if (e.can <= 0) yenil(e)
    }
    /** boss yenildi: kalan engelleri dağılır, yol açılır */
    private fun yenil(e: Olay) {
        val bt = bosTur(e); val h = bosYer(e); val z = pz + h[2]; for (o in ob) if (o.bos == e.no && o.ez == null) { if (o.m == Tur.DELIK || o.yok || o.m == Tur.PATI || o.m == Tur.DEVPATI || o.m == Tur.BUHAR || o.m == Tur.DEVBUHAR) { if (o.z > pz + 6 || o.yok) { o.yok = true; o.bos = -1 } } else if (o.z > pz + 2) ezil(o) }
        ob.removeAll { it.bos == -1 }; for (i in it.indices) if (it[i].m == Es.TOPLU) { val q = it[i]; it[i] = Esya(Es.BONCUK, q.x, q.y - .25, q.z, q.s, q.f) }
        if (ur.kac == e.no && ur.m in "mcxgu") ur.n = 0; atis.clear()
        yikik = Yikik(e); when { e === mk -> { S.m++; mk = Olay() }; e === kd -> { S.c++; kd = Olay(); ses.miyav(.8) }; else -> bs = Olay() }
        sac(60, h[0], h[1], z - 2, 15.0, 0) { sec(Rk.RE) }; sac(24, h[0], h[1], z - 2, 11.0, 2) { Rk.SA }
        val od = 75 + 25 * e.no; val op = 750 + 250 * e.no; S.o++; S.b += od; S.pu += op * kat(); p.kb += 30; p.ip = min(100.0, p.ip + 20); p.zaf = .4; ss = .9; tit(0, 60, 50, 140); ses.zafer(); kartGoster(when (bt) { 'm' -> "Makine bozuldu!"; 'c' -> "Kedi kaçtı!"; 'x' -> "Makas köreldi!"; 'g' -> "Kraliçe kovuldu!"; else -> "Ütü soğudu!" }, "+" + od + " boncuk, +" + op * kat() + " puan", false)
        for (i in 0 until 26) it.add(Esya(Es.BONCUK, (i % 3 - 1) * LW, .7, pz + 14 + i * .8, p.s, 0.0))
    }
    private fun odul(t: String) { S.o++; S.b += 40; S.pu += 300 * kat(); bildir(t + 300 * kat()); ss = .4; tit(30); sac(30, p.x, 2.5, pz + 4, 9.0, 0) { sec(Rk.RE) }; ses.guc(p.s); for (i in 0 until 14) it.add(Esya(Es.BONCUK, (i % 3 - 1) * LW, .7, pz + 16 + i * 1.2, p.s, 0.0)) }
    private fun al(o: Esya) {
        if (o.m == Es.BONCUK) {
            val dg = (if (p.s == 1 && p.halR < .5) 3 else 1); S.b += dg; if (rast(1.0) < .08 * ky.g[6]) S.b++; if (p.halR > .5) S.h++; p.kb++; S.pu += 5 * dg * kat(); ses.boncuk(p.kb, o.x); if (rast(1.0) < .6) sac(1, o.x, o.y, o.z, 3.0, 2) { Rk.SA }; return }
        tit(20); sac(12, o.x, 1.0, o.z, 6.0, 0) { sec(ipRenk) }
        if (o.m == Es.TOPLU) { if (bosu() != null) atis.add(Atis(o.x, p.y + 1.2, o.tur)); ses.firlat(); return }
        if (o.m == Es.IPLIK) { p.ip = min(100.0, p.ip + 24); ses.iplik(p.s); bildir("İplik!"); return }
        ses.guc(p.s)
        if (o.m == Es.SANDIK) {
            ss = .3; sac(24, o.x, 1.0, o.z, 8.0, 2) { Rk.SA }; val r = rast(1.0)
            if (r < .45) { val n = 40 + 10 * (rast(3.0)).toInt(); S.b += n; S.pu += 5 * n * kat(); bildir("Sandık: $n boncuk") }
            else if (r < .65 && p.ip < 70) { p.ip = min(100.0, p.ip + 45); bildir("Sandık: koca bir ip") }
            else { p.ay = 1.0; al(Esya(sec(listOf(Es.MIKNATIS, Es.NAZAR, Es.SIRMA, Es.DEV)), o.x, 1.0, o.z, p.s, 0.0)) }
            return
        }
        when (o.m) {
            Es.MIKNATIS -> { p.mag = sure(0); bildir("Mıknatıs") }
            Es.NAZAR -> { p.kal = min(2, p.kal + 1); bildir("Nazar boncuğu: bir çarpma bedava") }
            Es.DEV -> { p.big = sure(1); p.hal = 0.0; ss = .6; bildir("Dev yumak!") }
            Es.SIRMA -> { p.x2 = sure(2); bildir("Sırma: iki kat puan") }
            Es.HALI -> { p.hal = sure(3); p.big = 0.0; p.inv = max(p.inv, .6); if (p.y > .8) p.halR = max(p.halR, .4); p.y = 0.0; p.vy = 0.0; p.dus = false; bildir("Uçan halı!"); haliBoncuk() }
            else -> {}
        }
    }
    /** güçlerin tam süresi: 0 mıknatıs, 1 dev yumak, 2 sırma, 3 halı */
    fun sure(i: Int) = sureB(i, ky.g[i + 1])
    /** atölyede gösterilen süre: güç ve basamak */
    fun sureB(i: Int, n: Int) = when (i) { 0 -> 8 + 1.6 * n; 1 -> 5 + .9 * n; 2 -> 10 + 2.0 * n; else -> 5.5 + .8 * n }
    private fun haliBoncuk() {
        val v = hizZ(pz) * 1.2; var z = pz + v * .75; val son = pz + v * (p.hal - .1); var a = p.l; var b = a; var n = 0
        while (z < son) { if (n % 8 == 0) { a = b; b = if (b != 0) 0 else sec(listOf(-1, 1)) }; it.add(Esya(Es.BONCUK, kar(a.toDouble(), b.toDouble(), yum(.35, 1.0, (n % 8) / 8.0)) * LW, 5.05, z, 2, 0.0)); z += 1.75; n++ }
    }

    // ----- ekranlar -----
    fun ekran(s: St) { st = s; ekranNo++; if (s != St.DUR) ipucu(); ses.ortam = when (s) { St.DUR -> .35; St.SON -> .55; else -> 1.0 } }
    /** koşunun kazancını kaydet; f: görevler yenilenmeden önce çizilecek ekran */
    private fun banka(f: () -> Unit = {}): Boolean {
        var o = false; S.pu = floor(S.pu); val pu = S.pu.toLong()
        if (gunluk) { if (ky.gunG != gun()) { ky.gunG = gun(); ky.gunE = 0 }; p.yr = pu > ky.gunE; ky.gunE = max(ky.gunE, pu) } else { p.yr = pu > ky.e; ky.e = max(ky.e, pu); ky.z = max(ky.z, S.d) }
        ky.p += S.b - p.bs; p.bs = S.b; f()
        val m = ArrayList<Int>(); var ust = ky.m.max(); for (i in ky.m) { val g = Gorev(i); if (S.al(g.k) >= g.n) { ky.p += g.o; o = true; m.add(++ust) } else m.add(i) }; ky.m = m.toIntArray(); kaydet(); return o
    }
    private fun bitir() {
        if (banka { gorevSon = ky.m.copyOf(); ekran(St.SON) } || p.yr) ses.rekor()
        // kumaş arşivi: en iyi on koşu
        if (p.dr == 0) ky.kosu++; else ky.ar.removeAll { it.startsWith(arsivAnahtar) }
        arsivAnahtar = S.pu.toLong().toString() + ";" + gun() + ";"
        ky.ar.add(arsivAnahtar + sikistir()); ky.ar = ArrayList(ky.ar.sortedByDescending { it.substringBefore(';').toLong() }.take(10)); kaydet()
    }
    private var arsivAnahtar = "-"
    /** sonuç ekranında gösterilecek görevler (yenilenmeden önceki) */ var gorevSon = intArrayOf(0, 1, 2)
    fun seyrelt(): List<IntArray> { var l: List<IntArray> = ol; while (l.size > 90) l = l.filterIndexed { i, e -> e[2] != 0 || i % 2 == 1 }.let { if (it.size == l.size) l.filterIndexed { i, _ -> i % 2 == 0 } else it }; return l }
    private fun sikistir() = seyrelt().joinToString("") { (it[0] + 1 + it[1] * 3 + it[2] * 6 + it[3] * 18).toString(16).padStart(2, '0') }
    fun coz(s: String): List<IntArray> = s.chunked(2).mapNotNull { q -> q.toIntOrNull(16)?.let { intArrayOf(it % 3 - 1, it / 3 % 2, it / 6 % 3, min(it / 18, Dunya.D.size - 1)) } }
    fun basla(g: Boolean = false) {
        if (st == St.DUR) banka(); denIp = -1; denS = -1; val w = p.s; gunluk = g && ky.o; yeni(); biT = 0; bek = 0.0; dalIp = false; if (w == 1) { dl = Dalga(0.0, 1, 0); dalKam = 1.0 }
        if (ky.o && rast(1.0) < .2 * ky.g[5]) { p.kal = 1 }
        ekran(St.KOS); if (og == null) kartGoster(Dunya.D[0].ad, if (gunluk) "Günün kilimi" else "", false)
    }
    /** uygulama arka plana geçerken kazancı güvene al */
    fun yedekle() { if (st == St.KOS && p.olu == 0.0 || st == St.DUR) { banka(); p.gt = 0 } }
    fun mola() { if (st == St.KOS && p.olu == 0.0) ekran(St.DUR) }
    val bag get() = 100L shl p.dr
    /** arayüz düğmeleri */
    fun eylem(k: String) {
        ses.dugme()
        when (k) {
            "kos" -> basla(gunluk && st != St.MENU); "gun" -> basla(true); "ogren" -> { ky.o = false; basla() }
            "al" -> { val i = denIp; val h = denS
                if (i >= 0 && ky.p >= Dunya.IPL[i].f) { ky.p -= Dunya.IPL[i].f; ky.k = ky.k or (1 shl i); ky.r = i; denIp = -1; ses.guc(0) }
                if (h >= 0 && ky.p >= Dunya.SAPKA[h].f) { ky.p -= Dunya.SAPKA[h].f; ky.hk = ky.hk or (1 shl h); ky.h = h; denS = -1; ses.guc(0) }; kaydet() }
            "menu" -> { denIp = -1; denS = -1; if (st == St.DUR) banka(); gunluk = false; yeni(); biT = 0; ekran(St.MENU) }
            // biten koşudan geliniyorsa sahneyi tazele: yoksa savrulmuş kahraman ve engeller orada kalır
            "atolye", "arsiv", "ayar" -> { if (st == St.SON || p.olu > 0) { gunluk = false; yeni(); biT = 0 }; ekran(if (k == "atolye") St.DUKKAN else if (k == "arsiv") St.ARSIV else St.AYAR) }
            "geri" -> { denIp = -1; denS = -1; ekran(St.MENU) }; "mola" -> mola()
            "devam" -> { ekran(St.KOS); bek = 1.5 }
            "bagla" -> if (ky.p >= bag && p.dr < 2) { ky.p -= bag; p.dr++; kaydet(); p.olu = 0.0; p.neden = 0; p.ay = 1.0; p.zem = 0.0; p.ip = 70.0; p.inv = 2.6; p.y = 0.0; p.vy = 0.0; p.dus = false; p.yv = 0.0; p.rk = true; p.gt = 0; S.tt = 0.0; zm = 1.0; ob.removeAll { it.z - it.d <= pz + 24 }; ekran(St.KOS); bek = 1.5; ses.iplik(p.s) }
            "muzik" -> { ky.muzik = !ky.muzik; ses.muzikAcik = ky.muzik; kaydet() }; "efekt" -> { ky.efekt = !ky.efekt; ses.efektAcik = ky.efekt; kaydet() }; "titre" -> { ky.titre = !ky.titre; kaydet(); tit(30) }
            else -> {
                val i = k.drop(1).toIntOrNull() ?: return
                when (k[0]) {
                    'g' -> { val f = Dunya.BED.getOrNull(ky.g[i]) ?: return; if (ky.p >= f) { ky.p -= f; ky.g[i]++; ses.guc(0) } }
                    // sahipsizse yalnız denenir; satın alma ayrı düğmededir
                    'y' -> if (ky.k shr i and 1 == 1) { ky.r = i; denIp = -1 } else { denIp = i; denS = -1 }
                    's' -> if (ky.hk shr i and 1 == 1) { ky.h = i; denS = -1 } else { denS = i; denIp = -1 }
                }
                kaydet()
            }
        }
    }
    /** bir kare ilerlet */
    fun kare(gt: Double) {
        if (st != St.DUR) {
            if (bek > 0) { val o = ceil(bek * 2).toInt(); val ilk = bek >= 1.5; bek -= gt; if (bek > 0 && (ceil(bek * 2).toInt() != o || ilk)) bildir(ceil(bek * 2).toInt().toString()) }
            else { val n = ceil(gt / .018).toInt(); repeat(n) { guncelle(gt / n) } }
        }
        ses.yuz = p.s; ses.hiz = dif(pz); ses.diyar = biT; ses.mod = if (st == St.KOS && p.olu == 0.0) (if (mk.a > .5) 2 else if (kd.a > .5) 3 else if (bs.a > .5) 2 else 1) else 0
    }
}
/** kırılan nazar boncuğunun renkleri */
val SU = hx(0x3fa9f0); val BUZ = hx(0xbfeaff); val TAS = hx(0x8d8a94)
private val NZ = listOf(hx(0x1838a8), Rk.BE, hx(0x58b8ee))
