package com.febihub.ilmek

import android.opengl.GLES20.*
import android.opengl.GLES30.*
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.nio.FloatBuffer
import kotlin.math.*

// ===== OpenGL ES 3 çizim motoru =====

/** Gölgelendiricilere giden değerler */
class Degerler {
    val f = HashMap<String, FloatArray>()
    val i = hashMapOf("uSh" to 0, "uT" to 1, "uB2" to 2)
    init {
        for ((k, n) in listOf("uV" to 16, "uL" to 16, "uE" to 3, "uS" to 30, "uW" to 4, "uC" to 4, "uP" to 4, "uB" to 4, "uK" to 4, "uY" to 12, "uH" to 32, "uD" to 4, "uF" to 4, "uA" to 60, "uQ" to 24)) f[k] = FloatArray(n)
    }
    fun yaz(k: String, vararg v: Double) { val a = f[k]!!; for (n in v.indices) a[n] = v[n].toFloat() }
    fun yaz(k: String, v: DoubleArray, o: Int) { val a = f[k]!!; for (n in v.indices) a[o + n] = v[n].toFloat() }
}

class Kamera(var x: Double = 0.0, var y: Double = 2.0, var z: Double = -5.4, var yaw: Double = 0.0, var pit: Double = .06, var rol: Double = 0.0,
             var fov: Double = .75, var don: Double = 0.0, var k: Double = 0.0, var egri: Double = 0.0)

class Motor(val u: Degerler) {
    private class Prog(val p: Int, val f: List<() -> Unit>) { fun kullan() { glUseProgram(p); for (x in f) x() } }
    private class Hedef(val t: Int, val f: Int, val w: Int, val h: Int)
    private lateinit var pNesne: Prog; private lateinit var pGolge: Prog; private lateinit var pYol: Prog; private lateinit var pTepe: Prog
    private lateinit var pGok: Prog; private lateinit var pBulanik: Prog; private lateinit var pSon: Prog
    private var hedefler = listOf<Hedef>(); private var cokF = 0; private val cokR = IntArray(2)
    private var golgeT = 0; private var golgeF = 0; private var golgeB = 1024
    private var yolV = 0; private var yolN = 0; private var tepeV = 0; private var tepeN = 0
    private var tampon: FloatBuffer = ayir(ORNEK * 512)
    var ekW = 1; var ekH = 1; var W = 2; var H = 2; var hazir = false
    /** 0 en iyi; yavaş cihazda büyür */
    var kalite = 0
    private var ornekSayisi = 4

    private fun ayir(n: Int): FloatBuffer = ByteBuffer.allocateDirect(n * 4).order(ByteOrder.nativeOrder()).asFloatBuffer()
    private fun bir(f: (IntArray) -> Unit): Int { val a = IntArray(1); f(a); return a[0] }

    private fun prog(v: String, f: String): Prog {
        val p = glCreateProgram()
        for ((t, s) in listOf(GL_VERTEX_SHADER to v, GL_FRAGMENT_SHADER to f)) {
            val h = glCreateShader(t); glShaderSource(h, Golge.BAS + s); glCompileShader(h)
            if (bir { glGetShaderiv(h, GL_COMPILE_STATUS, it, 0) } == 0) throw RuntimeException("Gölgelendirici: " + glGetShaderInfoLog(h))
            glAttachShader(p, h)
        }
        glLinkProgram(p)
        if (bir { glGetProgramiv(p, GL_LINK_STATUS, it, 0) } == 0) throw RuntimeException("Program: " + glGetProgramInfoLog(p))
        val l = ArrayList<() -> Unit>()
        for (n in 0 until bir { glGetProgramiv(p, GL_ACTIVE_UNIFORMS, it, 0) }) {
            val boy = IntArray(1); val tip = IntArray(1); val ad = glGetActiveUniform(p, n, boy, 0, tip, 0)
            val yer = glGetUniformLocation(p, ad); val k = ad.substringBefore('['); val a = u.f[k]; val s = boy[0]
            when (tip[0]) {
                GL_FLOAT_MAT4 -> l.add { glUniformMatrix4fv(yer, 1, false, a!!, 0) }
                GL_FLOAT_VEC4 -> l.add { glUniform4fv(yer, s, a!!, 0) }
                GL_FLOAT_VEC3 -> l.add { glUniform3fv(yer, s, a!!, 0) }
                else -> { val v2 = u.i[k]!!; l.add { glUniform1i(yer, v2) } }
            }
        }
        return Prog(p, l)
    }
    private fun vao(d: FloatArray, ix: ShortArray, oz: IntArray, m: Model?): Int {
        val a = bir { glGenVertexArrays(1, it, 0) }; glBindVertexArray(a)
        val b = IntArray(3); glGenBuffers(3, b, 0)
        val fb = ayir(d.size); fb.put(d).position(0); glBindBuffer(GL_ARRAY_BUFFER, b[0]); glBufferData(GL_ARRAY_BUFFER, d.size * 4, fb, GL_STATIC_DRAW)
        val st = oz.sum() * 4; var o = 0
        oz.forEachIndexed { i, n -> glEnableVertexAttribArray(i); glVertexAttribPointer(i, n, GL_FLOAT, false, st, o); o += n * 4 }
        val sb = ByteBuffer.allocateDirect(ix.size * 2).order(ByteOrder.nativeOrder()).asShortBuffer(); sb.put(ix).position(0)
        glBindBuffer(GL_ELEMENT_ARRAY_BUFFER, b[1]); glBufferData(GL_ELEMENT_ARRAY_BUFFER, ix.size * 2, sb, GL_STATIC_DRAW)
        if (m != null) {
            m.vao = a; m.orn = b[2]; glBindBuffer(GL_ARRAY_BUFFER, b[2])
            for (i in 0..4) { glEnableVertexAttribArray(4 + i); glVertexAttribPointer(4 + i, 4, GL_FLOAT, false, ORNEK * 4, i * 16); glVertexAttribDivisor(4 + i, 1) }
        }
        glBindVertexArray(0); return a
    }
    private fun izgara(a: Int, b: Int): Pair<Int, Int> {
        val v = FloatArray((a + 1) * (b + 1) * 2); val ix = ShortArray(a * b * 6); var n = 0; var k = 0
        for (y in 0..b) for (x in 0..a) {
            v[n++] = x.toFloat() / a * 2 - 1; v[n++] = y.toFloat() / b
            if (x < a && y < b) { val o = y * (a + 1) + x; for (q in intArrayOf(o, o + 1, o + a + 1, o + 1, o + a + 2, o + a + 1)) ix[k++] = q.toShort() }
        }
        return vao(v, ix, intArrayOf(2), null) to ix.size
    }
    private fun doku(w: Int, h: Int, ic: Int, f: Int, t: Int, s: Int): Int {
        val x = bir { glGenTextures(1, it, 0) }; glBindTexture(GL_TEXTURE_2D, x); glTexImage2D(GL_TEXTURE_2D, 0, ic, w, h, 0, f, t, null)
        glTexParameteri(GL_TEXTURE_2D, GL_TEXTURE_MIN_FILTER, s); glTexParameteri(GL_TEXTURE_2D, GL_TEXTURE_MAG_FILTER, s)
        glTexParameteri(GL_TEXTURE_2D, GL_TEXTURE_WRAP_S, GL_CLAMP_TO_EDGE); glTexParameteri(GL_TEXTURE_2D, GL_TEXTURE_WRAP_T, GL_CLAMP_TO_EDGE)
        return x
    }
    private fun fbo(t: Int, yer: Int): Int { val f = bir { glGenFramebuffers(1, it, 0) }; glBindFramebuffer(GL_FRAMEBUFFER, f); glFramebufferTexture2D(GL_FRAMEBUFFER, yer, GL_TEXTURE_2D, t, 0); return f }

    /** Yüzey (yeniden) kurulduğunda çağrılır */
    fun kur() {
        hedefler = listOf(); cokF = 0
        ornekSayisi = min(4, bir { glGetIntegerv(GL_MAX_SAMPLES, it, 0) })
        pNesne = prog(Golge.VO, Golge.FO); pGolge = prog(Golge.VS, Golge.FB); pYol = prog(Golge.VP, Golge.FP); pTepe = prog(Golge.VT, Golge.FT)
        pGok = prog(Golge.VQ, Golge.FS); pBulanik = prog(Golge.VQ, Golge.FD); pSon = prog(Golge.VQ, Golge.FC)
        golgeB = if (kalite < 1) 2048 else 1024
        golgeT = doku(golgeB, golgeB, GL_DEPTH_COMPONENT24, GL_DEPTH_COMPONENT, GL_UNSIGNED_INT, GL_LINEAR)
        glTexParameteri(GL_TEXTURE_2D, GL_TEXTURE_COMPARE_MODE, GL_COMPARE_REF_TO_TEXTURE); glTexParameteri(GL_TEXTURE_2D, GL_TEXTURE_COMPARE_FUNC, GL_LEQUAL)
        golgeF = fbo(golgeT, GL_DEPTH_ATTACHMENT)
        val yok = intArrayOf(GL_NONE); glDrawBuffers(1, yok, 0); glReadBuffer(GL_NONE)
        izgara(14, 150).let { yolV = it.first; yolN = it.second }; izgara(56, 84).let { tepeV = it.first; tepeN = it.second }
        for (m in M.hepsi) vao(m.v, m.i, intArrayOf(3, 3, 4, 2), m)
        hazir = true; boyut(ekW, ekH)
    }
    fun boyut(w: Int, h: Int) {
        ekW = max(2, w); ekH = max(2, h); if (!hazir) return
        val s = min(1.0, 1200.0 / min(ekW, ekH)) * .82.pow(kalite); W = max(2, (ekW * s).roundToInt()); H = max(2, (ekH * s).roundToInt())
        for (q in hedefler) { glDeleteFramebuffers(1, intArrayOf(q.f), 0); glDeleteTextures(1, intArrayOf(q.t), 0) }
        if (cokF != 0) { glDeleteFramebuffers(1, intArrayOf(cokF), 0); glDeleteRenderbuffers(2, cokR, 0) }
        fun yap(b: Int): Hedef { val x = max(1, W / b); val y = max(1, H / b); val t = doku(x, y, GL_RGBA8, GL_RGBA, GL_UNSIGNED_BYTE, GL_LINEAR); return Hedef(t, fbo(t, GL_COLOR_ATTACHMENT0), x, y) }
        hedefler = listOf(yap(1), yap(2), yap(4), yap(4), yap(8), yap(8))
        cokF = bir { glGenFramebuffers(1, it, 0) }; glGenRenderbuffers(2, cokR, 0); val n = if (kalite > 2) min(2, ornekSayisi) else ornekSayisi
        glBindFramebuffer(GL_FRAMEBUFFER, cokF)
        for (i in 0..1) {
            glBindRenderbuffer(GL_RENDERBUFFER, cokR[i]); glRenderbufferStorageMultisample(GL_RENDERBUFFER, n, if (i == 1) GL_DEPTH_COMPONENT24 else GL_RGBA8, W, H)
            glFramebufferRenderbuffer(GL_FRAMEBUFFER, if (i == 1) GL_DEPTH_ATTACHMENT else GL_COLOR_ATTACHMENT0, GL_RENDERBUFFER, cokR[i])
        }
    }

    private fun yukle() {
        for (m in M.hepsi) if (m.n > 0) {
            val k = m.n * ORNEK; if (tampon.capacity() < k) tampon = ayir(k * 2)
            tampon.clear(); tampon.put(m.d, 0, k); tampon.position(0)
            glBindBuffer(GL_ARRAY_BUFFER, m.orn); glBufferData(GL_ARRAY_BUFFER, k * 4, tampon, GL_DYNAMIC_DRAW)
        }
    }
    private fun nesneler() { for (m in M.hepsi) if (m.n > 0) { glBindVertexArray(m.vao); glDrawElementsInstanced(GL_TRIANGLES, m.i.size, GL_UNSIGNED_SHORT, 0, m.n) } }

    private val LD = birim(v3(-.5, .76, -.415)); private val LY = birim(v3(-LD[0] * LD[2], -LD[1] * LD[2], 1 - LD[2] * LD[2])); private val LX = carpim(LY, LD)
    private val bes = IntArray(2).also { it[0] = GL_COLOR_ATTACHMENT0; it[1] = GL_DEPTH_ATTACHMENT }

    fun ciz(c: Kamera, yol: Double) {
        if (!hazir) return
        yukle()
        // ışık matrisi (gölge titremesin diye teksele hizalı)
        val hx = 13.0; val hy = 29.0; val hz = 42.0; val tx = 2 * hy / golgeB; val cz = 18 - ((yol * LY[2]) % tx) / LY[2]
        u.yaz("uL", LX[0] / hx, LY[0] / hy, -LD[0] / hz, 0.0, LX[1] / hx, LY[1] / hy, -LD[1] / hz, 0.0, LX[2] / hx, LY[2] / hy, -LD[2] / hz, 0.0, -LX[2] * cz / hx, -LY[2] * cz / hy, LD[2] * cz / hz, 1.0)
        // kamera
        val f = v3(sin(c.yaw) * cos(c.pit), -sin(c.pit), cos(c.yaw) * cos(c.pit)); val r0 = birim(v3(f[2], 0.0, -f[0])); val u0 = carpim(f, r0)
        val cr = cos(c.rol); val sr = sin(c.rol); val r = DoubleArray(3) { r0[it] * cr + u0[it] * sr }; val y = DoubleArray(3) { u0[it] * cr - r0[it] * sr }
        val d = { a: DoubleArray -> a[0] * c.x + a[1] * c.y + a[2] * c.z }; val a = W.toDouble() / H; val n = .4; val fr = 260.0
        u.yaz("uE", c.x, c.y, c.z)
        val v = mul4(doubleArrayOf(1 / (c.fov * a), 0.0, 0.0, 0.0, 0.0, 1 / c.fov, 0.0, 0.0, 0.0, 0.0, (fr + n) / (n - fr), -1.0, 0.0, 0.0, 2 * fr * n / (n - fr), 0.0),
            doubleArrayOf(r[0], y[0], -f[0], 0.0, r[1], y[1], -f[1], 0.0, r[2], y[2], -f[2], 0.0, -d(r), -d(y), d(f), 1.0))
        u.yaz("uV", v, 0); u.yaz("uK", a, c.fov, tan(c.pit) - 1.75 * sqrt(max(c.y, 1.0) * u.f["uC"]!![1]), c.don)

        glEnable(GL_DEPTH_TEST); glDisable(GL_BLEND); glDisable(GL_CULL_FACE); glDepthMask(true)
        glBindFramebuffer(GL_FRAMEBUFFER, golgeF); glViewport(0, 0, golgeB, golgeB); glClear(GL_DEPTH_BUFFER_BIT)
        if (kalite < 4) { glEnable(GL_POLYGON_OFFSET_FILL); glPolygonOffset(1.5f, 3f); pGolge.kullan(); nesneler(); glDisable(GL_POLYGON_OFFSET_FILL) }
        glBindFramebuffer(GL_FRAMEBUFFER, cokF); glViewport(0, 0, W, H); glClear(GL_DEPTH_BUFFER_BIT or GL_COLOR_BUFFER_BIT)
        glActiveTexture(GL_TEXTURE0); glBindTexture(GL_TEXTURE_2D, golgeT)
        glBindVertexArray(yolV); pYol.kullan(); glDrawElements(GL_TRIANGLES, yolN, GL_UNSIGNED_SHORT, 0)
        pTepe.kullan(); glBindVertexArray(tepeV); glDrawElements(GL_TRIANGLES, tepeN, GL_UNSIGNED_SHORT, 0)
        // gökyüzü yalnız boş kalan piksellere
        glDepthFunc(GL_LEQUAL); glDepthMask(false); pGok.kullan(); glDrawArrays(GL_TRIANGLES, 0, 3); glDepthMask(true)
        glEnable(GL_BLEND); glBlendFunc(GL_SRC_ALPHA, GL_ONE_MINUS_SRC_ALPHA); pNesne.kullan(); nesneler(); glDisable(GL_BLEND); glDisable(GL_DEPTH_TEST)
        val h = hedefler
        glBindFramebuffer(GL_READ_FRAMEBUFFER, cokF); glBindFramebuffer(GL_DRAW_FRAMEBUFFER, h[0].f); glBlitFramebuffer(0, 0, W, H, 0, 0, W, H, GL_COLOR_BUFFER_BIT, GL_NEAREST)
        glInvalidateFramebuffer(GL_READ_FRAMEBUFFER, 2, bes, 0)
        // parıltı ve makro odak
        glActiveTexture(GL_TEXTURE1); glBindVertexArray(yolV)
        fun gec(to: Hedef?, k: Hedef, x: Double, y2: Double, z: Double, w: Double) {
            glBindFramebuffer(GL_FRAMEBUFFER, to?.f ?: 0); glViewport(0, 0, to?.w ?: ekW, to?.h ?: ekH); glBindTexture(GL_TEXTURE_2D, k.t)
            u.yaz("uD", x, y2, z, w); (if (to != null) pBulanik else pSon).kullan(); glDrawArrays(GL_TRIANGLES, 0, 3)
        }
        gec(h[1], h[0], 1.0 / W, 1.0 / H, kar(.93, .74, c.k), 0.0); gec(h[3], h[1], 1.0 / h[1].w, 0.0, 0.0, 0.0); gec(h[2], h[3], 0.0, 1.0 / h[2].h, 0.0, 0.0)
        gec(h[5], h[2], 1.0 / h[2].w, 0.0, 0.0, 0.0); gec(h[4], h[5], 0.0, 1.0 / h[4].h, 0.0, 0.0)
        glActiveTexture(GL_TEXTURE2); glBindTexture(GL_TEXTURE_2D, h[4].t); glActiveTexture(GL_TEXTURE1); gec(null, h[0], .9, if (kalite < 3) .045 else 0.0, c.egri, if (kalite > 3) 0.0 else .8)
    }
}
