/**
 * File: SingleClickAspect.kt
 * 文件：SingleClickAspect.kt
 * Package: n/a
 * 包名：n/a
 * Responsibility: Legacy AspectJ single-click aspect, fully commented out: blocked rapid repeat taps within a 500ms window, kept for design reference.
 * 职责：已整体注释掉的单次点击 AspectJ 切面历史实现：原以 500ms 时间窗拦截快速重复点击，现保留为设计参考。
 * Role: AOP aspect (legacy, commented out)
 * 角色：AOP 切面（历史，已整体注释）
 * Comments: English is the primary comment language; every English comment line is followed by its Simplified Chinese translation.
 * 说明：注释以英文为主，每行英文注释下方均附简体中文对照翻译。
 */
//package site.doramusic.app.aop
//
//import dora.util.LogUtils
//import org.aspectj.lang.ProceedingJoinPoint
//import org.aspectj.lang.annotation.Around
//import org.aspectj.lang.annotation.Aspect
//import org.aspectj.lang.annotation.Pointcut
//
///**
// * @SingleClick is woven into the source at compile time via an AOP aspect to prevent double taps.
// 能过注解@SingleClick aop切片的方式在编译期间织入源代码中，防止二次点击。
// */
//@Aspect
//class SingleClickAspect {
//
//    private var lastClickTime: Long = 0
//
//    @Pointcut("execution(@site.doramusic.app.annotation.SingleClick * *(..))")
//    fun singleClick() {
//    }
//
//    @Around("singleClick()")
//    @Throws(Throwable::class)
//    fun aroundPointMethod(joinPoint: ProceedingJoinPoint) {
//        if (isFastClick) {
//            LogUtils.e("Your fingers are faster than the debounce")
// LogUtils.e("您的手速太赞了")
//            return
//        }
//        joinPoint.proceed()
//    }
//
//    private val isFastClick: Boolean
//        get() {
//            val currentClickTime = System.currentTimeMillis()
//            val flag = currentClickTime - lastClickTime < MIN_DELAY_TIME
//            lastClickTime = currentClickTime
//            return flag
//        }
//
//    companion object {
//        private const val MIN_DELAY_TIME = 500
//    }
//}