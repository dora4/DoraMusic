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
 * 主链路 UI 自动化（Espresso）：
 *  扫描入口 → 我的音乐列表 → 筛选框 → 设置页切换深色模式
 */
@RunWith(AndroidJUnit4::class)
class MainFlowEspressoTest {

    private val context = InstrumentationRegistry.getInstrumentation().targetContext

    /** 等待某个 id 的视图显示出来（兼容 ViewPager 平滑滚动动画） */
    private fun waitForView(id: Int, timeoutMs: Long = 8000): Boolean {
        val deadline = System.currentTimeMillis() + timeoutMs
        while (System.currentTimeMillis() < deadline) {
            try {
                var shown = false
                onView(withId(id)).check { view, _ -> shown = view.isShown }
                if (shown) return true
            } catch (_: Throwable) {
                // 视图尚未挂载，继续轮询
            }
            Thread.sleep(200)
        }
        return false
    }

    @Test
    fun `首页六个入口均可展示且可进入我的音乐列表并使用筛选框`() {
        TestAudioFactory.grantMediaPermissions()
        ActivityScenario.launch(MainActivity::class.java).use {
            InstrumentationRegistry.getInstrumentation().waitForIdleSync()
            // 首页六个模块入口
            listOf(
                R.string.my_music, R.string.artist, R.string.album,
                R.string.folder, R.string.my_favorite, R.string.latest_play
            ).forEach { name ->
                onView(withText(name)).check(matches(isDisplayed()))
            }

            // 点击「我的音乐」进入歌曲列表
            onView(withId(R.id.rv_home_module)).perform(
                RecyclerViewActions.actionOnItem<RecyclerView.ViewHolder>(
                    androidx.test.espresso.matcher.ViewMatchers.hasDescendant(withText(R.string.my_music)),
                    click()
                )
            )
            assertTrue("歌曲列表筛选框应出现", waitForView(R.id.et_music_filter))
            onView(withId(R.id.tv_music_filter_clear)).check(matches(not(isDisplayed())))

            // 输入关键字：显示清空按钮
            onView(withId(R.id.et_music_filter)).perform(typeText("周杰伦"))
            onView(withId(R.id.tv_music_filter_clear)).check(matches(isDisplayed()))

            // 清空后恢复完整列表，清空按钮隐藏
            onView(withId(R.id.tv_music_filter_clear)).perform(click())
            onView(withId(R.id.tv_music_filter_clear)).check(matches(not(isDisplayed())))
        }
    }

    @Test
    fun `设置页切换深色模式立即持久化并可还原`() {
        val prefs = PrefsManager(context)
        val original = prefs.getDarkMode()
        try {
            ActivityScenario.launch(SettingsActivity::class.java).use {
                InstrumentationRegistry.getInstrumentation().waitForIdleSync()
                assertTrue("应展示深色模式开关行", waitForView(R.id.rl_settings_dark_mode))
                onView(withId(R.id.rl_settings_dark_mode)).perform(click())
                // 视图点击处理后偏好应翻转并写盘
                val changed = prefs.getDarkMode()
                assertTrue("切换后深色模式应与原值不同", changed != original)

                // 再点一次恢复
                onView(withId(R.id.rl_settings_dark_mode)).perform(click())
                assertEquals("再次切换应回到原值", original, prefs.getDarkMode())
            }
        } finally {
            prefs.saveDarkMode(original)
        }
    }
}