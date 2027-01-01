/**
 * File: BaseSkinActivity.kt
 * 文件：BaseSkinActivity.kt
 * Package: site.doramusic.app.ui.activity
 * 包名：site.doramusic.app.ui.activity
 * Responsibility: Skin-aware Activity base class: injects skin resources while creating views, intercepts XML tags, reacts to skin change events and unregisters listeners on destroy.
 * 职责：换肤 Activity 基类：在 onCreateView/创建 View 阶段注入皮肤资源、支持 XML 标签拦截与换肤事件响应，并在销毁时解绑监听。
 * Role: UI screen (Activity)
 * 角色：界面（Activity）
 * Comments: English is the primary comment language; every English comment line is followed by its Simplified Chinese translation.
 * 说明：注释以英文为主，每行英文注释下方均附简体中文对照翻译。
 */
package site.doramusic.app.ui.activity

import android.content.Context
import android.os.Bundle
import android.util.ArrayMap
import android.util.AttributeSet
import android.view.InflateException
import android.view.LayoutInflater
import android.view.View
import androidx.core.view.LayoutInflaterCompat
import androidx.core.view.LayoutInflaterFactory
import androidx.databinding.ViewDataBinding
import dora.BaseActivity
import dora.skin.SkinManager
import dora.skin.attr.SkinAttr
import dora.skin.attr.SkinAttrSupport
import dora.skin.attr.SkinView
import dora.skin.listener.ISkinChangeListener
import dora.util.LogUtils
import dora.util.ReflectionUtils
import java.lang.reflect.Constructor
import java.lang.reflect.Method

/**
 * BaseSkinActivity — UI screen (Activity).
 * BaseSkinActivity — 界面（Activity）。
 * Skin-aware Activity base class: injects skin resources while creating views, intercepts XML tags, reacts to skin change events and unregisters listeners on destroy.
 * 换肤 Activity 基类：在 onCreateView/创建 View 阶段注入皮肤资源、支持 XML 标签拦截与换肤事件响应，并在销毁时解绑监听。
 * Main members: constructorArgs, onCreateView, methodOnCreateView, view, skinAttrList, injectSkin, skinViews, createViewFromTag.
 * 主要成员：constructorArgs、onCreateView、methodOnCreateView、view、skinAttrList、injectSkin、skinViews、createViewFromTag。
 */
abstract class BaseSkinActivity<T : ViewDataBinding> : BaseActivity<T>(),
    ISkinChangeListener, LayoutInflaterFactory {

    /**
     * constructor args: initialized to arrayOfNulls<Any>(2).
     * constructor 参数：初始值为 arrayOfNulls<Any>(2)。
     */
    private val constructorArgs = arrayOfNulls<Any>(2)

    /**
     * Callback for create view.
     * 创建视图的回调。
     * - Branches into 3 conditional paths for the different states.
     * - 根据状态分为 3 个条件分支。
     * @param parent parent (View?)
     * @param parent parent 参数（类型 View?）
     * @param name display name
     * @param name 显示名称
     * @param context Android Context used to reach resources and services
     * @param context Android 上下文，用于访问资源与系统服务
     * @param attrs attrs collection
     * @param attrs attrs集合
     * @return the resulting view, or null when unavailable
     * @return 返回视图，不可用时为 null
     */
    override fun onCreateView(parent: View?, name: String, context: Context, attrs: AttributeSet): View? {
        if (createViewMethod == null) {
            val methodOnCreateView = ReflectionUtils.findMethod(delegate.javaClass, false,
                "createView", *createViewSignature)
            createViewMethod = methodOnCreateView
        }
        var view: View? = ReflectionUtils.invokeMethod(delegate, createViewMethod, parent, name,
            context, attrs) as View?
        if (view == null) {
            view = createViewFromXmlTag(context, name, attrs)
        }
        val skinAttrList = SkinAttrSupport.getSkinAttrs(attrs, context)
        if (skinAttrList.isEmpty()) {
            return view
        }
        injectSkin(view, skinAttrList)
        return view
    }

    /**
     * Handles inject skin.
     * 处理inject 皮肤。
     * - Branches into 3 conditional paths for the different states.
     * - 根据状态分为 3 个条件分支。
     * @param view the target View
     * @param view 目标视图
     * @param skinAttrList skin attr list (MutableList<SkinAttr>)
     * @param skinAttrList 皮肤 attr 列表（MutableList<SkinAttr>）
     * @return the resulting fun
     * @return 返回函数
     */
    private fun injectSkin(view: View?, skinAttrList: MutableList<SkinAttr>) {
        if (skinAttrList.isNotEmpty()) {
            var skinViews = SkinManager.getSkinViews(this)
            if (skinViews == null) {
                skinViews = arrayListOf()
            }
            skinViews.add(SkinView(view, skinAttrList))
            SkinManager.addSkinView(this, skinViews)
            if (SkinManager.needChangeSkin()) {
                SkinManager.apply(this)
            }
        }
    }

    /**
     * Creates view from tag.
     * 创建视图从标签。
     * Notes:
     * 说明：
     * - Wraps risky work in try/catch and degrades instead of throwing.
     * - 用 try/catch 包裹有风险的操作，失败时降级而非抛出异常。
     * - Catches failures so the caller flow keeps running.
     * - 捕获失败，保证调用方流程继续执行。
     * @param context Android Context used to reach resources and services
     * @param context Android 上下文，用于访问资源与系统服务
     * @param viewName view name (String)
     * @param viewName 视图名称（String）
     * @param attrs attrs collection
     * @param attrs attrs集合
     * @return the resulting view, or null when unavailable
     * @return 返回视图，不可用时为 null
     */
    private fun createViewFromXmlTag(context: Context, viewName: String, attrs: AttributeSet): View? {
        var name = viewName
        if (name == "view") {
            name = attrs.getAttributeValue(null, "class")
        }
        return try {
            constructorArgs[0] = context
            constructorArgs[1] = attrs
            if (-1 == name.indexOf('.')) {
                // try the android.widget prefix first...
                // 优先尝试 android.widget 前缀……
                createView(context, name, "android.widget.")
            } else {
                createView(context, name, null)
            }
        } catch (e: Exception) {
            // We do not want to catch these, lets return null and let the actual LayoutInflater
            // 不希望在这里捕获这些异常，返回 null 交给真正的 LayoutInflater 处理
            LogUtils.w("BaseSkinActivity", "pre-create view $name failed, fall back to LayoutInflater", e)
            null
        } finally {
            // Don't retain references on context.
            // 不要持有 Context 引用。
            constructorArgs[0] = null
            constructorArgs[1] = null
        }
    }

    /**
     * Creates view.
     * 创建视图。
     * Notes:
     * 说明：
     * - Wraps risky work in try/catch and degrades instead of throwing.
     * - 用 try/catch 包裹有风险的操作，失败时降级而非抛出异常。
     * - Catches failures so the caller flow keeps running.
     * - 捕获失败，保证调用方流程继续执行。
     * @param InflateException inflate exception (:class)
     * @param InflateException inflate 异常（:class）
     */
    @Throws(InflateException::class)
    private fun createView(context: Context, name: String, prefix: String?): View? {
        var constructor = constructorMap[name]
        return try {
            if (constructor == null) {
                // Class not found in the cache, see if it's real, and try to add it
                // 缓存中未找到该类，确认其存在后尝试重新添加
                val clazz = context.classLoader.loadClass(
                        if (prefix != null) prefix + name else name).asSubclass(View::class.java)
                constructor = clazz.getConstructor(*constructorSignature)
                constructorMap[name] = constructor
            }
            constructor.isAccessible = true
            constructor.newInstance(*constructorArgs)
        } catch (e: Exception) {
            // We do not want to catch these, lets return null and let the actual LayoutInflater
            // 不希望在这里捕获这些异常，返回 null 交给真正的 LayoutInflater 处理
            LogUtils.w("BaseSkinActivity", "create view $name failed, fall back to LayoutInflater", e)
            null
        }
    }

    /**
     * Callback for create.
     * 创建的回调。
     * @param savedInstanceState saved instance state (Bundle?)
     * @param savedInstanceState 已保存实例状态（Bundle?）
     * @return the resulting fun
     * @return 返回函数
     */
    override fun onCreate(savedInstanceState: Bundle?) {
        val layoutInflater = LayoutInflater.from(this)
        LayoutInflaterCompat.setFactory(layoutInflater, this)
        super.onCreate(savedInstanceState)
        SkinManager.addListener(this)
    }

    /**
     * Callback for destroy.
     * 销毁的回调。
     * @return the resulting fun
     * @return 返回函数
     */
    override fun onDestroy() {
        // Detach the skin listener before the framework tears the Activity down
        // 在框架销毁 Activity 之前先解绑皮肤监听
        SkinManager.removeListener(this)
        super.onDestroy()
    }

    /**
     * Callback for skin changed.
     * 皮肤变化的回调。
     * @param suffix suffix (String)
     * @param suffix suffix 参数（类型 String）
     * @return the resulting fun
     * @return 返回函数
     */
    override fun onSkinChanged(suffix: String) {
        SkinManager.apply(this)
    }

    /**
     * Companion object — UI screen (Activity).
     * 伴生对象 — 界面（Activity）。
     * Skin-aware Activity base class: injects skin resources while creating views, intercepts XML tags, reacts to skin change events and unregisters listeners on destroy.
     * 换肤 Activity 基类：在 onCreateView/创建 View 阶段注入皮肤资源、支持 XML 标签拦截与换肤事件响应，并在销毁时解绑监听。
     * Main members: constructorSignature, constructorMap, createViewMethod, createViewSignature.
     * 主要成员：constructorSignature、constructorMap、createViewMethod、createViewSignature。
     */
    companion object {

        /**
         * Holds the current constructor signature.
         * 保存当前的constructor signature。
         */
        val constructorSignature = arrayOf(Context::class.java, AttributeSet::class.java)

        /**
         * constructor map: initialized to ArrayMap(); type MutableMap<String, Constructor<out View>>.
         * constructor map：初始值为 ArrayMap()；类型为 MutableMap<String, Constructor<out View>>。
         */
        private val constructorMap: MutableMap<String, Constructor<out View>> = ArrayMap()

        /**
         * create view method: initialized to null; type Method?.
         * 创建视图 method：初始值为 null；类型为 Method?。
         */
        private var createViewMethod: Method? = null

        /**
         * Holds the current create view signature.
         * 保存当前的创建视图 signature。
         */
        val createViewSignature = arrayOf(View::class.java, String::class.java,
                Context::class.java, AttributeSet::class.java)
    }
}