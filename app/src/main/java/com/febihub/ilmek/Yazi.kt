package com.febihub.ilmek

import android.graphics.*
import kotlin.math.*

// ===== İplik harfler: yazı tipi yok, her harf bir çizgi yoludur ve ilk kullanıldığında çizilir =====

class Yazi {
    private class Harf(val w: Float, val yol: Path)
    private val harf = HashMap<Char, Harf>()
    /** aksanlı harfler: gövde + işaret (c çengel, b kısa çizgi, d nokta, i iki nokta) */
    private val AK = mapOf('Ç' to "Cc", 'Ğ' to "Gb", 'İ' to "Id", 'Ö' to "Oi", 'Ş' to "Sc", 'Ü' to "Ui", 'ç' to "cc", 'ğ' to "gb", 'i' to "ıd", 'ö' to "oi", 'ş' to "sc", 'ü' to "ui", 'â' to "ah", 'î' to "ıh")
    private fun al(c: Char): Harf = harf.getOrPut(c) {
        val a = AK[c]; val b = a?.get(0) ?: c; val g = TABLO[b] ?: TABLO['?']!!; val i = g.indexOf('M'); val w = g.substring(0, i).toFloat(); val m = w / 2; var d = g.substring(i)
        if (a != null) { val y = if (b.isUpperCase()) -1.5 else .35
            d += when (a[1]) { 'd' -> "M$m ${y}v.02"; 'i' -> "M${m - .9} ${y}v.02M${m + .9} ${y}v.02"; 'b' -> "M${m - 1} ${y - .35}q1 1.1 2 0"; 'h' -> "M${m - .9} ${y + .4}L$m ${y - .4}L${m + .9} ${y + .4}"; else -> "M$m 6v.6q.9.1.5.8t-1.2.2" } }
        Harf(w, Path().also { YolOku(d, it).oku() })
    }
    private fun ara(h: Float) = if (h > 39 * u) 1.75f else 1.4f
    /** arayüz birimi (px) */ var u = 1f

    // ----- önbellekli harf resimleri: katman 0 gölge, 1 iplik, 2 kırmızı dikiş -----
    private val bellek = HashMap<Long, Bitmap>(); private val fir = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE; strokeCap = Paint.Cap.ROUND; strokeJoin = Paint.Join.ROUND }
    private val res = Paint(Paint.FILTER_BITMAP_FLAG)
    private fun resim(c: Char, h: Float, kat: Int, renk: Int, en: Float): Bitmap {
        val anahtar = (c.code.toLong() shl 48) xor ((h * 4).roundToInt().toLong() shl 34) xor (kat.toLong() shl 32) xor (((en * 10).roundToInt() and 15).toLong() shl 58) xor (renk.toLong() and 0xffffffffL)
        return bellek.getOrPut(anahtar) {
            if (bellek.size > 900) bellek.clear()
            val k = h / 6; val a = al(c); val b = Bitmap.createBitmap(ceil((a.w + 4) * k).toInt() + 1, ceil(13.5f * k).toInt() + 1, Bitmap.Config.ARGB_8888); val t = Canvas(b)
            t.scale(k, k); t.translate(2f, 3.2f); fir.color = renk; fir.strokeWidth = en; fir.pathEffect = if (kat == 2) DashPathEffect(floatArrayOf(.8f, .75f), 0f) else null; t.drawPath(a.yol, fir); b
        }
    }
    fun en(s: String, h: Float): Float { var x = 0f; for (c in s) x += if (c == ' ') 2.3f else al(c).w + ara(h); return max(0f, x - ara(h)) * h / 6 }
    /** ust: büyük harfin üst kenarı; h: büyük harf boyu. isle: 0..1 dikişin ne kadarı işlendi */
    fun yaz(t: Canvas, s: String, x: Float, ust: Float, h: Float, renk: Int, koyu: Boolean = false, saydam: Int = 255, isle: Float = 1f) {
        val k = h / 6; val iri = koyu && h > 30 * u; res.alpha = saydam
        fun kat(n: Int, r: Int, e: Float, dx: Float, dy: Float) { var q = x; for (c in s) { if (c == ' ') { q += 2.3f * k; continue }; t.drawBitmap(resim(c, h, n, r, e), q + (dx - 2) * k, ust + (dy - 3.2f) * k, res); q += (al(c).w + ara(h)) * k } }
        if (koyu) kat(0, if (iri) 0xc01a1020.toInt() else 0xe01a1020.toInt(), if (iri) 2.3f else 2.35f, .06f, if (iri) .3f else .22f)
        kat(1, renk, if (iri) 1.55f else if (koyu) 1.2f else .95f, 0f, 0f)
        if (iri) { if (isle < 1) { t.save(); t.clipRect(x - 2 * k, ust - 4 * k, x + en(s, h) * isle, ust + 10 * k) }; kat(2, 0xffc42a30.toInt(), .36f, 0f, 0f); if (isle < 1) t.restore() }
    }
    fun orta(t: Canvas, s: String, cx: Float, ust: Float, h: Float, renk: Int, koyu: Boolean = false, saydam: Int = 255, isle: Float = 1f) = yaz(t, s, cx - en(s, h) / 2, ust, h, renk, koyu, saydam, isle)
    /** genişliğe sığacak satırlara böler; | zorunlu satır sonu */
    fun bol(s: String, h: Float, g: Float): List<String> = s.split("|").flatMap { p ->
        val n = max(1, ceil(en(p, h) / g).toInt()); val hedef = if (n > 1) min(g, en(p, h) / n * 1.18f + h) else g; val l = arrayListOf("")
        for (w in p.split(" ")) { val y = if (l.last().isEmpty()) w else l.last() + " " + w; if (en(y, h) > hedef && l.last().isNotEmpty()) l.add(w) else l[l.size - 1] = y }; l }

    /** SVG yol dilinin küçük bir okuyucusu */
    private class YolOku(val d: String, val p: Path) {
        private var i = 0; private var x = 0f; private var y = 0f; private var kx = 0f; private var ky = 0f; private var bx = 0f; private var by = 0f; private var on = ' '
        private fun bos() { while (i < d.length && (d[i] == ' ' || d[i] == ',')) i++ }
        private fun s(): Float { bos(); val a = i; if (d[i] == '-') i++; var n = false; while (i < d.length && (d[i].isDigit() || d[i] == '.' && !n)) { if (d[i] == '.') n = true; i++ }; return d.substring(a, i).toFloat() }
        fun oku() {
            var k = 'M'
            while (true) {
                bos(); if (i >= d.length) break; if (d[i].isLetter()) k = d[i++]
                val r = k.isLowerCase(); val ox = if (r) x else 0f; val oy = if (r) y else 0f
                when (k.uppercaseChar()) {
                    'M' -> { x = ox + s(); y = oy + s(); bx = x; by = y; p.moveTo(x, y); k = 'L' }
                    'L' -> { x = ox + s(); y = oy + s(); p.lineTo(x, y) }
                    'H' -> { x = ox + s(); p.lineTo(x, y) }
                    'V' -> { y = oy + s(); p.lineTo(x, y) }
                    'C' -> { val a = ox + s(); val b = oy + s(); kx = ox + s(); ky = oy + s(); x = ox + s(); y = oy + s(); p.cubicTo(a, b, kx, ky, x, y) }
                    'S' -> { val a = if (on in "CS") 2 * x - kx else x; val b = if (on in "CS") 2 * y - ky else y; kx = ox + s(); ky = oy + s(); x = ox + s(); y = oy + s(); p.cubicTo(a, b, kx, ky, x, y) }
                    'Q' -> { kx = ox + s(); ky = oy + s(); x = ox + s(); y = oy + s(); p.quadTo(kx, ky, x, y) }
                    'T' -> { kx = if (on in "QT") 2 * x - kx else x; ky = if (on in "QT") 2 * y - ky else y; x = ox + s(); y = oy + s(); p.quadTo(kx, ky, x, y) }
                    'A' -> { val q = s(); s(); s(); val buyuk = s() > 0; val yon = s() > 0; val a = ox + s(); val b = oy + s(); yay(q, buyuk, yon, a, b); x = a; y = b }
                    'Z' -> { p.close(); x = bx; y = by }
                }
                on = k.uppercaseChar()
            }
        }
        /** çember yayı -> üçüncü derece eğriler */
        private fun yay(r0: Float, buyuk: Boolean, yon: Boolean, ex: Float, ey: Float) {
            val dx = (ex - x) / 2.0; val dy = (ey - y) / 2.0; val l = hypot(dx, dy); if (l == 0.0) return; val r = max(r0.toDouble(), l); val h = sqrt(max(0.0, r * r - l * l)); val q = if (buyuk == yon) -1 else 1
            val cx = x + dx - dy / l * h * q; val cy = y + dy + dx / l * h * q; var a = atan2(y - cy, x - cx); var f = atan2(ey - cy, ex - cx) - a
            if (yon && f < 0) f += TAU; if (!yon && f > 0) f -= TAU; val n = ceil(abs(f) / (PI / 2) - 1e-6).toInt(); val w = f / n; val t = 4.0 / 3 * tan(w / 4) * r
            repeat(n) { val b = a + w; p.cubicTo((cx + cos(a) * r - sin(a) * t).toFloat(), (cy + sin(a) * r + cos(a) * t).toFloat(), (cx + cos(b) * r + sin(b) * t).toFloat(), (cy + sin(b) * r - cos(b) * t).toFloat(), (cx + cos(b) * r).toFloat(), (cy + sin(b) * r).toFloat()); a = b }
        }
    }
    companion object {
        /** harf, genişlik, yol */
        private val TABLO: Map<Char, String> = """
03.8M1.9 0C.6 0 0 1.2 0 3S.6 6 1.9 6 3.8 4.8 3.8 3 3.2 0 1.9 0Z
13.8M.6 1.5L2.2 0V6
23.8M.1 1.6C.2.6.9 0 1.9 0 3 0 3.6.7 3.6 1.7 3.6 3.1 2.2 3.8 0 6H3.8
33.8M.2 1C.6.3 1.2 0 1.9 0 2.9 0 3.6.6 3.6 1.4S2.9 2.8 1.6 2.8C3 2.8 3.8 3.4 3.8 4.4S3 6 1.9 6C1 6 .4 5.7 0 4.9
43.8M2.9 6V0L0 4.2H3.8
53.8M3.4 0H.6L.3 2.7C.7 2.3 1.2 2.1 1.8 2.1 3 2.1 3.8 2.9 3.8 4S3 6 1.8 6C1 6 .4 5.7 0 5
63.8M3.4.7C3 .2 2.6 0 2.1 0 .8 0 0 1.4 0 3.6 0 5.1.8 6 1.9 6S3.8 5.2 3.8 4.1 3 2.3 2 2.3C1.1 2.3.3 2.9 0 3.7
73.8M0 0H3.8L1.3 6
83.8M1.9 2.8C.9 2.8.3 2.2.3 1.4S.9 0 1.9 0 3.5.6 3.5 1.4 2.9 2.8 1.9 2.8C.7 2.8 0 3.5 0 4.4S.8 6 1.9 6 3.8 5.3 3.8 4.4 3.1 2.8 1.9 2.8Z
93.8M.4 5.3C.8 5.8 1.2 6 1.7 6 3 6 3.8 4.6 3.8 2.4 3.8.9 3 0 1.9 0S0 .8 0 1.9.8 3.7 1.8 3.7C2.7 3.7 3.5 3.1 3.8 2.3
A4M0 6L2 0 4 6M.75 4H3.25
B3.8M0 0V6H2.2A1.6 1.6 0 0 0 2.2 2.8H0M2 2.8A1.4 1.4 0 0 0 2 0H0
C3.9M3.9 1.1C3.3.3 2.7 0 2.1 0 .8 0 0 1.2 0 3S.8 6 2.1 6C2.7 6 3.3 5.7 3.9 4.9
D4M0 0V6H1.5C3.2 6 4 4.8 4 3S3.2 0 1.5 0Z
E3.3M3.3 0H0V6H3.3M0 2.9H2.7
F3.2M3.2 0H0V6M0 2.9H2.6
G4.1M3.9 1.1C3.3.3 2.7 0 2.1 0 .8 0 0 1.2 0 3S.8 6 2.1 6 4.1 5.1 4.1 3.3H2.5
H4M0 0V6M4 0V6M0 2.9H4
I0M0 0V6
J2.8M2.8 0V4.3C2.8 5.4 2.3 6 1.4 6S0 5.4 0 4.5
K3.8M0 0V6M3.7 0L0 3.7M1.4 2.4L3.8 6
L3.1M0 0V6H3.1
M4.8M0 6V0L2.4 3.6 4.8 0V6
N4M0 6V0L4 6V0
O4.4M2.2 0C.8 0 0 1.2 0 3S.8 6 2.2 6 4.4 4.8 4.4 3 3.6 0 2.2 0Z
P3.8M0 6V0H2.1A1.7 1.7 0 0 1 2.1 3.4H0
R3.8M0 6V0H2.1A1.65 1.65 0 0 1 2.1 3.3H0M2 3.3L3.8 6
S3.8M3.6 1C3.2.3 2.6 0 1.9 0 .9 0 .2.6.2 1.5.2 3.6 3.8 2.4 3.8 4.5 3.8 5.4 3 6 2 6 1.1 6 .4 5.7 0 4.9
T4M0 0H4M2 0V6
U4M0 0V3.9C0 5.2.8 6 2 6S4 5.2 4 3.9V0
V4M0 0L2 6 4 0
Y4M0 0L2 3.1 4 0M2 3.1V6
Z3.7M0 0H3.7L0 6H3.7
a3.2M3.2 2V6M3.2 4C3.2 2.7 2.6 2 1.6 2S0 2.7 0 4 .6 6 1.6 6 3.2 5.3 3.2 4Z
b3.2M0 0V6M0 4C0 2.7.6 2 1.6 2S3.2 2.7 3.2 4 2.6 6 1.6 6 0 5.3 0 4Z
c2.8M2.8 2.8C2.5 2.2 2.1 2 1.6 2 .6 2 0 2.7 0 4S.6 6 1.6 6C2.1 6 2.5 5.8 2.8 5.2
d3.2M3.2 0V6M3.2 4C3.2 2.7 2.6 2 1.6 2S0 2.7 0 4 .6 6 1.6 6 3.2 5.3 3.2 4Z
e3.1M0 4H3.1C3.1 2.7 2.5 2 1.6 2S0 2.7 0 4 .6 6 1.6 6C2.2 6 2.7 5.8 3 5.2
f2M2.1 0C1.2 0 .8.4.8 1.3V6M0 2.2H2
g3.2M3.2 2V6.1C3.2 7.3 2.6 8 1.6 8 1 8 .5 7.8.2 7.4M3.2 4C3.2 2.7 2.6 2 1.6 2S0 2.7 0 4 .6 6 1.6 6 3.2 5.3 3.2 4Z
h3M0 0V6M0 3.7C0 2.6.7 2 1.5 2S3 2.5 3 3.5V6
ı0M0 2V6
j1M1 2V6.6C1 7.5.6 8-.1 8M1 .4V.42
k2.9M0 0V6M2.7 2L0 4.5M1.1 3.6L2.9 6
l0M0 0V6
m5M0 2V6M0 3.4C0 2.5.6 2 1.25 2S2.5 2.5 2.5 3.4V6M2.5 3.4C2.5 2.5 3.1 2 3.75 2S5 2.5 5 3.4V6
n3M0 2V6M0 3.7C0 2.6.7 2 1.5 2S3 2.5 3 3.5V6
o3.3M1.65 2C.6 2 0 2.7 0 4S.6 6 1.65 6 3.3 5.3 3.3 4 2.7 2 1.65 2Z
p3.2M0 2V8M0 4C0 2.7.6 2 1.6 2S3.2 2.7 3.2 4 2.6 6 1.6 6 0 5.3 0 4Z
r1.8M0 2V6M0 3.7C0 2.6.7 2 1.8 2
s2.7M2.5 2.7C2.2 2.2 1.8 2 1.3 2 .6 2 .1 2.4.1 3 .1 4.4 2.7 3.6 2.7 5 2.7 5.6 2.1 6 1.4 6 .8 6 .3 5.8 0 5.2
t2M.8.6V4.8C.8 5.6 1.2 6 2 6M0 2.2H1.9
u3M0 2V4.4C0 5.5.6 6 1.4 6S3 5.4 3 4.3M3 2V6
v3.2M0 2L1.6 6 3.2 2
y3.2M0 2L1.7 5.7M3.2 2L1.5 6.6C1.1 7.6.7 8 0 8
z2.8M0 2H2.8L0 6H2.8
x2.6M0 2.6L2.6 5.4M2.6 2.6L0 5.4
w4.6M0 2L1.2 6 2.3 2.8 3.4 6 4.6 2
W5.4M0 0L1.4 6 2.7 1.6 4 6 5.4 0
.0M0 5.95V6
,.3M.3 5.9L0 6.9
:0M0 2.6V2.62M0 5.95V6
!0M0 0V4M0 5.95V6
?3.2M0 1.3C.2.5.8 0 1.6 0 2.6 0 3.2.6 3.2 1.5 3.2 2.8 1.6 2.7 1.6 4.2M1.6 5.95V6
-1.8M0 3.6H1.8
+2.8M0 3.4H2.8M1.4 2V4.8
/2.2M0 6.5L2.2-.5
%4M4 0L0 6M.9.2V1.2M3.1 4.8V5.8
'0M0 0V1.1
<3.4M1.7 1.4L0 3.2 1.7 5M0 3.2H3.4
>3.4M1.7 1.4L3.4 3.2 1.7 5M3.4 3.2H0
^3.4M0 2.5L1.7.8 3.4 2.5M1.7.8V5.4
_3.4M0 3.7L1.7 5.4 3.4 3.7M1.7 5.4V.8
(1.2M1.2-.6C.4.6 0 1.7 0 3S.4 5.4 1.2 6.6
)1.2M0-.6C.8.6 1.2 1.7 1.2 3S.8 5.4 0 6.6
q3.2M3.2 2V8M3.2 4C3.2 2.7 2.6 2 1.6 2S0 2.7 0 4 .6 6 1.6 6 3.2 5.3 3.2 4Z
Q4.4M2.2 0C.8 0 0 1.2 0 3S.8 6 2.2 6 4.4 4.8 4.4 3 3.6 0 2.2 0ZM2.9 4.5L4.5 6.3
X3.9M0 0L3.9 6M3.9 0L0 6
""".trim('\n').lines().associate { it[0] to it.substring(1) }
    }
}
