/**
 * File: CheckPermissionAspect.kt
 * 文件：CheckPermissionAspect.kt
 * Package: n/a
 * 包名：n/a
 * Responsibility: Legacy AspectJ permission aspect, fully commented out: showed the privacy dialog, requested permissions via XXPermissions after consent and jumped to system settings when permanently denied, kept for design reference.
 * 职责：已整体注释掉的 AspectJ 动态权限切面历史实现：原先展示隐私协议弹窗，用户同意后通过 XXPermissions 申请权限，永久拒绝时跳转系统设置，现保留为设计参考。
 * Role: AOP aspect (legacy, commented out)
 * 角色：AOP 切面（历史，已整体注释）
 * Comments: English is the primary comment language; every English comment line is followed by its Simplified Chinese translation.
 * 说明：注释以英文为主，每行英文注释下方均附简体中文对照翻译。
 */
//package site.doramusic.app.aop
//
//import android.app.Activity
//import com.alibaba.android.arouter.launcher.ARouter
//import com.hjq.permissions.OnPermissionCallback
//import com.hjq.permissions.XXPermissions
//import dora.util.ToastUtils
//import org.aspectj.lang.ProceedingJoinPoint
//import org.aspectj.lang.annotation.Around
//import org.aspectj.lang.annotation.Aspect
//import org.aspectj.lang.annotation.Pointcut
//import site.doramusic.app.annotation.RequirePermission
//import site.doramusic.app.conf.ARoutePath
//import site.doramusic.app.ui.fragment.ProtocolFragment
//
///**
// * Runtime permission requests on Android 6.0+.
// Android 6.0以上动态权限申请。
// */
//@Aspect
//class CheckPermissionAspect {
//    @Pointcut("execution(@site.doramusic.app.annotation.RequirePermission * *(..)) && @annotation(permission)")
//    fun checkPermission(permission: RequirePermission) {
//    }
//
//    @Around("checkPermission(permission)")
//    @Throws(Throwable::class)
//    fun aroundJoinPoint(joinPoint: ProceedingJoinPoint, permission: RequirePermission) {
//        val activity = joinPoint.target as Activity
//        if (XXPermissions.isGranted(activity, *permission.value)) {
//            joinPoint.proceed() // permission granted, run the original method
// joinPoint.proceed() //获得权限，执行原方法
//        } else {
//            // show privacy permission
// 显示隐私权限
//            val dialog: ProtocolFragment = ProtocolFragment.newInstance()
//            dialog.setCallback(object : ProtocolFragment.Callback {
//                override fun onAgree() {
//                    XXPermissions.with(activity)
//                        .permission(*permission.value)
//                        .request(object : OnPermissionCallback {
//                            override fun onGranted(
//                                permissions: MutableList<String>,
//                                allGranted: Boolean
//                            ) {
//                                try {
//                                    joinPoint.proceed() // permission granted, run the original method
// joinPoint.proceed() //获得权限，执行原方法
//                                } catch (throwable: Throwable) {
//                                    throwable.printStackTrace()
//                                }
//                            }
//
//                            override fun onDenied(
//                                permissions: MutableList<String>,
//                                doNotAskAgain: Boolean
//                            ) {
//                                if (XXPermissions.isPermanentDenied(activity, permissions)) { // if permanently denied, open the app permission settings page
// if (XXPermissions.isPermanentDenied(activity, permissions)) { // 如果是被永久拒绝就跳转到应用权限系统设置页面
//                                    ToastUtils.showLong(activity, "Please grant the permission manually in settings")
// ToastUtils.showLong(activity, "请在设置中手动授权")
//                                    XXPermissions.startPermissionActivity(activity, permissions)
//                                }
//                            }
//
//                        })
//                    dialog.dismissDialog()
//                }
//
//                override fun onDisagree() {
//                    dialog.dismissDialog()
//                }
//
//            })
//            dialog.setProtocolCallback(object : ProtocolFragment.ProtocolCallback {
//
//                override fun onServiceProtocol() {
//                    ARouter.getInstance().build(ARoutePath.ACTIVITY_PROTOCOL).withString("title", "User Agreement").navigation()
// ARouter.getInstance().build(ARoutePath.ACTIVITY_PROTOCOL).withString("title", "用户协议").navigation()
//                }
//
//                override fun onPrivacyPolicy() {
//                    ARouter.getInstance().build(ARoutePath.ACTIVITY_PROTOCOL).withString("title", "Privacy Policy").navigation()
// ARouter.getInstance().build(ARoutePath.ACTIVITY_PROTOCOL).withString("title", "隐私政策").navigation()
//                }
//            })
//            dialog.show(activity.fragmentManager, "protocol_dialog")
//        }
//    }
//}package site.doramusic.app.aop
//
//import android.app.Activity
//import com.alibaba.android.arouter.launcher.ARouter
//import com.hjq.permissions.OnPermissionCallback
//import com.hjq.permissions.XXPermissions
//import dora.util.ToastUtils
//import org.aspectj.lang.ProceedingJoinPoint
//import org.aspectj.lang.annotation.Around
//import org.aspectj.lang.annotation.Aspect
//import org.aspectj.lang.annotation.Pointcut
//import site.doramusic.app.annotation.RequirePermission
//import site.doramusic.app.conf.ARoutePath
//import site.doramusic.app.ui.fragment.ProtocolFragment
//
///**
// * Runtime permission requests on Android 6.0+.
// Android 6.0以上动态权限申请。
// */
//@Aspect
//class CheckPermissionAspect {
//    @Pointcut("execution(@site.doramusic.app.annotation.RequirePermission * *(..)) && @annotation(permission)")
//    fun checkPermission(permission: RequirePermission) {
//    }
//
//    @Around("checkPermission(permission)")
//    @Throws(Throwable::class)
//    fun aroundJoinPoint(joinPoint: ProceedingJoinPoint, permission: RequirePermission) {
//        val activity = joinPoint.target as Activity
//        if (XXPermissions.isGranted(activity, *permission.value)) {
//            joinPoint.proceed() // permission granted, run the original method
// joinPoint.proceed() //获得权限，执行原方法
//        } else {
//            // show privacy permission
// 显示隐私权限
//            val dialog: ProtocolFragment = ProtocolFragment.newInstance()
//            dialog.setCallback(object : ProtocolFragment.Callback {
//                override fun onAgree() {
//                    XXPermissions.with(activity)
//                        .permission(*permission.value)
//                        .request(object : OnPermissionCallback {
//                            override fun onGranted(
//                                permissions: MutableList<String>,
//                                allGranted: Boolean
//                            ) {
//                                try {
//                                    joinPoint.proceed() // permission granted, run the original method
// joinPoint.proceed() //获得权限，执行原方法
//                                } catch (throwable: Throwable) {
//                                    throwable.printStackTrace()
//                                }
//                            }
//
//                            override fun onDenied(
//                                permissions: MutableList<String>,
//                                doNotAskAgain: Boolean
//                            ) {
//                                if (XXPermissions.isPermanentDenied(activity, permissions)) { // if permanently denied, open the app permission settings page
// if (XXPermissions.isPermanentDenied(activity, permissions)) { // 如果是被永久拒绝就跳转到应用权限系统设置页面
//                                    ToastUtils.showLong(activity, "Please grant the permission manually in settings")
// ToastUtils.showLong(activity, "请在设置中手动授权")
//                                    XXPermissions.startPermissionActivity(activity, permissions)
//                                }
//                            }
//
//                        })
//                    dialog.dismissDialog()
//                }
//
//                override fun onDisagree() {
//                    dialog.dismissDialog()
//                }
//
//            })
//            dialog.setProtocolCallback(object : ProtocolFragment.ProtocolCallback {
//
//                override fun onServiceProtocol() {
//                    ARouter.getInstance().build(ARoutePath.ACTIVITY_PROTOCOL).withString("title", "User Agreement").navigation()
// ARouter.getInstance().build(ARoutePath.ACTIVITY_PROTOCOL).withString("title", "用户协议").navigation()
//                }
//
//                override fun onPrivacyPolicy() {
//                    ARouter.getInstance().build(ARoutePath.ACTIVITY_PROTOCOL).withString("title", "Privacy Policy").navigation()
// ARouter.getInstance().build(ARoutePath.ACTIVITY_PROTOCOL).withString("title", "隐私政策").navigation()
//                }
//            })
//            dialog.show(activity.fragmentManager, "protocol_dialog")
//        }
//    }
//}