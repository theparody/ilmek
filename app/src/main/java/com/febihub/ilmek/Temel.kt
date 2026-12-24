package com.febihub.ilmek

import kotlin.math.*
import kotlin.random.Random

// ===== Yardımcılar: matematik, renk, 3x4 dönüşümler =====

const val TAU = PI * 2
typealias Mat = DoubleArray
typealias Renk = DoubleArray

fun kis(x: Double, a: Double = 0.0, b: Double = 1.0) = if (x < a) a else if (x > b) b else x
fun kis(x: Int, a: Int, b: Int) = if (x < a) a else if (x > b) b else x
fun kar(a: Double, b: Double, t: Double) = a + (b - a) * t
fun yum(a: Double, b: Double, x: Double): Double { val t = kis((x - a) / (b - a)); return t * t * (3 - 2 * t) }
fun kesir(x: Double) = x - floor(x)
fun mod(x: Double, m: Double) = ((x % m) + m) % m
fun ozet(n: Double) = kesir(sin(n * 127.1 + 3.7) * 43758.5453)

/** Yalnızca görsel etkiler için; yol üretici kendi tohumlu üretecini kullanır. */
val zar: Random = Random(System.nanoTime())
fun rast(a: Double, b: Double) = a + zar.nextDouble() * (b - a)
fun rast(b: Double) = zar.nextDouble() * b
fun <T> sec(l: List<T>) = l[zar.nextInt(l.size)]

/** sRGB onaltılık renk -> doğrusal renk */
fun hx(h: Int): Renk = doubleArrayOf(
    ((h shr 16 and 255) / 255.0).pow(2.2), ((h shr 8 and 255) / 255.0).pow(2.2), ((h and 255) / 255.0).pow(2.2))
fun Renk.kat(k: Double): Renk = DoubleArray(3) { this[it] * k }
/** doğrusal renk -> 0xAARRGGBB */
fun argb(c: Renk, a: Int = 255): Int {
    fun k(v: Double) = min(255.0, max(0.0, v).pow(1 / 2.2) * 255).toInt()
    return (a shl 24) or (k(c[0]) shl 16) or (k(c[1]) shl 8) or k(c[2])
}

fun v3(x: Double, y: Double, z: Double) = doubleArrayOf(x, y, z)
fun birim(v: DoubleArray): DoubleArray {
    var l = 0.0; for (x in v) l += x * x; l = sqrt(l); if (l == 0.0) l = 1.0
    return DoubleArray(v.size) { v[it] / l }
}
fun carpim(a: DoubleArray, b: DoubleArray) = doubleArrayOf(
    a[1] * b[2] - a[2] * b[1], a[2] * b[0] - a[0] * b[2], a[0] * b[1] - a[1] * b[0])

/** Kare başına çöp üretmemek için dönüşüm havuzu; her karede sıfırlanır. */
object Havuz {
    private val l = ArrayList<Mat>(4096)
    private var n = 0
    fun al(): Mat { if (n == l.size) l.add(DoubleArray(12)); return l[n++] }
    fun sifirla() { n = 0 }
}

/** konum, dönüş (Y*X*Z), ölçek */
fun T(x: Double = 0.0, y: Double = 0.0, z: Double = 0.0, rx: Double = 0.0, ry: Double = 0.0, rz: Double = 0.0,
      sx: Double = 1.0, sy: Double = sx, sz: Double = sx): Mat {
    val a = cos(ry); val b = sin(ry); val c = cos(rx); val d = sin(rx); val e = cos(rz); val f = sin(rz)
    val m = Havuz.al()
    m[0] = (a * e + b * d * f) * sx; m[1] = (b * d * e - a * f) * sy; m[2] = b * c * sz; m[3] = x
    m[4] = c * f * sx; m[5] = c * e * sy; m[6] = -d * sz; m[7] = y
    m[8] = (a * d * f - b * e) * sx; m[9] = (b * f + a * d * e) * sy; m[10] = a * c * sz; m[11] = z
    return m
}
fun mul(a: Mat, b: Mat): Mat {
    val r = Havuz.al()
    var i = 0
    while (i < 12) {
        for (j in 0..3) r[i + j] = a[i] * b[j] + a[i + 1] * b[j + 4] + a[i + 2] * b[j + 8] + (if (j == 3) a[i + 3] else 0.0)
        i += 4
    }
    return r
}
/** a noktasından b noktasına uzanan birim-y modeli */
fun kol(ax: Double, ay: Double, az: Double, bx: Double, by: Double, bz: Double, r: Double): Mat {
    val dx = bx - ax; val dy = by - ay; val dz = bz - az
    var l = sqrt(dx * dx + dy * dy + dz * dz); if (l == 0.0) l = 1.0
    val ux = dx / l; val uy = dy / l; val uz = dz / l
    // yan eksen
    var xx: Double; var xy: Double; var xz: Double
    if (abs(uy) < .9) { xx = -uz; xy = 0.0; xz = ux } else { xx = 0.0; xy = uz; xz = -uy }
    l = sqrt(xx * xx + xy * xy + xz * xz); if (l == 0.0) l = 1.0
    xx /= l; xy /= l; xz /= l
    val zx = xy * uz - xz * uy; val zy = xz * ux - xx * uz; val zz = xx * uy - xy * ux
    val m = Havuz.al()
    m[0] = xx * r; m[1] = dx; m[2] = zx * r; m[3] = ax
    m[4] = xy * r; m[5] = dy; m[6] = zy * r; m[7] = ay
    m[8] = xz * r; m[9] = dz; m[10] = zz * r; m[11] = az
    return m
}
fun mul4(a: DoubleArray, b: DoubleArray) = DoubleArray(16) { n ->
    val c = n / 4; val i = n % 4; var s = 0.0
    for (k in 0..3) s += a[k * 4 + i] * b[c * 4 + k]
    s
}

/** 1234567 -> 1.234.567 */
fun sayi(n: Double): String {
    val s = floor(n).toLong().toString(); val b = StringBuilder()
    for (i in s.indices) { if (i > 0 && (s.length - i) % 3 == 0) b.append('.'); b.append(s[i]) }
    return b.toString()
}
