/**
 * File: UIViewAlbum.kt
 * 文件：UIViewAlbum.kt
 * Package: site.doramusic.app.ui.layout
 * 包名：site.doramusic.app.ui.layout
 * Responsibility: Album content view: shows the song list and cover info for an album.
 * 职责：专辑内容视图：按专辑展示歌曲列表与封面信息。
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
import site.doramusic.app.db.Album
import site.doramusic.app.ui.UIFactory
import site.doramusic.app.ui.UIManager
import site.doramusic.app.ui.adapter.AlbumItemAdapter
import site.doramusic.app.util.ThemeSelector
import java.util.*

/**
 * UIViewAlbum — Core logic / engine.
 * UIViewAlbum — 核心逻辑 / 引擎。
 * Album content view: shows the song list and cover info for an album.
 * 专辑内容视图：按专辑展示歌曲列表与封面信息。
 * Main members: statusBarAlbum, titleBar, rvAlbum, adapter, lvAlbum, tvAlbumDialog, albumDao, getView.
 * 主要成员：statusBarAlbum、titleBar、rvAlbum、adapter、lvAlbum、tvAlbumDialog、albumDao、getView。
 * Key behavior: Reads or writes the local ORM/SQLite database; Updates views or list rendering.
 * 关键行为：读写本地 ORM/SQLite 数据库；更新视图或列表渲染。
 */
class UIViewAlbum(drawer: IPlayerLyricDrawer, manager: UIManager) : UIFactory(drawer, manager) {

    /**
     * status bar album: used by findViewById, LayoutParams, applyViewTheme; type View.
     * 状态栏专辑：被 findViewById、LayoutParams、applyViewTheme 使用；类型为 View。
     */
    private lateinit var statusBarAlbum: View

    /**
     * title bar: used by findViewById, applyViewTheme, setOnIconClickListener; type DoraTitleBar.
     * 标题栏：被 findViewById、applyViewTheme、setOnIconClickListener 使用；类型为 DoraTitleBar。
     */
    private lateinit var titleBar: DoraTitleBar

    /**
     * rv album: used by findViewById, addItemDecoration; type RecyclerView.
     * rv 专辑：被 findViewById、addItemDecoration 使用；类型为 RecyclerView。
     */
    private lateinit var rvAlbum: RecyclerView

    /**
     * adapter: used by getItem; type AlbumItemAdapter.
     * 适配器：被 getItem 使用；类型为 AlbumItemAdapter。
     */
    private lateinit var adapter: AlbumItemAdapter

    /**
     * lv album: used by findViewById, setOnLetterChangeListener; type DoraLetterView.
     * lv 专辑：被 findViewById、setOnLetterChangeListener 使用；类型为 DoraLetterView。
     */
    private lateinit var lvAlbum: DoraLetterView

    /**
     * tv album dialog: used by findViewById; type TextView.
     * tv 专辑对话框：被 findViewById 使用；类型为 TextView。
     */
    private lateinit var tvAlbumDialog: TextView
    
    /**
     * album dao: used by getDao, selectAll; initialized to DaoFactory.getDao(Album::class.java).
     * 专辑 DAO：被 getDao、selectAll 使用；初始值为 DaoFactory.getDao(Album::class.java)。
     */
    private val albumDao = DaoFactory.getDao(Album::class.java)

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
        val view = inflater.inflate(R.layout.view_ui_album, null)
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
     * - Updates views or list rendering.
     * - 更新视图或列表渲染。
     */
    @SuppressLint("ClickableViewAccessibility")
    private fun initViews(view: View) {
        statusBarAlbum = view.findViewById(R.id.statusbar_album)
        statusBarAlbum.layoutParams = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT,
                getStatusBarHeight())
        ThemeSelector.applyViewThemeStyle(statusBarAlbum)
        titleBar = view.findViewById(R.id.titlebar_album)
        ThemeSelector.applyViewThemeStyle(titleBar)
        titleBar.setOnIconClickListener(object : DoraTitleBar.OnIconClickListener {

            override fun onIconBackClick(icon: AppCompatImageView) {
                manager.setCurrentItem()
            }

            override fun onIconMenuClick(position: Int, icon: AppCompatImageView) {
            }
        })
        rvAlbum = view.findViewById(R.id.rv_album)
        lvAlbum = view.findViewById(R.id.lv_album)
        tvAlbumDialog = view.findViewById(R.id.tv_album_dialog)
        rvAlbum.layoutManager = LinearLayoutManager(view.context)
        rvAlbum.addItemDecoration(DividerItemDecoration(view.context, RecyclerView.VERTICAL))
        val albums = albumDao.selectAll() as ArrayList<Album>
        adapter = AlbumItemAdapter(albums)
        adapter.setOnItemClickListener { adapter, view, position ->
            manager.setContentType(AppConfig.ROUTE_ALBUM_TO_LOCAL,
                adapter.getItem(position) as OrmTable?
            )
        }
        rvAlbum.adapter = adapter
        val skinThemeColor = ThemeSelector.getThemeColor(view.context)
        lvAlbum.hoverTextColor = skinThemeColor
        lvAlbum.setOnLetterChangeListener(object : DoraLetterView.OnLetterChangeListener {
            override fun onChanged(letter: String) {

                tvAlbumDialog.text = letter
                val position: Int
                // Branches by state or type to handle each case
                // 按状态或类型分支处理不同场景
                when (letter) {
                    "↑" -> {
                        position = 0
                    }
                    "#" -> {
                        position = adapter.itemCount - 1
                    }
                    else -> {
                        position = adapter.getPositionForSection(letter[0])
                    }
                }
                rvAlbum.scrollToPosition(position)
            }

        })
        lvAlbum.setOnTouchListener { _, event ->
            // Branches by state or type to handle each case
            // 按状态或类型分支处理不同场景
            when (event.action) {
                MotionEvent.ACTION_UP -> tvAlbumDialog.visibility = View.GONE
                MotionEvent.ACTION_DOWN -> tvAlbumDialog.visibility = View.VISIBLE
            }
            false
        }
    }
}
