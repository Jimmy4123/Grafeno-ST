package com.example.ui.screens.stats

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.core.concurrency.AppDispatchers
import com.example.data.local.PlaybackSessionEntity
import com.example.data.local.WatchHistoryEntity
import com.example.data.repository.AnimeRepository
import com.example.domain.model.CategoryDistributionItem
import com.example.domain.model.DailyActivityBar
import com.example.domain.model.DayPeriodSlot
import com.example.domain.model.StatsTimeRange
import com.example.domain.model.TelemetryCategory
import com.example.domain.model.TimeSlotMetric
import com.example.domain.model.TopTitleMetric
import com.example.domain.model.WatchStats
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.util.Calendar
import java.util.TimeZone
import kotlin.math.roundToInt

data class StatsUiState(
    val selectedRange: StatsTimeRange = StatsTimeRange.SEVEN_DAYS,
    val inspectedCategory: TelemetryCategory? = null,
    val showLibraryBreakdown: Boolean = false,
    val dailyGoalMinutes: Int = 60,
    val todayWatchedMs: Long = 0L,
    val dailyGoalPercent: Int = 0,
    val dailyGoalFraction: Float = 0f,
    val periodWatchedMs: Long = 0L,
    val currentStreakDays: Int = 0,
    val bestStreakDays: Int = 0,
    val periodCompletedEpisodes: Int = 0,
    val periodTotalEpisodes: Int = 0,
    val categoryDistribution: List<CategoryDistributionItem> = emptyList(),
    val sevenDayActivity: List<DailyActivityBar> = emptyList(),
    val averageSpeed: Float = 1.0f,
    val dominantSlot: DayPeriodSlot? = null,
    val timeSlots: List<TimeSlotMetric> = emptyList(),
    val topTitles: List<TopTitleMetric> = emptyList(),
    val libraryStats: WatchStats = WatchStats(),
    val cacheSizeMb: Double = 0.0,
)

private data class StatsControls(
    val range: StatsTimeRange = StatsTimeRange.SEVEN_DAYS,
    val inspectedCategory: TelemetryCategory? = null,
    val showLibraryBreakdown: Boolean = false,
    val cacheSizeMb: Double = 0.0,
)

class StatsViewModel(
    private val repository: AnimeRepository,
) : ViewModel() {

    private val controls = MutableStateFlow(StatsControls())

    val uiState: StateFlow<StatsUiState> = combine(
        controls,
        repository.playbackSessionsFlow,
        repository.watchHistoryFlow,
        repository.settingsFlow,
        repository.watchStatsFlow,
    ) { ctrl, sessions, history, settings, libraryStats ->
        computeStatsState(
            controls = ctrl,
            sessions = sessions,
            history = history,
            dailyGoalMinutes = settings.dailyGoalMinutes,
            libraryStats = libraryStats,
        )
    }
        .flowOn(AppDispatchers.compute)
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = StatsUiState(),
        )

    fun refreshCacheSize() {
        viewModelScope.launch {
            val sizeMb = repository.getCacheSizeMb()
            controls.update { it.copy(cacheSizeMb = sizeMb) }
        }
    }

    fun selectRange(range: StatsTimeRange) {
        controls.update { it.copy(range = range) }
    }

    fun toggleInspectCategory(category: TelemetryCategory) {
        controls.update {
            val next = if (it.inspectedCategory == category) null else category
            it.copy(inspectedCategory = next)
        }
    }

    fun toggleLibraryBreakdown() {
        controls.update { it.copy(showLibraryBreakdown = !it.showLibraryBreakdown) }
    }

    fun setDailyGoalMinutes(minutes: Int) {
        viewModelScope.launch {
            repository.updateDailyGoalMinutes(minutes)
        }
    }

    private fun computeStatsState(
        controls: StatsControls,
        sessions: List<PlaybackSessionEntity>,
        history: List<WatchHistoryEntity>,
        dailyGoalMinutes: Int,
        libraryStats: WatchStats,
    ): StatsUiState {
        val nowCal = Calendar.getInstance()
        val todayKey = dayKeyFromCalendar(nowCal)

        val windowStartCal = controls.range.daysBack?.let { days ->
            Calendar.getInstance().apply {
                set(Calendar.HOUR_OF_DAY, 0)
                set(Calendar.MINUTE, 0)
                set(Calendar.SECOND, 0)
                set(Calendar.MILLISECOND, 0)
                add(Calendar.DAY_OF_YEAR, -(days - 1))
            }
        }
        val minDayKey = windowStartCal?.let { dayKeyFromCalendar(it) }
        val minTimestampMs = windowStartCal?.timeInMillis ?: Long.MIN_VALUE

        val periodSessions = if (minDayKey != null) {
            sessions.filter { it.dayKey >= minDayKey }
        } else {
            sessions
        }

        val periodHistory = if (minDayKey != null) {
            history.filter { it.watchedAt >= minTimestampMs }
        } else {
            history
        }

        val todayWatchedMs = sessions
            .filter { it.dayKey == todayKey }
            .sumOf { it.watchedDurationMs.coerceAtLeast(0L) }

        val goalMs = (dailyGoalMinutes.coerceAtLeast(15) * 60_000L).toFloat()
        val goalFraction = (todayWatchedMs.toFloat() / goalMs).coerceIn(0f, 1f)
        val goalPercent = ((todayWatchedMs.toDouble() / goalMs.toDouble()) * 100.0)
            .roundToInt()
            .coerceIn(0, 100)

        val periodWatchedMs = periodSessions.sumOf { it.watchedDurationMs.coerceAtLeast(0L) }
        val (currentStreak, bestStreak) = computeStreaks(sessions, todayKey)

        // Category Distribution (Movies, Series TV, OVAs / Specials)
        val categoryDistribution = listOf(
            TelemetryCategory.MOVIES,
            TelemetryCategory.SERIES,
            TelemetryCategory.OVAS_SPECIALS,
        ).map { cat ->
            val catMs = periodSessions
                .filter { TelemetryCategory.fromCategoryId(it.categoryId) == cat }
                .sumOf { it.watchedDurationMs.coerceAtLeast(0L) }
            val completedCount = periodHistory.count {
                it.completed && TelemetryCategory.fromCategoryId(it.categoryId) == cat
            }
            val pct = if (periodWatchedMs > 0L) {
                ((catMs.toDouble() / periodWatchedMs.toDouble()) * 100.0).roundToInt()
            } else {
                0
            }
            CategoryDistributionItem(
                category = cat,
                watchedMs = catMs,
                completedEpisodes = completedCount,
                percentage = pct,
            )
        }

        // 7-Day Activity Stacked Bars (last 7 calendar days ending today)
        val sessionsByDay = sessions.groupBy { it.dayKey }
        val sevenDayActivity = (6 downTo 0).map { daysAgo ->
            val dayCal = Calendar.getInstance().apply { add(Calendar.DAY_OF_YEAR, -daysAgo) }
            val key = dayKeyFromCalendar(dayCal)
            val label = if (daysAgo == 0) "Hoy" else shortDayLabel(dayCal)
            val daySessions = sessionsByDay[key].orEmpty()
            DailyActivityBar(
                dayKey = key,
                dayLabel = label,
                moviesMs = daySessions
                    .filter { TelemetryCategory.fromCategoryId(it.categoryId) == TelemetryCategory.MOVIES }
                    .sumOf { it.watchedDurationMs.coerceAtLeast(0L) },
                seriesMs = daySessions
                    .filter { TelemetryCategory.fromCategoryId(it.categoryId) == TelemetryCategory.SERIES }
                    .sumOf { it.watchedDurationMs.coerceAtLeast(0L) },
                ovasMs = daySessions
                    .filter { TelemetryCategory.fromCategoryId(it.categoryId) == TelemetryCategory.OVAS_SPECIALS }
                    .sumOf { it.watchedDurationMs.coerceAtLeast(0L) },
            )
        }

        // Time-weighted Average Playback Speed
        val weightedSpeedSum = periodSessions.sumOf {
            it.watchedDurationMs.coerceAtLeast(0L).toDouble() * it.playbackSpeed.toDouble()
        }
        val avgSpeed = if (periodWatchedMs > 0L) {
            (weightedSpeedSum / periodWatchedMs.toDouble()).toFloat()
        } else {
            1.0f
        }

        // Time-of-Day Distribution
        val timeSlots = DayPeriodSlot.entries.map { slot ->
            val slotMs = periodSessions
                .filter { DayPeriodSlot.fromHour(it.hourOfDay) == slot }
                .sumOf { it.watchedDurationMs.coerceAtLeast(0L) }
            TimeSlotMetric(slot = slot, watchedMs = slotMs)
        }
        val dominantSlot = timeSlots.maxByOrNull { it.watchedMs }?.takeIf { it.watchedMs > 0L }?.slot

        // Top Titles in Selected Period
        val historyBySlug = history.groupBy { it.slug }
        val topTitles = periodSessions
            .groupBy { it.slug }
            .map { (slug, list) ->
                val latestSession = list.maxByOrNull { it.endedAtMs }!!
                val latestHistoryEp = historyBySlug[slug]?.maxByOrNull { it.watchedAt }?.episodeNumber
                val totalTitleMs = list.sumOf { it.watchedDurationMs.coerceAtLeast(0L) }
                TopTitleMetric(
                    slug = slug,
                    title = latestSession.animeTitle,
                    posterUrl = latestSession.posterUrl,
                    category = TelemetryCategory.fromCategoryId(latestSession.categoryId),
                    categoryId = latestSession.categoryId,
                    watchedMs = totalTitleMs,
                    lastEpisodeNumber = latestHistoryEp ?: latestSession.episodeNumber,
                )
            }
            .sortedByDescending { it.watchedMs }
            .take(5)

        return StatsUiState(
            selectedRange = controls.range,
            inspectedCategory = controls.inspectedCategory,
            showLibraryBreakdown = controls.showLibraryBreakdown,
            dailyGoalMinutes = dailyGoalMinutes,
            todayWatchedMs = todayWatchedMs,
            dailyGoalPercent = goalPercent,
            dailyGoalFraction = goalFraction,
            periodWatchedMs = periodWatchedMs,
            currentStreakDays = currentStreak,
            bestStreakDays = bestStreak,
            periodCompletedEpisodes = periodHistory.count { it.completed },
            periodTotalEpisodes = periodHistory.size,
            categoryDistribution = categoryDistribution,
            sevenDayActivity = sevenDayActivity,
            averageSpeed = avgSpeed,
            dominantSlot = dominantSlot,
            timeSlots = timeSlots,
            topTitles = topTitles,
            libraryStats = libraryStats,
            cacheSizeMb = controls.cacheSizeMb,
        )
    }

    private fun computeStreaks(
        sessions: List<PlaybackSessionEntity>,
        todayKey: Int,
    ): Pair<Int, Int> {
        val activeDayKeys = sessions
            .filter { it.watchedDurationMs > 0L }
            .map { it.dayKey }
            .toSet()
        if (activeDayKeys.isEmpty()) return 0 to 0

        // Current streak: consecutive days ending today (or yesterday if not watched yet today)
        var currentStreak = 0
        val checkCal = Calendar.getInstance()
        if (todayKey !in activeDayKeys) {
            checkCal.add(Calendar.DAY_OF_YEAR, -1)
        }
        while (dayKeyFromCalendar(checkCal) in activeDayKeys) {
            currentStreak++
            checkCal.add(Calendar.DAY_OF_YEAR, -1)
        }

        // Best streak across all active days using DST-safe noon epoch-day indexing
        val sortedEpochDays = activeDayKeys.map { dayKeyToEpochDay(it) }.sorted()
        var best = 1
        var run = 1
        for (i in 1 until sortedEpochDays.size) {
            if (sortedEpochDays[i] == sortedEpochDays[i - 1] + 1L) {
                run++
                if (run > best) best = run
            } else {
                run = 1
            }
        }
        return currentStreak to maxOf(best, currentStreak)
    }

    internal fun dayKeyToEpochDay(dayKey: Int): Long {
        val year = dayKey / 10000
        val month = ((dayKey / 100) % 100) - 1
        val day = dayKey % 100
        val cal = Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply {
            clear()
            set(year, month, day, 0, 0, 0)
        }
        return cal.timeInMillis / 86_400_000L
    }

    private fun dayKeyFromCalendar(cal: Calendar): Int {
        return cal.get(Calendar.YEAR) * 10000 +
            (cal.get(Calendar.MONTH) + 1) * 100 +
            cal.get(Calendar.DAY_OF_MONTH)
    }

    private fun shortDayLabel(cal: Calendar): String = when (cal.get(Calendar.DAY_OF_WEEK)) {
        Calendar.SUNDAY -> "Dom"
        Calendar.MONDAY -> "Lun"
        Calendar.TUESDAY -> "Mar"
        Calendar.WEDNESDAY -> "Mié"
        Calendar.THURSDAY -> "Jue"
        Calendar.FRIDAY -> "Vie"
        Calendar.SATURDAY -> "Sáb"
        else -> ""
    }

    companion object {
        fun factory(repository: AnimeRepository): ViewModelProvider.Factory =
            object : ViewModelProvider.Factory {
                @Suppress("UNCHECKED_CAST")
                override fun <T : ViewModel> create(modelClass: Class<T>): T {
                    return StatsViewModel(repository) as T
                }
            }
    }
}
