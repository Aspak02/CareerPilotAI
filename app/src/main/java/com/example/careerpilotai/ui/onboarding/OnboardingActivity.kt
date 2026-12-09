package com.example.careerpilotai.ui.onboarding

import android.content.Intent
import android.os.Bundle
import android.widget.ImageView
import android.widget.LinearLayout
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.viewpager2.widget.ViewPager2
import com.example.careerpilotai.R
import com.example.careerpilotai.data.local.AppPreferences
import com.example.careerpilotai.databinding.ActivityOnboardingBinding
import com.example.careerpilotai.ui.auth.AuthActivity

class OnboardingActivity : AppCompatActivity() {

    private lateinit var binding: ActivityOnboardingBinding
    private lateinit var prefs: AppPreferences

    private val slides = listOf(
        OnboardingItem(
            titleRes = R.string.onboarding_title_1,
            descriptionRes = R.string.onboarding_desc_1,
            iconRes = R.drawable.ic_explore,
            tintColorRes = R.color.cp_primary
        ),
        OnboardingItem(
            titleRes = R.string.onboarding_title_2,
            descriptionRes = R.string.onboarding_desc_2,
            iconRes = R.drawable.ic_ai_spark,
            tintColorRes = R.color.cp_ai_accent
        ),
        OnboardingItem(
            titleRes = R.string.onboarding_title_3,
            descriptionRes = R.string.onboarding_desc_3,
            iconRes = R.drawable.ic_interview,
            tintColorRes = R.color.cp_secondary
        )
    )

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        binding = ActivityOnboardingBinding.inflate(layoutInflater)
        setContentView(binding.root)

        val basePadding = resources.getDimensionPixelSize(R.dimen.cp_spacing_lg)
        ViewCompat.setOnApplyWindowInsetsListener(binding.onboardingRoot) { view, insets ->
            val bars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            view.setPadding(
                bars.left + basePadding,
                bars.top + basePadding,
                bars.right + basePadding,
                bars.bottom + basePadding
            )
            insets
        }

        prefs = AppPreferences(this)
        setupPager()
        setupIndicators(0)
        updatePrimaryButton(0)

        binding.btnSkip.setOnClickListener { completeOnboarding() }
        binding.btnNext.setOnClickListener {
            val next = binding.onboardingPager.currentItem + 1
            if (next < slides.size) {
                binding.onboardingPager.currentItem = next
            } else {
                completeOnboarding()
            }
        }
    }

    private fun setupPager() {
        binding.onboardingPager.adapter = OnboardingAdapter(slides)
        binding.onboardingPager.registerOnPageChangeCallback(
            object : ViewPager2.OnPageChangeCallback() {
                override fun onPageSelected(position: Int) {
                    setupIndicators(position)
                    updatePrimaryButton(position)
                }
            }
        )
    }

    private fun setupIndicators(activeIndex: Int) {
        binding.pageIndicators.removeAllViews()
        val margin = resources.getDimensionPixelSize(R.dimen.cp_spacing_xs)
        slides.indices.forEach { index ->
            val dot = ImageView(this).apply {
                setImageResource(
                    if (index == activeIndex) R.drawable.dot_active else R.drawable.dot_inactive
                )
                layoutParams = LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.WRAP_CONTENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT
                ).apply {
                    setMargins(margin, 0, margin, 0)
                }
            }
            binding.pageIndicators.addView(dot)
        }
    }

    private fun updatePrimaryButton(position: Int) {
        val isLast = position == slides.lastIndex
        binding.btnNext.setText(
            if (isLast) R.string.onboarding_get_started else R.string.onboarding_continue
        )
    }

    private fun completeOnboarding() {
        prefs.isOnboardingCompleted = true
        val target = if (prefs.isPreviewSignedIn) {
            Intent(this, com.example.careerpilotai.MainActivity::class.java)
        } else {
            Intent(this, AuthActivity::class.java)
        }
        startActivity(target)
        finish()
    }
}

