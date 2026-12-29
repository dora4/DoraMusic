/**
 * File: TimeTraceAspect.kt
 * 文件：TimeTraceAspect.kt
 * Package: n/a
 * 包名：n/a
 * Responsibility: Legacy AspectJ method-timing aspect, fully commented out: logged class, line, method and duration in debug builds only, kept for design reference.
 * 职责：已整体注释掉的方法耗时 AspectJ 切面历史实现：原仅在 DEBUG 构建下记录类名、行号、方法名与耗时，现保留为设计参考。
 * Role: AOP aspect (legacy, commented out)
 * 角色：AOP 切面（历史，已整体注释）
 * Comments: English is the primary comment language; every English comment line is followed by its Simplified Chinese translation.
 * 说明：注释以英文为主，每行英文注释下方均附简体中文对照翻译。
 */
//package site.doramusic.app.aop
//
//import android.util.Log
//import org.aspectj.lang.ProceedingJoinPoint
//import org.aspectj.lang.annotation.Around
//import org.aspectj.lang.annotation.Aspect
//import org.aspectj.lang.annotation.Pointcut
//import org.aspectj.lang.reflect.MethodSignature
//import org.aspectj.lang.reflect.SourceLocation
//import site.doramusic.app.BuildConfig
//
///**
// * Prints method execution time.
// 打印方法执行时间。
// */
//@Aspect
//internal class TimeTraceAspect {
//
//    @Pointcut("execution(@site.doramusic.app.annotation.TimeTrace * *(..))")
//    fun methodAnnotated() {
//    }
//
//    @Around("methodAnnotated()")
//    @Throws(Throwable::class)
//    fun methodTimeTrace(joinPoint: ProceedingJoinPoint) {
//        if (BuildConfig.DEBUG) {
//            val methodSignature: MethodSignature = joinPoint.signature as MethodSignature
//            val methodLocation: SourceLocation = joinPoint.sourceLocation
//            val methodLine = methodLocation.line
//            val className = methodSignature.declaringType.simpleName
//            val methodName = methodSignature.name
//            val startTime = System.currentTimeMillis()
//            joinPoint.proceed()
//            val duration: Long = System.currentTimeMillis() - startTime
//            Log.d("TimeTrace", String.format("ClassName:[%s],Line:[%s],Method:[%s],[%s] took:[%dms]", className, methodLine, methodName, duration))
// Log.d("TimeTrace", String.format("ClassName:【%s】,Line:【%s】,Method:【%s】,【%s】耗时:【%dms】", className, methodLine, methodName, duration))
//        } else {
//            joinPoint.proceed()
//        }
//    }
//}