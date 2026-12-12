package com.tutien.game

import android.content.Context
import android.graphics.*
import android.view.HapticFeedbackConstants
import android.view.MotionEvent
import android.view.View
import kotlin.math.*
import kotlin.random.Random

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

    private lateinit var skyShader: Shader
    private val stars = FloatArray(90 * 3)
    private val peaks = ArrayList<Path>()
    private val peakColors = intArrayOf(0xFF2E2A5C.toInt(), 0xFF241F4A.toInt(), 0xFF1A1638.toInt())
    private val realmColor = intArrayOf(0xFF7FE8FF.toInt(), 0xFF8DFFB0.toInt(), 0xFFFFE066.toInt(), 0xFFFFA45E.toInt(),
        0xFFFF7A9E.toInt(), 0xFFC58CFF.toInt(), 0xFF7FA8FF.toInt(), 0xFFFFFFFF.toInt(), 0xFFFFD84A.toInt())

    private val swaps = mapOf(
        "WOLF1" to mapOf('m' to 0xFFC06060.toInt(), 'M' to 0xFF703030.toInt()),
        "WOLF2" to mapOf('m' to 0xFFA070E0.toInt(), 'M' to 0xFF503080.toInt()),
        "FOX1" to mapOf('o' to 0xFF7FD0FF.toInt()),
        "FOX2" to mapOf('o' to 0xFFB58AE8.toInt()),
        "GHOST1" to mapOf('b' to 0xFF6FD36F.toInt(), 'l' to 0xFFC8FFC8.toInt(), 'L' to 0xFF3C8F3C.toInt()),
        "GHOST2" to mapOf('b' to 0xFFE0483E.toInt(), 'l' to 0xFFFFD0A0.toInt(), 'L' to 0xFFB8561C.toInt())
    )

    init {
        val gain = g.load()
        if (gain > 1.0) showBanner("Lúc vắng mặt, +" + fmt(gain) + " linh khí", 0xFF7FE8FF.toInt())
        for (i in stars.indices step 3) { stars[i] = rnd.nextFloat(); stars[i + 1] = rnd.nextFloat() * 0.5f; stars[i + 2] = rnd.nextFloat() * 6.28f }
        isFocusable = true
    }

    fun onPauseGame() { g.save() }

    override fun onSizeChanged(w: Int, h: Int, ow: Int, oh: Int) {
        W = w.toFloat(); H = h.toFloat()
        skyShader = LinearGradient(0f, 0f, 0f, H * 0.62f,
            intArrayOf(0xFF0B0A24.toInt(), 0xFF1E1747.toInt(), 0xFF4A2D6B.toInt(), 0xFF8A4F7A.toInt()),
            floatArrayOf(0f, 0.45f, 0.8f, 1f), Shader.TileMode.CLAMP)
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

    // ---------------- tiện ích
    private fun fmt(v: Double): String {
        if (v < 10000) return v.toLong().toString()
        val u = arrayOf("", "K", "M", "B", "T", "Qa", "Qi", "Sx", "Sp")
        var x = v; var i = 0
        while (x >= 1000 && i < u.size - 1) { x /= 1000; i++ }
        return String.format("%.1f%s", x, u[i])
    }

    private fun sprite(name: String, key: String = ""): Bitmap = bmps.getOrPut(name + key) {
        val rows = Sprites.map[name]!!
        val w = rows[0].length; val h = rows.size
        val b = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val sw = swaps[key]
        for (y in 0 until h) for (x in 0 until w) {
            val ch = rows[y][x]
            if (ch != '.') b.setPixel(x, y, sw?.get(ch) ?: Sprites.pal[ch] ?: 0)
        }
        b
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
                     bold: Boolean = false, serif: Boolean = false, alpha: Int = 255) {
        p.style = Paint.Style.FILL; p.color = color; p.alpha = alpha
        p.textSize = sizeSp * dp; p.textAlign = align
        p.typeface = if (serif) (if (bold) Typeface.create(Typeface.SERIF, Typeface.BOLD) else Typeface.SERIF)
                     else (if (bold) Typeface.DEFAULT_BOLD else Typeface.DEFAULT)
        c.drawText(s, x, y, p); p.alpha = 255
    }

    private fun glow(c: Canvas, x: Float, y: Float, r: Float, color: Int, a: Float) {
        p.style = Paint.Style.FILL
        p.shader = RadialGradient(x, y, max(r, 1f), (color and 0xFFFFFF) or ((a * 255).toInt().coerceIn(0, 255) shl 24),
            color and 0xFFFFFF, Shader.TileMode.CLAMP)
        c.drawCircle(x, y, r, p); p.shader = null
    }

    private fun showBanner(s: String, col: Int) { banner = s; bannerColor = col; bannerT = 2.6f }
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
                E_M_HIT -> { pFlash = 1f; shake = max(shake, 0.35f)
                    floats.add(Ft(playerX(), groundY - huntScale() * 21, "-" + fmt(e.v), 0xFFFF6B6B.toInt(), 0.9f, 18f)) }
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
        when (tab) { 0 -> drawCultivate(c); 1 -> drawHunt(c); else -> drawHome(c) }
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
        drawSprite(c, sprite(frame), cx, gy - 10 * dp, s, sx = 1f - bounce, sy = breath + bounce)
        if (g.taps < 5) text(c, "Chạm vào tu sĩ để hấp thụ linh khí", W / 2, gy + 70 * dp, 14f, Color.WHITE, alpha = (140 + 90 * sin(time * 3f)).toInt())
    }

    private fun drawHunt(c: Canvas) {
        val gy = groundY; val s = huntScale()
        // tu sĩ
        var px = playerX(); val dead = g.pDead > 0
        if (atkT < 1f) px += sin(PI.toFloat() * min(1f, atkT * 1.15f)) * W * 0.2f
        val bob = if (dead) 0f else sin(time * 4f) * 1.5f * dp
        val pf = if (((time * 2.2f).toInt() % 2) == 0) "STAND_A" else "STAND_B"
        p.color = Color.BLACK; p.alpha = 70; c.drawOval(px - s * 7, gy - 4 * dp, px + s * 7, gy + 6 * dp, p); p.alpha = 255
        if (dead) { c.save(); c.rotate(-82f, px, gy); drawSprite(c, sprite("STAND_A"), px, gy, s, tint = 0x88000000.toInt()); c.restore() }
        else {
            drawSprite(c, sprite(pf), px, gy + bob, s, tint = if (pFlash > 0.1f) 0xCCFF3B3B.toInt() else 0)
            // kiếm
            val sw = atkT
            val ang = if (sw < 0.3f) -70f - 40f * (sw / 0.3f) else -110f + 170f * min(1f, (sw - 0.3f) / 0.3f)
            val hx = px + 5 * s; val hy = gy + bob - 9 * s
            c.save(); c.translate(hx, hy); c.rotate(if (sw >= 1f) -62f else ang)
            p.color = 0xFFE9F6FF.toInt(); c.drawRect(-1.2f * s, -13 * s, 1.2f * s, 0f, p)
            p.color = 0xFFA9D8F0.toInt(); c.drawRect(0f, -13 * s, 1.2f * s, 0f, p)
            p.color = 0xFFFFD84A.toInt(); c.drawRect(-3 * s, 0f, 3 * s, 1.5f * s, p)
            p.color = 0xFF5A4030.toInt(); c.drawRect(-1 * s, 1.5f * s, 1 * s, 4 * s, p)
            c.restore()
        }
        // yêu thú
        val boss = g.mBoss; val ms = s * (if (boss) 1.5f else 1f)
        var mx = monsterX()
        if (monAtkT < 1f) mx -= sin(PI.toFloat() * monAtkT) * W * 0.17f
        if (g.mAlive || mDeath < 1f) {
            val key = if (g.mVar > 0) Game.KINDS[g.mKind] + g.mVar else ""
            val kind = Game.KINDS[g.mKind]
            val fr = if (((time * 2.6f).toInt() % 2) == 0) kind + "_A" else kind + "_B"
            val mb = sin(time * 3.2f + 1f) * 2f * dp
            val fly = if (g.mKind == 2) 10 * dp + sin(time * 2.4f) * 6 * dp else 0f
            val alpha = ((1f - mDeath) * 255).toInt()
            p.color = Color.BLACK; p.alpha = (70 * (1f - mDeath)).toInt(); c.drawOval(mx - ms * 7, gy - 4 * dp, mx + ms * 7, gy + 6 * dp, p); p.alpha = 255
            if (boss) glow(c, mx, gy - ms * 6, ms * 14, 0xFFB04CFF.toInt(), 0.5f * (1f - mDeath))
            val bm = sprite(fr, key)
            drawSprite(c, bm, mx, gy + mb - fly, ms, flip = false, tint = if (mFlash > 0.2f) 0xDDFFFFFF.toInt() else 0, alpha = alpha,
                sx = 1f + mDeath * 0.3f, sy = 1f - mDeath * 0.5f)
            // thanh máu
            if (g.mAlive) {
                val bw = 120 * dp; val by = gy - ms * 15 - 14 * dp
                p.color = 0xFF000000.toInt(); p.alpha = 150; c.drawRoundRect(mx - bw / 2, by, mx + bw / 2, by + 9 * dp, 5 * dp, 5 * dp, p); p.alpha = 255
                p.color = 0xFFE0483E.toInt(); c.drawRoundRect(mx - bw / 2, by, mx - bw / 2 + bw * (max(0.0, g.mHp) / g.mMax).toFloat(), by + 9 * dp, 5 * dp, 5 * dp, p)
                text(c, g.mName, mx, by - 6 * dp, 13f, if (boss) 0xFFE0B0FF.toInt() else Color.WHITE, bold = true)
            }
        }
        // thanh máu tu sĩ
        run {
            val bw = 120 * dp; val by = gy - s * 21 - 14 * dp
            p.color = 0xFF000000.toInt(); p.alpha = 150; c.drawRoundRect(px - bw / 2, by, px + bw / 2, by + 9 * dp, 5 * dp, 5 * dp, p); p.alpha = 255
            p.color = 0xFF6FD36F.toInt(); c.drawRoundRect(px - bw / 2, by, px - bw / 2 + bw * (max(0.0, g.pHp) / g.hpMax()).toFloat(), by + 9 * dp, 5 * dp, 5 * dp, p)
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
        if (g.mAlive.not() && g.pDead <= 0 && mDeath >= 1f) text(c, "Đang tìm yêu thú...", W / 2, gy + 70 * dp, 14f, Color.WHITE, alpha = 150)
        else if (g.kills == 0) text(c, "Chạm để tung thêm một nhát kiếm", W / 2, gy + 70 * dp, 14f, Color.WHITE, alpha = (140 + 90 * sin(time * 3f)).toInt())
    }

    private fun drawHome(c: Canvas) {
        val s = max(3, (W * 0.22f / 16).toInt()).toFloat()
        val gy = H * 0.30f; val cx = W / 2
        val col = realmColor[g.realm()]
        glow(c, cx, gy - s * 8, s * 14, col, 0.45f)
        drawSprite(c, sprite(if (((time * 1.4f).toInt() % 2) == 0) "SIT_A" else "SIT_B"), cx, gy, s, sy = 1f + 0.018f * sin(time * 2.1f))
        text(c, g.stageName(), cx, gy + 26 * dp, 15f, col, bold = true, serif = true)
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
        if (lastBolt > 0f && since < 0.35f && since >= 0f) {
            val r = Random(boltSeed); val a = 1f - since / 0.35f
            val tx = W / 2; val ty = groundY - sitScale() * 12
            var x = tx + (r.nextFloat() - 0.5f) * 160 * dp; var y = 0f
            path.reset(); path.moveTo(x, y)
            while (y < ty) { y += 34 * dp + r.nextFloat() * 30 * dp; x += (tx - x) * 0.25f + (r.nextFloat() - 0.5f) * 80 * dp; path.lineTo(x, min(y, ty)) }
            p.style = Paint.Style.STROKE; p.strokeJoin = Paint.Join.ROUND; p.strokeCap = Paint.Cap.ROUND
            p.color = 0xFF9A7BFF.toInt(); p.alpha = (a * 120).toInt(); p.strokeWidth = 22 * dp; c.drawPath(path, p)
            p.color = 0xFFD9CCFF.toInt(); p.alpha = (a * 220).toInt(); p.strokeWidth = 9 * dp; c.drawPath(path, p)
            p.color = Color.WHITE; p.alpha = (a * 255).toInt(); p.strokeWidth = 3.5f * dp; c.drawPath(path, p)
            p.style = Paint.Style.FILL; p.alpha = 255
        }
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
        val top = tabTop; val tw = W / 3
        p.style = Paint.Style.FILL; p.shader = LinearGradient(0f, top - 12 * dp, 0f, H, 0x00100D1E, 0xFF100D1E.toInt(), Shader.TileMode.CLAMP)
        c.drawRect(0f, top - 12 * dp, W, H, p); p.shader = null
        val names = arrayOf("Tu Luyện", "Săn Yêu", "Động Phủ")
        for (i in 0 until 3) {
            val on = tab == i; val cx = tw * i + tw / 2
            if (on) { p.color = 0xFFFFD84A.toInt(); p.alpha = 40; c.drawRoundRect(tw * i + 10 * dp, top, tw * (i + 1) - 10 * dp, top + tabH, 20 * dp, 20 * dp, p); p.alpha = 255 }
            val ic = if (on) 0xFFFFD84A.toInt() else 0xFF8A82B8.toInt()
            p.color = ic
            when (i) {
                0 -> { c.drawCircle(cx, top + 22 * dp, 8 * dp, p); p.color = if (on) 0xFF2A2142.toInt() else 0xFF100D1E.toInt(); c.drawCircle(cx + 3 * dp, top + 20 * dp, 7 * dp, p) }
                1 -> { p.strokeWidth = 3 * dp; p.style = Paint.Style.STROKE; p.strokeCap = Paint.Cap.ROUND; c.drawLine(cx - 8 * dp, top + 30 * dp, cx + 8 * dp, top + 12 * dp, p); c.drawLine(cx - 9 * dp, top + 22 * dp, cx - 3 * dp, top + 28 * dp, p); p.style = Paint.Style.FILL }
                else -> { path.reset(); path.moveTo(cx - 11 * dp, top + 28 * dp); path.lineTo(cx, top + 12 * dp); path.lineTo(cx + 11 * dp, top + 28 * dp); path.close(); c.drawPath(path, p) }
            }
            text(c, names[i], cx, top + 50 * dp, 12f, ic, bold = on)
        }
        if (g.canBreak() && tab != 0) { p.color = 0xFFFF4B4B.toInt(); c.drawCircle(tw / 2 + 24 * dp, top + 12 * dp, 5 * dp, p) }
    }

    // ---------------- chạm
    override fun onTouchEvent(e: MotionEvent): Boolean {
        if (e.actionMasked != MotionEvent.ACTION_DOWN && e.actionMasked != MotionEvent.ACTION_POINTER_DOWN) return true
        val x = e.getX(e.actionIndex); val y = e.getY(e.actionIndex)
        if (y > tabTop) { val t = (x / (W / 3)).toInt().coerceIn(0, 2); if (g.tribT < 0) tab = t; performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP); return true }
        when (tab) {
            0 -> { if (g.canBreak() && btnRect().contains(x, y)) { g.breakthrough(); performHapticFeedback(HapticFeedbackConstants.CONFIRM) } else g.tap() }
            1 -> g.tapAttack()
            else -> for (i in 0 until 4) if (rowRect(i).contains(x, y)) { if (g.buy(i)) performHapticFeedback(HapticFeedbackConstants.CONFIRM) }
        }
        return true
    }
}
