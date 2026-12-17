package site.doramusic.app.achievement.vm

import android.content.Context
import android.graphics.drawable.Drawable
import android.util.LruCache
import androidx.appcompat.content.res.AppCompatResources

/**
 * 图标小缓存：列表快速滚动时不反复 decode。
 * 只缓存「已解码的 Drawable」，容量按条数算（48 张足够覆盖一屏 + 预取）。
 */
object AchievementPrefetch {

    private val cache = LruCache<Int, Drawable>(48)

    fun warmUp(context: Context) {
        // 5 个分类图标 + 常用品质图标预热；缺资源时静默跳过
        ICONS.forEach { name ->
            val id = context.resources.getIdentifier(name, "drawable", context.packageName)
            if (id != 0) get(context, id)
        }
    }

    fun get(context: Context, resId: Int): Drawable? {
        if (resId == 0) return null
        cache.get(resId)?.let { return it }
        val d = runCatching { AppCompatResources.getDrawable(context, resId) }.getOrNull()
        if (d != null) cache.put(resId, d)
        return d
    }

    fun invalidate() = cache.evictAll()

    private val ICONS = listOf(
        "ic_ach_listen", "ic_ach_sign", "ic_ach_gallery", "ic_ach_explore", "ic_ach_master",
    )
}
