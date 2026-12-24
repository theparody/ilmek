package com.febihub.ilmek

import java.util.concurrent.ConcurrentLinkedQueue
import kotlin.math.*
import kotlin.random.Random

// ===== Ses: bağlama, ud, kanun, ney, darbuka ve bütün efektler burada hesaplanır; ses dosyası yoktur =====

/** o: ölçüdeki sekizlik sayısı (8: 4/4, 9: 9/8 aksak, 7: 7/8), m: makam. Harfler sekizlik: 1-9 ses, 0 yeden, . uzat */
class Ezgi(val o: Int, val m: Int, s: String) { val n = s.replace(" ", "") }

class Ses(val hz: Int) {
    // oyundan gelen durum
    @Volatile var yuz = 0; @Volatile var hiz = 0.0; @Volatile var mod = 0; @Volatile var diyar = 0; @Volatile var ortam = 1.0
    @Volatile var muzikAcik = true; @Volatile var efektAcik = true; /** telefonda başka müzik çalıyorsa oyunun müziği susar */ @Volatile var disMuzik = false

    companion object {
        /** makam dizileri (sent): Hüseyni, Hicaz, Nihavend, Rast */
        val MAK = arrayOf(doubleArrayOf(0.0, 165.0, 294.0, 498.0, 702.0, 870.0, 996.0), doubleArrayOf(0.0, 113.0, 384.0, 498.0, 702.0, 815.0, 996.0), doubleArrayOf(0.0, 204.0, 294.0, 498.0, 702.0, 792.0, 996.0), doubleArrayOf(0.0, 204.0, 384.0, 498.0, 702.0, 906.0, 1088.0))
        val ON = listOf(
            Ezgi(8, 0, "5.5654345.34321. 3.3432123.2101.. 8.8987678.676545 5654343232101..." ) to Ezgi(8, 0, "1.123.5.43453... 2.234.543210 1... 5.567.8.76565... 454323210.2.1..."),
            Ezgi(8, 0, "1.131.345.543.3. 2.242.454.321.0. 1.131.345.678.7. 6.54.321.0.1....") to Ezgi(8, 0, "8...7.6.5..55.6. 7...6.5.4..44.5. 6...5.4.3..33.4. 5.4.3.2.1......."),
            Ezgi(9, 0, "5.4.3.234 5.6.5.4.. 3.4.3.2.3 4.3.2.1.. 5.4.3.234 5.6.7.8.. 7.6.5.4.3 2.0.2.1..") to Ezgi(9, 0, "8.7.6.567 8.7.6.5.. 6.5.4.345 6.5.4.3.. 4.5.4.3.2 3.4.3.2.1 2.3.2.1.0 1........"),
            Ezgi(8, 2, "3.5.8..76.5.6..5 4.6.5..43.2.3... 3.5.8..78.9.8..7 6.5.4.323.2.1...") to Ezgi(8, 2, "5.55.6.54.44.5.4 3.33.4.32.22.3.2 1.23.4.56.54.3.2 3.2.1.0.1......."),
            Ezgi(7, 0, "5..5.6. 5..4.3. 4..4.5. 4..3.2. 3..3.4. 3..2.1. 2.3.2.0 1......") to Ezgi(7, 0, "8..8.7. 6..7.5. 6..6.5. 4..5.3. 4.5.4.3 2.3.2.1 0.2.1.0 1......"),
            Ezgi(8, 1, "1.2343.23....... 3.4565.45....... 8.7656.54.5.4.3. 2.3.4.323.2.1...") to Ezgi(8, 1, "5.6.5.434.5.4.3. 3.4.3.232.3.2.1. 5.67.8.76.54.3.4 3.2.2.3.1......."),
            Ezgi(8, 2, "1135.531135.531. 2246.6422246.42. 3357.7533357.87. 6.5.4.3.2.0.1...") to Ezgi(8, 2, "8.8.78.76.5.6... 7.7.67.65.4.5... 6.6.56.54.3.4... 5.4.3.2.1......."),
            Ezgi(8, 3, "1...5...4.3.2.1. 2...4...3.2.1.0. 1...3...5.5.6.5. 4.3.2.3.1.......") to Ezgi(8, 3, "8.8.7.6.7...5... 6.6.5.4.5...3... 4.4.3.2.3.4.5.4. 3.2.1.0.1......."))
        val ARKA = listOf(Ezgi(8, 1, "5...65434.....32 3...4321 2....... 1.235.434.323... 2.321.0.1......."), Ezgi(8, 1, "8.......7.6.5... 6.5.4.....5.4.3. 4.......3.2.3.4. 2.3.2.1.1......."), Ezgi(8, 1, "1...3.4.5....... 6.5.4.5.3....... 2...4.3.2.3.4.3. 2.1.0.2.1......."))
        val ARKA9 = Ezgi(9, 1, "5.....434 5........ 4.....323 4........ 3.....212 3.4.3.2.. 2.....121 1........")
        val ARKA7 = Ezgi(7, 1, "5...... 4.3.4.. 5...... 4...... 3...... 2.1.2.. 3.2.1.. 1......")
        private val SINUS = FloatArray(4097) { sin(it / 4096.0 * TAU).toFloat() }
        private const val MG = .23
    }
    private val rs = Random(7)
    private fun g() = rs.nextDouble() * 2 - 1
    @Volatile private var kok = 0.0
    private fun nota(d: Int, m: Int = 0, o: Int = 0): Double { val k = Math.floorDiv(d, 7); return 293.66 * 2.0.pow((MAK[m][d - k * 7] + 1200 * (k + o) + kok) / 1200) }

    // ----- çalgı örnekleri -----
    private fun tampon(sn: Double, f: (DoubleArray) -> Unit): FloatArray { val a = DoubleArray((hz * sn).toInt()); f(a); var m = 1e-9; for (x in a) m = max(m, abs(x)); return FloatArray(a.size) { (a[it] / m).toFloat() } }
    /** Karplus-Strong tel: parlaklık, mızrap yeri, sönüm */
    private fun tel(sn: Double, par: Double, yer: Double, son: Double, kes: Double) = tampon(sn) { a ->
        val n = hz / 220; val q = (n * yer).toInt(); var y = 0.0
        for (i in 0 until n) { y = kar(g(), y, par); a[i] = y }; for (i in n - 1 downTo q) a[i] -= a[i - q] * .9
        var o = 0.0; for (i in 0 until n) o += a[i] / n; for (i in 0 until n) a[i] -= o
        for (i in n + 1 until a.size) a[i] += (a[i - n] + a[i - n - 1]) * son; for (i in a.indices) a[i] *= min(1.0, (a.size - i).toDouble() / hz * 6)
        // gövdenin yumuşatması
        val w = 1 - exp(-TAU * kes / hz); var u = 0.0; var v = 0.0; for (i in a.indices) { u += (a[i] - u) * w; v += (u - v) * w; a[i] = v + a[i] * .06 }
    }
    private val TF = hz / (hz / 220 + .5)
    private val TELLER by lazy { arrayOf(tel(1.7, .5, .14, .4985, 1500.0), tel(1.5, .85, .27, .4978, 800.0), tel(2.4, .4, .09, .4993, 2300.0)) }
    private fun vur(sn: Double, f: (Double) -> Double) = tampon(sn) { a -> for (i in a.indices) a[i] = f(i.toDouble() / hz) }
    private fun S(f: Double, t: Double) = sin(TAU * f * t)
    private val DUM by lazy { vur(.5) { t -> sin(TAU * (64 * t + 2.6 * (1 - exp(-40 * t)))) * exp(-9 * t) + g() * exp(-260 * t) * .25 } }
    private val TEK by lazy { vur(.2) { t -> S(395.0, t) * exp(-40 * t) * .6 + S(930.0, t) * exp(-60 * t) * .5 + g() * exp(-95 * t) * .6 } }
    private val KA by lazy { vur(.12) { t -> S(520.0, t) * exp(-60 * t) * .5 + S(1240.0, t) * exp(-80 * t) * .4 + g() * exp(-120 * t) * .6 } }
    private val ZIL by lazy { tampon(.16) { a -> var l = 0.0; for (i in a.indices) { val t = i.toDouble() / hz; val x = g(); a[i] = (x - l) * exp(-42 * t) * min(1.0, t * 300) + (S(5230.0, t) + S(6870.0, t) + S(8150.0, t)) * .1 * exp(-26 * t); l = x } } }
    private val SIP by lazy { vur(.18) { t -> val e = exp(-60 * t) + .7 * exp(-60 * abs(t - .012)) * (if (t > .012) 1 else 0) + .5 * exp(-35 * abs(t - .026)) * (if (t > .026) 1 else 0); g() * e } }

    /** çalgıları ses ipliğinde önceden hesapla */
    fun hazirla() { TELLER.size; DUM.size; TEK.size; KA.size; ZIL.size; SIP.size }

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
    private fun telV(t: Double, f: Double, v: Double, muz: Boolean = false, yank: Double = .25, c: Int = 0, yan: Double = 0.0): List<Voz> = listOf(cal(TELLER[c], t, f / TF, v, muz, yank, yan - .12), cal(TELLER[c], t + .007, f / TF * 1.004, v * .6, muz, 0.0, yan + .22))
    private fun e(vararg l: Voz) { if (efektAcik) for (x in l) yeni.add(x) }
    private fun e(l: List<Voz>) { if (efektAcik) yeni.addAll(l) }
    private fun os(t: Double, f: Double, F: Double, d: Double, v: Double, tip: Int = 0, a: Double = .005, yank: Double = 0.0, yan: Double = 0.0) = Osil(t, f, F, d, v, tip, a, false, yan, yank)
    private fun suz(vararg h: DoubleArray) { val z = an; sira.add { lh.clear(); for (q in h) lh.add(doubleArrayOf(z + q[0] * hz, q[1], q[2])) } }

    // ----- efektler -----
    fun boncuk(n: Int, s: Int, x: Double) { val f = nota(n, s, 1); e(os(0.0, f, f, .2, .36, 1, .002, 1.0, x * .15), os(0.0, f * 2.76, f * 2.76, .08, .13, yan = x * .15)) }
    fun serit(l: Int) = e(Hisir(0.0, 900.0, 2600.0, .12, .4, 2.0, l * .4))
    fun zipla() = e(os(0.0, 260.0, 620.0, .18, .34, 1), Hisir(0.0, 700.0, 3000.0, .18, .3, 1.0, 0.0))
    fun kon() = e(cal(DUM, 0.0, 1.7, .4))
    fun dal(s: Int) { e(Hisir(0.0, if (s == 1) 3800.0 else 300.0, if (s == 1) 220.0 else 4200.0, .42, .5, 1.4, 0.0), cal(DUM, 0.0, .7, .7)); for ((i, d) in listOf(0, 2, 4).withIndex()) e(telV(.12 + i * .045, nota(if (s == 1) d else 4 - d, s), .22)); suz(doubleArrayOf(0.0, 500.0, .03), doubleArrayOf(.18, if (s == 1) 5200.0 else 9000.0, .2)) }
    fun carp() { e(cal(DUM, 0.0, .6, .85), os(0.0, 190.0, 60.0, .3, .3, 2)); for (i in 0..6) e(Hisir(i * .022, 2600.0 - i * 230, 900.0, .05, .5, .8, 0.0)); suz(doubleArrayOf(0.0, 420.0, .02), doubleArrayOf(.5, 9000.0, .3)) }
    fun iplik(s: Int) { for ((i, d) in listOf(0, 2, 4, 7).withIndex()) e(telV(i * .05, nota(d, s), .55)) }
    fun guc(s: Int) { for ((i, d) in listOf(0, 2, 4, 7, 9, 11).withIndex()) { val f = nota(d, s, 1); e(os(i * .055, f, f, .3, .16, 1, .004, 1.0, (i - 2.5) * .15)) }; e(cal(DUM, 0.0, 1.0, .6)) }
    fun nazar() { for (i in 0..8) { val f = rast(2400.0, 6200.0); e(os(i * .018, f, f * .9, .12, .09, 0, .002, 1.0, rast(-.6, .6))) }; e(cal(TEK, 0.0, .7, .7)) }
    fun ez() = e(cal(DUM, 0.0, 1.1, .7), cal(TEK, 0.0, .55, .5), Hisir(0.0, 1500.0, 500.0, .12, .4, 1.0, 0.0))
    fun tam() { for ((i, d) in listOf(7, 9, 11, 14).withIndex()) { val f = nota(d, 0, 1); e(os(i * .04, f, f, .24, .26, 1, .002, 1.0)) } }
    fun igne(x: Double) = e(cal(DUM, 0.0, .55, .9, yan = x * .2), Hisir(0.0, 5200.0, 1800.0, .07, .5, 3.0, x * .2), os(0.0, 1500.0, 300.0, .07, .12, 3))
    fun makas(x: Double) = e(Hisir(0.0, 5200.0, 7600.0, .05, .6, 3.0, x * .25), Hisir(.07, 7000.0, 4200.0, .05, .7, 3.0, x * .25))
    fun pati(x: Double, dev: Boolean) = e(cal(DUM, 0.0, if (dev) .42 else .8, if (dev) 1.1 else .7, yan = x * .2), Hisir(0.0, 500.0, 160.0, .2, if (dev) .7 else .35, .8, x * .2))
    fun buhar(x: Double, dev: Boolean) = e(Hisir(0.0, 2600.0, 6200.0, if (dev) .8 else .5, if (dev) .6 else .38, .7, x * .2), Hisir(0.0, 420.0, 160.0, .18, .4, 1.0, x * .2))
    fun koza(x: Double) = e(os(0.0, 720.0, 210.0, .22, .2, 1, .004, 0.0, x * .2), cal(DUM, .2, 1.5, .45, yan = x * .2))
    fun kanat() { for (i in 0..5) e(Hisir(i * .09, 300.0, 900.0, .08, .55, 1.2, if (i % 2 == 0) -.4 else .4)) }
    fun yuvarla() = e(Hisir(0.0, 900.0, 2200.0, .22, .4, .9, 0.0), cal(DUM, 0.0, 1.5, .4))
    fun yay() = e(os(0.0, 260.0, 980.0, .22, .2, 1), os(.05, 520.0, 1300.0, .16, .1, 1))
    fun kaykay() = e(cal(TEK, 0.0, 1.2, .5), Hisir(.02, 700.0, 1900.0, .35, .4, 1.0, 0.0), os(.06, 420.0, 840.0, .2, .14, 1))
    fun miyav(p: Double) = e(Miyav(p))
    fun sokul() { for (i in 0 until 26) e(telV((i / 26.0).pow(1.6) * 1.5, nota((14 - i * .55).toInt(), 1), .42 * (1 - i / 40.0))); e(os(0.0, 300.0, 55.0, 1.4, .16, 2, .02, 1.0)); sira.add { kisik = .2 } }
    fun saat() = e(cal(TEK, 0.0, 1.9, .45), os(0.0, 1180.0, 1180.0, .05, .14, 1))
    /** koşu sonu: yaylanan düşüş; kedi yakaladıysa miyav, ip bittiyse iç çekiş */
    fun dusus(n: Int) {
        if (n == 0) { e(os(0.0, 420.0, 190.0, .6, .3, 1, .04), os(.62, 210.0, 150.0, .35, .22, 1, .03), cal(DUM, .3, 1.1, .5)) }
        else { e(cal(DUM, 0.0, .7, .9), os(.02, 180.0, 760.0, .3, .3, 1), cal(DUM, .56, 1.0, .8), os(.58, 260.0, 420.0, .14, .22, 1), cal(DUM, .84, 1.4, .45)); if (n == 3) e(Miyav(1.25)) else for (i in 0..4) { val f = nota(listOf(9, 8, 9, 7, 8)[i], 0, 1); e(os(.95 + i * .13, f, f * 1.01, .2, .1, 1, .003, 1.0)) } }
        sira.add { kisik = .35 }
    }
    fun dugme() = e(cal(TEK, 0.0, 1.5, .35), os(0.0, 520.0, 700.0, .06, .1, 1))
    fun rekor() { for ((i, d) in listOf(0, 2, 4, 7, 4, 7, 9, 11).withIndex()) e(telV(i * .09, nota(d, 0, 1), .32)) }

    // ----- müzik -----
    private var adim = 0; private var bolum = 0; private var sonraki = 0.0; private var ezD = 0
    private fun koy(l: List<Voz>) { for (x in l) { x.bas = an0 + (x.gecikme * hz).toLong(); voz.add(x) } }
    private var an0 = 0L
    private fun muzik(blok: Int) {
        if (sonraki < an) sonraki = an.toDouble()
        while (sonraki < an + blok) {
            an0 = sonraki.toLong(); val m = mod; val y = yuz; val h = hiz
            val cift = ON[Dunya.D[ezD].ezgi]; val e = if (bolum % 4 < 2) cift.first else cift.second; val o = e.o * 2; val i = adim % o; val bar = adim / o
            if (i == 0) { kok = Dunya.D[diyar].kok; if (ezD != diyar) { ezD = diyar; adim = 0; bolum = 0; continue } }
            val ar = when (e.o) { 9 -> ARKA9; 7 -> ARKA7; else -> ARKA[Dunya.D[ezD].ezgi % 3] }
            val bir = 60.0 / (if (m > 0) 116 + 30 * h else 92.0) / 4 * hz; val sn = bir / hz; val r = { .85 + rs.nextDouble() * .3 }
            if (m > 0) {
                val dum: Boolean; val tek: Boolean
                when (e.o) { 9 -> { dum = i == 0 || i == 8; tek = i == 4 || i == 12 || i == 14 && bar % 2 == 1 || i == 16 }; 7 -> { dum = i == 0 || i == 6; tek = i == 4 || i == 10 || i == 12 && bar % 2 == 1 }
                    else -> { dum = i == 0 || i == 8 || i == 14 && bar % 4 == 3; tek = i == 2 || i == 6 || i == 12 } }
                if (dum) koy(listOf(cal(DUM, 0.0, if (y == 1) .86 else 1.0, .95 * r(), true)))
                if (tek || h > .35 && i == o - 1) koy(listOf(cal(TEK, 0.0, if (y == 1) .8 else 1.0, (if (tek) .5 else .25) * r(), true, .1, .25)))
                if (y == 0 && (i % 2 == 1 || h > .5) && rs.nextDouble() < .4 + h * .4) koy(listOf(cal(KA, 0.0, 1.0, .17 * r(), true, 0.0, .4)))
                if (i % 2 == 0 && !(y == 1 && i % 4 != 0)) koy(listOf(cal(ZIL, 0.0, 1.0, (if (i % 4 == 2) .2 else .09) * r(), true, 0.0, -.45)))
                if (h > .25 && y == 0 && e.o == 8 && i == 12 && bar % 2 == 1) koy(listOf(cal(SIP, 0.0, 1.0, .3, true, .3)))
                if (dum || i == 6 && e.o == 8 || i == 10 && bar % 2 == 1) koy(listOf(cal(TELLER[1], 0.0, nota(if (i == 10) 4 else 0, 0, -2) / TF, .24, true)))
                if (m >= 2 && i % 4 == 0) koy(listOf(cal(DUM, 0.0, 1.5, .5, true), cal(TELLER[1], if (m == 3) sn * 2 else 0.0, nota(intArrayOf(0, 1, 0, 3, 1)[i / 4 % 5], 1, -1) / TF, .42, true)))
                val t = "1.51.5.1.51.5.15"[i % 16]; if (y == 0 && t != '.') koy(listOf(cal(TELLER[0], 0.0, nota(if (t == '5') 4 else 0, 0, -1) / TF, (.13 + .1 * h) * r(), true, 0.0, -.3)))
            }
            if (i % 2 == 0) {
                val s = if (y == 1) ar else e; val k = adim / 2 % s.n.length; val c = s.n[k]
                if (c != '.') {
                    var d = 1; while (d < 6 && k + d < s.n.length && s.n[k + d] == '.') d++; val n = c - '1'; val f = nota(n, s.m)
                    if (y == 1) for ((q, a) in listOf(1 to 1.0, 2 to .32, 3 to .1)) koy(listOf(Osil(0.0, f * q, f * q, d * sn * 2 * .95, .17 * a, 0, .07, true, .1, if (q < 3) 1.0 else 0.0, .007)))
                    else {
                        val q = Dunya.D[ezD].tel; koy(telV(0.0, f, if (m > 0) .8 else .85, true, .25, q))
                        if (q == 2 && d > 1) for (z in 1 until d * 2) koy(telV(sn * z, f, .8 * .42 * (1 - z / 14.0), true, .2, q)) // kanun titretmesi
                        else if (d > 1 && rs.nextDouble() < .5) koy(telV(sn * 2, nota(n, s.m), .2, true, .25, q))
                        if (m > 0 && rs.nextDouble() < .16) koy(telV(sn * .3, nota(n + 1, s.m), .14, true, .1, q))
                    }
                }
            }
            sonraki += bir; adim++; if (adim >= e.n.length * 2) { adim = 0; bolum++ }
        }
    }

    // ----- karıştırıcı -----
    private val padF = doubleArrayOf(146.83, 146.83, 220.2, 73.4); private val padD = doubleArrayOf(-5.0, 6.0, 3.0, 0.0); private val padFaz = DoubleArray(4); private var padG = 0.0; private val padS = Suzgec().also { it.alcak(700.0, .8, hz) }
    private inner class Tarak(n: Int) { val b = DoubleArray((n * hz / 44100.0).toInt()); var i = 0; var l = 0.0; fun gec(x: Double): Double { val y = b[i]; l = y * .72 + l * .28; b[i] = x + l * .83 + 1e-18; if (++i == b.size) i = 0; return y } }
    private inner class Tum(n: Int) { val b = DoubleArray((n * hz / 44100.0).toInt()); var i = 0; fun gec(x: Double): Double { val y = b[i]; b[i] = x + y * .5; if (++i == b.size) i = 0; return y - x } }
    private val tr = Array(2) { s -> intArrayOf(1116, 1188, 1277, 1356, 1422, 1491, 1557, 1617).map { Tarak(it + s * 23) }.toTypedArray() }; private val tm = Array(2) { s -> intArrayOf(556, 441, 341, 225).map { Tum(it + s * 23) }.toTypedArray() }
    private var gM = 0.0; private var gE = .8; private var zarf = 0.0

    /** n çerçeve stereo ses üret: cik[2*i], cik[2*i+1] */
    fun uret(cik: FloatArray, n: Int) {
        while (true) (sira.poll() ?: break)()
        while (true) { val v = yeni.poll() ?: break; if (voz.size < 90) { v.bas = an + (v.gecikme * hz).toLong(); voz.add(v) } }
        val muzikVar = muzikAcik && !disMuzik; if (muzikVar) muzik(n)
        val hedM = if (muzikVar) MG * ortam * kisik else 0.0; val hedE = if (efektAcik) .8 else 0.0; val hedP = if (yuz == 1) .026 else .006
        val kM = 1 - exp(-1.0 / (.12 * hz)); val kP = 1 - exp(-1.0 / (.4 * hz)); if (mod > 0) kisik += (1 - kisik) * .02 else kisik += (1 - kisik) * .004
        val ks = 2.0.pow(kok / 1200)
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
            // sürekli dem
            padG += (hedP - padG) * kP; var d = 0.0; for (k in 0..3) { padFaz[k] = kesir(padFaz[k] + padF[k] * ks * (1 + padD[k] * 5.8e-4) / hz); d += 2 * padFaz[k] - 1 }; d = padS.gec(d * padG); mL += d; mR += d; rL += d * gM; rR += d * gM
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
