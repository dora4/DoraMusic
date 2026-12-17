package site.doramusic.app.achievement.vm

/**
 * 等级卡模型。progress 是「本级内进度」，0f..1f，直接绑进度条。
 */
data class LevelVM(
    val level: Int = 1,
    val name: String = "",
    val points: Int = 0,
    val nextThreshold: Int = 50,
    val progress: Float = 0f,
) {
    val levelText: String get() = "Lv.$level"
    val thresholdText: String get() = "$points / $nextThreshold 成就点"

    companion object {
        private val NAMES = listOf(
            "初识旋律", "耳畔微光", "旋律同行", "乐章渐起", "掌声响起",
            "金曲收藏家", "殿堂听众", "音乐旅人", "传奇聆听者", "成就殿堂",
        )

        fun placeholder() = LevelVM(name = NAMES.first())

        fun nameOf(level: Int): String = NAMES.getOrElse(level - 1) { NAMES.last() }
    }
}
