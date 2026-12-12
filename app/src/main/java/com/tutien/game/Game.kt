package com.tutien.game

import android.content.Context
import java.util.ArrayDeque
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow
import kotlin.random.Random

/** Sự kiện để phần vẽ biết mà làm hoạt ảnh. */
class Ev(val t: Int, val v: Double = 0.0, val flag: Boolean = false)
const val E_TAP = 1          // v = linh khí nhận được
const val E_P_ATK = 2        // tu sĩ vung kiếm
const val E_P_HIT = 3        // v = sát thương gây ra, flag = chí mạng
const val E_M_ATK = 4        // yêu thú lao tới
const val E_M_HIT = 5        // v = sát thương tu sĩ nhận
const val E_M_DIE = 6        // v = linh thạch rơi ra
const val E_P_DIE = 7
const val E_MINOR = 8        // đột phá tầng nhỏ
const val E_TRIB_START = 9
const val E_BOLT = 10        // v = số thứ tự tia sét
const val E_TRIB_WIN = 11
const val E_TRIB_FAIL = 12
const val E_BUY = 13         // v = giá
const val E_SPAWN = 14

class Game(private val ctx: Context) {
    companion object {
        val REALMS = arrayOf("Luyện Khí", "Trúc Cơ", "Kim Đan", "Nguyên Anh", "Hóa Thần", "Luyện Hư", "Hợp Thể", "Đại Thừa", "Độ Kiếp")
        const val DONE = 81
        val BOLT_AT = doubleArrayOf(1.1, 2.0, 2.9)
        const val TRIB_END = 4.1
        val KINDS = arrayOf("WOLF", "FOX", "GHOST")
        val NAMES = arrayOf(arrayOf("Linh Lang", "Huyết Lang", "Ma Lang"), arrayOf("Hồ Ly", "Lam Hồ", "Tử Hồ"), arrayOf("Quỷ Hỏa", "Lục Hỏa", "Huyết Hỏa"))
    }

    val events = ArrayDeque<Ev>()
    private val rnd = Random(System.nanoTime())

    var qi = 0.0; var stones = 0.0; var stage = 0
    var lm = 0; var cp = 0; var kiem = 0; var dan = 0
    var taps = 0L; var kills = 0

    // chiến đấu
    var mAlive = false; var mHp = 0.0; var mMax = 1.0; var mAtk = 1.0
    var mKind = 0; var mVar = 0; var mBoss = false; var mName = ""
    var pHp = 50.0; var pDead = 0.0
    private var pCd = 0.5; private var mCd = 1.0; private var respawn = 0.5

    // thiên kiếp
    var tribT = -1.0
    private var tribWin = false
    private var boltsDone = 0

    fun stageName(s: Int = stage): String = if (s >= DONE) "Phi Thăng" else REALMS[s / 9] + " · Tầng " + (s % 9 + 1)
    fun realm(s: Int = stage): Int = min(s / 9, 8)
    fun need(): Double = 100.0 * 1.28.pow(stage.toDouble())
    fun qps(): Double = (1.0 + 1.5 * lm) * 1.22.pow(stage.toDouble())
    fun tapPow(): Double = (1.0 + cp) * 1.2.pow(stage.toDouble())
    fun atk(): Double = (5.0 + 6.0 * kiem) * 1.15.pow(stage.toDouble())
    fun hpMax(): Double = (50.0 + 40.0 * dan) * 1.15.pow(stage.toDouble())
    fun level(i: Int): Int = when (i) { 0 -> lm; 1 -> cp; 2 -> kiem; else -> dan }
    fun cost(i: Int): Double = when (i) {
        0 -> 15.0 * 1.6.pow(lm.toDouble()); 1 -> 12.0 * 1.55.pow(cp.toDouble())
        2 -> 20.0 * 1.6.pow(kiem.toDouble()); else -> 25.0 * 1.6.pow(dan.toDouble())
    }
    fun effect(i: Int): Double = when (i) { 0 -> qps(); 1 -> tapPow(); 2 -> atk(); else -> hpMax() }
    fun canBreak(): Boolean = stage < DONE && qi >= need() - 1e-6 && tribT < 0
    fun isMajor(): Boolean = stage % 9 == 8
    fun tribChance(): Double = 0.45 + 0.05 * min(dan, 10)

    fun tap(): Double {
        if (tribT >= 0 || stage >= DONE) return 0.0
        val a = tapPow()
        qi = min(qi + a, need()); taps++
        events.add(Ev(E_TAP, a)); return a
    }

    fun tapAttack() {
        if (tribT >= 0 || !mAlive || pDead > 0) return
        val crit = rnd.nextDouble() < 0.12
        val d = atk() * 0.45 * (if (crit) 2.0 else 1.0)
        mHp -= d
        events.add(Ev(E_P_HIT, d, crit))
        if (mHp <= 0) kill()
    }

    fun buy(i: Int): Boolean {
        val c = cost(i)
        if (stones < c) return false
        stones -= c
        when (i) { 0 -> lm++; 1 -> cp++; 2 -> kiem++; else -> { dan++; pHp = hpMax() } }
        events.add(Ev(E_BUY, c)); return true
    }

    fun breakthrough() {
        if (!canBreak()) return
        if (!isMajor()) {
            qi -= need(); stage++; pHp = hpMax(); qi = 0.0
            events.add(Ev(E_MINOR)); return
        }
        tribT = 0.0; boltsDone = 0
        tribWin = rnd.nextDouble() < tribChance()
        events.add(Ev(E_TRIB_START))
    }

    private fun spawn() {
        mBoss = kills % 5 == 4
        mKind = rnd.nextInt(3); mVar = min(2, stage / 27)
        val g = 1.16.pow(stage.toDouble())
        mMax = 25.0 * g * (if (mBoss) 3.0 else 1.0); mHp = mMax
        mAtk = 3.5 * g * (if (mBoss) 1.5 else 1.0)
        mName = (if (mBoss) "Yêu Vương " else "") + NAMES[mKind][mVar]
        mAlive = true; pCd = 0.6; mCd = 1.2
        events.add(Ev(E_SPAWN))
    }

    private fun kill() {
        val r = (4.0 + rnd.nextDouble() * 2.0) * 1.18.pow(stage.toDouble()) * (if (mBoss) 4.0 else 1.0)
        stones += r; kills++; mAlive = false; respawn = 1.0
        qi = min(qi + need() * 0.04, need())
        pHp = min(hpMax(), pHp + hpMax() * 0.25)
        events.add(Ev(E_M_DIE, r))
    }

    fun update(dt: Double, hunting: Boolean) {
        if (stage < DONE && tribT < 0) qi = min(qi + qps() * dt, need())

        if (tribT >= 0) {
            tribT += dt
            while (boltsDone < 3 && tribT >= BOLT_AT[boltsDone]) { events.add(Ev(E_BOLT, boltsDone.toDouble())); boltsDone++ }
            if (tribT >= TRIB_END) {
                tribT = -1.0
                if (tribWin) { qi = 0.0; stage++; pHp = hpMax(); events.add(Ev(E_TRIB_WIN)) }
                else { qi *= 0.6; events.add(Ev(E_TRIB_FAIL)) }
            }
            return
        }
        if (!hunting) return
        if (pDead > 0) { pDead -= dt; if (pDead <= 0) { pHp = hpMax(); if (mAlive) mHp = mMax }; return }
        if (!mAlive) { respawn -= dt; if (respawn <= 0) spawn(); return }
        pCd -= dt; mCd -= dt
        if (pCd <= 0) {
            pCd = 0.9
            val crit = rnd.nextDouble() < 0.12
            val d = atk() * (0.85 + rnd.nextDouble() * 0.3) * (if (crit) 2.0 else 1.0)
            events.add(Ev(E_P_ATK)); mHp -= d; events.add(Ev(E_P_HIT, d, crit))
            if (mHp <= 0) { kill(); return }
        }
        if (mCd <= 0) {
            mCd = 1.4
            val d = mAtk * (0.85 + rnd.nextDouble() * 0.3)
            events.add(Ev(E_M_ATK)); pHp -= d; events.add(Ev(E_M_HIT, d))
            if (pHp <= 0) { pHp = 0.0; pDead = 2.2; events.add(Ev(E_P_DIE)) }
        }
    }

    // ---- lưu / đọc
    private val sp get() = ctx.getSharedPreferences("tutien", Context.MODE_PRIVATE)
    fun save() {
        sp.edit().putString("qi", qi.toString()).putString("st", stones.toString()).putInt("stage", stage)
            .putInt("lm", lm).putInt("cp", cp).putInt("kiem", kiem).putInt("dan", dan)
            .putLong("taps", taps).putInt("kills", kills).putLong("t", System.currentTimeMillis()).apply()
    }
    /** Trả về lượng linh khí nhận được lúc không mở app. */
    fun load(): Double {
        val s = sp
        qi = s.getString("qi", "0")!!.toDouble(); stones = s.getString("st", "0")!!.toDouble(); stage = s.getInt("stage", 0)
        lm = s.getInt("lm", 0); cp = s.getInt("cp", 0); kiem = s.getInt("kiem", 0); dan = s.getInt("dan", 0)
        taps = s.getLong("taps", 0); kills = s.getInt("kills", 0)
        pHp = hpMax()
        val t = s.getLong("t", 0L)
        if (t == 0L || stage >= DONE) return 0.0
        val secs = min((System.currentTimeMillis() - t) / 1000.0, 8 * 3600.0)
        if (secs < 60) return 0.0
        val before = qi
        qi = min(qi + qps() * secs * 0.5, need())
        return qi - before
    }
}
