/**
 * File: UIViewMusic.kt
 * 文件：UIViewMusic.kt
 * Package: site.doramusic.app.ui.layout
 * 包名：site.doramusic.app.ui.layout
 * Responsibility: My Music list view: loads all songs, pinyin sorting and keyword filtering, the letter index sidebar, song deletion and text copy.
 * 职责：我的音乐列表视图：加载全量歌曲、按拼音排序与关键字过滤、侧边字母索引、删除歌曲与复制文本。
 * Role: Core logic / engine
 * 角色：核心逻辑 / 引擎
 * Comments: English is the primary comment language; every English comment line is followed by its Simplified Chinese translation.
 * 说明：注释以英文为主，每行英文注释下方均附简体中文对照翻译。
 */
package site.doramusic.app.ui.layout

import android.annotation.SuppressLint
import android.app.Activity
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.media.AudioManager
import android.text.Editable
import android.text.TextWatcher
import android.view.MotionEvent
import android.view.View
import android.view.ViewGroup
import android.view.inputmethod.EditorInfo
import android.view.inputmethod.InputMethodManager
import android.widget.LinearLayout
import android.widget.TextView
import androidx.appcompat.widget.AppCompatEditText
import androidx.appcompat.widget.AppCompatImageView
import androidx.recyclerview.widget.DividerItemDecoration
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.google.gson.reflect.TypeToken
import dora.db.async.OrmTask
import dora.db.async.OrmTaskListener
import dora.db.builder.QueryBuilder
import dora.db.builder.WhereBuilder
import dora.db.dao.DaoFactory
import dora.db.exception.OrmTaskException
import dora.db.table.OrmTable
import dora.firebase.SpmUtils
import dora.util.LogUtils
import dora.util.RxBus
import dora.util.ToastUtils
import dora.widget.DoraBottomDialog
import dora.widget.DoraLetterView
import dora.widget.DoraLoadingDialog
import dora.widget.DoraTitleBar
import io.reactivex.android.schedulers.AndroidSchedulers
import io.reactivex.disposables.CompositeDisposable
import io.reactivex.disposables.Disposable
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import site.doramusic.app.R
import site.doramusic.app.conf.AppConfig
import site.doramusic.app.conf.AppConfig.Companion.MUSIC_LIST_MAX_LIST
import site.doramusic.app.conf.AppConfig.Companion.ROUTE_START_FROM_ALBUM
import site.doramusic.app.conf.AppConfig.Companion.ROUTE_START_FROM_ARTIST
import site.doramusic.app.conf.AppConfig.Companion.ROUTE_START_FROM_FAVORITE
import site.doramusic.app.conf.AppConfig.Companion.ROUTE_START_FROM_FOLDER
import site.doramusic.app.conf.AppConfig.Companion.ROUTE_START_FROM_LATEST
import site.doramusic.app.conf.AppConfig.Companion.ROUTE_START_FROM_LOCAL
import site.doramusic.app.db.Album
import site.doramusic.app.db.Artist
import site.doramusic.app.db.Folder
import site.doramusic.app.db.Music
import site.doramusic.app.event.PlayMusicEvent
import site.doramusic.app.event.PlaylistChangedEvent
import site.doramusic.app.event.RefreshHomeItemEvent
import site.doramusic.app.event.UnplayableSongsChangedEvent
import site.doramusic.app.media.MediaManager
import site.doramusic.app.media.MusicScanner
import site.doramusic.app.track.EventType
import site.doramusic.app.track.TrackAnalysis
import site.doramusic.app.ui.UIFactory
import site.doramusic.app.ui.UIManager
import site.doramusic.app.ui.adapter.MusicItemAdapter
import site.doramusic.app.util.MusicUtils
import site.doramusic.app.util.ThemeSelector

/**
 * UIViewMusic — Core logic / engine.
 * UIViewMusic — 核心逻辑 / 引擎。
 * My Music list view: loads all songs, pinyin sorting and keyword filtering, the letter index sidebar, song deletion and text copy.
 * 我的音乐列表视图：加载全量歌曲、按拼音排序与关键字过滤、侧边字母索引、删除歌曲与复制文本。
 * Main members: from, table, statusBarMusic, titleBar, rvMusic, adapter, lvMusic, tvMusicDialog.
 * 主要成员：from、table、statusBarMusic、titleBar、rvMusic、adapter、lvMusic、tvMusicDialog。
 * Key behavior: Runs through coroutines/dispatchers to stay off the main thread; Reads or writes the local ORM/SQLite database; Updates views or list rendering.
 * 关键行为：通过协程/调度器执行，避免占用主线程；读写本地 ORM/SQLite 数据库；更新视图或列表渲染。
 */
class UIViewMusic(drawer: IPlayerLyricDrawer, manager: UIManager) : UIFactory(drawer, manager),
    AppConfig {

    /**
     * from: initialized to 0; type Int.
     * 从：初始值为 0；类型为 Int。
     */
    private var from: Int = 0

    /**
     * table: initialized to null; type OrmTable?.
     * 表：初始值为 null；类型为 OrmTable?。
     */
    private var table: OrmTable? = null

    /**
     * status bar music: type View.
     * 状态栏歌曲：类型为 View。
     */
    private lateinit var statusBarMusic: View

    /**
     * title bar: type DoraTitleBar.
     * 标题栏：类型为 DoraTitleBar。
     */
    private lateinit var titleBar: DoraTitleBar

    /**
     * rv music: type RecyclerView.
     * rv 歌曲：类型为 RecyclerView。
     */
    private lateinit var rvMusic: RecyclerView

    /**
     * adapter: used by notifyDataSetChanged, getItem; type MusicItemAdapter.
     * 适配器：被 notifyDataSetChanged、getItem 使用；类型为 MusicItemAdapter。
     */
    private lateinit var adapter: MusicItemAdapter

    /**
     * lv music: type DoraLetterView.
     * lv 歌曲：类型为 DoraLetterView。
     */
    private lateinit var lvMusic: DoraLetterView

    /**
     * tv music dialog: type TextView.
     * tv 歌曲对话框：类型为 TextView。
     */
    private lateinit var tvMusicDialog: TextView

    /**
     * et music filter: type AppCompatEditText.
     * et 歌曲过滤：类型为 AppCompatEditText。
     */
    private lateinit var etMusicFilter: AppCompatEditText

    /**
     * tv music filter clear: type TextView.
     * tv 歌曲过滤清空：类型为 TextView。
     */
    private lateinit var tvMusicFilterClear: TextView

    /** The unfiltered full song list, restored when the filter is cleared */
    /** 未经过滤的完整歌曲列表，清除筛选时恢复使用 */
    private var allMusics: MutableList<Music> = mutableListOf()

    /** Whether the current list needs pinyin sorting (false for recently played) */
    /** 当前列表是否需要按拼音排序（最近播放为 false） */
    private var listNeedSort: Boolean = true

    /**
     * music dao: used by getDao; initialized to DaoFactory.getDao(Music::class.java).
     * 歌曲 DAO：被 getDao 使用；初始值为 DaoFactory.getDao(Music::class.java)。
     */
    private val musicDao = DaoFactory.getDao(Music::class.java)

    /**
     * loading dialog: type DoraLoadingDialog by lazy.
     * loading 对话框：类型为 DoraLoadingDialog by lazy。
     */
    private val loadingDialog: DoraLoadingDialog by lazy { DoraLoadingDialog(manager.view.context) }

    /**
     * scope: used by report.
     * 作用域：被 report 使用。
     */
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    
    /**
     * is disposed: guards against releasing the page twice; initialized to false; type Boolean.
     * 判断已释放：防止页面被重复释放；初始值为 false；类型为 Boolean。
     */
    private var isDisposed: Boolean = false

    /**
     * disposable: used by add, dispose; initialized to null; type CompositeDisposable?.
     * disposable：被 add、dispose 使用；初始值为 null；类型为 CompositeDisposable?。
     */
    private var disposable: CompositeDisposable? = null

    /**
     * Adds disposable.
     * 添加disposable。
     * @param d parameter of type Disposable
     * @param d 类型为 Disposable 的参数
     * @return the resulting fun
     * @return 返回函数
     */
    private fun addDisposable(d: Disposable) {
        if (disposable == null) {
            disposable = CompositeDisposable()
        }
        disposable!!.add(d)
    }

    /**
     * Releases every resource held by the music list page.
     * 释放歌曲列表页持有的全部资源。
     * Unsubscribes RxBus, cancels the coroutine scope and dismisses a loading dialog that may still be shown.
     * 取消 RxBus 订阅、取消协程作用域，并关闭可能仍在显示的加载弹窗。
     * Idempotent: repeated calls are ignored.
     * 幂等：重复调用会被忽略。
     * @return the resulting fun
     * @return 返回函数
     */
    override fun dispose() {
        // Guard against a second release from another lifecycle path
        // 防止来自另一条生命周期路径的重复释放
        if (isDisposed) {
            return
        }
        isDisposed = true
        // Release RxBus subscriptions registered in init
        // 释放 init 中注册的 RxBus 订阅
        disposable?.dispose()
        disposable = null
        // Cancel pending list loading and tracking requests
        // 取消待执行的列表加载与埋点请求
        scope.cancel()
        // Dismiss the loading dialog so its window is not leaked
        // 关闭加载弹窗，避免窗口泄漏
        runCatching {
            if (loadingDialog.isShowing) {
                loadingDialog.dismiss()
            }
        }.onFailure {
            // The dialog window may already be detached; log it and finish the remaining cleanup
            // 弹窗窗口可能已分离；记录日志并继续完成其余清理
            LogUtils.w("UIViewMusic", "dismiss loading dialog failed", it)
        }
    }

    init {
        // Registers a reactive subscription that must be disposed on destroy
        // 注册响应式订阅，销毁时必须统一释放
        addDisposable(
            RxBus.getInstance()
                .toObservable(PlayMusicEvent::class.java)
                .observeOn(AndroidSchedulers.mainThread())
                .subscribe {
                    adapter.notifyDataSetChanged()
                })
        // Registers a reactive subscription that must be disposed on destroy
        // 注册响应式订阅，销毁时必须统一释放
        addDisposable(
            RxBus.getInstance()
                .toObservable(UnplayableSongsChangedEvent::class.java)
                .observeOn(AndroidSchedulers.mainThread())
                .subscribe {
                    adapter.notifyDataSetChanged()
                })
    }

    /**
     * Updates music list UI.
     * 更新歌曲列表界面。
     * Notes:
     * 说明：
     * - Drives the audio player or playback service.
     * - 驱动音频播放器或播放服务。
     * - Branches into 6 conditional paths for the different states.
     * - 根据状态分为 6 个条件分支。
     * @param musics musics collection
     * @param musics musics集合
     * @param sort sort (Boolean)
     * @param sort 排序（Boolean）
     * @return the resulting fun
     * @return 返回函数
     */
    private fun updateMusicListUI(musics: MutableList<Music>, sort: Boolean = true) {
        allMusics = musics
        listNeedSort = sort
        adapter = MusicItemAdapter().apply {
            setSortingRequired(sort)
            setOnItemClickListener { _, _, position ->
                if (position >= adapter.data.size) {
                    return@setOnItemClickListener
                }
                val music = adapter.getItem(position)
                if (music.songId == -1) {
                    return@setOnItemClickListener
                }
                TrackAnalysis.report(scope, EventType.EVENT_TYPE_CLICK_MUSIC_ITEM,
                    mapOf("source" to when(from) {
                        ROUTE_START_FROM_ARTIST -> "artist"
                        ROUTE_START_FROM_ALBUM -> "album"
                        ROUTE_START_FROM_FOLDER -> "folder"
                        ROUTE_START_FROM_FAVORITE -> "star"
                        ROUTE_START_FROM_LATEST -> "recent"
                        // ROUTE_START_FROM_LOCAL
                        else -> "local"
                    })
                )
                if (MediaManager.playlist != data) {
                    MediaManager.refreshPlaylist(data)
                }
                MediaManager.playById(music.songId)
            }
            setOnItemLongClickListener { adapter, view, position ->
                if (position >= MUSIC_LIST_MAX_LIST) {
                    true
                }
                TrackAnalysis.report(scope, EventType.EVENT_TYPE_LONG_CLICK_MUSIC_ITEM,
                    mapOf("source" to when(from) {
                        ROUTE_START_FROM_ARTIST -> "artist"
                        ROUTE_START_FROM_ALBUM -> "album"
                        ROUTE_START_FROM_FOLDER -> "folder"
                        ROUTE_START_FROM_FAVORITE -> "star"
                        ROUTE_START_FROM_LATEST -> "recent"
                        // ROUTE_START_FROM_LOCAL
                        else -> "local"
                    })
                )
                DoraBottomDialog().show(manager.view.context as Activity, R.layout.dialog_music_info) {
                    val music = adapter.getItem(position) as Music
                    val tvMusicNameArtist = it.findViewById<TextView>(R.id.tv_music_name_artist)
                    val tvMusicDuration = it.findViewById<TextView>(R.id.tv_music_duration)
                    val tvMusicFilePath = it.findViewById<TextView>(R.id.tv_music_file_path)
                    val tvCopy = it.findViewById<TextView>(R.id.tv_copy)
                    val tvDelete = it.findViewById<TextView>(R.id.tv_delete)
                    val musicNameArtist = "${music.musicName} - ${music.artist}"
                    tvMusicNameArtist.text = musicNameArtist
                    tvMusicDuration.text = context.getString(
                        R.string.duration_colon,
                        MusicUtils.formatTime(music.duration.toLong())
                    )
                    tvMusicFilePath.text = context.getString(R.string.path_colon, music.folder)
                    tvCopy.setOnClickListener {
                        TrackAnalysis.report(scope, EventType.EVENT_TYPE_COPY_MUSIC_NAME)
                        dismiss()
                        copyText(musicNameArtist, it.context)
                    }
                    tvDelete.setOnClickListener {
                        TrackAnalysis.report(scope, EventType.EVENT_TYPE_REMOVE_MUSIC)
                        dismiss()
                        deleteMusicFileAt(position)
                    }
                }
                false
            }
        }
        rvMusic.adapter = adapter
        if (!sort) lvMusic.visibility = View.GONE
        applySongFilter()
    }

    /**
     * Filters the current song list by title / artist / album, case-insensitive; an empty keyword shows the full list
     * 按标题/歌手/专辑过滤当前歌曲列表，大小写不敏感；关键词为空时显示完整列表
     * - Branches into 3 conditional paths for the different states.
     * - 根据状态分为 3 个条件分支。
     * @return the resulting fun
     * @return 返回函数
     */
    private fun applySongFilter() {
        if (!::adapter.isInitialized || !::etMusicFilter.isInitialized) return
        val keyword = etMusicFilter.text.toString().trim()
        tvMusicFilterClear.visibility = if (keyword.isEmpty()) View.GONE else View.VISIBLE
        val filtered = if (keyword.isEmpty()) {
            allMusics
        } else {
            val q = keyword.lowercase()
            allMusics.filter {
                it.musicName.orEmpty().contains(q, ignoreCase = true)
                    || it.artist.orEmpty().contains(q, ignoreCase = true)
                    || it.albumName.orEmpty().contains(q, ignoreCase = true)
            }.toMutableList()
        }
        adapter.setSortingRequired(listNeedSort)
        adapter.setList(filtered)
    }

    /**
     * Delete the song at the given position:
     * 删除指定位置的歌曲：
     * 1. If this song is playing, stop playback and cancel the notification first.
     * 1. 若正在播放的是这首歌，先停播并取消通知。
     * 2. Delete the database record and related info in the background.
     * 2. 后台删除数据库记录及关联信息。
     * 3. On success, remove from the current list and refresh.
     * 3. 成功后从当前列表移除并刷新。
     *
     * Notes:
     * 说明：
     * - Wraps risky work in try/catch and degrades instead of throwing.
     * - 用 try/catch 包裹有风险的操作，失败时降级而非抛出异常。
     * - Catches failures so the caller flow keeps running.
     * - 捕获失败，保证调用方流程继续执行。
     * - Runs through coroutines/dispatchers to stay off the main thread.
     * - 通过协程/调度器执行，避免占用主线程。
     * @param position playback position in milliseconds
     * @param position 以毫秒为单位的播放位置
     * @return the resulting fun
     * @return 返回函数
     */
    private fun deleteMusicFileAt(position: Int) {
        if (position < 0 || position >= adapter.data.size) return
        val activity = manager.view.context as? Activity ?: return
        val music = adapter.getItem(position)
        // Launches a coroutine so the caller is not blocked
        // 启动协程执行，避免阻塞调用方
        scope.launch {
            val ok = try {
                // Remove from the play queue (stops current playback if it is the current song)
                // 从播放队列移除（当前播放会停，非当前不停）
                MediaManager.removeFromPlaylist(music)
                RxBus.getInstance().post(PlaylistChangedEvent())
                // Delete from the database
                // 删数据库
                MusicScanner.deleteMusicFile(activity, music)
            } catch (e: Exception) {
                // Removing the song can fail when the file is locked or the database write fails; keep the item in the list
                // 文件被占用或数据库写入失败时移除会出错；此时保留列表项，不要误删 UI 数据
                LogUtils.e("UIViewMusic", "remove music failed: ${music.musicName}", e)
                false
            }
            // Switches back to the main thread to update UI state
            // 切回主线程更新界面状态
            withContext(Dispatchers.Main) {
                if (ok) {
                    allMusics.remove(music)
                    adapter.remove(position)
                    adapter.notifyItemRemoved(position)
                    RxBus.getInstance().post(RefreshHomeItemEvent())
                    ToastUtils.showShort(activity.getString(R.string.removed))
                } else {
                    ToastUtils.showShort(activity.getString(R.string.remove_failed))
                }
            }
        }
    }

    /**
     * Copies text.
     * 复制文本。
     * Notes:
     * 说明：
     * - Logs the outcome or shows a user-facing hint.
     * - 记录日志或向用户展示提示。
     * @param text text (String)
     * @param text 文本（String）
     * @param context Android Context used to reach resources and services
     * @param context Android 上下文，用于访问资源与系统服务
     * @return the resulting fun
     * @return 返回函数
     */
    private fun copyText(text: String, context: Context) {
        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
        val clip = ClipData.newPlainText("music_info", text)
        clipboard.setPrimaryClip(clip)
        ToastUtils.showShort(context.getString(R.string.copied))
    }

    /**
     * Creates music task listener.
     * 创建歌曲任务监听器。
     * Notes:
     * 说明：
     * - Reads or writes the local ORM/SQLite database.
     * - 读写本地 ORM/SQLite 数据库。
     * @param activity the hosting Activity
     * @param activity 宿主 Activity
     * @param updateUI update UI ((MutableList<Music>) -> Unit)
     * @param updateUI 更新界面（(MutableList<Music>) -> Unit）
     * @return the resulting orm task listener music
     * @return 返回orm 任务 listener<music>
     */
    private fun createMusicDownloadTaskListener(activity: Activity, updateUI: (MutableList<Music>) -> Unit): OrmTaskListener<Music> {
        return object : OrmTaskListener<Music> {
            override fun onCompleted(task: OrmTask<Music>) {
                activity.runOnUiThread {
                    val musics = task.result(object : TypeToken<MutableList<Music>>() {}.rawType) as MutableList<Music>
                    updateUI(musics)
                    loadingDialog.dismiss()
                }
            }

            override fun onFailed(task: OrmTask<Music>, e: OrmTaskException) {
                activity.runOnUiThread {
                    loadingDialog.dismiss()
                }
            }
        }
    }

    /**
     * Initializes views.
     * 初始化views。
     * Notes:
     * 说明：
     * - Updates views or list rendering.
     * - 更新视图或列表渲染。
     * @param view the target View
     * @param view 目标视图
     * @return the resulting fun
     * @return 返回函数
     */
    private fun initViews(view: View) {
        val activity = view.context as Activity
        statusBarMusic = view.findViewById<View>(R.id.statusbar_music).apply {
            layoutParams = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, getStatusBarHeight())
            ThemeSelector.applyViewThemeStyle(this)
        }

        lvMusic = view.findViewById(R.id.lv_music)
        tvMusicDialog = view.findViewById(R.id.tv_music_dialog)
        titleBar = view.findViewById(R.id.titlebar_music)
        ThemeSelector.applyViewThemeStyle(titleBar)
        rvMusic = view.findViewById(R.id.rv_music)
        etMusicFilter = view.findViewById(R.id.et_music_filter)
        tvMusicFilterClear = view.findViewById(R.id.tv_music_filter_clear)

        setupTitleBarView()
        setupRecyclerViewWidget(activity)
        setupAlphabeticalIndexView()
        setupFilterBarView()

        // Hide the soft keyboard when leaving the screen (back key / swipe back / title bar back) so it does not linger on the home page
        // 关闭界面（返回键 / 滑动返回 / 标题栏返回）时收起软键盘，避免键盘残留在首页
        view.addOnAttachStateChangeListener(object : View.OnAttachStateChangeListener {
            override fun onViewAttachedToWindow(v: View) {}
            override fun onViewDetachedFromWindow(v: View) {
                hideSoftKeyboard()
            }
        })

        loadingDialog.show()
        loadMusicMetadata(activity)
    }

    /**
     * Hides keyboard.
     * 隐藏keyboard。
     * @return the resulting fun
     * @return 返回函数
     */
    private fun hideSoftKeyboard() {
        if (!::etMusicFilter.isInitialized) return
        val imm = etMusicFilter.context.getSystemService(Context.INPUT_METHOD_SERVICE) as? InputMethodManager
        val token = etMusicFilter.windowToken ?: manager.view.windowToken
        imm?.hideSoftInputFromWindow(token, 0)
    }

    /**
     * Handles setup title bar.
     * 处理装配标题栏。
     * @return the resulting fun
     * @return 返回函数
     */
    private fun setupTitleBarView() {
        titleBar.setOnIconClickListener(object : DoraTitleBar.OnIconClickListener {
            override fun onIconBackClick(icon: AppCompatImageView) {
                hideSoftKeyboard()
                manager.setCurrentItem()
            }

            override fun onIconMenuClick(position: Int, icon: AppCompatImageView) {
                // Reserved menu click handling
                // 预留菜单点击逻辑
            }
        })
    }

    /**
     * Handles setup recycler view.
     * 处理装配 recycler 视图。
     * Notes:
     * 说明：
     * - Updates views or list rendering.
     * - 更新视图或列表渲染。
     * - Manages audio focus and audio output routing.
     * - 管理音频焦点与音频输出路由。
     * @param activity the hosting Activity
     * @param activity 宿主 Activity
     * @return the resulting fun
     * @return 返回函数
     */
    private fun setupRecyclerViewWidget(activity: Activity) {
        rvMusic.layoutManager = LinearLayoutManager(activity)
        rvMusic.addItemDecoration(DividerItemDecoration(activity, DividerItemDecoration.VERTICAL))
        activity.volumeControlStream = AudioManager.STREAM_MUSIC
    }

    /**
     * Handles setup letter view.
     * 处理装配首字母视图。
     * - Branches into 4 conditional paths for the different states.
     * - 根据状态分为 4 个条件分支。
     */
    @SuppressLint("ClickableViewAccessibility")
    private fun setupAlphabeticalIndexView() {
        val skinThemeColor = ThemeSelector.getThemeColor(manager.view.context)
        lvMusic.hoverTextColor = skinThemeColor
        lvMusic.setOnLetterChangeListener(object : DoraLetterView.OnLetterChangeListener {
            override fun onChanged(letter: String) {
                tvMusicDialog.text = letter
                val position = when (letter) {
                    "↑" -> 0
                    "#" -> adapter.itemCount - 1
                    else -> adapter.getPositionForSection(letter[0])
                }
                (rvMusic.layoutManager as LinearLayoutManager).scrollToPositionWithOffset(position, 0)
            }
        })
        lvMusic.setOnTouchListener { _, event ->
            tvMusicDialog.visibility = if (event.action == MotionEvent.ACTION_UP) View.GONE else View.VISIBLE
            if (event.action == MotionEvent.ACTION_UP) {
                // The user used alphabet navigation
                // 用户使用了字母导航
                TrackAnalysis.report(scope, EventType.EVENT_TYPE_LETTER_VIEW,
                    mapOf("source" to when(from) {
                        ROUTE_START_FROM_ARTIST -> "artist"
                        ROUTE_START_FROM_ALBUM -> "album"
                        ROUTE_START_FROM_FOLDER -> "folder"
                        ROUTE_START_FROM_FAVORITE -> "star"
                        ROUTE_START_FROM_LATEST -> "recent" // theoretically this cannot happen
                        // ROUTE_START_FROM_LOCAL
                        else -> "local"
                    })
                )
            }
            false
        }
    }

    /**
     * Handles setup filter bar.
     * 处理装配过滤栏。
     * @return the resulting fun
     * @return 返回函数
     */
    private fun setupFilterBarView() {
        etMusicFilter.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {}
            override fun afterTextChanged(s: Editable?) {
                applySongFilter()
            }
        })
        etMusicFilter.setOnEditorActionListener { _, actionId, _ ->
            if (actionId == EditorInfo.IME_ACTION_SEARCH) {
                hideSoftKeyboard()
                true
            } else {
                false
            }
        }
        tvMusicFilterClear.setOnClickListener {
            etMusicFilter.setText("")
            etMusicFilter.requestFocus()
        }
    }

    /**
     * Loads music data.
     * 加载歌曲数据。
     * Notes:
     * 说明：
     * - Reads or writes the local ORM/SQLite database.
     * - 读写本地 ORM/SQLite 数据库。
     * @param activity the hosting Activity
     * @param activity 宿主 Activity
     * @return the resulting fun
     * @return 返回函数
     */
    private fun loadMusicMetadata(activity: Activity) {
        val listener = createMusicDownloadTaskListener(activity) { musics ->
            updateMusicListUI(musics)
        }
        // Branches by state or type to handle each case
        // 按状态或类型分支处理不同场景
        when (from) {
            ROUTE_START_FROM_LOCAL -> {
                TrackAnalysis.report(scope, EventType.EVENT_TYPE_MUSIC_LIST,
                    mapOf("source" to "local"))
                SpmUtils.selectContent(activity, "从【我的歌曲】进入歌曲列表")
                musicDao.selectAllAsync(listener)
            }
            ROUTE_START_FROM_ARTIST -> {
                TrackAnalysis.report(scope, EventType.EVENT_TYPE_MUSIC_LIST,
                    mapOf("source" to "artist"))
                SpmUtils.selectContent(activity, "从【歌手】进入歌曲列表")
                val artist = table as Artist
                musicDao.selectAsync(WhereBuilder.create().addWhereEqualTo(Music.COLUMN_ARTIST, artist.name), listener)
            }
            ROUTE_START_FROM_ALBUM -> {
                TrackAnalysis.report(scope, EventType.EVENT_TYPE_MUSIC_LIST,
                    mapOf("source" to "album"))
                SpmUtils.selectContent(activity, "从【专辑】进入歌曲列表")
                val album = table as Album
                musicDao.selectAsync(WhereBuilder.create().addWhereEqualTo(Music.COLUMN_ALBUM_ID, album.album_id), listener)
            }
            ROUTE_START_FROM_FOLDER -> {
                TrackAnalysis.report(scope, EventType.EVENT_TYPE_MUSIC_LIST,
                    mapOf("source" to "folder"))
                SpmUtils.selectContent(activity, "从【文件夹】进入歌曲列表")
                val folder = table as Folder
                musicDao.selectAsync(WhereBuilder.create().addWhereEqualTo(Music.COLUMN_FOLDER, folder.path), listener)
            }
            ROUTE_START_FROM_FAVORITE -> {
                TrackAnalysis.report(scope, EventType.EVENT_TYPE_MUSIC_LIST,
                    mapOf("source" to "favorite"))
                SpmUtils.selectContent(activity, "从【我的收藏】进入歌曲列表")
                musicDao.selectAsync(WhereBuilder.create().addWhereEqualTo(Music.COLUMN_FAVORITE, Music.IS_FAVORITE), listener)
            }
            ROUTE_START_FROM_LATEST -> {
                TrackAnalysis.report(scope, EventType.EVENT_TYPE_MUSIC_LIST,
                    mapOf("source" to "recent"))
                SpmUtils.selectContent(activity, "从【最近播放】进入歌曲列表")
                musicDao.selectAsync(
                    QueryBuilder.create()
                        .where(WhereBuilder.create().addWhereGreaterThan(Music.COLUMN_LAST_PLAY_TIME, 0))
                        // Descending by last played time
                        // 按最后播放时间降序
                        .orderBy("-${Music.COLUMN_LAST_PLAY_TIME}")
                        .limit(AppConfig.MAX_RECENT_MUSIC_NUM),
                    createMusicDownloadTaskListener(activity) { musics ->
                        updateMusicListUI(musics, false)
                    }
                )
            }
            else -> return
        }
    }

    /**
     * Returns view.
     * 返回视图。
     * Notes:
     * 说明：
     * - Reads or writes the local ORM/SQLite database.
     * - 读写本地 ORM/SQLite 数据库。
     * @param from from (Int)
     * @param from 从（Int）
     * @param table table (OrmTable?)
     * @param table 表（OrmTable?）
     * @return the resulting view
     * @return 返回视图
     */
    override fun getView(from: Int, table: OrmTable?): View {
        val contentView = inflater.inflate(R.layout.view_ui_music, null)
        this.from = from
        this.table = table
        initViews(contentView)
        return contentView
    }
}
