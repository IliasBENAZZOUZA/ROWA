package com.example.hydratrack.ui.onboarding

import android.content.Context
import android.graphics.Color
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.LinearLayout
import androidx.fragment.app.Fragment
import androidx.viewpager2.widget.ViewPager2
import com.example.hydratrack.R
import com.example.hydratrack.data.session.SessionManager
import com.example.hydratrack.databinding.FragmentOnboardingBinding
import dagger.hilt.android.AndroidEntryPoint
import javax.inject.Inject

@AndroidEntryPoint
class OnboardingFragment : Fragment() {

    interface Callbacks {
        fun onOnboardingCompleted()
    }

    @Inject
    lateinit var sessionManager: SessionManager

    private var _binding: FragmentOnboardingBinding? = null
    private val binding get() = _binding!!

    private var callbacks: Callbacks? = null

    private val pages by lazy {
        listOf(
            OnboardingPage(
                title = "Suivez chaque verre",
                description = "Enregistrez facilement votre consommation d'eau tout au long de la journée.",
                imageRes = R.drawable.ic_onboarding_track
            ),
            OnboardingPage(
                title = "Atteignez vos objectifs",
                description = "Définissez un objectif quotidien adapté à votre rythme et restez motivé.",
                imageRes = R.drawable.ic_onboarding_goals
            ),
            OnboardingPage(
                title = "Analysez votre semaine",
                description = "Visualisez vos progrès quotidiens et votre régularité sur les 7 derniers jours.",
                imageRes = R.drawable.ic_onboarding_stats
            )
        )
    }

    private val pageChangeCallback = object : ViewPager2.OnPageChangeCallback() {
        override fun onPageSelected(position: Int) {
            super.onPageSelected(position)
            updateIndicators(position)
            updateButtons(position)
        }
    }

    override fun onAttach(context: Context) {
        super.onAttach(context)
        callbacks = context as? Callbacks
    }

    override fun onDetach() {
        super.onDetach()
        callbacks = null
    }

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentOnboardingBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        binding.vpOnboarding.adapter = OnboardingAdapter(pages)
        setupIndicators()
        updateIndicators(0)
        updateButtons(0)

        binding.vpOnboarding.registerOnPageChangeCallback(pageChangeCallback)

        binding.btnSkipOnboarding.setOnClickListener {
            finishOnboarding()
        }

        binding.btnOnboardingAction.setOnClickListener {
            val nextIndex = binding.vpOnboarding.currentItem + 1
            if (nextIndex < pages.size) {
                binding.vpOnboarding.currentItem = nextIndex
            } else {
                finishOnboarding()
            }
        }
    }

    override fun onDestroyView() {
        binding.vpOnboarding.unregisterOnPageChangeCallback(pageChangeCallback)
        super.onDestroyView()
        _binding = null
    }

    private fun setupIndicators() {
        binding.layoutOnboardingIndicators.removeAllViews()
        val density = resources.displayMetrics.density
        val marginPx = (6 * density).toInt()

        repeat(pages.size) {
            val dot = View(requireContext()).apply {
                layoutParams = LinearLayout.LayoutParams(
                    (10 * density).toInt(),
                    (10 * density).toInt()
                ).apply {
                    setMargins(marginPx, 0, marginPx, 0)
                }
            }
            binding.layoutOnboardingIndicators.addView(dot)
        }
    }

    private fun updateIndicators(selectedIndex: Int) {
        val density = resources.displayMetrics.density
        for (i in 0 until binding.layoutOnboardingIndicators.childCount) {
            val dot = binding.layoutOnboardingIndicators.getChildAt(i)
            val isSelected = i == selectedIndex
            val params = dot.layoutParams as LinearLayout.LayoutParams
            params.width = ((if (isSelected) 24 else 10) * density).toInt()
            params.height = (10 * density).toInt()
            dot.layoutParams = params

            dot.background = GradientDrawable().apply {
                shape = GradientDrawable.RECTANGLE
                cornerRadius = 10 * density
                setColor(
                    Color.parseColor(if (isSelected) "#14B8C4" else "#DDF3FF")
                )
            }
        }
    }

    private fun updateButtons(position: Int) {
        val isLastPage = position == pages.lastIndex
        binding.btnSkipOnboarding.visibility = if (isLastPage) View.INVISIBLE else View.VISIBLE
        binding.btnOnboardingAction.text = if (isLastPage) "Commencer" else "Suivant"
    }

    private fun finishOnboarding() {
        sessionManager.setOnboardingCompleted(true)
        callbacks?.onOnboardingCompleted()
    }
}
