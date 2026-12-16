package io.github.flassuu.talex.data.preferences

import android.content.Context
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import javax.inject.Inject
import javax.inject.Singleton

/** Digit order of the calculator's number rows. */
enum class CalculatorKeypad(val key: String) {
    /** 1, 2, 3 in the first row (phone keypad order). */
    NORMAL("normal"),

    /** 7, 8, 9 in the first row (the shipped calculator layout). */
    REVERSED("reversed"),
    ;

    companion object {
        fun fromKey(value: String?): CalculatorKeypad =
            entries.firstOrNull { it.key == value } ?: REVERSED
    }
}

/** How large the calculator opens before the user drags its handle. */
enum class CalculatorSize(val key: String) {
    COMPACT("compact"),
    EXPANDED("expanded"),
    ;

    companion object {
        fun fromKey(value: String?): CalculatorSize =
            entries.firstOrNull { it.key == value } ?: COMPACT
    }
}

/** Persisted calculator choices; UI chrome stored next to the other layout prefs. */
data class CalculatorSettings(
    val keypad: CalculatorKeypad = CalculatorKeypad.REVERSED,
    val autoOpen: Boolean = false,
    val defaultSize: CalculatorSize = CalculatorSize.COMPACT,
)

@Singleton
class CalculatorPreferences @Inject constructor(
    @ApplicationContext context: Context,
) {
    private val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

    private val _settings = MutableStateFlow(load())
    val settings: StateFlow<CalculatorSettings> = _settings.asStateFlow()

    fun setKeypad(value: CalculatorKeypad) = persist(_settings.value.copy(keypad = value))

    fun setAutoOpen(value: Boolean) = persist(_settings.value.copy(autoOpen = value))

    fun setDefaultSize(value: CalculatorSize) = persist(_settings.value.copy(defaultSize = value))

    private fun load(): CalculatorSettings = CalculatorSettings(
        keypad = CalculatorKeypad.fromKey(prefs.getString(KEY_KEYPAD, null)),
        autoOpen = prefs.getBoolean(KEY_AUTO_OPEN, false),
        defaultSize = CalculatorSize.fromKey(prefs.getString(KEY_DEFAULT_SIZE, null)),
    )

    private fun persist(value: CalculatorSettings) {
        prefs.edit()
            .putString(KEY_KEYPAD, value.keypad.key)
            .putBoolean(KEY_AUTO_OPEN, value.autoOpen)
            .putString(KEY_DEFAULT_SIZE, value.defaultSize.key)
            .apply()
        _settings.value = value
    }

    companion object {
        private const val PREFS = "talex.calculator"
        private const val KEY_KEYPAD = "keypad"
        private const val KEY_AUTO_OPEN = "auto_open"
        private const val KEY_DEFAULT_SIZE = "default_size"
    }
}
