/**
 * File: UIViewFolder.kt
 * 文件：UIViewFolder.kt
 * Package: site.doramusic.app.ui.layout
 * 包名：site.doramusic.app.ui.layout
 * Responsibility: Folder content view: shows the song list for a directory.
 * 职责：文件夹内容视图：按目录展示歌曲列表。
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
import site.doramusic.app.db.Folder
import site.doramusic.app.ui.UIFactory
import site.doramusic.app.ui.UIManager
import site.doramusic.app.ui.adapter.FolderItemAdapter
import site.doramusic.app.util.ThemeSelector
import java.util.*

/**
 * UIViewFolder — Core logic / engine.
 * UIViewFolder — 核心逻辑 / 引擎。
 * Folder content view: shows the song list for a directory.
 * 文件夹内容视图：按目录展示歌曲列表。
 * Main members: statusBarFolder, titleBar, adapter, rvFolder, lvFolder, tvFolderDialog, folderDao, getView.
 * 主要成员：statusBarFolder、titleBar、adapter、rvFolder、lvFolder、tvFolderDialog、folderDao、getView。
 * Key behavior: Reads or writes the local ORM/SQLite database; Updates views or list rendering.
 * 关键行为：读写本地 ORM/SQLite 数据库；更新视图或列表渲染。
 */
class UIViewFolder(drawer: IPlayerLyricDrawer, manager: UIManager) : UIFactory(drawer, manager) {

    /**
     * status bar folder: used by findViewById, LayoutParams, applyViewTheme; type View.
     * 状态栏文件夹：被 findViewById、LayoutParams、applyViewTheme 使用；类型为 View。
     */
    private lateinit var statusBarFolder: View

    /**
     * title bar: used by findViewById, applyViewTheme, setOnIconClickListener; type DoraTitleBar.
     * 标题栏：被 findViewById、applyViewTheme、setOnIconClickListener 使用；类型为 DoraTitleBar。
     */
    private lateinit var titleBar: DoraTitleBar

    /**
     * adapter: used by getItem; type FolderItemAdapter.
     * 适配器：被 getItem 使用；类型为 FolderItemAdapter。
     */
    private lateinit var adapter: FolderItemAdapter

    /**
     * rv folder: used by findViewById, addItemDecoration; type RecyclerView.
     * rv 文件夹：被 findViewById、addItemDecoration 使用；类型为 RecyclerView。
     */
    private lateinit var rvFolder: RecyclerView

    /**
     * lv folder: used by findViewById, setOnLetterChangeListener; type DoraLetterView.
     * lv 文件夹：被 findViewById、setOnLetterChangeListener 使用；类型为 DoraLetterView。
     */
    private lateinit var lvFolder: DoraLetterView

    /**
     * tv folder dialog: used by findViewById; type TextView.
     * tv 文件夹对话框：被 findViewById 使用；类型为 TextView。
     */
    private lateinit var tvFolderDialog: TextView

    /**
     * folder dao: used by getDao, selectAll; initialized to DaoFactory.getDao(Folder::class.java).
     * 文件夹 DAO：被 getDao、selectAll 使用；初始值为 DaoFactory.getDao(Folder::class.java)。
     */
    private val folderDao = DaoFactory.getDao(Folder::class.java)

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
        val view = inflater.inflate(R.layout.view_ui_folder, null)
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
        statusBarFolder = view.findViewById(R.id.statusbar_folder)
        statusBarFolder.layoutParams = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT,
                getStatusBarHeight())
        ThemeSelector.applyViewThemeStyle(statusBarFolder)
        lvFolder = view.findViewById(R.id.lv_folder)
        tvFolderDialog = view.findViewById(R.id.tv_folder_dialog)
        titleBar = view.findViewById(R.id.titlebar_folder)
        ThemeSelector.applyViewThemeStyle(titleBar)
        titleBar.setOnIconClickListener(object : DoraTitleBar.OnIconClickListener {

            override fun onIconBackClick(icon: AppCompatImageView) {
                manager.setCurrentItem()
            }

            override fun onIconMenuClick(position: Int, icon: AppCompatImageView) {
            }
        })
        val folders = folderDao.selectAll() as ArrayList<Folder>
        adapter = FolderItemAdapter(folders)
        adapter.setOnItemClickListener { adapter, view, position ->
            manager.setContentType(AppConfig.ROUTE_FOLDER_TO_LOCAL,
                adapter.getItem(position) as OrmTable?
            )
        }
        rvFolder = view.findViewById(R.id.rv_folder)
        rvFolder.layoutManager = LinearLayoutManager(manager.view.context)
        rvFolder.addItemDecoration(DividerItemDecoration(manager.view.context, RecyclerView.VERTICAL))
        rvFolder.adapter = adapter

        val skinThemeColor = ThemeSelector.getThemeColor(view.context)
        lvFolder.hoverTextColor = skinThemeColor
        lvFolder.setOnLetterChangeListener(object : DoraLetterView.OnLetterChangeListener {
            override fun onChanged(letter: String) {
                tvFolderDialog.text = letter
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
                rvFolder.scrollToPosition(position)
            }

        })
        lvFolder.setOnTouchListener { _, event ->
            // Branches by state or type to handle each case
            // 按状态或类型分支处理不同场景
            when (event.action) {
                MotionEvent.ACTION_UP -> tvFolderDialog.visibility = View.GONE
                MotionEvent.ACTION_DOWN -> tvFolderDialog.visibility = View.VISIBLE
            }
            false
        }
    }
}
