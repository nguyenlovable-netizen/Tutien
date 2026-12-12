package com.tutien.game

import android.content.Context
import android.graphics.*
import android.view.HapticFeedbackConstants
import android.view.MotionEvent
import android.view.View
import kotlin.math.*
import kotlin.random.Random

private fun ia(vararg v: Long) = IntArray(v.size) { v[it].toInt() }

private class Pt(var x: Float, var y: Float, var vx: Float, var vy: Float, var life: Float, val max: Float,
                 val color: Int, val size: Float, val grav: Float = 0f)
private class Ft(var x: Float, var y: Float, val s: String, val color: Int, var life: Float, val size: Float)

class GameView(ctx: Context) : View(ctx) {
    private val g = Game(ctx)
    private val dp = resources.displayMetrics.density
    private val rnd = Random(11)
    private var W = 1f; private var H = 1f
    private var tab = 0
    private var last = 0L
    private var time = 0f

    private val p = Paint(Paint.ANTI_ALIAS_FLAG)
    private val bp = Paint()                       // vẽ điểm ảnh: không làm mịn
    private val dst = RectF()
    private val bmps = HashMap<String, Bitmap>()
    private val parts = ArrayList<Pt>()
    private val floats = ArrayList<Ft>()
    private val path = Path()

    // hoạt ảnh
    private var tapPulse = 0f; private var atkT = 1f; private var monAtkT = 1f
    private var mFlash = 0f; private var pFlash = 0f; private var mDeath = 0f
    private var shake = 0f; private var flash = 0f; private var slashT = 1f
    private var bannerT = 0f; private var banner = ""; private var bannerColor = 0xFFFFD84A.toInt()
    private var ripple = 0f; private var burst = 0f
    private var petalT = 0f; private var moteT = 0f
    private var lastBolt = -1f; private var boltSeed = 0
    private var lastSkBolt = -1f; private var skSeed = 0
    private var subTab = 0; private var lastRealm = -1; private var auraT = 0f
    private var bannerSub = ""

    private lateinit var skyShader: Shader
    private val stars = FloatArray(90 * 3)
    private val peaks = ArrayList<Path>()
    private val peakColors = intArrayOf(0xFF2E2A5C.toInt(), 0xFF241F4A.toInt(), 0xFF1A1638.toInt())
    private val realmColor = ia(0xFF7FE8FF, 0xFF8DFFB0, 0xFFFFE066, 0xFFFFA45E, 0xFFFF7A9E, 0xFFC58CFF, 0xFF7FA8FF, 0xFFFFFFFF, 0xFFFFD84A)
    private val auraCol = ia(0xFF7FE8FF, 0xFF8DFFB0, 0xFFFFE066, 0xFFFF7A4A, 0xFFA8E8FF, 0xFFC58CFF, 0xFF4FA8FF, 0xFFFFFFFF, 0xFFFFD84A)
    private val skCol = ia(0xFF7FD8FF, 0xFFFF7A4A, 0xFFFFE066, 0xFF8DFFB0, 0xFFFF5C7A, 0xFFC58CFF)
    private val rarCol = ia(0xFFB0B0C0, 0xFF6FD36F, 0xFF5FB0E6, 0xFFB58AE8, 0xFFFFD84A)
    private val bladeL = ia(0xFFE9F6FF, 0xFFBFFFC8, 0xFFBFE8FF, 0xFFE8D0FF, 0xFFFFF0B0)
    private val bladeD = ia(0xFFA9D8F0, 0xFF6FD36F, 0xFF5FB0E6, 0xFFB58AE8, 0xFFFFD84A)
    private val SKY = arrayOf(
        ia(0xFF0B0A24, 0xFF1E1747, 0xFF4A2D6B, 0xFF8A4F7A), ia(0xFF06161F, 0xFF0F3B3A, 0xFF1F6B55, 0xFF6FA878),
        ia(0xFF1F0A0A, 0xFF4A1515, 0xFF8A3A1A, 0xFFD2782F), ia(0xFF081A2E, 0xFF12396B, 0xFF2E78A8, 0xFF8FD0E8),
        ia(0xFF0A0610, 0xFF2A0F2E, 0xFF5C1F4A, 0xFFA33A5A), ia(0xFF0B0824, 0xFF2A1B5E, 0xFF5A3AA0, 0xFF9A7AE0),
        ia(0xFF021A22, 0xFF053A50, 0xFF0B6A8C, 0xFF3CC0D8), ia(0xFF05060F, 0xFF101A40, 0xFF2A3A8A, 0xFF7A8AE8),
        ia(0xFF14100A, 0xFF3A2A0A, 0xFF8A6A1A, 0xFFF0D060))
    // ngoại hình tu sĩ theo cảnh giới: tóc (h,H), áo (w,W), đai (b,B), viền (g,G)
    private val look = arrayOf(
        ia(0xFF2E2E4D, 0xFF5A5A8A, 0xFFF4F1EA, 0xFFBFBCCF, 0xFF5FB0E6, 0xFF2F6AA3, 0xFFFFD84A, 0xFFC9962A),
        ia(0xFF2E2E4D, 0xFF5A5A8A, 0xFFDDF5E0, 0xFFA9D8B0, 0xFF6FD36F, 0xFF3C8F3C, 0xFFFFD84A, 0xFFC9962A),
        ia(0xFF4A3020, 0xFF7A5030, 0xFFFFF3C4, 0xFFE8D08A, 0xFFFFC93C, 0xFFC9962A, 0xFFFFFFFF, 0xFFFFD84A),
        ia(0xFF6A2A2A, 0xFFB04A4A, 0xFFFFE0C8, 0xFFF0A878, 0xFFF08A3C, 0xFFB8561C, 0xFFFFD84A, 0xFFC9962A),
        ia(0xFFBFBCCF, 0xFFF4F1EA, 0xFFF8DDF0, 0xFFE0A8D0, 0xFFE86FA8, 0xFFB04A80, 0xFFFFD84A, 0xFFC9962A),
        ia(0xFF3A2A6A, 0xFF7C52B8, 0xFFE8DCFF, 0xFFB58AE8, 0xFF7C52B8, 0xFF4A2A80, 0xFFC8F4FF, 0xFF7FD0FF),
        ia(0xFF1A3A6A, 0xFF3F7AC0, 0xFFD8F0FF, 0xFF9AC8F0, 0xFF2F6AA3, 0xFF1B3F6A, 0xFFFFFFFF, 0xFFBFE8FF),
        ia(0xFFD8D8E8, 0xFFFFFFFF, 0xFFFFFFFF, 0xFFE8E8F8, 0xFFFFD84A, 0xFFC9962A, 0xFFFFFFFF, 0xFFFFF0B0),
        ia(0xFFE0A800, 0xFFFFE066, 0xFFFFF6D0, 0xFFFFE066, 0xFFFF4B4B, 0xFF9C2A2A, 0xFFFFFFFF, 0xFFFFD84A))
    private val armCols = ia(0xFF9A9AAC, 0xFF5A5A70, 0xFF6FD36F, 0xFF3C8F3C, 0xFF5FB0E6, 0xFF2F6AA3, 0xFFB58AE8, 0xFF7C52B8, 0xFFFFD84A, 0xFFC9962A)

    private val swaps = HashMap<String, Map<Char, Int>>()
    init {
        swaps["WOLF1"] = mapOf('m' to 0xFFC06060.toInt(), 'M' to 0xFF703030.toInt())
        swaps["WOLF2"] = mapOf('m' to 0xFFA070E0.toInt(), 'M' to 0xFF503080.toInt())
        swaps["FOX1"] = mapOf('o' to 0xFF7FD0FF.toInt())
        swaps["FOX2"] = mapOf('o' to 0xFFB58AE8.toInt())
        swaps["GHOST1"] = mapOf('b' to 0xFF6FD36F.toInt(), 'l' to 0xFFC8FFC8.toInt(), 'L' to 0xFF3C8F3C.toInt())
        swaps["GHOST2"] = mapOf('b' to 0xFFE0483E.toInt(), 'l' to 0xFFFFD0A0.toInt(), 'L' to 0xFFB8561C.toInt())
        val kc = mapOf(
            "BAT" to ia(0xFF8A5AB0, 0xFF4A2A70, 0xFF5A6AB0, 0xFF2A3A70, 0xFFC04A6A, 0xFF70203A),
            "SNAKE" to ia(0xFF4FB04F, 0xFF2A702A, 0xFF505060, 0xFF2A2A38, 0xFFE0B030, 0xFF8A6A10),
            "SPIDER" to ia(0xFF7A5A3A, 0xFF3A2A1A, 0xFFB04040, 0xFF6A1A1A, 0xFF6A3AA0, 0xFF3A1A60),
            "GOLEM" to ia(0xFF9A9AAA, 0xFF5A5A6A, 0xFF6A7A9A, 0xFF3A4A6A, 0xFFD0B050, 0xFF8A6A20),
            "SKULL" to ia(0xFFE8E4D0, 0xFFA8A490, 0xFFC8D8E8, 0xFF8898A8, 0xFFE8B0B0, 0xFFA86868),
            "DRAGON" to ia(0xFF3AA0A0, 0xFF1A6060, 0xFFD05A3A, 0xFF8A2A1A, 0xFFE0C040, 0xFFA07A10))
        for ((k, cols) in kc) for (v in 0..2) swaps[k + v] = mapOf('a' to cols[v * 2], 'A' to cols[v * 2 + 1])
    }

    init {
        val gain = g.load()
        if (gain > 1.0) showBanner("Lúc vắng mặt, +" + fmt(gain) + " linh khí", 0xFF7FE8FF.toInt())
        for (i in stars.indices step 3) { stars[i] = rnd.nextFloat(); stars[i + 1] = rnd.nextFloat() * 0.5f; stars[i + 2] = rnd.nextFloat() * 6.28f }
        isFocusable = true
    }

    fun onPauseGame() { g.save() }

    override fun onSizeChanged(w: Int, h: Int, ow: Int, oh: Int) {
        W = w.toFloat(); H = h.toFloat()
        buildSky()
        peaks.clear()
        val r = Random(5)
        for (l in 0 until 3) {
            val base = H * (0.50f + 0.045f * l); val amp = H * (0.11f - 0.02f * l)
            val a1 = r.nextFloat() * 6f; val a2 = r.nextFloat() * 6f
            val pa = Path(); pa.moveTo(0f, H)
            var x = 0f
            while (x <= W + 12f) {
                val y = base - amp * (0.55f + 0.45f * sin(x / W * (3.2f + l) + a1)) - amp * 0.35f * abs(sin(x / W * (7f + 2 * l) + a2))
                pa.lineTo(x, y); x += 12f
            }
            pa.lineTo(W, H); pa.close(); peaks.add(pa)
        }
    }

    private fun buildSky() {
        lastRealm = g.realm()
        skyShader = LinearGradient(0f, 0f, 0f, H * 0.62f, SKY[lastRealm], floatArrayOf(0f, 0.45f, 0.8f, 1f), Shader.TileMode.CLAMP)
    }

    // ---------------- tiện ích
    private fun fmt(v: Double): String {
        if (v < 10000) return v.toLong().toString()
        val u = arrayOf("", "K", "M", "B", "T", "Qa", "Qi", "Sx", "Sp")
        var x = v; var i = 0
        while (x >= 1000 && i < u.size - 1) { x /= 1000; i++ }
        return String.format("%.1f%s", x, u[i])
    }

    private fun build(name: String, sw: Map<Char, Int>?): Bitmap {
        val rows = Sprites.map[name]!!
        val w = rows[0].length; val h = rows.size
        val b = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        for (y in 0 until h) for (x in 0 until w) {
            val ch = rows[y][x]
            if (ch != '.') b.setPixel(x, y, sw?.get(ch) ?: Sprites.pal[ch] ?: 0)
        }
        return b
    }

    private fun sprite(name: String, key: String = ""): Bitmap = bmps.getOrPut(name + "|" + key) { build(name, swaps[key]) }

    /** Tu sĩ: màu tóc, áo theo cảnh giới; màu đai theo độ hiếm áo giáp. */
    private fun playerSprite(name: String): Bitmap {
        val r = g.realm(); val ar = g.eqRar[1]
        val key = name + "|P" + r + "_" + ar
        val hit = bmps[key]
        if (hit != null) return hit
        val l = look[r]; val sw = HashMap<Char, Int>()
        sw['h'] = l[0]; sw['H'] = l[1]; sw['w'] = l[2]; sw['W'] = l[3]; sw['b'] = l[4]; sw['B'] = l[5]; sw['g'] = l[6]; sw['G'] = l[7]
        if (ar >= 0) { sw['b'] = armCols[ar * 2]; sw['B'] = armCols[ar * 2 + 1] }
        val b = build(name, sw); bmps[key] = b; return b
    }

    private val flashFilters = HashMap<Int, PorterDuffColorFilter>()
    private fun drawSprite(c: Canvas, b: Bitmap, cx: Float, bottom: Float, scale: Float, flip: Boolean = false,
                           tint: Int = 0, alpha: Int = 255, sx: Float = 1f, sy: Float = 1f) {
        val w = b.width * scale * sx; val h = b.height * scale * sy
        dst.set(cx - w / 2, bottom - h, cx + w / 2, bottom)
        bp.alpha = alpha
        bp.colorFilter = if (tint != 0) flashFilters.getOrPut(tint) { PorterDuffColorFilter(tint, PorterDuff.Mode.SRC_ATOP) } else null
        c.save()
        if (flip) c.scale(-1f, 1f, cx, 0f)
        c.drawBitmap(b, null, dst, bp)
        c.restore()
        bp.colorFilter = null; bp.alpha = 255
    }

    private fun text(c: Canvas, s: String, x: Float, y: Float, sizeSp: Float, color: Int, align: Paint.Align = Paint.Align.CENTER,
                     bold: Boolean = false, serif: Boolean = false, alpha: Int = 255, maxW: Float = 0f) {
        p.style = Paint.Style.FILL; p.color = color; p.alpha = alpha
        p.textSize = sizeSp * dp; p.textAlign = align
        p.typeface = if (serif) (if (bold) Typeface.create(Typeface.SERIF, Typeface.BOLD) else Typeface.SERIF)
                     else (if (bold) Typeface.DEFAULT_BOLD else Typeface.DEFAULT)
        if (maxW > 0f) { val w = p.measureText(s); if (w > maxW) p.textSize = p.textSize * maxW / w }
        c.drawText(s, x, y, p); p.alpha = 255
    }

    private fun glow(c: Canvas, x: Float, y: Float, r: Float, color: Int, a: Float) {
        p.style = Paint.Style.FILL
        p.shader = RadialGradient(x, y, max(r, 1f), (color and 0xFFFFFF) or ((a * 255).toInt().coerceIn(0, 255) shl 24),
            color and 0xFFFFFF, Shader.TileMode.CLAMP)
        c.drawCircle(x, y, r, p); p.shader = null
    }

    private fun showBanner(s: String, col: Int) { banner = s; bannerColor = col; bannerT = 2.6f; bannerSub = "" }
    private fun addPt(x: Float, y: Float, vx: Float, vy: Float, life: Float, col: Int, size: Float, grav: Float = 0f) {
        if (parts.size < 450) parts.add(Pt(x, y, vx, vy, life, life, col, size, grav))
    }
    private fun burstAt(x: Float, y: Float, n: Int, col: Int, speed: Float) {
        for (i in 0 until n) {
            val a = rnd.nextFloat() * 6.283f; val s = speed * (0.35f + rnd.nextFloat() * 0.65f)
            addPt(x, y, cos(a) * s, sin(a) * s, 0.6f + rnd.nextFloat() * 0.5f, col, (3 + rnd.nextInt(4)) * dp, 260f * dp)
        }
    }

    // ---------------- bố cục
    private val topPad get() = 34 * dp
    private val tabH get() = 64 * dp
    private val tabTop get() = H - tabH - 18 * dp
    private val groundY get() = H * 0.58f
    private fun btnRect(): RectF { val w = 250 * dp; return RectF(W / 2 - w / 2, tabTop - 76 * dp, W / 2 + w / 2, tabTop - 20 * dp) }
    private fun rowRect(i: Int): RectF { val t = H * 0.355f + i * 88 * dp; return RectF(18 * dp, t, W - 18 * dp, t + 78 * dp) }

    // ---------------- vòng lặp
    override fun onDraw(c: Canvas) {
        val now = System.nanoTime()
        var dt = if (last == 0L) 0.016f else (now - last) / 1e9f
        last = now; if (dt > 0.1f) dt = 0.1f
        step(dt); frame(c)
        postInvalidateOnAnimation()
    }

    override fun onWindowFocusChanged(hasWindowFocus: Boolean) { super.onWindowFocusChanged(hasWindowFocus); last = 0L; if (!hasWindowFocus) g.save() }

    private fun charPos(): Float = W / 2
    private fun playerX(): Float = W * 0.27f
    private fun monsterX(): Float = W * 0.73f
    private fun huntScale(): Float = max(3, (W * 0.22f / 16).toInt()).toFloat()
    private fun sitScale(): Float = max(4, (W * 0.40f / 16).toInt()).toFloat()

    private fun step(dt: Float) {
        time += dt
        if (g.realm() != lastRealm && W > 1f) buildSky()
        g.update(dt.toDouble(), tab == 1)
        tapPulse = max(0f, tapPulse - dt * 3f); mFlash = max(0f, mFlash - dt * 6f); pFlash = max(0f, pFlash - dt * 5f)
        atkT = min(1f, atkT + dt / 0.38f); monAtkT = min(1f, monAtkT + dt / 0.42f); slashT = min(1f, slashT + dt / 0.28f)
        shake = max(0f, shake - dt * 2.2f); flash = max(0f, flash - dt * 2.6f); bannerT = max(0f, bannerT - dt)
        ripple = min(1f, ripple + dt * 2.2f); burst = min(1f, burst + dt * 0.9f)
        if (!g.mAlive) mDeath = min(1f, mDeath + dt * 2.2f) else mDeath = 0f

        while (true) {
            val e = g.events.poll() ?: break
            when (e.t) {
                E_TAP -> { tapPulse = 1f; ripple = 0f
                    floats.add(Ft(W / 2 + (rnd.nextFloat() - 0.5f) * 90 * dp, groundY - sitScale() * 15, "+" + fmt(e.v), 0xFF9FF0FF.toInt(), 1.1f, 20f))
                    for (i in 0..3) addPt(W / 2, groundY - sitScale() * 9, (rnd.nextFloat() - 0.5f) * 220 * dp, -rnd.nextFloat() * 260 * dp, 0.7f, 0xFFBFF6FF.toInt(), 3 * dp, 300 * dp) }
                E_P_ATK -> { atkT = 0f }
                E_P_HIT -> { mFlash = 1f; slashT = 0f
                    val big = e.flag
                    floats.add(Ft(monsterX() + (rnd.nextFloat() - 0.5f) * 40 * dp, groundY - huntScale() * 17, fmt(e.v) + (if (big) "!" else ""),
                        if (big) 0xFFFFD84A.toInt() else 0xFFFFFFFF.toInt(), 0.9f, if (big) 26f else 19f))
                    burstAt(monsterX(), groundY - huntScale() * 8, if (big) 10 else 5, 0xFFFFF0B0.toInt(), 320 * dp) }
                E_M_ATK -> { monAtkT = 0f }
                E_M_HIT -> { if (e.flag) floats.add(Ft(playerX(), groundY - huntScale() * 21, "Chặn!", 0xFF8DFFD8.toInt(), 0.9f, 18f))
                    else { pFlash = 1f; shake = max(shake, 0.35f)
                        floats.add(Ft(playerX(), groundY - huntScale() * 21, "-" + fmt(e.v), 0xFFFF6B6B.toInt(), 0.9f, 18f)) } }
                E_BURN -> { floats.add(Ft(monsterX() + (rnd.nextFloat() - 0.5f) * 30 * dp, groundY - huntScale() * 15, fmt(e.v), 0xFFFF9A4A.toInt(), 0.9f, 15f))
                    burstAt(monsterX(), groundY - huntScale() * 8, 5, 0xFFFF8A3C.toInt(), 200 * dp) }
                E_SKILL -> { val i = e.v.toInt(); val hs = huntScale()
                    floats.add(Ft(playerX(), groundY - hs * 25, Game.SK_NAME[i], skCol[i], 1.3f, 18f))
                    when (i) {
                        0 -> { slashT = 0f; burstAt(monsterX(), groundY - hs * 8, 18, skCol[0], 400 * dp) }
                        1 -> { for (k in 0..16) { val f = k / 16f
                                addPt(playerX() + (monsterX() - playerX()) * f, groundY - hs * 10 - sin(f * 3.14f) * 30 * dp,
                                    (rnd.nextFloat() - 0.5f) * 40 * dp, (rnd.nextFloat() - 0.5f) * 40 * dp, 0.5f + f * 0.3f, 0xFFFF8A3C.toInt(), 5 * dp) }
                            burstAt(monsterX(), groundY - hs * 8, 24, 0xFFFF6A2A.toInt(), 420 * dp) }
                        2 -> { lastSkBolt = time; skSeed = rnd.nextInt(1000); flash = 0.5f; shake = 0.5f
                            burstAt(monsterX(), groundY - hs * 8, 20, 0xFFFFF6B0.toInt(), 450 * dp) }
                        3 -> { burstAt(playerX(), groundY - hs * 10, 24, 0xFF8DFFB0.toInt(), 300 * dp) }
                        4 -> { burstAt(monsterX(), groundY - hs * 8, 22, 0xFFFF5C7A.toInt(), 400 * dp)
                            burstAt(playerX(), groundY - hs * 10, 14, 0xFF8DFFB0.toInt(), 220 * dp) }
                        else -> { for (k in 0 until 14) addPt(monsterX() + (rnd.nextFloat() - 0.5f) * 140 * dp, groundY - 260 * dp - rnd.nextFloat() * 120 * dp,
                                0f, 900 * dp, 0.45f, 0xFFCFEFFF.toInt(), 4 * dp)
                            flash = 0.3f; shake = 0.5f; burstAt(monsterX(), groundY - hs * 8, 30, 0xFFCFEFFF.toInt(), 500 * dp) }
                    } }
                E_DROP -> { val rc = rarCol[g.dropRar]
                    val txt = if (g.dropEquipped) "Trang bị mới: " + g.dropName else g.dropName + "  +" + fmt(g.dropSold)
                    floats.add(Ft(W / 2, groundY - huntScale() * 24 - 50 * dp, txt, rc, 2.2f, 16f))
                    burstAt(monsterX(), groundY - huntScale() * 8, 14 + 6 * g.dropRar, rc, 380 * dp)
                    if (g.dropRar >= 3) { flash = 0.25f; performHapticFeedback(HapticFeedbackConstants.LONG_PRESS) } }
                E_REALM -> { val r = e.v.toInt(); val sb = StringBuilder("Hào quang: " + Game.AURA_NAME[r])
                    for (i in 0 until 6) if (Game.SK_REALM[i] == r) sb.append("  ·  Thần thông: " + Game.SK_NAME[i])
                    bannerSub = sb.toString(); bannerT = 4f; buildSky() }
                E_M_DIE -> { burstAt(monsterX(), groundY - huntScale() * 8, 26, 0xFFC8F4FF.toInt(), 420 * dp)
                    floats.add(Ft(monsterX(), groundY - huntScale() * 20, "+" + fmt(e.v) + " linh thạch", 0xFFFFD84A.toInt(), 1.4f, 18f)) }
                E_P_DIE -> { shake = 0.6f; showBanner("Trọng thương, đang hồi phục...", 0xFFFF8A8A.toInt()) }
                E_MINOR -> { burst = 0f; flash = 0.35f; ripple = 0f
                    showBanner("Đột phá! " + g.stageName(), realmColor[g.realm()])
                    burstAt(W / 2, groundY - sitScale() * 8, 60, realmColor[g.realm()], 520 * dp)
                    performHapticFeedback(HapticFeedbackConstants.LONG_PRESS) }
                E_TRIB_START -> { tab = 0; showBanner("Thiên kiếp giáng xuống!", 0xFFFFE066.toInt()) }
                E_BOLT -> { lastBolt = time; boltSeed = rnd.nextInt(1000); flash = 1f; shake = 0.9f
                    burstAt(W / 2, groundY - sitScale() * 8, 22, 0xFFFFF6B0.toInt(), 480 * dp)
                    performHapticFeedback(HapticFeedbackConstants.LONG_PRESS) }
                E_TRIB_WIN -> { burst = 0f; flash = 0.9f
                    showBanner("Độ kiếp thành công! " + g.stageName(), 0xFFFFD84A.toInt())
                    burstAt(W / 2, groundY - sitScale() * 8, 110, 0xFFFFE9A0.toInt(), 700 * dp) }
                E_TRIB_FAIL -> { shake = 1f; showBanner("Độ kiếp thất bại, mất 40% linh khí", 0xFFFF8A8A.toInt()) }
                E_BUY -> { burstAt(W / 2, H * 0.2f, 10, 0xFFFFD84A.toInt(), 260 * dp) }
                E_SPAWN -> { }
            }
        }

        // hạt môi trường
        petalT -= dt; if (petalT <= 0f) { petalT = 0.28f
            addPt(rnd.nextFloat() * W * 1.2f, -10f, -40 * dp, 60 * dp + rnd.nextFloat() * 40 * dp, 9f, 0xFFFFB7D0.toInt(), 3.2f * dp) }
        if (tab != 1) { moteT -= dt; if (moteT <= 0f) { moteT = 0.12f
            addPt(W / 2 + (rnd.nextFloat() - 0.5f) * W * 0.8f, groundY - rnd.nextFloat() * 60 * dp, 0f, -(30 + rnd.nextFloat() * 50) * dp, 2.6f, 0xFFB5F2FF.toInt(), 2.5f * dp) } }

        // hạt hào quang
        if (tab == 0 || tab == 1) { auraT -= dt; if (auraT <= 0f) { auraT = 0.08f
            val ax = if (tab == 1) playerX() else W / 2; val ss = if (tab == 1) huntScale() else sitScale()
            val ac = auraCol[g.aura]
            if (g.aura == 4) addPt(ax + (rnd.nextFloat() - 0.5f) * ss * 14, groundY - ss * 20, (rnd.nextFloat() - 0.5f) * 20 * dp, (30 + rnd.nextFloat() * 40) * dp, 1.4f, ac, 2.5f * dp)
            else addPt(ax + (rnd.nextFloat() - 0.5f) * ss * 12, groundY - rnd.nextFloat() * ss * 8, (rnd.nextFloat() - 0.5f) * 20 * dp, -(40 + rnd.nextFloat() * 60) * dp, 1.1f, ac, 2.5f * dp) } }

        val it = parts.iterator()
        while (it.hasNext()) { val q = it.next(); q.life -= dt; if (q.life <= 0f || q.y > H + 30) { it.remove(); continue }
            q.x += q.vx * dt; q.y += q.vy * dt; q.vy += q.grav * dt }
        val fi = floats.iterator()
        while (fi.hasNext()) { val f = fi.next(); f.life -= dt; f.y -= 46 * dp * dt; if (f.life <= 0f) fi.remove() }
    }

    // ---------------- vẽ
    private fun frame(c: Canvas) {
        // nền
        p.shader = skyShader; p.style = Paint.Style.FILL; c.drawRect(0f, 0f, W, H, p); p.shader = null
        for (i in stars.indices step 3) {
            val tw = 0.5f + 0.5f * sin(time * 1.6f + stars[i + 2])
            p.color = Color.WHITE; p.alpha = (60 + 160 * tw).toInt()
            c.drawRect(stars[i] * W, stars[i + 1] * H, stars[i] * W + 2.2f * dp, stars[i + 1] * H + 2.2f * dp, p)
        }
        p.alpha = 255
        // trăng
        glow(c, W * 0.8f, H * 0.12f, 90 * dp, 0xFFFFF2C8.toInt(), 0.45f)
        p.color = 0xFFFFF6DC.toInt(); c.drawCircle(W * 0.8f, H * 0.12f, 26 * dp, p)
        p.color = 0xFFE8D9B0.toInt(); c.drawCircle(W * 0.8f - 7 * dp, H * 0.12f - 5 * dp, 5 * dp, p)
        // mây trôi
        for (i in 0 until 4) {
            val sp = 6f + i * 3.5f; val x = ((time * sp * dp + i * W * 0.37f) % (W * 1.5f)) - W * 0.25f
            val y = H * (0.2f + 0.07f * i)
            p.color = 0xFF6A4F8C.toInt(); p.alpha = 70
            c.drawOval(x, y, x + 150 * dp, y + 22 * dp, p); c.drawOval(x + 40 * dp, y - 12 * dp, x + 120 * dp, y + 14 * dp, p)
            p.alpha = 255
        }
        // núi
        for (i in 0 until peaks.size) { p.color = peakColors[i]; c.drawPath(peaks[i], p) }

        c.save()
        if (shake > 0f) c.translate((rnd.nextFloat() - 0.5f) * 22 * dp * shake, (rnd.nextFloat() - 0.5f) * 22 * dp * shake)
        drawGround(c)
        when (tab) { 0 -> drawCultivate(c); 1 -> drawHunt(c); 2 -> drawHome(c); else -> drawBag(c) }
        // hạt + chữ bay
        for (q in parts) { p.color = q.color; p.alpha = (255 * (q.life / q.max)).toInt().coerceIn(0, 255)
            c.drawRect(q.x, q.y, q.x + q.size, q.y + q.size, p) }
        p.alpha = 255
        for (f in floats) text(c, f.s, f.x, f.y, f.size, f.color, bold = true, alpha = (255 * min(1f, f.life * 2.2f)).toInt())
        c.restore()

        if (g.tribT >= 0) drawTribulation(c)
        drawHud(c)
        if (tab != 2) drawActionButton(c)
        drawTabs(c)
        if (bannerT > 0f) {
            val a = min(1f, bannerT * 1.5f); val pop = 1f + 0.18f * max(0f, bannerT - 2.3f) * 3f
            c.save(); c.scale(pop, pop, W / 2, H * 0.3f)
            text(c, banner, W / 2 + 2 * dp, H * 0.3f + 2 * dp, 22f, Color.BLACK, bold = true, serif = true, alpha = (a * 150).toInt())
            text(c, banner, W / 2, H * 0.3f, 22f, bannerColor, bold = true, serif = true, alpha = (a * 255).toInt()); c.restore()
            if (bannerSub.isNotEmpty()) text(c, bannerSub, W / 2, H * 0.3f + 30 * dp, 14f, Color.WHITE, bold = true, alpha = (a * 255).toInt(), maxW = W - 30 * dp)
        }
        if (flash > 0f) { p.color = Color.WHITE; p.alpha = (flash * 200).toInt().coerceIn(0, 255); c.drawRect(0f, 0f, W, H, p); p.alpha = 255 }
    }

    private fun drawGround(c: Canvas) {
        val gy = groundY
        p.shader = LinearGradient(0f, gy, 0f, H, 0xFF2B2440.toInt(), 0xFF100D1E.toInt(), Shader.TileMode.CLAMP)
        c.drawRect(0f, gy, W, H, p); p.shader = null
        // mép cỏ kiểu pixel
        val bw = 14 * dp; var x = 0f; var i = 0
        while (x < W) {
            val hgt = (4 + ((i * 7 + (i / 3) * 5) % 4)) * dp
            p.color = if (i % 2 == 0) 0xFF4E9A5A.toInt() else 0xFF3B7C49.toInt(); c.drawRect(x, gy - hgt, x + bw, gy + 6 * dp, p)
            x += bw; i++
        }
        p.color = 0xFF5C4A3A.toInt(); c.drawRect(0f, gy + 6 * dp, W, gy + 22 * dp, p)
        p.color = 0xFF2B2440.toInt(); p.alpha = 90
        var k = 0; x = 0f
        while (x < W) { c.drawRect(x + (k % 3) * 9 * dp, gy + 26 * dp + (k % 4) * 18 * dp, x + (k % 3) * 9 * dp + 18 * dp, gy + 32 * dp + (k % 4) * 18 * dp, p); x += 52 * dp; k++ }
        p.alpha = 255
    }

    private fun drawCultivate(c: Canvas) {
        val cx = charPos(); val gy = groundY; val s = sitScale()
        val col = realmColor[g.realm()]
        val breath = 1f + 0.018f * sin(time * 2.1f)
        val bounce = tapPulse * 0.05f
        // đài đá
        p.color = 0xFF3A3350.toInt(); c.drawRoundRect(cx - 120 * dp, gy - 14 * dp, cx + 120 * dp, gy + 10 * dp, 12 * dp, 12 * dp, p)
        p.color = 0xFF4B4466.toInt(); c.drawRoundRect(cx - 120 * dp, gy - 14 * dp, cx + 120 * dp, gy - 5 * dp, 12 * dp, 12 * dp, p)
        val cy = gy - 10 * dp - s * 8
        // hào quang
        val pulse = 0.55f + 0.25f * sin(time * 2f) + tapPulse * 0.4f + (1f - burst) * 0.6f
        glow(c, cx, cy, s * 17 * (0.9f + 0.1f * sin(time * 2f)) + tapPulse * 30 * dp, col, min(1f, pulse) * 0.6f)
        p.style = Paint.Style.STROKE; p.strokeWidth = 2 * dp
        for (i in 0 until 3) {
            val t = ((time * 0.35f + i / 3f) % 1f); p.color = col; p.alpha = ((1f - t) * 150).toInt()
            c.drawCircle(cx, cy, s * 9 + t * s * 14, p)
        }
        p.alpha = 255
        // vòng pháp trận dưới đất (ellipse xoay)
        p.strokeWidth = 1.5f * dp; p.color = col; p.alpha = 120
        c.drawOval(cx - s * 13, gy - 22 * dp, cx + s * 13, gy + 2 * dp, p)
        for (i in 0 until 8) { val a = time * 0.8f + i * 0.785f
            p.alpha = 190; p.style = Paint.Style.FILL
            c.drawRect(cx + cos(a) * s * 13 - 2 * dp, gy - 10 * dp + sin(a) * 12 * dp - 2 * dp, cx + cos(a) * s * 13 + 2 * dp, gy - 10 * dp + sin(a) * 12 * dp + 2 * dp, p) }
        p.alpha = 255; p.style = Paint.Style.FILL
        // linh khí xoáy vào người
        val n = 9 + g.realm()
        for (i in 0 until n) {
            val t = (time * 0.45f + i.toFloat() / n) % 1f
            val r = (1f - t) * s * 15 + 4 * dp
            val a = i * 6.283f / n + time * 1.6f + t * 3.5f
            val ox = cx + cos(a) * r; val oy = cy + sin(a) * r * 0.62f
            val al = sin(PI.toFloat() * t)
            glow(c, ox, oy, 9 * dp, col, al * 0.8f)
            p.color = Color.WHITE; p.alpha = (al * 255).toInt(); c.drawRect(ox - 2 * dp, oy - 2 * dp, ox + 2 * dp, oy + 2 * dp, p)
        }
        p.alpha = 255
        // sóng khi chạm
        if (ripple < 1f) { p.style = Paint.Style.STROKE; p.strokeWidth = 3 * dp; p.color = Color.WHITE; p.alpha = ((1f - ripple) * 200).toInt()
            c.drawCircle(cx, cy, s * 6 + ripple * s * 16, p); p.style = Paint.Style.FILL; p.alpha = 255 }
        // tu sĩ
        val frame = if (((time * 1.4f).toInt() % 2 == 0) || tapPulse > 0.5f) "SIT_A" else "SIT_B"
        drawAura(c, cx, cy, s * 11)
        fxBack(c, cx, cy, s)
        drawSprite(c, playerSprite(frame), cx, gy - 10 * dp, s, sx = 1f - bounce, sy = breath + bounce)
        fxFront(c, cx, gy - 10 * dp - 16 * s, cy, s)
        drawGem(c, cx, cy, s)
        if (g.taps < 5) text(c, "Chạm vào tu sĩ để hấp thụ linh khí", W / 2, gy + 70 * dp, 14f, Color.WHITE, alpha = (140 + 90 * sin(time * 3f)).toInt())
    }

    // ---------------- hiệu ứng theo cảnh giới
    private fun fxBack(c: Canvas, cx: Float, midY: Float, s: Float) {
        val r = g.realm()
        if (r >= 6) glow(c, cx, midY, 15 * s, 0xFF4FA8FF.toInt(), 0.22f + 0.06f * sin(time * 3f))
        if (r >= 7) {
            val flap = sin(time * 2.2f) * 1.5f * s
            for (side in intArrayOf(-1, 1)) {
                val sd = side.toFloat()
                path.reset()
                path.moveTo(cx + sd * 3 * s, midY - 3 * s)
                path.lineTo(cx + sd * 17 * s, midY - 13 * s - flap)
                path.lineTo(cx + sd * 15 * s, midY - 3 * s)
                path.lineTo(cx + sd * 12 * s, midY + 2 * s)
                path.lineTo(cx + sd * 3 * s, midY + 3 * s)
                path.close()
                p.style = Paint.Style.FILL; p.color = 0xFFFFFFFF.toInt(); p.alpha = 140; c.drawPath(path, p)
                p.style = Paint.Style.STROKE; p.strokeWidth = 1.5f * dp; p.color = 0xFFFFD84A.toInt(); p.alpha = 200; c.drawPath(path, p)
                p.style = Paint.Style.FILL; p.alpha = 255
            }
        }
    }

    private fun fxFront(c: Canvas, cx: Float, topY: Float, midY: Float, s: Float) {
        val r = g.realm()
        p.style = Paint.Style.FILL
        if (r >= 2) {
            val oy = topY - 7 * s + sin(time * 2.4f) * s
            glow(c, cx, oy, 6 * s, 0xFFFFD84A.toInt(), 0.8f)
            p.color = 0xFFFFF0B0.toInt(); c.drawRect(cx - 1.5f * s, oy - 1.5f * s, cx + 1.5f * s, oy + 1.5f * s, p)
        }
        if (r >= 3) {
            val bx = cx + 12 * s + sin(time * 2f) * s; val by = midY - 7 * s + cos(time * 2.4f) * 1.5f * s
            glow(c, bx, by, 5 * s, 0xFFFFA45E.toInt(), 0.6f)
            p.color = 0xFFFFE0C0.toInt(); c.drawRect(bx - 1.5f * s, by - 1.5f * s, bx + 1.5f * s, by + 1.5f * s, p)
            p.color = 0xFFFF7A4A.toInt(); c.drawRect(bx - 1.5f * s, by - 2f * s, bx + 1.5f * s, by - 1.2f * s, p)
        }
        if (r >= 4) {
            p.style = Paint.Style.STROKE; p.strokeWidth = 1.6f * dp; p.color = 0xFFFFE9A0.toInt(); p.alpha = 210
            c.drawOval(cx - 6 * s, topY - 3.5f * s, cx + 6 * s, topY - 0.5f * s, p)
            p.style = Paint.Style.FILL; p.alpha = 255
        }
        if (r >= 5) {
            for (k in 0..2) {
                val a = time * 1.6f + k * 2.094f
                val sx = cx + cos(a) * 13 * s; val sy = midY + sin(a) * 3.5f * s - 2 * s
                c.save(); c.translate(sx, sy); c.rotate(sin(a) * 10f)
                p.color = 0xFFCFEFFF.toInt(); c.drawRect(-0.7f * s, -4 * s, 0.7f * s, 2 * s, p)
                p.color = 0xFFFFD84A.toInt(); c.drawRect(-1.5f * s, 2 * s, 1.5f * s, 3 * s, p)
                c.restore()
            }
        }
        if (r >= 8) {
            p.color = 0xFFFFD84A.toInt()
            c.drawRect(cx - 3 * s, topY - 1.2f * s, cx + 3 * s, topY + 0.3f * s, p)
            c.drawRect(cx - 3 * s, topY - 3 * s, cx - 2 * s, topY - 1.2f * s, p)
            c.drawRect(cx - 0.6f * s, topY - 4 * s, cx + 0.6f * s, topY - 1.2f * s, p)
            c.drawRect(cx + 2 * s, topY - 3 * s, cx + 3 * s, topY - 1.2f * s, p)
            val sd = (time * 9f).toInt()
            if (sd % 3 != 0) {
                val rr = Random(sd)
                var x = cx + (rr.nextFloat() - 0.5f) * 22 * s; var y = midY - 14 * s
                path.reset(); path.moveTo(x, y)
                for (i in 0..3) { x += (rr.nextFloat() - 0.5f) * 6 * s; y += 5 * s; path.lineTo(x, y) }
                p.style = Paint.Style.STROKE; p.strokeWidth = 1.5f * dp; p.color = 0xFFE0D0FF.toInt(); p.alpha = 210
                c.drawPath(path, p); p.style = Paint.Style.FILL; p.alpha = 255
            }
        }
    }

    /** Pháp bảo bay quanh người, màu theo độ hiếm. */
    private fun drawGem(c: Canvas, cx: Float, midY: Float, s: Float) {
        val rar = g.eqRar[2]; if (rar < 0) return
        val a = time * 2.2f
        val gx = cx + cos(a) * 9 * s; val gy = midY + sin(a) * 3 * s - 3 * s
        glow(c, gx, gy, 4 * s, rarCol[rar], 0.7f)
        p.style = Paint.Style.FILL; p.color = Color.WHITE
        c.drawRect(gx - 1 * s, gy - 1 * s, gx + 1 * s, gy + 1 * s, p)
    }

    private fun drawAura(c: Canvas, cx: Float, cy: Float, rad: Float) {
        val col = auraCol[g.aura]
        val pu = 0.5f + 0.5f * sin(time * 2.6f)
        glow(c, cx, cy, rad, col, 0.18f)
        p.style = Paint.Style.STROKE; p.strokeWidth = 2 * dp; p.color = col; p.alpha = (90 + 80 * pu).toInt()
        c.drawOval(cx - rad, cy - rad * 0.9f, cx + rad, cy + rad * 0.9f, p)
        p.style = Paint.Style.FILL
        val n = 5 + g.aura / 2
        for (i in 0 until n) {
            val a = time * (0.9f + g.aura * 0.08f) + i * 6.283f / n
            val x = cx + cos(a) * rad; val y = cy + sin(a) * rad * 0.9f
            p.color = col; p.alpha = 200; c.drawRect(x - 2 * dp, y - 2 * dp, x + 2 * dp, y + 2 * dp, p)
        }
        p.alpha = 255
    }

    // ---------------- săn yêu
    private fun skillSlots(): IntArray { val l = ArrayList<Int>(); for (i in 0 until 6) if (g.skUnlocked(i)) l.add(i); return l.toIntArray() }
    private fun skBtn(k: Int, n: Int): RectF {
        val sz = 44 * dp; val gap = 6 * dp; val total = (n + 1) * sz + n * gap
        val l = W / 2 - total / 2 + k * (sz + gap); val t = tabTop - sz - 16 * dp
        return RectF(l, t, l + sz, t + sz)
    }

    private fun drawHunt(c: Canvas) {
        val gy = groundY; val s = huntScale()
        text(c, "Vùng: " + Game.ZONES[g.realm()], W / 2, topPad + 100 * dp, 12f, realmColor[g.realm()], alpha = 200)
        // tu sĩ
        var px = playerX(); val dead = g.pDead > 0
        if (atkT < 1f) px += sin(PI.toFloat() * min(1f, atkT * 1.15f)) * W * 0.2f
        val bob = if (dead) 0f else sin(time * 4f) * 1.5f * dp
        val pf = if (((time * 2.2f).toInt() % 2) == 0) "STAND_A" else "STAND_B"
        p.color = Color.BLACK; p.alpha = 70; c.drawOval(px - s * 7, gy - 4 * dp, px + s * 7, gy + 6 * dp, p); p.alpha = 255
        if (dead) { c.save(); c.rotate(-82f, px, gy); drawSprite(c, playerSprite("STAND_A"), px, gy, s, tint = 0x88000000.toInt()); c.restore() }
        else {
            val midY = gy + bob - 10 * s; val topY = gy + bob - 20 * s
            drawAura(c, px, midY, 9 * s)
            fxBack(c, px, midY, s)
            drawSprite(c, playerSprite(pf), px, gy + bob, s, tint = if (pFlash > 0.1f) 0xCCFF3B3B.toInt() else 0)
            fxFront(c, px, topY, midY, s)
            drawGem(c, px, midY, s)
            if (g.shield > 0.0) {
                p.style = Paint.Style.STROKE; p.strokeWidth = 3 * dp; p.color = 0xFF8DFFB0.toInt(); p.alpha = (110 + 60 * sin(time * 8f)).toInt()
                c.drawCircle(px, midY, s * 12, p); p.style = Paint.Style.FILL; p.alpha = 255
                glow(c, px, midY, s * 12, 0xFF8DFFB0.toInt(), 0.2f)
            }
            // kiếm: màu và độ dài theo trang bị
            val wr = if (g.eqRar[0] < 0) 0 else g.eqRar[0]
            val lm = 1f + 0.05f * g.eqTier[0]
            val sw = atkT
            val ang = if (sw < 0.3f) -70f - 40f * (sw / 0.3f) else -110f + 170f * min(1f, (sw - 0.3f) / 0.3f)
            val hx = px + 5 * s; val hy = gy + bob - 9 * s
            c.save(); c.translate(hx, hy); c.rotate(if (sw >= 1f) -62f else ang)
            if (g.eqRar[0] >= 2) glow(c, 0f, -7 * s * lm, 7 * s, rarCol[wr], 0.5f)
            p.style = Paint.Style.FILL
            p.color = bladeL[wr]; c.drawRect(-1.2f * s, -13 * s * lm, 1.2f * s, 0f, p)
            p.color = bladeD[wr]; c.drawRect(0f, -13 * s * lm, 1.2f * s, 0f, p)
            p.color = 0xFFFFD84A.toInt(); c.drawRect(-3 * s, 0f, 3 * s, 1.5f * s, p)
            p.color = 0xFF5A4030.toInt(); c.drawRect(-1 * s, 1.5f * s, 1 * s, 4 * s, p)
            c.restore()
        }
        // yêu thú
        val boss = g.mBoss; val elite = g.mElite; val ms = s * (if (boss) 1.5f else if (elite) 1.2f else 1f)
        var mx = monsterX()
        if (monAtkT < 1f) mx -= sin(PI.toFloat() * monAtkT) * W * 0.17f
        if (g.mAlive || mDeath < 1f) {
            val kind = Game.KINDS[g.mKind]
            val key = kind + g.mVar
            val fr = if (((time * 2.6f).toInt() % 2) == 0) kind + "_A" else kind + "_B"
            val mb = sin(time * 3.2f + 1f) * 2f * dp
            val fly = when (g.mKind) {
                2 -> 10 * dp + sin(time * 2.4f) * 6 * dp
                3 -> 22 * dp + sin(time * 5f) * 8 * dp
                7 -> 12 * dp + sin(time * 2f) * 5 * dp
                8 -> 6 * dp + sin(time * 2f) * 4 * dp
                else -> 0f
            }
            val alpha = ((1f - mDeath) * 255).toInt()
            p.color = Color.BLACK; p.alpha = (70 * (1f - mDeath)).toInt(); c.drawOval(mx - ms * 7, gy - 4 * dp, mx + ms * 7, gy + 6 * dp, p); p.alpha = 255
            if (boss) glow(c, mx, gy - ms * 6 - fly, ms * 14, 0xFFB04CFF.toInt(), 0.5f * (1f - mDeath))
            else if (elite) glow(c, mx, gy - ms * 6 - fly, ms * 12, 0xFFFFA45E.toInt(), 0.45f * (1f - mDeath))
            val bm = sprite(fr, key)
            drawSprite(c, bm, mx, gy + mb - fly, ms, flip = false, tint = if (mFlash > 0.2f) 0xDDFFFFFF.toInt() else 0, alpha = alpha,
                sx = 1f + mDeath * 0.3f, sy = 1f - mDeath * 0.5f)
            if (g.mStun > 0.0 && g.mAlive) {
                for (i in 0..2) { val a = time * 6f + i * 2.094f
                    p.color = 0xFFFFE066.toInt(); c.drawRect(mx + cos(a) * ms * 4 - 2 * dp, gy - ms * 15 - fly + sin(a) * 3 * dp - 2 * dp, mx + cos(a) * ms * 4 + 2 * dp, gy - ms * 15 - fly + sin(a) * 3 * dp + 2 * dp, p) }
            }
            // thanh máu
            if (g.mAlive) {
                val bw = 120 * dp; val by = gy - ms * 15 - 14 * dp - fly
                p.color = 0xFF000000.toInt(); p.alpha = 150; c.drawRoundRect(mx - bw / 2, by, mx + bw / 2, by + 9 * dp, 5 * dp, 5 * dp, p); p.alpha = 255
                p.color = 0xFFE0483E.toInt(); c.drawRoundRect(mx - bw / 2, by, mx - bw / 2 + bw * (max(0.0, g.mHp) / g.mMax).toFloat(), by + 9 * dp, 5 * dp, 5 * dp, p)
                text(c, g.mName, mx, by - 6 * dp, 13f, if (boss) 0xFFE0B0FF.toInt() else if (elite) 0xFFFFC890.toInt() else Color.WHITE, bold = true, maxW = W * 0.5f)
            }
        }
        // thanh máu tu sĩ
        run {
            val bw = 120 * dp; val by = gy - s * 21 - 14 * dp
            p.color = 0xFF000000.toInt(); p.alpha = 150; c.drawRoundRect(px - bw / 2, by, px + bw / 2, by + 9 * dp, 5 * dp, 5 * dp, p); p.alpha = 255
            p.color = 0xFF6FD36F.toInt(); c.drawRoundRect(px - bw / 2, by, px - bw / 2 + bw * (max(0.0, g.pHp) / g.hpMax()).toFloat(), by + 9 * dp, 5 * dp, 5 * dp, p)
            if (g.shield > 0.0) { p.color = 0xFF8DD8FF.toInt(); p.alpha = 220
                c.drawRoundRect(px - bw / 2, by, px - bw / 2 + bw * min(1.0, g.shield / g.hpMax()).toFloat(), by + 4 * dp, 3 * dp, 3 * dp, p); p.alpha = 255 }
            text(c, "Tu sĩ", px, by - 6 * dp, 13f, Color.WHITE, bold = true)
        }
        // vệt chém
        if (slashT < 1f) {
            p.style = Paint.Style.STROKE; p.strokeCap = Paint.Cap.ROUND
            val a = 1f - slashT; val sx = monsterX(); val sy = gy - ms * 8
            p.color = 0xFFFFFFFF.toInt(); p.alpha = (a * 255).toInt(); p.strokeWidth = 7 * dp * a + 2 * dp
            c.drawArc(sx - 70 * dp, sy - 70 * dp, sx + 70 * dp, sy + 70 * dp, 200f + slashT * 40f, 80f, false, p)
            p.color = 0xFF7FD8FF.toInt(); p.alpha = (a * 200).toInt(); p.strokeWidth = 3 * dp
            c.drawArc(sx - 78 * dp, sy - 78 * dp, sx + 78 * dp, sy + 78 * dp, 205f + slashT * 40f, 70f, false, p)
            p.style = Paint.Style.FILL; p.alpha = 255
        }
        val sb = time - lastSkBolt
        if (lastSkBolt > 0f && sb < 0.35f && sb >= 0f) drawBoltPath(c, monsterX(), gy - ms * 8, skSeed, 1f - sb / 0.35f)
        if (g.mAlive.not() && g.pDead <= 0 && mDeath >= 1f) text(c, "Đang tìm yêu thú...", W / 2, gy + 70 * dp, 14f, Color.WHITE, alpha = 150)
        else if (g.kills == 0) text(c, "Chạm để tung thêm một nhát kiếm", W / 2, gy + 70 * dp, 14f, Color.WHITE, alpha = (140 + 90 * sin(time * 3f)).toInt())
        drawSkillButtons(c)
    }

    private fun drawSkillButtons(c: Canvas) {
        val sl = skillSlots(); val n = sl.size
        for (k in 0 until n) {
            val i = sl[k]; val r = skBtn(k, n); val cd = (g.skCd[i] / Game.SK_CD[i]).toFloat()
            val cx = r.centerX(); val cy = r.centerY(); val rad = r.width() / 2
            p.style = Paint.Style.FILL; p.color = 0xFF1C1736.toInt(); p.alpha = 235; c.drawCircle(cx, cy, rad, p)
            if (cd <= 0f) { p.color = skCol[i]; p.alpha = 60; c.drawCircle(cx, cy, rad, p) }
            p.alpha = 255
            if (cd > 0f) { p.color = Color.BLACK; p.alpha = 170; c.drawArc(r, -90f, 360f * cd, true, p); p.alpha = 255 }
            p.style = Paint.Style.STROKE; p.strokeWidth = 2.5f * dp; p.color = skCol[i]; p.alpha = if (cd > 0f) 120 else 255
            c.drawCircle(cx, cy, rad - 1.5f * dp, p); p.style = Paint.Style.FILL; p.alpha = 255
            text(c, Game.SK_SHORT[i], cx, cy + 5 * dp, 14f, if (cd > 0f) 0xFF9C94C8.toInt() else Color.WHITE, bold = true)
        }
        if (n > 0) {
            val r = skBtn(n, n); val on = g.autoSk
            p.style = Paint.Style.FILL; p.color = if (on) 0xFFFFD84A.toInt() else 0xFF1C1736.toInt(); p.alpha = 235
            c.drawCircle(r.centerX(), r.centerY(), r.width() / 2, p); p.alpha = 255
            p.style = Paint.Style.STROKE; p.strokeWidth = 2 * dp; p.color = 0xFFFFD84A.toInt(); c.drawCircle(r.centerX(), r.centerY(), r.width() / 2 - 1.5f * dp, p); p.style = Paint.Style.FILL
            text(c, "AUTO", r.centerX(), r.centerY() + 4 * dp, 11f, if (on) 0xFF1B1B2A.toInt() else 0xFFFFD84A.toInt(), bold = true)
        }
    }

    // ---------------- động phủ + hành trang
    private fun drawPreview(c: Canvas) {
        val s = max(3, (W * 0.22f / 16).toInt()).toFloat()
        val gy = H * 0.30f; val cx = W / 2
        val col = realmColor[g.realm()]
        val midY = gy - s * 8
        glow(c, cx, midY, s * 14, col, 0.45f)
        drawAura(c, cx, midY, s * 11)
        fxBack(c, cx, midY, s)
        drawSprite(c, playerSprite(if (((time * 1.4f).toInt() % 2) == 0) "SIT_A" else "SIT_B"), cx, gy, s, sy = 1f + 0.018f * sin(time * 2.1f))
        fxFront(c, cx, gy - 16 * s, midY, s)
        drawGem(c, cx, midY, s)
        text(c, g.stageName(), cx, gy + 26 * dp, 15f, col, bold = true, serif = true)
    }

    private fun drawHome(c: Canvas) {
        drawPreview(c)
        val names = arrayOf("Linh Mạch", "Công Pháp", "Phi Kiếm", "Đan Dược")
        val desc = arrayOf("Linh khí tự sinh mỗi giây", "Mỗi lần chạm hấp thụ nhiều hơn", "Sát thương mỗi nhát chém", "Sinh lực tối đa")
        val icon = intArrayOf(0xFF7FE8FF.toInt(), 0xFFC58CFF.toInt(), 0xFFE9F6FF.toInt(), 0xFF6FD36F.toInt())
        for (i in 0 until 4) {
            val r = rowRect(i); val can = g.stones >= g.cost(i)
            p.style = Paint.Style.FILL; p.color = 0xFF1C1736.toInt(); p.alpha = 235; c.drawRoundRect(r, 18 * dp, 18 * dp, p); p.alpha = 255
            p.style = Paint.Style.STROKE; p.strokeWidth = 1.5f * dp; p.color = if (can) 0xFFFFD84A.toInt() else 0xFF3A3360.toInt(); p.alpha = if (can) 200 else 255
            c.drawRoundRect(r, 18 * dp, 18 * dp, p); p.style = Paint.Style.FILL; p.alpha = 255
            glow(c, r.left + 38 * dp, r.centerY(), 26 * dp, icon[i], 0.6f)
            p.color = icon[i]; c.drawRect(r.left + 30 * dp, r.centerY() - 8 * dp, r.left + 46 * dp, r.centerY() + 8 * dp, p)
            text(c, names[i] + "  Lv " + g.level(i), r.left + 72 * dp, r.top + 30 * dp, 16f, Color.WHITE, Paint.Align.LEFT, bold = true)
            text(c, desc[i], r.left + 72 * dp, r.top + 50 * dp, 12f, 0xFF9C94C8.toInt(), Paint.Align.LEFT)
            text(c, "hiện " + fmt(g.effect(i)), r.left + 72 * dp, r.top + 67 * dp, 12f, icon[i], Paint.Align.LEFT)
            val bx = r.right - 100 * dp
            p.color = if (can) 0xFFFFD84A.toInt() else 0xFF3A3360.toInt()
            c.drawRoundRect(bx, r.centerY() - 20 * dp, r.right - 14 * dp, r.centerY() + 20 * dp, 14 * dp, 14 * dp, p)
            text(c, fmt(g.cost(i)), bx + 43 * dp, r.centerY() + 6 * dp, 15f, if (can) 0xFF1B1B2A.toInt() else 0xFF8A82B8.toInt(), bold = true)
        }
        text(c, "Linh thạch kiếm được khi săn yêu thú", W / 2, rowRect(3).bottom + 26 * dp, 13f, 0xFF9C94C8.toInt())
    }

    // ---- hành trang: trang bị / kỹ năng / hào quang
    private fun bagTop() = H * 0.345f
    private fun pillRect(i: Int): RectF { val w = (W - 36 * dp) / 3; val l = 18 * dp + i * w; return RectF(l + 3 * dp, bagTop(), l + w - 3 * dp, bagTop() + 34 * dp) }
    private fun listTop() = bagTop() + 44 * dp
    private fun listAvail() = tabTop - 8 * dp - listTop()
    private fun eqRect(i: Int): RectF { val t = listTop() + i * 96 * dp; return RectF(18 * dp, t, W - 18 * dp, t + 88 * dp) }
    private fun skRect(i: Int): RectF { val rh = min(66 * dp, listAvail() / 6); val t = listTop() + i * rh; return RectF(18 * dp, t, W - 18 * dp, t + rh - 6 * dp) }
    private fun auraRect(i: Int): RectF {
        val cw = (W - 36 * dp) / 3; val ch = min(110 * dp, listAvail() / 3)
        val l = 18 * dp + (i % 3) * cw; val t = listTop() + (i / 3) * ch
        return RectF(l + 3 * dp, t, l + cw - 3 * dp, t + ch - 6 * dp)
    }

    private fun card(c: Canvas, r: RectF, border: Int, hot: Boolean) {
        p.style = Paint.Style.FILL; p.color = 0xFF1C1736.toInt(); p.alpha = 235; c.drawRoundRect(r, 16 * dp, 16 * dp, p); p.alpha = 255
        p.style = Paint.Style.STROKE; p.strokeWidth = 1.5f * dp; p.color = border; p.alpha = if (hot) 230 else 255
        c.drawRoundRect(r, 16 * dp, 16 * dp, p); p.style = Paint.Style.FILL; p.alpha = 255
    }

    private fun smallBtn(c: Canvas, r: RectF, can: Boolean, label: String) {
        p.style = Paint.Style.FILL; p.color = if (can) 0xFFFFD84A.toInt() else 0xFF3A3360.toInt()
        c.drawRoundRect(r, 13 * dp, 13 * dp, p)
        text(c, label, r.centerX(), r.centerY() + 5 * dp, 13f, if (can) 0xFF1B1B2A.toInt() else 0xFF8A82B8.toInt(), bold = true, maxW = r.width() - 8 * dp)
    }

    private fun drawBag(c: Canvas) {
        drawPreview(c)
        val names = arrayOf("Trang Bị", "Kỹ Năng", "Hào Quang")
        for (i in 0 until 3) {
            val r = pillRect(i); val on = subTab == i
            p.style = Paint.Style.FILL; p.color = if (on) 0xFFFFD84A.toInt() else 0xFF1C1736.toInt(); p.alpha = if (on) 255 else 235
            c.drawRoundRect(r, 17 * dp, 17 * dp, p); p.alpha = 255
            text(c, names[i], r.centerX(), r.centerY() + 5 * dp, 14f, if (on) 0xFF1B1B2A.toInt() else 0xFFB0A8E0.toInt(), bold = true)
        }
        when (subTab) { 0 -> drawEquip(c); 1 -> drawSkills(c); else -> drawAuras(c) }
    }

    private fun drawEquip(c: Canvas) {
        for (sl in 0 until 3) {
            val r = eqRect(sl); val has = g.eqRar[sl] >= 0
            val rc = if (has) rarCol[g.eqRar[sl]] else 0xFF3A3360.toInt()
            card(c, r, rc, has)
            glow(c, r.left + 36 * dp, r.centerY(), 26 * dp, rc, if (has) 0.6f else 0.2f)
            p.style = Paint.Style.FILL; p.color = rc
            when (sl) {
                0 -> { c.save(); c.rotate(45f, r.left + 36 * dp, r.centerY()); c.drawRect(r.left + 33 * dp, r.centerY() - 14 * dp, r.left + 39 * dp, r.centerY() + 10 * dp, p)
                    c.drawRect(r.left + 28 * dp, r.centerY() + 8 * dp, r.left + 44 * dp, r.centerY() + 12 * dp, p); c.restore() }
                1 -> { c.drawRoundRect(r.left + 26 * dp, r.centerY() - 12 * dp, r.left + 46 * dp, r.centerY() + 12 * dp, 5 * dp, 5 * dp, p) }
                else -> { path.reset(); path.moveTo(r.left + 36 * dp, r.centerY() - 13 * dp); path.lineTo(r.left + 47 * dp, r.centerY())
                    path.lineTo(r.left + 36 * dp, r.centerY() + 13 * dp); path.lineTo(r.left + 25 * dp, r.centerY()); path.close(); c.drawPath(path, p) }
            }
            val tl = r.left + 68 * dp; val bl = r.right - 100 * dp; val mw = bl - tl - 6 * dp
            if (has) {
                val nm = Game.ITEM_NAMES[sl][g.eqTier[sl]] + (if (g.eqEnh[sl] > 0) "  +" + g.eqEnh[sl] else "")
                text(c, nm, tl, r.top + 28 * dp, 15f, rc, Paint.Align.LEFT, bold = true, maxW = mw)
                text(c, Game.RARITY[g.eqRar[sl]] + " · " + Game.SLOT_STAT[sl] + " +" + (g.eqBonus(sl) * 100).toInt() + "%", tl, r.top + 50 * dp, 12f, 0xFFD0F0D0.toInt(), Paint.Align.LEFT, maxW = mw)
                text(c, "Cường hóa Lv " + g.eqEnh[sl], tl, r.top + 70 * dp, 12f, 0xFF9C94C8.toInt(), Paint.Align.LEFT, maxW = mw)
                smallBtn(c, RectF(bl, r.centerY() - 20 * dp, r.right - 12 * dp, r.centerY() + 20 * dp), g.stones >= g.enhCost(sl), fmt(g.enhCost(sl)))
            } else {
                text(c, Game.SLOTS[sl] + " · Trống", tl, r.top + 32 * dp, 15f, 0xFF8A82B8.toInt(), Paint.Align.LEFT, bold = true, maxW = r.right - tl - 10 * dp)
                text(c, "Rơi ra khi săn yêu thú, Boss chắc chắn rơi", tl, r.top + 56 * dp, 12f, 0xFF9C94C8.toInt(), Paint.Align.LEFT, maxW = r.right - tl - 10 * dp)
            }
        }
        text(c, "Đồ tốt hơn tự động mặc, đồ kém được bán lấy linh thạch", W / 2, eqRect(2).bottom + 22 * dp, 12f, 0xFF9C94C8.toInt(), maxW = W - 30 * dp)
    }

    private fun drawSkills(c: Canvas) {
        for (i in 0 until 6) {
            val r = skRect(i); val un = g.skUnlocked(i)
            card(c, r, if (un) skCol[i] else 0xFF3A3360.toInt(), un)
            val tl = r.left + 54 * dp; val bl = r.right - 100 * dp; val mw = bl - tl - 6 * dp
            val ic = if (un) skCol[i] else 0xFF4A4470.toInt()
            glow(c, r.left + 28 * dp, r.centerY(), 20 * dp, ic, 0.5f)
            p.style = Paint.Style.FILL; p.color = ic; c.drawCircle(r.left + 28 * dp, r.centerY(), 11 * dp, p)
            text(c, Game.SK_SHORT[i], r.left + 28 * dp, r.centerY() + 4 * dp, 11f, 0xFF1B1B2A.toInt(), bold = true)
            if (un) {
                text(c, Game.SK_NAME[i] + "  Lv " + g.skLv[i], tl, r.top + r.height() * 0.40f, 14f, skCol[i], Paint.Align.LEFT, bold = true, maxW = mw)
                text(c, Game.SK_DESC[i] + " · hồi " + Game.SK_CD[i].toInt() + "s", tl, r.top + r.height() * 0.74f, 11f, 0xFF9C94C8.toInt(), Paint.Align.LEFT, maxW = mw)
                smallBtn(c, RectF(bl, r.centerY() - 17 * dp, r.right - 12 * dp, r.centerY() + 17 * dp), g.stones >= g.skCost(i), fmt(g.skCost(i)))
            } else {
                text(c, Game.SK_NAME[i], tl, r.top + r.height() * 0.40f, 14f, 0xFF8A82B8.toInt(), Paint.Align.LEFT, bold = true, maxW = r.right - tl - 10 * dp)
                text(c, "Mở khi đạt cảnh giới " + Game.REALMS[Game.SK_REALM[i]], tl, r.top + r.height() * 0.74f, 11f, 0xFF9C94C8.toInt(), Paint.Align.LEFT, maxW = r.right - tl - 10 * dp)
            }
        }
    }

    private fun drawAuras(c: Canvas) {
        for (i in 0 until 9) {
            val r = auraRect(i); val un = i <= g.realm(); val on = g.aura == i
            val col = if (un) auraCol[i] else 0xFF4A4470.toInt()
            card(c, r, if (on) 0xFFFFD84A.toInt() else if (un) col else 0xFF3A3360.toInt(), on)
            if (on) { p.style = Paint.Style.FILL; p.color = 0xFFFFD84A.toInt(); p.alpha = 30; c.drawRoundRect(r, 16 * dp, 16 * dp, p); p.alpha = 255 }
            val cx = r.centerX(); val cy = r.top + 26 * dp
            glow(c, cx, cy, 22 * dp, col, if (un) 0.6f else 0.15f)
            p.style = Paint.Style.STROKE; p.strokeWidth = 2.5f * dp; p.color = col; c.drawCircle(cx, cy, 11 * dp, p); p.style = Paint.Style.FILL
            p.color = col; p.alpha = 160; c.drawCircle(cx, cy, 5 * dp, p); p.alpha = 255
            text(c, Game.AURA_NAME[i], cx, r.top + 60 * dp, 13f, if (un) Color.WHITE else 0xFF8A82B8.toInt(), bold = true, maxW = r.width() - 10 * dp)
            text(c, if (un) Game.AURA_DESC[i] else "Mở: " + Game.REALMS[i], cx, r.top + 78 * dp, 10f, 0xFF9C94C8.toInt(), maxW = r.width() - 10 * dp)
            if (on) text(c, "Đang dùng", cx, r.top + 93 * dp, 10f, 0xFFFFD84A.toInt(), bold = true)
        }
    }

    private fun drawTribulation(c: Canvas) {
        val t = g.tribT.toFloat()
        val dark = min(1f, t / 0.9f) * (if (t > 3.7f) max(0f, (Game.TRIB_END.toFloat() - t) / 0.4f) else 1f)
        p.style = Paint.Style.FILL; p.color = 0xFF05040F.toInt(); p.alpha = (dark * 190).toInt(); c.drawRect(0f, 0f, W, H, p); p.alpha = 255
        // mây kiếp
        for (i in 0 until 7) {
            val x = W * (0.05f + i * 0.15f) + sin(time * 0.8f + i) * 12 * dp
            p.color = 0xFF2A2142.toInt(); p.alpha = (dark * 255).toInt()
            c.drawOval(x - 90 * dp, -20 * dp + (i % 2) * 22 * dp, x + 90 * dp, 70 * dp + (i % 2) * 22 * dp, p)
        }
        p.alpha = 255
        // tia sét
        val since = time - lastBolt
        if (lastBolt > 0f && since < 0.35f && since >= 0f) drawBoltPath(c, W / 2, groundY - sitScale() * 12, boltSeed, 1f - since / 0.35f)
    }

    private fun drawBoltPath(c: Canvas, tx: Float, ty: Float, seed: Int, a: Float) {
        val r = Random(seed)
        var x = tx + (r.nextFloat() - 0.5f) * 160 * dp; var y = 0f
        path.reset(); path.moveTo(x, y)
        while (y < ty) { y += 34 * dp + r.nextFloat() * 30 * dp; x += (tx - x) * 0.25f + (r.nextFloat() - 0.5f) * 80 * dp; path.lineTo(x, min(y, ty)) }
        p.style = Paint.Style.STROKE; p.strokeJoin = Paint.Join.ROUND; p.strokeCap = Paint.Cap.ROUND
        p.color = 0xFF9A7BFF.toInt(); p.alpha = (a * 120).toInt(); p.strokeWidth = 22 * dp; c.drawPath(path, p)
        p.color = 0xFFD9CCFF.toInt(); p.alpha = (a * 220).toInt(); p.strokeWidth = 9 * dp; c.drawPath(path, p)
        p.color = Color.WHITE; p.alpha = (a * 255).toInt(); p.strokeWidth = 3.5f * dp; c.drawPath(path, p)
        p.style = Paint.Style.FILL; p.alpha = 255
    }

    private fun drawHud(c: Canvas) {
        val col = realmColor[g.realm()]
        text(c, g.stageName(), W / 2, topPad + 22 * dp, 24f, col, bold = true, serif = true)
        // thanh linh khí
        val bw = W - 56 * dp; val bx = 28 * dp; val by = topPad + 40 * dp; val bh = 16 * dp
        p.style = Paint.Style.FILL; p.color = Color.BLACK; p.alpha = 150; c.drawRoundRect(bx, by, bx + bw, by + bh, bh / 2, bh / 2, p); p.alpha = 255
        val fr = if (g.stage >= Game.DONE) 1f else (g.qi / g.need()).toFloat().coerceIn(0f, 1f)
        if (fr > 0.01f) {
            p.shader = LinearGradient(bx, 0f, bx + bw, 0f, 0xFF2D9CDB.toInt(), col, Shader.TileMode.CLAMP)
            c.drawRoundRect(bx, by, bx + max(bh, bw * fr), by + bh, bh / 2, bh / 2, p); p.shader = null
            val sh = ((time * 0.6f) % 1f) * bw * fr
            p.color = Color.WHITE; p.alpha = 70; c.drawRoundRect(bx + sh - 14 * dp, by + 2 * dp, bx + sh + 14 * dp, by + bh - 2 * dp, 6 * dp, 6 * dp, p); p.alpha = 255
        }
        val label = if (g.stage >= Game.DONE) "Đạo quả viên mãn" else fmt(g.qi) + " / " + fmt(g.need()) + " linh khí"
        text(c, label, W / 2, by + bh - 3.5f * dp, 11f, Color.WHITE, bold = true)
        text(c, "+" + fmt(g.qps()) + "/giây", bx + bw, by + bh + 17 * dp, 12f, 0xFF9FF0FF.toInt(), Paint.Align.RIGHT)
        // linh thạch
        val gx = bx + 8 * dp; val gyy = by + bh + 13 * dp
        p.color = 0xFFFFD84A.toInt(); path.reset(); path.moveTo(gx, gyy - 7 * dp); path.lineTo(gx + 7 * dp, gyy); path.lineTo(gx, gyy + 7 * dp); path.lineTo(gx - 7 * dp, gyy); path.close()
        c.drawPath(path, p)
        text(c, fmt(g.stones), gx + 14 * dp, gyy + 5 * dp, 15f, 0xFFFFD84A.toInt(), Paint.Align.LEFT, bold = true)
    }

    private fun drawActionButton(c: Canvas) {
        if (tab != 0 || !g.canBreak() || g.tribT >= 0) return
        val r = btnRect(); val col = realmColor[g.realm()]
        val pu = 1f + 0.04f * sin(time * 5f)
        c.save(); c.scale(pu, pu, r.centerX(), r.centerY())
        glow(c, r.centerX(), r.centerY(), 150 * dp, 0xFFFFD84A.toInt(), 0.35f)
        p.style = Paint.Style.FILL
        p.shader = LinearGradient(0f, r.top, 0f, r.bottom, 0xFFFFE066.toInt(), 0xFFE0A800.toInt(), Shader.TileMode.CLAMP)
        c.drawRoundRect(r, 28 * dp, 28 * dp, p); p.shader = null
        p.style = Paint.Style.STROKE; p.strokeWidth = 2 * dp; p.color = Color.WHITE; p.alpha = 160; c.drawRoundRect(r, 28 * dp, 28 * dp, p); p.style = Paint.Style.FILL; p.alpha = 255
        val s = if (g.isMajor()) "Độ thiên kiếp · " + (g.tribChance() * 100).toInt() + "%" else "Đột phá"
        text(c, s, r.centerX(), r.centerY() + 7 * dp, 19f, 0xFF1B1B2A.toInt(), bold = true, serif = true)
        c.restore()
        if (g.isMajor()) text(c, "Thất bại sẽ mất 40% linh khí. Mua Đan Dược để tăng cơ hội.", W / 2, r.top - 12 * dp, 12f, 0xFFFFE0A0.toInt())
    }

    private fun drawTabs(c: Canvas) {
        val top = tabTop; val tw = W / 4
        p.style = Paint.Style.FILL; p.shader = LinearGradient(0f, top - 12 * dp, 0f, H, 0x00100D1E, 0xFF100D1E.toInt(), Shader.TileMode.CLAMP)
        c.drawRect(0f, top - 12 * dp, W, H, p); p.shader = null
        val names = arrayOf("Tu Luyện", "Săn Yêu", "Động Phủ", "Hành Trang")
        for (i in 0 until 4) {
            val on = tab == i; val cx = tw * i + tw / 2
            if (on) { p.color = 0xFFFFD84A.toInt(); p.alpha = 40; c.drawRoundRect(tw * i + 10 * dp, top, tw * (i + 1) - 10 * dp, top + tabH, 20 * dp, 20 * dp, p); p.alpha = 255 }
            val ic = if (on) 0xFFFFD84A.toInt() else 0xFF8A82B8.toInt()
            p.color = ic
            when (i) {
                0 -> { c.drawCircle(cx, top + 22 * dp, 8 * dp, p); p.color = if (on) 0xFF2A2142.toInt() else 0xFF100D1E.toInt(); c.drawCircle(cx + 3 * dp, top + 20 * dp, 7 * dp, p) }
                1 -> { p.strokeWidth = 3 * dp; p.style = Paint.Style.STROKE; p.strokeCap = Paint.Cap.ROUND; c.drawLine(cx - 8 * dp, top + 30 * dp, cx + 8 * dp, top + 12 * dp, p); c.drawLine(cx - 9 * dp, top + 22 * dp, cx - 3 * dp, top + 28 * dp, p); p.style = Paint.Style.FILL }
                2 -> { path.reset(); path.moveTo(cx - 11 * dp, top + 28 * dp); path.lineTo(cx, top + 12 * dp); path.lineTo(cx + 11 * dp, top + 28 * dp); path.close(); c.drawPath(path, p) }
                else -> { c.drawRoundRect(cx - 10 * dp, top + 15 * dp, cx + 10 * dp, top + 30 * dp, 4 * dp, 4 * dp, p)
                    p.style = Paint.Style.STROKE; p.strokeWidth = 2.5f * dp; c.drawArc(cx - 5 * dp, top + 8 * dp, cx + 5 * dp, top + 22 * dp, 180f, 180f, false, p); p.style = Paint.Style.FILL }
            }
            text(c, names[i], cx, top + 50 * dp, 12f, ic, bold = on)
        }
        if (g.canBreak() && tab != 0) { p.color = 0xFFFF4B4B.toInt(); c.drawCircle(tw / 2 + 24 * dp, top + 12 * dp, 5 * dp, p) }
    }

    // ---------------- chạm
    override fun onTouchEvent(e: MotionEvent): Boolean {
        if (e.actionMasked != MotionEvent.ACTION_DOWN && e.actionMasked != MotionEvent.ACTION_POINTER_DOWN) return true
        val x = e.getX(e.actionIndex); val y = e.getY(e.actionIndex)
        if (y > tabTop) { val t = (x / (W / 4)).toInt().coerceIn(0, 3); if (g.tribT < 0) tab = t; performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP); return true }
        when (tab) {
            0 -> { if (g.canBreak() && btnRect().contains(x, y)) { g.breakthrough(); performHapticFeedback(HapticFeedbackConstants.CONFIRM) } else g.tap() }
            1 -> {
                val sl = skillSlots(); val n = sl.size
                for (k in 0 until n) if (skBtn(k, n).contains(x, y)) { if (g.useSkill(sl[k])) performHapticFeedback(HapticFeedbackConstants.CONFIRM); return true }
                if (n > 0 && skBtn(n, n).contains(x, y)) { g.autoSk = !g.autoSk; performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP); return true }
                g.tapAttack()
            }
            2 -> for (i in 0 until 4) if (rowRect(i).contains(x, y)) { if (g.buy(i)) performHapticFeedback(HapticFeedbackConstants.CONFIRM) }
            else -> {
                for (i in 0 until 3) if (pillRect(i).contains(x, y)) { subTab = i; performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP); return true }
                when (subTab) {
                    0 -> for (sl in 0 until 3) { val r = eqRect(sl); if (r.contains(x, y) && x > r.right - 110 * dp) { if (g.enhance(sl)) performHapticFeedback(HapticFeedbackConstants.CONFIRM) } }
                    1 -> for (i in 0 until 6) { val r = skRect(i); if (r.contains(x, y) && x > r.right - 110 * dp) { if (g.skUpgrade(i)) performHapticFeedback(HapticFeedbackConstants.CONFIRM) } }
                    else -> for (i in 0 until 9) if (auraRect(i).contains(x, y) && i <= g.realm()) { g.aura = i; performHapticFeedback(HapticFeedbackConstants.CONFIRM) }
                }
            }
        }
        return true
    }
}
