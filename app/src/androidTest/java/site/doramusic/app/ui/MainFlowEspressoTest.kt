/**
 * File: MainFlowEspressoTest.kt
 * 文件：MainFlowEspressoTest.kt
 * Package: site.doramusic.app.ui
 * 包名：site.doramusic.app.ui
 * Responsibility: Main-flow Espresso UI automation: checks the six home entries, entering My Music and its filter box, and toggling dark mode in settings with immediate persistence and restore.
 * 职责：主链路 Espresso UI 自动化：校验首页六个入口、进入我的音乐列表与筛选框、设置页切换深色模式并验证即时持久化与还原。
 * Role: Instrumented test
 * 角色：插桩测试
 * Comments: English is the primary comment language; every English comment line is followed by its Simplified Chinese translation.
 * 说明：注释以英文为主，每行英文注释下方均附简体中文对照翻译。
 */
package site.doramusic.app.ui

import androidx.recyclerview.widget.RecyclerView
import androidx.test.core.app.ActivityScenario
import androidx.test.espresso.Espresso.onView
import androidx.test.espresso.action.ViewActions.click
import androidx.test.espresso.action.ViewActions.typeText
import androidx.test.espresso.assertion.ViewAssertions.matches
import androidx.test.espresso.contrib.RecyclerViewActions
import androidx.test.espresso.matcher.ViewMatchers.isDisplayed
import androidx.test.espresso.matcher.ViewMatchers.withId
import androidx.test.espresso.matcher.ViewMatchers.withText
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import org.hamcrest.core.IsNot.not

import org.junit.Test
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.runner.RunWith

import site.doramusic.app.R
import site.doramusic.app.media.TestAudioFactory
import site.doramusic.app.ui.activity.MainActivity
import site.doramusic.app.ui.activity.SettingsActivity
import site.doramusic.app.util.PrefsManager

/**
 * Main-flow UI automation (Espresso):
 * 主链路 UI 自动化（Espresso）：
 *  scan entry -> My Music list -> filter box -> toggle dark mode on the settings page
 * 扫描入口 → 我的音乐列表 → 筛选框 → 设置页切换深色模式
 *
 * Main-flow Espresso UI automation: checks the six home entries, entering My Music and its filter box, and toggling dark mode in settings with immediate persistence and restore.
 * 主链路 Espresso UI 自动化：校验首页六个入口、进入我的音乐列表与筛选框、设置页切换深色模式并验证即时持久化与还原。
 * Annotations: @RunWith.
 * 注解：@RunWith。
 * Main members: context, waitForView, deadline, shown, prefs, original.
 * 主要成员：context、waitForView、deadline、shown、prefs、original。
 * Key behavior: Wraps risky work in try/catch and degrades instead of throwing; Catches failures so the caller flow keeps running; Updates views or list rendering.
 * 关键行为：用 try/catch 包裹有风险的操作，失败时降级而非抛出异常；捕获失败，保证调用方流程继续执行；更新视图或列表渲染。
 */
@RunWith(AndroidJUnit4::class)
class MainFlowEspressoTest {

    /**
     * context: used by getInstrumentation.
     * 上下文：被 getInstrumentation 使用。
     */
    private val context = InstrumentationRegistry.getInstrumentation().targetContext

    /**
     * Waits for the view with the given id to appear (handles ViewPager smooth scroll animations)
     * 等待指定 id 的视图出现（兼容 ViewPager 平滑滚动动画）
     * Notes:
     * 说明：
     * - Wraps risky work in try/catch and degrades instead of throwing.
     * - 用 try/catch 包裹有风险的操作，失败时降级而非抛出异常。
     * - Catches failures so the caller flow keeps running.
     * - 捕获失败，保证调用方流程继续执行。
     * @param timeoutMs timeout ms collection
     * @param timeoutMs 超时 ms集合
     * @return true when the operation succeeds; false on failure or when nothing matches
     * @return 操作成功时为 true；失败或无匹配结果时为 false
     */
    private fun waitForView(id: Int, timeoutMs: Long = 8000): Boolean {
        val deadline = System.currentTimeMillis() + timeoutMs
        while (System.currentTimeMillis() < deadline) {
            try {
                var shown = false
                onView(withId(id)).check { view, _ -> shown = view.isShown }
                if (shown) return true
            } catch (_: Throwable) {
                // The view is not attached yet, keep polling
                // 视图尚未挂载，继续轮询
            }
            Thread.sleep(200)
        }
        return false
    }

    /**
     * Handles the declaration.
     * 处理该声明。
     * Notes:
     * 说明：
     * - Updates views or list rendering.
     * - 更新视图或列表渲染。
     * - Checks or requests Android runtime permissions.
     * - 检查或申请 Android 运行时权限。
     */
    @Test
    fun `首页六个入口均可展示且可进入我的音乐列表并使用筛选框`() {
        TestAudioFactory.grantMediaPermissions()
        ActivityScenario.launch(MainActivity::class.java).use {
            InstrumentationRegistry.getInstrumentation().waitForIdleSync()
            // Six home page module entries
            // 首页六个模块入口
            listOf(
                R.string.my_music, R.string.artist, R.string.album,
                R.string.folder, R.string.my_favorite, R.string.latest_play
            ).forEach { name ->
                onView(withText(name)).check(matches(isDisplayed()))
            }

            // Tap "My Music" to enter the song list
            // 点击「我的音乐」进入歌曲列表
            onView(withId(R.id.rv_home_module)).perform(
                RecyclerViewActions.actionOnItem<RecyclerView.ViewHolder>(
                    androidx.test.espresso.matcher.ViewMatchers.hasDescendant(withText(R.string.my_music)),
                    click()
                )
            )
            assertTrue("歌曲列表筛选框应出现", waitForView(R.id.et_music_filter))
            onView(withId(R.id.tv_music_filter_clear)).check(matches(not(isDisplayed())))

            // A keyword is entered: show the clear button
            // 输入关键字：显示清空按钮
            onView(withId(R.id.et_music_filter)).perform(typeText("周杰伦"))
            onView(withId(R.id.tv_music_filter_clear)).check(matches(isDisplayed()))

            // After clearing, restore the full list and hide the clear button
            // 清空后恢复完整列表，清空按钮隐藏
            onView(withId(R.id.tv_music_filter_clear)).perform(click())
            onView(withId(R.id.tv_music_filter_clear)).check(matches(not(isDisplayed())))
        }
    }

    /**
     * Handles the declaration.
     * 处理该声明。
     * Notes:
     * 说明：
     * - Wraps risky work in try/catch and degrades instead of throwing.
     * - 用 try/catch 包裹有风险的操作，失败时降级而非抛出异常。
     * - Reads or writes persisted preferences.
     * - 读写本地持久化偏好设置。
     */
    @Test
    fun `设置页切换深色模式立即持久化并可还原`() {
        val prefs = PrefsManager(context)
        val original = prefs.getDarkMode()
        try {
            ActivityScenario.launch(SettingsActivity::class.java).use {
                InstrumentationRegistry.getInstrumentation().waitForIdleSync()
                assertTrue("应展示深色模式开关行", waitForView(R.id.rl_settings_dark_mode))
                onView(withId(R.id.rl_settings_dark_mode)).perform(click())
                // After a view click the preference should flip and be persisted
                // 视图点击处理后偏好应翻转并写盘
                val changed = prefs.getDarkMode()
                assertTrue("切换后深色模式应与原值不同", changed != original)

                // Tap again to restore
                // 再点一次恢复
                onView(withId(R.id.rl_settings_dark_mode)).perform(click())
                assertEquals("再次切换应回到原值", original, prefs.getDarkMode())
            }
        } finally {
            prefs.saveDarkMode(original)
        }
    }
}