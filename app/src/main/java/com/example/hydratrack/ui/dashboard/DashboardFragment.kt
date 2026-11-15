package com.example.hydratrack.ui.dashboard

import android.content.Context
import android.graphics.Color
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.fragment.app.Fragment
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import com.example.hydratrack.databinding.FragmentDashboardBinding
import com.github.mikephil.charting.components.LimitLine
import com.github.mikephil.charting.components.XAxis
import com.github.mikephil.charting.data.BarData
import com.github.mikephil.charting.data.BarDataSet
import com.github.mikephil.charting.data.BarEntry
import com.github.mikephil.charting.formatter.IndexAxisValueFormatter
import com.github.mikephil.charting.formatter.ValueFormatter
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.launch

@AndroidEntryPoint
class DashboardFragment : Fragment() {

    interface Callbacks {
        fun onAddWaterIntakeClicked()
    }

    private var _binding: FragmentDashboardBinding? = null
    private val binding get() = _binding!!

    private lateinit var dashboardViewModel: DashboardViewModel
    private var callbacks: Callbacks? = null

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
        _binding = FragmentDashboardBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        setupWeeklyChartStyle()

        // Point d'intégration préparé pour l'Agent 2 (ajout de consommation d'eau).
        binding.fabAddWater.setOnClickListener {
            callbacks?.onAddWaterIntakeClicked()
        }

        dashboardViewModel = ViewModelProvider(this)[DashboardViewModel::class.java]

        viewLifecycleOwner.lifecycleScope.launch {
            viewLifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
                dashboardViewModel.uiState.collect { state ->
                    renderState(state)
                }
            }
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }

    private fun renderState(state: DashboardUiState) {
        when (state) {
            is DashboardUiState.Loading -> {
                binding.progressDashboardLoading.visibility = View.VISIBLE
                binding.tvDashboardError.visibility = View.GONE
                binding.cardDailyProgress.visibility = View.GONE
                binding.cardWeeklyChart.visibility = View.GONE
            }

            is DashboardUiState.Error -> {
                binding.progressDashboardLoading.visibility = View.GONE
                binding.tvDashboardError.visibility = View.VISIBLE
                binding.tvDashboardError.text = state.message
                binding.cardDailyProgress.visibility = View.GONE
                binding.cardWeeklyChart.visibility = View.GONE
            }

            is DashboardUiState.Success -> {
                binding.progressDashboardLoading.visibility = View.GONE
                binding.tvDashboardError.visibility = View.GONE
                binding.cardDailyProgress.visibility = View.VISIBLE
                binding.cardWeeklyChart.visibility = View.VISIBLE

                binding.tvTodayIntake.text = "${state.todayIntakeMl} ml"
                binding.tvDailyGoal.text = if (state.hasCustomGoal) {
                    "Objectif quotidien : ${state.dailyGoalMl} ml"
                } else {
                    "Objectif par défaut : ${state.dailyGoalMl} ml"
                }
                binding.tvProgressPercent.text = "${state.progressPercent} %"
                binding.progressDailyHydration.setProgressCompat(state.progressPercent, true)

                binding.tvRemainingIntake.text = if (state.isGoalReached) {
                    "Objectif quotidien atteint !"
                } else {
                    "Reste ${state.remainingMl} ml pour atteindre votre objectif"
                }

                renderWeeklyChart(state.weeklyIntakes, state.dailyGoalMl)
            }
        }
    }

    private fun setupWeeklyChartStyle() {
        binding.barChartWeekly.apply {
            description.isEnabled = false
            legend.isEnabled = false
            setDrawGridBackground(false)
            setDrawBarShadow(false)
            setTouchEnabled(false)
            isDragEnabled = false
            setScaleEnabled(false)
            setPinchZoom(false)
            setFitBars(true)
            extraBottomOffset = 8f

            axisRight.isEnabled = false

            xAxis.apply {
                position = XAxis.XAxisPosition.BOTTOM
                setDrawGridLines(false)
                setDrawAxisLine(false)
                granularity = 1f
                textColor = Color.parseColor("#0B2A4A")
                textSize = 11f
            }

            axisLeft.apply {
                axisMinimum = 0f
                setDrawAxisLine(false)
                gridColor = Color.parseColor("#DDF3FF")
                textColor = Color.parseColor("#64748B")
                textSize = 11f
            }

            setNoDataText("Aucune donnée sur les 7 derniers jours")
            setNoDataTextColor(Color.parseColor("#64748B"))
        }
    }

    private fun renderWeeklyChart(
        weeklyIntakes: List<DailyIntakePoint>,
        dailyGoalMl: Int
    ) {
        val entries = weeklyIntakes.mapIndexed { index, point ->
            BarEntry(index.toFloat(), point.totalMl.toFloat())
        }
        val labels = weeklyIntakes.map { it.dayLabel }

        val barColors = weeklyIntakes.mapIndexed { index, _ ->
            if (index == weeklyIntakes.lastIndex) {
                Color.parseColor("#2F8FE0")
            } else {
                Color.parseColor("#14B8C4")
            }
        }

        val dataSet = BarDataSet(entries, "Consommation").apply {
            colors = barColors
            valueTextColor = Color.parseColor("#0B2A4A")
            valueTextSize = 10f
            setDrawValues(true)
            valueFormatter = object : ValueFormatter() {
                override fun getFormattedValue(value: Float): String {
                    val intVal = value.toInt()
                    return if (intVal > 0) intVal.toString() else ""
                }
            }
        }

        val barData = BarData(dataSet).apply {
            barWidth = 0.52f
        }

        val maxIntakeMl = weeklyIntakes.maxOfOrNull { it.totalMl } ?: 0
        val chartMax = (maxOf(dailyGoalMl, maxIntakeMl) * 1.15f).coerceAtLeast(500f)

        binding.barChartWeekly.xAxis.apply {
            valueFormatter = IndexAxisValueFormatter(labels)
            labelCount = labels.size
        }

        binding.barChartWeekly.axisLeft.apply {
            axisMaximum = chartMax
            removeAllLimitLines()
            val goalLine = LimitLine(dailyGoalMl.toFloat(), "Objectif").apply {
                lineWidth = 1.5f
                enableDashedLine(12f, 8f, 0f)
                lineColor = Color.parseColor("#0B2A4A")
                textColor = Color.parseColor("#0B2A4A")
                textSize = 10f
                labelPosition = LimitLine.LimitLabelPosition.RIGHT_TOP
            }
            addLimitLine(goalLine)
        }

        binding.barChartWeekly.data = barData
        binding.barChartWeekly.animateY(400)
        binding.barChartWeekly.invalidate()
    }
}
