package site.doramusic.app.achievement

import dora.util.GlobalContext
import site.doramusic.app.R

/**
 * 品质：铜 / 银 / 金 / 钻 / 典藏。
 * [value] 用字符串，和 achievements.json、AchieveToast 里保持一致，序列化/传输都不用转码。
 */
enum class Rarity(val value: String, val label: String, val points: Int) {
    BRONZE("bronze", GlobalContext.get().getString(R.string.bronze), 10),
    SILVER("silver", GlobalContext.get().getString(R.string.silver), 25),
    GOLD("gold", GlobalContext.get().getString(R.string.gold), 50),
    DIAMOND("diamond", GlobalContext.get().getString(R.string.diamond), 100),
    LEGEND("legend", GlobalContext.get().getString(R.string.legend), 500);

    companion object {
        fun of(s: String): Rarity = entries.firstOrNull { it.value == s } ?: BRONZE
    }
}
