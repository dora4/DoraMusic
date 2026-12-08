package site.doramusic.app.score

import dora.db.builder.QueryBuilder
import dora.db.builder.WhereBuilder
import dora.db.dao.DaoFactory
import dora.db.dao.OrmDao
import dora.util.GlobalContext
import dora.util.SPUtils
import site.doramusic.app.util.MusicTimer
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import kotlin.math.floor
import kotlin.math.log10
import kotlin.math.max
import kotlin.math.min

/**
 * 每日签到管理器。
 *
 * 约定（与《朵拉音乐签到音符数值表》一致）：
 *  - 日期只由系统时间决定，[today] 取自然日 yyyy-MM-dd；
 *  - 一天只能签一次，签过即落 [CheckIn] 表，当日重复签到返回原记录且不发奖；
 *  - 获得音符才算签到成功；0 音符不落库、不提示，当天听满后可自动补签；
 *  - 音符发放复用 [PointsManager.addPoints]，来源记 [PointsSource.DAILY_LOGIN]；
 *  - 基线 = max(1, min(floor(log10(T+1) * 10), 封顶))，随机 = Rand(0, k * 基线)；
 *  - T（累计听歌分钟）取自播放器持久化在 SP 中的 [MusicTimer.KEY_TOTAL_PLAY_MINUTES]，签到时把当时的 T 快照
 *  进 [CheckIn.listenedMin]。
 */
object CheckInManager {

    private val checkInDao: OrmDao<CheckIn> = DaoFactory.getDao(CheckIn::class.java)
    private val dateFormat = SimpleDateFormat("yyyy-MM-dd", Locale.US)

    /** 初始基线：T=0 时也保底 1 音符，避免签到成功却拿到 0 分 */
    private const val MIN_BASE_POINTS = 1

    /** 封顶基线：数值表阶段表「殿堂」为 60；若以参数区 100 为准，改成 100 即可 */
    private const val CAP_BASE_POINTS = 60

    /** 每音符所需听歌分钟：1 分钟 = 1 音符。只影响换算比例，不控制签到门槛 */
    private const val MIN_PER_NOTE = 1L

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

    /** 启动即自动签到；返回 null 表示今日尚未获得音符（不算签到成功） */
    @Synchronized
    fun checkInOnLaunch(): Pair<CheckIn, Boolean>? {
        if (autoSigned) {
            val r = getTodayCheckIn()
            if (r != null) return r to false
            autoSigned = false
        }
        val result = checkIn()
        // 没发到分就不置位，允许当天听满后自动补签
        autoSigned = result != null
        return result
    }

    @Volatile
    private var autoSigned: Boolean = false

    /** 当日签到；当日已签返回 (原记录, false)；今日尚无可发音符返回 null（不落库） */
    private fun checkIn(): Pair<CheckIn, Boolean>? {
        val date = today()                       // 系统时间定日，无参数
        val listenedMin = getListenedMin()
        val stage = CheckInStage.of(listenedMin)
        val base = calcBase(listenedMin)
        val bonus = if (base > 0) {
            (0..(stage.kMax * base).toInt()).random()
        } else 0
        val reward = base + bonus

        val exists = queryByDate(date)
        if (exists != null) {
            return exists to false              // 当日已签，直接返回，不重复发奖
        }
        // 获得音符才算签到成功：0 音符不落库，留待当天听满后补签
        if (reward <= 0) {
            return null
        }

        val record = CheckIn(
            checkInDate = date,
            timestamp = System.currentTimeMillis(),
            stage = stage.desc,
            listenedMin = listenedMin,
            basePoints = base,
            bonusPoints = bonus,
            totalPoints = reward,
            streakDays = calcStreak(date),
            extra = """{"k":${stage.kMax},"cap":$CAP_BASE_POINTS}"""
        )
        try {
            checkInDao.insert(record)
        } catch (e: Exception) {
            val again = queryByDate(date)
            if (again != null) return again to false
            throw e
        }
        PointsManager.addPoints(PointsSource.DAILY_LOGIN.desc, reward, date)
        return record to true
    }

    /** 当日是否已签到成功 */
    fun hasSignedToday(): Boolean = queryByDate(today()) != null

    /** 查当日签到记录 */
    fun getTodayCheckIn(): CheckIn? = queryByDate(today())

    /** 连续签到天数（含今日，今日未签则从昨天往前算） */
    fun getStreak(): Int = calcStreak(today())

    /** 全部签到记录，按时间倒序 */
    fun getRecords(): List<CheckIn> =
        checkInDao.select(QueryBuilder.create().orderBy("-timestamp"))

    private fun queryByDate(date: String): CheckIn? =
        checkInDao.selectOne(WhereBuilder.create().addWhereEqualTo("check_in_date", date))

    /** 基线 = max(保底, min(floor(log10(T+1) * 10), 封顶)) */
    private fun calcBase(listenedMin: Long): Int {
        val t = listenedMin / MIN_PER_NOTE
        val raw = floor(log10((t + 1).toDouble()) * LOG_BASE).toInt()
        return max(MIN_BASE_POINTS, min(raw, CAP_BASE_POINTS))
    }

    /** 连续签到：今日已签则从今日回溯，否则从昨日回溯 */
    private fun calcStreak(today: String): Int {
        var days = 0
        val startOffset = if (queryByDate(today) != null) 0 else 1
        while (queryByDate(dayOffset(startOffset + days)) != null) {
            days++
            if (days > 3650) break
        }
        return days
    }

    private const val LOG_BASE = 10.0
}