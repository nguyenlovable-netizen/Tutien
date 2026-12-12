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
const val E_M_HIT = 5        // v = sát thương tu sĩ nhận, flag = bị khiên chặn hết
const val E_M_DIE = 6        // v = linh thạch rơi ra
const val E_P_DIE = 7
const val E_MINOR = 8        // đột phá tầng nhỏ
const val E_TRIB_START = 9
const val E_BOLT = 10        // v = số thứ tự tia sét
const val E_TRIB_WIN = 11
const val E_TRIB_FAIL = 12
const val E_BUY = 13         // v = giá
const val E_SPAWN = 14
const val E_SKILL = 15       // v = số thứ tự kỹ năng
const val E_DROP = 16        // v = độ hiếm, flag = đã trang bị
const val E_REALM = 17       // v = cảnh giới mới
const val E_BURN = 18        // v = sát thương thiêu đốt

class Game(private val ctx: Context) {
    companion object {
        val REALMS = arrayOf("Luyện Khí", "Trúc Cơ", "Kim Đan", "Nguyên Anh", "Hóa Thần", "Luyện Hư", "Hợp Thể", "Đại Thừa", "Độ Kiếp")
        const val DONE = 81
        val BOLT_AT = doubleArrayOf(1.1, 2.0, 2.9)
        const val TRIB_END = 4.1

        // ---- yêu thú
        val KINDS = arrayOf("WOLF", "FOX", "GHOST", "BAT", "SNAKE", "SPIDER", "GOLEM", "SKULL", "DRAGON")
        val NAMES = arrayOf(
            arrayOf("Linh Lang", "Huyết Lang", "Ma Lang"),
            arrayOf("Hồ Ly", "Lam Hồ", "Tử Hồ"),
            arrayOf("Quỷ Hỏa", "Lục Hỏa", "Huyết Hỏa"),
            arrayOf("Huyết Bức", "Dạ Bức", "Cửu U Bức"),
            arrayOf("Thanh Xà", "Hắc Xà", "Kim Xà"),
            arrayOf("Độc Chu", "Huyết Chu", "Ma Chu"),
            arrayOf("Thạch Quái", "Thiết Khôi", "Kim Cang"),
            arrayOf("Cốt Binh", "Cốt Tướng", "Cốt Ma"),
            arrayOf("Giao Long", "Hỏa Long", "Chân Long")
        )
        val K_HP = doubleArrayOf(1.0, 0.8, 0.9, 0.7, 1.0, 0.85, 2.0, 1.1, 1.6)
        val K_ATK = doubleArrayOf(1.0, 1.1, 1.0, 1.2, 1.0, 1.1, 0.7, 1.2, 1.4)
        val K_CD = doubleArrayOf(1.4, 1.3, 1.4, 0.9, 1.4, 1.2, 1.9, 1.5, 1.5)
        val POOLS = arrayOf(
            intArrayOf(0, 1, 2), intArrayOf(3, 4, 0), intArrayOf(5, 1, 4), intArrayOf(6, 2, 3), intArrayOf(7, 5, 6),
            intArrayOf(4, 7, 8, 2), intArrayOf(8, 0, 6), intArrayOf(8, 7, 1), intArrayOf(8, 6, 2, 7)
        )
        val ZONES = arrayOf("Linh Lâm", "Hắc Thạch Cốc", "Xích Viêm Sơn", "Hàn Băng Động", "U Minh Địa Phủ",
            "Hư Không Giới", "Long Cung", "Tinh Hà Cảnh", "Thiên Kiếp Chi Địa")
        val BOSS = arrayOf("Yêu Vương", "Huyết Vương", "Chu Vương", "Khôi Vương", "Quỷ Vương", "Hư Vô Vương", "Long Vương", "Tinh Vương", "Thiên Ma")

        // ---- trang bị
        val SLOTS = arrayOf("Vũ Khí", "Áo Giáp", "Pháp Bảo")
        val SLOT_STAT = arrayOf("Sát thương", "Sinh lực", "Linh khí")
        val ITEM_NAMES = arrayOf(
            arrayOf("Mộc Kiếm", "Thiết Kiếm", "Thanh Cương Kiếm", "Huyền Thiết Kiếm", "Xích Diễm Kiếm", "Hàn Băng Kiếm", "Lôi Quang Kiếm", "Tinh Thần Kiếm", "Hỗn Độn Kiếm"),
            arrayOf("Vải Thô Y", "Thanh Y", "Kim Ti Giáp", "Linh Giáp", "Huyền Vũ Giáp", "Tử Điện Bào", "Long Lân Giáp", "Tinh Hà Bào", "Thiên Đạo Bào"),
            arrayOf("Ngọc Bội", "Bình An Phù", "Kim Đan Châu", "Linh Tâm Phù", "Thần Hồn Ngọc", "Hư Không Linh", "Hợp Đạo Bảo", "Đại Thừa Ấn", "Thiên Kiếp Châu")
        )
        val RARITY = arrayOf("Phàm", "Linh", "Bảo", "Tiên", "Thần")

        // ---- kỹ năng
        val SK_NAME = arrayOf("Kiếm Khí Trảm", "Hỏa Cầu Thuật", "Lôi Điện Phù", "Hộ Thể Cương Khí", "Huyết Kiếm Chú", "Vạn Kiếm Quy Tông")
        val SK_SHORT = arrayOf("KK", "HC", "LĐ", "HT", "HK", "VK")
        val SK_REALM = intArrayOf(0, 1, 2, 3, 4, 6)
        val SK_CD = doubleArrayOf(5.0, 9.0, 12.0, 16.0, 14.0, 25.0)
        val SK_MUL = doubleArrayOf(3.5, 4.0, 7.0, 0.0, 10.0, 25.0)
        val SK_DESC = arrayOf("Chém 3.5 lần sát thương", "4 lần sát thương, thiêu đốt 5 giây", "7 lần sát thương, làm choáng 2.5 giây",
            "Khiên hấp thụ sát thương trong 6 giây", "10 lần sát thương, hồi 30% sinh lực", "Mưa kiếm 25 lần sát thương")

        // ---- hào quang
        val AURA_NAME = arrayOf("Linh Quang", "Thanh Mộc", "Kim Quang", "Xích Viêm", "Hàn Sương", "Tử Điện", "Huyền Thủy", "Tinh Hà", "Thiên Kim")
        val AURA_DESC = arrayOf("Linh khí +10%", "Sinh lực +15%", "Sát thương +15%", "Chí mạng +8%", "Giảm sát thương nhận 15%",
            "Mỗi lần chạm +20%", "Sinh lực +25%", "Linh thạch rơi +25%", "Mọi thứ +20%, chí mạng +5%")
        val A_QPS = doubleArrayOf(0.10, 0.0, 0.0, 0.0, 0.0, 0.0, 0.0, 0.0, 0.20)
        val A_TAP = doubleArrayOf(0.0, 0.0, 0.0, 0.0, 0.0, 0.20, 0.0, 0.0, 0.20)
        val A_ATK = doubleArrayOf(0.0, 0.0, 0.15, 0.0, 0.0, 0.0, 0.0, 0.0, 0.20)
        val A_HP = doubleArrayOf(0.0, 0.15, 0.0, 0.0, 0.0, 0.0, 0.25, 0.0, 0.20)
        val A_CRIT = doubleArrayOf(0.0, 0.0, 0.0, 0.08, 0.0, 0.0, 0.0, 0.0, 0.05)
        val A_DEF = doubleArrayOf(0.0, 0.0, 0.0, 0.0, 0.15, 0.0, 0.0, 0.0, 0.10)
        val A_DROP = doubleArrayOf(0.0, 0.0, 0.0, 0.0, 0.0, 0.0, 0.0, 0.25, 0.25)

        fun baseF(rar: Int, tier: Int): Double = (1.0 + 0.6 * rar) * (1.0 + 0.5 * tier)
    }

    val events = ArrayDeque<Ev>()
    private val rnd = Random(System.nanoTime())

    var qi = 0.0; var stones = 0.0; var stage = 0
    var lm = 0; var cp = 0; var kiem = 0; var dan = 0
    var taps = 0L; var kills = 0

    // trang bị: 0 vũ khí, 1 áo giáp, 2 pháp bảo
    val eqTier = IntArray(3); val eqRar = intArrayOf(-1, -1, -1); val eqEnh = IntArray(3)
    // kỹ năng, hào quang
    val skLv = IntArray(6) { 1 }; val skCd = DoubleArray(6)
    var aura = 0; var autoSk = true
    var shield = 0.0; private var shieldT = 0.0

    // vật phẩm vừa rơi
    var dropName = ""; var dropRar = 0; var dropEquipped = false; var dropSold = 0.0

    // chiến đấu
    var mAlive = false; var mHp = 0.0; var mMax = 1.0; var mAtk = 1.0
    var mKind = 0; var mVar = 0; var mBoss = false; var mElite = false; var mName = ""
    var mStun = 0.0; private var mBurn = 0.0; private var mBurnDps = 0.0; private var burnAcc = 0.0
    var pHp = 50.0; var pDead = 0.0
    private var pCd = 0.5; private var mCd = 1.0; private var mCdMax = 1.4; private var respawn = 0.5

    // thiên kiếp
    var tribT = -1.0
    private var tribWin = false
    private var boltsDone = 0

    fun stageName(s: Int = stage): String = if (s >= DONE) "Phi Thăng" else REALMS[s / 9] + " · Tầng " + (s % 9 + 1)
    fun realm(s: Int = stage): Int = min(s / 9, 8)

    // ---- chỉ số
    fun itemF(s: Int): Double =
        if (eqRar[s] < 0) 0.0 else baseF(eqRar[s], eqTier[s]) * (1.0 + 0.15 * eqEnh[s])
    fun eqBonus(s: Int): Double = (if (s == 2) 0.4 else 0.5) * itemF(s)

    fun need(): Double = 100.0 * 1.28.pow(stage.toDouble())
    fun qps(): Double = (1.0 + 1.5 * lm) * 1.22.pow(stage.toDouble()) * (1.0 + eqBonus(2)) * (1.0 + A_QPS[aura])
    fun tapPow(): Double = (1.0 + cp) * 1.2.pow(stage.toDouble()) * (1.0 + eqBonus(2)) * (1.0 + A_TAP[aura])
    fun atk(): Double = (5.0 + 6.0 * kiem) * 1.15.pow(stage.toDouble()) * (1.0 + eqBonus(0)) * (1.0 + A_ATK[aura])
    fun hpMax(): Double = (50.0 + 40.0 * dan) * 1.15.pow(stage.toDouble()) * (1.0 + eqBonus(1)) * (1.0 + A_HP[aura])
    fun critChance(): Double = 0.12 + A_CRIT[aura]
    fun level(i: Int): Int = when (i) { 0 -> lm; 1 -> cp; 2 -> kiem; else -> dan }
    fun cost(i: Int): Double = when (i) {
        0 -> 15.0 * 1.6.pow(lm.toDouble()); 1 -> 12.0 * 1.55.pow(cp.toDouble())
        2 -> 20.0 * 1.6.pow(kiem.toDouble()); else -> 25.0 * 1.6.pow(dan.toDouble())
    }
    fun effect(i: Int): Double = when (i) { 0 -> qps(); 1 -> tapPow(); 2 -> atk(); else -> hpMax() }
    fun canBreak(): Boolean = stage < DONE && qi >= need() - 1e-6 && tribT < 0
    fun isMajor(): Boolean = stage % 9 == 8
    fun tribChance(): Double = 0.45 + 0.05 * min(dan, 10)

    // ---- cường hóa trang bị
    fun enhCost(s: Int): Double = 40.0 * 1.45.pow(eqEnh[s].toDouble()) * 1.14.pow(stage.toDouble())
    fun enhance(s: Int): Boolean {
        if (eqRar[s] < 0) return false
        val c = enhCost(s)
        if (stones < c) return false
        stones -= c; eqEnh[s]++
        val r = pHp / hpMax(); events.add(Ev(E_BUY, c)); pHp = min(hpMax(), max(pHp, r * hpMax()))
        return true
    }

    // ---- kỹ năng
    fun skUnlocked(i: Int): Boolean = realm() >= SK_REALM[i]
    fun skMulLv(i: Int): Double = 1.0 + 0.25 * (skLv[i] - 1)
    fun skCost(i: Int): Double = 80.0 * (1 + i) * 1.6.pow((skLv[i] - 1).toDouble()) * 1.14.pow(stage.toDouble())
    fun skUpgrade(i: Int): Boolean {
        if (!skUnlocked(i) || skLv[i] >= 30) return false
        val c = skCost(i)
        if (stones < c) return false
        stones -= c; skLv[i]++; events.add(Ev(E_BUY, c)); return true
    }
    fun skReady(i: Int): Boolean =
        skUnlocked(i) && skCd[i] <= 0.0 && tribT < 0 && pDead <= 0.0 && (i == 3 || mAlive)

    private fun hitMon(d: Double, crit: Boolean) {
        if (!mAlive) return
        mHp -= d
        events.add(Ev(E_P_HIT, d, crit))
        if (mHp <= 0) kill()
    }

    fun useSkill(i: Int): Boolean {
        if (!skReady(i)) return false
        skCd[i] = SK_CD[i]
        val lv = skMulLv(i)
        events.add(Ev(E_SKILL, i.toDouble()))
        when (i) {
            0 -> hitMon(atk() * SK_MUL[0] * lv, true)
            1 -> { mBurn = 5.0; mBurnDps = atk() * 0.5 * lv; burnAcc = 0.0; hitMon(atk() * SK_MUL[1] * lv, true) }
            2 -> { mStun = 2.5; hitMon(atk() * SK_MUL[2] * lv, true) }
            3 -> { shield = hpMax() * 0.6 * lv; shieldT = 6.0 }
            4 -> { pHp = min(hpMax(), pHp + hpMax() * 0.3); hitMon(atk() * SK_MUL[4] * lv, true) }
            else -> hitMon(atk() * SK_MUL[5] * lv, true)
        }
        return true
    }

    fun tap(): Double {
        if (tribT >= 0 || stage >= DONE) return 0.0
        val a = tapPow()
        qi = min(qi + a, need()); taps++
        events.add(Ev(E_TAP, a)); return a
    }

    fun tapAttack() {
        if (tribT >= 0 || !mAlive || pDead > 0) return
        val crit = rnd.nextDouble() < critChance()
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
        val rl = realm()
        val pool = POOLS[rl]
        mBoss = kills % 5 == 4
        mElite = !mBoss && rnd.nextDouble() < 0.12
        mKind = pool[rnd.nextInt(pool.size)]
        mVar = min(2, rl / 3)
        val g = 1.16.pow(stage.toDouble())
        val hpM = (if (mBoss) 3.0 else 1.0) * (if (mElite) 2.0 else 1.0)
        val atkM = if (mBoss) 1.5 else if (mElite) 1.3 else 1.0
        mMax = 25.0 * g * K_HP[mKind] * hpM; mHp = mMax
        mAtk = 3.5 * g * K_ATK[mKind] * atkM
        mCdMax = K_CD[mKind]
        mName = (if (mBoss) BOSS[rl] + " " else if (mElite) "Tinh Anh " else "") + NAMES[mKind][mVar]
        mAlive = true; pCd = 0.6; mCd = 1.2; mStun = 0.0; mBurn = 0.0
        events.add(Ev(E_SPAWN))
    }

    private fun rollRarity(): Int {
        val t = if (mBoss) doubleArrayOf(0.06, 0.20, 0.50, 0.85)
                else if (mElite) doubleArrayOf(0.03, 0.12, 0.35, 0.70)
                else doubleArrayOf(0.01, 0.06, 0.20, 0.50)
        val x = rnd.nextDouble()
        return if (x < t[0]) 4 else if (x < t[1]) 3 else if (x < t[2]) 2 else if (x < t[3]) 1 else 0
    }

    private fun rollDrop() {
        val chance = if (mBoss) 1.0 else if (mElite) 0.6 else 0.16
        if (rnd.nextDouble() > chance) return
        val slot = rnd.nextInt(3)
        val rar = rollRarity()
        val tier = max(0, realm() - (if (rnd.nextDouble() < 0.3) 1 else 0))
        val nf = baseF(rar, tier)
        val cf = if (eqRar[slot] < 0) 0.0 else baseF(eqRar[slot], eqTier[slot])
        dropName = RARITY[rar] + " · " + ITEM_NAMES[slot][tier]
        dropRar = rar
        if (nf > cf) {
            eqRar[slot] = rar; eqTier[slot] = tier; dropEquipped = true; dropSold = 0.0
            pHp = min(hpMax(), pHp)
        } else {
            dropEquipped = false
            dropSold = 6.0 * 1.18.pow(stage.toDouble()) * (1.0 + rar)
            stones += dropSold
        }
        events.add(Ev(E_DROP, rar.toDouble(), dropEquipped))
    }

    private fun kill() {
        if (!mAlive) return
        val r = (4.0 + rnd.nextDouble() * 2.0) * 1.18.pow(stage.toDouble()) * (if (mBoss) 4.0 else 1.0) *
                (if (mElite) 2.0 else 1.0) * (1.0 + A_DROP[aura])
        stones += r; kills++; mAlive = false; respawn = 1.0; mBurn = 0.0; mStun = 0.0
        qi = min(qi + need() * 0.04, need())
        pHp = min(hpMax(), pHp + hpMax() * 0.25)
        events.add(Ev(E_M_DIE, r))
        rollDrop()
    }

    private fun autoCast() {
        for (i in 0 until 6) {
            if (!skReady(i)) continue
            if (i == 3 && pHp > hpMax() * 0.7) continue
            useSkill(i)
        }
    }

    fun update(dt: Double, hunting: Boolean) {
        if (stage < DONE && tribT < 0) qi = min(qi + qps() * dt, need())
        for (i in 0 until 6) if (skCd[i] > 0.0) skCd[i] = max(0.0, skCd[i] - dt)
        if (shieldT > 0.0) { shieldT -= dt; if (shieldT <= 0.0) shield = 0.0 }

        if (tribT >= 0) {
            tribT += dt
            while (boltsDone < 3 && tribT >= BOLT_AT[boltsDone]) { events.add(Ev(E_BOLT, boltsDone.toDouble())); boltsDone++ }
            if (tribT >= TRIB_END) {
                tribT = -1.0
                if (tribWin) {
                    val old = realm()
                    qi = 0.0; stage++; pHp = hpMax(); events.add(Ev(E_TRIB_WIN))
                    if (realm() != old) { aura = realm(); pHp = hpMax(); events.add(Ev(E_REALM, realm().toDouble())) }
                }
                else { qi *= 0.6; events.add(Ev(E_TRIB_FAIL)) }
            }
            return
        }
        if (!hunting) return
        if (pDead > 0) { pDead -= dt; if (pDead <= 0) { pHp = hpMax(); if (mAlive) mHp = mMax }; return }
        if (!mAlive) { respawn -= dt; if (respawn <= 0) spawn(); return }

        if (mBurn > 0.0) {
            mBurn -= dt; burnAcc += dt
            if (burnAcc >= 1.0) {
                burnAcc -= 1.0; mHp -= mBurnDps; events.add(Ev(E_BURN, mBurnDps))
                if (mHp <= 0) { kill(); return }
            }
        }
        if (autoSk) { autoCast(); if (!mAlive) return }

        pCd -= dt
        if (mStun > 0.0) mStun -= dt else mCd -= dt
        if (pCd <= 0) {
            pCd = 0.9
            val crit = rnd.nextDouble() < critChance()
            val d = atk() * (0.85 + rnd.nextDouble() * 0.3) * (if (crit) 2.0 else 1.0)
            events.add(Ev(E_P_ATK)); mHp -= d; events.add(Ev(E_P_HIT, d, crit))
            if (mHp <= 0) { kill(); return }
        }
        if (mCd <= 0) {
            mCd = mCdMax
            var d = mAtk * (0.85 + rnd.nextDouble() * 0.3) * (1.0 - A_DEF[aura])
            if (shield > 0.0) { val ab = min(shield, d); shield -= ab; d -= ab }
            events.add(Ev(E_M_ATK))
            if (d > 0.0) pHp -= d
            events.add(Ev(E_M_HIT, d, d <= 0.0))
            if (pHp <= 0) { pHp = 0.0; pDead = 2.2; shield = 0.0; events.add(Ev(E_P_DIE)) }
        }
    }

    // ---- lưu / đọc
    private val sp get() = ctx.getSharedPreferences("tutien", Context.MODE_PRIVATE)
    fun save() {
        val e = sp.edit().putString("qi", qi.toString()).putString("st", stones.toString()).putInt("stage", stage)
            .putInt("lm", lm).putInt("cp", cp).putInt("kiem", kiem).putInt("dan", dan)
            .putLong("taps", taps).putInt("kills", kills).putLong("t", System.currentTimeMillis())
            .putInt("aura", aura).putBoolean("auto", autoSk)
        for (i in 0 until 3) { e.putInt("eqT$i", eqTier[i]); e.putInt("eqR$i", eqRar[i]); e.putInt("eqE$i", eqEnh[i]) }
        for (i in 0 until 6) e.putInt("skL$i", skLv[i])
        e.apply()
    }
    /** Trả về lượng linh khí nhận được lúc không mở app. */
    fun load(): Double {
        val s = sp
        qi = s.getString("qi", "0")!!.toDouble(); stones = s.getString("st", "0")!!.toDouble(); stage = s.getInt("stage", 0)
        lm = s.getInt("lm", 0); cp = s.getInt("cp", 0); kiem = s.getInt("kiem", 0); dan = s.getInt("dan", 0)
        taps = s.getLong("taps", 0); kills = s.getInt("kills", 0)
        for (i in 0 until 3) { eqTier[i] = s.getInt("eqT$i", 0); eqRar[i] = s.getInt("eqR$i", -1); eqEnh[i] = s.getInt("eqE$i", 0) }
        for (i in 0 until 6) skLv[i] = max(1, s.getInt("skL$i", 1))
        autoSk = s.getBoolean("auto", true)
        aura = min(s.getInt("aura", realm()), realm())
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
