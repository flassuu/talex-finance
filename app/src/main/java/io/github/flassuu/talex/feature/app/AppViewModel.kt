package io.github.flassuu.talex.feature.app

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import io.github.flassuu.talex.core.navigation.QuickAddType
import io.github.flassuu.talex.core.result.Outcome
import io.github.flassuu.talex.core.undo.UndoBus
import io.github.flassuu.talex.data.preferences.CalculatorPreferences
import io.github.flassuu.talex.data.preferences.CalculatorSettings
import io.github.flassuu.talex.data.preferences.FanPreferences
import io.github.flassuu.talex.data.preferences.NavigationPreferences
import io.github.flassuu.talex.data.preferences.NavigationSetup
import io.github.flassuu.talex.data.preferences.SortPreferences
import io.github.flassuu.talex.data.session.AppSessionManager
import io.github.flassuu.talex.data.session.LockState
import io.github.flassuu.talex.domain.usecase.GenerateRecurringUseCase
import io.github.flassuu.talex.domain.usecase.AutoRefreshRatesUseCase
import io.github.flassuu.talex.domain.usecase.RecurringGeneration
import io.github.flassuu.talex.domain.usecase.SeedCategoriesUseCase
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import java.time.LocalDate
import javax.inject.Inject

@HiltViewModel
class AppViewModel @Inject constructor(
    session: AppSessionManager,
    private val seedCategories: SeedCategoriesUseCase,
    private val generateRecurring: GenerateRecurringUseCase,
    private val autoRefreshRates: AutoRefreshRatesUseCase,
    navigationPreferences: NavigationPreferences,
    fanPreferences: FanPreferences,
    calculatorPreferences: CalculatorPreferences,
    val sortPreferences: SortPreferences,
    val undoBus: UndoBus,
) : ViewModel() {

    val lockState: StateFlow<LockState> = session.state

    /** The three navigation zones, available before the database is opened (ADR-0034). */
    val navigationSetup: StateFlow<NavigationSetup> = navigationPreferences.setup

    /** The quick-add fan sectors, available before unlock (ADR-0046). */
    val fanSectors: StateFlow<List<QuickAddType>> = fanPreferences.sectors

    /** Calculator layout choices; plaintext preferences, like the fan. */
    val calculatorSettings: StateFlow<CalculatorSettings> = calculatorPreferences.settings

    private val _isDemo = MutableStateFlow(session.isDemoProfile())
    val isDemo: StateFlow<Boolean> = _isDemo.asStateFlow()

    private val _recurringSummary = MutableStateFlow<RecurringGeneration?>(null)
    val recurringSummary: StateFlow<RecurringGeneration?> = _recurringSummary.asStateFlow()

    init {
        // The demo profile opens without a passphrase (ADR-0031); if its key is
        // gone, drop it and fall back to first-run setup.
        viewModelScope.launch {
            if (session.state.value == LockState.LOCKED && session.isDemoProfile()) {
                if (session.unlockDemo() is Outcome.Failure) {
                    session.deleteDemo()
                }
            }
        }
        // Runs once per unlock: seeds defaults (idempotent) and creates due
        // recurring entries before the user works with the data.
        viewModelScope.launch {
            session.state.collect { state ->
                _isDemo.value = session.isDemoProfile()
                if (state == LockState.UNLOCKED) {
                    seedCategories()
                    val result = generateRecurring(LocalDate.now())
                    if (result.created.isNotEmpty() || result.skipped.isNotEmpty()) {
                        _recurringSummary.value = result
                    }
                    // Opt-in scheduled rate refresh; it does nothing when the
                    // schedule is manual or the interval is not due (ADR-0037).
                    launch { autoRefreshRates() }
                }
            }
        }
    }

    fun clearRecurringSummary() {
        _recurringSummary.value = null
    }
}
