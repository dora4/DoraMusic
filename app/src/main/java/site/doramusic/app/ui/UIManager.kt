/**
 * File: UIManager.kt
 * 文件：UIManager.kt
 * Package: site.doramusic.app.ui
 * 包名：site.doramusic.app.ui
 * Responsibility: Main content area manager: coordinates the primary/secondary ViewPager adapters, page switching, back handling and page disposal, including scroll-state and page-selection listeners.
 * 职责：主界面内容区管理器：管理主/次级 ViewPager 适配器与页面切换、返回处理及页面销毁，包含滑动状态与选中页监听器。
 * Role: Core logic / engine
 * 角色：核心逻辑 / 引擎
 * Comments: English is the primary comment language; every English comment line is followed by its Simplified Chinese translation.
 * 说明：注释以英文为主，每行英文注释下方均附简体中文对照翻译。
 */
package site.doramusic.app.ui

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.LinearLayout
import androidx.viewpager.widget.PagerAdapter
import androidx.viewpager.widget.ViewPager
import dora.db.table.OrmTable
import dora.util.RxBus
import site.doramusic.app.R
import site.doramusic.app.conf.AppConfig
import site.doramusic.app.event.RefreshHomeItemEvent
import site.doramusic.app.ui.activity.MainActivity
import site.doramusic.app.ui.layout.IPlayerLyricDrawer
import site.doramusic.app.ui.layout.UIViewAlbum
import site.doramusic.app.ui.layout.UIViewArtist
import site.doramusic.app.ui.layout.UIViewFolder
import site.doramusic.app.ui.layout.UIViewMusic

/**
 * UIManager — Core logic / engine.
 * UIManager — 核心逻辑 / 引擎。
 * Main content area manager: coordinates the primary/secondary ViewPager adapters, page switching, back handling and page disposal, including scroll-state and page-selection listeners.
 * 主界面内容区管理器：管理主/次级 ViewPager 适配器与页面切换、返回处理及页面销毁，包含滑动状态与选中页监听器。
 * Main members: drawer, view, factory, mainViewPager, secondaryViewPager, mainViews, secondaryViews, inflater.
 * 主要成员：drawer、view、factory、mainViewPager、secondaryViewPager、mainViews、secondaryViews、inflater。
 * Key behavior: Reads or writes the local ORM/SQLite database; Publishes an event to subscribers.
 * 关键行为：读写本地 ORM/SQLite 数据库；向订阅方发布事件。
 */
class UIManager(private var drawer: IPlayerLyricDrawer,
                // Used externally, cannot be private
                // 外部要用，不能private
                val view: View) : AppConfig, OnBackListener {

    /**
     * factory: current page factory, cleared after dispose; initialized to null; type UIFactory?.
     * 工厂：当前页面工厂，释放后置空；初始值为 null；类型为 UIFactory?。
     */
    private var factory: UIFactory? = null

    /**
     * main page listener: registered in init and removed in dispose; type ViewPager.OnPageChangeListener.
     * 主分页监听器：init 中注册、dispose 中移除；类型为 ViewPager.OnPageChangeListener。
     */
    private val mainPageListener: ViewPager.OnPageChangeListener = OnPageChangeListenerMain()

    /**
     * secondary page listener: registered in init and removed in dispose; type ViewPager.OnPageChangeListener.
     * 次分页监听器：init 中注册、dispose 中移除；类型为 ViewPager.OnPageChangeListener。
     */
    private val secondaryPageListener: ViewPager.OnPageChangeListener = OnPageChangeListenerSecondary()

    /**
     * is disposed: guards against releasing twice; initialized to false; type Boolean.
     * 判断已释放：防止重复释放；初始值为 false；类型为 Boolean。
     */
    private var isDisposed: Boolean = false

    /**
     * main view pager: used by setCurrentItem, removeAllViews; type ViewPager.
     * main 视图分页：被 setCurrentItem、removeAllViews 使用；类型为 ViewPager。
     */
    private lateinit var mainViewPager: ViewPager

    /**
     * secondary view pager: used by setCurrentItem; type ViewPager.
     * secondary 视图分页：被 setCurrentItem 使用；类型为 ViewPager。
     */
    private lateinit var secondaryViewPager: ViewPager

    /**
     * main views: used by clear, add; initialized to arrayListOf(); type ArrayList<View>.
     * main views：被 clear、add 使用；初始值为 arrayListOf()；类型为 ArrayList<View>。
     */
    private var mainViews: ArrayList<View> = arrayListOf()

    /**
     * secondary views: initialized to arrayListOf(); type ArrayList<View>.
     * secondary views：初始值为 arrayListOf()；类型为 ArrayList<View>。
     */
    private var secondaryViews: ArrayList<View> = arrayListOf()

    /**
     * inflater: used by from, inflate; initialized to LayoutInflater.from(view.context); type LayoutInflater.
     * inflater：被 from、inflate 使用；初始值为 LayoutInflater.from(view.context)；类型为 LayoutInflater。
     */
    val inflater: LayoutInflater = LayoutInflater.from(view.context)

    /**
     * is local: initialized to mainViewPager.currentItem == 0; type Boolean get().
     * 判断本地：初始值为 mainViewPager.currentItem == 0；类型为 Boolean get()。
     */
    val isLocal: Boolean
        get() = mainViewPager.currentItem == 0

    init {
        init()
    }

    /**
     * Companion object — Core logic / engine.
     * 伴生对象 — 核心逻辑 / 引擎。
     * Main content area manager: coordinates the primary/secondary ViewPager adapters, page switching, back handling and page disposal, including scroll-state and page-selection listeners.
     * 主界面内容区管理器：管理主/次级 ViewPager 适配器与页面切换、返回处理及页面销毁，包含滑动状态与选中页监听器。
     * Main members: PAGE_MAIN, PAGE_SECONDARY.
     * 主要成员：PAGE_MAIN、PAGE_SECONDARY。
     */
    companion object {
        
        /**
         * page main: immutable constant; initialized to 0.
         * page main：不可变常量；初始值为 0。
         */
        const val PAGE_MAIN = 0
        /**
         * page secondary: immutable constant; initialized to 1.
         * page secondary：不可变常量；初始值为 1。
         */
        const val PAGE_SECONDARY = 1
    }

    /**
     * Sets current item.
     * 设置当前条目。
     * Notes:
     * 说明：
     * - Publishes an event to subscribers.
     * - 向订阅方发布事件。
     */
    fun setCurrentItem() {
        if (secondaryViewPager.childCount > 0) {
            secondaryViewPager.setCurrentItem(0, true)
        } else {
            mainViewPager.setCurrentItem(0, true)
            // Refreshing the UI is required when returning to the home page
            // 返回首页要刷新界面
            RxBus.getInstance().post(RefreshHomeItemEvent())
        }
    }

    /**
     * Finds view by ID.
     * 查找视图按 ID。
     * @param id identifier of the target record
     * @param id 目标记录的标识符
     * @return the resulting view
     * @return 返回视图
     */
    private fun findViewById(id: Int): View {
        return view.findViewById(id)
    }

    /**
     * Sets content type.
     * 设置内容类型。
     * @param type type discriminator
     * @param type 类型标识
     */
    // the passed view and type can be handled separately here
    // 此处可对传入的 view 与 type 分别处理
    fun setContentType(type: Int) {
        setContentType(type, null)
    }

    /**
     * Sets content type.
     * 设置内容类型。
     * Notes:
     * 说明：
     * - Reads or writes the local ORM/SQLite database.
     * - 读写本地 ORM/SQLite 数据库。
     * @param type type discriminator
     * @param type 类型标识
     * @param table table (OrmTable?)
     * @param table 表（OrmTable?）
     */
    fun setContentType(type: Int, table: OrmTable?) {
        // Release the previous page before building a new one, preventing duplicate Rx subscriptions and leaked views
        // 构建新页面前先释放上一个页面，避免 Rx 订阅重复注册与视图泄漏
        releaseFactory()
        (view.context as IBackNavigator).registerBackListener(this)
        val transView = inflater.inflate(
                R.layout.view_vp_trans, null) as LinearLayout
        // Branches by state or type to handle each case
        // 按状态或类型分支处理不同场景
        when (type) {
            AppConfig.ROUTE_START_FROM_LOCAL -> {
                val pageFactory = UIViewMusic(drawer, this)
                factory = pageFactory
                val contentView = pageFactory.getView(AppConfig.ROUTE_START_FROM_LOCAL)
                mainViewPager.visibility = View.VISIBLE
                mainViews.clear()
                mainViewPager.removeAllViews()
                mainViews.add(transView)
                mainViews.add(contentView)
                mainViewPager.adapter = ViewPagerAdapter(mainViews)
                mainViewPager.setCurrentItem(PAGE_SECONDARY, true)
            }
            AppConfig.ROUTE_START_FROM_FAVORITE -> {
                val pageFactory = UIViewMusic(drawer, this)
                factory = pageFactory
                val contentView = pageFactory.getView(AppConfig.ROUTE_START_FROM_FAVORITE)
                mainViewPager.visibility = View.VISIBLE
                mainViews.clear()
                mainViewPager.removeAllViews()
                mainViews.add(transView)
                mainViews.add(contentView)
                mainViewPager.adapter = ViewPagerAdapter(mainViews)
                mainViewPager.setCurrentItem(PAGE_SECONDARY, true)
            }
            AppConfig.ROUTE_START_FROM_LATEST -> {
                val pageFactory = UIViewMusic(drawer, this)
                factory = pageFactory
                val contentView = pageFactory.getView(AppConfig.ROUTE_START_FROM_LATEST)
                mainViewPager.visibility = View.VISIBLE
                mainViews.clear()
                mainViewPager.removeAllViews()
                mainViews.add(transView)
                mainViews.add(contentView)
                mainViewPager.adapter = ViewPagerAdapter(mainViews)
                mainViewPager.setCurrentItem(PAGE_SECONDARY, true)
            }
            AppConfig.ROUTE_START_FROM_FOLDER -> {
                val pageFactory = UIViewFolder(drawer, this)
                factory = pageFactory
                val contentView = pageFactory.getView(AppConfig.ROUTE_START_FROM_FOLDER)
                mainViewPager.visibility = View.VISIBLE
                mainViews.clear()
                mainViewPager.removeAllViews()
                mainViews.add(transView)
                mainViews.add(contentView)
                mainViewPager.adapter = ViewPagerAdapter(mainViews)
                mainViewPager.setCurrentItem(PAGE_SECONDARY, true)
            }
            AppConfig.ROUTE_START_FROM_ARTIST -> {
                val pageFactory = UIViewArtist(drawer, this)
                factory = pageFactory
                val contentView = pageFactory.getView(AppConfig.ROUTE_START_FROM_ARTIST)
                mainViewPager.visibility = View.VISIBLE
                mainViews.clear()
                mainViewPager.removeAllViews()
                mainViews.add(transView)
                mainViews.add(contentView)
                mainViewPager.adapter = ViewPagerAdapter(mainViews)
                mainViewPager.setCurrentItem(PAGE_SECONDARY, true)
            }
            AppConfig.ROUTE_START_FROM_ALBUM -> {
                val pageFactory = UIViewAlbum(drawer, this)
                factory = pageFactory
                val contentView = pageFactory.getView(AppConfig.ROUTE_START_FROM_ALBUM)
                mainViewPager.visibility = View.VISIBLE
                mainViews.clear()
                mainViewPager.removeAllViews()
                mainViews.add(transView)
                mainViews.add(contentView)
                mainViewPager.adapter = ViewPagerAdapter(mainViews)
                mainViewPager.setCurrentItem(PAGE_SECONDARY, true)
            }
            AppConfig.ROUTE_FOLDER_TO_LOCAL -> {
                val pageFactory = UIViewMusic(drawer, this)
                factory = pageFactory
                val contentView = pageFactory.getView(AppConfig.ROUTE_START_FROM_FOLDER, table)
                secondaryViewPager.visibility = View.VISIBLE
                secondaryViews.clear()
                secondaryViewPager.removeAllViews()
                secondaryViews.add(transView)
                secondaryViews.add(contentView)
                secondaryViewPager.adapter = ViewPagerAdapter(secondaryViews)
                secondaryViewPager.setCurrentItem(PAGE_SECONDARY, true)
            }
            AppConfig.ROUTE_ARTIST_TO_LOCAL -> {
                val pageFactory = UIViewMusic(drawer, this)
                factory = pageFactory
                val contentView = pageFactory.getView(AppConfig.ROUTE_START_FROM_ARTIST, table)
                secondaryViewPager.visibility = View.VISIBLE
                secondaryViews.clear()
                secondaryViewPager.removeAllViews()
                secondaryViews.add(transView)
                secondaryViews.add(contentView)
                secondaryViewPager.adapter = ViewPagerAdapter(secondaryViews)
                secondaryViewPager.setCurrentItem(PAGE_SECONDARY, true)
            }
            AppConfig.ROUTE_ALBUM_TO_LOCAL -> {
                val pageFactory = UIViewMusic(drawer, this)
                factory = pageFactory
                val contentView = pageFactory.getView(AppConfig.ROUTE_START_FROM_ALBUM, table)
                secondaryViewPager.visibility = View.VISIBLE
                secondaryViews.clear()
                secondaryViewPager.removeAllViews()
                secondaryViews.add(transView)
                secondaryViews.add(contentView)
                secondaryViewPager.adapter = ViewPagerAdapter(secondaryViews)
                secondaryViewPager.setCurrentItem(PAGE_SECONDARY, true)
            }
        }
    }

    /**
     * Callback for back.
     * back的回调。
     * @return the resulting fun
     * @return 返回函数
     */
    override fun onBack() {
        if (secondaryViewPager.isShown) {
            secondaryViewPager.setCurrentItem(PAGE_MAIN, true)
        } else if (mainViewPager.isShown) {
            mainViewPager.setCurrentItem(PAGE_MAIN, true)
        }
    }

    /**
     * Releases the current page factory and its Rx subscriptions, handlers and scopes.
     * 释放当前页面工厂及其 Rx 订阅、Handler 与协程作用域。
     * Safe to call when no page has been created yet.
     * 尚未创建页面时调用也是安全的。
     * @return the resulting fun
     * @return 返回函数
     */
    private fun releaseFactory() {
        factory?.dispose()
        factory = null
    }

    /**
     * Releases all resources held by the manager when the host page is destroyed.
     * 宿主页面销毁时释放管理器持有的全部资源。
     * Disposes the active page, removes page listeners, clears the pagers and unregisters the back listener.
     * 释放活动页面、移除分页监听、清空分页容器并注销返回监听。
     * Idempotent: repeated calls are ignored.
     * 幂等：重复调用会被忽略。
     * @return the resulting fun
     * @return 返回函数
     */
    fun dispose() {
        if (isDisposed) {
            return
        }
        isDisposed = true
        // Release the page created by setContentType first
        // 先释放 setContentType 创建的页面
        releaseFactory()
        // Detach listeners so the destroyed view tree is not referenced again
        // 解绑监听器，避免再次引用已销毁的视图树
        mainViewPager.removeOnPageChangeListener(mainPageListener)
        secondaryViewPager.removeOnPageChangeListener(secondaryPageListener)
        mainViewPager.adapter = null
        secondaryViewPager.adapter = null
        mainViewPager.removeAllViews()
        secondaryViewPager.removeAllViews()
        mainViews.clear()
        secondaryViews.clear()
        (view.context as? IBackNavigator)?.unregisterBackListener(this)
    }

    /**
     * ViewPagerAdapter — List adapter.
     * ViewPagerAdapter — 列表适配器。
     * Main content area manager: coordinates the primary/secondary ViewPager adapters, page switching, back handling and page disposal, including scroll-state and page-selection listeners.
     * 主界面内容区管理器：管理主/次级 ViewPager 适配器与页面切换、返回处理及页面销毁，包含滑动状态与选中页监听器。
     * Main members: ViewPagerAdapter, pageViews, destroyItem, instantiateItem, getCount, isViewFromObject.
     * 主要成员：ViewPagerAdapter、pageViews、destroyItem、instantiateItem、getCount、isViewFromObject。
     */
    private inner class ViewPagerAdapter(private val pageViews: List<View>) : PagerAdapter() {
        /**
         * Destroys item.
         * 销毁条目。
         * @param container container (ViewGroup)
         * @param container container 参数（类型 ViewGroup）
         * @param position playback position in milliseconds
         * @param position 以毫秒为单位的播放位置
         * @param object object (Any)
         * @param object object 参数（类型 Any）
         * @return the resulting fun
         * @return 返回函数
         */
        override fun destroyItem(container: ViewGroup, position: Int, `object`: Any) {
            container.removeView(pageViews[position])
        }

        /**
         * Handles instantiate item.
         * 处理instantiate 条目。
         * @param container container (ViewGroup)
         * @param container container 参数（类型 ViewGroup）
         * @param position playback position in milliseconds
         * @param position 以毫秒为单位的播放位置
         * @return the resulting any
         * @return 返回any
         */
        override fun instantiateItem(container: ViewGroup, position: Int): Any {
            container.addView(pageViews[position])
            return pageViews[position]
        }

        /**
         * Returns count.
         * 返回数量。
         * @return the resulting int
         * @return 返回int
         */
        override fun getCount(): Int {
            return pageViews.size
        }

        /**
         * Checks whether view from object.
         * 判断是否视图从 object。
         * @param view the target View
         * @param view 目标视图
         * @param obj obj (Any)
         * @param obj obj 参数（类型 Any）
         * @return true when view from object holds
         * @return 当视图从 object成立时为 true
         */
        override fun isViewFromObject(view: View, obj: Any): Boolean {
            return view === obj
        }
    }

    /**
     * Initializes the component.
     * 初始化组件。
     * @return the resulting fun
     * @return 返回函数
     */
    private fun init() {
        mainViewPager = findViewById(R.id.vp_home_main) as ViewPager
        secondaryViewPager = findViewById(R.id.vp_home_secondary) as ViewPager
        mainViews = ArrayList()
        secondaryViews = ArrayList()
        mainViewPager.addOnPageChangeListener(mainPageListener)
        secondaryViewPager.addOnPageChangeListener(secondaryPageListener)
    }

    /**
     * OnPageChangeListenerMain — Core logic / engine.
     * OnPageChangeListenerMain — 核心逻辑 / 引擎。
     * Main content area manager: coordinates the primary/secondary ViewPager adapters, page switching, back handling and page disposal, including scroll-state and page-selection listeners.
     * 主界面内容区管理器：管理主/次级 ViewPager 适配器与页面切换、返回处理及页面销毁，包含滑动状态与选中页监听器。
     * Main members: OnPageChangeListenerMain, onPageScrolled, onPageScrollStateChanged, onPageSelected.
     * 主要成员：OnPageChangeListenerMain、onPageScrolled、onPageScrollStateChanged、onPageSelected。
     */
    private inner class OnPageChangeListenerMain : ViewPager.OnPageChangeListener {
        /**
         * on page scrolled: initialized to -1.
         * on page scrolled：初始值为 -1。
         */
        var onPageScrolled = -1
        /**
         * Callback for page scroll state changed.
         * page 滚动状态变化的回调。
         * @param state the state to apply
         * @param state 要设置的状态
         * @return the resulting fun
         * @return 返回函数
         */
        // Called when the scroll state changes
        // 当滑动状态改变时调用
        override fun onPageScrollStateChanged(state: Int) {
            if (onPageScrolled == 0 && state == 0) {
                (view.context as MainActivity).unregisterBackListener(this@UIManager)
                mainViewPager.removeAllViews()
                mainViewPager.visibility = View.INVISIBLE
                // The page returned to home and was detached: release its subscriptions
                // 页面已返回首页并从容器移除：释放其订阅
                releaseFactory()
            }
        }

        /**
         * Callback for page scrolled.
         * page scrolled的回调。
         * @param position playback position in milliseconds
         * @param position 以毫秒为单位的播放位置
         * @param positionOffset position offset (Float)
         * @param positionOffset 位置 offset（Float）
         * @param positionOffsetPixels position offset pixels collection
         * @param positionOffsetPixels 位置 offset pixels集合
         * @return the resulting fun
         * @return 返回函数
         */
        // Called when the current page is swiped
        // 当当前页面被滑动时调用
        override fun onPageScrolled(position: Int, positionOffset: Float, positionOffsetPixels: Int) {
            onPageScrolled = position
        }

        /**
         * Callback for page selected.
         * page 选中的的回调。
         * @param position playback position in milliseconds
         * @param position 以毫秒为单位的播放位置
         * @return the resulting fun
         * @return 返回函数
         */
        // Called when a new page is selected
        // 当新的页面被选中时调用
        override fun onPageSelected(position: Int) {
        }
    }

    /**
     * OnPageChangeListenerSecondary — Core logic / engine.
     * OnPageChangeListenerSecondary — 核心逻辑 / 引擎。
     * Main content area manager: coordinates the primary/secondary ViewPager adapters, page switching, back handling and page disposal, including scroll-state and page-selection listeners.
     * 主界面内容区管理器：管理主/次级 ViewPager 适配器与页面切换、返回处理及页面销毁，包含滑动状态与选中页监听器。
     * Main members: OnPageChangeListenerSecondary, onPageScrolled, onPageScrollStateChanged, onPageSelected.
     * 主要成员：OnPageChangeListenerSecondary、onPageScrolled、onPageScrollStateChanged、onPageSelected。
     */
    private inner class OnPageChangeListenerSecondary : ViewPager.OnPageChangeListener {
        /**
         * on page scrolled: initialized to -1.
         * on page scrolled：初始值为 -1。
         */
        var onPageScrolled = -1
        /**
         * Callback for page scroll state changed.
         * page 滚动状态变化的回调。
         * @param state the state to apply
         * @param state 要设置的状态
         * @return the resulting fun
         * @return 返回函数
         */
        // Called when the scroll state changes
        // 当滑动状态改变时调用
        override fun onPageScrollStateChanged(state: Int) {
            if (onPageScrolled == 0 && state == 0) {
                secondaryViewPager.removeAllViews()
                secondaryViewPager.visibility = View.INVISIBLE
                // The secondary page was detached: release its subscriptions
                // 次级页面已从容器移除：释放其订阅
                releaseFactory()
            }
        }

        /**
         * Callback for page scrolled.
         * page scrolled的回调。
         * @param position playback position in milliseconds
         * @param position 以毫秒为单位的播放位置
         * @param positionOffset position offset (Float)
         * @param positionOffset 位置 offset（Float）
         * @param positionOffsetPixels position offset pixels collection
         * @param positionOffsetPixels 位置 offset pixels集合
         * @return the resulting fun
         * @return 返回函数
         */
        // Called when the current page is swiped
        // 当当前页面被滑动时调用
        override fun onPageScrolled(position: Int, positionOffset: Float, positionOffsetPixels: Int) {
            onPageScrolled = position
        }

        /**
         * Callback for page selected.
         * page 选中的的回调。
         * @param position playback position in milliseconds
         * @param position 以毫秒为单位的播放位置
         * @return the resulting fun
         * @return 返回函数
         */
        // Called when a new page is selected
        // 当新的页面被选中时调用
        override fun onPageSelected(position: Int) {}
    }
}