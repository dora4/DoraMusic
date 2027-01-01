/**
 * File: CheckInManager.kt
 * 文件：CheckInManager.kt
 * Package: site.doramusic.app.score
 * 包名：site.doramusic.app.score
 * Responsibility: Daily check-in manager: decides eligibility by the system calendar day, computes the note reward from the cumulative-minutes stage base, streak factor and random bonus, and queries today's record and streak length.
 * 职责：每日签到管理器：按系统自然日判定签到资格，结合累计听歌分钟阶段基线、连签系数与随机加成计算音符奖励，并查询今日记录与连签天数。
 * Role: Core logic / engine
 * 角色：核心逻辑 / 引擎
 * Comments: English is the primary comment language; every English comment line is followed by its Simplified Chinese translation.
 * 说明：注释以英文为主，每行英文注释下方均附简体中文对照翻译。
 */
package site.doramusic.app.score

import android.os.Handler
import android.os.Looper
import dora.db.Transaction
import dora.db.builder.QueryBuilder
import dora.db.builder.WhereBuilder
import dora.db.dao.DaoFactory
import dora.db.dao.OrmDao
import dora.util.GlobalContext
import dora.util.LogUtils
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
 * Daily check-in manager.
 * 每日签到管理器。
 *
 * Conventions (consistent with the DoraMusic daily check-in note reward algorithm):
 * 约定（与《朵拉音乐 · 每日签到音符奖励算法》一致）：
 * - The date comes only from system time; [today] uses the calendar day yyyy-MM-dd;
 * - 日期只由系统时间决定，[today] 取自然日 yyyy-MM-dd；
 * - Only one check-in per day; it is persisted to the [CheckIn] table, and a repeat check-in returns the records without rewards;
 * - 一天只能签一次，签过即落 [CheckIn] 表，当日重复签到返回原记录但不发奖；
 * - You can check in even after not listening that day: only the cumulative T matters, not today's listening time;
 * - 当天没听歌也能签：不看当天听了多久，只看累计 T；
 * - base = max(10, min(floor(log10(T+1) * 10), 60)); T=0 still yields 10 notes;
 * - 基线 = max(10, min(floor(log10(T+1) * 10), 60))，T=0 时也得 10 音符；
 * - Streak bonus: base *= f(s) = 1 + 0.08 * min(s, 7), linear growth for days 1-7, capped at +56% on day 7,
 * - 连签加成：基线 *= f(s) = 1 + 0.08 * min(s, 7)，1-7 天线性成长，第 7 天封顶 +56%，
 * The boosted base is then capped by [CAP_BASE_POINTS_WITH_STREAK]; k and stage checks are unaffected by streaks;
 * 加成后基线再按 [CAP_BASE_POINTS_WITH_STREAK] 裁剪；k 与阶段判定不受连签影响；
 * - Random = Rand[0, floor(k * boosted base)], uniform integer over the closed interval;
 * - 随机 = Rand[0, floor(k * 加成后基线)]，闭区间均匀整数；
 * - T is the total persisted listening minutes in SP at check-in time, not sliced by calendar day —
 * - T 为签到瞬间 SP 中已持久化的累计听歌分钟总数，不按自然日切片——
 * Check-ins may be days apart, so T naturally covers every minute actually listened to since the previous check-in;
 * 签到可能隔数天才发生一次，T 自然包含上次签到之后实际听过的全部分钟；
 * - Note granting reuses [PointsManager.addPoints] with source [PointsSource.DAILY_LOGIN];
 * - 音符发放复用 [PointsManager.addPoints]，来源记 [PointsSource.DAILY_LOGIN]；
 * - INSERT and addPoints share one transaction; a crash rolls back everything, so no check-in exists without its notes;
 * - INSERT 与 addPoints 同事务，崩溃整体回滚，不产生「有签到无发音符」；
 * - The UI layer only needs to call [checkInOnResume];
 * - UI层调用 [checkInOnResume]即可；
 * - [checkInOnResume] returns the cached result or null immediately; the real DB query and transaction run on the IO thread,
 * - [checkInOnResume] 立即返回缓存结果或 null，真正的查库与事务在 IO 线程执行，
 * The result returns to the main thread via [CheckInCallback], avoiding transactions started on the UI thread callback
 * 结果经 [CheckInCallback] 回主线程，避免在 UI 线程回调里开启事务触发
 *    SQLiteDatabaseLockedException。
 *
 * Daily check-in manager: decides eligibility by the system calendar day, computes the note reward from the cumulative-minutes stage base, streak factor and random bonus, and queries today's record and streak length.
 * 每日签到管理器：按系统自然日判定签到资格，结合累计听歌分钟阶段基线、连签系数与随机加成计算音符奖励，并查询今日记录与连签天数。
 * Main members: checkInDao, dateFormat, ioExecutor, mainHandler, CAP_BASE_POINTS, MIN_BASE_POINTS, STREAK_CAP_DAYS, STREAK_BONUS_PER_DAY.
 * 主要成员：checkInDao、dateFormat、ioExecutor、mainHandler、CAP_BASE_POINTS、MIN_BASE_POINTS、STREAK_CAP_DAYS、STREAK_BONUS_PER_DAY。
 * Key behavior: Reads or writes persisted preferences; Reads or writes the local ORM/SQLite database.
 * 关键行为：读写本地持久化偏好设置；读写本地 ORM/SQLite 数据库。
 */
object CheckInManager {

    /**
     * check in dao: used by getDao; initialized to DaoFactory.getDao(CheckIn::class.java); type OrmDao<CheckIn>.
     * 检查 in DAO：被 getDao 使用；初始值为 DaoFactory.getDao(CheckIn::class.java)；类型为 OrmDao<CheckIn>。
     */
    private val checkInDao: OrmDao<CheckIn> = DaoFactory.getDao(CheckIn::class.java)

    /**
     * date format: used by format, currentTimeMillis.
     * date 格式化：被 format、currentTimeMillis 使用。
     */
    private val dateFormat = SimpleDateFormat("yyyy-MM-dd", Locale.US)

    /**
     * io executor: used by newSingleThreadExecutor; initialized to Executors.newSingleThreadExecutor().
     * io executor：被 newSingleThreadExecutor 使用；初始值为 Executors.newSingleThreadExecutor()。
     */
    private val ioExecutor = Executors.newSingleThreadExecutor()

    /**
     * main handler: used by getMainLooper; initialized to Handler(Looper.getMainLooper()).
     * main 处理器：被 getMainLooper 使用；初始值为 Handler(Looper.getMainLooper())。
     */
    private val mainHandler = Handler(Looper.getMainLooper())

    /** Capped base: the top stage "Hall" is 60 */
    /** 封顶基线：阶段表「殿堂」为 60 */
    private const val CAP_BASE_POINTS = 60

    /** Base lower bound: 10 notes even when cumulative T=0 */
    /** 基线下限：累计 T=0 时也发 10 音符 */
    private const val MIN_BASE_POINTS = 10

    /** Days counted for the streak bonus: linear growth over days 1-7, capped on day 7 */
    /** 连签纳入加成区间的天数：1-7 天线性成长，第 7 天封顶 */
    private const val STREAK_CAP_DAYS = 7

    /** Daily streak bonus ratio on the base: 0.08 * 7 days = capped at +56% */
    /** 连签每天对基线的加成比例：0.08 * 7 天 = 封顶 +56% */
    private const val STREAK_BONUS_PER_DAY = 0.08

    /** Upper bound of the base after the streak bonus: 60 * 1.56 = 93.6, rounded to 96 for headroom */
    /** 连签加成后的基线上限：60 * 1.56 = 93.6，取 96 留余量 */
    private const val CAP_BASE_POINTS_WITH_STREAK = 96

    /** Upper bound for walking back a check-in streak, preventing infinite loops on corrupt data */
    /** 连续签到回溯上限，防止数据异常时死循环 */
    private const val MAX_STREAK_DAYS = 3650

    /**
     * log base: immutable constant; initialized to 10.0.
     * 日志 base：不可变常量；初始值为 10.0。
     */
    private const val LOG_BASE = 10.0

    /**
     * Check-in result callback; [isNew] true means this call actually granted a reward
     * 签到结果回调；[isNew] 为 true 表示本次调用实际发放了奖励
     * Daily check-in manager: decides eligibility by the system calendar day, computes the note reward from the cumulative-minutes stage base, streak factor and random bonus, and queries today's record and streak length.
     * 每日签到管理器：按系统自然日判定签到资格，结合累计听歌分钟阶段基线、连签系数与随机加成计算音符奖励，并查询今日记录与连签天数。
     * Main members: onCheckIn, onCheckInError.
     * 主要成员：onCheckIn、onCheckInError。
     */
    interface CheckInCallback {

        /**
         * Callback for check in.
         * 检查 in的回调。
         * @param record record (CheckIn)
         * @param record 记录（CheckIn）
         * @param isNew is new (Boolean)
         * @param isNew 判断 new（Boolean）
         */
        fun onCheckIn(record: CheckIn, isNew: Boolean)

        /**
         * Callback for check in error.
         * 检查 in 错误的回调。
         * @param e parameter of type Exception
         * @param e 类型为 Exception 的参数
         */
        fun onCheckInError(e: Exception) {}
    }

    // ---------------- date: system time only ----------------
    // ---------------- 日期：只认系统时间 ----------------

    /**
     * Calendar day of the current system time
     * 当前系统时间对应的自然日
     * @return the resulting string
     * @return 返回string
     */
    fun today(): String = dateFormat.format(Date(System.currentTimeMillis()))

    /**
     * The calendar day [offset] days before the system time, used only for walking back a check-in streak
     * 系统时间往前 [offset] 天的自然日，仅用于回溯连续签到
     * @return the resulting string
     * @return 返回string
     */
    private fun dayOffset(offset: Int): String {
        val cal = Calendar.getInstance()
        cal.add(Calendar.DATE, -offset)
        return dateFormat.format(cal.time)
    }

    /**
     * Cumulative listening minutes T, taken from the total persisted by the playback timer
     * 累计收听分钟数 T，取自播放计时器持久化的总数
     * Notes:
     * 说明：
     * - Reads or writes persisted preferences.
     * - 读写本地持久化偏好设置。
     * @return the resulting long
     * @return 返回长按
     */
    fun getListenedMin(): Long =
        // Reads or writes user preferences for persistence
        // 读写用户偏好设置以持久化配置
        SPUtils.readInteger(GlobalContext.get(), MusicTimer.KEY_TOTAL_PLAY_MINUTES, 0).toLong()

    // ---------------- public entry ----------------
    // ---------------- 对外入口 ----------------

    /**
     * Automatic check-in on cold/warm start (called from MainActivity.onResume).
     * 冷/热启动自动签到（MainActivity.onResume 调用）。
     *
     * Checks the in-memory cache synchronously first: if this process already handled today, return without querying the database again;
     * 先同步查内存缓存：本进程当日已处理过就直接返回，不重复查库；
     * otherwise [checkIn] runs on the IO thread (check duplicates first, compute rewards, insert + grant points in one transaction),
     * 否则在 IO 线程走 [checkIn]（先查重、再算奖、事务内 insert + 发分），
     * The result returns to the main thread via [callback]. Returning null only means work was dispatched to the background,
     * 结果回主线程交给 [callback]。返回 null 仅表示本次已派发到后台执行，
     * Callers may ignore the return value.
     * 调用方无需处理返回值。
     *
     * Notes:
     * 说明：
     * - Wraps risky work in try/catch and degrades instead of throwing.
     * - 用 try/catch 包裹有风险的操作，失败时降级而非抛出异常。
     * - Catches failures so the caller flow keeps running.
     * - 捕获失败，保证调用方流程继续执行。
     * - Branches into 4 conditional paths for the different states.
     * - 根据状态分为 4 个条件分支。
     * @return the resulting pair check in boolean, or null when unavailable
     * @return 返回pair<check in,boolean>，不可用时为 null
     */
    @Synchronized
    fun checkInOnActivityResume(callback: CheckInCallback? = null): Pair<CheckIn, Boolean>? {
        val cached = todayCache
        if (cached != null && cached.first == today()) {
            val record = cached.second
            return if (record != null) {
                // Cache hit: already checked in today, isNew forced false, no duplicate reward prompt
                // 缓存命中，当天已经签到，isNew 强制 false，不再重复发奖提示
                record to false
            } else {
                // The cache marks today as queried with no record, so continue the background flow
                // 缓存标记今天查过且无记录，继续走后台流程
                null
            }
        }
        ioExecutor.execute {
            try {
                val (record, isNew) = checkIn()
                // The cache keeps only the date and check-in record, dropping the transient isNew flag
                // 缓存只保存日期和签到记录，丢弃瞬时的 isNew 标记
                todayCache = today() to record
                if (callback != null) {
                    mainHandler.post { callback.onCheckIn(record, isNew) }
                }
            } catch (e: Exception) {
                // Notify the caller and log the stack so a failed background check-in is traceable
                // 通知调用方并记录堆栈，便于追踪后台签到失败
                LogUtils.e("CheckInManager", "background check-in failed", e)
                if (callback != null) mainHandler.post { callback.onCheckInError(e) }
            }
        }
        return null
    }

    /** Today's check-in result cache: key=date, value=check-in record (null means checked today but not checked in); expires across days */
    /** 当日签到结果缓存：key=日期，value=签到记录（null 代表今日查过但未签到）；跨天自动失效 */
    @Volatile
    private var todayCache: Pair<String, CheckIn?>? = null

    /**
     * Whether today's check-in succeeded, cache checked first
     * 今日是否已签到，优先读取缓存
     * @return true when signed today holds
     * @return 当signed today成立时为 true
     */
    fun hasSignedToday(): Boolean {
        val cached = todayCache
        if (cached != null && cached.first == today()) {
            return cached.second != null
        }
        return queryByPlayDate(today()) != null
    }

    /**
     * Query today's check-in record
     * 查询今日签到记录
     * @return the resulting check in, or null when unavailable
     * @return 返回检查 in，不可用时为 null
     */
    fun getTodayCheckIn(): CheckIn? {
        val cached = todayCache
        if (cached != null && cached.first == today()) {
            return cached.second
        }
        return queryByPlayDate(today())
    }

    /**
     * Consecutive check-in days (including today; if today is unchecked, count back from yesterday)
     * 连续签到天数（含今天；若今天未签到，则从昨天往前计算）
     * @return the resulting int
     * @return 返回int
     */
    fun getStreak(): Int = calculateStreak(today())

    /**
     * All check-in records, newest first
     * 全部签到记录，按时间倒序
     * Notes:
     * 说明：
     * - Reads or writes the local ORM/SQLite database.
     * - 读写本地 ORM/SQLite 数据库。
     * @return the resulting list check in
     * @return 返回list<check in>
     */
    fun getRecords(): List<CheckIn> =
        checkInDao.select(QueryBuilder.create().orderBy("-timestamp"))

    // ---------------- internal implementation ----------------
    // ---------------- 内部实现 ----------------

    /**
     * Check in for today; if already checked in, returns (existing record, false);
     * 当日签到；当日已签返回 (原记录, false)；
     * Throws when the transaction fails and no record exists for the day; the caller decides when to retry.
     * 事务失败且当日无记录时抛异常，由调用方决定重试时机。
     * Order: check duplicates -> compute streak -> compute reward -> insert + grant points in one transaction.
     * 顺序：先查重 -> 再算连签 -> 再算奖 -> 事务内 insert + 发分。
     * Must be called on the IO thread.
     * 必须在 IO 线程调用。
     *
     * Notes:
     * 说明：
     * - Wraps risky work in try/catch and degrades instead of throwing.
     * - 用 try/catch 包裹有风险的操作，失败时降级而非抛出异常。
     * - Catches failures so the caller flow keeps running.
     * - 捕获失败，保证调用方流程继续执行。
     * - Reads or writes the local ORM/SQLite database.
     * - 读写本地 ORM/SQLite 数据库。
     * @return the resulting pair check in boolean
     * @return 返回pair<check in,boolean>
     */
    private fun checkIn(): Pair<CheckIn, Boolean> {
        val date = today()
        // 1. Check duplicates first: if already checked in, return the existing record without granting again or consuming a random roll
        // 1. 先查重：已签直接返回原记录，不重复发奖，也不浪费一次随机
        val exists = queryByPlayDate(date)
        if (exists != null) {
            return exists to false
        }
        // 2. Streak days: calcStreak is called before today's record is persisted and returns the count as of yesterday; +1 gives the day index of this check-in
        // 2. 连签天数：calcStreak 在当日记录落库前调用，返回的是「截至昨日」天数，+1 即本次第几天
        val streak = calculateStreak(date) + 1
        // 3. Compute the reward: T is the cumulative value at check-in time and does not depend on today's listening
        // 3. 再算奖：T 为签到瞬间累计值，与当天是否听歌无关
        val totalMin = getListenedMin()
        val stage = CheckInStage.of(totalMin)
        val base = calculateBaseReward(totalMin, streak)
        val bonus = calculateBonusReward(stage, base)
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
            // The unique date constraint may reject a duplicate insert; re-query before giving up
            // 唯一日期约束可能拒绝重复插入；先重新查询再决定是否上抛
            LogUtils.w("CheckInManager", "insert check-in record failed, checking for existing record", e)
            val again = queryByPlayDate(date)
            if (again != null) return again to false
            throw e
        }
        return record to true
    }

    /**
     * Streak factor f(s) = 1 + 0.08 * min(s, 7).
     * 连签系数 f(s) = 1 + 0.08 * min(s, 7)。
     * s <= 0 is treated as 1 day, keeping the factor >= 1.0.
     * s <= 0 时按 1 天处理，保证系数恒 >= 1.0。
     *
     * @param streak streak (Int)
     * @param streak 连续（Int）
     * @return the resulting double
     * @return 返回双击
     */
    private fun streakFactor(streak: Int): Double {
        val days = max(1, streak)
        return 1.0 + STREAK_BONUS_PER_DAY * min(days, STREAK_CAP_DAYS)
    }

    /**
     * base = min( floor( max(10, min(floor(log10(T+1)*10), 60)) * f(s) ), 96 ).
     * 基线 = min( floor( max(10, min(floor(log10(T+1)*10), 60)) * f(s) ), 96 )。
     * At T=0, floor(log10(1)*10)=0 is first raised to 10 by the lower bound, then multiplied by the streak factor.
     * T=0 时 floor(log10(1)*10)=0，先被下限抬到 10，再乘连签系数。
     *
     * @param totalMin total min (Long)
     * @param totalMin 总计最小（Long）
     * @param streak streak (Int)
     * @param streak 连续（Int）
     * @return the resulting int
     * @return 返回int
     */
    private fun calculateBaseReward(totalMin: Long, streak: Int): Int {
        val raw = floor(log10((totalMin + 1).toDouble()) * LOG_BASE).toInt()
        val base0 = min(max(raw, MIN_BASE_POINTS), CAP_BASE_POINTS)
        return min(floor(base0 * streakFactor(streak)).toInt(), CAP_BASE_POINTS_WITH_STREAK)
    }

    /**
     * Random bonus = Rand[0, floor(k * base)], uniform integer over the closed interval.
     * 随机加成 = Rand[0, floor(k * base)]，闭区间均匀整数。
     * Always 0 when base <= 0 or floor(k * base) <= 0 (defensive; normally base >= 10).
     * base <= 0 或 floor(k * base) <= 0 时恒为 0（防御性，正常流程 base >= 10）。
     *
     * @param stage stage (CheckInStage)
     * @param stage stage 参数（类型 CheckInStage）
     * @return the resulting int
     * @return 返回int
     */
    private fun calculateBonusReward(stage: CheckInStage, base: Int): Int {
        if (base <= 0) return 0
        val maxBonus = floor(stage.kMax * base).toInt()
        if (maxBonus <= 0) return 0
        return Random.nextInt(maxBonus + 1)
    }

    /**
     * Streak: count back from today if today is checked in, otherwise from yesterday.
     * 连续签到：今日已签则从今日回溯，否则从昨日回溯。
     * Note that today's record is not persisted yet, so the result is the streak as of yesterday;
     * 注意此时当日记录尚未落库，结果即「截至昨日」的连续天数；
     * The caller must add 1 to get "which day of this streak".
     * 调用方需 +1 才是「本次第几天」。
     *
     * @param today today (String)
     * @param today today 参数（类型 String）
     * @return the resulting int
     * @return 返回int
     */
    private fun calculateStreak(today: String): Int {
        val startOffset = if (queryByPlayDate(today) != null) 0 else 1
        var days = 0
        while (queryByPlayDate(dayOffset(startOffset + days)) != null) {
            days++
            if (days >= MAX_STREAK_DAYS) break
        }
        return days
    }

    /**
     * Detail json built with a JSON library, avoiding invalid json from Double concatenation under some locales
     * 使用 JSON 库构造详情 JSON，避免某些语言环境下 Double 拼接产生非法 JSON
     * Notes:
     * 说明：
     * - Parses or builds JSON payloads.
     * - 解析或构造 JSON 数据。
     * @param k parameter of type Double
     * @param k 类型为 Double 的参数
     * @param cap cap (Int)
     * @param cap cap 参数（类型 Int）
     * @param streak streak (Int)
     * @param streak 连续（Int）
     * @param factor factor (Double)
     * @param factor factor 参数（类型 Double）
     * @return the resulting string
     * @return 返回string
     */
    private fun buildExtra(k: Double, cap: Int, streak: Int, factor: Double): String =
        JSONObject()
            .put("k", k)
            .put("cap", cap)
            .put("streak", streak)
            .put("streakFactor", factor)
            .toString()

    /**
     * Queries by date.
     * 查询按 date。
     * Notes:
     * 说明：
     * - Reads or writes the local ORM/SQLite database.
     * - 读写本地 ORM/SQLite 数据库。
     * @param date date (String)
     * @param date date 参数（类型 String）
     * @return the resulting check in, or null when unavailable
     * @return 返回检查 in，不可用时为 null
     */
    private fun queryByPlayDate(date: String): CheckIn? =
        checkInDao.selectOne(WhereBuilder.create().addWhereEqualTo("check_in_date", date))
}