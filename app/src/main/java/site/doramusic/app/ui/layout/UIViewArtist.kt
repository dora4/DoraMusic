/**
 * File: UIViewArtist.kt
 * 文件：UIViewArtist.kt
 * Package: site.doramusic.app.ui.layout
 * 包名：site.doramusic.app.ui.layout
 * Responsibility: Artist content view: shows the song list and avatar info for an artist.
 * 职责：歌手内容视图：按歌手展示歌曲列表与头像信息。
 * Role: Core logic / engine
 * 角色：核心逻辑 / 引擎
 * Comments: English is the primary comment language; every English comment line is followed by its Simplified Chinese translation.
 * 说明：注释以英文为主，每行英文注释下方均附简体中文对照翻译。
 */
package site.doramusic.app.ui.layout

import android.annotation.SuppressLint
import android.view.MotionEvent
import android.view.View
import android.view.ViewGroup
import android.widget.LinearLayout
import android.widget.TextView
import androidx.appcompat.widget.AppCompatImageView
import androidx.recyclerview.widget.DividerItemDecoration
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import dora.db.dao.DaoFactory
import dora.db.table.OrmTable
import dora.widget.DoraLetterView
import dora.widget.DoraTitleBar
import site.doramusic.app.R
import site.doramusic.app.conf.AppConfig
import site.doramusic.app.db.Artist
import site.doramusic.app.ui.UIFactory
import site.doramusic.app.ui.UIManager
import site.doramusic.app.ui.adapter.ArtistItemAdapter
import site.doramusic.app.util.ThemeSelector
import java.util.*

/**
 * UIViewArtist — Core logic / engine.
 * UIViewArtist — 核心逻辑 / 引擎。
 * Artist content view: shows the song list and avatar info for an artist.
 * 歌手内容视图：按歌手展示歌曲列表与头像信息。
 * Main members: rvArtist, titleBar, adapter, statusBarArtist, lvArtist, tvArtistDialog, artistDao, getView.
 * 主要成员：rvArtist、titleBar、adapter、statusBarArtist、lvArtist、tvArtistDialog、artistDao、getView。
 * Key behavior: Reads or writes the local ORM/SQLite database; Updates views or list rendering.
 * 关键行为：读写本地 ORM/SQLite 数据库；更新视图或列表渲染。
 */
class UIViewArtist(drawer: IPlayerLyricDrawer, manager: UIManager) : UIFactory(drawer, manager) {

    /**
     * rv artist: used by findViewById, addItemDecoration; type RecyclerView.
     * rv 歌手：被 findViewById、addItemDecoration 使用；类型为 RecyclerView。
     */
    private lateinit var rvArtist: RecyclerView

    /**
     * title bar: used by findViewById, applyViewTheme, setOnIconClickListener; type DoraTitleBar.
     * 标题栏：被 findViewById、applyViewTheme、setOnIconClickListener 使用；类型为 DoraTitleBar。
     */
    private lateinit var titleBar: DoraTitleBar

    /**
     * adapter: used by getItem; type ArtistItemAdapter.
     * 适配器：被 getItem 使用；类型为 ArtistItemAdapter。
     */
    private lateinit var adapter: ArtistItemAdapter

    /**
     * status bar artist: used by findViewById, LayoutParams, applyViewTheme; type View.
     * 状态栏歌手：被 findViewById、LayoutParams、applyViewTheme 使用；类型为 View。
     */
    private lateinit var statusBarArtist: View

    /**
     * lv artist: used by findViewById, setOnLetterChangeListener; type DoraLetterView.
     * lv 歌手：被 findViewById、setOnLetterChangeListener 使用；类型为 DoraLetterView。
     */
    private lateinit var lvArtist: DoraLetterView

    /**
     * tv artist dialog: used by findViewById; type TextView.
     * tv 歌手对话框：被 findViewById 使用；类型为 TextView。
     */
    private lateinit var tvArtistDialog: TextView

    /**
     * artist dao: used by getDao, selectAll; initialized to DaoFactory.getDao(Artist::class.java).
     * 歌手 DAO：被 getDao、selectAll 使用；初始值为 DaoFactory.getDao(Artist::class.java)。
     */
    private val artistDao = DaoFactory.getDao(Artist::class.java)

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
        val view = inflater.inflate(R.layout.view_ui_artist, null)
        initViews(view)
        return view
    }

    /**
     * Initializes views.
     * 初始化views。
     * Notes:
     * 说明：
     * - Reads or writes the local ORM/SQLite database.
     * - 读写本地 ORM/SQLite 数据库。
     */
    @SuppressLint("ClickableViewAccessibility")
    private fun initViews(view: View) {
        statusBarArtist = view.findViewById(R.id.statusbar_artist)
        statusBarArtist.layoutParams = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT,
                getStatusBarHeight())
        ThemeSelector.applyViewThemeStyle(statusBarArtist)
        rvArtist = view.findViewById(R.id.rv_artist)
        lvArtist = view.findViewById(R.id.lv_artist)
        tvArtistDialog = view.findViewById(R.id.tv_artist_dialog)
        rvArtist.layoutManager = LinearLayoutManager(view.context)
        rvArtist.addItemDecoration(DividerItemDecoration(view.context, LinearLayoutManager.VERTICAL))
        titleBar = view.findViewById(R.id.titlebar_artist)
        ThemeSelector.applyViewThemeStyle(titleBar)
        titleBar.setOnIconClickListener(object : DoraTitleBar.OnIconClickListener {

            override fun onIconBackClick(icon: AppCompatImageView) {
                manager.setCurrentItem()
            }

            override fun onIconMenuClick(position: Int, icon: AppCompatImageView) {
            }
        })
        val artists = artistDao.selectAll() as ArrayList<Artist>
        adapter = ArtistItemAdapter(artists)
        adapter.setOnItemClickListener { adapter, _, position ->
            manager.setContentType(AppConfig.ROUTE_ARTIST_TO_LOCAL,
                adapter.getItem(position) as OrmTable?
            )
        }
        rvArtist.adapter = adapter

        val skinThemeColor = ThemeSelector.getThemeColor(view.context)
        lvArtist.hoverTextColor = skinThemeColor
        lvArtist.setOnLetterChangeListener(object : DoraLetterView.OnLetterChangeListener {
            override fun onChanged(letter: String) {
                tvArtistDialog.text = letter
                val position: Int = when (letter) {
                    "↑" -> {
                        0
                    }
                    "#" -> {
                        adapter.itemCount - 1
                    }
                    else -> {
                        adapter.getPositionForSection(letter[0])
                    }
                }
                rvArtist.scrollToPosition(position)
            }

        })
        lvArtist.setOnTouchListener { _, event ->
            // Branches by state or type to handle each case
            // 按状态或类型分支处理不同场景
            when (event.action) {
                MotionEvent.ACTION_UP -> tvArtistDialog.visibility = View.GONE
                MotionEvent.ACTION_DOWN -> tvArtistDialog.visibility = View.VISIBLE
            }
            false
        }
    }
}
