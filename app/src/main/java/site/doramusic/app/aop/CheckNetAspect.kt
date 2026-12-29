/**
 * File: CheckNetAspect.kt
 * 文件：CheckNetAspect.kt
 * Package: n/a
 * 包名：n/a
 * Responsibility: Legacy AspectJ aspect, fully commented out: checked mobile network usage before and after @CheckNet methods and proceeded only after confirmation, kept for design reference.
 * 职责：已整体注释掉的 AspectJ 切面历史实现：原在 @CheckNet 方法前后检查移动网络并弹确认框，确认后才 proceed，现保留为设计参考。
 * Role: AOP aspect (legacy, commented out)
 * 角色：AOP 切面（历史，已整体注释）
 * Comments: English is the primary comment language; every English comment line is followed by its Simplified Chinese translation.
 * 说明：注释以英文为主，每行英文注释下方均附简体中文对照翻译。
 */
//package site.doramusic.app.aop
//
//import android.app.Activity
//import dora.util.NetUtils
//import dora.widget.DoraAlertDialog
//import org.aspectj.lang.ProceedingJoinPoint
//import org.aspectj.lang.annotation.Around
//import org.aspectj.lang.annotation.Aspect
//import site.doramusic.app.R
//
///**
// * Intercepts the download when the user is on mobile data.
// 如果用户使用移动网络下载则拦截。
// */
//@Aspect
//class CheckNetAspect {
//
//    @Around("execution(@site.doramusic.app.annotation.CheckNet * *(..))")
//    @Throws(Throwable::class)
//    fun aroundJoinPoint(joinPoint: ProceedingJoinPoint) {
//        val activity = joinPoint.target as Activity
//        if (NetUtils.isMobileConnected(activity)) {
//            DoraAlertDialog(activity)
//                .show("You are on mobile data; downloading will use a lot of traffic. Continue?") {
// .show("当前处于移动网络，下载将消耗较多流量，是否继续下载？") {
//                themeColorResId(R.color.colorPrimary)
//                positiveListener {
//                    joinPoint.proceed()
//                }
//            }
//        } else {
//            joinPoint.proceed()
//        }
//    }
//}