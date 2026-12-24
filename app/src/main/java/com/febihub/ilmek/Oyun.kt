package com.febihub.ilmek

import kotlin.math.*
import kotlin.random.Random

// ===== Oyun: diyarlar, kurallar, yol üretici =====

const val LW = 2.0
/** bir diyarın uzunluğu */
const val BL = 300.0

/** cetvel rampanın boyu; sonsuz koşuda kedinin kovaladığı, alt dünyada kalınabilen süre (sn) */
const val RAMPA = 4.5
const val KOVMA = 8.0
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
enum class Tur(val w: Double, val h: Double, val d: Double, /** altından yuvarlanılan boşluk */ val alt: Double = 0.0) {
    MAKARA(.8, 2.1, .6), MAKAS(.6, 2.3, .35), DUGME(.9, 1.9, .25), KULAH(.85, 2.2, .65), UTU(1.75, 1.9, .5), MEZURA(3.1, 3.1, .2), HALKA(.7, 1.8, .35), GUVE(.85, 2.2, .3),
    SISLER(.8, 2.1, .5), SEPET(.88, 2.0, .7), PUSKUL(.7, 2.1, .5), PATI(.85, 2.4, .7), DEVPATI(3.1, 2.8, 1.0), /** kızgın ütünün buharı */ BUHAR(.85, 3.4, .5), DEVBUHAR(3.1, 3.4, .5),
    IGNELER(.85, .95, .3), YUKSUK(.7, 1.0, .6), KANCA(1.7, .85, .2), FERMUAR(3.1, .75, .35), SILINDIR(.95, 1.0, .45), PONPONLAR(.85, .85, .4), KOZA(.88, .95, .45),
    /** asılı çamaşır: altından yuvarlan */ CAMASIR(.95, 2.75, .15, .95), /** çıta: üstünden atla ya da altından yuvarlan */ CITA(.95, 1.5, .15, .9),
    DELIK(0.0, 0.0, 0.0),
    /** üstünde koşulan uzun kumaş yığını */ BALYA(.95, 1.9, 8.0)
}
enum class Es { BONCUK, IPLIK, MIKNATIS, NAZAR, DEV, SIRMA, HALI, SANDIK, /** yüksek zıplatan yaylar */ YAY, /** düğmeden kaykay */ KAYKAY, /** günün kelimesinin harfi */ HARF, /** alt dünyaya açılan kasnak */ GECIT }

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
    val GUC = listOf(Guc("Sıkı sarım", "İp koşusunda ip yavaş biter"), Guc("Mıknatıs", "Boncukları çeker"), Guc("Dev yumak", "Engelleri ezer"), Guc("Sırma", "İki kat puan"),
        Guc("Uçan halı", "Yolun üstünden uçar"), Guc("Uğurlu başlangıç", "Koşuya korumayla başlama şansı"), Guc("Bereket", "Bazı boncuklar iki sayılır"))
    val BED = intArrayOf(120, 300, 650, 1300, 2400)
    /** görev: sayaç harfi, yazı, ilk hedef, her turda artış, koşular boyunca toplanır mı */
    class GorevT(val k: Char, val t: String, val n: Int, val a: Int, val top: Boolean)
    val GOR = listOf(GorevT('d', "Tek koşuda % metre koş", 400, 300, false), GorevT('b', "Tek koşuda % boncuk topla", 70, 50, false), GorevT('b', "Toplam % boncuk topla", 250, 250, true), GorevT('z', "% kez zıpla", 25, 20, true), GorevT('y', "% kez yuvarlan", 15, 15, true),
        GorevT('r', "% balyanın üstünde koş", 4, 4, true), GorevT('g', "% güç topla", 4, 4, true), GorevT('u', "% kez kıl payı kurtul", 5, 5, true), GorevT('o', "% boss atlat", 1, 1, true), GorevT('a', "Alt dünyaya % kez gir", 1, 2, true), GorevT('s', "% sandık aç", 2, 2, true),
        GorevT('k', "% kez kaykaya bin", 1, 2, true), GorevT('c', "Kediden % kez kurtul", 1, 2, true), GorevT('q', "% boncuk dizisini eksiksiz topla", 5, 6, true), GorevT('t', "Tökezlemeden % metre koş", 300, 250, false))
    /** ilk setler elle dizili: iki tanıdık iş, bir yenisi */
    val SET = listOf(intArrayOf(2, 3, 0), intArrayOf(4, 1, 11), intArrayOf(5, 6, 9), intArrayOf(13, 2, 8), intArrayOf(10, 7, 0), intArrayOf(12, 5, 14), intArrayOf(1, 9, 13))
    val KELIME = listOf("KİLİM", "YUMAK", "MAKAS", "İPEK", "DANTEL", "KUMAŞ", "MAKARA", "NAKIŞ", "PAMUK", "ATLAS", "KADİFE", "PÜSKÜL", "İLMEK", "KETEN")
}
class Gorev(set: Int, i: Int) {
    private val g = Dunya.GOR[Dunya.SET[set % Dunya.SET.size][i]]; private val v = set / Dunya.SET.size
    val k = g.k; val top = g.top; val n = g.n + g.a * v; val t = g.t.replace("%", n.toString())
}
/** ekranda gösterilen görev: yapılan ve hedef */
class GorevD(val t: String, val v: Double, val n: Int, val bitti: Boolean)

/** Yol kalıbı: her satır üç şerit, yakından uzağa. # uzun engel, _ atla, ^ yuvarlan, = ikisi de, R rampalı balya, T balya, M üstüne gelen balya */
class Kalip(val zor: Int, s: String) { val r = s.split(" ") }
object Yol {
    val K = listOf(
        Kalip(0, "#.. ... ... ..#"), Kalip(0, "..# ... ... _.."), Kalip(0, "#.# ... ... ..."),
        Kalip(1, "#.# ... ... .## ... ... ##."), Kalip(1, "___ ... ... ... #.."), Kalip(1, "^^^ ... ... ... ___"), Kalip(1, "#_# ... ... #.#"), Kalip(1, "=== ... ... .#."), Kalip(1, "R.. T.. T.. T.. ... ..."),
        Kalip(1, "T.T T.T T.T ... ..."), Kalip(1, ".#. ... ... #.# ... ... .#."), Kalip(1, "T.. T.. T._ ... ... ^.. ..."), Kalip(1, "#^. ... ... .^# ... ..."), Kalip(1, ".R. .T. .T. .T. ... ..."), Kalip(1, "_#. ... ... .#_ ... ... _._"),
        Kalip(2, "R.T T.T T.T T.. T.. ... ..."), Kalip(2, "#^# ... ... _#_ ... ... #=#"), Kalip(2, ".RT .TT .TT .T. ... ..."), Kalip(2, "M.. M.. M.. ... ... ..."), Kalip(2, "T#. T.. T.. T.# T.. ... ..."), Kalip(2, "___ ... ... ^^^ ... ... ___"),
        Kalip(2, "TRT TTT TTT T.T ... ..."), Kalip(2, "^.# ... ... #.^ ... ... ^.#"), Kalip(2, "_^_ ... ... ^_^ ... ..."), Kalip(2, "RT. TT. TT. .T# .T. ... ..."), Kalip(2, "M.R M.T M.T ..T ... ... ..."), Kalip(2, "T.T T.T T.T ... .#. ... ... #.#"),
        Kalip(3, "R#T T.T T.T TTT TTT .T. .T. ... ..."), Kalip(3, "T_T T.T T.T T^T T.T ... ..."), Kalip(3, "M.M M.M M.M ... ... ..."), Kalip(3, "#_# ... ... #^# ... ... #_# ... ..."), Kalip(3, "TM. TM. TM. T.. T.# ... ..."), Kalip(3, "R.. T#. T.. T.# TT. TT. .T. .T. ... ..."),
        Kalip(3, "=#^ ... ... _=# ... ... #_= ... ..."), Kalip(3, "T.T T_T T.T T.T T=T T.T ... ..."), Kalip(3, "##. ... .## ... ##. ... ..."), Kalip(3, "^^^ ... ... #_# ... ... ^#^ ... ..."), Kalip(3, "TRT TTT TTT #T# .T. ... ... ___ ..."), Kalip(3, "M#. M.. M.. ..# ... .M. #M. .M. ... ... ..."))
    private fun t(c: Char) = c == 'T' || c == 'R' || c == 'M'
    /** kalıptan geçen güvenli yolu bulur: her satır için şerit, kat (1 balya üstü) ve hareket (0 yok, 1 atla, 3 yuvarlan); yol yoksa boş */
    fun coz(r: List<String>, l0: Int, rn: Random): List<IntArray> {
        // durum: şerit 0..2, kat, dinlenme (hareketten ya da balyadan inişten sonra)
        fun gec(i: Int, l: Int, k: Int, d: Int): List<IntArray> {
            val o = ArrayList<IntArray>(); val q = r[i]; val e = if (i > 0) r[i - 1] else "..."
            for (n in max(0, l - 1)..min(2, l + 1)) { val c = q[n]
                if (k == 1) { if (t(c) && t(e[n])) o.add(intArrayOf(n, 1, 0, 0)) else if (c == '.' && (n == l || e[n] == '.')) o.add(intArrayOf(n, 0, 1, 0)); continue }
                if (n != l && t(e[n])) continue
                if (c == '.') o.add(intArrayOf(n, 0, max(0, d - 1), 0)) else if (n == l && d == 0) when (c) { 'R' -> o.add(intArrayOf(n, 1, 0, 0)); '_' -> o.add(intArrayOf(n, 0, 1, 1)); '^' -> o.add(intArrayOf(n, 0, 1, 3)); '=' -> { o.add(intArrayOf(n, 0, 1, 1)); o.add(intArrayOf(n, 0, 1, 3)) } }
            }
            return o
        }
        val iyi = HashMap<Int, Boolean>()
        fun biter(i: Int, l: Int, k: Int, d: Int): Boolean = if (i == r.size) k == 0 else iyi.getOrPut(i * 100 + l * 10 + k * 3 + d) { gec(i, l, k, d).any { biter(i + 1, it[0], it[1], it[2]) } }
        if (!biter(0, l0 + 1, 0, 0)) return listOf()
        val y = ArrayList<IntArray>(); var l = l0 + 1; var k = 0; var d = 0; val ust = rn.nextDouble() < .65; val gez = rn.nextDouble() < .5
        for (i in r.indices) {
            val a = gec(i, l, k, d).filter { biter(i + 1, it[0], it[1], it[2]) }
            // balya varsa çoğu kez üstüne çık; yoksa çoğu kez aynı şeritte kal
            fun p(x: IntArray) = (if (ust && x[1] == 1) 4.0 else 0.0) + (if (x[3] != 0) .6 else 0.0) + (if (x[0] == l) (if (gez) .3 else 1.0) else 0.0) + rn.nextDouble() * .8 + (if (ust && k == 0 && x[0] != l && i + 1 < r.size && r[i + 1][x[0]] == 'R') 3.0 else 0.0)
            val s = a.maxByOrNull { p(it) }!!; y.add(intArrayOf(s[0] - 1, s[1], s[3])); l = s[0]; k = s[1]; d = s[2]
        }
        return y
    }
}

/** Kalıcı kayıt */
class Kayit {
    var e = 0L; var z = 0.0; var p = 0L; var g = IntArray(7); var k = 1; var r = 0; var hk = 1; var h = 0
    /** görev seti, bitenler (bit), toplanan ilerleme; set sayısı kalıcı puan çarpanıdır */ var set = 0; var gm = 0; val gi = DoubleArray(3); val cr get() = min(30, 1 + set)
    /** eldeki kaykay */ var kay = 3
    /** günün kelimesi: gün, bulunan harfler, art arda gün, son tamamlanan gün */ var hg = 0; var hb = 0; var hs = 0; var hl = 0
    /** sonsuz koşunun öğreticisi bitti mi */ var yo = false
   
    var o = false; var d = false; var q = 0; var muzik = true; var efekt = true; var titre = true; var gunG = 0; var gunE = 0L; var kosu = 0
    /** sonsuz koşu mu seçili, onun rekorları */ var son = true; /** gösterilen dalış ipucu sayısı */ var dl = 0; var se = 0L; var sz = 0.0
    /** en iyi koşuların kumaşları: "puan;gün;ilmekler" */
    var ar = ArrayList<String>()
    fun yaz() = listOf("e" to e, "z" to z, "p" to p, "g" to g.joinToString(","), "k" to k, "r" to r, "hk" to hk, "h" to h, "gs" to set, "gm" to gm, "gi" to gi.joinToString(","), "ky" to kay, "hg" to hg, "hb" to hb, "hs" to hs, "hl" to hl, "yo" to yo, "o" to o, "d" to d, "q" to q, "mu" to muzik, "ef" to efekt, "ti" to titre, "gg" to gunG, "ge" to gunE, "ks" to kosu, "sn" to son, "dl" to dl, "s2" to se, "sz" to sz, "ar" to ar.joinToString("|"))
        .joinToString("\n") { "${it.first}=${it.second}" }
    fun oku(s: String) {
        for (l in s.lines()) try {
            val v = l.substringAfter('=')
            when (l.substringBefore('=')) {
                "e" -> e = v.toLong(); "z" -> z = v.toDouble(); "p" -> p = v.toLong(); "k" -> k = v.toInt() or 1; "hk" -> hk = v.toInt() or 1
                "r" -> r = kis(v.toInt(), 0, Dunya.IPL.size - 1); "h" -> h = kis(v.toInt(), 0, Dunya.SAPKA.size - 1)
                "g" -> v.split(",").forEachIndexed { i, x -> if (i < g.size) g[i] = kis(x.toInt(), 0, 5) }
                "o" -> o = v == "true"; "d" -> d = v == "true"; "q" -> q = v.toInt(); "mu" -> muzik = v == "true"; "ef" -> efekt = v == "true"; "ti" -> titre = v == "true"
                "gg" -> gunG = v.toInt(); "ge" -> gunE = v.toLong(); "ks" -> kosu = v.toInt(); "dl" -> dl = v.toInt(); "sn" -> son = v == "true"; "s2" -> se = v.toLong(); "gs" -> set = max(0, v.toInt()); "gm" -> gm = v.toInt() and 7; "gi" -> v.split(",").forEachIndexed { i, x -> if (i < 3) gi[i] = x.toDouble() }; "ky" -> kay = max(0, v.toInt()); "hg" -> hg = v.toInt(); "hb" -> hb = v.toInt(); "hs" -> hs = v.toInt(); "hl" -> hl = v.toInt(); "yo" -> yo = v == "true"; "sz" -> sz = v.toDouble(); "ar" -> ar = ArrayList(v.split("|").filter { it.count { c -> c == ';' } == 2 })
            }
        } catch (_: Exception) {}
    }
}

class Savrul(val a: Double, var b: Double, val c: Double, val q: Double) { var x = 0.0; var y = 0.0; var z = 0.0; var r = 0.0 }
class Engel(val m: Tur, val x: Double, val z: Double, val s: Int, val f: Double, val c: Renk) {
    var w = m.w; var h = m.h; var d = m.d
    /** oyuncuya doğru yuvarlanma */ var k = 0.0
    /** kumaş treninin o anki yeri */ fun yeri(pz: Double) = if (m == Tur.BALYA) z + k * kis(z - pz, -26.0, 26.0) else z
    /** yandaki şeritten kayarak gelme */ var xr = 0.0
    var yok = false; var ok = false; var sira = 0
    /** balyanın önünde cetvelden rampa var mı */ var rampa = false
    var dogum = -1.0; var ses = -9.0; var ez: Savrul? = null
}
class Esya(val m: Es, var x: Double, var y: Double, var z: Double, var s: Int, val f: Double) { var al = false; /** boncuk dizisi */ var gr = 0; /** harfin sırası, geçidin bitişi */ var n = 0.0 }
class Parca(val m: Int, var x: Double, var y: Double, var z: Double, val a: Double, var b: Double, val c: Double, var r: Double, val q: Double, var t: Double, val k: Renk, val s: Double)
class Iz(val x0: Double, val z0: Double, val x1: Double, val z1: Double, val s: Int)
class Dalga(val z: Double, val a: Int, val b: Int) { var t = 0.0; val r get() = 60 * t + 170 * t * t }
class Olay { /** x makas, g güve kraliçesi, u ütü */ var tur = ' '; var t = 9.0; var a = 0.0; var x = 0.0; var y = 3.0; var z = 0.0; var son = 0.0; var n = 0; val q = ArrayList<Engel>() }
class Oyuncu(var dt: Double, val kz: Double) {
    var x = 0.0; var l = 0; var y = 0.0; var vy = 0.0; var g = 40.0; var s = 0; var ip = 100.0; var inv = 0.0; var dal = 0.0; var buf = -9.0; var faz = 0.0; var eg = 0.0
    var kal = 0; var big = 0.0; var bigR = 0.0; var mag = 0.0; var x2 = 0.0; var kb = 0; var olu = 0.0; var yon = PI; var yv = 0.0; var sq = 0.0; var son = 0.0; var xs = Double.NaN
    var dr = 0; var bs = 0; var dus = false; var dv = false; var gd = false; var di = false; var rk = false; var yr = false; var gs = 0
    /** ayak bastığı yükseklik */ var zem = 0.0
    /** alt dünyada kalma süresi (1 dolunay) */ var ay = 1.0; var ayAc = false
    /** kedi peşinde: kalan saniye */ var kov = 0.0; var kovR = 0.0; /** arkadaki kedinin görünürlüğü */ var kedR = 0.0; var yaka = false
    /** koşu nasıl bitti: 0 ip bitti, 1 çarptı, 2 yırtığa düştü, 3 kedi yakaladı */ var neden = 0
    val yerde get() = p0 && vy == 0.0; private val p0 get() = y <= zem + .02
    /** yuvarlanma */ var yuv = 0.0; var yuvR = 0.0; /** yaylı ayakkabı ve kaykay süresi */ var yay = 0.0; var kay = 0.0; var bS = 0.0; var bE = 0.0; var ust = false
    var hal = 0.0; var halR = 0.0; val yuk get() = 4.3 * halR * halR * (3 - 2 * halR)
}
class Sayac { var d = 0.0; var b = 0; var f = 0; var p = 0; var k = 0; var t = 0.0; var tt = 0.0; var m = 0; var c = 0; var h = 0; var o = 0; var pu = 0.0
    private val say = IntArray(128); fun art(q: Char) { say[q.code]++ }
    fun al(q: Char): Double = when (q) { 'd' -> d; 'b' -> b.toDouble(); 't' -> t; 'o' -> o.toDouble(); 'c' -> c.toDouble(); else -> say[q.code].toDouble() } }
class Uretec { var z = 30.0; var l = 0; var s = 0; var a = 0; var n = 0; var m = 'k'; var ip = 110.0; var gu = 230.0; var mk = 430.0; var z0 = 0.0; var kac = 0; var gz = 0.0; var sn = 150.0; val cv = ArrayList<Char>(); var dv = false
    /** sonsuz koşu: son kalıplar, moladan beri kalıp, sıradaki mola, geçit ve harf */ val sonK = ArrayDeque<Int>(); var kn = 0; var mola = 3; var bo = 420.0; var bz = 0.0; var hf = 180.0; var gr = 0; var asama = 0 }
class Adim(val z: Double, val sn: Double, val kosul: () -> Boolean, val ok: String, val t: String, val yavas: Boolean = true)
enum class St { MENU, KOS, DUR, SON, DUKKAN, ARSIV, AYAR }

class Oyun(val ses: Ses, val titresim: (LongArray) -> Unit, val sakla: (String) -> Unit) {
    val ky = Kayit()
    var st = St.MENU; var pz = 0.0; var hz = 0.0; var sr = 0.0; var zm = 1.0; var ss = 0.0; var bek = 0.0
    lateinit var p: Oyuncu; lateinit var S: Sayac; private lateinit var ur: Uretec
    var ob = ArrayList<Engel>(); var it = ArrayList<Esya>(); var fx = ArrayList<Parca>(); val iz = ArrayDeque<Iz>(); var ol = ArrayList<IntArray>(); private var olZ = 0.0
    var dl: Dalga? = null; var mk = Olay(); var kd = Olay(); /** makas, güve ya da ütü */ var bs = Olay()
    /** ekrandaki boss: adı, başladığı ve biteceği yer */ var bosAd = ""; var bosS = 0.0; var bosE = 1.0; private val ds = ArrayDeque<DoubleArray>(); private var og: List<Adim>? = null; private var ogi = 0
    val vig = DoubleArray(4); var biT = 0; var dalKam = 0.0; var gunluk = false; /** bu koşu sonsuz koşu mu */ var sonsuz = false
    /** atölyede denenen iplik ve şapka */ var denIp = -1; var denS = -1; private var yol = Random(1)
    private var sonSn = 0; private var dalIp = false
    val ogretide get() = og != null
    // arayüze mesajlar
    var bildirim = ""; var bildirimNo = 0; var ipuc = ""; var ipucOk = ""
    /** ekran değişince artar; arayüz kaydırmayı sıfırlar */ var ekranNo = 0
    val ipRenk get() = Dunya.IPL[if (denIp >= 0) denIp else ky.r].r; val sapkaNo get() = if (denS >= 0) denS else ky.h

    fun dif(z: Double) = 1 - exp(-max(z, 0.0) / 2400); fun hizZ(z: Double) = 13.5 + 15.5 * dif(z)
    fun und(z: Double) = sin(z * .07) * .4 + sin(z * .031 + 1) * .6
    fun bio(z: Double) = floor(max(z, 0.0) / BL).toInt() % Dunya.D.size
    fun kat() = (if (sonsuz) ky.cr else 1 + min(7, p.kb / 30)) * (if (p.x2 > 0) 2 else 1)
    fun kaydet() = sakla(ky.yaz())
    fun bildir(s: String) { bildirim = s; bildirimNo++ }
    fun ipucu(s: String = "", k: String = "") { ipuc = s; ipucOk = k }

    private fun koy(m: Tur, l: Double, z: Double, s: Int, a: Engel.() -> Unit = {}): Engel { val e = Engel(m, l * LW, z, s, yol.nextDouble() * 9, Rk.RE[yol.nextInt(6)]); e.a(); ob.add(e); return e }
    private fun esya(m: Es, x: Double, y: Double, z: Double, s: Int) = it.add(Esya(m, x, y, z, s, yol.nextDouble() * 6))

    fun yeni() {
        pz = 0.0; hz = 0.0; zm = 1.0; ss = 0.0; ds.clear(); ob = ArrayList(); it = ArrayList(); fx = ArrayList(); iz.clear(); ol = ArrayList(); olZ = 0.0; dl = null
        p = Oyuncu(sr, if (sonsuz) ky.sz else ky.z); S = Sayac(); ur = Uretec(); bs = Olay(); bosAd = ""; mk = Olay(); kd = Olay(); og = null; yol = Random(if (gunluk) gun() * 7919L else System.nanoTime())
        setNo = ky.set; gMaske = ky.gm; gBanka.fill(0.0); dizi.clear(); if (ky.hg != gun()) { ky.hg = gun(); ky.hb = 0 }
        if (sonsuz && !ky.yo) ogreticiS() else if (!ky.o && !sonsuz) ogretici(); while (ur.z < 160) sira()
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
            Adim(166.0, .62, { p.s == 0 }, "_", "Şimdi aşağı kaydır, geri dal"), Adim(208.0, 2.2, { pz > 207 }, "", if (sonsuz) "Alt dünyada boncuk üç kat,|sandıklar da orada. Kedi inemez" else "Makaradaki ip senin canın.|Küçük yumakları topla", false))
        ogi = 0; ur.z = 214.0; ur.l = 1; ur.ip = 300.0
    }
    private fun ogreticiS() {
        koy(Tur.MAKARA, 0.0, 48.0, 0); koy(Tur.FERMUAR, 0.0, 86.0, 0); for (i in -1..1) koy(Tur.CAMASIR, i.toDouble(), 126.0, 0); koy(Tur.BALYA, 0.0, 172.0, 0) { d = 10.0; rampa = true }; koy(Tur.BALYA, 1.0, 172.0, 0) { d = 10.0 }
        for (q in listOf(intArrayOf(52, 76, -1), intArrayOf(92, 118, 0), intArrayOf(132, 158, 0))) { var z = q[0].toDouble(); while (z < q[1]) { esya(Es.BONCUK, q[2] * LW, .7, z, 0); z += 1.8 } }; var z = 163.0; while (z < 181) { esya(Es.BONCUK, 0.0, .7 + 1.9 * min(1.0, (z - 162) / RAMPA), z, 0); z += 1.8 }
        og = listOf(Adim(48.0, .62, { p.l != 0 }, "<>", "Sola ya da sağa kaydır"), Adim(86.0, .42, { p.vy > 0 }, "^", "Yukarı kaydır, zıpla"), Adim(126.0, .4, { p.yuv > 0 }, "_", "Aşağı kaydır,|altından yuvarlan"),
            Adim(160.0, 1.5, { pz > 160 }, "", "Rampadan çık,|balyaların üstünde koş", false), Adim(204.0, 1.6, { p.kay > 0 || pz > 204 }, "", "Çift dokun: kaykay|bir çarpmayı siler", false))
        ogi = 0; ur.z = 214.0; ur.l = 0; ur.asama = 2; if (ky.kay < 3) ky.kay = 3
    }
    // ----- sonsuz koşu: ısınma, alıştırma, ödül, sonra kalıplar ve aralarında mola -----
    private var setNo = 0; private var gMaske = 0; private val gBanka = DoubleArray(3); private val dizi = HashMap<Int, Int>()
    val kelime get() = Dunya.KELIME[(ky.hg / 10000 * 372 + ky.hg / 100 % 100 * 31 + ky.hg % 100) % Dunya.KELIME.size]
    /** kelimenin bulunan harfleri; bulunmayanlar kısa çizgi */ fun kelimeDurum() = kelime.mapIndexed { i, c -> if (ky.hb shr i and 1 == 1) c else '-' }.joinToString(" ")
    val kelimeTamam get() = ky.hb == (1 shl kelime.length) - 1
    private fun sonsuzSira() {
        val z = ur.z; val v = hizZ(z); val d = dif(z)
        when {
            ur.asama == 0 -> { ur.asama = 1; mola(v * 3.2, 0) }
            ur.asama == 1 -> { ur.asama = 2; kalip(0); mola(v * 2.4, 2) }
            // alt dünyadan çıkış noktası boş olsun
            ur.bz > 0 && z > ur.bz - v * 5.2 -> { mola(ur.bz + v * 1.7 - z, 0); ur.bz = 0.0 }
            ur.kn >= ur.mola -> {
                ur.kn = 0; ur.mola = 3 + yol.nextInt(3)
                if (ur.bz == 0.0 && z > ur.mk) {
                    if (ur.cv.isEmpty()) ur.cv.addAll("mxgu".toList().shuffled(Random(yol.nextLong())))
                    mola(v * 1.2, 0); ur.m = ur.cv.removeAt(0); ur.n = if (ur.m == 'm') 12 else 9; ur.a = 0; ur.s = 0; ur.dv = false; ur.z0 = ur.z; ur.mk = ur.z + 1000 + r() * 250
                } else if (ur.bz == 0.0 && z > ur.bo) gecit(v) else mola(v * (1.9 - .5 * d), 1)
            }
            else -> { ur.kn++; val q = r(); kalip(if (z < 330) 1 else if (z < 850) (if (q < .45) 1 else 2) else if (q < .16) 1 else if (q < .58 - .2 * d) 2 else 3) }
        }
    }
    private fun kalip(zor: Int) {
        val v = hizZ(ur.z); val U = v * kar(.41, .35, dif(ur.z)); val aday = Yol.K.indices.filter { Yol.K[it].zor == zor && it !in ur.sonK }; val n = aday[yol.nextInt(aday.size)]; ur.sonK.add(n); if (ur.sonK.size > 4) ur.sonK.removeFirst()
        val ters = yol.nextBoolean(); val r = listOf("...", "...") + Yol.K[n].r.map { if (ters) it.reversed() else it }; val y = Yol.coz(r, ur.l, yol); if (y.isEmpty()) return
        val B = Dunya.D[bio(ur.z)]; fun zz(i: Int) = ur.z + (i + .5) * U
        for (l in 0..2) {
            var i = 0
            while (i < r.size) {
                val c = r[i][l]
                if (c in "TRM") { var j = i; while (j + 1 < r.size && r[j + 1][l] in "TM" && r[j + 1][l] != 'R' && (c == 'M') == (r[j + 1][l] == 'M')) j++; val b = ur.z + i * U; val yy = max(3.0, floor((j - i + 1) * U / 2)); koy(Tur.BALYA, l - 1.0, b + yy, 0) { this.d = yy; rampa = c == 'R'; if (c == 'M') k = .55 }; i = j + 1; continue }
                i++
            }
        }
        for (i in r.indices) { val q = r[i]; val z = zz(i)
            if (q == "___" && yol.nextBoolean()) { koy(Tur.FERMUAR, 0.0, z, 0); continue }
            for (l in 0..2) when (q[l]) { '#' -> koy(B.uzun[yol.nextInt(B.uzun.size)], l - 1.0, z, 0); '_' -> koy(B.kisa[yol.nextInt(B.kisa.size)], l - 1.0, z, 0); '^' -> koy(Tur.CAMASIR, l - 1.0, z, 0); '=' -> koy(Tur.CITA, l - 1.0, z, 0) }
        }
        diz(ur.z, U, r, y, v); ur.z += r.size * U; ur.l = y.last()[0]; ur.s = 0; ur.a = 0
        izle?.let { f -> y.forEachIndexed { i, q -> f(ur.z - r.size * U + (i + .5) * U, q[0], 0, q[2], if (q[1] == 1) 'r' else 'k') } }
    }
    /** boncuklar, güçler ve harfler güvenli yolun üstüne dizilir */
    private fun diz(z0: Double, U: Double, r: List<String>, y: List<IntArray>, v: Double) {
        val ara = max(1.75, v * .085); val h = v * kar(.64, .55, dif(z0)) * .46; var i = if (r() < .75) 0 else 2; val n = y.size
        while (i < n - 1) {
            val son = min(n - 1, i + 3 + yol.nextInt(4)); val b = z0 + (i + .5) * U; val e = z0 + (son + .5) * U; val ad = ((e - b) / ara).toInt(); val gr = ++ur.gr; var k = 0; val ozel = if (b > ur.gu) 1 else if (!kelimeTamam && b > ur.hf) 2 else 0
            for (j in 0 until ad) {
                val z = b + j * ara; val f = (z - z0) / U - .5; val q = kis(floor(f).toInt(), 0, n - 2); val t = f - q; val a = y[q]; val c = y[q + 1]; val x = kar(a[0].toDouble(), c[0].toDouble(), yum(.25, .7, t)) * LW
                fun kat(m: Int): Double { val w = y[m]; return if (w[1] == 0) 0.0 else if (r[m][w[0] + 1] == 'R') 1.9 * kis((z - (z0 + m * U)) / RAMPA) else 1.9 }
                var g = kat(if (t < .5) q else q + 1) + .7
                for (m in q..q + 1) if (y[m][2] == 1) { val u = abs(z - (z0 + (m + .5) * U)); if (u < h) g = max(g, .7 + 2.05 * (1 - (u / h) * (u / h))) } else if (y[m][2] == 3 && abs(z - (z0 + (m + .5) * U)) < 2) g = .5
                if (ozel > 0 && j == ad / 2) {
                    if (ozel == 1) { ur.gu = z + 230 + r() * 120; esya(listOf(Es.MIKNATIS, Es.DEV, Es.SIRMA, Es.HALI, Es.YAY, Es.MIKNATIS, Es.KAYKAY)[yol.nextInt(7)], x, g + .3, z, 0) }
                    else { ur.hf = z + 210 + r() * 90; harfKoy(x, g + .4, z, 0) }
                    continue
                }
                esya(Es.BONCUK, x, g, z, 0); it.last().gr = gr; k++
            }
            if (k > 3) dizi[gr] = k; i = son + 1 + yol.nextInt(2)
        }
    }
    private fun harfKoy(x: Double, y: Double, z: Double, s: Int) { val yok = kelime.indices.filter { ky.hb shr it and 1 == 0 && this.it.none { e -> e.m == Es.HARF && !e.al && e.n.toInt() == it } }; if (yok.isEmpty()) return; esya(Es.HARF, x, y, z, s); it.last().n = yok.first().toDouble() }
    /** nefes payı. tip 0 boş yol, 1 boncuk yılanı ve bazen sandık, 2 ilk ödül */
    private fun mola(boy: Double, tip: Int) {
        val v = hizZ(ur.z); val z0 = ur.z + (if (tip == 0) v * .5 else 2.0); val z1 = ur.z + boy; val ara = max(1.75, v * .085); val gr = ++ur.gr; var k = 0; var z = z0; val hedef = if (ur.l != 0) 0 else yan(); var l = ur.l
        while (z < z1 - 1) { val t = (z - z0) / (z1 - z0); val x = kar(ur.l.toDouble(), hedef.toDouble(), .5 - .5 * cos(t * PI)) * LW; if (tip == 2 && abs(z - (z0 + z1) / 2) < ara * .6 && ur.gu < 9e8) { esya(sec2(), x, 1.0, z, 0); ur.gu = z + 230 } else { esya(Es.BONCUK, x, .7, z, 0); it.last().gr = gr; k++ }; z += ara }
        if (k > 3) dizi[gr] = k; l = hedef
        if (tip == 1 && r() < .4) esya(Es.SANDIK, (if (hedef == 0) yan() else 0) * LW, 0.0, z1 - 2, 0)
        ur.z = z1; ur.l = l; ur.s = 0; ur.a = 0; izle?.invoke(z1, l, 0, 0, 'n')
    }
    private fun sec2() = listOf(Es.MIKNATIS, Es.SIRMA, Es.YAY)[yol.nextInt(3)]
    /** altın kasnak: içinden geçen, engelsiz ve boncuk dolu alt dünyaya düşer */
    private fun gecit(v: Double) {
        val z = ur.z + v * 1.5; val l = if (r() < .5) ur.l else kis(ur.l + yan(), -1, 1); val z1 = z + v * 10; var e = ur.z + 2; while (e < z - 2) { esya(Es.BONCUK, kar(ur.l.toDouble(), l.toDouble(), yum(ur.z + 2, z - 4, e)) * LW, .7, e, 0); e += 1.8 }
        esya(Es.GECIT, l * LW, 0.0, z, 0); it.last().n = z1; ur.bz = z1; ur.bo = z1 + 520 + r() * 250; ur.z = z + v * .5
        // üç şeritte süzülen boncuk akını
        e = z + v * .9; var a = l.toDouble(); var b = l; var n = 0; val ara = max(1.5, v * .068); while (e < z1 - v * .5) { if (n % 10 == 0) { a = b.toDouble(); b = if (b != 0) 0 else yan() }; val x = kar(a, b.toDouble(), yum(.35, 1.0, n % 10 / 10.0)); val zi = n % 20 in 6..9; val h = if (zi) .7 + 1.7 * sin((n % 20 - 5.5) / 4 * PI) else .7
            esya(Es.BONCUK, x * LW, h, e, 1); if (n % 20 >= 12) for (q in -1..1) if (abs(q - x) > .8) esya(Es.BONCUK, q * LW, .7, e, 1); n++; e += ara }
        esya(Es.SANDIK, b * LW, 0.0, z1 - v * .35, 1); if (!kelimeTamam && r() < .5) harfKoy(0.0, 1.0, (z + z1) / 2, 1)
        izle?.invoke(ur.z, l, 0, 0, 'n'); ur.l = l; ur.s = 0; ur.a = 0
    }
    private fun r() = yol.nextDouble()
    private fun yan() = if (yol.nextBoolean()) 1 else -1
    private fun sira() {
        if (sonsuz && !(ur.n > 0 && ur.m in "mxgu")) { sonsuzSira(); return }
        val d = dif(ur.z); val v = hizZ(ur.z); val q = min(1.0, .35 + ur.z / 700); var a = 0; var dv = false; var l = ur.l; var s = ur.s
        val uzunGece = s == 1 && ur.z - ur.gz > v * 5.2
        if (--ur.n < 0) {
            val r = r()
            if (ur.z > ur.mk) { // her boss sırayla gelir, sıra her koşuda karışır
                if (ur.cv.isEmpty()) ur.cv.addAll("mcxgu".toList().shuffled(Random(yol.nextLong())))
                ur.m = ur.cv.removeAt(0); ur.n = if (ur.m == 'm') 13 else 11; ur.kac++; ur.mk = ur.z + 760 }
            else if (s == 0 && ur.a == 0 && ur.z > 130 && r < .27) { balyalar(v, d); return }
            else { ur.m = if (ur.z < 200 || r < .55 || s == 1 && r >= .74) 'k' else if (r < .74) 'd' else if (r < .86) 's' else 'h'; ur.n = if (ur.m == 'k') 5 + yol.nextInt(4) else 3 + yol.nextInt(3) }
            ur.z0 = ur.z
        }
        val m = ur.m; val z = ur.z + v * (when (m) { 'm' -> .86; 'c', 'u' -> if (ur.dv) 1.25 else .98; 'x' -> 1.04; 'g' -> .96; else -> max(kar(1.2, .7, d), if (ur.dv) 1.3 else 0.0) }); val B = Dunya.D[bio(z)]; val r = r()
        when (m) {
            'k' -> { if (uzunGece || r < .26 && ur.z > 110) { s = s xor 1; dv = r() < .8 } else if (r < .54) a = 1 else if (r < .64) a = 2; if (r() < .62) l = kis(l + yan(), -1, 1) }
            'd' -> { s = s xor 1; dv = true; if (r() < .3) l = kis(l + yan(), -1, 1); if (d > .35 && r() < .2) a = 1 }
            's' -> l = if (l != 0) 0 else yan()
            'h' -> { a = 2; if (r() < .4) l = kis(l + yan(), -1, 1) }
            'm' -> if (r() < .85) l = if (l != 0) 0 else yan()
            'x' -> { if (r < .5) a = 2 else l = if (l != 0) -l else yan(); if (a == 0 && l == 0) l = yan() }
            'g' -> { if (r < .36) a = 1 else l = if (l != 0) 0 else yan() }
            'c', 'u' -> { if (!sonsuz && (uzunGece || r < .46)) { s = s xor 1; dv = true; if (r() < .25) l = kis(l + yan(), -1, 1) } else l = if (l != 0) 0 else yan() }
        }
        if (dv) a = 0; ur.dv = dv
        if (ur.s == 0 && s == 1) ur.gz = z
        if (m == 'd' && ur.n == 0) ds.add(doubleArrayOf(ur.z0, z))
        if (m == 'm') {
            if (mk.z == 0.0 || ur.n == 12) { mk.z = z; mk.son = 0.0 }
            (-1..1).filter { it != l && (it == ur.l || r() < .35 + .4 * d) }.forEachIndexed { n, i -> mk.q.add(koy(Tur.HALKA, i.toDouble(), z + n * .01, 2) { yok = true; sira = n }) }
            if (ur.n == 0) mk.son = z
        } else if (m == 'x') {
            if (bs.z == 0.0) { bs.z = z; bs.tur = 'x' }
            val e = Engel(Tur.DELIK, if (a == 2) 0.0 else -l * LW * .685, z, 2, 0.0, Rk.BE); e.w = if (a == 2) 3.75 else 2.4; e.d = (if (a == 2) kis(v * .27, 3.6, 7.0) else kis(v * .3, 4.0, 8.0)) / 2; e.yok = true; ob.add(e)
            if (ur.n == 0) bs.son = z
        } else if (m == 'g') {
            if (bs.z == 0.0) { bs.z = z; bs.tur = 'g' }
            for (i in -1..1) if (a == 1) koy(Tur.KOZA, i.toDouble(), z, 2) { k = .35; yok = true } else if (i != l && (i == ur.l || r() < .4 + .4 * d)) koy(if (r() < .6) Tur.KOZA else Tur.GUVE, i.toDouble(), z, 2) { if (this.m == Tur.KOZA) k = .35; yok = true }
            if (ur.n == 0) bs.son = z
        } else if (m == 'u') {
            if (bs.z == 0.0) { bs.z = z; bs.tur = 'u' }
            if (dv) koy(Tur.DEVBUHAR, 0.0, z, s xor 1) { ok = true } else for (i in -1..1) if (i != l && (i == ur.l || r() < .35 + .4 * d)) koy(Tur.BUHAR, i.toDouble(), z, s)
            if (ur.n == 0) bs.son = z
        } else if (m == 'c') {
            if (ur.n == 10) { kd.z = z; kd.son = 0.0 }
            if (dv) koy(Tur.DEVPATI, 0.0, z, s xor 1) { ok = true } else for (i in -1..1) if (i != l && (i == ur.l || r() < .3 + .4 * d)) koy(Tur.PATI, i.toDouble(), z, s)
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
        val ip = z > ur.ip && !boss; val gu = z > ur.gu && !boss
        if (r() < .68 || ip || gu) {
            val n = ((z - ur.z) / 1.8).toInt()
            for (i in 0 until n) {
                val e = ur.z + .9 + i * 1.8; val t = (e - ur.z) / (z - ur.z); val k = if (t < .45) ur.s else s; if (ur.s != s && abs(t - .45) < .07) continue
                val x = kar(ur.l.toDouble(), l.toDouble(), yum(.3, .62, t)) * LW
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
                koy(Tur.BALYA, i.toDouble(), (on + son) / 2, 0) { this.d = boy / 2.0; rampa = q < .56; if (!rampa && ur.z > 380 && r() < .55) k = .55 }; if (q < .56) ust = i
            }
            val h = Tur.BALYA.h; var e = ur.z + 2.0
            while (e < son - 1) {
                val t = yum(ur.z + 2, on - 1.5, e); if (ust != 9) { val y = if (e < on) 0.0 else h * min(1.0, (e - on) / RAMPA); esya(Es.BONCUK, kar(ur.l.toDouble(), ust.toDouble(), t) * LW, y + .7, e, 0) }
                else esya(Es.BONCUK, kar(ur.l.toDouble(), l.toDouble(), t) * LW, .7, e, 0); e += 1.8 }
            val g = yol.nextInt(3) - 1; e = on; while (e < son) { esya(Es.BONCUK, g * LW, .7, e, 1); e += 1.8 }
            if (on > ur.sn) sandik(son - 3, g, 1)
            val tren = ob.any { it.k > .5 && it.m == Tur.BALYA && it.z > on }; val pay = if (tren) 14.0 else 0.0; e = son + 1; while (tren && e < son + pay - 1) { esya(Es.BONCUK, l * LW, .7, e, 0); e += 1.8 }
            izle?.invoke(on, l, 0, 0, 'v'); izle?.invoke(son, l, 0, 0, 'v'); ur.z = son + pay; ur.l = l; ur.s = 0; ur.a = 0; ur.m = 'k'; ur.n = 1
        }
    }
    /** denemeler için: üretilen güvenli yolu bildirir */
    var izle: ((Double, Int, Int, Int, Char) -> Unit)? = null

    // ----- hareketler ve kurallar -----
    private fun tit(vararg n: Long) { if (ky.titre) titresim(n) }
    fun sac(n: Int, x: Double, y: Double, z: Double, g: Double, m: Int, c: () -> Renk) { repeat(n) { fx.add(Parca(m, x, y, z, rast(-g, g), rast(g * .4, g * 1.5), rast(-g * .4, g) + hz * .7, rast(6.0), rast(-9.0, 9.0), rast(.5, 1.1), c(), rast(.6, 1.3))) } }
    private fun onunde(sn: Double) = ob.any { o -> !o.yok && o.ez == null && o.m != Tur.DELIK && o.m != Tur.BALYA && (o.s == p.s || o.s == 2) && o.h > p.y && abs(o.x - p.x) < o.w + .3 && o.z - pz > -.2 && o.z - pz < hz * sn }
    private fun tamam(t: String, n: Int) { if (n == 50) S.p++; p.kb += if (n > 30) 6 else 3; S.pu += n * kat(); ses.tam(); bildir(t + " +" + n * kat()) }
    private fun zipla() { val b = if (p.yay > 0) 4.3 else 2.3; val t = if (p.yay > 0) .82 else kar(.64, .55, dif(pz)); p.g = 8 * b / t / t; p.vy = 4 * b / t; p.yuv = 0.0; S.art('z'); if (p.yay > 0) ses.yay(); p.y = max(p.y, p.zem + .03); p.sq = -.35; ses.zipla(); sac(3, p.x, .1, pz, 2.0, 1) { Rk.YU } }
    private fun yuvarlan() { p.yuv = kar(.74, .6, dif(pz)); p.sq = .3; S.art('y'); ses.yuvarla(); sac(3, p.x, p.zem + .1, pz, 2.0, 1) { Rk.YU } }
    private fun kaykay() { if (!sonsuz || p.kay > 0 || ky.kay <= 0 || p.hal > 0) return; ky.kay--; kaydet(); kaykayBin() }
    private fun kaykayBin() { p.kay = sure(5); S.art('k'); ses.kaykay(); tit(20); sac(14, p.x, .3 + p.y, pz, 5.0, 0) { sec(ipRenk) }; bildir("Kaykay!") }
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
            'l', 'r' -> { val n = kis(p.l + (if (a == 'l') -1 else 1), -1, 1); if (n != p.l) { if (p.big <= 0 && p.halR < .1 && og == null && onunde(.24)) { tamam("Kıl payı", 20); S.art('u') }; p.l = n; ses.serit(n) } }
            'u' -> if (p.halR < .1) { if (p.yerde && !p.dus) zipla() else p.buf = sr }
            'k' -> kaykay()
            'd' -> if (p.halR < .1 && sonsuz) { if (!p.yerde) { p.vy = -34.0; p.dv = true } else if (!p.dus) yuvarlan() } else if (p.halR < .1) { if (!p.yerde) { p.vy = -34.0; p.dv = true } else if (!p.dus) dal() }
        }
    }
    private fun carp(o: Engel?, n: Double, yan: Boolean = false) {
        if (p.inv > 0 || p.olu > 0) return
        if (og != null) { p.inv = 1.0; ss = .3; ses.carp(); return }
        if (p.kay > 0) { p.kay = 0.0; p.inv = 1.8; ss = .7; tit(40); ses.carp(); if (o != null) ezil(o); sac(20, p.x, .6 + p.y, pz, 8.0, 0) { sec(Rk.RE) }; bildir("Kaykay kurtardı!"); return }
        // alçak engele çarpan ölmez, tökezler
        val yan = yan || sonsuz && o != null && o.h < 1.05
        S.tt = 0.0; p.kb = 0; ss = 1.0; tit(60); p.inv = 1.35; ol.add(intArrayOf(p.l, p.s, 1, bio(pz)))
        if (o != null) ezil(o)
        if (p.kal > 0 && o != null) { p.kal--; ses.nazar(); bildir("Nazar çatladı!"); sac(16, p.x, 1.3, pz, 7.0, 2) { sec(NZ) }; p.inv = 1.0; return }
        ses.carp()
        if (o?.m == Tur.GUVE) bildir("Güve ipini kemirdi"); if (o?.m == Tur.BUHAR || o?.m == Tur.DEVBUHAR) bildir("Buhar yaktı!"); if (o?.m == Tur.PATI || o?.m == Tur.DEVPATI) { bildir("Kedi yakaladı!"); ses.miyav(1.35) }
        if (sonsuz) { if (yan && p.kov <= 0) { p.kov = KOVMA; bildir("Kedi yetişti!"); ses.miyav(1.1) } else { p.yaka = yan || p.kov > 0; olum() } }
        else p.ip -= n
        p.yv = if (yan) .45 else .75; sac(16, p.x, 1.0, pz, 7.0, 0) { sec(ipRenk) }; vig[0] = .7; vig[1] = .1; vig[2] = .1; vig[3] = .75
        if (p.ip <= 0 && p.olu == 0.0) olum()
    }
    private fun ezil(o: Engel) { if (o.m == Tur.BALYA) return; if (o.m != Tur.PATI && o.m != Tur.DEVPATI && o.m != Tur.BUHAR && o.m != Tur.DEVBUHAR) o.ez = Savrul(rast(-7.0, 7.0) + (o.x - p.x) * 4, rast(7.0, 12.0), hz * 1.25 + rast(4.0), rast(-9.0, 9.0)) else o.yok = true }
    private fun olum() { p.neden = if (p.yaka) 3 else if (p.dus || p.y < -1) 2 else if (p.inv > 1.3) 1 else 0; if (!sonsuz) p.ip = 0.0; p.olu = .001; p.big = 0.0; p.mag = 0.0; p.x2 = 0.0; p.kal = 0; p.hal = 0.0; ses.dusus(p.neden); tit(0, 40, 60, 120); zm = .45 }

    private fun guncelle(gt: Double) {
        val kos = st == St.KOS; var hedef = 1.0
        og?.let { l ->
            if (!kos) return@let
            val o = l.getOrNull(ogi)
            if (o != null) {
                val u = o.z - pz
                if (o.kosul()) { ogi++; ipucu() } else if (u < hz * o.sn + 1.2) { if (!o.yavas) { if (!p.gd) { p.gd = true; p.ip = 48.0 } } else hedef = .04; ipucu(o.t, o.ok) } else if (u < hz * (o.sn + .8)) ipucu(o.t, o.ok)
            } else if (pz > 207) { og = null; if (sonsuz) ky.yo = true else ky.o = true; kaydet(); ipucu(); bildir("Artık hazırsın!") }
        }
        if (p.olu > 0) hedef = if (p.olu < .5) .4 else 1.0
        zm += (hedef - zm) * (1 - exp(-gt * (if (hedef < .1) 16 else 9))); val dt = gt * zm; sr += dt
        if (kos) { val h = if (p.olu > 0) 0.0 else hizZ(pz) * (if (p.big > 0) 1.35 else if (p.hal > 0) 1.2 else 1.0) * (1 - p.yv * .55); p.yv = max(0.0, p.yv - dt * .85); hz += (h - hz) * (1 - exp(-dt * (if (p.olu > 0) 5 else 4))); pz += hz * dt }
        val v = hz
        // süreler
        p.inv -= dt; p.dal = max(0.0, p.dal - dt); if (p.big > 0) { p.big -= dt; if (p.big <= 0) { p.inv = 1.2; ses.kon() } }; p.mag = max(0.0, p.mag - dt); p.x2 = max(0.0, p.x2 - dt); p.yuv = max(0.0, p.yuv - dt); p.yuvR += ((if (p.yuv > 0) 1 else 0) - p.yuvR) * (1 - exp(-dt * 22)); if (og == null || !sonsuz) p.yay = max(0.0, p.yay - dt); p.kay = max(0.0, p.kay - dt)
        if (kos && p.olu == 0.0) { val e = listOf(p.mag, p.big, p.x2, p.hal, p.yay, p.kay).filter { it > 0 && it < 3 }.minOrNull(); val n = if (e == null) 0 else ceil(e).toInt(); if (n != sonSn) { sonSn = n; if (n > 0) ses.saat() } }
        if (p.hal > 0) { p.hal = max(0.0, p.hal - dt); p.halR = min(1.0, p.halR + dt * 1.9) } else if (p.halR > 0) { p.halR -= dt * 1.7; p.inv = max(p.inv, .9); if (p.halR <= 0) { p.halR = 0.0; p.sq = .4; ses.kon(); sac(5, p.x, .1, pz, 3.0, 1) { Rk.YU } } }
        p.kovR += ((if (p.kov > 0 || p.yaka && p.olu > 0) 1 else 0) - p.kovR) * (1 - exp(-dt * (if (p.kov > 0 || p.yaka) 5.0 else .9)))
        p.kedR += ((if (sonsuz && kos && (og == null && p.s == 0 && !p.dus && (p.kov > 0 || pz < 46) || p.yaka)) 1 else 0) - p.kedR) * (1 - exp(-dt * (if (p.s == 1) 7.0 else 2.6)))
        if (kos && p.olu == 0.0) {
            if (p.kov > 0) { p.kov -= dt; if (p.s == 1) { p.kov = 0.0; S.c++; tamam("Kediyi atlattın", 100) } else if (p.kov <= 0) bildir("Kedi yoruldu") }
            // ay: alt dünyada azalır, üstte dolar
            if (sonsuz) { p.ay = if (p.s == 1) kis((p.bE - pz) / max(1.0, p.bE - p.bS)) else 1.0; if (p.s == 1 && pz >= p.bE && p.dal == 0.0) { p.dt = -9.0; dal(); p.inv = max(p.inv, 1.25); bildir("Üst dünya") } }
            else if (og == null) { if (p.s == 1 && p.halR < .1) p.ay = max(0.0, p.ay - dt / AY) else p.ay = min(1.0, p.ay + dt / 4.5)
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
        olaylar(dt, kos, v)
        while (kos && ur.z < pz + 150) sira()
        if (kos && p.olu == 0.0 && pz > olZ) { olZ = pz + 14; ol.add(intArrayOf(p.l, p.s, 0, bio(pz))) }
        if (kos && bio(pz) != biT) { biT = bio(pz); bildir(Dunya.D[biT].ad) }
        if (kos && p.kz > 200 && !p.rk && !gunluk && pz > p.kz) { p.rk = true; bildir("Yeni rekor mesafe!"); ses.rekor(); sac(26, p.x, 2.4, pz + 3, 9.0, 0) { sec(Rk.RE) } }
        if (kos && ds.isNotEmpty() && pz > ds.first()[1] + 1) { val d = ds.removeFirst(); if (S.tt > d[1] - d[0] + 4) tamam("Dikiş tamam", 100) }
        if (kos && (sr * 3).toInt() != p.gs) { p.gs = (sr * 3).toInt(); gorevBak() }
        if (kos && og == null && !ky.d) { val o = ob.find { it.m == Tur.DELIK && !it.yok && it.z + it.d > pz }; if (o != null && o.z - o.d - pz < hz * 1.2) { p.di = true; ipucu("Yırtık!|Üstünden zıpla", "^") } else if (p.di) { ky.d = true; kaydet(); ipucu() } }
        if (kos && og == null && ky.dl < 3 && p.olu == 0.0) {
            val o = ob.find { it.ok && it.s == p.s && it.ez == null && it.z > pz && it.z - pz < hz * 1.5 }
            if (o != null) { if (!dalIp) { dalIp = true; ipucu("Buradan atlanmaz.|Aşağı kaydır, " + (if (p.s == 0) "alt dünyaya dal" else "üst dünyaya çık"), "_") } } else if (dalIp) { dalIp = false; ky.dl++; kaydet(); ipucu() }
        }
        if (st == St.MENU && sr - p.dt > 8) dal(true)
        if (p.olu > 0) { p.olu += gt; if (p.olu > 1.75 && kos) bitir() }
        ss = max(0.0, ss - gt * 2.6); vig[3] = max(0.0, vig[3] - gt * 1.4); dalKam = max(0.0, dalKam - gt * 2.5)
    }
    // ----- görev setleri: üçü bitince kalıcı çarpan bir artar -----
    private fun ilerleme(i: Int, g: Gorev) = S.al(g.k) + (if (g.top) (if (setNo == ky.set) ky.gi[i] else 0.0) - gBanka[i] else 0.0)
    fun gorevler() = (0..2).map { i -> val g = Gorev(setNo, i); val b = gMaske shr i and 1 == 1; GorevD(g.t, if (b) g.n.toDouble() else min(g.n.toDouble(), floor(ilerleme(i, g))), g.n, b) }
    val gorevSet get() = setNo + 1
    private fun gorevBak() {
        if (gMaske == 7) return
        for (i in 0..2) { val g = Gorev(setNo, i); if (gMaske shr i and 1 == 0 && ilerleme(i, g) >= g.n) { gMaske = gMaske or (1 shl i); ky.gm = gMaske; ky.p += 60; ses.rekor(); bildir("Görev tamam +60") } }
        if (gMaske == 7) { ky.set++; ky.gm = 0; ky.gi.fill(0.0); ky.kay++; ky.p += 200; kaydet(); sac(30, p.x, 2.4, pz + 3, 9.0, 0) { sec(Rk.RE) }; bildir("Set tamam! Çarpan x" + ky.cr) }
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
                else { p.y = p.zem; p.vy = 0.0; p.sq = .4; ses.kon(); sac(4, p.x, p.zem + .1, pz, 2.4, 1) { Rk.YU }; if (p.dv) { if (sonsuz) yuvarlan() else dal() } else if (sr - p.buf < .2) zipla(); p.dv = false }
            }
        } else if (dl2 && p.big <= 0 && p.inv < .1 && p.dal == 0.0) { p.dus = true; p.vy = -7.0; p.g = 40.0 }
        val m = v * dt; S.d = pz; S.pu += m * kat(); S.tt += m; S.t = max(S.t, S.tt)
        if (!sonsuz && og == null && p.big <= 0 && p.hal <= 0) { p.ip -= dt * (1.1 + 1.2 * dif(pz) + pz / 9e3) * (1 - .09 * ky.g[0]); if (p.ip <= 0) olum() }
        if (!uc) for (o in ob) {
            if (o.yok || o.ez != null || o.m == Tur.DELIK || o.m == Tur.BALYA) continue
            if (o.s != 2 && o.s != p.s || p.dal > .12) continue
            val u = o.z + o.k * kis(o.z - pz, 0.0, 30.0) - pz
            if (abs(u) < o.d + .34) {
                val x = abs(o.x - p.x)
                if (p.big > 0) { if (x < o.w + 1) { ezil(o); S.k++; S.pu += 25 * kat(); p.kb += 2; ss = .45; ses.ez(); sac(9, o.x, 1.0, o.z, 8.0, 0) { o.c }; tit(15) } }
                else if (x < o.w + .34 && p.y < o.h - .18 && p.inv <= 0 && !(p.yuv > 0 && o.m.alt > 0 && p.y - p.zem < .2)) { val y = x > o.w * .55 && abs(p.l * LW - p.x) > .5; carp(o, if (y) 18.0 else 34.0, y) }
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
            if (o.m != Tur.BALYA || o.s != p.s || abs(o.yeri(pz) - pz) > o.d + .2 || abs(o.x - p.x) > o.w + .25) continue
            val h = if (o.rampa) o.h * kis((pz - o.z + o.d) / RAMPA, 0.0, 1.0) else o.h
            if (p.y >= h - .5) { zem = max(zem, h); if (sonsuz && !p.ust && p.y < h + .1) { p.ust = true; S.art('r') }; continue }
            if (abs(p.l * LW - o.x) < .5 && abs(p.l * LW - p.x) > .5 && p.dal == 0.0 && p.big <= 0) { p.l = kis(p.l + (if (o.x > p.x) -1 else 1), -1, 1); if (p.inv <= 0) carp(o, 14.0, true); continue }
            if (abs(p.l * LW - o.x) >= .5 && abs(o.x - p.x) > .5) continue
            if (p.big <= 0 && p.inv <= 0 && p.dal == 0.0) carp(o, 34.0)
            if (p.olu == 0.0) { p.y = h; p.vy = 0.0; zem = max(zem, h) }
        }
        p.zem = zem; if (zem == 0.0) p.ust = false
        if (p.vy == 0.0 && !p.dus && (p.y < zem || zem > 0 && once > 0 && p.y - zem < .3)) p.y = zem
    }
    private fun olaylar(dt: Double, kos: Boolean, v: Double) {
        // dikiş makinesi: iğne şeritlere ilmek atar
        if (mk.z > 0 && pz + 75 > mk.z && kos) {
            val mz = pz + 30; mk.a += ((if (mk.son > 0 && mz > mk.son + 2) 0 else 1) - mk.a) * (1 - exp(-dt * 3.2))
            if (mk.n == 0) { mk.n = 1; bildir("Dikiş makinesi! İğneden kaç") }
            val q = mk.q.firstOrNull()
            if (q != null) {
                mk.x += (q.x - mk.x) * (1 - exp(-dt * 17)); val u = (q.z - (1 - q.sira) * 2.4) - mz; mk.y += ((if (u < v * .07) -.25 else 2.6) - mk.y) * (1 - exp(-dt * 30))
                if (u <= 0) { mk.q.removeAt(0); q.yok = false; q.dogum = sr; mk.y = -.3; ses.igne(q.x); ss = max(ss, .18); sac(5, q.x, .2, q.z, 4.0, 0) { Rk.KI }; tit(8) }
            } else mk.y += (2.6 - mk.y) * (1 - exp(-dt * 9))
            if (mk.son > 0 && pz > mk.son + 3) { val e = mk; mk = Olay(); mk.a = e.a; mk.x = e.x; S.m++; odul("Makineyi atlattın +") }
        } else mk.a += (0 - mk.a) * (1 - exp(-dt * 3))
        // makas yolu keser, kraliçe koza bırakır, ütü buhar püskürtür
        bs.t += dt
        if (bs.z > 0 && pz + 95 > bs.z && kos) {
            bs.a += ((if (bs.son > 0 && pz > bs.son - 6) 0 else 1) - bs.a) * (1 - exp(-dt * 2.6))
            if (bs.n == 0) { bs.n = 1; when (bs.tur) { 'x' -> { bildir("Dev makas! Kesikten atla"); ses.makas(0.0) }; 'g' -> { bildir("Güve kraliçesi! Kozalardan kaç"); ses.kanat() }; else -> { bildir("Kızgın ütü! Buhardan kaç"); ses.buhar(0.0, true) } } }
            val ileri = if (bs.tur == 'x') 34.0 else if (bs.tur == 'g') 42.0 else 27.0; var hx = bs.x; var yakin = 1e9
            for (o in ob) {
                val bz = o.z + o.k * kis(o.z - pz, 0.0, 30.0) - pz; val benim = when (bs.tur) { 'x' -> o.m == Tur.DELIK && o.yok; 'g' -> o.yok && (o.m == Tur.KOZA || o.m == Tur.GUVE); else -> (o.m == Tur.BUHAR || o.m == Tur.DEVBUHAR) && o.dogum < 0 && o.s == p.s }
                if (!benim || o.ez != null || bz < 0) continue
                if (bz < yakin) { yakin = bz; hx = o.x }
                if (bz < ileri) { o.yok = false; o.dogum = sr; bs.t = 0.0
                    when (bs.tur) { 'x' -> { ses.makas(o.x * .3); ses.ez(); ss = max(ss, .3); tit(14); sac(12, o.x, .3, o.z, 6.0, 0) { sec(Rk.RE) } }; 'g' -> { ses.koza(o.x) }; else -> { ses.buhar(o.x, o.m == Tur.DEVBUHAR); ss = max(ss, .16); tit(8) } } }
            }
            bs.x += (hx - bs.x) * (1 - exp(-dt * 9))
            if (bs.son > 0 && pz > bs.son + 4) { val e = bs; bs = Olay(); bs.tur = e.tur; bs.a = e.a; bs.x = e.x; odul(when (e.tur) { 'x' -> "Makas köreldi +"; 'g' -> "Kraliçe kaçtı +"; else -> "Ütü soğudu +" }) }
        } else bs.a += (0 - bs.a) * (1 - exp(-dt * 2.5))
        // üst çubuk
        val e = if (mk.z > 0 && mk.a > .4) mk else if (kd.z > 0 && kd.a > .4) kd else if (bs.z > 0 && bs.a > .4) bs else null
        if (e != null && kos) { bosAd = if (e === mk) "Dikiş makinesi" else if (e === kd) "Dev kedi" else when (bs.tur) { 'x' -> "Dev makas"; 'g' -> "Güve kraliçesi"; else -> "Kızgın ütü" }; if (bosS != e.z) { bosS = e.z; bosE = e.z + v * 12 }; if (e.son > 0) bosE = e.son } else bosAd = ""
        // kedi: patiler yukarıdan iner
        if (kd.z > 0 && pz + 95 > kd.z && kos) {
            kd.a += ((if (kd.son > 0 && pz > kd.son - 8) 0 else 1) - kd.a) * (1 - exp(-dt * 2.4)); kd.x += (p.x * 1.3 - kd.x) * (1 - exp(-dt * 2))
            if (kd.n == 0) { kd.n = 1; bildir("Kedi geldi! Patilerden kaç"); ses.miyav(1.0) }
            for (o in ob) if ((o.m == Tur.PATI || o.m == Tur.DEVPATI) && o.dogum < 0 && o.z - pz < 28) { o.dogum = sr; if (o.s == p.s) { ses.pati(o.x, o.m == Tur.DEVPATI); ss = max(ss, if (o.m == Tur.DEVPATI) .42 else .2); tit(if (o.m == Tur.DEVPATI) 25 else 10); sac(if (o.m == Tur.DEVPATI) 14 else 6, o.x, .2, o.z, 5.0, 1) { Rk.YU } } }
            if (kd.son > 0 && pz > kd.son + 3) { val e = kd; kd = Olay(); kd.a = e.a; kd.x = e.x; S.c++; odul("Kedi sıkılıp gitti +"); ses.miyav(.8) }
        } else kd.a += (0 - kd.a) * (1 - exp(-dt * 2))
    }
    private fun odul(t: String) { S.o++; S.b += 40; S.pu += 300 * kat(); bildir(t + 300 * kat()); ss = .4; tit(30); sac(30, p.x, 2.5, pz + 4, 9.0, 0) { sec(Rk.RE) }; ses.guc(p.s); for (i in 0 until 14) it.add(Esya(Es.BONCUK, (i % 3 - 1) * LW, .7, pz + 16 + i * 1.2, p.s, 0.0)) }
    private fun al(o: Esya) {
        if (o.m == Es.BONCUK) {
            val dg = (if (p.s == 1 && p.halR < .5) 3 else 1); S.b += dg; if (rast(1.0) < .08 * ky.g[6]) S.b++; if (p.halR > .5) S.h++; p.kb++; S.pu += 5 * dg * kat(); if (o.gr > 0) dizi[o.gr]?.let { k -> if (k > 1) dizi[o.gr] = k - 1 else { dizi.remove(o.gr); S.b += 5; S.pu += 50 * kat(); S.art('q'); ses.tam(); sac(10, p.x, p.y + 1.6, pz, 5.0, 2) { Rk.SA } } }; ses.boncuk(p.kb % 15, p.s, o.x); if (rast(1.0) < .6) sac(1, o.x, o.y, o.z, 3.0, 2) { Rk.SA }; return }
        tit(20); sac(12, o.x, 1.0, o.z, 6.0, 0) { sec(ipRenk) }
        if (o.m == Es.IPLIK) { p.ip = min(100.0, p.ip + 24); ses.iplik(p.s); bildir("İplik!"); return }
        if (o.m == Es.GECIT) { p.bS = pz; p.bE = o.n; p.dt = -9.0; S.art('a'); p.kov = 0.0; dal(); bildir("Alt dünya! Boncuk x3"); return }
        if (o.m == Es.HARF) { harfAl(o.n.toInt()); return }
        ses.guc(p.s); if (o.m != Es.SANDIK) S.art('g')
        if (o.m == Es.SANDIK) {
            S.art('s'); if (sonsuz) { ss = .3; sac(24, o.x, 1.0, o.z, 8.0, 2) { Rk.SA }; val r = rast(1.0); if (r < .5) { val n = 40 + 10 * (rast(4.0)).toInt(); S.b += n; bildir("Sandık: $n boncuk") } else if (r < .75) { ky.kay++; bildir("Sandık: bir kaykay") } else al(Esya(sec(listOf(Es.MIKNATIS, Es.SIRMA, Es.YAY, Es.DEV)), o.x, 1.0, o.z, p.s, 0.0)); return }
            ss = .3; sac(24, o.x, 1.0, o.z, 8.0, 2) { Rk.SA }; val r = rast(1.0)
            if (r < .45) { val n = 40 + 10 * (rast(3.0)).toInt(); S.b += n; S.pu += 5 * n * kat(); bildir("Sandık: $n boncuk") }
            else if (r < .65 && !sonsuz && p.ip < 70) { p.ip = min(100.0, p.ip + 45); bildir("Sandık: koca bir ip") }
            else { p.ay = 1.0; al(Esya(sec(listOf(Es.MIKNATIS, Es.NAZAR, Es.SIRMA, Es.DEV)), o.x, 1.0, o.z, p.s, 0.0)) }
            return
        }
        when (o.m) {
            Es.MIKNATIS -> { p.mag = sure(0); bildir("Mıknatıs") }
            Es.NAZAR -> { p.kal = min(2, p.kal + 1); bildir("Nazar boncuğu: bir çarpma bedava") }
            Es.YAY -> { p.yay = sure(4); bildir("Yaylı ayakkabı!") }
            Es.KAYKAY -> { ky.kay++; bildir("Bir kaykay kazandın") }
            Es.DEV -> { p.big = sure(1); p.hal = 0.0; ss = .6; bildir("Dev yumak!") }
            Es.SIRMA -> { p.x2 = sure(2); bildir("Sırma: iki kat puan") }
            Es.HALI -> { p.hal = sure(3); p.big = 0.0; p.inv = max(p.inv, .6); if (p.y > .8) p.halR = max(p.halR, .4); p.y = 0.0; p.vy = 0.0; p.dus = false; bildir("Uçan halı!"); haliBoncuk() }
            else -> {}
        }
    }
    private fun harfAl(i: Int) {
        ky.hb = ky.hb or (1 shl i); ses.iplik(0); S.pu += 50 * kat()
        if (!kelimeTamam) { bildir(kelimeDurum()); kaydet(); return }
        // art arda günlerde ödül büyür
        val dun = java.util.Calendar.getInstance().let { it.add(java.util.Calendar.DAY_OF_MONTH, -1); it.get(java.util.Calendar.YEAR) * 10000 + (it.get(java.util.Calendar.MONTH) + 1) * 100 + it.get(java.util.Calendar.DAY_OF_MONTH) }
        ky.hs = if (ky.hl == dun) ky.hs + 1 else 1; ky.hl = ky.hg; val o = 200 + 150 * min(5, ky.hs); S.b += o; ky.kay++; kaydet(); ses.rekor(); sac(30, p.x, 2.4, pz + 3, 9.0, 0) { sec(Rk.RE) }; bildir("$kelime! +$o boncuk, bir kaykay")
    }
    /** güçlerin tam süresi: 0 mıknatıs, 1 dev yumak, 2 sırma, 3 halı */
    fun sure(i: Int) = if (i == 4) 11.0 else if (i == 5) 30.0 else sureB(i, ky.g[i + 1])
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
        if (gunluk) { if (ky.gunG != gun()) { ky.gunG = gun(); ky.gunE = 0 }; p.yr = pu > ky.gunE; ky.gunE = max(ky.gunE, pu) } else if (sonsuz) { p.yr = pu > ky.se; ky.se = max(ky.se, pu); ky.sz = max(ky.sz, S.d) } else { p.yr = pu > ky.e; ky.e = max(ky.e, pu); ky.z = max(ky.z, S.d) }
        ky.p += S.b - p.bs; p.bs = S.b; f()
        for (i in 0..2) { val g = Gorev(setNo, i); if (g.top && setNo == ky.set) ky.gi[i] += S.al(g.k) - gBanka[i]; gBanka[i] = S.al(g.k) }; if (gMaske == 7 && !setGoster) { setGoster = true; o = true }; kaydet(); return o
    }
    private fun bitir() {
        if (banka { ekran(St.SON) } || p.yr) ses.rekor()
        // kumaş arşivi: en iyi on koşu
        if (p.dr == 0) ky.kosu++; else ky.ar.removeAll { it.startsWith(arsivAnahtar) }
        arsivAnahtar = S.pu.toLong().toString() + ";" + gun() + ";"
        ky.ar.add(arsivAnahtar + sikistir()); ky.ar = ArrayList(ky.ar.sortedByDescending { it.substringBefore(';').toLong() }.take(10)); kaydet()
    }
    private var arsivAnahtar = "-"; private var setGoster = false
    fun seyrelt(): List<IntArray> { var l: List<IntArray> = ol; while (l.size > 90) l = l.filterIndexed { i, e -> e[2] != 0 || i % 2 == 1 }.let { if (it.size == l.size) l.filterIndexed { i, _ -> i % 2 == 0 } else it }; return l }
    private fun sikistir() = seyrelt().joinToString("") { (it[0] + 1 + it[1] * 3 + it[2] * 6 + it[3] * 18).toString(16).padStart(2, '0') }
    fun coz(s: String): List<IntArray> = s.chunked(2).mapNotNull { q -> q.toIntOrNull(16)?.let { intArrayOf(it % 3 - 1, it / 3 % 2, it / 6 % 3, min(it / 18, Dunya.D.size - 1)) } }
    fun basla(g: Boolean = false) {
        if (st == St.DUR) banka(); denIp = -1; denS = -1; val w = p.s; gunluk = g && ky.o; sonsuz = ky.son && !g; setGoster = false; yeni(); biT = 0; bek = 0.0; dalIp = false; if (w == 1) { dl = Dalga(0.0, 1, 0); dalKam = 1.0 }
        if (og == null && rast(1.0) < .2 * ky.g[5]) { if (sonsuz) kaykayBin() else p.kal = 1 }
        ekran(St.KOS); if (sonsuz && og == null) { p.kovR = 1.0; p.kedR = 1.0; ses.miyav(1.15) }; if (og == null) bildir(if (sonsuz) "Kaç!" else if (gunluk) "Günün kilimi" else Dunya.D[0].ad)
    }
    /** uygulama arka plana geçerken kazancı güvene al */
    fun yedekle() { if (st == St.KOS && p.olu == 0.0 || st == St.DUR) banka() }
    fun mola() { if (st == St.KOS && p.olu == 0.0) ekran(St.DUR) }
    val bag get() = 100L shl p.dr
    /** arayüz düğmeleri */
    fun eylem(k: String) {
        ses.dugme()
        when (k) {
            "kos" -> basla(gunluk && st != St.MENU); "gun" -> basla(true); "ogren" -> { if (ky.son) ky.yo = false else ky.o = false; basla() }; "kaykay" -> hamle('k'); "kaykayal" -> if (ky.p >= 250) { ky.p -= 250; ky.kay++; ses.guc(0); kaydet() }
            "mod0" -> { ky.son = true; kaydet() }; "mod1" -> { ky.son = false; kaydet() }
            "al" -> { val i = denIp; val h = denS
                if (i >= 0 && ky.p >= Dunya.IPL[i].f) { ky.p -= Dunya.IPL[i].f; ky.k = ky.k or (1 shl i); ky.r = i; denIp = -1; ses.guc(0) }
                if (h >= 0 && ky.p >= Dunya.SAPKA[h].f) { ky.p -= Dunya.SAPKA[h].f; ky.hk = ky.hk or (1 shl h); ky.h = h; denS = -1; ses.guc(0) }; kaydet() }
            "menu" -> { denIp = -1; denS = -1; if (st == St.DUR) banka(); gunluk = false; yeni(); biT = 0; ekran(St.MENU) }
            "atolye" -> ekran(St.DUKKAN); "arsiv" -> ekran(St.ARSIV); "ayar" -> ekran(St.AYAR); "geri" -> { denIp = -1; denS = -1; ekran(St.MENU) }; "mola" -> mola()
            "devam" -> { ekran(St.KOS); bek = 1.5 }
            "bagla" -> if (ky.p >= bag && p.dr < 2) { ky.p -= bag; p.dr++; kaydet(); p.olu = 0.0; p.yaka = false; p.neden = 0; p.kov = 0.0; p.ay = 1.0; p.zem = 0.0; p.ip = 70.0; p.inv = 2.6; p.y = 0.0; p.vy = 0.0; p.dus = false; p.yv = 0.0; p.rk = true; S.tt = 0.0; p.kov = 0.0; p.yuv = 0.0; zm = 1.0; ob.removeAll { it.z - it.d <= pz + 24 }; ekran(St.KOS); bek = 1.5; ses.iplik(p.s) }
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
private val NZ = listOf(hx(0x1838a8), Rk.BE, hx(0x58b8ee))
