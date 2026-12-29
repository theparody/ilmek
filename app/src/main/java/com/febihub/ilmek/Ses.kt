package com.febihub.ilmek

import java.util.concurrent.ConcurrentLinkedQueue
import kotlin.math.*
import kotlin.random.Random

// ===== Ses: kalimba, yumuşak zemin, bas, hafif davul ve bütün efektler burada hesaplanır; ses dosyası yoktur =====

/** akor yürüyüşü (gamın basamakları) ve sekiz ölçülük iki ezgi. Harfler sekizlik: 1-9 ses, . sus */
class Ezgi(val y: IntArray, a: String, b: String) { val n = listOf(a.replace(" ", ""), b.replace(" ", "")) }

class Ses(val hz: Int) {
    // oyundan gelen durum
    @Volatile var yuz = 0; @Volatile var hiz = 0.0; @Volatile var mod = 0; @Volatile var diyar = 0; @Volatile var ortam = 1.0
    @Volatile var muzikAcik = true; @Volatile var efektAcik = true; /** telefonda başka müzik çalıyorsa oyunun müziği susar */ @Volatile var disMuzik = false

    companion object {
        val GAM = intArrayOf(0, 2, 4, 5, 7, 9, 11); /** efektler beş sesli dizide kalır, müzikle hiç çatışmaz */ val BES = intArrayOf(0, 2, 4, 7, 9)
        val EZGI = listOf(
            Ezgi(intArrayOf(1, 5, 6, 4), "5...3... 5...2... 3...1.3. 4....... 5...3... 7...5... 6...5.3. 4...2...", "1...3.5. 5....... 6...5.3. 4....... 5...3.1. 2....... 3...1... 1......."),
            Ezgi(intArrayOf(1, 6, 4, 5), "3...5... 3.2.1... 4...6... 5....... 3...5... 6.5.3... 4...6... 5.......", "8...7.5. 6....... 4...5.6. 5....... 8...7.5. 6....... 4...6... 2......."),
            Ezgi(intArrayOf(4, 5, 3, 6), "6...4... 5...2... 3...5... 6....... 6...4... 5...2... 5.3.2.3. 1.......", "4...6... 7....... 5...3... 3...1... 4...6... 5....... 5...3... 6......."),
            Ezgi(intArrayOf(1, 4, 1, 5), "1...3.5. 6....... 5...3... 2....... 1...3.5. 6...4... 5...3... 2.......", "5...6.5. 4....... 3...5... 2....... 5...6.5. 8...6... 5...3... 5......."))
        /** alt dünyanın ve bossların akorları */ val ALT = intArrayOf(6, 4, 1, 5); val BOS = intArrayOf(6, 6, 4, 5)
        private val SINUS = FloatArray(4097) { sin(it / 4096.0 * TAU).toFloat() }
        private const val MG = .2
    }
    private val rs = Random(7)
    private fun g() = rs.nextDouble() * 2 - 1
    @Volatile private var kok = 0.0
    /** gamdaki basamak (0 = kök), sekizli kayması */ private fun ses(d: Int, o: Int = 0) = 261.63 * 2.0.pow((GAM[Math.floorMod(d, 7)] + 12 * (Math.floorDiv(d, 7) + o)) / 12.0 + kok / 1200)
    /** efektler için beş sesli dizi */ private fun nota(d: Int, o: Int = 0) = 261.63 * 2.0.pow((BES[Math.floorMod(d, 5)] + 12 * (Math.floorDiv(d, 5) + o)) / 12.0 + kok / 1200)

    // ----- çalgı örnekleri -----
    private fun tampon(sn: Double, f: (DoubleArray) -> Unit): FloatArray { val a = DoubleArray((hz * sn).toInt()); f(a); var m = 1e-9; for (x in a) m = max(m, abs(x)); return FloatArray(a.size) { (a[it] / m).toFloat() } }
    private fun vur(sn: Double, f: (Double) -> Double) = tampon(sn) { a -> for (i in a.indices) a[i] = f(i.toDouble() / hz) }
    private fun S(f: Double, t: Double) = sin(TAU * f * t)
    /** kalimba: yuvarlak vuruş, çabuk sönen tek bir üst ses */ private val KAL by lazy { vur(1.6) { t -> min(1.0, t / .005) * (S(261.63, t) * exp(-3.6 * t) + S(523.26, t) * .1 * exp(-6 * t) + S(1046.5, t) * .07 * exp(-16 * t)) * min(1.0, (1.6 - t) * 8) } }
    private val DUM by lazy { vur(.5) { t -> min(1.0, t / .003) * sin(TAU * (56 * t + 1.6 * (1 - exp(-34 * t)))) * exp(-9 * t) } }
    private val TEK by lazy { vur(.2) { t -> min(1.0, t / .002) * (S(330.0, t) * exp(-34 * t) + S(540.0, t) * .3 * exp(-50 * t)) } }
    /** yumuşak çıngırak */ private val KUM by lazy { tampon(.12) { a -> var u = 0.0; var w = 0.0; for (i in a.indices) { val t = i.toDouble() / hz; val x = g(); u += (x - u) * .35; w += (u - w) * .08; a[i] = (u - w) * min(1.0, t / .02) * exp(-38 * t) } } }

    /** çalgıları ses ipliğinde önceden hesapla */
    fun hazirla() { KAL.size; DUM.size; TEK.size; KUM.size }

    // ----- sesler -----
    private abstract inner class Voz(val gecikme: Double, val muz: Boolean, val yan: Double, val yank: Double) {
        var bas = 0L; var bitti = false
        abstract fun orn(n: Int): Double
    }
    private inner class Ornek(val b: FloatArray, t: Double, val r: Double, val v: Double, muz: Boolean, yan: Double, yank: Double) : Voz(t, muz, yan, yank) {
        private var p = 0.0
        override fun orn(n: Int): Double { val i = p.toInt(); if (i + 1 >= b.size) { bitti = true; return 0.0 }; val k = p - i; p += r; return (b[i] * (1 - k) + b[i + 1] * k) * v }
    }
    /** tip 0 sinüs, 1 üçgen, 2 testere, 3 kare */
    private inner class Osil(t: Double, val f0: Double, f1: Double, val d: Double, val v: Double, val tip: Int, val a: Double, muz: Boolean, yan: Double, yank: Double, val tit: Double = 0.0) : Voz(t, muz, yan, yank) {
        private var faz = 0.0; private val ks = (f1 / f0).pow(1 / (d * hz)); private var f = f0; private var e = 1.0; private val ek = exp(-1 / (d / 3.5 * hz)); private val son = ((d * 1.8 + .05) * hz).toInt(); private val an = max(1, (a * hz).toInt()); private val dn = (d * hz).toInt()
        override fun orn(n: Int): Double {
            if (n >= son) { bitti = true; return 0.0 }
            if (n < dn) f *= ks
            var q = f; if (tit > 0) { val z = n.toDouble() / hz; q *= 1 + tit * min(1.0, z / min(.5, d)) * SINUS[(kesir(z * 5.2) * 4096).toInt()] }
            faz += q / hz; faz -= floor(faz); if (n > an) e *= ek
            val z = if (n < an) n.toDouble() / an else e
            val w = when (tip) { 0 -> { val i = faz * 4096; val j = i.toInt(); (SINUS[j] + (SINUS[j + 1] - SINUS[j]) * (i - j)) }; 1 -> 1 - 4 * abs(kesir(faz + .25) - .5); 2 -> 2 * faz - 1; else -> if (faz < .5) 1.0 else -1.0 }
            return w * z * v
        }
    }
    private class Suzgec { var b0 = 0.0; var b1 = 0.0; var b2 = 0.0; var a1 = 0.0; var a2 = 0.0; private var x1 = 0.0; private var x2 = 0.0; private var y1 = 0.0; private var y2 = 0.0
        fun bant(f: Double, q: Double, hz: Int) { val w = TAU * min(f, hz * .45) / hz; val al = sin(w) / (2 * q); val a0 = 1 + al; b0 = al / a0; b1 = 0.0; b2 = -al / a0; a1 = -2 * cos(w) / a0; a2 = (1 - al) / a0 }
        fun alcak(f: Double, q: Double, hz: Int) { val w = TAU * min(f, hz * .45) / hz; val al = sin(w) / (2 * q); val c = cos(w); val a0 = 1 + al; b0 = (1 - c) / 2 / a0; b1 = (1 - c) / a0; b2 = b0; a1 = -2 * c / a0; a2 = (1 - al) / a0 }
        fun gec(x: Double): Double { val y = b0 * x + b1 * x1 + b2 * x2 - a1 * y1 - a2 * y2; x2 = x1; x1 = x; y2 = y1; y1 = if (abs(y) < 1e-15) 0.0 else y; return y } }
    /** süzülmüş gürültü */
    private inner class Hisir(t: Double, val f0: Double, val f1: Double, val d: Double, val v: Double, val q: Double, yan: Double) : Voz(t, false, yan, 0.0) {
        private val s = Suzgec(); private val dn = (d * hz).toInt(); private var x = (rs.nextInt() or 1)
        override fun orn(n: Int): Double {
            if (n >= dn) { bitti = true; return 0.0 }
            val t = n.toDouble() / dn; if (n and 31 == 0) s.bant(f0 * (f1 / f0).pow(t), q, hz)
            x = x xor (x shl 13); x = x xor (x ushr 17); x = x xor (x shl 5)
            return s.gec(x / 2147483648.0) * v * (if (t < .25) t * 4 else (1 - t) / .75)
        }
    }
    /** kedi sesi: testere dalga, kayan iki ünlü süzgeci */
    private inner class Miyav(val p: Double) : Voz(0.0, false, 0.0, .5) {
        private val a = Suzgec(); private val b = Suzgec(); private var faz = 0.0; private val dn = (hz * .8 / sqrt(p)).toInt()
        override fun orn(n: Int): Double {
            if (n >= dn) { bitti = true; return 0.0 }
            val t = n.toDouble() / dn; val f = p * (if (t < .28) kar(430.0, 700.0, yum(0.0, .28, t)) else kar(700.0, 360.0, yum(.28, 1.0, t))) * (1 + .012 * sin(n * TAU * 7 / hz))
            if (n and 31 == 0) { val k = sin(min(1.0, t * 1.25) * PI); a.bant(500 + 700 * k, 3.5, hz); b.bant(1500 + 1100 * k, 5.0, hz) }
            faz = kesir(faz + f / hz); val x = 2 * faz - 1; return (a.gec(x) * 1.5 + b.gec(x) + x * .05) * min(1.0, t * 14) * yum(1.0, .72, t) * .9
        }
    }

    private val yeni = ConcurrentLinkedQueue<Voz>(); private val voz = ArrayList<Voz>(96); private val sira = ConcurrentLinkedQueue<() -> Unit>()
    private var an = 0L
    // müzik süzgeci hedefleri: (zaman, hedef, zaman sabiti)
    private var lf = 9000.0; private var lh = ArrayDeque<DoubleArray>(); private var lhG = 9000.0; private var lhS = .2
    private val lfs = Suzgec().also { it.alcak(9000.0, .9, hz) }; private var kisik = 1.0

    private fun cal(b: FloatArray, t: Double, r: Double, v: Double, muz: Boolean = false, yank: Double = 0.0, yan: Double = 0.0) = Ornek(b, t, r, v, muz, yan, yank)
    private fun kal(t: Double, f: Double, v: Double, muz: Boolean = false, yank: Double = .2, yan: Double = 0.0) = cal(KAL, t, f / 261.63, v, muz, yank, yan)
    private fun e(vararg l: Voz) { if (efektAcik) for (x in l) yeni.add(x) }
    private fun e(l: List<Voz>) { if (efektAcik) yeni.addAll(l) }
    private fun os(t: Double, f: Double, F: Double, d: Double, v: Double, tip: Int = 0, a: Double = .005, yank: Double = 0.0, yan: Double = 0.0) = Osil(t, f, F, d, v, tip, a, false, yan, yank)
    private fun suz(vararg h: DoubleArray) { val z = an; sira.add { lh.clear(); for (q in h) lh.add(doubleArrayOf(z + q[0] * hz, q[1], q[2])) } }

    // ----- efektler -----
    private var sonB = 0L; private var ardB = 0
    /** boncuk: kısa ve kısık bir tık. Her dört boncukta bir basamak çıkar, sekizincide durur; sık gelenler birleşir, uzun dizide iyice kısılır */
    fun boncuk(n: Int, x: Double) {
        val g = an - sonB; if (g in 0 until (hz * .085).toLong()) return
        ardB = if (g > hz * .6) 0 else ardB + 1; sonB = an; val f = nota(min(n / 4, 7)); val v = .17 - .08 * min(1.0, ardB / 14.0)
        e(os(0.0, f, f, .075, v, 0, .006, 0.0, x * .1), os(0.0, f * 2, f * 2, .03, v * .16, 0, .004))
    }
    fun serit(l: Int) = e(Hisir(0.0, 900.0, 2600.0, .12, .16, 1.2, l * .3))
    fun zipla() = e(os(0.0, 240.0, 460.0, .16, .22, 0, .01), Hisir(0.0, 600.0, 1600.0, .16, .12, .8, 0.0))
    fun kon() = e(cal(DUM, 0.0, 1.5, .3))
    fun dal(s: Int) { e(Hisir(0.0, if (s == 1) 1900.0 else 300.0, if (s == 1) 220.0 else 2000.0, .42, .26, .9, 0.0), cal(DUM, 0.0, .7, .7)); for ((i, d) in listOf(0, 2, 4).withIndex()) e(kal(.1 + i * .06, nota(if (s == 1) 4 - d else d), .3)); suz(doubleArrayOf(0.0, 500.0, .03), doubleArrayOf(.18, if (s == 1) 5200.0 else 9000.0, .2)) }
    fun carp() { e(cal(DUM, 0.0, .6, .85), os(0.0, 170.0, 60.0, .3, .35, 1)); for (i in 0..6) e(Hisir(i * .022, 1700.0 - i * 150, 600.0, .05, .34, .7, 0.0)); suz(doubleArrayOf(0.0, 420.0, .02), doubleArrayOf(.5, 9000.0, .3)) }
    fun iplik(s: Int) { for ((i, d) in listOf(0, 2, 4).withIndex()) e(kal(i * .07, nota(d), .4)) }
    fun guc(s: Int) { for ((i, d) in listOf(0, 2, 3, 5).withIndex()) e(kal(i * .07, nota(d), .42, false, .4, (i - 1.5) * .15)); e(cal(DUM, 0.0, 1.0, .4)) }
    fun nazar() { for (i in 0..8) { val f = rast(1100.0, 2300.0); e(os(i * .018, f, f * .9, .12, .06, 0, .004, .5, rast(-.6, .6))) }; e(cal(TEK, 0.0, .7, .7)) }
    fun ez() = e(cal(DUM, 0.0, 1.1, .7), cal(TEK, 0.0, .55, .5), Hisir(0.0, 1500.0, 500.0, .12, .4, 1.0, 0.0))
    fun tam() { for ((i, d) in listOf(3, 5).withIndex()) e(kal(i * .08, nota(d), .3, false, .3)) }
    fun igne(x: Double) = e(cal(DUM, 0.0, .55, .9, yan = x * .2), Hisir(0.0, 2600.0, 1100.0, .07, .32, 1.4, x * .2))
    fun makas(x: Double) = e(Hisir(0.0, 2600.0, 3600.0, .06, .34, 1.4, x * .25), Hisir(.08, 3400.0, 2200.0, .06, .38, 1.4, x * .25))
    fun pati(x: Double, dev: Boolean) = e(cal(DUM, 0.0, if (dev) .42 else .8, if (dev) 1.1 else .7, yan = x * .2), Hisir(0.0, 500.0, 160.0, .2, if (dev) .7 else .35, .8, x * .2))
    fun buhar(x: Double, dev: Boolean) = e(Hisir(0.0, 1500.0, 3000.0, if (dev) .8 else .5, if (dev) .36 else .22, .7, x * .2), Hisir(0.0, 420.0, 160.0, .18, .4, 1.0, x * .2))
    fun koza(x: Double) = e(os(0.0, 720.0, 210.0, .22, .2, 1, .004, 0.0, x * .2), cal(DUM, .2, 1.5, .45, yan = x * .2))
    fun kanat() { for (i in 0..5) e(Hisir(i * .09, 300.0, 900.0, .08, .55, 1.2, if (i % 2 == 0) -.4 else .4)) }
    fun firlat() = e(Hisir(0.0, 700.0, 2100.0, .2, .22, 1.0, 0.0), kal(0.0, nota(3), .25))
    /** k: bossun ne kadar yıprandığı; her vuruş biraz daha yukarıdan çınlar */
    fun vurus(k: Double) = e(cal(DUM, 0.0, .9, .75), kal(.01, nota((k * 6).toInt()), .5, false, .3), Hisir(0.0, 900.0, 400.0, .12, .3, .8, 0.0))
    /** çarpan şeyin kendi sesi: su şapırtısı, taş tıkırtısı, naftalin pufu, buzun cızırtısı */
    fun isabet(b: Char) = when (b) { 'c' -> e(Hisir(0.0, 1300.0, 420.0, .32, .5, .8, 0.0), os(.02, 520.0, 240.0, .14, .16, 0, .01)); 'x' -> e(cal(TEK, 0.0, .8, .6), cal(TEK, .06, 1.1, .35)); 'g' -> e(Hisir(0.0, 500.0, 260.0, .28, .45, .7, 0.0)); 'u' -> e(Hisir(0.0, 1900.0, 2700.0, .5, .24, .8, 0.0), kal(0.0, nota(6), .2)); else -> {} }
    fun bosGir() = e(cal(DUM, 0.0, .5, .9), cal(DUM, .28, .5, .7), os(0.0, 82.0, 62.0, 1.1, .22, 1, .05, .4))
    fun zafer() { e(cal(DUM, 0.0, .55, .9)); for ((i, d) in listOf(0, 2, 3, 5, 7).withIndex()) e(kal(.08 + i * .1, nota(d), .5, false, .5, (i - 2) * .12)); for (d in listOf(0, 2, 3)) e(kal(.62, nota(d + 5), .34, false, .6)) }
    fun miyav(p: Double) = e(Miyav(p))
    fun sokul() { for (i in 0 until 12) e(kal((i / 12.0).pow(1.4) * 1.5, nota(8 - i), .36 * (1 - i / 18.0), false, .3)); e(os(0.0, 260.0, 60.0, 1.3, .12, 1, .03, .5)); sira.add { kisik = .2 } }
    fun saat() = e(cal(TEK, 0.0, 1.4, .4))
    /** koşu sonu: yaylanan düşüş; kedi yakaladıysa miyav, ip bittiyse iç çekiş */
    fun dusus(n: Int) {
        if (n == 0) { e(os(0.0, 420.0, 190.0, .6, .3, 1, .04), os(.62, 210.0, 150.0, .35, .22, 1, .03), cal(DUM, .3, 1.1, .5)) }
        else { e(cal(DUM, 0.0, .7, .9), os(.02, 170.0, 520.0, .3, .24, 0, .01), cal(DUM, .56, 1.0, .8), os(.58, 260.0, 420.0, .14, .22, 1), cal(DUM, .84, 1.4, .45)); for (i in 0..2) e(kal(.95 + i * .16, nota(4 - i * 2), .28, false, .4)) }
        sira.add { kisik = .35 }
    }
    fun dugme() = e(cal(TEK, 0.0, 1.5, .35), os(0.0, 420.0, 520.0, .06, .08, 0))
    fun rekor() { for ((i, d) in listOf(0, 2, 4, 5, 7).withIndex()) e(kal(i * .11, nota(d), .4, false, .4)) }

    // ----- müzik -----
    private var adim = 0; private var bolum = 0; private var sonraki = 0.0; private var ezD = 0
    private fun koy(l: List<Voz>) { for (x in l) { x.bas = an0 + (x.gecikme * hz).toLong(); voz.add(x) } }
    private var an0 = 0L
    private fun muzik(blok: Int) {
        if (sonraki < an) sonraki = an.toDouble()
        while (sonraki < an + blok) {
            // adım bir sekizliktir; ezgi sekiz ölçü, akor ölçüde bir değişir
            an0 = sonraki.toLong(); val m = mod; val alt = yuz == 1; val h = hiz; val i = adim % 8; val bar = adim / 8
            if (i == 0 && (adim % 32 == 0) && ezD != diyar) { ezD = diyar; adim = 0; bolum = 0; kok = Math.floorMod((Dunya.D[ezD].kok / 100).roundToInt() + 5, 12) * 100.0 - 500; continue }
            val z = EZGI[Dunya.D[ezD].ezgi % EZGI.size]; val bir = 60.0 / (if (m > 0) 92 + 16 * h else 80.0) / 2 * hz; val sn = bir / hz; val r = .88 + rs.nextDouble() * .24
            val ak = (if (m >= 2) BOS else if (alt) ALT else z.y)[bar % 4] - 1
            // zemin: akorun üç sesi, yavaş açılan sinüs
            if (i == 0) for ((q, d) in intArrayOf(0, 2, 4).withIndex()) koy(listOf(Osil(0.0, ses(ak + d, if (ak + d > 6) -1 else 0), ses(ak + d, if (ak + d > 6) -1 else 0), sn * 9, if (alt) .085 else .06, 0, .35, true, (q - 1) * .3, .35)))
            // bas
            val b = ses(ak, if (ak > 3) -2 else -1); if (i == 0 || i == 4 && m > 0 || i == 7 && m > 0 && bar % 2 == 1 || m >= 2 && i % 2 == 0) koy(listOf(Osil(0.0, b, b, sn * (if (m >= 2) 1.4 else 2.6), (if (i == 0) .3 else .2) * r, 0, .012, true, 0.0, 0.0), Osil(0.0, b * 2, b * 2, sn * 1.2, .05, 0, .012, true, 0.0, 0.0)))
            // hafif davul
            if (m > 0) {
                if (i == 0 || i == 4 && !alt || m >= 2 && i % 2 == 0) koy(listOf(cal(DUM, 0.0, 1.0, (if (i == 0) .5 else .36) * r, true)))
                if (!alt && (i == 2 || i == 6)) koy(listOf(cal(TEK, 0.0, 1.0, .1 * r, true, .1, .2)))
                if (!alt && i % 2 == 1 && h > .3) koy(listOf(cal(KUM, 0.0, 1.0, .07 * r, true, 0.0, -.3)))
            }
            // ezgi; alt dünyada ve bossta yerini akorun ağır ağır açılan sesleri alır
            if (alt || m >= 2) { if (i % 2 == 0 && (m >= 2 || (i + bar * 2) % 6 != 4)) koy(listOf(kal(0.0, ses(ak + intArrayOf(0, 2, 4, 2)[i / 2], if (ak > 3) -1 else 0), .3 * r, true, .5, (i - 3) * .08))) }
            else {
                val t = z.n[bolum % 2]; val c = t[adim % t.length]; if (c != '.') koy(listOf(kal(0.0, ses(c - '1'), .5 * r, true, .35, -.08)))
                else if (i == 5 && bar % 2 == 1 && m > 0) koy(listOf(kal(0.0, ses(ak + 4, if (ak > 2) -1 else 0), .15 * r, true, .35, .3)))
            }
            sonraki += bir; adim++; if (adim >= 64) { adim = 0; bolum++ }
        }
    }

    // ----- karıştırıcı -----
    private inner class Tarak(n: Int) { val b = DoubleArray((n * hz / 44100.0).toInt()); var i = 0; var l = 0.0; fun gec(x: Double): Double { val y = b[i]; l = y * .72 + l * .28; b[i] = x + l * .83 + 1e-18; if (++i == b.size) i = 0; return y } }
    private inner class Tum(n: Int) { val b = DoubleArray((n * hz / 44100.0).toInt()); var i = 0; fun gec(x: Double): Double { val y = b[i]; b[i] = x + y * .5; if (++i == b.size) i = 0; return y - x } }
    private val tr = Array(2) { s -> intArrayOf(1116, 1188, 1277, 1356, 1422, 1491, 1557, 1617).map { Tarak(it + s * 23) }.toTypedArray() }; private val tm = Array(2) { s -> intArrayOf(556, 441, 341, 225).map { Tum(it + s * 23) }.toTypedArray() }
    private var gM = 0.0; private var gE = .8; private var zarf = 0.0

    /** n çerçeve stereo ses üret: cik[2*i], cik[2*i+1] */
    fun uret(cik: FloatArray, n: Int) {
        while (true) (sira.poll() ?: break)()
        while (true) { val v = yeni.poll() ?: break; if (voz.size < 90) { v.bas = an + (v.gecikme * hz).toLong(); voz.add(v) } }
        val muzikVar = muzikAcik && !disMuzik; if (muzikVar) muzik(n)
        val hedM = if (muzikVar) MG * ortam * kisik else 0.0; val hedE = if (efektAcik) .8 else 0.0
        val kM = 1 - exp(-1.0 / (.12 * hz)); if (mod > 0) kisik += (1 - kisik) * .02 else kisik += (1 - kisik) * .004
        for (i in 0 until n) {
            val z = an + i; var mL = 0.0; var mR = 0.0; var eL = 0.0; var eR = 0.0; var rL = 0.0; var rR = 0.0; var j = 0
            while (j < voz.size) {
                val v = voz[j]; val q = z - v.bas
                if (q >= 0) {
                    val x = v.orn(q.toInt()); if (v.bitti) { voz[j] = voz[voz.size - 1]; voz.removeAt(voz.size - 1); continue }
                    val l = x * (1 - max(0.0, v.yan)); val r = x * (1 + min(0.0, v.yan))
                    if (v.muz) { mL += l; mR += r } else { eL += l; eR += r }; rL += l * v.yank * (if (v.muz) gM else gE); rR += r * v.yank * (if (v.muz) gM else gE)
                }
                j++
            }
            gM += (hedM - gM) * kM; gE += (hedE - gE) * kM
            // müziğin üstüne çekilen perde
            if (i and 31 == 0) { while (lh.isNotEmpty() && lh.first()[0] <= z) { val h = lh.removeFirst(); lhG = h[1]; lhS = h[2] }; lf += (lhG - lf) * (1 - exp(-32.0 / hz / lhS)); lfs.alcak(lf, .9, hz) }
            val orta = lfs.gec((mL + mR) * .5) * gM; val yan = (mL - mR) * .5 * gM * min(1.0, lf / 9000)
            // yankı
            val gl = rL + rR * .25; val gr = rR + rL * .25; var yL = 0.0; var yR = 0.0
            for (t in tr[0]) yL += t.gec(gl * .055); for (t in tr[1]) yR += t.gec(gr * .055); for (t in tm[0]) yL = t.gec(yL); for (t in tm[1]) yR = t.gec(yR)
            var L = (orta + yan + eL * gE + yL * .5) * .9; var R = (orta - yan + eR * gE + yR * .5) * .9
            // yumuşak sıkıştırıcı
            val p = max(abs(L), abs(R)); zarf += (p - zarf) * (if (p > zarf) .006 else .00009); val db = 20 * log10(zarf + 1e-6); val us = db + 14
            val az = if (us < -12) 0.0 else if (us > 12) us * .8 else (us + 12) * (us + 12) / 48 * .8; val k = 10.0.pow((4.5 - az) / 20); L = tanh(L * k); R = tanh(R * k)
            cik[i * 2] = L.toFloat(); cik[i * 2 + 1] = R.toFloat()
        }
        an += n
    }
}
