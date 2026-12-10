package site.doramusic.app.score

import android.os.Handler
import android.os.Looper
import dora.db.Transaction
import dora.db.builder.QueryBuilder
import dora.db.builder.WhereBuilder
import dora.db.dao.DaoFactory
import dora.db.dao.OrmDao
import dora.util.GlobalContext
import dora.util.SPUtils
import org.json.JSONObject
import site.doramusic.app.util.MusicTimer
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.concurrent.Executors
import kotlin.math.floor
import kotlin.math.log10
import kotlin.math.max
import kotlin.math.min
import kotlin.random.Random

/**
 * 每日签到管理器。
 *
 * 约定（与《朵拉音乐 · 每日签到音符奖励算法》一致）：
 *  - 日期只由系统时间决定，[today] 取自然日 yyyy-MM-dd；
 *  - 一天只能签一次，签过即落 [CheckIn] 表，当日重复签到返回原记录但不发奖；
 *  - 当天没听歌也能签：不看当天听了多久，只看累计 T；
 *  - 基线 = max(10, min(floor(log10(T+1) * 10), 60))，T=0 时也得 10 音符；
 *  - 连签加成：基线 *= f(s) = 1 + 0.08 * min(s, 7)，1-7 天线性成长，第 7 天封顶 +56%，
 *    加成后基线再按 [CAP_BASE_POINTS_WITH_STREAK] 裁剪；k 与阶段判定不受连签影响；
 *  - 随机 = Rand[0, floor(k * 加成后基线)]，闭区间均匀整数；
 *  - T 为签到瞬间 SP 中已持久化的累计听歌分钟总数，不按自然日切片——
 *    签到可能隔数天才发生一次，T 自然包含上次签到之后实际听过的全部分钟；
 *  - 音符发放复用 [PointsManager.addPoints]，来源记 [PointsSource.DAILY_LOGIN]；
 *  - INSERT 与 addPoints 同事务，崩溃整体回滚，不产生「有签到无发音符」；
 *  - UI层调用 [checkInOnResume]即可；
 *  - [checkInOnResume] 立即返回缓存结果或 null，真正的查库与事务在 IO 线程执行，
 *    结果经 [CheckInCallback] 回主线程，避免在 UI 线程回调里开启事务触发
 *    SQLiteDatabaseLockedException。
 */
object CheckInManager {

    private val checkInDao: OrmDao<CheckIn> = DaoFactory.getDao(CheckIn::class.java)
    private val dateFormat = SimpleDateFormat("yyyy-MM-dd", Locale.US)
    private val ioExecutor = Executors.newSingleThreadExecutor()
    private val mainHandler = Handler(Looper.getMainLooper())

    /** 封顶基线：阶段表「殿堂」为 60 */
    private const val CAP_BASE_POINTS = 60

    /** 基线下限：累计 T=0 时也发 10 音符 */
    private const val MIN_BASE_POINTS = 10

    /** 连签纳入加成区间的天数：1-7 天线性成长，第 7 天封顶 */
    private const val STREAK_CAP_DAYS = 7

    /** 连签每天对基线的加成比例：0.08 * 7 天 = 封顶 +56% */
    private const val STREAK_BONUS_PER_DAY = 0.08

    /** 连签加成后的基线上限：60 * 1.56 = 93.6，取 96 留余量 */
    private const val CAP_BASE_POINTS_WITH_STREAK = 96

    /** 连续签到回溯上限，防止数据异常时死循环 */
    private const val MAX_STREAK_DAYS = 3650

    private const val LOG_BASE = 10.0

    /** 签到结果回调；[isNew] 为 true 表示本次真的发了奖 */
    interface CheckInCallback {

        fun onCheckIn(record: CheckIn, isNew: Boolean)

        fun onCheckInError(e: Exception) {}
    }

    // ---------------- 日期：只认系统时间 ----------------

    /** 当前系统时间的自然日 */
    fun today(): String = dateFormat.format(Date(System.currentTimeMillis()))

    /** 系统时间前 [offset] 天的自然日，仅用于连续签到回溯 */
    private fun dayOffset(offset: Int): String {
        val cal = Calendar.getInstance()
        cal.add(Calendar.DATE, -offset)
        return dateFormat.format(cal.time)
    }

    /** 累计听歌分钟 T，取自播放计时器持久化的总分钟数 */
    fun getListenedMin(): Long =
        SPUtils.readInteger(GlobalContext.get(), MusicTimer.KEY_TOTAL_PLAY_MINUTES, 0).toLong()

    // ---------------- 对外入口 ----------------

    /**
     * 冷/热启动自动签到（MainActivity.onResume 调用）。
     *
     * 先同步查内存缓存：本进程当日已处理过就直接返回，不重复查库；
     * 否则在 IO 线程走 [checkIn]（先查重、再算奖、事务内 insert + 发分），
     * 结果回主线程交给 [callback]。返回 null 仅表示本次已派发到后台执行，
     * 调用方无需处理返回值。
     */
    @Synchronized
    fun checkInOnResume(callback: CheckInCallback? = null): Pair<CheckIn, Boolean>? {
        val cached = todayCache
        if (cached != null && cached.first == today()) {
            val record = cached.second
            return if (record != null) {
                // 缓存命中，当天已经签到，isNew 强制 false，不再重复发奖提示
                record to false
            } else {
                // 缓存标记今天查过且无记录，继续走后台流程
                null
            }
        }
        ioExecutor.execute {
            try {
                val (record, isNew) = checkIn()
                // 缓存只保存日期和签到记录，丢弃瞬时的 isNew 标记
                todayCache = today() to record
                if (callback != null) {
                    mainHandler.post { callback.onCheckIn(record, isNew) }
                }
            } catch (e: Exception) {
                if (callback != null) mainHandler.post { callback.onCheckInError(e) }
            }
        }
        return null
    }

    /** 当日签到结果缓存：key=日期，value=签到记录（null 代表今日查过但未签到）；跨天自动失效 */
    @Volatile
    private var todayCache: Pair<String, CheckIn?>? = null

    /** 当日是否已签到成功，优先读缓存 */
    fun hasSignedToday(): Boolean {
        val cached = todayCache
        if (cached != null && cached.first == today()) {
            return cached.second != null
        }
        return queryByDate(today()) != null
    }

    /** 查当日签到记录 */
    fun getTodayCheckIn(): CheckIn? {
        val cached = todayCache
        if (cached != null && cached.first == today()) {
            return cached.second
        }
        return queryByDate(today())
    }

    /** 连续签到天数（含今日，今日未签则从昨天往前算） */
    fun getStreak(): Int = calcStreak(today())

    /** 全部签到记录，按时间倒序 */
    fun getRecords(): List<CheckIn> =
        checkInDao.select(QueryBuilder.create().orderBy("-timestamp"))

    // ---------------- 内部实现 ----------------

    /**
     * 当日签到；当日已签返回 (原记录, false)；
     * 事务失败且当日无记录时抛异常，由调用方决定重试时机。
     * 顺序：先查重 -> 再算连签 -> 再算奖 -> 事务内 insert + 发分。
     * 必须在 IO 线程调用。
     */
    private fun checkIn(): Pair<CheckIn, Boolean> {
        val date = today()
        // 1. 先查重：已签直接返回原记录，不重复发奖，也不浪费一次随机
        val exists = queryByDate(date)
        if (exists != null) {
            return exists to false
        }
        // 2. 连签天数：calcStreak 在当日记录落库前调用，返回的是「截至昨日」天数，+1 即本次第几天
        val streak = calcStreak(date) + 1
        // 3. 再算奖：T 为签到瞬间累计值，与当天是否听歌无关
        val totalMin = getListenedMin()
        val stage = CheckInStage.of(totalMin)
        val base = calcBase(totalMin, streak)
        val bonus = calcBonus(stage, base)
        val reward = base + bonus
        val record = CheckIn(
            checkInDate = date,
            timestamp = System.currentTimeMillis(),
            stage = stage.desc,
            listenedMin = totalMin,
            basePoints = base,
            bonusPoints = bonus,
            totalPoints = reward,
            streakDays = streak,
            extra = buildExtra(stage.kMax, CAP_BASE_POINTS, streak, streakFactor(streak))
        )
        try {
            Transaction.execute {
                checkInDao.insert(record)
                PointsManager.addPoints(PointsSource.DAILY_LOGIN.desc, reward, date)
            }
        } catch (e: Exception) {
            val again = queryByDate(date)
            if (again != null) return again to false
            throw e
        }
        return record to true
    }

    /**
     * 连签系数 f(s) = 1 + 0.08 * min(s, 7)。
     * s <= 0 时按 1 天处理，保证系数恒 >= 1.0。
     */
    private fun streakFactor(streak: Int): Double {
        val days = max(1, streak)
        return 1.0 + STREAK_BONUS_PER_DAY * min(days, STREAK_CAP_DAYS)
    }

    /**
     * 基线 = min( floor( max(10, min(floor(log10(T+1)*10), 60)) * f(s) ), 96 )。
     * T=0 时 floor(log10(1)*10)=0，先被下限抬到 10，再乘连签系数。
     */
    private fun calcBase(totalMin: Long, streak: Int): Int {
        val raw = floor(log10((totalMin + 1).toDouble()) * LOG_BASE).toInt()
        val base0 = min(max(raw, MIN_BASE_POINTS), CAP_BASE_POINTS)
        return min(floor(base0 * streakFactor(streak)).toInt(), CAP_BASE_POINTS_WITH_STREAK)
    }

    /**
     * 随机加成 = Rand[0, floor(k * base)]，闭区间均匀整数。
     * base <= 0 或 floor(k * base) <= 0 时恒为 0（防御性，正常流程 base >= 10）。
     */
    private fun calcBonus(stage: CheckInStage, base: Int): Int {
        if (base <= 0) return 0
        val maxBonus = floor(stage.kMax * base).toInt()
        if (maxBonus <= 0) return 0
        return Random.nextInt(maxBonus + 1)
    }

    /**
     * 连续签到：今日已签则从今日回溯，否则从昨日回溯。
     * 注意此时当日记录尚未落库，结果即「截至昨日」的连续天数；
     * 调用方需 +1 才是「本次第几天」。
     */
    private fun calcStreak(today: String): Int {
        val startOffset = if (queryByDate(today) != null) 0 else 1
        var days = 0
        while (queryByDate(dayOffset(startOffset + days)) != null) {
            days++
            if (days >= MAX_STREAK_DAYS) break
        }
        return days
    }

    /** 明细 json，用 JSON 库构造，避免 Locale 下 Double 拼接出非法 json */
    private fun buildExtra(k: Double, cap: Int, streak: Int, factor: Double): String =
        JSONObject()
            .put("k", k)
            .put("cap", cap)
            .put("streak", streak)
            .put("streakFactor", factor)
            .toString()

    private fun queryByDate(date: String): CheckIn? =
        checkInDao.selectOne(WhereBuilder.create().addWhereEqualTo("check_in_date", date))
}