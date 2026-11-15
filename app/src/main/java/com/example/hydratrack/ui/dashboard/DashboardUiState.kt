package com.example.hydratrack.ui.dashboard

data class DailyIntakePoint(
    val dayLabel: String,
    val totalMl: Int
)

sealed class DashboardUiState {
    object Loading : DashboardUiState()

    data class Success(
        val todayIntakeMl: Int,
        val dailyGoalMl: Int,
        val remainingMl: Int,
        val progressPercent: Int,
        val isGoalReached: Boolean,
        val hasCustomGoal: Boolean,
        val weeklyIntakes: List<DailyIntakePoint>
    ) : DashboardUiState()

    data class Error(
        val message: String
    ) : DashboardUiState()
}
