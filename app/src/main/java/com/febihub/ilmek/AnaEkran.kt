package com.febihub.ilmek

import android.app.Activity
import android.content.Context
import android.graphics.Canvas
import android.graphics.Rect
import android.media.*
import android.opengl.GLSurfaceView
import android.os.*
import android.provider.Settings
import android.util.Log
import android.view.*
import android.widget.FrameLayout
import android.window.OnBackInvokedDispatcher
import javax.microedition.khronos.egl.EGLConfig
import javax.microedition.khronos.opengles.GL10
import kotlin.math.*

// ===== Android'e dokunan tek dosya: pencere, dokunma, titreşim, ses çıkışı, kayıt =====

class AnaEkran : Activity() {
    private lateinit var oyun: Oyun; private lateinit var arayuz: Arayuz; private lateinit var gl: GLSurfaceView; private lateinit var ust: Ust; private lateinit var cikis: SesCikisi
    @Volatile private var hazir = false; @Volatile private var hata = ""; private var acik = false

    override fun onCreate(b: Bundle?) {
        super.onCreate(b)
        val am = getSystemService(AUDIO_SERVICE) as AudioManager; val hz = am.getProperty(AudioManager.PROPERTY_OUTPUT_SAMPLE_RATE)?.toIntOrNull()?.takeIf { it in 22050..96000 } ?: 48000
        val kasa = getSharedPreferences("ilmek", Context.MODE_PRIVATE); val ses = Ses(hz)
        oyun = Oyun(ses, titresimci()) { kasa.edit().putString("kayit", it).apply() }
        oyun.ky.oku(kasa.getString("kayit", "") ?: ""); ses.muzikAcik = oyun.ky.muzik; ses.efektAcik = oyun.ky.efekt; oyun.yeni()
        arayuz = Arayuz(oyun) { k -> synchronized(oyun) { oyun.eylem(k) } }; arayuz.yogun = resources.displayMetrics.density
        cikis = SesCikisi(ses, am) { runOnUiThread { synchronized(oyun) { oyun.mola() } } }
        gl = GLSurfaceView(this); gl.setEGLContextClientVersion(3); gl.setEGLConfigChooser(8, 8, 8, 0, 0, 0); gl.preserveEGLContextOnPause = true; gl.setRenderer(Cizici()); ust = Ust(this)
        setContentView(FrameLayout(this).apply { addView(gl); addView(ust) })
        if (Build.VERSION.SDK_INT >= 28) window.attributes = window.attributes.apply { layoutInDisplayCutoutMode = WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES }
        if (Build.VERSION.SDK_INT >= 33) onBackInvokedDispatcher.registerOnBackInvokedCallback(OnBackInvokedDispatcher.PRIORITY_DEFAULT) { geri() }
        volumeControlStream = AudioManager.STREAM_MUSIC
    }
    override fun onResume() { super.onResume(); acik = true; arayuz.sakin = Settings.Global.getFloat(contentResolver, Settings.Global.ANIMATOR_DURATION_SCALE, 1f) == 0f; gl.onResume(); cikis.basla(); ust.invalidate(); tamEkran() }
    override fun onPause() { acik = false; synchronized(oyun) { oyun.mola(); oyun.yedekle(); oyun.kaydet() }; cikis.dur(); gl.onPause(); super.onPause() }
    override fun onWindowFocusChanged(f: Boolean) { super.onWindowFocusChanged(f); if (f) tamEkran() else synchronized(oyun) { oyun.mola() } }
    @Suppress("DEPRECATION") private fun tamEkran() {
        if (Build.VERSION.SDK_INT >= 30) { window.setDecorFitsSystemWindows(false); window.insetsController?.let { it.hide(WindowInsets.Type.systemBars()); it.systemBarsBehavior = WindowInsetsController.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE } }
        else window.decorView.systemUiVisibility = View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY or View.SYSTEM_UI_FLAG_FULLSCREEN or View.SYSTEM_UI_FLAG_HIDE_NAVIGATION or View.SYSTEM_UI_FLAG_LAYOUT_STABLE or View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN or View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION
    }
    private fun geri() { val s = synchronized(oyun) { oyun.st }; when (s) { St.KOS -> synchronized(oyun) { oyun.mola() }; St.DUR -> eylem("devam"); St.MENU -> moveTaskToBack(true); St.SON -> eylem("menu"); else -> eylem("geri") } }
    private fun eylem(k: String) = synchronized(oyun) { oyun.eylem(k) }
    @Deprecated("Android 13 öncesi geri tuşu") override fun onBackPressed() = geri()

    override fun onKeyDown(k: Int, e: KeyEvent): Boolean {
        val h = when (k) { KeyEvent.KEYCODE_DPAD_LEFT, KeyEvent.KEYCODE_A -> 'l'; KeyEvent.KEYCODE_DPAD_RIGHT, KeyEvent.KEYCODE_D -> 'r'; KeyEvent.KEYCODE_DPAD_UP, KeyEvent.KEYCODE_W, KeyEvent.KEYCODE_SPACE, KeyEvent.KEYCODE_BUTTON_A -> 'u'; KeyEvent.KEYCODE_DPAD_DOWN, KeyEvent.KEYCODE_S, KeyEvent.KEYCODE_BUTTON_B -> 'd'; else -> ' ' }
        val s = synchronized(oyun) { oyun.st }
        if (s == St.KOS && h != ' ') { if (e.repeatCount == 0) synchronized(oyun) { oyun.hamle(h) }; return true }
        if (e.repeatCount == 0) when (k) {
            KeyEvent.KEYCODE_P, KeyEvent.KEYCODE_BUTTON_START -> { if (s == St.KOS) synchronized(oyun) { oyun.mola() } else if (s == St.DUR) eylem("devam"); return true }
            KeyEvent.KEYCODE_SPACE, KeyEvent.KEYCODE_ENTER, KeyEvent.KEYCODE_DPAD_CENTER, KeyEvent.KEYCODE_BUTTON_A -> { when (s) { St.DUR -> eylem("devam"); St.MENU, St.SON -> eylem("kos"); else -> return super.onKeyDown(k, e) }; return true }
        }
        return super.onKeyDown(k, e)
    }

    private fun titresimci(): (LongArray) -> Unit {
        @Suppress("DEPRECATION") val v = if (Build.VERSION.SDK_INT >= 31) (getSystemService(VIBRATOR_MANAGER_SERVICE) as VibratorManager).defaultVibrator else getSystemService(VIBRATOR_SERVICE) as Vibrator
        if (!v.hasVibrator()) return {}
        return { d -> try { v.vibrate(if (d.size == 1) VibrationEffect.createOneShot(d[0], if (v.hasAmplitudeControl()) (60 + d[0] * 3).toInt().coerceAtMost(255) else VibrationEffect.DEFAULT_AMPLITUDE) else VibrationEffect.createWaveform(d, -1)) } catch (_: Exception) {} }
    }

    /** OpenGL ipliği: oyunu ilerletir, sahneyi çizer, yavaş telefonda çözünürlüğü kendiliğinden düşürür */
    private inner class Cizici : GLSurfaceView.Renderer {
        private var sahne: Sahne? = null; private var motor: Motor? = null; private var son = 0L; private var kareN = 0; private var kareT = 0.0; private var kilit = false; private var oncekiKare = 0.0; private var onceki = 0.0; private var taban = 0; private var bas = 0L; private var sonSt = St.MENU; private var sonIp = ""
        override fun onSurfaceCreated(g: GL10?, c: EGLConfig?) {
            try {
                val t = System.nanoTime(); val s = sahne ?: Sahne(oyun).also { sahne = it }; val m = motor ?: Motor(s.u).also { motor = it; it.kalite = kis(oyun.ky.q - 1, 0, 5) }
                m.kur(); son = System.nanoTime(); bas = son; hazir = true; Log.i("ILMEK", "hazir ${(son - t) / 1000000} ms, ${android.opengl.GLES20.glGetString(android.opengl.GLES20.GL_RENDERER)}")
            } catch (e: Throwable) { hata = e.message ?: e.toString(); Log.e("ILMEK", "acilamadi", e) }
        }
        override fun onSurfaceChanged(g: GL10?, w: Int, h: Int) { if (hata.isEmpty()) { motor?.boyut(w, h); sahne?.as_ = w.toDouble() / h } }
        override fun onDrawFrame(g: GL10?) {
            val s = sahne; val m = motor; if (hata.isNotEmpty() || s == null || m == null) return
            val t = System.nanoTime(); val ham = (t - son) / 1e9; val gt = kis(ham, .001, .05); son = t; s.sakin = arayuz.sakin; val st: St; val pz: Double
            synchronized(oyun) { oyun.kare(gt); st = oyun.st; if (st != St.DUR || sonSt != st) s.kur(gt); pz = oyun.pz }
            if (st != sonSt) Log.i("ILMEK", "ekran $st"); sonSt = st; val ip = oyun.ipuc; if (ip != sonIp) { sonIp = ip; if (ip.isNotEmpty()) Log.i("ILMEK", "ipucu ${oyun.ipucOk} $ip") }; m.ciz(s.cik, pz); if (st == St.DUR) SystemClock.sleep(90) // duran sahneyi tam hız çizip pili ve işlemciyi yorma
            val takilma = ham > .1 && oncekiKare < .1; oncekiKare = ham // tek seferlik takılma ölçüye girmesin
            if (st != St.DUR && t - bas > 1_500_000_000L && !takilma && !kilit) {
                kareT += min(ham, .3)
                if (++kareN > 45 || kareT > 2.0 && kareN > 8) {
                    val a = kareT / kareN; kareN = 0; kareT = 0.0
                    if (a > 1 / 43.0) {
                        if (onceki == 0.0 || a < onceki * .9) { onceki = a; taban = m.kalite }
                        if (m.kalite - taban > 1) { m.kalite = taban; kilit = true } else if (m.kalite < 5) m.kalite = min(5, m.kalite + (if (a > 1 / 24.0) 2 else 1)) else kilit = true
                        Log.i("ILMEK", "kare %.1f ms, kalite ${m.kalite}".format(a * 1000)); oyun.ky.q = m.kalite; m.boyut(m.ekW, m.ekH)
                    }
                }
            }
        }
    }

    /** Oyunun üstündeki saydam arayüz katmanı ve dokunma */
    private inner class Ust(c: Context) : View(c) {
        private var son = 0L; private var pid = -1; private var ax = 0f; private var ay = 0f; private var yon = ' '; private var oyunda = false
        init { isFocusable = true; contentDescription = "İlmek oyunu" }
        override fun onApplyWindowInsets(i: WindowInsets): WindowInsets { if (Build.VERSION.SDK_INT >= 28) { val d = i.displayCutout; arayuz.pUst = (d?.safeInsetTop ?: 0).toFloat(); arayuz.pAlt = (d?.safeInsetBottom ?: 0).toFloat(); arayuz.pSol = (d?.safeInsetLeft ?: 0).toFloat(); arayuz.pSag = (d?.safeInsetRight ?: 0).toFloat() }; return super.onApplyWindowInsets(i) }
        override fun onLayout(ch: Boolean, l: Int, t: Int, r: Int, b: Int) { if (Build.VERSION.SDK_INT >= 29) systemGestureExclusionRects = listOf(Rect(0, 0, r - l, b - t)) }
        override fun onDraw(c: Canvas) {
            val t = System.nanoTime(); val gt = if (son == 0L) .016f else min(.05f, (t - son) / 1e9f); son = t
            if (hazir) { val st = synchronized(oyun) { arayuz.kopya(); oyun.st }; arayuz.ciz(c, width, height, gt); if (keepScreenOn != (st == St.KOS)) keepScreenOn = st == St.KOS } else arayuz.yukleniyor(c, width, height, gt, hata)
            if (acik && hata.isEmpty()) { if (hazir && arayuz.dingin) postInvalidateDelayed(45) else postInvalidateOnAnimation() }
        }
        private var sonDokun = 0L; private var dx0 = 0f
        override fun onTouchEvent(e: MotionEvent): Boolean {
            if (!hazir) return true
            when (e.actionMasked) {
                MotionEvent.ACTION_DOWN, MotionEvent.ACTION_POINTER_DOWN -> {
                    val i = e.actionIndex; val x = e.getX(i); val y = e.getY(i); val d = arayuz.bas(x, y); pid = e.getPointerId(i); ax = x; ay = y; yon = ' '; oyunda = !d
                    if (!d) synchronized(oyun) { if (oyun.st == St.MENU) oyun.dal() }
                }
                MotionEvent.ACTION_MOVE -> { val i = e.findPointerIndex(pid); if (i < 0) return true; if (!oyunda) { arayuz.surukle(e.getY(i)); return true }
                    for (h in 0 until e.historySize) kaydir(e.getHistoricalX(i, h), e.getHistoricalY(i, h)); kaydir(e.getX(i), e.getY(i)) }
                MotionEvent.ACTION_UP, MotionEvent.ACTION_POINTER_UP -> { val i = e.actionIndex; if (e.getPointerId(i) == pid) { if (!oyunda) arayuz.birak(e.getX(i), e.getY(i)) else { for (h in 0 until e.historySize) kaydir(e.getHistoricalX(i, h), e.getHistoricalY(i, h)); kaydir(e.getX(i), e.getY(i))
                        // çift dokunuş: kaykay
                        if (yon == ' ') { if (e.eventTime - sonDokun < 320 && abs(e.getX(i) - dx0) < width * .25f) { synchronized(oyun) { oyun.hamle('k') }; sonDokun = 0 } else { sonDokun = e.eventTime; dx0 = e.getX(i) } } else sonDokun = 0 } // hızlı fiskenin sonu kalkış olayında gelir
                    oyunda = false; pid = -1 } }
                MotionEvent.ACTION_CANCEL -> { arayuz.iptal(); oyunda = false; pid = -1 }
            }
            return true
        }
        /** parmak kalkmadan yön değiştirilebilir; aynı yönde uzun kaydırma tek hamledir, yay çizen parmak yanlış hamle yapmaz */
        private fun kaydir(x: Float, y: Float) {
            val dp = resources.displayMetrics.density; val dx = x - ax; val dy = y - ay; val n = (min(width, height) * .055f).coerceIn(18 * dp, 30 * dp); val k = max(abs(dx), abs(dy)); if (k < n) return
            val a = if (abs(dx) > abs(dy)) (if (dx > 0) 'r' else 'l') else (if (dy > 0) 'd' else 'u')
            if (a != yon) { if (yon != ' ' && k < n * 1.6f) return; synchronized(oyun) { oyun.hamle(a) }; yon = a }
            ax = x; ay = y
        }
    }
}

/** Hesaplanan sesi hoparlöre yollayan iplik */
private class SesCikisi(val ses: Ses, val am: AudioManager, val sustur: () -> Unit) {
    @Volatile private var calis = false; private var iplik: Thread? = null; private var istek: AudioFocusRequest? = null
    private val oz = AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_GAME).setContentType(AudioAttributes.CONTENT_TYPE_MUSIC).build()
    fun basla() {
        if (calis) return; calis = true; ses.disMuzik = am.isMusicActive
        if (!ses.disMuzik) { val r = AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN).setAudioAttributes(oz).setOnAudioFocusChangeListener { if (it == AudioManager.AUDIOFOCUS_LOSS || it == AudioManager.AUDIOFOCUS_LOSS_TRANSIENT) sustur() }.build(); istek = r; am.requestAudioFocus(r) }
        iplik = Thread({ dongu() }, "ses").also { it.start() }
    }
    fun dur() { calis = false; try { iplik?.join(400) } catch (_: InterruptedException) {}; iplik = null; istek?.let { am.abandonAudioFocusRequest(it) }; istek = null }
    private fun dongu() {
        Process.setThreadPriority(Process.THREAD_PRIORITY_URGENT_AUDIO); val n = 240; var t: AudioTrack? = null
        try {
            ses.hazirla(); val az = AudioTrack.getMinBufferSize(ses.hz, AudioFormat.CHANNEL_OUT_STEREO, AudioFormat.ENCODING_PCM_FLOAT); if (az <= 0) return
            t = AudioTrack.Builder().setAudioAttributes(oz).setAudioFormat(AudioFormat.Builder().setSampleRate(ses.hz).setEncoding(AudioFormat.ENCODING_PCM_FLOAT).setChannelMask(AudioFormat.CHANNEL_OUT_STEREO).build())
                .setBufferSizeInBytes(max(az, n * 8 * 4)).setPerformanceMode(AudioTrack.PERFORMANCE_MODE_LOW_LATENCY).build()
            val b = FloatArray(n * 2); t.play(); while (calis) { ses.uret(b, n); if (t.write(b, 0, b.size, AudioTrack.WRITE_BLOCKING) < 0) break }
        } catch (e: Exception) { Log.w("ILMEK", "ses yok", e) } finally { try { t?.pause(); t?.flush(); t?.release() } catch (_: Exception) {} }
    }
}
