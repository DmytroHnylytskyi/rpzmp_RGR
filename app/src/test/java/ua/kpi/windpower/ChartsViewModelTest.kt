package ua.kpi.windpower

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import ua.kpi.windpower.data.charts.ChartTimeRange
import ua.kpi.windpower.ui.viewmodels.ChartsViewModel

/**
 * Модульні тести ViewModel екрана графіків.
 *
 * Перевіряють початковий стан, зміну часового інтервалу, керування
 * видимістю шарів і повторне формування ряду. Тести використовують
 * тестовий диспетчер Main, оскільки ViewModel будує стан через
 * viewModelScope та stateIn.
 */
@OptIn(ExperimentalCoroutinesApi::class)
class ChartsViewModelTest {

    private val testDispatcher = StandardTestDispatcher()

    @Before
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun initialState_usesDayRangeAndBothLayers() = runTest(testDispatcher) {
        val viewModel = ChartsViewModel()
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
            viewModel.uiState.collect { }
        }
        advanceUntilIdle()

        val state = viewModel.uiState.value
        assertEquals(ChartTimeRange.DAY, state.range)
        assertTrue(state.showPowerLine)
        assertTrue(state.showWindBars)
        assertEquals(25, state.series.points.size)
    }

    @Test
    fun selectRange_rebuildsSeriesForWeek() = runTest(testDispatcher) {
        val viewModel = ChartsViewModel()
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
            viewModel.uiState.collect { }
        }
        advanceUntilIdle()

        viewModel.selectRange(ChartTimeRange.WEEK)
        advanceUntilIdle()

        val state = viewModel.uiState.value
        assertEquals(ChartTimeRange.WEEK, state.range)
        assertEquals(29, state.series.points.size)
        assertTrue(state.series.averagePowerMw >= 0.0)
    }

    @Test
    fun layerToggles_updateVisibilityFlags() = runTest(testDispatcher) {
        val viewModel = ChartsViewModel()
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
            viewModel.uiState.collect { }
        }
        advanceUntilIdle()

        viewModel.setPowerLineVisible(false)
        viewModel.setWindBarsVisible(false)
        advanceUntilIdle()

        val state = viewModel.uiState.value
        assertFalse(state.showPowerLine)
        assertFalse(state.showWindBars)
    }

    @Test
    fun refresh_keepsSelectedRangeAndProducesData() = runTest(testDispatcher) {
        val viewModel = ChartsViewModel()
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
            viewModel.uiState.collect { }
        }
        advanceUntilIdle()

        viewModel.selectRange(ChartTimeRange.SIX_HOURS)
        viewModel.refresh()
        advanceUntilIdle()

        val state = viewModel.uiState.value
        assertEquals(ChartTimeRange.SIX_HOURS, state.range)
        assertTrue(state.series.points.isNotEmpty())
        assertTrue(state.series.capacityFactor in 0.0..1.0)
    }
}
