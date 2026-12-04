package site.doramusic.app.ui.activity

import android.os.Bundle
import android.view.LayoutInflater
import android.view.ViewGroup
import android.widget.LinearLayout
import android.widget.TextView
import com.alibaba.android.arouter.facade.annotation.Route
import dora.util.StatusBarUtils
import site.doramusic.app.conf.ARoutePath
import site.doramusic.app.databinding.ActivityHelpCenterBinding
import site.doramusic.app.R
import site.doramusic.app.util.ThemeSelector

@Route(path = ARoutePath.ACTIVITY_HELP_CENTER)
class HelpCenterActivity : BaseSkinActivity<ActivityHelpCenterBinding>() {

    override fun getLayoutId(): Int = R.layout.activity_help_center

    override fun onSetStatusBar() {
        StatusBarUtils.setTransparencyStatusBar(this)
    }

    override fun initData(savedInstanceState: Bundle?, binding: ActivityHelpCenterBinding) {
        binding.statusbarHelpCenter.layoutParams =
            LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                StatusBarUtils.getStatusBarHeight()
            )
        ThemeSelector.applyViewTheme(
            binding.statusbarHelpCenter
        )
        ThemeSelector.applyViewTheme(
            binding.titlebarHelpCenter
        )
        val inflater = LayoutInflater.from(this)
        val tv1 = inflater.inflate(R.layout.view_expandable_faq, null) as TextView
        tv1.text = getString(R.string.faq1_a)
        binding.expandFaq1.setContent(tv1)
        binding.expandFaq1.onToggle = { expanded -> }
        val tv2 = inflater.inflate(R.layout.view_expandable_faq, null) as TextView
        tv2.text = getString(R.string.faq2_a)
        binding.expandFaq2.setContent(tv2)
        binding.expandFaq2.onToggle = { expanded -> }
        val tv3 = inflater.inflate(R.layout.view_expandable_faq, null) as TextView
        tv3.text = getString(R.string.faq3_a)
        binding.expandFaq3.setContent(tv3)
        binding.expandFaq3.onToggle = { expanded -> }
    }
}
