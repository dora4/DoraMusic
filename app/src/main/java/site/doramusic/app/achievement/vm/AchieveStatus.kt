package site.doramusic.app.achievement.vm

/** 成就状态常量，UI 与引擎共用，避免各处写 0/1/2 */
object AchieveStatus {
    const val ONGOING = 0
    const val CLAIMABLE = 1
    const val CLAIMED = 2
}
