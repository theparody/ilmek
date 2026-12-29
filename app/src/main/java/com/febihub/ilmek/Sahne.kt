package com.febihub.ilmek

import kotlin.math.*

// ===== Sahne: oyunun durumundan o karede çizilecek örnekleri ve kamerayı kurar =====

class Sahne(val o: Oyun) {
    val u = Degerler()
    val kam = Kamera(); val cik = Kamera()
    /** ekran en/boy oranı */ var as_ = .46
    /** zayıf cihaz: süsleri azalt */ var sade = false
    /** az hareket isteyen kullanıcı */ var sakin = false
    private var palZ = -1.0; private var gok: DoubleArray? = null; private lateinit var tep: DoubleArray; private var bx = 0.0
    private val mod2 = mapOf("topuz" to M.topuz, "makara" to M.makara, "dugme" to M.dugme, "kulah" to M.kulah, "ponpon" to M.ponpon, "cam" to M.cam, "sepet" to M.sepet, "puskul" to M.puskul)

    /** model, dönüşüm, renk, yüz (0 ön, 1 arka, 2 ikisi), çapa z, boy, ışıma, kip (0 yol, 1 tepe, 2 serbest) */
    private var kokM: Mat? = null; private var parla = 0.0
    fun koy(m: Model, t0: Mat, c: Renk = Rk.BE, s: Int = 2, z: Double = t0[11], h: Double = 0.0, g: Double = 0.0, k: Int = 2) {
        if ((m.n + 1) * ORNEK > m.d.size) m.d = m.d.copyOf(m.d.size * 2)
        val d = m.d; val e = m.n++ * ORNEK; val t = kokM?.let { mul(it, t0) } ?: t0; val g = if (parla > 0) max(g, parla) else g
        for (i in 0..10) d[e + i] = t[i].toFloat(); d[e + 11] = (t[11] - o.pz).toFloat(); d[e + 12] = c[0].toFloat(); d[e + 13] = c[1].toFloat(); d[e + 14] = c[2].toFloat()
        d[e + 15] = s.toFloat(); d[e + 16] = (z - o.pz).toFloat(); d[e + 17] = h.toFloat(); d[e + 18] = g.toFloat(); d[e + 19] = k.toFloat()
    }

    // ----- kahraman -----
    private fun adam() {
        val p = o.p; val z = o.pz; val k = p.bigR; val ol = p.olu; val r = kar(.47, .7, p.ip / 100); val R = kar(r, 1.55, k)
        val kos = o.st == St.KOS && ol == 0.0; val uc = p.halR; val g = kos && p.y <= p.zem + .05 && uc < .2; val f = p.faz; val t = o.sr; val sk = o.ipRenk
        var y = p.y + p.yuk; var sp = 0.0
        if (p.dal > 0) { val q = 1 - p.dal / .36; y += (if (q < .5) -2.4 * yum(0.0, .5, q) else kar(-2.4, 0.0, yum(.5, .95, q))) + sin((q - .5) * TAU) * .55; sp = q * TAU }
        if (uc > .02) hali(p.yuk, uc)
        // zıplayınca sırayla: düz, öne takla, kendi çevresinde dönüş, geriye takla
        var don = 0.0; if (kos && k < .3 && uc < .1 && p.y > p.zem + .05 && !p.dus && p.dal == 0.0) { val q = yum(.08, .92, (t - p.zt) / p.zs); when (p.zn) { 1 -> sp += q * TAU; 2 -> don = q * TAU; 3 -> sp -= q * TAU } }
        if (o.st == St.MENU && !sakin) { val q = mod(t, 7.0) - 4.6; if (q in 0.0..1.0) { y += sin(q * PI) * 1.05; don = TAU * yum(.05, .95, q) } }
        if (p.inv > 0 && p.dal == 0.0 && t - p.dt > .62 && p.big <= 0 && uc < .05 && kos && !o.ogretide && o.bek <= 0 && sin(t * 40) > .3) return
        // bitiş: geri takla atıp sersem oturur; kedi yakaladıysa havaya kaldırılır
        var bz = 0.0; var takla = 0.0; var ez = p.sq; val nd = p.neden; val otur = if (ol > 0) yum(.35, .6, ol) else 0.0
        if (ol > 0) {
            y = kar(p.y, 0.0, yum(0.0, .5, ol))
            if (nd == 0) { y += max(0.0, sin(min(ol / .4, 1.0) * PI)) * .35; ez = .5 * yum(.35, .5, ol) * (1 - .3 * sin(ol * 4)); takla = .3 * yum(.35, .7, ol) + sin(ol * 5) * .05 }
            else { val a = min(ol / .56, 1.0); val b = kis((ol - .56) / .28); bz = -(if (nd == 2) 5.2 else 2.7) * yum(0.0, .62, ol) - .4 * b; y += sin(a * PI) * (if (nd == 2) 3.2 else 1.7) + sin(b * PI) * .42; takla = -TAU * yum(0.0, .56, ol)
                ez = .9 * exp(-abs(ol - .58) * 14) + .5 * exp(-abs(ol - .86) * 14); if (ol > .85) takla = sin(ol * 7) * .1 * exp(-(ol - .85) * 1.5) }
        }
        val q = ez; val h = kar(.5 * (1 - otur), 0.0, k) + R * (1 - q * .25) + (if (g) abs(sin(f)) * .09 else if (kos || ol > 0) 0.0 else abs(sin(t * 2.6)) * .05)
        val kok = T(p.x, y, z + bz, 0.0, p.yon + don + (if (o.st == St.DUKKAN) sin(t * .9) * 1.05 else 0.0), if (uc > .1) -p.eg * .6 else 0.0)
        fun A(m: Model, a: Mat, c: Renk = Rk.BE, gl: Double = 0.0) = koy(m, mul(kok, a), c, 2, z + bz, 0.0, gl)
        val egi = if (kos) .24 * (1 - uc) else 0.0
        A(M.telYumak, mul(T(0.0, h, 0.0, if (k > .5) z / R else egi + sp - takla, 0.0, -p.eg * .9 * (1 - uc) + (if (g) sin(f) * .05 else 0.0)), T(sx = R * (1 + q * .16), sy = R * (1 - q * .3), sz = R * (1 + q * .16))), Rk.BE, 9.0)
        if (k < .5) {
            val e = R / .66; val gov = T(0.0, h, 0.0, egi + sp - takla, 0.0, -p.eg * .9 * (1 - uc))
            fun B(m: Model, a: Mat, c: Renk = Rk.BE) = A(m, mul(gov, a), c)
            for (i in intArrayOf(-1, 1)) {
                val d = i.toDouble()
                B(M.sis, T(d * .62 * e, -.78 * e, -.42 * e, .12, 0.0, d * .62, .95 * e + .05), if (i > 0) Rk.SA else Rk.TE)
                val a = f + (if (i > 0) PI else 0.0)
                val fx: Double; val fy: Double; val fz: Double
                if (otur > .01) { fx = d * kar(.23, .32, otur); fy = kar(.1, .13, otur); fz = kar(.03, R + .22, otur) } else if (!kos) { fx = d * .23; fy = .1; fz = .03 } else if (g) { fx = d * .2; fy = .1 + max(0.0, sin(a)) * .42; fz = cos(a) * .52 } else if (uc > .1) { fx = d * .26; fy = .1; fz = d * .16 } else { fx = d * .24; fy = .3 + d * .12; fz = -.18 - d * .2 }
                run { A(M.dikis, kol(d * .2, kar(.56, .3, otur), 0.0, fx, fy, fz, .095), sk[0]); A(M.top, T(fx, fy - .01, fz + .07, if (g) -max(0.0, -cos(a)) * .6 else 0.0, 0.0, 0.0, .15, .115, .22), Rk.KO) }
                val lx: Double; val ly: Double; val lz: Double
                if (kos) { if (g) { lx = d * (R + .2); ly = h - .22 + sin(a) * .12; lz = -cos(a) * .42 } else { lx = d * (R + .3); ly = h + .38 * (1 - uc * .7) + sin(t * 9 + d) * .06 * uc; lz = .1 } }
                else if (ol > 0 && ol < .85) { lx = d * (R + .3); ly = h + .42 + sin(t * 20 + d) * .12; lz = .1 }
                else if (i > 0 && o.st == St.MENU) { lx = d * (R + .27); ly = h + .42 + sin(t * 7) * .1; lz = .12 } else { lx = d * (R + .16); ly = h - .3; lz = .1 }
                run { A(M.dikis, kol(d * R * .9, h + .05, 0.0, lx, ly, lz, .075), sk[0]); A(M.top, T(lx, ly, lz, sx = .135), sk[1]) }
                // göz
                val n = birim(v3(d * .4, .2, 1.0)); val bl = if (sin(t * 1.7) > .993 || ol > 0 && nd == 0) .55 else 1.0
                val it = 1 + max(0.0, q) * .5; fun G(u: Double, s: Double, c: Renk, x: Double = 0.0, w: Double = 0.0) = B(M.cam, T(n[0] * u * R + x * R, n[1] * u * R * (1 - max(0.0, q) * .3) + w * R, n[2] * u * R * it, 0.0, 0.0, 0.0, s * R, s * R * bl, s * R * .6), c)
                G(.92, .27, Rk.BE); val sx = if (ol > .3 && nd in 1..2) cos(t * 11 * d) * .07 else 0.0; val sw = if (ol > .3 && nd in 1..2) sin(t * 11 * d) * .07 else 0.0; G(1.06, .155, Rk.SI, -d * .03 + sx, sw); G(1.15, .05, Rk.BE, -d * .03 + .05 + sx, .07 + sw)
            }
            if (!kos) for (i in -1..1) B(M.dikis, mul(T(i * .085 * e, (-.13 + abs(i) * .035) * e, 1.075 * R * (1 + max(0.0, q) * .4), 0.0, 0.0, PI / 2 + i * .45), T(0.0, -.05, 0.0, 0.0, 0.0, 0.0, .028, .1, .028)), Rk.SI)
            atki(kok, gov, R, z + bz, kos)
            sapka(mul(gov, T(0.0, R * .83, 0.0, -.06, 0.0, sin(f) * (if (g) .03 else 0.0), R * .92))) { m, a, c -> A(m, a, c) }
        }
        // baş dönmesi: tepede dönen boncuklar
        if (ol > .8 && nd in 1..2) for (i in 0..4) { val a = t * 4.5 + i * TAU / 5; val b = yum(.8, 1.0, ol); A(M.boncuk, T(cos(a) * .62, h + R + .38 + sin(a * 2) * .06 + (if (o.sapkaNo > 0) .35 else 0.0), sin(a) * .5, 0.0, a, PI / 2, .5 * b), if (i % 2 == 0) Rk.SA else Rk.KI, .5) }
        // en az kalan gücün çevresinde eriyen halka
        if (kos) listOf(p.mag / o.sure(0) to Rk.KI, p.big / o.sure(1) to Rk.AL, p.x2 / o.sure(2) to Rk.SA, p.hal / o.sure(3) to Rk.TE).filter { it.first > 0 }.sortedBy { it.first }.take(2).forEachIndexed { j, (d, c) ->
            val yr = R + .75 + j * .32; val n = 22; val sn = d * 6 < 1.6 && sin(t * 22) > .2
            for (i in 0 until n) if (i < d * n) { val a = PI / 2 - (i + .5) / n * TAU; koy(M.dikis, mul(T(p.x + cos(a) * yr, y + .12, z + sin(a) * yr, 0.0, -a), T(0.0, 0.0, 0.0, PI / 2, 0.0, 0.0, .075, yr * .115, .075)), if (sn) Rk.BE else c, 2, z, 0.0, 1.1) } }
        for (i in 0 until p.kal) { val a = t * 2.6 + i * PI; A(M.nazar, T(cos(a) * (R + .55), h + .25, sin(a) * (R + .55), sx = .6), Rk.BE, .35) }
        if (p.mag > 0 && (p.mag > 1.5 || sin(t * 20) > 0)) A(M.miknatis, T(0.0, h + R + .62 + (if (o.sapkaNo > 0) .45 else 0.0), 0.0, 0.0, sin(t * 3) * .5, PI, .9), Rk.BE, .2)
        if (kos && p.y < .3 && k < .05 && uc < .1) o.iz.lastOrNull()?.let { a -> if (a.s == p.s) koy(M.dikis, kol(a.x1, .06, a.z1 + .2, p.x, h * .45 + y, z - R * .6, .065), sk[0]) }
    }
    // ----- atkı: boyna sarılı halka ve arkada savrulan, ağırlığı olan bir kuyruk -----
    private val ip = Array(2) { Array(9) { DoubleArray(3) } }; private var ipZ = -1e9; private var adimGt = 0.0
    private fun atki(kok: Mat, gov: Mat, R: Double, z: Double, kos: Boolean) {
        val r1 = o.ipRenk[2]; val r2 = o.ipRenk[1]; val w = mul(kok, gov); val hb = -R * .52; val hr = R * .93
        for (i in 0 until 16) { val a = i / 16.0 * TAU; val b = (i + 1.15) / 16.0 * TAU; koy(M.dikis, mul(w, kol(cos(a) * hr, hb + sin(a * 2) * .02, sin(a) * hr, cos(b) * hr, hb + sin(b * 2) * .02, sin(b) * hr, .115)), if (i % 4 == 0) r2 else r1, 2, z) }
        val bas = o.pz < ipZ - 2 || o.pz > ipZ + 6; ipZ = o.pz; val t = o.sr; val dt = min(adimGt, .033); val hiz = if (kos) o.hz else 0.0
        for (n in 0..1) {
            val a = mul(w, T(.3 + n * .2, hb + .04, -hr * .88)); val l = ip[n]; val boy = .17 - n * .02
            if (bas) for (i in l.indices) { l[i][0] = a[3]; l[i][1] = a[7]; l[i][2] = a[11] - i * boy }
            l[0][0] = a[3]; l[0][1] = a[7]; l[0][2] = a[11]
            for (i in 1 until l.size) { val q = l[i]; val e = l[i - 1]; val f = i / 8.0
                q[1] += (sin(t * 15 - i * .9 + n * 1.7) * .07 * min(hiz, 24.0) * f - 2.6 + min(hiz, 22.0) * .3) * dt; q[0] += (cos(t * 11 - i * .8 + n * 2.1) * .06 + .24 + n * .06) * min(hiz, 24.0) * f * dt
                val dx = q[0] - e[0]; var dy = q[1] - e[1]; val dz = q[2] - e[2]; val u = max(1e-4, sqrt(dx * dx + dy * dy + dz * dz)); val k = boy / u
                q[0] = e[0] + dx * k; q[1] = max(o.p.zem + .07, e[1] + dy * k); q[2] = e[2] + dz * k
                koy(M.dikis, kol(e[0], e[1], e[2], q[0], q[1], q[2], .1 - .02 * n), if (i > 6) r2 else r1, 2, z) }
            val u = l[8]; val e = l[7]; for (i in -1..1) koy(M.dikis, kol(u[0], u[1], u[2], u[0] * 2 - e[0] + i * .07, u[1] * 2 - e[1] - .02, u[2] * 2 - e[2], .035), r2, 2, z)
        }
    }
    private fun sapka(t: Mat, A: (Model, Mat, Renk) -> Unit) = when (o.sapkaNo) {
        1 -> A(M.bere, t, o.ipRenk[2]); 2 -> A(M.hasir, mul(t, T(0.0, .1, 0.0, -.12)), Rk.BE); 3 -> A(M.fes, mul(t, T(0.0, .06, 0.0)), Rk.BE)
        4 -> { A(M.pervane, t, Rk.BE); A(M.pal, mul(t, T(0.0, .86, 0.0, 0.0, o.sr * (6 + o.hz * .8))), Rk.BE) }
        5 -> A(M.kulak, t, o.ipRenk[0]); 6 -> A(M.silindir, mul(t, T(0.0, .06, 0.0, 0.0, 0.0, .1)), Rk.BE); 7 -> A(M.tac, mul(t, T(0.0, .08, 0.0)), Rk.BE); else -> {}
    }
    private fun hali(yuk: Double, k: Double) {
        val p = o.p; val s = min(1.0, k * 2.2); val w = T(p.x, p.y + yuk - .1, o.pz, 0.0, 0.0, -p.eg * .5, s); val r = o.ipRenk[0]
        for (i in -4..4) {
            val a = i * .75 - o.sr * 8; val y = sin(a) * .1 * (1 + abs(i) * .15); koy(M.haliSerit, mul(w, T(0.0, y, i * .335, -cos(a) * .22)), if (i % 2 == 0) r else Rk.MA, 2, o.pz)
            if (abs(i) == 4) koy(M.sacak, mul(w, T(0.0, y, i * .335 + (if (i > 0) .3 else -.3), -cos(a) * .22)), Rk.BE, 2, o.pz)
        }
        for (i in 0..2) { val z = o.pz - 1.8 - i * .9; koy(M.dikis, kol(p.x + sin(o.sr * 7 + i) * .5, p.y + yuk - .1, z, p.x + sin(o.sr * 7 + i + .5) * .5, p.y + yuk - .1, z - .7, .03 * s), Rk.SA, 2, z, 0.0, .6) }
    }

    // ----- engeller -----
    private val SARI = hx(0xe08a3c); private val KANAT = hx(0xe9d9b8)
    private fun engel(e: Engel) {
        var x = e.x; val u = e.z - o.pz; var z = e.z + e.k * kis(u, 0.0, 30.0); var y = 0.0; var rx = 0.0; var rz = 0.0; var s = e.s; var k = 0; val sr = o.sr; var sy = 1.0
        if (e.xr != 0.0) { val q = yum(15.0, 36.0, u); x += e.xr * q; rz = -e.xr * q }
        if (e.dogum >= 0 && e.m == Tur.HALKA) sy = 1 - exp(-(sr - e.dogum) * 9) * cos((sr - e.dogum) * 16)
        e.ez?.let { x += it.x; y = it.y + 1; z = e.z + it.z; rx = it.r; rz = it.r * .6; s = 2; k = 2 }
        if (e.m == Tur.BALYA) {
            val n = e.d.roundToInt(); for (i in 0 until n) { val z = e.z - e.d + 1 + i * 2; if (z - o.pz < -11 || e.rampa && z - 1 < e.z - e.d + RAMPA - .6) continue; koy(M.balya, T(e.x, 0.0, z), BALYAR[(e.f * 10).toInt() % 4], e.s, z, e.h, 0.0, 0) }
            if (e.rampa) { koy(M.cetvel, T(e.x, 0.0, e.z - e.d), Rk.BE, e.s, e.z - e.d + RAMPA, e.h, 0.0, 0) }; return
        }
        if (e.m == Tur.PATI || e.m == Tur.DEVPATI) { pati(e, u); return }
        if (e.m == Tur.BUHAR || e.m == Tur.DEVBUHAR) { buhar(e, u); return }
        val W = T(x, y, z, rx, 0.0, rz, 1.0, sy, 1.0); val b = if (e.ez != null) mul(W, T(0.0, -1.0, 0.0)) else W
        fun A(m: Model, a: Mat? = null, c: Renk = e.c, g: Double = 0.0) = koy(m, if (a == null) b else mul(b, a), c, s, z, e.h, g, k)
        when (e.m) {
            Tur.MAKAS -> { val f = sin(sr * 7 + e.f); val a = .3 + .24 * f; for (q in doubleArrayOf(-1.0, 1.0)) A(M.makas, mul(T(0.0, 1.0, q * .035), T(0.0, 0.0, 0.0, 0.0, 0.0, q * a, q, 1.0, 1.0)), Rk.BE); if (e.ez == null && s == o.p.s && u < 22 && u > 0 && f < -.9 && sr - e.ses > .5 && o.st == St.KOS) { e.ses = sr; o.ses.makas(e.x) } }
            Tur.SILINDIR -> A(M.makara, mul(T(0.0, .53, 0.0, -z / .53), mul(T(0.0, 0.0, 0.0, 0.0, 0.0, PI / 2, .62, .78, .62), T(0.0, -1.06, 0.0))))
            Tur.KOZA -> A(M.koza, T(0.0, .5, 0.0, -z / .5), KANAT)
            Tur.PONPONLAR -> for (i in -1..1) A(M.ponpon, T(i * .58, .42, if (i != 0) 0.0 else -.12, i.toDouble(), e.f, 0.0, .42 - abs(i) * .05), if (i != 0) e.c else Rk.YU)
            Tur.DUGME -> A(M.dugme, T(0.0, .95, 0.0))
            Tur.GUVE -> { val f = sin(sr * 22 + e.f); val h = 1.25 + sin(sr * 3 + e.f) * .16; A(M.guve, T(0.0, h, 0.0), Rk.BE); for (q in doubleArrayOf(-1.0, 1.0)) A(M.kanat, mul(T(q * .12, h + .12, 0.0, 0.0, q * (.35 + .5 * f)), T(0.0, 0.0, 0.0, 0.0, 0.0, 0.0, q, 1.0, 1.0)), KANAT) }
            Tur.SISLER -> { A(M.yumak, T(0.0, .66, 0.0, 0.0, e.f, 0.0, .66)); for (q in doubleArrayOf(-1.0, 1.0)) A(M.sis, T(-q * .5, .16, -.1 * q, 0.0, 0.0, -q * .46, 1.12), if (q > 0) Rk.SA else Rk.TE) }
            Tur.YUKSUK -> A(M.yuksuk, null, Rk.AL, -1.0)
            Tur.MAKARA -> A(M.makara); Tur.KULAH -> A(M.kulah); Tur.UTU -> A(M.utu); Tur.MEZURA -> A(M.mezura, T(sy = 1.55)); Tur.HALKA -> A(M.halka); Tur.SEPET -> A(M.sepet, null, Rk.BE); Tur.PUSKUL -> A(M.puskul)
            Tur.IGNELER -> A(M.igneler); Tur.KANCA -> A(M.kanca); Tur.FERMUAR -> A(M.fermuar)
            else -> {}
        }
    }
    /** pati 40 birim öteden inmeye başlar, 28 birimde yere vurur, geçince kalkar */
    private fun pati(e: Engel, u: Double) {
        val dev = e.m == Tur.DEVPATI; val on = e.s == o.p.s; val dalga = o.dl?.let { it.r > abs(e.z - it.z) + 9 } ?: true; val q = kis((40 - u) / 12); val y = if (!on) 0.0 else (1 - q * q) * 16 + yum(1.5, 6.0, -u) * 14 + o.p.halR * yum(30.0, 14.0, u) * 9 // uçan halıya yol verir
        val sx = if (dev) 3.5 else 1.0; val sh = if (dev) 1.18 else 1.0; val sz = if (dev) 1.7 else 1.0; val w = T(e.x, y, e.z, 0.0, 0.0, 0.0, sx, sh, sz)
        if (on && u > 27) { // yerdeki uyarı halkası
            val b = .8 + .2 * sin(o.sr * 12); for (i in 0 until 12) { val a = i / 12.0 * TAU + o.sr; val r = (if (dev) 2.7 else .82) * b; koy(M.dikis, mul(T(e.x + cos(a) * r, .06, e.z + sin(a) * (if (dev) 1.2 else .82) * b, 0.0, -a), T(0.0, 0.0, 0.0, PI / 2, 0.0, 0.0, .06, if (dev) .8 else .3, .06)), Rk.KI, e.s, e.z, 0.0, 1.0, 0) }
        }
        if (on && (u > 40 || u < -8)) return
        koy(M.pati, w, SARI, e.s, e.z, e.h, 0.0, 0); if (on && dalga) koy(M.bacak, w, SARI, 2, e.z)
    }
    private fun kediCiz(k: Olay) {
        if (k.a < .01) return
        val t = o.sr; val z = o.pz + 66; val s = 8.6; val w = T(k.x, 2.6 + o.und(z) * .5 - (1 - yum(0.0, 1.0, k.a)) * 17 + sin(t * 1.4) * .35, z, .06, 0.0, sin(t * .9) * .07, s)
        koy(M.kedi, w, SARI, 2, z); val kapa = if (sin(t * .8) > .97) .08 else 1.0; val bk = kis((o.p.x - k.x) * .02, -.045, .045)
        for (i in doubleArrayOf(-1.0, 1.0)) { koy(M.cam, mul(w, T(i * .37, .2, -.86, 0.0, i * .3, 0.0, .2, .22 * kapa, .1)), hx(0xb8d84a), 2, z, 0.0, .25); koy(M.cam, mul(w, T(i * .37 - i * .03 + bk, .2, -.955, 0.0, i * .3, 0.0, .055, .165 * kapa, .03)), Rk.SI, 2, z) }
    }
    /** sütun sütun kabaran buhar */
    private fun buhar(e: Engel, u: Double) {
        val dev = e.m == Tur.DEVBUHAR; val on = e.s == o.p.s; val t = o.sr; val sut = if (dev) listOf(-2.7, -1.35, 0.0, 1.35, 2.7) else listOf(-.38, .38)
        if (on && e.dogum < 0) { if (u < 46) for (x in sut) for (i in 0..5) { val a = i / 6.0 * TAU + t * 2; koy(M.dikis, mul(T(e.x + x + cos(a) * .5, .06, e.z + sin(a) * .5, 0.0, -a), T(0.0, 0.0, 0.0, PI / 2, 0.0, 0.0, .05, .3, .05)), Rk.KI, e.s, e.z, 0.0, .8, 0) }; return }
        val b = if (on) 1 - exp(-(t - e.dogum) * 9) else 1.0
        for ((j, x) in sut.withIndex()) for (i in 0..8) { val q = mod(i / 9.0 + t * (if (on) 1.0 else .0) + j * .37, 1.0); val r = (.2 + .5 * q) * (if (q > .8) (1 - q) / .2 else 1.0) * b
            koy(M.top, T(e.x + x + sin(q * 9 + j * 2 + i) * (.1 + .3 * q), .15 + q * 3.3 * b, e.z + cos(q * 7 + i * 2 + j) * .3, sx = r), if (i % 3 == 0) BUH else Rk.BE, e.s, e.z, e.h, .04, 0) }
    }
    private val BUH = hx(0xcfe6f2)
    private fun goz(w: Mat, x: Double, y: Double, z: Double, r: Double, zc: Double, kiz: Double) { for (d in doubleArrayOf(-1.0, 1.0)) {
        koy(M.cam, mul(w, T(d * x, y, z, 0.0, 0.0, 0.0, r, r, r * .55)), Rk.BE, 2, zc, 0.0, .2); koy(M.cam, mul(w, T(d * x * .88, y - r * .1, z - r * .42, 0.0, 0.0, 0.0, r * .45, r * .5, r * .3)), Rk.SI, 2, zc)
        koy(M.dikis, mul(w, mul(T(d * x, y + r * .85, z - r * .4, 0.0, 0.0, PI / 2 + d * kiz), T(0.0, -r, 0.0, 0.0, 0.0, 0.0, r * .16, r * 2, r * .16))), Rk.SI, 2, zc) } }
    /** makas, güve kraliçesi ve ütü */
    private fun bosCiz(b: Olay) {
        if (b.a < .01) return
        val t = o.sr; val k = 1 - yum(0.0, 1.0, b.a); val vur = exp(-b.t * 5)
        when (b.tur) {
            'x' -> { val z = o.pz + 35; val ac = .12 + (.42 + .1 * sin(t * 5)) * (1 - vur); val y = 8.6 + k * 14 - vur * 2.6 + sin(t * 2.2) * .3
                val w = T(b.x * .8, y, z, .16, 0.0, sin(t * 1.7) * .08); for (q in doubleArrayOf(-1.0, 1.0)) koy(M.makas, mul(w, T(0.0, 0.0, q * .22, 0.0, 0.0, PI + q * ac, q * 5.2, 5.2, 5.2)), Rk.BE, 2, z)
                goz(w, .72, 1.0, -.75, .62, z, .35) }
            'g' -> { val z = o.pz + 43; val f = sin(t * 13); val y = 6.4 + k * 15 + sin(t * 2.4) * .8 + f * .2; val w = T(b.x * .7, y, z, -.25 + vur * .4, 0.0, sin(t * 1.3) * .12, 5.6)
                koy(M.guve, w, Rk.BE, 2, z); for (q in doubleArrayOf(-1.0, 1.0)) koy(M.kanat, mul(w, mul(T(q * .12, .12, 0.0, 0.0, q * (.3 + .5 * f)), T(0.0, 0.0, 0.0, 0.0, 0.0, 0.0, q, 1.0, 1.0))), hx(0x8e3fc4), 2, z, 0.0, .1)
                koy(M.tac, mul(w, T(0.0, .66, 0.0, 0.0, 0.0, 0.0, .3)), Rk.BE, 2, z, 0.0, .3); goz(w, .1, .53, -.19, .085, z, .4) }
            'u' -> { val z = o.pz + 30; val y = 5.0 + k * 15 + sin(t * 2) * .35 - vur * .9; val w = mul(T(b.x * .75, y, z, -.28, 0.0, sin(t * 1.6) * .07 + .08), T(0.0, 0.0, 0.0, 0.0, .42, 0.0, 2.3)); koy(M.utu, w, Rk.KI, 2, z)
                goz(w, .36, .72, -.52, .27, z, .35); for (i in 0..8) { val q = mod(i / 9.0 + t * .9, 1.0); koy(M.top, T(b.x * .75 + sin(i * 2.4) * (2.4 + q * 1.4), y - .3 - q * 2.2, z - .5 + sin(i * 2.0), q * 2, i.toDouble(), 0.0, .75 * sin(q * PI) + .05), if (i % 2 == 0) Rk.BE else BUH, 2, z, 0.0, .04) } }
        }
    }
    private fun makineCiz(k: Olay) { if (k.a < .01) return; val y = (1 - k.a) * 17; val z = o.pz + 30; koy(M.makine, T(k.x, y, z)); koy(M.batan, T(k.x, y + k.y, z)); koy(M.ayak, T(k.x, y + .05, z + .3)) }
    /** vurulan boss sarsılır ve bir an parlar */
    private fun boss(e: Olay, tur: Int) {
        if (e.a < .01) return; val q = exp(-e.vt * 7); if (q > .02) { kokM = T(sin(e.vt * 70) * .45 * q, q * .5, q * 3.5); parla = q * 1.5 }
        when (tur) { 0 -> kediCiz(e); 1 -> bosCiz(e); else -> makineCiz(e) }; kokM = null; parla = 0.0
    }
    private fun yikilan() {
        val y = o.yikik ?: return; val e = y.e; val t = y.t; val kedi = e.tur == ' ' && e.q.isEmpty() && e.y == 3.0; val z = o.pz + (if (kedi) 62.0 else if (e.tur == 'g') 43.0 else if (e.tur == 'x') 35.0 else 30.0); val cy = if (kedi) 4.0 else 7.0; val cx = e.x * .8
        // kedi sıçrayıp kaçar, ötekiler döne döne geriye düşer
        val m = if (kedi) T(cx + t * 26, cy + sin(min(t, 1.0) * PI) * 7 - max(0.0, t - .9) * 34, z + t * 14, 0.0, t * 1.2) else T(cx + sin(t * 3) * 1.5, cy + t * 15 - t * t * 24, z + t * 26, t * 5.5, t * 2.0, t * 3.5)
        kokM = mul(m, T(-cx, -cy, -z)).copyOf(); parla = exp(-t * 5) * 1.6; e.a = 1.0; if (kedi) kediCiz(e) else if (e.tur == ' ') makineCiz(e) else bosCiz(e); kokM = null; parla = 0.0
        val n = 26; val r = t * 26; if (t < .7) for (i in 0 until n) { val a = i / n.toDouble() * TAU; koy(M.dikis, mul(T(cx + cos(a) * r, cy + sin(a) * r, z - 1, 0.0, 0.0, a), T(0.0, -.9, 0.0, 0.0, 0.0, 0.0, .3 * (1 - t / .7), 1.8 + t * 2, .3 * (1 - t / .7))), if (i % 2 == 0) Rk.SA else Rk.BE, 2, z, 0.0, 1.4) }
    }
    /** bossa uçan iğneler ve arkalarındaki iplik */
    private fun igneler() {
        val e = if (o.mk.n > 0) o.mk else if (o.kd.n > 0) o.kd else if (o.bs.n > 0) o.bs else return; val h = o.bosYer(e)
        for (a in o.atis) { val yer = { w: Double -> v3(kar(a.x, h[0], w), kar(a.y, h[1], w) + sin(w * PI) * 2.2, o.pz + kar(.8, h[2] - 1.5, w)) }; val q = kis(a.t); val p = yer(q); val n = yer(q + .03); val d = birim(v3(n[0] - p[0], n[1] - p[1], n[2] - p[2]))
            if (a.tur == 'm') koy(M.toplu, T(p[0], p[1], p[2], asin(d[1]), PI + atan2(d[0], d[2]), a.t * 14, 1.5), Rk.KI, 2, p[2], 0.0, .5) else mermi(a.tur, T(p[0], p[1], p[2], a.t * 11, a.t * 6, 0.0, 1.5), 2, p[2], 2)
            for (i in 1..6) { val b = yer(max(0.0, q - i * .035)); val c = yer(max(0.0, q - (i - 1) * .035)); koy(M.dikis, kol(b[0], b[1], b[2], c[0], c[1], c[2], .09 * (1 - i / 7.0)), mermiR(a.tur), 2, b[2], 0.0, 1.2) } }
    }
    private fun mermiR(c: Char) = when (c) { 'm' -> Rk.SA; 'c' -> SU; 'x' -> TAS; 'g' -> Rk.YU; else -> BUZ }
    /** su balonu, taş, naftalin topları ya da buz */
    private fun mermi(c: Char, w: Mat, s: Int, z: Double, k: Int) { when (c) {
        'c' -> { koy(M.balon, w, SU, s, z, 1.2, .3, k); koy(M.cam, mul(w, T(-.15, .1, -.31, sx = .07)), Rk.BE, s, z, 1.2, .5, k) }
        'x' -> { koy(M.tas, w, TAS, s, z, 1.2, .12, k); koy(M.tas, mul(w, T(.34, -.2, .12, .4, 1.0, 0.0, .5)), hx(0xb9b4ab), s, z, 1.2, .12, k) }
        'g' -> for (i in 0..2) koy(M.top, mul(w, T(cos(i * 2.09) * .22, if (i == 2) .2 else -.12, sin(i * 2.09) * .2, sx = .27)), Rk.BE, s, z, 1.2, .25, k)
        else -> koy(M.buz, w, BUZ, s, z, 1.2, .35, k) } }
    /** her diyarın ortasında bir büyük yapı; hepsi yolun dışında ve üstünde kalır */
    private fun yapilar() {
        val pz = o.pz; val t = o.sr
        for (i in floor((pz - 60) / BL).toInt()..floor((pz + 130) / BL).toInt()) { if (i < 0) continue; val z0 = i * BL + 165; if (z0 - pz > 125 || z0 - pz < -75) continue; val re = Rk.RE; val gor = { q: Double -> q - pz > -14 && q - pz < 125 }
            when (YAPI[i % YAPI.size]) {
                // iplik tüneli: dönen renkli çemberler ve boyuna gerili teller
                0 -> for (n in 0..11) { val z = z0 + n * 5.0; if (!gor(z)) continue; koy(M.cember, T(sin(n * .5) * .3, 2.6, z, 0.0, 0.0, t * .4 + n * .3, 7.4, 7.4, 6.0), re[(n + i) % 6], 2, z)
                    for (q in 0..7) { val a = q / 8.0 * TAU + n * .22; val b = a + .22; val y1 = 2.6 + sin(a) * 7.2; val y2 = 2.6 + sin(b) * 7.2; if (y1 > -1.5 && n < 11) koy(M.dikis, kol(cos(a) * 7.2, y1, z, cos(b) * 7.2, y2, z + 5, .06), if (q % 2 == 0) Rk.YU else re[(q + i) % 6], 2, z) } }
                // düğme kemerleri
                1 -> for (n in 0..3) { val z = z0 + n * 16.0; if (!gor(z)) continue; for (q in 0..10) { val a = PI * (q / 10.0 * 1.16 - .08); koy(M.dugme, T(cos(a) * 7.0, 1.6 + sin(a) * 7.4, z + sin(q * 2.0) * .15, 0.0, 0.0, a + t * (if (q % 2 == 0) .5 else -.5), 1.12 + .22 * sin(q * 1.7)), re[(q + n) % 6], 2, z) }
                    koy(M.cember, T(0.0, 1.6, z + .3, 0.0, 0.0, 0.0, 7.0, 7.4, 7.0), Rk.YU, 2, z) }
                // dantel çarklar
                2 -> for (n in 0..4) { val z = z0 + n * 13.0; if (!gor(z)) continue; koy(M.dantel, T(0.0, 3.0, z, 0.0, 0.0, t * .35 * (if (n % 2 == 0) 1 else -1), 8.4, 8.4, 5.0), if (n % 2 == 0) Rk.YU else Rk.PE, 2, z); for (q in intArrayOf(-1, 1)) koy(M.dantel, T(q * 11.0, 2.5, z + 6, 0.0, q * .5, -t * .5 * q, 4.2, 4.2, 3.0), re[(n + 3) % 6], 2, z + 6) }
                // saray kuleleri ve aralarında gerilen boncuk dizileri
                3 -> for (n in 0..3) { val z = z0 + n * 17.0; if (!gor(z)) continue; for (q in intArrayOf(-1, 1)) { koy(M.kule, T(q * 8.6, -2.6, z, 0.0, n * 1.0, 0.0, 1.45, 1.3 + .22 * ((n + (if (q > 0) 1 else 0)) % 2), 1.45), re[(n * 2 + (if (q > 0) 1 else 3)) % 6], 2, z) }
                    for (q in 0..11) { val x = -6.9 + q * 13.8 / 11; val y = 9.6 - 1.7 * (1 - (q / 5.5 - 1).pow(2)); koy(M.cam, T(x, y, z, sx = .24 + .06 * (q % 2)), if (q % 2 == 0) Rk.SA else re[(q + n) % 6], 2, z, 0.0, .35) } }
                // dev dokuma tezgâhı: iki direk, kirişler, inip kalkan çözgü telleri ve mekik
                else -> for (n in 0..1) { val z = z0 + n * 34.0; if (!gor(z)) continue; for (q in intArrayOf(-1, 1)) koy(M.dikis, T(q * 6.6, -3.0, z, sx = .42, sy = 14.6, sz = .42), Rk.AH, 2, z); for (y in doubleArrayOf(7.4, 11.0)) koy(M.dikis, kol(-7.6, y, z, 7.6, y, z, .3), Rk.KO, 2, z)
                    for (q in 0..20) { val x = -6.0 + q * .6; val h = sin(t * 2.4 + (q % 2) * PI) * .35; koy(M.dikis, kol(x, 7.4, z + h, x, 11.0, z - h, .05), re[(q / 3 + n) % 6], 2, z) }
                    val m = sin(t * 1.6 + n) * 5.6; koy(M.top, T(m, 8.8, z, sx = 1.0, sy = .26, sz = .3), Rk.KI, 2, z); koy(M.dikis, kol(-6.0, 8.8, z, m, 8.8, z, .05), Rk.SA, 2, z) }
            } }
    }
    private val YAPI = intArrayOf(4, 1, 0, 2, 4, 1, 0, 3, 0, 3)
    /** uzakta süzülen yumak balonlar ve kumaş kuşlar */
    private fun gokyuzu() {
        val pz = o.pz; val t = o.sr
        for (i in floor((pz - 5) / 46.0).toInt()..((pz + 118) / 46.0).toInt()) { val h = ozet(i + .37); val z = i * 46.0; val x = (if (h < .5) -1 else 1) * (15 + ozet(i + .71) * 14); val y = 10 + ozet(i + .13) * 6 + sin(t * .5 + i) * .8; val c = Rk.RE[(ozet(i + .55) * 6).toInt()]; val s = 1.0 + .3 * h
            koy(M.yumak, T(x, y, z, 0.0, t * .15 + i, 0.0, 2.3 * s, 2.6 * s, 2.3 * s), c, 2, z); koy(M.sepet, T(x, y - 4.7 * s, z, 0.0, t * .15 + i, 0.0, .85 * s), Rk.BE, 2, z)
            for (q in 0..3) { val a = q * PI / 2 + t * .15 + i; koy(M.dikis, kol(x + cos(a) * 1.5 * s, y - 1.8 * s, z + sin(a) * 1.5 * s, x + cos(a) * .7 * s, y - 3.6 * s, z + sin(a) * .7 * s, .04), Rk.YU, 2, z) } }
        if (o.p.s == 0) for (i in 0..5) { val a = mod(t * .055 + (i / 3) * .47, 1.0) * 90 - 45; val x = a + (i % 3) * -1.9; val y = 12.5 + sin(t * 1.3 + i) * .4 + (i % 3 - 1).toDouble().pow(2) * -.7 + (i / 3) * 3; val z = pz + 58 + (i % 3) * 1.3 + (i / 3) * 14; val f = sin(t * 9 + i * 1.3) * .6
            for (q in doubleArrayOf(-1.0, 1.0)) koy(M.kanat, mul(T(x, y, z, .5, 0.0, q * (.25 + f)), T(0.0, 0.0, 0.0, 0.0, 0.0, 0.0, q * 1.1, 1.1, 1.1)), Rk.YU, 2, z) }
    }
    /** yolun üstünden geçen flamalı ipler ve kenarda asılı kilimler */
    private fun susler() {
        val t = o.sr; val pz = o.pz
        for (i in floor((pz - 12) / 42.0).toInt()..((pz + 120) / 42.0).toInt()) { val z = i * 42.0 + 21; if (abs(mod(z + 20, BL) - 20) < 9) continue
            if (i % 2 == 0) { if (o.bosAd.isNotEmpty() || mod(z, BL) in 150.0..232.0) continue; for (q in intArrayOf(-1, 1)) koy(M.dikis, T(q * 5.0, -2.5, z, sx = .1, sy = 12.9, sz = .1), Rk.AH, 2, z)
                val n = 9; val yy = { j: Double -> 10.4 - 1.5 * (1 - (j / (n / 2.0) - 1).pow(2)) }; for (j in 0 until n) { val x0 = -5 + j * 10.0 / n; val x1 = x0 + 10.0 / n; koy(M.dikis, kol(x0, yy(j.toDouble()), z, x1, yy(j + 1.0), z, .035), Rk.YU, 2, z); koy(M.flama, T((x0 + x1) / 2, (yy(j.toDouble()) + yy(j + 1.0)) / 2, z, sin(t * 3 + j + i) * .3, 0.0, 0.0, .8), Rk.RE[(i + j + 6) % 6], 2, z) } }
            else { val q = if (ozet(i + .1) < .5) -1 else 1; for (e in 0..1) koy(M.dikis, T(q * 5.4, -2.5, z + e * 6.6, sx = .09, sy = 6.2, sz = .09), Rk.AH, 2, z + e * 6.6); koy(M.dikis, kol(q * 5.4, 3.55, z, q * 5.4, 3.55, z + 6.6, .03), Rk.YU, 2, z)
                for (e in 0..2) koy(M.asili, T(q * 5.4, 3.55, z + 1.1 + e * 2.2, 0.0, -PI / 2, sin(t * 1.7 + e + i) * .1), Rk.RE[(i + e * 2 + 6) % 6], 2, z + e * 2.2) }
        }
    }
    private val BALYAR = listOf(hx(0xd3303a), hx(0x2a8f9a), hx(0xe8a52e), hx(0x4a57b8))
    private fun hale(x: Double, y: Double, z: Double, s: Int, c: Renk) { for (i in 0..6) { val a = i / 7.0 * TAU + o.sr * 1.6; koy(M.dikis, mul(T(x, y, z, 0.0, 0.0, a), T(.62, -.16, 0.0, 0.0, 0.0, 0.0, .035, .3, .035)), c, s, z, 1.0, .8, 0) } }
    private fun esya(i: Esya) {
        val sr = o.sr; val y = i.y + sin(sr * 3 + i.f) * .08; fun q(m: Model, a: Mat, c: Renk, g: Double) = koy(m, a, c, i.s, i.z, 1.2, g, 0)
        if (i.m == Es.BONCUK && i.s == 1) { q(M.boncuk, T(i.x, y, i.z, 0.0, sr * 3 + i.z * .4, PI / 2, 1.2), hx(0x2fa4ff), .3); return }
        if (i.m == Es.SANDIK) { q(M.sandik, T(i.x, .05 + abs(sin(sr * 3)) * .12, i.z, 0.0, sin(sr * 2) * .2, 0.0, 1.05), Rk.BE, .35)
            // üst dünyadan görünen altın dikişli işaret
            if (o.p.s == 0) for (n in 0 until 12) { val a = n / 12.0 * TAU + sr * .8; koy(M.dikis, mul(T(i.x + cos(a) * .95, .07, i.z + sin(a) * 1.25, 0.0, -a), T(0.0, 0.0, 0.0, PI / 2, 0.0, 0.0, .07, .22, .07)), Rk.SA, 2, i.z, 0.0, 1.2) } else hale(i.x, 1.0, i.z, 1, Rk.SA); return }
        if (i.m == Es.BONCUK) { q(M.boncuk, T(i.x, y, i.z, 0.0, sr * 3 + i.z * .4, PI / 2, 1.05), Rk.SA, .45); return }
        if (i.m == Es.TOPLU) { val R = if (i.tur == 'm') Rk.KI else mermiR(i.tur); if (i.tur == 'm') q(M.toplu, T(i.x, y + .15, i.z, 1.15, sin(sr * 2.6) * .5, 0.0, 1.55), Rk.KI, .6) else mermi(i.tur, T(i.x, y + .15, i.z, .15, sin(sr * 2) * .6, .1, 1.35), i.s, i.z, 0); hale(i.x, y + .15, i.z, i.s, R)
            for (n in 0 until 10) { val a = n / 10.0 * TAU - sr; q(M.dikis, mul(T(i.x + cos(a) * .85, .07, i.z + sin(a) * .85, 0.0, -a), T(0.0, -.0, 0.0, PI / 2, 0.0, 0.0, .06, .3, .06)), R, 1.0) }; return }
        val ip = o.ipRenk[0]; hale(i.x, y + .1, i.z, i.s, if (i.m == Es.IPLIK) ip else Rk.SA); val d = sr * 2
        when (i.m) {
            Es.IPLIK -> q(M.yumak, T(i.x, y, i.z, .2, d, 0.0, .4), ip, .4); Es.DEV -> q(M.yumak, T(i.x, y, i.z, .2, d, 0.0, .5), Rk.SA, .4); Es.SIRMA -> q(M.makara, T(i.x, y - .42, i.z, 0.0, d, 0.0, .42), Rk.AL, .4)
            Es.MIKNATIS -> q(M.miknatis, T(i.x, y, i.z, .2, d, 0.0, .9), Rk.BE, .4); Es.NAZAR -> q(M.nazar, T(i.x, y, i.z, .2, d, 0.0, .9), Rk.BE, .3)
            Es.HALI -> for (n in -2..2) q(M.haliSerit, mul(T(i.x, y, i.z, .5, d, 0.0, .5), T(0.0, sin(n * .9 - sr * 7) * .08, n * .335)), if (n % 2 == 0) Rk.KI else Rk.MA, .35)
            else -> {}
        }
    }

    fun kur(gt: Double) {
        Havuz.sifirla(); for (m in M.hepsi) m.n = 0
        val p = o.p; val pz = o.pz; val sr = o.sr; val b = Dunya.D[o.bio(pz + 10)]; val zb = (floor(max(pz - 14, 0.0) / BL) + 1) * BL; val kos = o.st == St.KOS || o.st == St.DUR || o.st == St.SON
        // ----- renkler ve dalga -----
        val a = Dunya.D[o.bio(zb - 1)]; val n2 = Dunya.D[o.bio(zb + 1)]
        if (palZ != zb) { palZ = zb; for (i in 0..4) { u.yaz("uA", a.yol[0][i], i * 3); u.yaz("uA", a.yol[1][i], 15 + i * 3); u.yaz("uA", n2.yol[0][i], 30 + i * 3); u.yaz("uA", n2.yol[1][i], 45 + i * 3) } }
        u.yaz("uB", a.desen.toDouble(), n2.desen.toDouble(), zb - pz, 62.0)
        if (gok == null) { gok = b.gok.copyOf(); tep = b.tepeR.copyOf() }
        val g = gok!!; val e = 1 - exp(-gt * 1.6); for (i in g.indices) g[i] += (b.gok[i] - g[i]) * e; for (i in tep.indices) tep[i] += (b.tepeR[i] - tep[i]) * e
        u.yaz("uS", g, 0); u.yaz("uQ", tep, 0); bx = .0015 * sin(pz * .0061) + .0011 * sin(pz * .0023 + 2); u.yaz("uC", bx, .0013, sr, pz)
        val dl = o.dl; val wr = dl?.r ?: 1e4; val wa = (dl?.a ?: p.s).toDouble(); val wb = (dl?.b ?: p.s).toDouble(); val wo = if (dl != null) dl.z - pz else 0.0; u.yaz("uW", wr, wa, wb, wo)
        u.yaz("uP", p.x, 0.0, if (p.y < .1 && p.dal == 0.0 && p.halR < .2) .1 + max(0.0, p.sq) * .5 + p.bigR * .15 else 0.0, if (kos && p.zem < .1 && !p.dus) (1 - .75 * kis((p.y + p.yuk) / 4.5)) * (if (p.dal > 0) 0.0 else 1.0) else 0.0)
        val al = if (p.x2 > 0) .5 + .5 * sin(sr * 9) else 0.0; for ((i, c) in o.ipRenk.withIndex()) u.yaz("uY", v3(kar(c[0], 1.3, al), kar(c[1], .72, al), kar(c[2], .12, al)), i * 3)
        val H = u.f["uH"]!!; H.fill(0f); var n = 0; for (q in o.ob) if (q.m == Tur.DELIK && !q.yok && n < 8) { H[n * 4] = (q.z - q.d - pz).toFloat(); H[n * 4 + 1] = (q.z + q.d - pz).toFloat(); H[n * 4 + 2] = (q.x - q.w).toFloat(); H[n * 4 + 3] = (q.x + q.w).toFloat(); n++ }
        // ----- yol kenarı iğneleri -----
        for (i in floor((pz - 12) / 10.5).toInt()..((pz + 110) / 10.5).toInt()) for (q in intArrayOf(-1, 1)) koy(M.topuz, T(q * 3.98, -2.5, i * 10.5, .05, 0.0, -q * .13), Rk.RE[(i * 2 + (if (q > 0) 1 else 0) + 100) % 5])
        // ----- tepelerdeki dev dikiş kutusu eşyaları (iki yüzün eşyaları ayrı) -----
        val tur = Dunya.D[o.bio(pz + 30)].tepeler
        for (i in floor((pz - 14) / 3.0).toInt()..((pz + 140) / 3.0).toInt()) for (s in 0..1) {
            if (dl == null && s != p.s) continue
            val k = i * 2.0 + s; val q = if (ozet(k) < .5) -1.0 else 1.0; val x = q * (7.5 + ozet(k + .3).pow(1.6) * 32); val m = tur[(ozet(k + .6) * 4).toInt()]; val w = .8 + ozet(k + .8) * 1.1; val z = i * 3.0; val c = Rk.RE[(ozet(k + .45) * 6).toInt()]
            val t = when (m) { "dugme" -> T(x, 1.2 * w, z, 0.0, -q * .5, ozet(k) * 6, 2.2 * w); "topuz" -> T(x, -.4, z, .1, 0.0, (ozet(k + .2) - .5) * .4, 1.4 * w); else -> T(x, if (m == "ponpon" || m == "cam") .5 else -.3, z, 0.0, ozet(k) * 6, 0.0, (if (m == "makara" || m == "sepet") 2.0 else 1.7) * w) }
            koy(mod2[m]!!, t, c, s, z, x, 0.0, 1)
        }
        // ----- kasnak kapıları ve rekor ipi -----
        for (i in 1 + floor((pz - 20) / BL).toInt()..((pz + 100) / BL).toInt()) if (i > 0) koy(M.kasnak, T(0.0, 1.5, i * BL))
        if (p.kz > 200 && kos && !o.gunluk && abs(p.kz - pz) < 90) {
            val z = p.kz; for (q in intArrayOf(-1, 1)) koy(M.topuz, T(q * 3.7, 0.0, z), Rk.SA, 2)
            if (!p.rk) for (i in 0..8) { val x = -3.6 + i * .9; koy(M.dikis, kol(x, 3 + cos(i * .785) * .18, z, x + .9, 3 + cos((i + 1) * .785) * .18, z, .05), Rk.YU); if (i > 0) koy(M.kulah, T(x, 2.95 + cos(i * .785) * .15, z, PI, 0.0, 0.0, .3), Rk.RE[i % 5]) }
        }
        for (q in o.ob) if (q.m != Tur.DELIK && !q.yok) { engel(q); if (q.ok && q.s == p.s && q.ez == null && q.z - pz < 60) koy(M.ok, T(0.0, .05, q.z - 6.4 - sin(sr * 6) * .9, PI / 2, 0.0, 0.0, 2.3), Rk.SA, q.s, q.z - 6.4, 0.0, .5, 0) }
        for (i in o.it) esya(i)
        for (i in o.iz) koy(M.dikis, kol(i.x0, .05, i.z0, i.x1, .05, i.z1, .07), o.ipRenk[0], i.s, i.z0, 0.0, .25, 0)
        for (q in o.fx) koy(if (q.m == 0) M.dikis else if (q.m == 1) M.top else M.cam, if (q.m == 0) T(q.x, q.y, q.z, q.r, q.r * .7, 0.0, .045 * q.s, .42 * q.s, .045 * q.s) else T(q.x, q.y, q.z, 0.0, 0.0, 0.0, (if (q.m == 1) .13 else .09) * q.s * min(1.0, q.t * 3)), q.k, 2, q.z, 0.0, .3)
        // havada süzülen tiftik / ateşböceği
        val ds = Dunya.D[o.bio(pz + 30)].desen
        for (i in 0 until 46) { val h = ozet(i.toDouble()); val z = pz - 6 + mod(h * 977 + i * 2.1 - pz, 64.0); val w = if (ds == 2) 2.0 else if (ds == 3 || ds == 6) 1.5 else 1.0; koy(M.top, T((ozet(i + .5) - .5) * 24 + sin(sr + i) * .7, mod(ozet(i + .2) * 5 - sr * .4 * w, 5.0) + .2, z, 0.0, 0.0, 0.0, .035 * w + .02 * h), if (p.s == 1) Rk.SA else if (ds == 3) Rk.PE else Rk.YU, 2, z, 0.0, if (p.s == 1) 1.2 else 0.0) }
        // hız iplikleri
        val hn = if (kos && p.olu == 0.0) min(30.0, (o.hz - 15) * 2 + vites * 14) else 0.0; var i = 0
        while (i < hn) { val z = pz - 9 + mod(ozet(i + .7) * 4211 - pz * 1.6, 60.0); val x = (if (i % 2 == 1) 1 else -1) * (4.6 + ozet(i + .1) * 6); val y = .6 + ozet(i + .9) * 5; koy(M.dikis, kol(x, y, z, x, y, z + 2 + o.hz * .12, .018), if (p.s == 1) GECE else Rk.BE, 2, z, 0.0, .6); i++ }
        susler(); val ba = yum(.05, .9, max(o.mk.a, max(o.kd.a, o.bs.a))); if (ba < .99) { if (ba > 0) kokM = T(0.0, -24 * ba, 0.0).copyOf(); yapilar(); kokM = null }; if (!sade) gokyuzu(); boss(o.kd, 0); boss(o.bs, 1); boss(o.mk, 2); yikilan(); igneler(); adimGt = gt; adam(); kamera(gt, kos, wr, wa, wo)
    }
    private val GECE = hx(0x8fd8ff)

    /** 0 başlangıç hızı, 1 en yüksek hız; ilk hızlanmalar daha çok hissedilir */ private fun hizK() = kis((o.hz - 14.0) / 17).pow(.75)
    /** yeni diyara girerken ileri atılma */ private var vites = 0.0; private var vitesB = 0
    private fun kamera(gt: Double, kos: Boolean, wr: Double, wa: Double, wo: Double) {
        if (o.biT != vitesB) { if (kos && o.biT != 0) vites = 1.0; vitesB = o.biT }; vites = if (sakin) 0.0 else vites * exp(-gt * 1.5)
        val p = o.p; val mn = !kos; val ed = as_ > 1.25; val yer = o.und(o.pz); val K = 1 - exp(-gt * (if (mn) 3.4 else if (p.yon > .3) 4.0 else 9.0)); val h = Kamera()
        val fov = max((if (mn) .31 else .35) / as_, if (mn) .4 else .44)
        // menülerde kahraman, arayüzün boş bıraktığı yerin ortasına gelsin
        if (o.st == St.DUKKAN || o.st == St.ARSIV || o.st == St.AYAR) {
            h.y = yer + 1.9; val d = if (ed) 5.3 else max(5.3, 3.1 / fov); h.z = -d
            if (ed) { h.yaw = atan(.55 * fov * as_); h.pit = .16 } else h.pit = atan(1.15 / d) + atan(.52 * fov)
        } else if (mn) {
            h.y = yer + (if (ed) 1.7 else 2.0); val d = if (ed) max(5.6, 9.8 / as_) else max(6.1, 3.5 / fov); h.z = -d
            if (ed) { h.pit = .02; if (as_ < 1.8) h.yaw = atan(.08 * fov * as_) } else { val hu = if (as_ < .5556) 400 / as_ else 720.0; h.pit = atan(1.25 / d) + atan((1 - 2 * ((hu - 200) / 2 / hu + (if (as_ < .5556) .025 else .04))) * fov) }
        }
        else if (p.olu > 0) { h.x = p.x * .8; h.y = yer + 3.6; h.z = -6.4; h.pit = .42 }
        else { val hk = hizK(); h.x = p.x * .74 + bx * 90; h.y = yer + 5.7 - .8 * hk + p.zem * .6 + p.bigR * .8 + p.yuk * .8; h.z = -10 + 1.9 * hk - p.bigR * 1.6 - p.halR * 1.2; h.pit = .27 - .035 * hk + p.halR * .05; h.yaw = bx * 22; h.rol = -p.eg * .09 }
        kam.x += (h.x - kam.x) * K; kam.y += (h.y - kam.y) * (1 - exp(-gt * 7)); kam.z += (h.z - kam.z) * K; kam.yaw += (h.yaw - kam.yaw) * K; kam.pit += (h.pit - kam.pit) * K; kam.rol += (h.rol - kam.rol) * K
        val gir = if (kos && o.bosT < 1.7) sin(kis(o.bosT / 1.7) * PI) else 0.0; val yer2 = if (sakin || mn || p.olu > 0) 0.0 else 1.0
        val d = sin(o.dalKam * PI); kam.don += bx * o.hz * gt * .9; val sl = if (sakin) 0.0 else o.ss * o.ss * .22
        cik.x = kam.x + rast(-1.0, 1.0) * sl; cik.y = kam.y + (sin(p.faz * 2) * .022 - max(0.0, p.sq) * .5) * yer2 - d * 1.5 * (1 - p.halR) + rast(-1.0, 1.0) * sl; cik.z = kam.z; cik.yaw = kam.yaw; cik.pit = kam.pit - gir * .05 * yer2; cik.rol = kam.rol + sin(p.faz) * .0035 * yer2; cik.don = kam.don
        cik.k = if (p.s == 1) kar(wa, 1.0, yum(0.0, 1.0, (wr - abs(70 - wo)) / 9)) else 0.0
        cik.fov = fov * (1 + (if (kos) .02 + .32 * hizK() + vites * .13 else 0.0) + p.bigR * .05 + d * .12 - gir * .07 * yer2); cik.egri = if (sakin) 0.0 else d * 1.3 + (if (kos) .22 * hizK() + vites * .35 else 0.0)
        if (o.st == St.KOS && p.ip < 26 && p.olu == 0.0) u.yaz("uF", .6, .06, .08, max(o.vig[3], .34 + .2 * sin(o.sr * 8))) else u.yaz("uF", o.vig, 0)
    }
}
