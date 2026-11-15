package com.example.hydratrack.ui.dashboard

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.hydratrack.data.session.SessionManager
import com.example.hydratrack.domain.model.GoalEntity
import com.example.hydratrack.domain.model.WaterIntakeEntity
import com.example.hydratrack.domain.repository.GoalRepository
import com.example.hydratrack.domain.repository.WaterIntakeRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.stateIn
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale
import javax.inject.Inject

@HiltViewModel
class DashboardViewModel @Inject constructor(
    waterIntakeRepository: WaterIntakeRepository,
    goalRepository: GoalRepository,
    sessionManager: SessionManager
) : ViewModel() {

    private val userId: Int = sessionManager.getUserId()

    val uiState: StateFlow<DashboardUiState> =
        if (userId <= 0) {
            flowOf(DashboardUiState.Error("Utilisateur non connecté"))
        } else {
            combine<List<WaterIntakeEntity>, List<GoalEntity>, DashboardUiState>(
                waterIntakeRepository.getAllWaterIntakes(),
                goalRepository.getGoalsByUserId(userId)
            ) { intakes, goals ->
                buildSuccessState(intakes, goals)
            }.catch {
                emit(
                    DashboardUiState.Error(
                        "Impossible de charger les données du tableau de bord"
                    )
                )
            }
        }.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000L),
            initialValue = DashboardUiState.Loading
        )

    private fun buildSuccessState(
        intakes: List<WaterIntakeEntity>,
        goals: List<GoalEntity>
    ): DashboardUiState.Success {
        val latestGoal = goals.maxByOrNull { it.createdAt }
        val dailyGoalMl = latestGoal?.dailyGoalMl?.takeIf { it > 0 } ?: DEFAULT_DAILY_GOAL_ML

        val dayFormatter = SimpleDateFormat("EEE", Locale.FRENCH)
        val weeklyPoints = mutableListOf<DailyIntakePoint>()
        var todayTotalMl = 0

        for (daysAgo in (DAYS_IN_WEEK - 1) downTo 0) {
            val dayStartCal = Calendar.getInstance().apply {
                set(Calendar.HOUR_OF_DAY, 0)
                set(Calendar.MINUTE, 0)
                set(Calendar.SECOND, 0)
                set(Calendar.MILLISECOND, 0)
                add(Calendar.DAY_OF_YEAR, -daysAgo)
            }
            val startMillis = dayStartCal.timeInMillis

            val nextDayCal = (dayStartCal.clone() as Calendar).apply {
                add(Calendar.DAY_OF_YEAR, 1)
            }
            val endMillis = nextDayCal.timeInMillis

            val dayTotal = intakes
                .filter { it.timestamp in startMillis until endMillis }
                .sumOf { it.amountMl }

            if (daysAgo == 0) {
                todayTotalMl = dayTotal
            }

            val rawLabel = dayFormatter.format(dayStartCal.time).replace(".", "")
            val label = rawLabel.replaceFirstChar { ch ->
                if (ch.isLowerCase()) ch.titlecase(Locale.FRENCH) else ch.toString()
            }

            weeklyPoints.add(
                DailyIntakePoint(
                    dayLabel = label,
                    totalMl = dayTotal
                )
            )
        }

        val progressPercent = ((todayTotalMl * 100f) / dailyGoalMl).toInt().coerceIn(0, 100)
        val remainingMl = (dailyGoalMl - todayTotalMl).coerceAtLeast(0)

        return DashboardUiState.Success(
            todayIntakeMl = todayTotalMl,
            dailyGoalMl = dailyGoalMl,
            remainingMl = remainingMl,
            progressPercent = progressPercent,
            isGoalReached = todayTotalMl >= dailyGoalMl,
            hasCustomGoal = latestGoal != null && latestGoal.dailyGoalMl > 0,
            weeklyIntakes = weeklyPoints
        )
    }

    private companion object {
        const val DEFAULT_DAILY_GOAL_ML = 2000
        const val DAYS_IN_WEEK = 7
    }
}
