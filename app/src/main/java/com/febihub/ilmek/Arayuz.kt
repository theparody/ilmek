package com.febihub.ilmek

import android.graphics.*
import kotlin.math.*

// ===== Arayüz: dokuma etiketler, dikili düğmeler, keçe pano; hepsi çizgiyle çizilir =====

class Arayuz(val o: Oyun, private val eylem: (String) -> Unit) {
    private val yz = Yazi(); private val p = Paint(Paint.ANTI_ALIAS_FLAG); private val cz = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE; strokeCap = Paint.Cap.ROUND; strokeJoin = Paint.Join.ROUND }
    private val yol = Path(); private val fp = Paint(Paint.FILTER_BITMAP_FLAG)
    private var W = 1f; private var H = 1f; private var u = 1f; private val yatay get() = W > H * 1.25f
    /** çentik ve sistem çubuğu payları (px) */ var pUst = 0f; var pAlt = 0f; var pSol = 0f; var pSag = 0f
    /** ekran yoğunluğu */ var yogun = 1f; var sakin = false

    // oyundan alınan kopya (çizim ipliğiyle yarışmasın diye kilit altında alınır)
    private var bosAd = ""; private var bosK = 0.0; private var st = St.MENU; private var puan = 0.0; private var kat = 1; private var bon = 0; private var ip = 100.0; private var kal = 0; private val guc = DoubleArray(6); private val kalan = DoubleArray(6); private var kaykay = 0; private var ay = 1.0; private var kov = 0.0; private var alt = false; private var sonsuz = false; private var ekNo = -1
    private var bil = ""; private var bilNo = 0; private var bilT = 9f; private var ipu = ""; private var ipOk = ""; private var ipT = 0f; private var renk = o.ipRenk; private var menT = 0f; private var t = 0f; private var olu = false; private var ogret = false
    fun kopya() {
        bosAd = o.bosAd; bosK = kis((o.pz - o.bosS + 20) / max(o.bosE - o.bosS + 20, 1.0)); st = o.st; puan = o.S.pu; kat = o.kat(); bon = o.S.b; ip = o.p.ip; kal = o.p.kal; guc[0] = o.p.mag / o.sure(0); guc[1] = o.p.big / o.sure(1); guc[2] = o.p.x2 / o.sure(2); guc[3] = o.p.hal / o.sure(3); kalan[0] = o.p.mag; kalan[1] = o.p.big; kalan[2] = o.p.x2; kalan[3] = o.p.hal; kalan[4] = o.p.yay; kalan[5] = o.p.kay; guc[4] = kalan[4] / o.sure(4); guc[5] = kalan[5] / o.sure(5); kaykay = o.ky.kay; ay = o.p.ay; kov = o.p.kov / KOVMA; alt = o.p.s == 1; sonsuz = o.sonsuz; renk = o.ipRenk; olu = o.p.olu > 0; ogret = o.ogretide
        if (o.bildirimNo != bilNo) { bilNo = o.bildirimNo; bil = o.bildirim; bilT = 0f }; if (o.ipuc != ipu) { ipu = o.ipuc; ipOk = o.ipucOk; ipT = 0f }
        if (o.ekranNo != ekNo) { if (ekNo < 0 || st == St.MENU && o.ekranNo != ekNo) menT = 0f; ekNo = o.ekranNo; kay = 0f; kayH = 0f; olculdu = false; basili = null; acT = 0f; if (st == St.DUKKAN) sekme = 0 }
    }

    /** mola ve seçim ekranı yerleşti: seyrek çizmek yeter */ val dingin get() = st == St.DUR && acT > .5f && !kaydi && abs(hizK) < .5f

    // ----- dokunma -----
    private class Dugme(val id: String, val l: Float, val u: Float, val r: Float, val b: Float)
    private var dug = ArrayList<Dugme>(); private var basili: String? = null; private var kay = 0f; private var kayH = 0f; private var kayMax = 0f; private var tutY = 0f; private var tutK = 0f; private var kaydi = false; private var hizK = 0f; private var sekme = 0; private var olculdu = false; private var acT = 0f
    /** true: dokunuş bir düğmeye ya da panoya gitti */
    fun bas(x: Float, y: Float): Boolean {
        val d = dug.lastOrNull { x >= it.l && x <= it.r && y >= it.u && y <= it.b }; basili = d?.id; tutY = y; tutK = kay; kaydi = false; hizK = 0f
        return d != null || st != St.KOS && st != St.MENU
    }
    fun surukle(y: Float) { if (st == St.KOS || st == St.MENU) return; if (!kaydi && abs(y - tutY) > 9 * u && kayMax > 0) { kaydi = true; basili = null; tutY = y; tutK = kay }; if (kaydi) { val k = kay; kay = kis((tutK - (y - tutY)).toDouble(), 0.0, kayMax.toDouble()).toFloat(); hizK = hizK * .6f + (kay - k) * .4f } }
    fun birak(x: Float, y: Float) {
        val b = basili; basili = null; if (kaydi) { kaydi = false; return }; if (b == null) return
        val d = dug.lastOrNull { it.id == b } ?: return; val s = 8 * u; if (x < d.l - s || x > d.r + s || y < d.u - s || y > d.b + s) return
        if (b.startsWith("sekme")) { sekme = b.last() - '0'; kay = 0f; olculdu = false; o.ses.dugme() } else eylem(b)
    }
    fun iptal() { basili = null; kaydi = false }
    private fun ekle(id: String, l: Float, ust: Float, r: Float, b: Float) { if (!kuru) dug.add(Dugme(id, l + ox, max(ust + oy, kl), r + ox, min(b + oy, kb))) }
    private var kuru = false; private var ox = 0f; private var oy = 0f; private var kl = -1e6f; private var kb = 1e6f
    private lateinit var c: Canvas; private val bos by lazy { Canvas(Bitmap.createBitmap(1, 1, Bitmap.Config.ARGB_8888)) }

    // ----- parçalar -----
    private fun dol(r: Int, a: Int = 255): Paint { p.shader = null; p.style = Paint.Style.FILL; p.color = r; if (a != 255) p.alpha = a; return p }
    private fun cizgi(r: Int, en: Float, d: Float = 0f, b: Float = d, faz: Float = 0f): Paint { cz.shader = null; cz.color = r; cz.strokeWidth = en; cz.pathEffect = if (d > 0) DashPathEffect(floatArrayOf(d, b), faz) else null; return cz }
    private val hy = Path()
    /** Android 8'in donanım çizicisi kesikli düz çizgiyi bilmez; kesikliler yol olarak çizilir */
    private fun hat(x0: Float, y0: Float, x1: Float, y1: Float, q: Paint) { if (q.pathEffect == null) c.drawLine(x0, y0, x1, y1, q) else { hy.rewind(); hy.moveTo(x0, y0); hy.lineTo(x1, y1); c.drawPath(hy, q) } }
    private var kece: Shader? = null; private var dokuma: Shader? = null
    /** keçe ve dokuma dokuları da noktası noktasına hesaplanır */
    private fun dokular() {
        val n = 96; val r = java.util.Random(5); val a = FloatArray(n * n); repeat(2600) { var x = r.nextFloat() * n; var y = r.nextFloat() * n; val w = r.nextFloat() * 6.28f; val v = (r.nextFloat() - .5f) * .5f; repeat(9) { a[(y.toInt() and 127) % n * n + (x.toInt() and 127) % n] += v; x = (x + cos(w) + n) % n; y = (y + sin(w) + n) % n } }
        kece = BitmapShader(Bitmap.createBitmap(IntArray(n * n) { val g = (1 + a[it] * .07f).coerceIn(.72f, 1.3f); (255 shl 24) or ((0x24 * g).toInt() shl 16) or ((0x33 * g).toInt() shl 8) or (0x63 * g).toInt() }, n, n, Bitmap.Config.ARGB_8888), Shader.TileMode.REPEAT, Shader.TileMode.REPEAT)
        val m = 12; val q = max(1, (u * 1.1f).roundToInt()); dokuma = BitmapShader(Bitmap.createBitmap(IntArray(m * m) { val x = it % m / q; val y = it / m / q; val k = if ((x + y) % 2 == 0) 0 else 7; val s = if (y % 2 == 0) 0 else 3; (255 shl 24) or (251 - k - s shl 16) or (247 - k - s shl 8) or (236 - k - s) }, m, m, Bitmap.Config.ARGB_8888), Shader.TileMode.REPEAT, Shader.TileMode.REPEAT)
    }
    private fun kutu(l: Float, ust: Float, r: Float, b: Float, k: Float, q: Paint) = c.drawRoundRect(l, ust, r, b, k, k, q)
    /** dokuma etiket; id boş ise yalnız süs */
    private fun etiket(cx: Float, ust: Float, s: String, id: String = "", r: Int = KIRMIZI, h: Float = 13f, en: Float = 0f, boy: Float = 46f, acik: Boolean = true): Float {
        val hh = h * u; val g = max(en * u, yz.en(s, hh) + 46 * u) / 2; val b = boy * u; val bs = id.isNotEmpty() && basili == id; val y = ust + (if (bs) 3 * u else 0f)
        if (!kuru) {
            kutu(cx - g + 2 * u, ust + 6 * u, cx + g - 2 * u, ust + b + 9 * u, 3 * u, dol(0x000000, 60)); if (!bs) kutu(cx - g, ust + 3 * u, cx + g, ust + b + 3 * u, 2 * u, dol(0xffc9ba98.toInt()))
            p.style = Paint.Style.FILL; p.color = -1; p.shader = dokuma; kutu(cx - g, y, cx + g, y + b, 2 * u, p); p.shader = null
            val d = cizgi(r, 1.7f * u, 4.5f * u, 4 * u); d.alpha = if (acik) 130 else 60; for (x in floatArrayOf(cx - g + 8 * u, cx + g - 8 * u)) hat(x, y + 7 * u, x, y + b - 6 * u, d)
            yz.orta(c, s, cx, y + (b - hh) / 2, hh, r, saydam = if (acik) 255 else 110); if (id.isNotEmpty() && acik) ekle(id, cx - g, ust - 3 * u, cx + g, ust + b + 6 * u)
        }
        return g * 2
    }
    /** dört iplikle dikilmiş yuvarlak düğme. tip 0 oynat, 1 duraklat, 2 geri */
    private fun yuvarlak(cx: Float, cy: Float, cap: Float, renk: Int, tip: Int, id: String) {
        if (kuru) return
        val r = cap * u / 2; val y = cy + (if (basili == id) r * .06f else 0f); c.save(); c.translate(cx, y); val k = r / 50; c.scale(k, k)
        p.style = Paint.Style.FILL; p.shader = RadialGradient(0f, 12f, 54f, intArrayOf(0x70000000, 0x50000000, 0), floatArrayOf(0f, .8f, 1f), Shader.TileMode.CLAMP); c.drawCircle(0f, 12f, 54f, p)
        c.drawCircle(0f, 3.5f, 47f, dol(koyult(renk, .55f)))
        p.shader = LinearGradient(-20f, -47f, 20f, 47f, koyult(renk, 1.22f), koyult(renk, .86f), Shader.TileMode.CLAMP); c.drawCircle(0f, 0f, 47f, p); p.shader = null
        c.drawCircle(0f, 0f, 45.4f, cizgi(0x55ffffff, 2f)); c.drawCircle(0f, 0f, 36f, cizgi(0x33000000, 6f)); c.drawCircle(0f, 1.6f, 38.6f, cizgi(0x30ffffff, 1.6f))
        yol.rewind(); yol.moveTo(-31f, -23f); yol.cubicTo(-24f, -33f, -11f, -39f, 3f, -38f); c.drawPath(yol, cizgi(0x80ffffff.toInt(), 5f))
        fun delik(x: Float, y2: Float) { c.drawCircle(x, y2, 7.6f, dol(0xff1a1020.toInt())); c.drawCircle(x, y2 + .6f, 7.6f, cizgi(0x40ffffff, 1.2f)) }
        val q = 0xfff7ecd6.toInt()
        when (tip) {
            1 -> for (x in floatArrayOf(-11.5f, 11.5f)) { c.drawRoundRect(x - 5.8f, -18.5f, x + 5.8f, 18.5f, 5.8f, 5.8f, dol(0xff1a1020.toInt())); c.drawRoundRect(x - 5.8f, -18f, x + 5.8f, 19f, 5.8f, 5.8f, cizgi(0x40ffffff, 1.2f)) }
            2 -> { yol.rewind(); yol.moveTo(-3f, -16f); yol.lineTo(-20f, 0f); yol.lineTo(-3f, 16f); yol.moveTo(-18f, 0f); yol.lineTo(20f, 0f); c.save(); c.translate(0f, 2.4f); c.drawPath(yol, cizgi(0x70000000, 11f)); c.restore(); c.drawPath(yol, cizgi(q, 9f)); c.drawPath(yol, cizgi(0x60805030, 1.8f, 4f, 3.6f)) }
            else -> { delik(-12f, -17f); delik(-12f, 17f); delik(19f, 0f); yol.rewind(); yol.moveTo(-12f, -17f); yol.lineTo(19f, 0f); yol.lineTo(-12f, 17f); yol.close(); c.save(); c.translate(0f, 1.6f); c.drawPath(yol, cizgi(0x50000000, 7.5f)); c.restore(); c.drawPath(yol, cizgi(q, 6f)); iplikIzi() }
        }
        c.restore(); ekle(id, cx - r * 1.08f, cy - r * 1.08f, cx + r * 1.08f, cy + r * 1.08f)
    }
    private fun iplikIzi() { c.drawPath(yol, cizgi(0x38805030, 1.1f, 2.4f, 2.2f)) }
    private fun koyult(r: Int, k: Float): Int { fun f(n: Int) = min(255, ((r shr n and 255) * k).toInt()) shl n
        return (255 shl 24) or f(16) or f(8) or f(0) }
    /** ip göstergesi: makaraya sarılı kalan ip */
    private fun makara(x: Float, y: Float, w: Float, h: Float, k: Float) {
        val a = 8 * u; val tit = if (k < .3f && !sakin) 1 + .05f * sin(t * 16) else 1f; c.save(); c.scale(tit, tit, x + w / 2, y + h / 2)
        kutu(x + u, y + 3 * u, x + w + u, y + h + 4 * u, 5 * u, dol(0, 70)); c.drawRect(x + a, y + h * .34f, x + w - a, y + h * .66f, dol(0xff6d4025.toInt()))
        val e = (w - 2 * a) * kis(k.toDouble()).toFloat()
        if (e > 0) {
            val r = argb(renk[0]); val q = argb(renk[1]); p.shader = LinearGradient(0f, y, 0f, y + h, intArrayOf(koyult(r, 1.18f), r, koyult(r, .6f)), floatArrayOf(0f, .45f, 1f), Shader.TileMode.CLAMP); p.color = -1; p.style = Paint.Style.FILL
            c.save(); c.clipRect(x + a, y, x + a + e, y + h); kutu(x + a - 3 * u, y + 1.5f * u, x + a + e, y + h - 1.5f * u, 4 * u, p); p.shader = null
            var i = 0f; while (i < e + h) { hat(x + a + i, y, x + a + i - h * .22f, y + h, cizgi(if ((i / (4.2f * u)).toInt() % 6 == 5) q else koyult(r, .72f), (if ((i / (4.2f * u)).toInt() % 6 == 5) 2f else .9f) * u)); i += 4.2f * u }
            c.restore()
        }
        for (z in floatArrayOf(x, x + w - a)) { p.shader = LinearGradient(0f, y - 2 * u, 0f, y + h + 2 * u, intArrayOf(0xffe0a768.toInt(), 0xffc98a4b.toInt(), 0xff8a5629.toInt()), floatArrayOf(0f, .4f, 1f), Shader.TileMode.CLAMP); p.color = -1; kutu(z, y - 2 * u, z + a, y + h + 2 * u, 3 * u, p); p.shader = null }
        c.restore()
    }
    private fun boncuk(x: Float, y: Float, r: Float) { c.drawCircle(x, y + 1.2f * u, r * .76f, cizgi(0x60000000, r * .5f)); c.drawCircle(x, y, r * .74f, cizgi(0xfff0a51e.toInt(), r * .52f)); yol.rewind(); yol.moveTo(x - r * .72f, y - r * .3f); yol.quadTo(x - r * .5f, y - r * .8f, x + r * .1f, y - r * .85f); c.drawPath(yol, cizgi(0xb0ffffff.toInt(), r * .16f)) }
    private fun boncukYazi(x: Float, ust: Float, s: String, h: Float, r: Int, koyu: Boolean = false): Float { val q = h * .62f * u; if (!kuru) { boncuk(x + q, ust + h * u / 2, q); yz.yaz(c, s, x + q * 2 + 7 * u, ust, h * u, r, koyu) }; return q * 2 + 7 * u + yz.en(s, h * u) }
    /** iplik topu: atölyedeki örnekler */
    private fun yumak(cx: Float, cy: Float, cap: Float, i: Int) {
        val q = Dunya.IPL[i].r.map { argb(it) }; c.save(); c.translate(cx, cy); val k = cap * u / 48; c.scale(k, k); c.drawCircle(1f, 3.5f, 23.4f, dol(0, 80)); c.drawCircle(0f, 0f, 24f, dol(koyult(q[0], .8f)))
        yol.rewind(); yol.addCircle(0f, 0f, 24f, Path.Direction.CW); c.clipPath(yol)
        fun bant(r: Int, w: Float, v: FloatArray) { for (j in -3..3) { yol.rewind(); yol.moveTo(v[0], v[1] + j * w); yol.quadTo(v[2], v[3] + j * w * 1.25f, v[4], v[5] + j * w); c.drawPath(yol, cizgi(koyult(r, .62f), 3.9f)); yol.offset(0f, -.35f); c.drawPath(yol, cizgi(r, 3f)) } }
        bant(q[0], 4f, floatArrayOf(-26f, -8f, 0f, -26f, 26f, -8f)); bant(q[1], 3.3f, floatArrayOf(-26f, 14f, -4f, -14f, 26f, -18f)); bant(q[0], 3.4f, floatArrayOf(-26f, 4f, 2f, 18f, 26f, 2f)); bant(q[2], 3.2f, floatArrayOf(-20f, 26f, 10f, 10f, 27f, 14f))
        p.style = Paint.Style.FILL; p.color = -1; p.shader = RadialGradient(-8f, -10f, 36f, intArrayOf(0x40ffffff, 0, 0x90000010.toInt()), floatArrayOf(0f, .45f, 1f), Shader.TileMode.CLAMP); c.drawCircle(0f, 0f, 24f, p); p.shader = null; c.restore()
    }
    private fun sapka(cx: Float, cy: Float, cap: Float, i: Int) {
        c.save(); c.translate(cx, cy); val k = cap * u / 48; c.scale(k, k); val r = argb(Dunya.IPL[o.ky.r].r[2]); fun y(vararg f: Float) { yol.rewind(); yol.moveTo(f[0], f[1]); var n = 2; while (n + 3 < f.size) { yol.quadTo(f[n], f[n + 1], f[n + 2], f[n + 3]); n += 4 }; yol.close() }
        val kn = 0x66000000; when (i) {
            0 -> { c.drawCircle(0f, 2f, 17f, cizgi(0x90f1e6cf.toInt(), 2.4f, 5f, 5f)); hat(-11f, 13f, 11f, -9f, cizgi(0x90f1e6cf.toInt(), 2.4f, 5f, 5f)) }
            1 -> { y(-19f, 14f, -20f, -14f, 0f, -14f, 20f, -14f, 19f, 14f); c.drawPath(yol, dol(r)); for (x in -2..2) { yol.rewind(); yol.moveTo(x * 7f, 12f); yol.quadTo(x * 8f, -6f, x * 1.5f, -14f); c.drawPath(yol, cizgi(kn, 1.6f)) }; c.drawRoundRect(-21f, 9f, 21f, 19f, 4f, 4f, dol(koyult(r, 1.25f))); for (x in -5..5) hat(x * 3.6f, 11f, x * 3.6f, 17f, cizgi(kn, 1.4f)); c.drawCircle(0f, -16f, 6.5f, dol(0xfff4efe2.toInt())) }
            2 -> { c.drawOval(-24f, 6f, 24f, 19f, dol(0xffd2a24a.toInt())); y(-13f, 12f, -14f, -15f, 0f, -15f, 14f, -15f, 13f, 12f); c.drawPath(yol, dol(0xffe8c06a.toInt())); c.drawRect(-13f, 5f, 13f, 10.5f, dol(0xffc42a30.toInt())); for (x in -3..3) hat(x * 3.4f, 4f, x * 2.4f, -11f, cizgi(0x40000000, 1f)) }
            3 -> { y(-14f, 17f, 0f, 21f, 14f, 17f, 13f, 0f, 10f, -13f, 0f, -16f, -10f, -13f, -13f, 0f, -14f, 17f); c.drawPath(yol, dol(0xffc42a30.toInt())); c.drawOval(-10f, -16f, 10f, -10f, dol(0xffde4a4a.toInt())); yol.rewind(); yol.moveTo(0f, -13f); yol.quadTo(15f, -15f, 17f, 2f); c.drawPath(yol, cizgi(0xff1a1020.toInt(), 1.8f)); hat(17f, 2f, 17f, 11f, cizgi(0xff1a1020.toInt(), 4f)) }
            4 -> { y(-17f, 16f, -18f, -9f, 0f, -9f, 18f, -9f, 17f, 16f); c.drawPath(yol, dol(0xff2f55c4.toInt())); y(-6f, 16f, -6f, -6f, 0f, -9f, 6f, -6f, 6f, 16f); c.drawPath(yol, dol(0xfff6b81c.toInt())); hat(0f, -9f, 0f, -16f, cizgi(0xff1a1020.toInt(), 2.4f)); c.drawOval(-20f, -20f, -1f, -13f, dol(0xffc42a30.toInt())); c.drawOval(1f, -20f, 20f, -13f, dol(0xffc42a30.toInt())) }
            5 -> for (q in intArrayOf(-1, 1)) { val a = argb(Dunya.IPL[o.ky.r].r[0]); y(q * 4f, 13f, q * 8f, -10f, q * 18f, -15f, q * 24f, 0f, q * 20f, 14f); c.drawPath(yol, dol(a)); y(q * 9f, 11f, q * 12f, -4f, q * 16.5f, -8f, q * 19f, 2f, q * 17f, 11f); c.drawPath(yol, dol(0xfff5b8c8.toInt())) }
            6 -> { c.drawOval(-22f, 9f, 22f, 19f, dol(0xff2a2233.toInt())); y(-12f, 14f, 0f, 18f, 12f, 14f, 12f, 0f, 14f, -17f, 0f, -21f, -14f, -17f, -12f, 0f, -12f, 14f); c.drawPath(yol, dol(0xff3a3046.toInt())); c.drawRect(-12.2f, 6f, 12.2f, 12f, dol(0xffc42a30.toInt())) }
            else -> { yol.rewind(); yol.moveTo(-18f, 15f); for (q in listOf(-20f to -9f, -10f to 2f, 0f to -14f, 10f to 2f, 20f to -9f, 18f to 15f)) yol.lineTo(q.first, q.second); yol.close(); c.drawPath(yol, dol(0xffe9b64a.toInt())); c.drawPath(yol, cizgi(0xffb7822a.toInt(), 1.6f)); for (q in listOf(-20f to -9f, 0f to -14f, 20f to -9f)) c.drawCircle(q.first, q.second, 3.4f, dol(0xffc42a30.toInt())); c.drawRect(-18f, 10f, 18f, 15f, dol(0xfffff0bd.toInt())) }
        }
        c.restore()
    }
    private fun cubuk(x: Float, y: Float, w: Float, k: Float) { hat(x, y, x + w, y, cizgi(0x40ffffff, 3.4f * u, 8 * u, 7 * u)); if (k > .01f) { c.save(); c.clipRect(x - 4 * u, y - 4 * u, x + w * k + 2 * u, y + 4 * u); hat(x, y, x + w, y, cizgi(SARI, 3.8f * u, 8 * u, 7 * u)); c.restore() } }

    /** koşunun kumaşı: her sütun yolun bir parçası, ip senin izin */
    private val kumaslar = HashMap<String, Bitmap>()
    private fun kumas(k: String, l: List<IntArray>, x0: Float, y0: Float, w0: Float, h0: Float) {
        if (kuru) return
        val b = kumaslar.getOrPut("$k/${w0.toInt()}") {
            if (kumaslar.size > 24) kumaslar.clear()
            val w = max(1, w0.toInt()); val h = max(1, h0.toInt()); val b = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888); val x = Canvas(b); val n = max(l.size, 16); val a = w.toFloat() / n; val y = h / 9f
            for (i in 0 until n) {
                val e = l.getOrNull(i) ?: intArrayOf(0, 0, 0, l.lastOrNull()?.get(3) ?: 0); val q = Dunya.D[e[3]].yol[e[1]]; fun d(j: Int, u: Float, v: Float) = x.drawRect(i * a - .5f, u * y, i * a + a + .5f, (u + v) * y, dol(argb(q[j])))
                d(0, 0f, 9f); d(if (i % 2 == 0) 2 else 1, 0f, 1f); d(if (i % 2 == 0) 1 else 2, 8f, 1f); d(3, 1.2f, .35f); d(3, 7.45f, .35f); if ((i + e[0] + 9) % 4 == 0) d(4, 3.5f, 2f); if (i % 6 == 0) d(1, 2f, 5f); if (i % 6 == 3) { d(2, 2.4f, .8f); d(2, 5.8f, .8f) }
            }
            val r = Dunya.IPL[o.ky.r].r[0]
            for ((q, en) in listOf(0x80000000.toInt() to 1.35f, 0xfffffdf4.toInt() to 1.05f, argb(r) to .74f)) { yol.rewind(); l.forEachIndexed { i, e -> val px = (i + .5f) * a; val py = h / 2f + e[0] * y * 1.8f; if (i == 0) yol.moveTo(px, py) else yol.lineTo(px, py) }; x.drawPath(yol, cizgi(q, en * y)) }
            l.forEachIndexed { i, e -> if (e[2] != 0) x.drawCircle((i + .5f) * a, h / 2f + e[0] * y * 1.8f, y * .68f, dol(if (e[2] == 1) 0xff17131c.toInt() else SARI)) }
            // iplik dokusu: atkı ve çözgü çizgileri
            var i = 0f; while (i < w) { x.drawLine(i, 0f, i, h.toFloat(), cizgi(0x1c000000, max(1f, u * .5f))); i += max(2f, 2.2f * u) }; i = 0f; while (i < h) { x.drawLine(0f, i, w.toFloat(), i, cizgi(0x18000000, max(1f, u * .5f))); i += max(2f, 2.2f * u) }; b
        }
        // saçaklar
        var i = 2 * u; while (i < h0) { hat(x0 - 5 * u, y0 + i + sin(i) * u, x0, y0 + i, cizgi(0xfff1e6cf.toInt(), 1.3f * u)); hat(x0 + w0, y0 + i, x0 + w0 + 5 * u, y0 + i + cos(i) * u, cizgi(0xfff1e6cf.toInt(), 1.3f * u)); i += 3.6f * u }
        c.drawRect(x0, y0 + 2 * u, x0 + w0, y0 + h0 + 4 * u, dol(0, 70)); c.drawBitmap(b, x0, y0, null)
    }

    /** kaydırılabilir keçe pano; icerik(x, y, genişlik) alt kenarı döndürür */
    private fun pano(l: Float, r: Float, ust: Float, alt: Float, orta: Boolean, icerik: (Float, Float, Float) -> Float) {
        val w = r - l; val ic = 24 * u; if (!olculdu) { val g = c; c = bos; kuru = true; kayH = icerik(l + ic, 0f, w - ic * 2); kuru = false; c = g; olculdu = true }
        val tam = kayH + 52 * u; val h = min(tam, alt - ust); val y0 = if (orta) ust + (alt - ust - h) / 2 else alt - h; val a = yum(0.0, .22, acT.toDouble()).toFloat(); val s = .94f + .06f * a
        kayMax = max(0f, tam - h); if (!kaydi) { kay += hizK; hizK *= .93f }; kay = kay.coerceIn(0f, kayMax)
        c.save(); if (!sakin) c.scale(s, s, (l + r) / 2, y0 + h / 2)
        kutu(l + 3 * u, y0 + 9 * u, r - 3 * u, y0 + h + 12 * u, 20 * u, dol(0, 70)); kutu(l, y0 + 3 * u, r, y0 + h + 4 * u, 18 * u, dol(0xff141d3c.toInt()))
        p.style = Paint.Style.FILL; p.color = -1; p.shader = kece; kutu(l, y0, r, y0 + h, 18 * u, p); p.shader = null
        val d = 10 * u; c.drawRoundRect(l + d, y0 + d + 1.2f * u, r - d, y0 + h - d + 1.2f * u, 10 * u, 10 * u, cizgi(0x70000000, 2.4f * u, 8 * u, 7 * u)); c.drawRoundRect(l + d, y0 + d, r - d, y0 + h - d, 10 * u, 10 * u, cizgi(0xfff0a51e.toInt(), 2.3f * u, 8 * u, 7 * u))
        kl = y0 + 14 * u; kb = y0 + h - 14 * u; c.clipRect(l + 14 * u, kl, r - 14 * u, kb); c.translate(0f, y0 + 26 * u - kay); oy = y0 + 26 * u - kay; icerik(l + ic, 0f, w - ic * 2); oy = 0f; kl = -1e6f; kb = 1e6f; c.restore()
        if (kayMax > 0) { val q = (h - 40 * u) * h / tam; val y = y0 + 20 * u + (h - 40 * u - q) * kay / kayMax; kutu(r - 6.5f * u, y, r - 3.5f * u, y + q, 2 * u, dol(0x60f1e6cf)) }
    }

    // ----- ekranlar -----
    fun ciz(t0: Canvas, w: Int, h: Int, gt: Float) {
        if (w < 2 || h < 2) return
        c = t0; val eskiU = u; if (W != w.toFloat() || H != h.toFloat()) { olculdu = false; kay = 0f }; W = w.toFloat(); H = h.toFloat(); u = min(if (yatay) min(H / 400, W / 720) else min(W / 400, H / 720), 1.7f * yogun); if (u != eskiU || kece == null) { yz.u = u; olculdu = false; kumaslar.clear(); dokular() }
        t += gt; bilT += gt; ipT += gt; acT += gt; if (st == St.MENU) menT += gt; dug = ArrayList(); ox = 0f; oy = 0f
        val a = pSol + (if (yatay) 10 else 12) * u; val b = W - pSag - (if (yatay) 10 else 12) * u; val y0 = pUst + 10 * u; val y1 = H - pAlt - 14 * u; val or = (a + b) / 2; val g = min(b - a, 400 * u) / 2; val ge = if (yatay) min(b - a, 740 * u) / 2 else g
        when (st) {
            St.MENU -> menu(a, b, y0, y1); St.KOS -> hud(a, b)
            St.DUR -> { hud(a, b); c.drawRect(0f, 0f, W, H, dol(0x0a1024, 110)); pano(or - ge, or + ge, y0, y1, true, ::molaPano) }
            St.SON -> pano(or - ge, or + ge, y0, y1, true, ::sonPano)
            else -> { val y1 = if (st == St.DUKKAN && sekme > 0) y1 - 64 * u else y1; val k = if (st == St.DUKKAN) ::dukkanPano else if (st == St.ARSIV) ::arsivPano else ::ayarPano; if (yatay) pano(max(or, b - 2 * g), b, y0, y1, true, k) else pano(or - g, or + g, H * .38f, y1, false, k) }
        }
        if (st != St.DUR) bildirimler()
        if (st == St.DUKKAN && sekme > 0) dene(if (yatay) (max(or, b - 2 * g) + b) / 2 else or, y1 - 50 * u)
    }
    /** ilk açılışta dünya hesaplanırken; hata doluysa açılamama nedeni */
    fun yukleniyor(t0: Canvas, w: Int, h: Int, gt: Float, hata: String) {
        if (w < 2 || h < 2) return
        c = t0; W = w.toFloat(); H = h.toFloat(); val e = u; u = min(if (yatay) min(H / 400, W / 720) else min(W / 400, H / 720), 1.7f * yogun); if (u != e || kece == null) { yz.u = u; dokular() }; t += gt
        p.style = Paint.Style.FILL; p.color = -1; p.shader = kece; c.drawRect(0f, 0f, W, H, p); p.shader = null; val m = W / 2; val y = H * .44f
        if (hata.isNotEmpty()) { var q = y; for (s in yz.bol("Oyun bu telefonda açılamadı.|OpenGL ES 3 gerekiyor.", 13 * u, W - 60 * u)) { yz.orta(c, s, m, q, 13 * u, KREM); q += 28 * u }; return }
        yz.orta(c, "Kumaş seriliyor", m, y, 15 * u, KREM, true); val g = 90 * u; val k = kesir(t * .55).toFloat(); hat(m - g, y + 46 * u, m + g, y + 46 * u, cizgi(0x38ffffff, 3 * u, 9 * u, 8 * u)); c.save(); c.clipRect(m - g - 4 * u, y + 40 * u, m - g + 2 * g * k, y + 52 * u); hat(m - g, y + 46 * u, m + g, y + 46 * u, cizgi(SARI, 3.4f * u, 9 * u, 8 * u)); c.restore()
        val x = m - g + 2 * g * k; hat(x, y + 46 * u, x + 22 * u, y + 46 * u - 3 * u, cizgi(0xffd8dde6.toInt(), 3 * u))
    }
    private fun menu(a: Float, b: Float, y0: Float, y1: Float) {
        val m = (a + b) / 2; val acik = yum(.1, 1.7, menT.toDouble()).toFloat(); val ky = o.ky; val dh = 1 + (if (sakin) 0f else .035f * sin(t * 3.7f))
        if (!yatay) {
            val y = y0 + max(H * .035f, 14 * u); yz.orta(c, "İlmek", m, y + 26 * u, 82 * u, KREM, true, isle = acik); yz.orta(c, "Kumaşın iki yüzü var", m, y + 140 * u, 14 * u, KREM, true)
            var q = y1 - 46 * u; etiket(m - 87 * u, q, "Arşiv", "arsiv", LACI, 13f, 160f); etiket(m + 87 * u, q, "Ayarlar", "ayar", LACI, 13f, 160f); q -= 60 * u
            etiket(m - 87 * u, q, "Atölye", "atolye", KIRMIZI, 13f, 160f); etiket(m + 87 * u, q, "Günün kilimi", "gun", KIRMIZI, 12f, 160f); q -= 32 * u
            val en = if (ky.son) ky.se else ky.e; if (en > 0 || ky.p > 0) { val s = "En iyi " + sayi(en.toDouble()); val g = yz.en(s, 11 * u); val z = sayi(ky.p.toDouble()); val g2 = 11 * .62f * 2 * u + 7 * u + yz.en(z, 11 * u); val x = m - (g + g2 + 24 * u) / 2; yz.yaz(c, s, x, q, 11 * u, KREM, true); boncukYazi(x + g + 24 * u, q, z, 11f, KREM, true); q -= 30 * u } else q -= 6 * u
            q -= 26 * u; modSec(m, q, 87 * u, 160f, 12.5f); q -= 14 * u; yuvarlak(m, q - 66 * u, 116 * dh, 0xffc42a30.toInt(), 0, "kos")
        } else {
            val s = a + (b - a) * .23f; val r = a + (b - a) * .79f; yz.orta(c, "İlmek", s, H * .3f, 58 * u, KREM, true, isle = acik); yz.orta(c, "Kumaşın iki yüzü var", s, H * .3f + 86 * u, 11 * u, KREM, true)
            val en = if (ky.son) ky.se else ky.e; if (en > 0 || ky.p > 0) { yz.orta(c, "En iyi " + sayi(en.toDouble()), s, H * .3f + 118 * u, 11 * u, KREM, true); val z = sayi(ky.p.toDouble()); boncukYazi(s - (13.6f * u + 7 * u + yz.en(z, 11 * u)) / 2, H * .3f + 143 * u, z, 11f, KREM, true) }
            yuvarlak(r, H * .24f, 112 * dh, 0xffc42a30.toInt(), 0, "kos"); val y = H * .3f + 122 * u; modSec(r, y - 72 * u, 78 * u, 146f, 12f)
            etiket(r - 78 * u, y, "Atölye", "atolye", KIRMIZI, 12f, 146f, 42f); etiket(r + 78 * u, y, "Günün kilimi", "gun", KIRMIZI, 11.5f, 146f, 42f); etiket(r - 78 * u, y + 56 * u, "Arşiv", "arsiv", LACI, 12f, 146f, 42f); etiket(r + 78 * u, y + 56 * u, "Ayarlar", "ayar", LACI, 12f, 146f, 42f)
        }
    }
    /** iki oyun türü: seçili olan sarı dikişli */
    private fun modSec(m: Float, y: Float, d: Float, en: Float, h: Float) {
        for (i in 0..1) { val x = m + (if (i == 0) -d else d); val se = o.ky.son == (i == 0); val g = en * u / 2; kutu(x - g, y - 4 * u, x + g, y + 30 * u, 9 * u, dol(if (se) 0xff22315f.toInt() else 0x22315f, if (se) 255 else 150)); if (se) c.drawRoundRect(x - g + 3 * u, y - u, x + g - 3 * u, y + 27 * u, 7 * u, 7 * u, cizgi(SARI, 2 * u, 6 * u, 5 * u))
            yz.orta(c, if (i == 0) "Sonsuz koşu" else "İp koşusu", x, y + 7 * u, h * u, if (se) SARI else KREM, saydam = if (se) 255 else 200); ekle("mod$i", x - g, y - 8 * u, x + g, y + 34 * u) }
        yz.orta(c, if (o.ky.son) (if (o.kelimeTamam) "Günün kelimesi tamam: " + o.kelime else "Günün kelimesi:  " + o.kelimeDurum()) else "İpin bitmeden bossları atlat", m, y + 39 * u, 10 * u, KREM, true)
    }
    private val GUCAD = listOf("Mıknatıs", "Dev yumak", "Sırma", "Uçan halı")
    /** güç simgesi, 48 birimlik kutuda */
    private fun gucSimge(i: Int) {
        when (i) {
            0 -> { yol.rewind(); yol.moveTo(-9f, 11f); yol.lineTo(-9f, -1f); yol.cubicTo(-9f, -13f, 9f, -13f, 9f, -1f); yol.lineTo(9f, 11f); c.drawPath(yol, cizgi(0xffc42a30.toInt(), 7f)); for (x in floatArrayOf(-9f, 9f)) hat(x, 8f, x, 12f, cizgi(0xffe8ecf2.toInt(), 7.4f)) }
            1 -> { val e = u; u = 1f; yumak(0f, 0f, 32f, o.ky.r); u = e }
            2 -> { val e = "x2"; yz.orta(c, e, 0f, -7f, 14f, 0xffb9740c.toInt()) }
            4 -> { yol.rewind(); yol.moveTo(-8f, 11f); for (n in 0..3) { yol.lineTo(8f, 8f - n * 5.5f); yol.lineTo(-8f, 5.5f - n * 5.5f) }; c.drawPath(yol, cizgi(0xff7d8796.toInt(), 3f)); hat(-10f, -13f, 10f, -13f, cizgi(KIRMIZI, 5f)); hat(-10f, 13f, 10f, 13f, cizgi(KIRMIZI, 5f)) }
            5 -> { c.save(); c.rotate(-14f); c.drawRoundRect(-17f, -5f, 17f, 4f, 5f, 5f, dol(0xfff0a51e.toInt())); for (x in floatArrayOf(-4f, 4f)) c.drawCircle(x, -.5f, 1.6f, dol(0xff1a1020.toInt())); for (x in floatArrayOf(-10f, 10f)) c.drawCircle(x, 8f, 3.8f, dol(0xff2a9d95.toInt())); c.restore() }
            else -> { for (n in 0..4) c.drawRect(-14f + n * 5.6f, -8f, -14f + n * 5.6f + 5.7f, 8f, dol(if (n % 2 == 0) 0xffc42a30.toInt() else 0xff2f55c4.toInt())); for (n in 0..4) { hat(-15f, -7f + n * 3.5f, -18f, -7f + n * 3.5f, cizgi(KIRMIZI, 1.4f)); hat(15f, -7f + n * 3.5f, 18f, -7f + n * 3.5f, cizgi(KIRMIZI, 1.4f)) } }
        }
    }
    /** eriyen halkalı güç göstergesi; son üç saniyede büyüyüp kızarır */
    private fun gucHalka(x: Float, y: Float, i: Int): Float {
        val d = kis(guc[i], 0.0, 1.0).toFloat(); val az = kalan[i] < 3; val nab = if (az && !sakin) 1 + .13f * abs(sin(kalan[i] * PI)).toFloat() else 1f; val r = 25f
        c.save(); c.translate(x + 27 * u, y + 27 * u); c.scale(u * nab, u * nab); c.drawCircle(0f, 2.5f, r + 2, dol(0, 90)); c.drawCircle(0f, 0f, r + 1.5f, dol(if (az) 0xffffd9d2.toInt() else 0xfffbf7ec.toInt())); gucSimge(i)
        c.drawCircle(0f, 0f, r, cizgi(0x40000000, 5.5f)); val n = max(2, (d * 48).toInt()); yol.rewind(); for (q in 0..n) { val a = -PI / 2 - q / n.toDouble() * d * TAU; val px = (cos(a) * r).toFloat(); val py = (sin(a) * r).toFloat(); if (q == 0) yol.moveTo(px, py) else yol.lineTo(px, py) }
        c.drawPath(yol, cizgi(if (az) 0xffe02b2b.toInt() else 0xff2a9d95.toInt(), 5.5f)); c.restore()
        yz.yaz(c, ceil(kalan[i]).toInt().toString(), x + 60 * u, y + (if (az) 15 else 18) * u, (if (az) 23 else 18) * u, if (az) 0xffff7a66.toInt() else KREM, true); return 62 * u
    }
    /** ay göstergesi: alt dünyada ne kadar kalabilirsin */
    private fun ayGoster(x: Float, y: Float) {
        val az = alt && ay < .3; val w = 104 * u; val k = ay.toFloat(); kutu(x + 14 * u, y + 5 * u, x + w, y + 17 * u, 6 * u, dol(0xff10163a.toInt(), 220)); if (k > .02f) kutu(x + 14 * u, y + 5 * u, x + 14 * u + (w - 14 * u) * k, y + 17 * u, 6 * u, dol(if (az && sin(t * 18) > 0) 0xffff7a66.toInt() else 0xff8fd8ff.toInt()))
        c.drawCircle(x + 11 * u, y + 11 * u, 11.5f * u, dol(0xff10163a.toInt())); c.drawCircle(x + 11 * u, y + 11 * u, 9 * u, dol(0xfff6f1d8.toInt())); c.drawCircle(x + 15 * u, y + 8 * u, 7.4f * u, dol(0xff10163a.toInt()))
    }
    private fun hud(a: Float, b: Float) {
        val y = pUst + 14 * u; val m = W / 2; var q = y + 2 * u
        if (!sonsuz) { makara(a, q, 106 * u, 24 * u, (ip / 100).toFloat()); q += 34 * u }
        if (alt || !sonsuz && ay < .99) { ayGoster(a, q); q += 28 * u }
        boncukYazi(a + 2 * u, q + 3 * u, sayi(bon.toDouble()), 13f, if (alt) 0xff8fd8ff.toInt() else KREM, true); if (alt) yz.yaz(c, "x3", a + 30 * u + yz.en(sayi(bon.toDouble()), 13 * u), q + 5 * u, 10 * u, 0xff8fd8ff.toInt(), true); q += 29 * u
        repeat(kal) { val x = a + 11 * u + it * 25 * u; val z = q + 9 * u; c.drawCircle(x, z + 1.6f * u, 10.5f * u, dol(0, 90)); c.drawCircle(x, z, 10.5f * u, dol(0xff1838a8.toInt())); c.drawCircle(x, z, 6.6f * u, dol(-1)); c.drawCircle(x, z, 4.6f * u, dol(0xff58b8ee.toInt())); c.drawCircle(x, z, 2.2f * u, dol(0xff10131f.toInt())); c.drawCircle(x - 4 * u, z - 5 * u, 1.8f * u, dol(-1, 170)) }; if (kal > 0) q += 28 * u
        for (i in 0..5) if (guc[i] > 0) q += gucHalka(a, q, i)
        // kaykay düğmesi: dokun ya da ekrana çift dokun
        if (sonsuz && !olu && kaykay > 0 && kalan[5] <= 0) { val x = a + 30 * u; val z = H - pAlt - 44 * u; val e = if (basili == "kaykay") .92f else 1f; c.save(); c.translate(x, z); c.scale(u * e, u * e); c.drawCircle(0f, 2.5f, 27f, dol(0, 80)); c.drawCircle(0f, 0f, 26f, dol(0xfffbf7ec.toInt(), 225)); gucSimge(5); c.restore(); yz.yaz(c, "x$kaykay", x + 32 * u, z - 6 * u, 13 * u, KREM, true); if (st == St.KOS) ekle("kaykay", x - 32 * u, z - 32 * u, x + 60 * u, z + 32 * u) }
        if (kov > 0 && !olu) { val z = H - pAlt - 74 * u; val g = 130 * u; yz.orta(c, if (sonsuz) "Kedi dibinde! Tökezleme" else "Kedi peşinde! Aşağı dal", m, z, 13 * u, 0xffffb27a.toInt(), true); kutu(m - g, z + 26 * u, m + g, z + 35 * u, 4.5f * u, dol(0xff10163a.toInt(), 200)); kutu(m - g, z + 26 * u, m - g + 2 * g * kov.toFloat(), z + 35 * u, 4.5f * u, dol(0xffe0703c.toInt())) }
        yz.orta(c, sayi(puan), m, y + 2 * u, 25 * u, KREM, true); if (kat > 1) yz.orta(c, "x$kat", m, y + 39 * u, 14 * u, SARI, true)
        if (!olu) bossCubugu(y + 62 * u)
        if (st == St.KOS && !olu) yuvarlak(b - 25 * u, y + 20 * u, 50f, 0xfff0a51e.toInt(), 1, "mola")
    }
    /** boss adı ve ne kadar kaldığı */
    private fun bossCubugu(y: Float) {
        if (bosAd.isEmpty()) return
        val m = W / 2; val g = min(120 * u, W * .3f); kutu(m - g - 10 * u, y, m + g + 10 * u, y + 38 * u, 12 * u, dol(0xff10163a.toInt(), 175)); yz.orta(c, bosAd, m, y + 5 * u, 13 * u, 0xffffc9a0.toInt(), true)
        kutu(m - g, y + 25 * u, m + g, y + 32 * u, 3.5f * u, dol(0xff2a3160.toInt())); kutu(m - g, y + 25 * u, m - g + 2 * g * max(.04f, 1 - bosK.toFloat()), y + 32 * u, 3.5f * u, dol(0xffe0503c.toInt()))
    }
    private fun bildirimler() {
        if (bilT < 1.5f && bil.isNotEmpty() && (st == St.KOS || st == St.MENU)) {
            val k = bilT / 1.5f; val s = if (sakin) 1f else if (k < .14f) .4f + .72f * k / .14f else if (k < .22f) 1.12f - .12f * (k - .14f) / .08f else 1f; val a = if (k < .1f) k * 10 else if (k > .78f) (1 - k) / .22f else 1f; var h = 18 * u; val e = yz.en(bil, h); val g = W - pSol - pSag - 40 * u; if (e > g) h *= g / e
            val y = H * (if (yatay) .25f else .205f) - (if (k > .78f) (k - .78f) * 90 * u else 0f); c.save(); c.scale(s, s, W / 2, y + h / 2); yz.orta(c, bil, W / 2, y, h, KREM, true, (a * 255).toInt().coerceIn(0, 255)); c.restore()
        }
        if (ipu.isNotEmpty() && st == St.KOS) {
            val h = 12.5f * u; val l = yz.bol(ipu, h, min(W - 90 * u, 310 * u)); val g = l.maxOf { yz.en(it, h) } / 2 + 30 * u; val ok = if (ipOk.isEmpty()) 0f else 44 * u; val b = ok + l.size * 25 * u + 24 * u; val a = min(1f, ipT * 7); val y = H * (if (ipu.startsWith("Buradan")) (if (yatay) .64f else .7f) else if (yatay) .33f else .29f) + (1 - a) * 12 * u; val m = W / 2
            kutu(m - g + 2 * u, y + 6 * u, m + g - 2 * u, y + b + 9 * u, 3 * u, dol(0, 60)); kutu(m - g, y + 3 * u, m + g, y + b + 3 * u, 2 * u, dol(0xffc9ba98.toInt())); p.color = -1; p.style = Paint.Style.FILL; p.shader = dokuma; kutu(m - g, y, m + g, y + b, 2 * u, p); p.shader = null
            for (x in floatArrayOf(m - g + 9 * u, m + g - 9 * u)) { val d = cizgi(KIRMIZI, 1.8f * u, 5 * u, 4.4f * u); d.alpha = 140; hat(x, y + 8 * u, x, y + b - 7 * u, d) }
            if (ok > 0) { val q = if (sakin) 0f else (.5f - .5f * cos(t * 7.8f)) * 9 * u; val hh = 22 * u; val e = yz.en(ipOk, hh); when (ipOk) { "<>" -> { yz.yaz(c, "<", m - 32 * u - q, y + 15 * u, hh, KIRMIZI, false); yz.yaz(c, ">", m + 19 * u + q, y + 15 * u, hh, KIRMIZI, false) }; ">" -> yz.yaz(c, ipOk, m - e / 2 + q * 1.4f, y + 15 * u, hh, KIRMIZI); "_" -> yz.yaz(c, ipOk, m - e / 2, y + 11 * u + q, hh, KIRMIZI); else -> yz.yaz(c, ipOk, m - e / 2, y + 19 * u - q, hh, KIRMIZI) } }
            l.forEachIndexed { i, s -> yz.orta(c, s, m, y + ok + 18 * u + i * 25 * u, h, KIRMIZI) }
        }
    }
    private fun gorevler(x: Float, y0: Float, w: Float): Float {
        var y = y0; if (!kuru) { yz.yaz(c, "Görev seti " + o.gorevSet, x, y, 11.5f * u, KREM, saydam = 200); val s = "Çarpan x" + o.ky.cr; yz.yaz(c, s, x + w - yz.en(s, 11.5f * u), y, 11.5f * u, SARI) }; y += 30 * u
        for (q in o.gorevler()) { val b = q.bitti; val s = if (b) "Tamam" else sayi(q.v) + "/" + sayi(q.n.toDouble()); val e = yz.en(s, 9.5f * u); var h = 10.5f * u; val gen = yz.en(q.t, h); if (gen > w - e - 14 * u) h *= (w - e - 14 * u) / gen
            if (!kuru) { yz.yaz(c, q.t, x, y, h, if (b) SARI else KREM); yz.yaz(c, s, x + w - e, y + .6f * u, 9.5f * u, SARI); cubuk(x + 2 * u, y + 20 * u, w - 4 * u, if (b) 1f else (q.v / q.n).toFloat()) }; y += 36 * u }
        return y
    }
    private fun ac(x: Float, y: Float, w: Float, ad: String, acik: Boolean, id: String): Float {
        if (!kuru) { yz.yaz(c, ad, x, y + 8 * u, 12.5f * u, KREM); val s = 58 * u; val l = x + w - s; val b = 28 * u; kutu(l, y, l + s, y + b, b / 2, dol(if (acik) 0xff2a9d95.toInt() else 0xff18213f.toInt())); c.drawRoundRect(l + 2.5f * u, y + 2.5f * u, l + s - 2.5f * u, y + b - 2.5f * u, b / 2, b / 2, cizgi(0x66ffffff, 1.4f * u, 4 * u, 4 * u))
            val z = if (acik) l + s - b / 2 else l + b / 2; c.drawCircle(z, y + b / 2 + 1.5f * u, b * .43f, dol(0, 90)); c.drawCircle(z, y + b / 2, b * .43f, dol(0xfff7ecd6.toInt())); c.drawCircle(z, y + b / 2, b * .3f, cizgi(0x28000000, 2 * u)); for (i in -1..1 step 2) for (j in -1..1 step 2) c.drawCircle(z + i * 2.6f * u, y + b / 2 + j * 2.6f * u, 1.4f * u, dol(0xff1a1020.toInt())); ekle(id, x, y - 8 * u, x + w, y + b + 8 * u) }
        return y + 46 * u
    }
    /** yatayda iki sütun, dikeyde alt alta */
    private fun ikili(x: Float, y: Float, w: Float, a: (Float, Float, Float) -> Float, b: (Float, Float, Float) -> Float): Float {
        if (!yatay) return b(x, a(x, y, w), w)
        val g = (w - 34 * u) / 2; val s = a(x, y, g); val t = b(x + g + 34 * u, y, g); if (!kuru) hat(x + w / 2, y + 6 * u, x + w / 2, max(s, t) - 6 * u, cizgi(0x50f0a51e, 2 * u, 7 * u, 7 * u)); return max(s, t)
    }
    private fun molaPano(x: Float, y0: Float, w: Float) = ikili(x, y0, w, { l, y1, g ->
        var y = y1; if (!kuru) yz.orta(c, "Mola", l + g / 2, y + 4 * u, 24 * u, KREM, true); y += 52 * u; y = gorevler(l, y, g) + 6 * u
        if (yatay) { y = ac(l, y, g, "Müzik", o.ky.muzik, "muzik"); y = ac(l, y, g, "Efektler", o.ky.efekt, "efekt") }; y
    }, { l, y1, g ->
        val m = l + g / 2; var y = y1 + (if (yatay) 34 * u else 0f); yuvarlak(m, y + 50 * u, 96f, 0xff2a9d95.toInt(), 0, "devam"); y += 104 * u; if (!kuru) yz.orta(c, "Devam et", m, y, 12 * u, KREM); y += 34 * u
        if (!yatay) { y = ac(l, y, g, "Müzik", o.ky.muzik, "muzik"); y = ac(l, y, g, "Efektler", o.ky.efekt, "efekt") + 4 * u } else y += 16 * u
        etiket(l + g * .25f, y, "Baştan", "kos", KIRMIZI, 12.5f, 146f); etiket(l + g * .75f, y, "Menü", "menu", LACI, 12.5f, 146f); y + 50 * u
    })
    private fun sonPano(x: Float, y0: Float, w: Float) = ikili(x, y0, w, { l, y1, g ->
        val m = l + g / 2; val S = o.S; val q = o.p; var y = y1 + 2 * u; val bas = if (q.yr) "Yeni rekor!" else if (o.gunluk) "Günün kilimi" else if (o.sonsuz) (if (q.yaka) "Kedi yakaladı" else "Yumak takıldı") else "Yumak söküldü"; if (!kuru) yz.orta(c, bas, m, y, 20 * u, if (q.yr) SARI else KREM, true); y += 42 * u
        if (!kuru) yz.orta(c, sayi(S.pu * kis(acT / .8)), m, y, 38 * u, KREM, true); y += 62 * u
        if (!q.yr) { if (!kuru) yz.orta(c, "En iyi " + sayi((if (o.gunluk) o.ky.gunE else if (o.sonsuz) o.ky.se else o.ky.e).toDouble()), m, y, 10.5f * u, KREM, saydam = 200); y += 26 * u }
        if (!kuru) { val h = 11f; val s1 = sayi(S.d) + " metre"; val s2 = sayi(S.b.toDouble()); val s3 = if (o.sonsuz) "x" + o.ky.cr + " çarpan" else S.f.toString() + " dalış"; val g2 = 13.7f * u + 7 * u + yz.en(s2, h * u); val top = yz.en(s1, h * u) + g2 + yz.en(s3, h * u) + 44 * u; var z = m - top / 2; yz.yaz(c, s1, z, y, h * u, KREM); z += yz.en(s1, h * u) + 22 * u; boncukYazi(z, y, s2, h, KREM); z += g2 + 22 * u; yz.yaz(c, s3, z, y, h * u, KREM) }; y += 30 * u
        kumas("son" + o.ekranNo + S.pu, if (kuru) listOf() else o.seyrelt(), l + 5 * u, y, g - 10 * u, 62 * u); y += 76 * u; if (!kuru) yz.orta(c, "Bu koşuda dokuduğun kumaş", m, y, 9 * u, KREM, saydam = 190); y + (if (yatay) 14 else 30) * u
    }, { l, y1, g ->
        val m = l + g / 2; var y = gorevler(l, y1 + (if (yatay) 6 * u else 0f), g); if (o.p.dr < 2 && o.ky.p >= o.bag) { etiket(m, y, "İpi bağla, sürdür: " + o.bag, "bagla", LACI, 11.5f, 290f, 44f); y += 62 * u } else y += (if (yatay) 34 else 4) * u
        etiket(l + 54 * u, y + 20 * u, "Menü", "menu", LACI, 12f, 108f); yuvarlak(m, y + 44 * u, 90f, 0xffc42a30.toInt(), 0, "kos"); etiket(l + g - 54 * u, y + 20 * u, "Atölye", "atolye", KIRMIZI, 12f, 108f); y + 92 * u
    })
    /** denenen iplik ya da şapka için satın alma çubuğu */
    private fun dene(m: Float, y: Float) {
        val i = o.denIp; val h = o.denS
        if (i < 0 && h < 0) { yz.orta(c, "Dokun, üzerinde gör", m, y + 16 * u, 13 * u, KREM, true); return }
        val ad = if (i >= 0) Dunya.IPL[i].ad else Dunya.SAPKA[h].ad; val f = if (i >= 0) Dunya.IPL[i].f else Dunya.SAPKA[h].f; val al = o.ky.p >= f
        etiket(m, y, if (al) "$ad: satın al, " + sayi(f.toDouble()) else "$ad için " + sayi((f - o.ky.p).toDouble()) + " boncuk daha", "al", KIRMIZI, 13f, 300f, 44f, al)
    }
    private fun baslik(x: Float, y: Float, w: Float, s: String): Float { yuvarlak(x + 20 * u, y + 15 * u, 42f, 0xfff0a51e.toInt(), 2, "geri"); if (!kuru) yz.yaz(c, s, x + 52 * u, y + 5 * u, 19 * u, KREM, true); return y + 46 * u }
    private fun dukkanPano(x: Float, y0: Float, w: Float): Float {
        var y = baslik(x, y0, w, "Atölye"); if (!kuru) { val s = sayi(o.ky.p.toDouble()); boncukYazi(x + w - (14 * .62f * 2 + 7) * u - yz.en(s, 14 * u), y0 + 8 * u, s, 14f, KREM) }
        listOf("Güçler", "İplikler", "Şapkalar").forEachIndexed { i, s -> val a = x + w * (i + .5f) / 3; if (!kuru) { yz.orta(c, s, a, y + 9 * u, 12 * u, if (i == sekme) SARI else KREM, saydam = if (i == sekme) 255 else 170); if (i == sekme) hat(a - 42 * u, y + 32 * u, a + 42 * u, y + 32 * u, cizgi(SARI, 2.6f * u, 7 * u, 6 * u)); ekle("sekme$i", a - w / 6, y - 4 * u, a + w / 6, y + 38 * u) } }; y += 52 * u
        when (sekme) {
            0 -> { if (!kuru) { yz.yaz(c, "Kaykay: " + o.ky.kay + " tane", x, y, 12.5f * u, KREM); yz.yaz(c, "Çift dokun, 30 sn korur", x, y + 21 * u, 9 * u, KREM, saydam = 185); etiket(x + w - 42 * u, y + 2 * u, "250", "kaykayal", KIRMIZI, 11f, 84f, 38f, o.ky.p >= 250) }; y += 60 * u
              Dunya.GUC.forEachIndexed { i, g ->
                val n = o.ky.g[i]; val b = Dunya.BED.getOrNull(n); fun sn(k: Int) = String.format(java.util.Locale.ROOT, "%.1f", o.sureB(i - 1, k)).replace('.', ',').removeSuffix(",0")
                val ac = if (i in 1..4) g.a + (if (b != null) ": " + sn(n) + " > " + sn(n + 1) + " sn" else ": " + sn(n) + " sn") else g.a; if (!kuru) { yz.yaz(c, g.ad, x, y, 12.5f * u, KREM); val gen = w - 96 * u; var h = 9f * u; val e = yz.en(ac, h); if (e > gen) h *= gen / e; yz.yaz(c, ac, x, y + 21 * u, h, KREM, saydam = 185); for (j in 0..4) kutu(x + j * 21 * u, y + 40 * u, x + j * 21 * u + 16 * u, y + 45 * u, 2.5f * u, dol(if (j < n) SARI else 0x40ffffff))
                    if (b != null) etiket(x + w - 42 * u, y + 2 * u, sayi(b.toDouble()), "g$i", KIRMIZI, 11f, 84f, 38f, o.ky.p >= b) else yz.yaz(c, "Tamam", x + w - yz.en("Tamam", 11 * u) - 8 * u, y + 14 * u, 11 * u, SARI) }; y += 64 * u } }
            else -> {
                val n = if (sekme == 1) Dunya.IPL.size else Dunya.SAPKA.size; val kol = if (w > 330 * u || !yatay) 3 else 3; val gw = w / kol; val gh = 104 * u
                for (i in 0 until n) { val a = x + gw * (i % kol + .5f); val b = y + gh * (i / kol); val ip = sekme == 1; val f = if (ip) Dunya.IPL[i].f else Dunya.SAPKA[i].f; val var_ = (if (ip) o.ky.k else o.ky.hk) shr i and 1 == 1; val tak = (if (ip) o.ky.r else o.ky.h) == i; val id = (if (ip) "y" else "s") + i
                    if (!kuru) { val dn = (if (ip) o.denIp else o.denS); if (dn == i || tak && dn < 0) c.drawRoundRect(a - gw / 2 + 4 * u, b - 7 * u, a + gw / 2 - 4 * u, b + gh - 14 * u, 11 * u, 11 * u, cizgi(SARI, 2.2f * u, 7 * u, 6 * u)); if (ip) yumak(a, b + 23 * u, 46f, i) else sapka(a, b + 24 * u, 44f, i); val ad = if (ip) Dunya.IPL[i].ad else Dunya.SAPKA[i].ad; var h = 9.5f * u; val e = yz.en(ad, h); if (e > gw - 14 * u) h *= (gw - 14 * u) / e; yz.orta(c, ad, a, b + 54 * u, h, KREM)
                        if (tak && (if (ip) o.denIp else o.denS) < 0) yz.orta(c, "Takılı", a, b + 72 * u, 9.5f * u, SARI) else if (var_) yz.orta(c, "Tak", a, b + 72 * u, 9.5f * u, SARI) else { val s = sayi(f.toDouble()); val g = 9.5f * .62f * 2 * u + 7 * u + yz.en(s, 9.5f * u); val al = o.ky.p >= f; boncukYazi(a - g / 2, b + 72 * u, s, 9.5f, if (al) SARI else 0xff8d93ab.toInt()) }
                        ekle(id, a - gw / 2 + 3 * u, b - 6 * u, a + gw / 2 - 3 * u, b + gh - 12 * u) } }
                y += gh * ((n + kol - 1) / kol)
            }
        }
        return y
    }
    private fun arsivPano(x: Float, y0: Float, w: Float): Float {
        var y = baslik(x, y0, w, "Kumaş arşivi")
        if (o.ky.ar.isEmpty()) { if (!kuru) yz.bol("Her koşuda bir kumaş dokursun.|En iyi on kumaşın burada asılı durur.", 11 * u, w).forEachIndexed { i, s -> yz.orta(c, s, x + w / 2, y + 16 * u + i * 26 * u, 11 * u, KREM) }; y += 130 * u; etiket(x + w / 2, y, "İlk kumaşını doku", "kos", KIRMIZI, 12.5f, 220f); return y + 52 * u }
        o.ky.ar.forEachIndexed { i, s -> val q = s.split(";"); if (!kuru) { yz.yaz(c, "${i + 1}", x, y + 3 * u, 12 * u, SARI); yz.yaz(c, sayi(q[0].toDouble()), x + 30 * u, y + 3 * u, 12 * u, KREM); val g = q[1].toIntOrNull() ?: 0; val d = "${g % 100}." + "${g / 100 % 100}".padStart(2, '0') + "." + g / 10000; yz.yaz(c, d, x + w - yz.en(d, 9 * u), y + 5 * u, 9 * u, KREM, saydam = 180) }
            kumas(s, if (kuru) listOf() else o.coz(q[2]), x + 5 * u, y + 24 * u, w - 10 * u, 50 * u); y += 92 * u }
        return y - 6 * u
    }
    private fun ayarPano(x: Float, y0: Float, w: Float): Float {
        var y = baslik(x, y0, w, "Ayarlar") + 8 * u; y = ac(x, y, w, "Müzik", o.ky.muzik, "muzik"); y = ac(x, y, w, "Efektler", o.ky.efekt, "efekt"); y = ac(x, y, w, "Titreşim", o.ky.titre, "titre") + 6 * u
        etiket(x + w / 2, y, "Öğreticiyi oynat", "ogren", LACI, 12.5f, 230f); y += 72 * u
        if (!kuru) { for ((i, q) in (if (o.ky.son) listOf("Kaydır" to "şerit değiştir, zıpla", "Aşağı" to "yuvarlan", "Çift dokun" to "kaykaya bin") else listOf("Kaydır" to "şerit değiştir, zıpla", "Aşağı" to "öbür yüze dal", "Havada aşağı" to "hızla in ve dal")).withIndex()) { yz.yaz(c, q.first, x, y + i * 25 * u, 10 * u, SARI); yz.yaz(c, q.second, x + w - yz.en(q.second, 10 * u), y + i * 25 * u, 10 * u, KREM) } }
        return y + 70 * u
    }
    companion object { const val KREM = 0xfff1e6cf.toInt(); const val SARI = 0xfff7bf4a.toInt(); const val KIRMIZI = 0xffa51f29.toInt(); const val LACI = 0xff22315f.toInt() }
}
