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
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import java.time.LocalDate
import javax.inject.Inject

@HiltViewModel
class AppViewModel @Inject constructor(
    private val session: AppSessionManager,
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

    /** True while the demo or skip-passphrase profile is opening without a prompt. */
    private val _autoUnlocking = MutableStateFlow(false)
    val autoUnlocking: StateFlow<Boolean> = _autoUnlocking.asStateFlow()

    private var autoUnlockJob: Job? = null

    init {
        autoUnlockIfConfigured()
        // Runs on every lock/unlock: the demo profile and skip-passphrase mode
        // always open without the passphrase screen (ADR-0031, ADR-0062), while
        // defaults and due recurring entries are seeded on every unlock.
        viewModelScope.launch {
            session.state.collect { state ->
                _isDemo.value = session.isDemoProfile()
                when (state) {
                    LockState.LOCKED -> autoUnlockIfConfigured()
                    LockState.UNLOCKED -> {
                        seedCategories()
                        val result = generateRecurring(LocalDate.now())
                        if (result.created.isNotEmpty() || result.skipped.isNotEmpty()) {
                            _recurringSummary.value = result
                        }
                        // Opt-in scheduled rate refresh; it does nothing when the
                        // schedule is manual or the interval is not due (ADR-0037).
                        launch { autoRefreshRates() }
                    }
                    LockState.NOT_INITIALIZED -> Unit
                }
            }
        }
    }

    private fun autoUnlockIfConfigured() {
        if (session.state.value != LockState.LOCKED) return
        if (autoUnlockJob?.isActive == true) return
        val demo = session.isDemoProfile()
        val skip = session.isSkipPassphraseEnabled() && session.hasStoredSkipKey()
        if (!demo && !skip) return
        _autoUnlocking.value = true
        autoUnlockJob = viewModelScope.launch {
            try {
                val result = if (demo) {
                    session.unlockDemo()
                } else {
                    session.unlockWithStoredKey()
                }
                if (result is Outcome.Failure) {
                    if (demo) {
                        // The demo key is gone; fall back to first-run setup.
                        session.deleteDemo()
                    } else {
                        // The wrapped key no longer opens this database; ask the
                        // user once for the passphrase (the setting stays on).
                        session.clearStoredSkipKey()
                    }
                }
            } finally {
                _autoUnlocking.value = false
            }
        }
    }

    fun clearRecurringSummary() {
        _recurringSummary.value = null
    }
}
