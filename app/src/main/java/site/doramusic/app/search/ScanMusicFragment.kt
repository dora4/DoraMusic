/**
 * File: ScanMusicFragment.kt
 * 文件：ScanMusicFragment.kt
 * Package: site.doramusic.app.search
 * 包名：site.doramusic.app.search
 * Responsibility: Local song search and batch selection page: requests storage/media permissions, scans local audio, filters by keyword, supports select-all/invert and caps the selection count before batch-inserting into the library.
 * 职责：本地歌曲搜索与批量选择页：申请存储/媒体权限、扫描本地音频、按关键字过滤、全选/反选并限制最大选择数后批量写入曲库。
 * Role: UI page (Fragment)
 * 角色：页面（Fragment）
 * Comments: English is the primary comment language; every English comment line is followed by its Simplified Chinese translation.
 * 说明：注释以英文为主，每行英文注释下方均附简体中文对照翻译。
 */
package site.doramusic.app.search

import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.text.Editable
import android.text.TextWatcher
import android.view.View
import android.widget.EditText
import android.widget.TextView
import androidx.core.content.ContextCompat
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import dora.BaseFragment
import dora.brvah.decoration.DividerItemDecoration
import dora.db.dao.DaoFactory
import dora.util.IntentUtils
import dora.util.LogUtils
import dora.util.PermissionHelper
import dora.util.RxBus
import dora.widget.DoraRadarView
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import site.doramusic.app.R
import site.doramusic.app.achievement.AchHelper
import site.doramusic.app.conf.AppConfig
import site.doramusic.app.databinding.FragmentScanMusicBinding
import site.doramusic.app.db.Music
import site.doramusic.app.event.RefreshHomeItemEvent
import site.doramusic.app.media.MusicScanner
import site.doramusic.app.track.EventType
import site.doramusic.app.track.TrackAnalysis
import site.doramusic.app.util.ThemeSelector
import java.util.Locale

/**
 * Local song search / batch selection page.
 * 本地歌曲搜索 / 批量选择页面。
 *
 * Local song search and batch selection page: requests storage/media permissions, scans local audio, filters by keyword, supports select-all/invert and caps the selection count before batch-inserting into the library.
 * 本地歌曲搜索与批量选择页：申请存储/媒体权限、扫描本地音频、按关键字过滤、全选/反选并限制最大选择数后批量写入曲库。
 * Main members: MAX_SELECT_COUNT, radarView, etSearch, tvStatus, tvSelected, tvAdd, tvSelectAll, recyclerView.
 * 主要成员：MAX_SELECT_COUNT、radarView、etSearch、tvStatus、tvSelected、tvAdd、tvSelectAll、recyclerView。
 * Key behavior: Updates views or list rendering; Checks or requests Android runtime permissions.
 * 关键行为：更新视图或列表渲染；检查或申请 Android 运行时权限。
 */
class ScanMusicFragment : BaseFragment<FragmentScanMusicBinding>() {

    /**
     * Companion object — UI page (Fragment).
     * 伴生对象 — 页面（Fragment）。
     * Local song search and batch selection page: requests storage/media permissions, scans local audio, filters by keyword, supports select-all/invert and caps the selection count before batch-inserting into the library.
     * 本地歌曲搜索与批量选择页：申请存储/媒体权限、扫描本地音频、按关键字过滤、全选/反选并限制最大选择数后批量写入曲库。
     * Main members: MAX_SELECT_COUNT.
     * 主要成员：MAX_SELECT_COUNT。
     */
    companion object {

        /**
         * Maximum selectable count.
         * 最大选择数量。
         */
        private const val MAX_SELECT_COUNT = AppConfig.MUSIC_LIST_MAX_LIST
    }

    /**
     * radar view: type DoraRadarView.
     * radar 视图：类型为 DoraRadarView。
     */
    private lateinit var radarView: DoraRadarView

    /**
     * et search: type EditText.
     * et 搜索：类型为 EditText。
     */
    private lateinit var etSearch: EditText

    /**
     * tv status: type TextView.
     * tv 状态：类型为 TextView。
     */
    private lateinit var tvStatus: TextView

    /**
     * tv selected: type TextView.
     * tv 选中的：类型为 TextView。
     */
    private lateinit var tvSelected: TextView

    /**
     * tv add: type TextView.
     * tv add：类型为 TextView。
     */
    private lateinit var tvAdd: TextView

    /**
     * tv select all: type TextView.
     * tv 选择全部：类型为 TextView。
     */
    private lateinit var tvSelectAll: TextView

    /**
     * recycler view: type RecyclerView.
     * recycler 视图：类型为 RecyclerView。
     */
    private lateinit var recyclerView: RecyclerView
    
    /**
     * adapter: type MusicResultAdapter.
     * 适配器：类型为 MusicResultAdapter。
     */
    private lateinit var adapter: MusicResultAdapter

    /**
     * All songs scanned by MusicScanner.
     * MusicScanner 扫描出来的全部歌曲。
     */
    private val allSongs = mutableListOf<Music>()

    /**
     * Current search results.
     * 当前搜索结果。
     */
    private val displaySongs = mutableListOf<Music>()

    /**
     * Currently selected songs.
     * 当前选中的歌曲。
     *
     * Note:
     * 注意：
     * * The scanned Music rows are not inserted into the database yet,
     * 扫描出来的 Music 尚未插入数据库，
     * * Therefore Music.id must not be used as the unique key.
     * 因此不能使用 Music.id 作为唯一 Key。
     * * Uses data, i.e. the absolute path of the song file, as the key.
     * 使用 data，也就是歌曲文件绝对路径作为 Key。
     */
    private val selectedSongs = LinkedHashMap<String, Music>()

    /**
     * helper: used by with, hasPermission; type PermissionHelper.
     * 辅助类：被 with、hasPermission 使用；类型为 PermissionHelper。
     */
    private lateinit var helper: PermissionHelper

    /**
     * Returns layout ID.
     * 返回布局 ID。
     * @return the resulting int
     * @return 返回int
     */
    override fun getLayoutId(): Int {
        return R.layout.fragment_scan_music
    }

    /**
     * Initializes data.
     * 初始化数据。
     * Notes:
     * 说明：
     * - Checks or requests Android runtime permissions.
     * - 检查或申请 Android 运行时权限。
     * @param savedInstanceState saved instance state (Bundle?)
     * @param savedInstanceState 已保存实例状态（Bundle?）
     * @param binding binding (FragmentScanMusicBinding)
     * @param binding 绑定（FragmentScanMusicBinding）
     * @return the resulting fun
     * @return 返回函数
     */
    override fun initData(
        savedInstanceState: Bundle?,
        binding: FragmentScanMusicBinding
    ) {
        helper = PermissionHelper.with(this)
            .prepare(
                PermissionHelper.Permission.READ_MEDIA_AUDIO,
                PermissionHelper.Permission.READ_EXTERNAL_STORAGE,
                PermissionHelper.Permission.WRITE_EXTERNAL_STORAGE
            )
        initViews(binding)
        initializeListeners()
        requestMusicStoragePermission()
    }

    /**
     * Callback for resume.
     * 恢复的回调。
     * Notes:
     * 说明：
     * - Checks or requests Android runtime permissions.
     * - 检查或申请 Android 运行时权限。
     * @return the resulting fun
     * @return 返回函数
     */
    override fun onResume() {
        super.onResume()
        if (!isAdded) return
        // Android 11+: returning from system settings re-checks permissions and scans automatically
        // Android11+ 从系统设置页返回，自动校验权限并扫描
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R
            && PermissionHelper.hasStoragePermission(requireActivity())
        ) {
            startMusicScan()
        }
    }

    /**
     * Request local music read permission.
     * 请求本地音乐读取权限。
     *
     * Android 13+：
     *     READ_MEDIA_AUDIO
     *
     * Android 11 ~ Android12：
     * MANAGE_EXTERNAL_STORAGE (all-files access, can only be granted via system settings)
     * MANAGE_EXTERNAL_STORAGE（全部文件访问，只能跳系统设置）
     *
     * Android 10 and below:
     * Android 10 及以下：
     *     READ_EXTERNAL_STORAGE
     *
     * Notes:
     * 说明：
     * - Navigates to another component or binds a system service.
     * - 跳转到其他组件或绑定系统服务。
     * - Talks to the system or other components via Intent or broadcast.
     * - 通过 Intent 或广播与系统及其他组件通信。
     * - Checks or requests Android runtime permissions.
     * - 检查或申请 Android 运行时权限。
     * - Branches into 10 conditional paths for the different states.
     * - 根据状态分为 10 个条件分支。
     * @return the resulting fun
     * @return 返回函数
     */
    private fun requestMusicStoragePermission() {
        if (!isAdded) {
            return
        }
        when {
//            Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU -> {
//                val audioPerm = PermissionHelper.Permission.READ_MEDIA_AUDIO
//                if (helper.hasPermission(requireActivity(), audioPerm)) {
//                    startMusicScan()
//                    return
//                }
//                helper.relativePermissions(audioPerm)
//                    .request { grantedResult ->
//                        if (!isAdded) return@request
//                        if (grantedResult) {
//                            startMusicScan()
//                        } else {
//                            if (!shouldShowRequestPermissionRationale(android.Manifest.permission.READ_MEDIA_AUDIO)) {
//                                tvStatus.text = getString(R.string.no_read_music_permission)
//                                gotoAppSetting()
//                            } else {
//                                tvStatus.text = getString(R.string.no_read_music_permission)
//                            }
//                        }
//                    }
//            }
            Build.VERSION.SDK_INT >= Build.VERSION_CODES.R -> {
                // Android11 ~ Android12
                if (PermissionHelper.hasStoragePermission(requireActivity())) {
                    startMusicScan()
                    return
                }
                tvStatus.text = getString(R.string.storage_permission_prompt)
                startActivity(
                    IntentUtils.getRequestStoragePermissionIntent(
                        requireActivity().packageName
                    )
                )
            }
            else -> {
                // Android 10 and below
                // Android10及以下
                val readStorage = PermissionHelper.Permission.READ_EXTERNAL_STORAGE
                val writeStorage = PermissionHelper.Permission.WRITE_EXTERNAL_STORAGE
                if (helper.hasPermission(requireActivity(), readStorage)) {
                    startMusicScan()
                    return
                }
                helper.permissions(readStorage, writeStorage)
                    .request { grantedResult ->
                        if (!isAdded) return@request
                        if (grantedResult) {
                            startMusicScan()
                        } else {
                            if (!shouldShowRequestPermissionRationale(android.Manifest.permission.READ_EXTERNAL_STORAGE)) {
                                tvStatus.text = getString(R.string.storage_permission_prompt)
                                gotoAppSetting()
                            } else {
                                tvStatus.text = getString(R.string.storage_permission_prompt)
                            }
                        }
                    }
            }
        }
    }

    /**
     * Open the app details settings page for permanently denied permissions.
     * 跳转应用详情设置页，用于权限永久拒绝场景。
     *
     * Notes:
     * 说明：
     * - Navigates to another component or binds a system service.
     * - 跳转到其他组件或绑定系统服务。
     * - Talks to the system or other components via Intent or broadcast.
     * - 通过 Intent 或广播与系统及其他组件通信。
     * @return the resulting fun
     * @return 返回函数
     */
    private fun gotoAppSetting() {
        val intent = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
            data = Uri.fromParts("package", requireActivity().packageName, null)
        }
        startActivity(intent)
    }

    /**
     * Initializes views.
     * 初始化 View。
     *
     * @param binding binding (FragmentScanMusicBinding)
     * @param binding 绑定（FragmentScanMusicBinding）
     * @return the resulting fun
     * @return 返回函数
     */
    private fun initViews(binding: FragmentScanMusicBinding) {
        radarView = binding.radarView
        etSearch = binding.etSearch
        tvStatus = binding.tvStatus
        tvSelected = binding.tvSelected
        tvAdd = binding.tvAdd
        recyclerView = binding.recyclerView
        tvSelectAll = binding.tvSelectAll
        adapter = MusicResultAdapter(
            list = displaySongs,
            selectedIds = selectedSongs.keys,
            listener = object :
                MusicResultAdapter.Listener {
                override fun onChecked(song: Music) {
                    toggleSong(song)
                }
            }
        )
        recyclerView.layoutManager =
            LinearLayoutManager(requireContext())
        recyclerView.addItemDecoration(DividerItemDecoration(requireContext(),
            DividerItemDecoration.VERTICAL))
        recyclerView.adapter = adapter
        radarView.setRadarColor(
            ThemeSelector.getThemeColor(
                requireContext()
            )
        )
        radarView.setCenterText(ContextCompat.getString(requireContext(), R.string.scan))
        updateSelectedUI()
    }

    /**
     * Initializes listeners.
     * 初始化监听器。
     *
     * Notes:
     * 说明：
     * - Runs through coroutines/dispatchers to stay off the main thread.
     * - 通过协程/调度器执行，避免占用主线程。
     * @return the resulting fun
     * @return 返回函数
     */
    private fun initializeListeners() {
        /**
         * Select all / deselect the current list.
         * 全选 / 取消当前列表。
         */
        tvSelectAll.setOnClickListener {
            selectAllSongs()
        }
        /**
         * Rescan.
         * 重新扫描。
         */
        mBinding.btnScan.setOnClickListener {
            TrackAnalysis.report(
                lifecycleScope,
                EventType.EVENT_TYPE_SCAN_MUSIC
            )
            if (!mBinding.btnScan.isEnabled) {
                return@setOnClickListener
            }
            startMusicScan()
        }
        /**
         * Add.
         * 添加。
         */
        tvAdd.setOnClickListener {
            addSelectedSongs()
        }
        /**
         * Search.
         * 搜索。
         */
        etSearch.addTextChangedListener(
            object : TextWatcher {

                override fun beforeTextChanged(
                    s: CharSequence?,
                    start: Int,
                    count: Int,
                    after: Int
                ) {
                }

                override fun onTextChanged(
                    s: CharSequence?,
                    start: Int,
                    before: Int,
                    count: Int
                ) {
                    filterSongList(s?.toString())
                }

                override fun afterTextChanged(
                    s: Editable?
                ) {
                }
            }
        )
    }

    /**
     * Start scanning local songs.
     * 开始扫描本地歌曲。
     *
     * Ensures the scan animation lasts at least one second.
     * 保证扫描动画至少持续1秒。
     *
     * Notes:
     * 说明：
     * - Wraps risky work in try/catch and degrades instead of throwing.
     * - 用 try/catch 包裹有风险的操作，失败时降级而非抛出异常。
     * - Runs through coroutines/dispatchers to stay off the main thread.
     * - 通过协程/调度器执行，避免占用主线程。
     * - Starts asynchronous coroutine work.
     * - 启动协程异步任务。
     * - Branches into 4 conditional paths for the different states.
     * - 根据状态分为 4 个条件分支。
     * @return the resulting fun
     * @return 返回函数
     */
    private fun startMusicScan() {
        if (!isAdded) {
            return
        }
        /**
         * Record the scan start time.
         * 记录扫描开始时间。
         */
        val startTime = System.currentTimeMillis()
        radarView.visibility = View.VISIBLE
        radarView.start()
        radarView.setCenterText(getString(R.string.scaning))
        tvStatus.text = getString(R.string.now_scaning_local_music)
        mBinding.btnScan.isEnabled = false
        // Launches a coroutine so the caller is not blocked
        // 启动协程执行，避免阻塞调用方
        lifecycleScope.launch {
            try {
                /**
                 * The actual MediaStore scan runs on the IO thread.
                 * 真正的 MediaStore 扫描放到 IO 线程。
                 */
                val result = withContext(Dispatchers.IO) {
                    MusicScanner.scanMediaStore(requireContext())
                }
                /**
                 * Computes how long the scan has taken.
                 * 计算扫描已经耗时多久。
                 */
                val elapsed = System.currentTimeMillis() - startTime
                /**
                 * Shown for at least one second.
                 * 至少显示1秒。
                 */
                val remainTime = 1000L - elapsed
                if (remainTime > 0) {
                    kotlinx.coroutines.delay(remainTime)
                }
                if (!isAdded) return@launch
                /**
                 * Persist the scan results.
                 * 保存扫描结果。
                 */
                allSongs.clear()
                allSongs.addAll(
                    result.filter {
                        !it.data.isNullOrBlank()
                    }
                )
                /**
                 * Restore the displayed list to all songs.
                 * 当前显示列表恢复为全部歌曲。
                 */
                displaySongs.clear()
                displaySongs.addAll(allSongs)
                /**
                 * After rescanning,
                 * 重新扫描后，
                 * Remove selections that no longer exist.
                 * 清除已经不存在的选择。
                 */
                val validPaths = allSongs
                    .mapNotNull {
                        it.data
                    }
                    .toHashSet()
                selectedSongs.keys
                    .toList()
                    .forEach { key ->
                        if (!validPaths.contains(key)) {
                            selectedSongs.remove(key)
                        }
                    }
                /**
                 * Refresh the list.
                 * 刷新列表。
                 */
                adapter.notifyDataSetChanged()
                /**
                 * Stop the scan animation.
                 * 停止扫描动画。
                 */
                radarView.stop()
                radarView.visibility = View.GONE
                /**
                 * Restore the scan button.
                 * 恢复扫描按钮。
                 */
                mBinding.btnScan.isEnabled = true
                /**
                 * Update state.
                 * 更新状态。
                 */
                val count = allSongs.size
                tvStatus.text = resources.getQuantityString(R.plurals.found_music_template, count, count)
                updateSelectedUI()
            } catch (e: Exception) {
                /**
                 * Even if scanning fails, the animation is shown for at least one second.
                 * 即使扫描异常，也保证动画至少显示1秒。
                 */
                val elapsed = System.currentTimeMillis() - startTime
                val remainTime = 1000L - elapsed
                if (remainTime > 0) {
                    kotlinx.coroutines.delay(remainTime)
                }
                if (!isAdded) return@launch
                // Log the unexpected scan failure while keeping the user-facing error hint below
                // 记录非预期的扫描失败，同时保留下方的用户提示
                LogUtils.e("ScanMusicFragment", "scan local music failed", e)
                radarView.stop()
                radarView.visibility = View.GONE
                mBinding.btnScan.isEnabled = true
                tvStatus.text = getString(R.string.failed_to_scan)
                showShortToast(
                    getString(R.string.scan_music_error_template, e.message ?: getString(R.string.unknown_error))
                )
            }
        }
    }

    /**
     * Filter songs by keyword.
     * 根据关键字过滤歌曲。
     *
     * Notes:
     * 说明：
     * - Updates views or list rendering.
     * - 更新视图或列表渲染。
     * @param keyword keyword (String?)
     * @param keyword keyword 参数（类型 String?）
     * @return the resulting fun
     * @return 返回函数
     */
    private fun filterSongList(keyword: String?) {
        val text = keyword
            ?.trim()
            ?.lowercase(Locale.getDefault())
            ?: ""
        displaySongs.clear()
        if (text.isEmpty()) {
            displaySongs.addAll(allSongs)
        } else {
            displaySongs.addAll(
                allSongs.filter { song ->
                    buildSongSearchText(song)
                        .lowercase(Locale.getDefault())
                        .contains(text)
                }
            )
        }
        adapter.notifyDataSetChanged()
        tvStatus.text =
            if (text.isEmpty()) {
                val count = allSongs.size
                resources.getQuantityString(R.plurals.found_music_template, count, count)
            } else {
                getString(R.string.show_music_template, displaySongs.size, allSongs.size)
            }
        updateSelectAllUI()
    }

    /**
     * Builds the full search text of a song.
     * 构造歌曲完整搜索文本。
     *
     * @param song information about the song
     * @param song 歌曲信息
     * @return the resulting string
     * @return 返回string
     */
    private fun buildSongSearchText(song: Music): String {
        return buildString {
            append(song.musicName ?: "")
            append(" ")
            append(song.artist ?: "")
            append(" ")
            append(song.albumName ?: "")
        }
    }

    /**
     * Select / deselect.
     * 选择 / 取消选择。
     *
     * Uses the song file path data as the unique key.
     * 使用歌曲文件路径 data 作为唯一 Key。
     *
     * Notes:
     * 说明：
     * - Updates views or list rendering.
     * - 更新视图或列表渲染。
     * - Branches into 3 conditional paths for the different states.
     * - 根据状态分为 3 个条件分支。
     * @param song information about the song
     * @param song 歌曲信息
     * @return the resulting fun
     * @return 返回函数
     */
    private fun toggleSong(song: Music) {
        val key = song.data
        /**
         * Without a file path unique identification is impossible.
         * 没有文件路径无法进行唯一识别。
         */
        if (key.isNullOrBlank()) {
            return
        }
        if (selectedSongs.containsKey(key)) {
            /**
             * Selected -> deselect.
             * 已选择 -> 取消。
             */
            selectedSongs.remove(key)
        } else {
            /**
             * Unselected -> add.
             * 未选择 -> 添加。
             */
            if (selectedSongs.size >= MAX_SELECT_COUNT) {
                val count = MAX_SELECT_COUNT
                val tipText = resources.getQuantityString(R.plurals.select_music_limit_template, count, count)
                showShortToast(tipText)
                return
            }
            selectedSongs[key] = song
        }
        updateSelectedUI()
        adapter.notifyDataSetChanged()
    }

    /**
     * Update the bottom selection state.
     * 更新底部选择状态。
     *
     * @return the resulting fun
     * @return 返回函数
     */
    private fun updateSelectedUI() {
        val count = selectedSongs.size
        tvSelected.text = getString(R.string.selected_template, count, MAX_SELECT_COUNT)
        tvAdd.text =
            if (count == 0) {
                getString(R.string.added_to_my_music)
            } else {
                resources.getQuantityString(R.plurals.add_template, count, count)
            }
        tvAdd.alpha =
            if (count == 0) {
                0.5f
            } else {
                1f
            }
        tvAdd.isEnabled = count > 0
        updateSelectAllUI()
    }

    /**
     * Update the select-all button state.
     * 更新全选按钮状态。
     *
     * All current search results selected:
     * 当前搜索结果全部选中：
     * Clear selection
     * 取消全选
     * otherwise:
     * 否则：
     * Select all
     * 全部选择
     *
     * - Branches into 3 conditional paths for the different states.
     * - 根据状态分为 3 个条件分支。
     * @return the resulting fun
     * @return 返回函数
     */
    private fun updateSelectAllUI() {
        if (displaySongs.isEmpty()) {
            tvSelectAll.text = getString(R.string.select_all)
            return
        }
        val validSongs =
            displaySongs.filter {
                !it.data.isNullOrBlank()
            }
        if (validSongs.isEmpty()) {
            tvSelectAll.text = getString(R.string.select_all)
            return
        }
        val allSelected = validSongs.all { song ->
            selectedSongs.containsKey(
                song.data
            )
        }
        tvSelectAll.text =
            if (allSelected) {
                getString(R.string.cancel_select_all)
            } else {
                getString(R.string.select_all)
            }
    }

    /**
     * Add result, used to pick the toast text.
     * 添加结果，用于区分提示文案。
     *
     * Local song search and batch selection page: requests storage/media permissions, scans local audio, filters by keyword, supports select-all/invert and caps the selection count before batch-inserting into the library.
     * 本地歌曲搜索与批量选择页：申请存储/媒体权限、扫描本地音频、按关键字过滤、全选/反选并限制最大选择数后批量写入曲库。
     * Main members: AddResult, added, dup, dropped, quotaFull.
     * 主要成员：AddResult、added、dup、dropped、quotaFull。
     */
    private data class AddResult(
        val added: Int,
        val dup: Int,
        val dropped: Int,
        val quotaFull: Boolean
    )

    /**
     * Save the selected songs to the local database.
     * 将选中的歌曲保存到本地数据库。
     *
     * The selection stage is unlimited; persistence uses "existing local songs + de-duplicated new songs":
     * 勾选阶段不限制数量，落库时以“本地已有 + 本次去重后的新歌”为准：
     * 1. Read the existing local songs and build a set of de-duplication fingerprints;
     * 1. 先读取本地已有歌曲，建立去重指纹集合；
     * 2. Split the current selection into two groups: new songs and duplicates;
     * 2. 把本次勾选拆成「新歌」和「重复」两组；
     * 3. Truncate only the new songs by the remaining quota, fill up to the limit and drop the rest;
     * 3. 只对「新歌」按剩余配额截断，补齐到上限，其余丢弃；
     * 4. So even if the only new song sits at the end of the selection, earlier duplicates cannot push it out.
     * 4. 因此即使唯一一首新歌排在勾选列表末尾，也不会被前面的重复项挤掉。
     *
     * Notes:
     * 说明：
     * - Wraps risky work in try/catch and degrades instead of throwing.
     * - 用 try/catch 包裹有风险的操作，失败时降级而非抛出异常。
     * - Runs through coroutines/dispatchers to stay off the main thread.
     * - 通过协程/调度器执行，避免占用主线程。
     * - Starts asynchronous coroutine work.
     * - 启动协程异步任务。
     * - Branches into 3 conditional paths for the different states.
     * - 根据状态分为 3 个条件分支。
     * @return the resulting fun
     * @return 返回函数
     */
    private fun addSelectedSongs() {
        if (selectedSongs.isEmpty()) {
            return
        }
        /**
         * Make a copy.
         * 拷贝一份。
         *
         * Prevents selectedSongs from changing during async work.
         * 避免异步过程中 selectedSongs 被修改。
         */
        val songs = selectedSongs.values.toList()
        tvAdd.isEnabled = false
        // Launches a coroutine so the caller is not blocked
        // 启动协程执行，避免阻塞调用方
        lifecycleScope.launch {
            try {
                /**
                 * Database operations run on IO.
                 * 数据库操作放到 IO。
                 *
                 * First check the existing local count and fingerprints to compute how many more songs can be added,
                 * 先查本地已有数量与指纹，算出还能补多少首，
                 * then truncates the de-duplicated new songs, respecting the limit and never dropping new ones by mistake.
                 * 再对“去重后的新歌”做截断，保证不破上限且不误删新歌。
                 */
                val result = withContext(Dispatchers.IO) {
                    val dao = DaoFactory.getDao(Music::class.java)
                    @Suppress("UNCHECKED_CAST")
                    val localList: List<Music> = dao.selectAll()
                    val localFingerprints = localList.mapNotNull { it.fingerprint() }.toSet()
                    val localPaths = localList
                        .mapNotNull { it.data?.trim()?.lowercase(Locale.getDefault()) }
                        .toSet()
                    val localCount = localList.size
                    val quota = (MAX_SELECT_COUNT - localCount).coerceAtLeast(0)
                    if (quota <= 0) {
                        AddResult(added = 0, dup = 0, dropped = 0, quotaFull = true)
                    } else {
                        val seenInBatch = HashSet<String>()
                        val newSongs = mutableListOf<Music>()
                        var dupCount = 0
                        for (song in songs) {
                            val fp = song.fingerprint()
                            val path = song.data?.trim()?.lowercase(Locale.getDefault()).orEmpty()
                            val duplicated =
                                (fp != null && localFingerprints.contains(fp)) ||
                                        localPaths.contains(path) ||
                                        (fp != null && seenInBatch.contains(fp))
                            if (duplicated) {
                                dupCount++
                            } else {
                                fp?.let { seenInBatch.add(it) }
                                newSongs.add(song)
                            }
                        }
                        // Truncate only the new songs by the remaining quota,
                        // 只对“新歌”按剩余配额截断，
                        val toAdd = newSongs.take(quota)
                        val added = MusicScanner.addSelectedSongs(toAdd)
                        AddResult(
                            added = added,
                            dup = dupCount,
                            dropped = (newSongs.size - added).coerceAtLeast(0),
                            quotaFull = false
                        )
                    }
                }
                if (!isAdded) return@launch
                if (result.added > 0) {
                    AchHelper.onScanAdded(requireContext())
                }
                /**
                 * Clear the selection after a successful save.
                 * 保存成功后清空选择。
                 */
                selectedSongs.clear()
                updateSelectedUI()
                adapter.notifyDataSetChanged()
                /**
                 * Notify Home to refresh.
                 * 通知 Home 刷新。
                 */
                RxBus.getInstance()
                    .post(
                        RefreshHomeItemEvent()
                    )
                TrackAnalysis.report(lifecycleScope, EventType.EVENT_TYPE_ADD_MUSIC,
                    mapOf("count" to result.added)
                )
                showAddResultToastMessage(result, songs.size)
                requireActivity().finish()
            } catch (e: Exception) {
                if (!isAdded) return@launch
                // Adding scanned songs failed: log it and let the user retry from the current selection
                // 添加扫描到的歌曲失败：记录日志，用户可基于当前选择重试
                LogUtils.e("ScanMusicFragment", "add selected music failed", e)
                showShortToast(
                    getString(R.string.scan_music_error_template, e.message ?: getString(R.string.unknown_error))
                )
            } finally {
                /**
                 * If the Fragment still exists,
                 * 如果 Fragment 还存在，
                 * Restore the button from the current selection state.
                 * 根据当前选择状态恢复按钮。
                 */
                if (isAdded) {
                    tvAdd.isEnabled =
                        selectedSongs.isNotEmpty()
                }
            }
        }
    }

    /**
     * Shows a different toast depending on the add result.
     * 根据添加结果给出差异化 Toast。
     *
     * @param result result to handle
     * @param result 待处理的结果
     * @param selectedTotal selected total (Int)
     * @param selectedTotal 选中的总计（Int）
     * @return the resulting fun
     * @return 返回函数
     */
    private fun showAddResultToastMessage(result: AddResult, selectedTotal: Int) {
        when {
            result.quotaFull -> {
                showShortToast(getString(R.string.selected_music_already_added))
            }
            result.added == selectedTotal -> {
                // Add everything: no duplicates, within quota
                // 全部加进去：无重复、无超配额
                showShortToast(
                    resources.getQuantityString(
                        R.plurals.added_music_template, result.added, result.added
                    )
                )
            }
            result.added > 0 -> {
                // Partial success: added rows were stored, the rest were duplicates or over quota
                // 部分成功：added 首入库，其余是重复或超配额
                showShortToast(
                    resources.getQuantityString(
                        R.plurals.added_music_merge_template,
                        // used to pick the plural form (plurals quantity)
                        // 用于选择复数形式（plurals quantity）
                        result.added,
                        // fill %1$d
                        // 填充 %1$d
                        result.added,
                        // fill %2$d
                        // 填充 %2$d
                        selectedTotal - result.added
                    )
                )
            }
            else -> {
                // No songs added: all duplicates
                // 一首没加：全是重复
                showShortToast(getString(R.string.selected_music_already_added))
            }
        }
    }

    /**
     * Select all / deselect all currently displayed songs.
     * 全选 / 取消全选当前显示的歌曲。
     *
     * Rules:
     * 规则：
     * 1. Operate only on displaySongs.
     * 1. 只操作 displaySongs。
     * 2. selectedSongs holds the global selection state.
     * 2. selectedSongs 保存全局选择状态。
     * 3. Whole list selected -> deselect the current list.
     * 3. 当前列表全部已选 -> 取消当前列表。
     * 4. The current list has unselected items -> select the current list.
     * 4. 当前列表存在未选 -> 选择当前列表。
     * 5. In search mode, operate only on search results.
     * 5. 搜索状态下，只操作搜索结果。
     *
     * Notes:
     * 说明：
     * - Updates views or list rendering.
     * - 更新视图或列表渲染。
     * - Branches into 6 conditional paths for the different states.
     * - 根据状态分为 6 个条件分支。
     * @return the resulting fun
     * @return 返回函数
     */
    private fun selectAllSongs() {
        if (displaySongs.isEmpty()) {
            showShortToast(
                getString(R.string.no_available_music_to_add)
            )
            return
        }
        val validSongs = displaySongs.filter {
            !it.data.isNullOrBlank()
        }
        if (validSongs.isEmpty()) {
            showShortToast(
                getString(R.string.no_available_music_to_add)
            )
            return
        }
        /**
         * Whether the whole displayed list is selected.
         * 当前显示列表是否全部选中。
         */
        val allSelected =
            validSongs.all { song ->
                selectedSongs.containsKey(
                    song.data
                )
            }
        if (allSelected) {
            /**
             * Deselect the whole current list.
             * 当前列表全部取消。
             *
             * If a search is active,
             * 如果正在搜索，
             * Deselects only the current search results.
             * 只取消当前搜索结果。
             */
            validSongs.forEach { song ->
                song.data?.let { key ->
                    selectedSongs.remove(key)
                }
            }
        } else {
            /**
             * Select the whole current list.
             * 当前列表全部选择。
             */
            var reachedLimit = false
            for (song in validSongs) {
                val key = song.data ?: continue
                /**
                 * Already selected.
                 * 已经选择。
                 */
                if (selectedSongs.containsKey(key)) {
                    continue
                }
                /**
                 * Maximum selectable count reached.
                 * 达到最大选择数量。
                 */
                if (selectedSongs.size >= MAX_SELECT_COUNT) {
                    reachedLimit = true
                    break
                }
                selectedSongs[key] = song
            }
            if (reachedLimit) {
                val tipText = resources.getQuantityString(R.plurals.select_music_limit_template,
                    MAX_SELECT_COUNT, MAX_SELECT_COUNT)
                showShortToast(tipText)
            }
        }
        updateSelectedUI()
        adapter.notifyDataSetChanged()
    }

    /**
     * Clear the whole selection.
     * 取消全部选择。
     *
     * Notes:
     * 说明：
     * - Updates views or list rendering.
     * - 更新视图或列表渲染。
     * @return the resulting fun
     * @return 返回函数
     */
    private fun clearAllSelectedSongs() {
        if (selectedSongs.isEmpty()) {
            return
        }
        selectedSongs.clear()
        updateSelectedUI()
        adapter.notifyDataSetChanged()
    }
}