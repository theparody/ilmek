package com.febihub.ilmek

import kotlin.math.*
import kotlin.random.Random

// ===== Model üretici: her nesne formülle örülür, hiçbir model dosyası yoktur =====
// köşe: konum3 normal3 renk3 malzeme uv2
// malzeme: 0 keçe, 1 sarılı iplik, 2 metal, 3 parlak, 4 ahşap, 5 ışık, 6 yumak, 7 örgü, 8 mezura, 9 ponpon
// +10: örneğin kendi rengiyle boyanır | 20-22: yumağın tek tek sarılmış telleri

const val KOSE = 12
const val ORNEK = 20

/** Köşe ve üçgen verisi ile o karede çizilecek örnekler. */
class Model(yap: Uretici.() -> Unit) {
    val v: FloatArray; val i: ShortArray
    var d = FloatArray(ORNEK * 32); var n = 0
    // çizim motorunun tuttuğu tampon numaraları
    var vao = 0; var orn = 0
    init { val u = Uretici(); u.yap(); v = u.v.copyOf(u.nv); i = ShortArray(u.ni) { u.i[it].toShort() } }
}

class Nk(val r: Double, val y: Double, val c: Renk? = null, val m: Int = -1)
fun nk(r: Double, y: Double, c: Renk? = null, m: Int = -1) = Nk(r, y, c, m)

object Rk {
    val AH = hx(0xc98a4b); val KO = hx(0x7b4a2b); val CE = hx(0xdfe4ec); val KI = hx(0xc42a30)
    val BE = doubleArrayOf(1.0, 1.0, 1.0); val SI = hx(0x17131c); val SA = hx(0xf0a51e)
    val AL = hx(0xe9b64a); val YU = hx(0xf1e6cf); val TE = hx(0x2a9d95); val MA = hx(0x3f63b5); val PE = hx(0xe0637a)
    /** eşyaların rastgele boyandığı altı renk */
    val RE = listOf(KI, SA, TE, MA, YU, PE)
}

class Uretici {
    var v = FloatArray(4096); var nv = 0
    var i = IntArray(4096); var ni = 0
    private var tm = kimlik()
    private fun kimlik() = doubleArrayOf(1.0, 0.0, 0.0, 0.0, 0.0, 1.0, 0.0, 0.0, 0.0, 0.0, 1.0, 0.0)
    val taban get() = nv / KOSE

    fun yer(x: Double = 0.0, y: Double = 0.0, z: Double = 0.0, rx: Double = 0.0, ry: Double = 0.0, rz: Double = 0.0, s: Double = 1.0) {
        tm = T(x, y, z, rx, ry, rz, s).copyOf() }
    fun carp(x: Double = 0.0, y: Double = 0.0, z: Double = 0.0, rx: Double = 0.0, ry: Double = 0.0, rz: Double = 0.0) {
        tm = mul(tm, T(x, y, z, rx, ry, rz)).copyOf() }
    fun sifir() { tm = kimlik() }

    fun kose(x: Double, y: Double, z: Double, a0: Double, b0: Double, c0: Double, k: Renk, m: Int, u: Double, w: Double) {
        val t = tm
        val a = a0 / (t[0] * t[0] + t[4] * t[4] + t[8] * t[8])
        val b = b0 / (t[1] * t[1] + t[5] * t[5] + t[9] * t[9])
        val c = c0 / (t[2] * t[2] + t[6] * t[6] + t[10] * t[10])
        var nx = t[0] * a + t[1] * b + t[2] * c; var ny = t[4] * a + t[5] * b + t[6] * c; var nz = t[8] * a + t[9] * b + t[10] * c
        var l = sqrt(nx * nx + ny * ny + nz * nz); if (l == 0.0) l = 1.0
        nx /= l; ny /= l; nz /= l
        if (nv + KOSE > v.size) v = v.copyOf(v.size * 2)
        v[nv++] = (t[0] * x + t[1] * y + t[2] * z + t[3]).toFloat()
        v[nv++] = (t[4] * x + t[5] * y + t[6] * z + t[7]).toFloat()
        v[nv++] = (t[8] * x + t[9] * y + t[10] * z + t[11]).toFloat()
        v[nv++] = nx.toFloat(); v[nv++] = ny.toFloat(); v[nv++] = nz.toFloat()
        v[nv++] = k[0].toFloat(); v[nv++] = k[1].toFloat(); v[nv++] = k[2].toFloat()
        v[nv++] = m.toFloat(); v[nv++] = u.toFloat(); v[nv++] = w.toFloat()
    }
    fun ucgen(vararg a: Int) { if (ni + a.size > i.size) i = i.copyOf(max(i.size * 2, ni + a.size)); for (x in a) i[ni++] = x }
    fun dortgen(o: Int) = ucgen(o, o + 1, o + 2, o, o + 2, o + 3)

    /** Döndürme yüzeyi. Profil yukarı doğru gider; renk ve malzeme değişene dek sürer. */
    fun torna(p: List<Nk>, n: Int = 18, k0: Renk = Rk.BE, m0: Int = 0) {
        var k = k0; var m = m0
        val no = Array(p.size - 1) { val r = p[it + 1].r - p[it].r; val y = p[it + 1].y - p[it].y; val l = hypot(r, y).let { q -> if (q == 0.0) 1.0 else q }; doubleArrayOf(y / l, -r / l) }
        fun ort(a: DoubleArray, b: DoubleArray?) = if (b == null || a[0] * b[0] + a[1] * b[1] < .55) a else birim(doubleArrayOf(a[0] + b[0], a[1] + b[1]))
        for (j in 0 until p.size - 1) {
            val q = p[j]; val w = p[j + 1]
            if (q.c != null) k = q.c; if (q.m >= 0) m = q.m
            val a = ort(no[j], no.getOrNull(j - 1)); val b = ort(no[j], no.getOrNull(j + 1)); val o = taban
            for (e in 0..n) {
                val t = e.toDouble() / n * TAU; val c = cos(t); val s = sin(t)
                kose(q.r * c, q.y, q.r * s, a[0] * c, a[1], a[0] * s, k, m, t, q.y)
                kose(w.r * c, w.y, w.r * s, b[0] * c, b[1], b[0] * s, k, m, t, w.y)
                if (e < n) { val x = o + e * 2; ucgen(x, x + 1, x + 2, x + 1, x + 3, x + 2) }
            }
        }
    }
    fun yay(r: Double, n: Int = 8, y: Double = 0.0, h: Double = 1.0) = List(n + 1) { val a = PI * (it.toDouble() / n - .5); nk(r * cos(a), y + r * sin(a) * h) }
    fun top(r: Double, k: Renk, m: Int, n: Int = 10, s: Int = 16, y: Double = 0.0, h: Double = 1.0) = torna(yay(r, n, y, h), s, k, m)

    fun kutu(x: Double, y: Double, z: Double, w: Double, h: Double, d: Double, k: Renk, m: Int = 0) {
        val ks = arrayOf(intArrayOf(-1, -1), intArrayOf(1, -1), intArrayOf(1, 1), intArrayOf(-1, 1))
        for (a in 0..2) for (s in intArrayOf(-1, 1)) {
            val o = taban
            for ((u, w2) in ks) {
                val q = DoubleArray(3); val nn = DoubleArray(3); nn[a] = s.toDouble(); q[a] = s.toDouble(); q[(a + 1) % 3] = u.toDouble(); q[(a + 2) % 3] = w2.toDouble()
                kose(x + q[0] * w / 2, y + h / 2 + q[1] * h / 2, z + q[2] * d / 2, nn[0], nn[1], nn[2], k, m, u.toDouble(), w2.toDouble())
            }
            dortgen(o)
        }
    }
    /** Eğri boyunca boru */
    fun boru(f: (Double) -> DoubleArray, n: Int, r: (Double) -> Double, g: Int, k: Renk, m: Int = 0, ref: DoubleArray = v3(0.0, 0.0, 1.0), uv: Double = 1.0) {
        val o = taban
        for (e in 0..n) {
            val t = e.toDouble() / n; val p = f(t); val q = f(t + .002)
            val d = birim(v3(q[0] - p[0], q[1] - p[1], q[2] - p[2])); val s = birim(carpim(d, ref)); val u = carpim(s, d); val R = r(t)
            for (j in 0..g) {
                val a = j.toDouble() / g * TAU; val ca = cos(a); val sa = sin(a)
                val x = s[0] * ca + u[0] * sa; val y = s[1] * ca + u[1] * sa; val z = s[2] * ca + u[2] * sa
                kose(p[0] + x * R, p[1] + y * R, p[2] + z * R, x, y, z, k, m, a, t * uv)
                if (e < n && j < g) { val b = o + e * (g + 1) + j; ucgen(b, b + 1, b + g + 1, b + 1, b + g + 2, b + g + 1) }
            }
        }
    }
    /** Dışbükey çokgenden levha */
    fun levha(p: List<DoubleArray>, d: Double, k: Renk, m: Int = 0) {
        for (s in doubleArrayOf(-1.0, 1.0)) {
            val o = taban; for (q in p) kose(q[0], q[1], s * d / 2, 0.0, 0.0, s, k, m, q[0], q[1])
            for (e in 2 until p.size) ucgen(o, o + e - 1, o + e)
        }
        for (e in p.indices) {
            val a = p[e]; val b = p[(e + 1) % p.size]; val x = b[0] - a[0]; val y = b[1] - a[1]; val o = taban
            kose(a[0], a[1], -d / 2, y, -x, 0.0, k, m, 0.0, 0.0); kose(b[0], b[1], -d / 2, y, -x, 0.0, k, m, 0.0, 0.0)
            kose(b[0], b[1], d / 2, y, -x, 0.0, k, m, 0.0, 0.0); kose(a[0], a[1], d / 2, y, -x, 0.0, k, m, 0.0, 0.0)
            dortgen(o)
        }
    }
    fun ns(vararg a: Double) = List(a.size / 2) { doubleArrayOf(a[it * 2], a[it * 2 + 1]) }
    /** Noktalardan geçen yumuşak eğri (Catmull-Rom) */
    fun egri(vararg a: Double): (Double) -> DoubleArray {
        val p = List(a.size / 3) { v3(a[it * 3], a[it * 3 + 1], a[it * 3 + 2]) }; val n = p.size
        return { t ->
            var u = kis(t, 0.0, .9999) * (n - 1); val i = floor(u).toInt(); u -= i
            val A = p[kis(i - 1, 0, n - 1)]; val B = p[kis(i, 0, n - 1)]; val C = p[kis(i + 1, 0, n - 1)]; val D = p[kis(i + 2, 0, n - 1)]
            DoubleArray(3) { e -> .5 * (2 * B[e] + (C[e] - A[e]) * u + (2 * A[e] - 5 * B[e] + 4 * C[e] - D[e]) * u * u + (3 * B[e] - A[e] - 3 * C[e] + D[e]) * u * u * u) }
        }
    }
    /** Yüzeyden çıkan ince tüyler: f(yön) -> taban noktası, renk ve malzeme verir */
    fun tuy(adet: Int, boy: Double, en: Double, tohum: Int, f: (DoubleArray) -> Triple<DoubleArray, Renk, Int>?) {
        val z = Random(tohum)
        repeat(adet) {
            val y = z.nextDouble() * 2 - 1; val t = z.nextDouble() * TAU; val r = sqrt(1 - y * y); val d = v3(r * cos(t), y, r * sin(t))
            val (p, k, m) = f(d) ?: return@repeat
            val s = birim(carpim(d, v3(z.nextDouble() - .5, z.nextDouble() - .5, z.nextDouble() - .5))); val e = carpim(s, d)
            val b = boy * (.5 + z.nextDouble()); val x = (z.nextDouble() - .5) * 1.3 * b; val o = taban
            for (q in 0..2) {
                val h = q / 2.0; val w = en * (1 - h * .85) // yana kıvrılan şerit
                for (g in doubleArrayOf(-1.0, 1.0)) kose(
                    p[0] + d[0] * b * h + e[0] * x * h * h + s[0] * w * g, p[1] + d[1] * b * h + e[1] * x * h * h + s[1] * w * g, p[2] + d[2] * b * h + e[2] * x * h * h + s[2] * w * g,
                    d[0], d[1], d[2], k, m, 0.0, 0.0)
                if (q < 2) ucgen(o + q * 2, o + q * 2 + 1, o + q * 2 + 2, o + q * 2 + 1, o + q * 2 + 3, o + q * 2 + 2)
            }
        }
    }
}

/** Bütün modeller. Boyutlar oyun birimidir: bir şerit 2 birim. */
object M {
    private val r = { x: Double -> { _: Double -> x } }
    private val AH = Rk.AH; private val KO = Rk.KO; private val CE = Rk.CE; private val KI = Rk.KI; private val BE = Rk.BE
    private val SI = Rk.SI; private val SA = Rk.SA; private val AL = Rk.AL; private val YU = Rk.YU
    private fun Uretici.pin(h: Double, rr: Double, k: Renk, m: Int = 3) { torna(listOf(nk(rr * .2, 0.0, CE, 2), nk(rr * .2, h)), 7); torna(yay(rr, 8, h), 12, k, m) }
    /** köşeleri yuvarlatılmış dikdörtgen */
    private fun yk(x: Double, y: Double, w: Double, h: Double, q: Double): List<DoubleArray> {
        val m = listOf(doubleArrayOf(x + w - q, y + q), doubleArrayOf(x + w - q, y + h - q), doubleArrayOf(x + q, y + h - q), doubleArrayOf(x + q, y + q))
        return m.flatMapIndexed { i, c -> List(5) { j -> val t = (i - 1) * PI / 2 + j * PI / 8; doubleArrayOf(c[0] + q * cos(t), c[1] + q * sin(t)) } }
    }

    val makara = Model { torna(listOf(nk(0.0, 0.0, AH, 4), nk(.78, 0.0), nk(.86, .06), nk(.86, .2), nk(.78, .26), nk(.56, .27, BE, 11), nk(.64, .5), nk(.67, 1.05), nk(.64, 1.6), nk(.56, 1.85, AH, 4), nk(.78, 1.86), nk(.86, 1.92), nk(.86, 2.06), nk(.78, 2.12), nk(.26, 2.12, KO, 4), nk(.2, 1.95), nk(0.0, 1.95)), 30) }
    val igneler = Model {
        listOf(Triple(-.68, .12, KI), Triple(-.24, -.08, SA), Triple(.2, .1, Rk.TE), Triple(.66, -.1, YU)).forEachIndexed { i, (x, q, k) ->
            yer(x, 0.0, (i % 2 - .5) * .16, q * .8, 0.0, q); pin(.86 + i % 2 * .12, .17, k) }
    }
    val topuz = Model { torna(listOf(nk(.09, 0.0, CE, 2), nk(.09, 4.0)), 8); torna(yay(.42, 12, 4.0), 20, BE, 13) }
    val dugme = Model {
        yer(rx = -PI / 2); torna(listOf(nk(0.0, -.1, BE, 13), nk(.7, -.1), nk(.9, -.08), nk(.96, 0.0), nk(.94, .1), nk(.84, .17), nk(.74, .14), nk(.68, .06), nk(0.0, .05)), 36)
        for ((x, y) in listOf(1 to 1, 1 to -1, -1 to 1, -1 to -1)) { yer(x * .2, y * .2, -.055); carp(rx = -PI / 2); torna(listOf(nk(.12, 0.0, SI, 0), nk(0.0, .012)), 14) }
        sifir(); for (s in doubleArrayOf(-1.0, 1.0)) boru({ t -> v3(kar(-.2, .2, t) * s, kar(-.2, .2, t), -.06 - .07 * sin(t * PI)) }, 8, r(.05), 8, YU, 1)
    }
    val makas = Model {
        levha(ns(-.1, -.14, .13, -.14, .2, .25, .05, 1.32, -.02, 1.4, -.1, .3), .07, CE, 2)
        boru(egri(.02, -.1, 0.0, -.12, -.34, 0.0, -.2, -.42, 0.0), 6, r(.075), 10, KI, 3)
        boru({ t -> v3(-.36 + .27 * sin(t * TAU), -.66 + .31 * cos(t * TAU), 0.0) }, 26, r(.075), 10, KI, 3)
        top(.08, AL, 2, 6, 10)
    }
    val mezura = Model {
        val y = hx(0xf6c62f)
        for (i in 0 until 28) {
            val x = i / 28.0 * 6.3 - 3.15; val X = x + .225; val z = sin(i * .75) * .09; val Z = sin(i * .75 + .75) * .09; val o = taban
            kose(x, .12, z, z - Z, 0.0, -.225, y, 8, 0.0, 0.0); kose(X, .12, Z, z - Z, 0.0, -.225, y, 8, 0.0, 0.0)
            kose(X, 1.98, Z, z - Z, 0.0, -.225, y, 8, 0.0, 0.0); kose(x, 1.98, z, z - Z, 0.0, -.225, y, 8, 0.0, 0.0); dortgen(o)
        }
        for (s in doubleArrayOf(-1.0, 1.0)) kutu(s * 3.12, .08, 0.0, .2, 1.94, .2, AL, 2)
        listOf(-2.0, 0.0, 2.0).forEachIndexed { i, x -> yer(x, 0.0, -.14, rz = if (i % 2 == 1) .05 else -.05); pin(2.2, .2, KI) }
    }
    val utu = Model {
        levha(ns(-1.7, .06, 1.5, .06, 1.85, .27, -1.7, .27), 1.15, CE, 2); levha(ns(-1.62, .27, 1.72, .27, 1.0, .86, -.1, 1.12, -1.4, 1.12), .92, BE, 13)
        levha(ns(-1.63, .3, 1.5, .3, 1.4, .4, -1.63, .4), .95, YU, 3)
        boru(egri(-1.2, 1.05, 0.0, -1.22, 1.6, 0.0, -.9, 1.86, 0.0, .1, 1.84, 0.0, .42, 1.6, 0.0, .45, .95, 0.0), 24, r(.13), 12, SI, 3)
        yer(-.1, 1.12, 0.0); torna(listOf(nk(.24, 0.0, YU, 3), nk(.24, .1), nk(0.0, .12)), 16)
    }
    val kanca = Model {
        boru(egri(-1.55, .2, 0.0, -.6, .14, 0.0, .6, .14, 0.0, 1.35, .18, 0.0, 1.66, .4, 0.0, 1.5, .66, 0.0, 1.26, .5, 0.0, 1.42, .24, .05, 1.62, .46, .05, 1.3, .8, .02, .2, .84, 0.0, -1.5, .82, 0.0), 70, r(.06), 9, CE, 2)
        yer(-1.58, .5, 0.0, rz = PI / 2); carp(-.5); levha(ns(0.0, -.16, .94, -.16, 1.0, 0.0, .94, .2, 0.0, .2, -.06, 0.0), .26, AL, 2)
    }
    val yuksuk = Model { torna(listOf(nk(.6, 0.0, BE, 12), nk(.7, 0.0), nk(.74, .05), nk(.7, .13), nk(.65, .16), nk(.64, .22), nk(.55, .8), nk(.49, .94), nk(.36, 1.02), nk(0.0, 1.05)), 30) }
    val guve = Model {
        yer(rx = .35); top(.24, hx(0xb9a48a), 9, 8, 14, 0.0, 2.1); sifir(); top(.2, hx(0xd8c6a8), 9, 8, 14, .5)
        for (s in doubleArrayOf(-1.0, 1.0)) { yer(s * .1, .55, -.16); top(.07, KI, 3, 6, 10); sifir(); boru({ t -> v3(s * (.06 + .3 * t * t), .66 + .4 * t, -.05) }, 8, r(.022), 5, SI, 0) }
    }
    val kanat = Model {
        levha(ns(0.0, -.12, .4, -.62, .8, -.6, .92, -.2, .1, .12), .03, BE, 10); levha(ns(0.0, 0.0, .95, -.12, 1.3, .45, 1.15, .72, .1, .34), .04, BE, 10)
        for ((x, y, q) in listOf(Triple(.92, .36, .17), Triple(.6, -.36, .12))) { yer(x, y, -.03, -PI / 2); torna(listOf(nk(q, 0.0, SI, 0), nk(q * .6, .006, SA), nk(q * .3, .01, YU), nk(0.0, .012)), 16) }
    }
    private fun Uretici.ponpon(rr: Double, y: Double, k: Renk, m: Int, n: Int, tohum: Int) { top(rr * .93, k, m, 12, 18, y); tuy(n, rr * .22, rr * .016, tohum) { d -> Triple(v3(d[0] * rr * .9, y + d[1] * rr * .9, d[2] * rr * .9), k, if (m > 9) 10 else 0) } }
    val kulah = Model { torna(listOf(nk(.5, 0.0, BE, 17), nk(.92, .02), nk(.98, .16), nk(.9, .3), nk(.6, 1.15), nk(.24, 1.95), nk(0.0, 2.05)), 26); ponpon(.32, 2.12, YU, 9, 260, 3) }
    val ponpon = Model { ponpon(1.0, 0.0, BE, 19, 700, 5) }
    val fermuar = Model {
        for (s in doubleArrayOf(-1.0, 1.0)) kutu(0.0, .02, s * .3, 6.5, .42, .34, BE, 10)
        for (i in 0 until 26) kutu(-3.1 + i * .248, .2, (i % 2 - .5) * .12, .15, .5, .42, AL, 2)
        kutu(2.2, .62, 0.0, .62, .14, .62, CE, 2); yer(2.2, .72, -.2, -.5); levha(ns(-.12, 0.0, .12, 0.0, .16, .42, 0.0, .52, -.16, .42), .05, CE, 2)
    }
    val kasnak = Model {
        boru({ t -> v3(4.75 * sin(t * TAU), 4.75 * cos(t * TAU), 0.0) }, 80, r(.2), 10, AH, 4); boru({ t -> v3(4.45 * sin(t * TAU), 4.45 * cos(t * TAU), 0.0) }, 80, r(.13), 8, KO, 4)
        kutu(0.0, 4.6, 0.0, .9, .55, .6, AL, 2); yer(-.8, 4.95, 0.0, rz = -PI / 2); torna(listOf(nk(0.0, 0.0, AL, 2), nk(.1, 0.0), nk(.1, 1.7), nk(.3, 1.7), nk(.3, 1.95), nk(0.0, 1.95)), 12)
    }
    val boncuk = Model { torna(List(13) { val a = (12 - it) / 12.0 * TAU - PI / 2; nk(.17 - .13 * cos(a - PI / 2), .16 * sin(a - PI / 2)) }, 20, BE, 13) }
    val top = Model { top(1.0, BE, 10) }
    val cam = Model { top(1.0, BE, 13, 14, 22) }
    /** uzaktaki yumaklar: sarım deseni gölgelendiricide */
    val yumak = Model { top(1.0, BE, 16, 18, 30) }
    /** kahramanın yumağı: yedi yönde, tek tek sarılmış gerçek teller ve hav */
    val telYumak = Model {
        val ek = listOf(v3(.2, .95, .24), v3(.85, -.3, .43), v3(-.55, .45, .7), v3(.62, .62, -.48), v3(-.75, .2, -.62), v3(.1, -.5, .86), v3(.99, .1, -.1)).map { birim(it) }
        fun g(q: Double) = v3(q, q, q)
        top(.95, g(.35), 20, 12, 20)
        ek.forEachIndexed { b, ax ->
            val s = birim(carpim(ax, if (abs(ax[1]) < .8) v3(0.0, 1.0, 0.0) else v3(1.0, 0.0, 0.0))); val u = carpim(s, ax); val R = 1.0 + (6 - b) * .013
            for (n in -4..4) {
                val f = n * 1.7 + b
                boru({ t ->
                    val a = t * TAU; val d = n * .066 + .012 * sin(a * 2 + f) + .008 * sin(a * 5 + f * 3); val q = sqrt(1 - d * d)
                    v3((ax[0] * d + (s[0] * cos(a) + u[0] * sin(a)) * q) * R, (ax[1] * d + (s[1] * cos(a) + u[1] * sin(a)) * q) * R, (ax[2] * d + (s[2] * cos(a) + u[2] * sin(a)) * q) * R)
                }, 46, r(.039), 6, g(.92 + .16 * ozet(b * 9.0 + n)), 20 + b % 3, ax)
            }
        }
        tuy(900, .1, .0045, 11) { d -> val b = ek.indexOfFirst { abs(it[0] * d[0] + it[1] * d[1] + it[2] * d[2]) < .3 }; if (b < 0) null else Triple(v3(d[0] * 1.03, d[1] * 1.03, d[2] * 1.03), g(1.25), 20 + b % 3) }
    }
    val dikis = Model { torna(listOf(nk(0.0, 0.0), nk(.7, .03), nk(1.0, .12), nk(1.0, .88), nk(.7, .97), nk(0.0, 1.0)), 9, BE, 10) }
    val sis = Model { torna(listOf(nk(0.0, 0.0, BE, 13), nk(.045, .16), nk(.045, 1.8)), 9); torna(yay(.12, 8, 1.84), 14, BE, 13) }
    val miknatis = Model {
        boru(egri(-.34, .42, 0.0, -.35, .1, 0.0, -.25, -.22, 0.0, 0.0, -.36, 0.0, .25, -.22, 0.0, .35, .1, 0.0, .34, .42, 0.0), 26, r(.13), 12, KI, 3)
        for (s in doubleArrayOf(-1.0, 1.0)) { yer(s * .34, .38, 0.0); torna(listOf(nk(0.0, 0.0, CE, 2), nk(.14, 0.0), nk(.14, .24), nk(0.0, .24)), 14) }
    }
    val nazar = Model {
        yer(rx = -PI / 2); val b = hx(0x1838a8); val l = hx(0x58b8ee)
        torna(listOf(nk(0.0, -.1, SI, 3), nk(.12, -.1, l, 3), nk(.23, -.1, BE, 3), nk(.31, -.09, b, 3), nk(.46, -.07), nk(.5, 0.0), nk(.46, .07), nk(.31, .09, BE, 3), nk(.23, .1, l, 3), nk(.12, .1, SI, 3), nk(0.0, .1)), 28)
    }
    val ok = Model { for (z in doubleArrayOf(0.0, .95)) for (s in doubleArrayOf(-1.0, 1.0)) { yer(0.0, z, 0.0); levha(ns(0.0, 0.0, s * .85, .6, s * .85, .95, 0.0, .35), .02, BE, 15) } }
    val halka = Model { for ((x, z, h) in listOf(Triple(-.4, 0.0, 1.5), Triple(.1, .12, 1.9), Triple(.45, -.1, 1.35))) boru({ t -> v3(x + .3 * cos(t * PI), h * sin(t * PI), z) }, 20, r(.1), 10, KI, 1) }
    val makine = Model {
        val k = hx(0x232a3d)
        levha(yk(-1.7, 5.2, 3.4, 4.8, .8), 2.6, k, 3); levha(yk(-.5, 7.8, 17.0, 2.5, .9), 2.0, k, 3); levha(yk(13.0, -14.0, 3.6, 23.0, .9), 2.4, k, 3)
        for ((x, y, w) in listOf(Triple(-1.2, 8.9, 2.4), Triple(-1.2, 6.1, 2.4), Triple(2.5, 8.1, 9.6), Triple(2.5, 9.7, 9.6))) levha(yk(x, y, w, .13, .05), if (x > 0) 2.1 else 2.7, AL, 2)
        for (x in doubleArrayOf(4.0, 6.2, 8.4, 10.6)) { yer(x, 8.95, -1.02, -PI / 2); torna(listOf(nk(.42, 0.0, AL, 2), nk(.3, .05), nk(.2, .02), nk(0.0, .04)), 20) }
        yer(0.0, 7.5, -1.31, -PI / 2); torna(listOf(nk(.75, 0.0, AL, 2), nk(.6, .08), nk(.35, .03), nk(0.0, .12)), 26)
        yer(16.6, 9.0, 0.0, rz = -PI / 2); torna(listOf(nk(0.0, 0.0, k, 3), nk(2.0, 0.0), nk(2.15, .2), nk(2.15, .6), nk(1.8, .75, AL, 2), nk(.4, .85), nk(0.0, .85)), 34)
        yer(0.0, 10.0, 0.0); torna(listOf(nk(.12, 0.0, CE, 2), nk(.12, .6), nk(.5, .6, AH, 4), nk(.5, .75), nk(.4, .78, KI, 1), nk(.46, 1.7), nk(.5, 1.75, AH, 4), nk(.5, 1.9), nk(0.0, 1.9)), 20)
    }
    val batan = Model { torna(listOf(nk(0.0, 0.0, CE, 2), nk(.06, .5), nk(.13, 1.3), nk(.13, 2.5), nk(.34, 2.6), nk(.34, 7.0)), 14) }
    val ayak = Model {
        kutu(-.5, .05, .2, .4, .16, 1.7, CE, 2); kutu(.5, .05, .2, .4, .16, 1.7, CE, 2); kutu(0.0, .21, .75, 1.4, .3, .45, CE, 2)
        yer(0.0, .4, .75); torna(listOf(nk(.15, 0.0, CE, 2), nk(.15, 5.4)), 12)
    }

    // ----- Android sürümüyle gelenler -----
    /** hasır sepet, içinde yumaklar */
    val sepet = Model {
        torna(listOf(nk(0.0, 0.0, hx(0xb9813f), 7), nk(.62, 0.0), nk(.7, .1), nk(.84, .7), nk(.8, 1.15), nk(.86, 1.2, hx(0x8a5527), 1), nk(.92, 1.28), nk(.86, 1.36), nk(.74, 1.3, SI, 0), nk(0.0, 1.05)), 26)
        for ((x, z, k) in listOf(Triple(-.34, -.1, KI), Triple(.32, -.16, SA), Triple(.02, .34, Rk.TE))) { yer(x, 1.38, z, x, 0.0, z); top(.36, k, 6, 12, 18) }
        sifir(); boru({ t -> v3(.84 * cos(t * PI), 1.2 + .78 * sin(t * PI), 0.0) }, 24, r(.07), 9, hx(0x8a5527), 1)
    }
    /** katlanmış kumaş yığınının iki birimlik dilimi */
    val balya = Model {
        for (i in 0..5) { val w = 1.86 - (i * 7 % 5) * .035; kutu(0.0, .01 + i * .315, 0.0, w, .285, 2.0, if (i % 3 == 1) hx(0xf1e4c8) else if (i % 3 == 2) hx(0xd8d8d8) else BE, 11) }
        for (x in doubleArrayOf(-.86, .86)) kutu(x, 1.885, 0.0, .07, .03, 1.7, SA, 9)
    }
    /** tahta cetvelden rampa: z 0'dan RAMPA'ya yükselir */
    val cetvel = Model {
        yer(0.0, 0.0, 0.0, 0.0, -PI / 2); levha(ns(0.0, 0.0, RAMPA, 0.0, RAMPA, 1.9), .93, hx(0xe2b566), 1)
        val e = -atan(1.9 / RAMPA); val b = hypot(RAMPA, 1.9); for (i in 1..14) { val t = i / 15.0; yer(-.55, t * 1.9 + .005, t * RAMPA, e); kutu(0.0, 0.0, 0.0, if (i % 5 == 0) .7 else .42, .03, .06, SI, 0) }
        for (i in 0..2) { yer(.25, (.25 + i * .25) * 1.9 + .01, (.25 + i * .25) * RAMPA, e); kutu(-.13, 0.0, -.1, .13, .03, .5, KI, 0); kutu(.13, 0.0, -.1, .13, .03, .5, KI, 0) }
    }
    val sandik = Model {
        kutu(0.0, .02, 0.0, 1.15, .52, .78, hx(0x9a5a2c), 1); yer(-.575, .54, 0.0, 0.0, 0.0, -PI / 2); torna(listOf(nk(0.0, 0.0, hx(0xb06a34), 1), nk(.39, 0.0), nk(.39, 1.15), nk(0.0, 1.15)), 20); sifir()
        for (x in doubleArrayOf(-.42, .42)) kutu(x, .0, 0.0, .13, .58, .84, AL, 2); kutu(0.0, .4, -.42, .24, .26, .08, AL, 2); top(.07, SI, 0, 6, 8, .5)
    }
    /** saray püskülü */
    val puskul = Model {
        torna(listOf(nk(.5, 0.0, BE, 11), nk(.6, .05), nk(.56, .5), nk(.42, 1.1), nk(.3, 1.35), nk(.34, 1.36, AL, 2), nk(.36, 1.42), nk(.34, 1.5), nk(.26, 1.52, BE, 11), nk(.4, 1.66), nk(.42, 1.82), nk(.3, 2.0), nk(.1, 2.08, AL, 2), nk(0.0, 2.1)), 26)
        for (i in 0 until 26) { val a = i / 26.0 * TAU; boru({ t -> v3(cos(a) * (.44 + .18 * t), 1.05 - 1.02 * t, sin(a) * (.44 + .18 * t)) }, 6, r(.045), 5, BE, 11) }
        boru({ t -> v3(.13 * sin(t * TAU), 2.2 + .13 * -cos(t * TAU), 0.0) }, 16, r(.035), 7, AL, 2)
    }
    /** ipek kozası */
    val koza = Model { yer(rz = PI / 2); top(.5, BE, 11, 14, 22, 0.0, 1.75); tuy(260, .12, .006, 9) { d -> Triple(v3(d[0] * .5, d[1] * .85, d[2] * .5), BE, 10) } }
    /** uçan halının bir şeridi */
    val haliSerit = Model { kutu(0.0, -.03, 0.0, 1.9, .06, .34, BE, 10); for (s in doubleArrayOf(-1.0, 1.0)) { kutu(s * .98, -.035, 0.0, .14, .075, .34, SA, 0); kutu(s * .42, -.032, 0.0, .1, .07, .34, YU, 0) }; kutu(0.0, -.032, 0.0, .3, .07, .18, SA, 0) }
    val sacak = Model { for (i in 0 until 15) kutu(-.95 + i * .1357, -.02, 0.0, .035, .04, .3, YU, 0) }
    /** kedi patisi: kısa tüylü bacak, dört parmak, pembe yastıkçıklar */
    val pati = Model {
        torna(listOf(nk(0.0, .02, BE, 19), nk(.6, .02), nk(.84, .2), nk(.88, .46), nk(.76, .8), nk(.55, 1.12), nk(.49, 1.5), nk(.49, 2.4)), 28)
        for (y in doubleArrayOf(1.35, 1.95)) { yer(0.0, y, 0.0); torna(listOf(nk(.48, 0.0, hx(0x9c4a1c), 9), nk(.52, .1), nk(.52, .28), nk(.48, .38)), 22) }
        for (i in 0..3) {
            val a = (i - 1.5) * .56; yer(sin(a) * .7, .33, -cos(a) * .66); top(if (i == 1 || i == 2) .34 else .3, YU, 9, 12, 16)
            yer(sin(a) * 1.0, .2, -cos(a) * .98, 1.9, -a); torna(listOf(nk(.07, 0.0, SI, 3), nk(0.0, .22)), 8)
        }
    }
    /** patinin yukarı uzayan bacağı */
    val bacak = Model { torna(listOf(nk(.49, 2.4, BE, 19), nk(.52, 30.0)), 22); for (y in 0..21) { yer(0.0, 3.0 + y * 1.25, 0.0); torna(listOf(nk(.49, 0.0, hx(0x9c4a1c), 9), nk(.54, .12), nk(.54, .36), nk(.49, .48)), 22) } }
    /** kovalayan kedinin gövdesi: yatay, başı -z yönünde */
    val govde = Model {
        val ko = hx(0x9c4a1c); yer(0.0, 0.0, -.72, PI / 2); torna(listOf(nk(0.0, 0.0, BE, 19), nk(.3, .05), nk(.43, .22), nk(.46, .55), nk(.42, .9), nk(.48, 1.2), nk(.44, 1.42), nk(.24, 1.56), nk(0.0, 1.6)), 26)
        for (y in doubleArrayOf(.38, .68, .98, 1.26)) { yer(0.0, .05, -.72 + y, PI / 2); torna(listOf(nk(.4, -.06, ko, 9), nk(.45, 0.0), nk(.45, .06), nk(.4, .12)), 22) }
        sifir(); tuy(900, .1, .007, 23) { d -> Triple(v3(d[0] * .42, d[1] * .42, d[2] * .78 + .05), BE, 10) }
    }
    /** ipe asılı üçgen flama */
    val flama = Model { levha(ns(-.42, 0.0, 0.0, -.95, .42, 0.0), .04, BE, 10); levha(ns(-.2, -.12, 0.0, -.62, .2, -.12), .055, YU, 0) }
    /** çamaşır ipine asılı desenli kilim */
    val asili = Model { kutu(0.0, -2.3, 0.0, 1.7, 2.3, .06, BE, 10); for (i in 0..4) kutu(0.0, -2.15 + i * .46, 0.0, 1.7, .11, .075, if (i % 2 == 0) YU else SA, 0); for (i in 0..2) { yer(0.0, -1.95 + i * .85, 0.0); for (s in doubleArrayOf(-1.0, 1.0)) { levha(ns(0.0, 0.0, .3, .28, 0.0, .56, -.3, .28), .08, if (s > 0) KI else Rk.TE, 0); carp(.0, .14) } }; sifir(); for (i in 0..11) kutu(-.8 + i * .145, -2.55, 0.0, .04, .28, .04, YU, 0) }
    /** çamaşır direği ve ipi, asılı kilimle bir şeridi kaplar */
    val camasir = Model {
        for (s in doubleArrayOf(-1.0, 1.0)) { yer(s * .95, 0.0, 0.0); torna(listOf(nk(.13, 0.0, AH, 4), nk(.13, .06), nk(.06, .1), nk(.06, 2.7), nk(.12, 2.74, KI, 3), nk(.12, 2.88), nk(0.0, 2.95)), 12) }
        sifir(); boru({ t -> v3(-.95 + 1.9 * t, 2.72 - .05 * sin(t * PI), 0.0) }, 10, r(.025), 6, YU, 1)
        kutu(0.0, 1.08, 0.0, 1.66, 1.6, .07, BE, 10); for (i in 0..2) kutu(0.0, 1.2 + i * .56, 0.0, 1.66, .13, .09, if (i == 1) SA else YU, 0); for (i in 0..10) kutu(-.78 + i * .156, .95, 0.0, .05, .14, .04, YU, 0)
        for (x in doubleArrayOf(-.6, .6)) kutu(x, 2.52, 0.0, .09, .3, .16, AH, 4)
        for (x in doubleArrayOf(-.4, .4)) { yer(x, 1.62, 0.0); levha(ns(0.0, 0.0, .2, .2, 0.0, .4, -.2, .2), .1, Rk.TE, 0) }
    }
    /** çıta: iki düğme ayak üstünde kırmızı beyaz tahta */
    val cita = Model {
        for (s in doubleArrayOf(-1.0, 1.0)) { yer(s * .82, 0.0, 0.0); torna(listOf(nk(.2, 0.0, AL, 2), nk(.2, .06), nk(.07, .1, AH, 4), nk(.07, 1.5), nk(.13, 1.52, AL, 2), nk(0.0, 1.66)), 14) }
        sifir(); for (i in 0..5) kutu(-.79 + i * .316, .98, -.05, .316, .4, .1, if (i % 2 == 0) KI else YU, 4)
    }
    /** yaylı ayakkabı */
    val yayli = Model { boru({ t -> v3(cos(t * TAU * 4) * .2, t * .5, sin(t * TAU * 4) * .2) }, 72, r(.045), 7, CE, 2); torna(listOf(nk(0.0, .5, KI, 3), nk(.27, .5), nk(.27, .58), nk(0.0, .6)), 18); torna(listOf(nk(0.0, -.05, KI, 3), nk(.27, -.05), nk(.27, .02), nk(0.0, .03)), 18) }
    /** ufuktan bakan dev kedi */
    val kedi = Model {
        val ko = hx(0x9c4a1c); val pe = hx(0xf29aa6)
        top(1.0, BE, 19, 22, 32, 0.0, .86)
        for (s in doubleArrayOf(-1.0, 1.0)) {
            yer(s * .58, .55, 0.0, 0.0, 0.0, -s * .42); torna(listOf(nk(.36, 0.0, BE, 19), nk(.2, .42), nk(0.0, .74)), 18)
            yer(s * .575, .56, -.11, -.1, 0.0, -s * .42); torna(listOf(nk(.24, .02, pe, 0), nk(.13, .36), nk(0.0, .58)), 14)
            yer(s * .3, -.24, -.84); top(.25, YU, 9, 12, 18, 0.0, .8)
            sifir(); for (y in -1..1) boru({ t -> v3(s * (.42 + .9 * t), -.22 + y * (.04 + .13 * t) - .06 * t * t, -.98 + .2 * t) }, 8, { t -> .011 * (1 - t * .8) }, 5, YU, 0)
        }
        yer(0.0, -.1, -1.03); top(.085, pe, 3, 8, 12, 0.0, .7)
        for (i in -1..1) { yer(i * .2, .62 - abs(i) * .03, -.62, -.72, 0.0, i * -.22); torna(listOf(nk(.055, 0.0, ko, 0), nk(.06, .1), nk(.0, .36)), 8) }
        tuy(1500, .09, .006, 21) { d -> Triple(v3(d[0] * .98, d[1] * .84, d[2] * .98), BE, 10) }
    }
    // şapkalar: tabanı y=0, yarıçapı yumağa göre
    val bere = Model { torna(listOf(nk(.8, -.06, BE, 17), nk(.88, .02), nk(.88, .22), nk(.8, .26), nk(.72, .5), nk(.42, .78), nk(0.0, .86)), 28); ponpon(.26, .98, YU, 9, 260, 31) }
    val fes = Model { torna(listOf(nk(.62, 0.0, hx(0xb01e2a), 0), nk(.5, .72), nk(.46, .76), nk(0.0, .78)), 26); boru(egri(0.0, .8, 0.0, .2, .84, 0.0, .46, .76, 0.0, .56, .45, 0.0, .58, .2, 0.0), 16, r(.025), 6, SI, 1); yer(.58, -.08, 0.0); torna(listOf(nk(.09, 0.0, SI, 1), nk(.05, .26), nk(0.0, .32)), 12) }
    val tac = Model { torna(listOf(nk(.62, 0.0, AL, 2), nk(.66, .02), nk(.66, .2), nk(.6, .22)), 28); for (i in 0..6) { val a = i / 7.0 * TAU; yer(sin(a) * .63, .16, cos(a) * .63, 0.0, a); levha(ns(-.24, 0.0, .24, 0.0, 0.0, .48), .05, AL, 2); yer(sin(a) * .63, .66, cos(a) * .63); top(.065, if (i % 2 == 0) KI else Rk.TE, 3, 6, 10) } }
    val hasir = Model { torna(listOf(nk(0.0, -.02, hx(0xd9a24a), 11), nk(1.18, -.04), nk(1.22, 0.0), nk(1.16, .04), nk(.64, .08), nk(.62, .1, KI, 0), nk(.61, .24), nk(.6, .25, hx(0xd9a24a), 11), nk(.52, .5), nk(.3, .6), nk(0.0, .61)), 34) }
    val silindir = Model { torna(listOf(nk(0.0, 0.0, SI, 3), nk(.9, .02), nk(.94, .07), nk(.6, .09), nk(.58, .1, KI, 0), nk(.58, .24), nk(.57, .25, SI, 3), nk(.62, .95), nk(.58, 1.0), nk(0.0, 1.0)), 30) }
    val pervane = Model { torna(listOf(nk(.76, -.05, KI, 0), nk(.78, 0.0), nk(.62, .34), nk(.3, .56), nk(0.0, .62)), 26); torna(listOf(nk(.8, -.05, SA, 0), nk(.86, 0.0), nk(.8, .06)), 26); torna(listOf(nk(.035, .6, CE, 2), nk(.035, .86)), 8) }
    val pal = Model { for (s in doubleArrayOf(-1.0, 1.0)) { yer(rx = s * .5); levha(ns(0.0, -.07, s * .62, -.12, s * .7, 0.0, s * .62, .12, 0.0, .07), .03, if (s > 0) Rk.TE else SA, 3) }; sifir(); top(.07, KI, 3, 6, 10) }
    val kulak = Model { for (s in doubleArrayOf(-1.0, 1.0)) { yer(s * .5, -.16, 0.0, 0.0, 0.0, -s * .4); torna(listOf(nk(.27, 0.0, BE, 19), nk(.15, .32), nk(0.0, .56)), 16); yer(s * .5, -.14, .08, .1, 0.0, -s * .4); torna(listOf(nk(.17, .02, hx(0xf29aa6), 0), nk(.09, .26), nk(0.0, .42)), 12) } }

    val hepsi: List<Model> = listOf(balya, cetvel, sandik, makara, igneler, topuz, dugme, makas, mezura, utu, kanca, yuksuk, guve, kanat, kulah, ponpon, fermuar, kasnak, boncuk, top, cam, yumak, telYumak, dikis, sis,
        miknatis, nazar, ok, halka, makine, batan, ayak, sepet, puskul, koza, haliSerit, sacak, pati, bacak, kedi, govde, flama, asili, camasir, cita, yayli, bere, fes, tac, hasir, silindir, pervane, pal, kulak)
}
