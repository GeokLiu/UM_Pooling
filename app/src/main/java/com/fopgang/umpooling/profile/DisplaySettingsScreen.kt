package com.fopgang.umpooling.profile

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.fopgang.umpooling.R
import com.fopgang.umpooling.booking.Glass
import com.fopgang.umpooling.booking.RideHeader
import com.fopgang.umpooling.booking.RidePage

internal enum class ThemeMode(@StringRes val label: Int) {
    SYSTEM(R.string.display_theme_system),
    LIGHT(R.string.display_theme_light),
    DARK(R.string.display_theme_dark);

    fun isDark(systemIsDark: Boolean): Boolean = when (this) {
        SYSTEM -> systemIsDark
        LIGHT -> false
        DARK -> true
    }
}

internal enum class TextSize(@StringRes val label: Int, val multiplier: Float) {
    DEFAULT(R.string.display_text_default, 1f),
    LARGE(R.string.display_text_large, 1.15f),
    EXTRA_LARGE(R.string.display_text_extra_large, 1.30f)
}

internal data class DisplayPreferences(
    val theme: ThemeMode = ThemeMode.SYSTEM,
    val textSize: TextSize = TextSize.DEFAULT
)

@Composable
internal fun DisplaySettingsScreen(
    preferences: DisplayPreferences,
    onChange: (DisplayPreferences) -> Unit,
    back: () -> Unit
) {
    RidePage {
        Column(Modifier.padding(24.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
            RideHeader(stringResource(R.string.interface_and_display), back)
            DisplayOptions(
                title = R.string.display_dark_mode,
                options = ThemeMode.entries,
                selected = preferences.theme,
                label = { it.label },
                onSelect = { onChange(preferences.copy(theme = it)) }
            )
            DisplayOptions(
                title = R.string.display_text_size,
                options = TextSize.entries,
                selected = preferences.textSize,
                label = { it.label },
                onSelect = { onChange(preferences.copy(textSize = it)) }
            )
        }
    }
}

@Composable
private fun <T> DisplayOptions(
    @StringRes title: Int,
    options: List<T>,
    selected: T,
    label: (T) -> Int,
    onSelect: (T) -> Unit
) {
    Glass {
        Text(
            text = stringResource(title),
            modifier = Modifier.padding(bottom = 4.dp).semantics { heading() },
            fontSize = 15.sp,
            fontWeight = FontWeight.Bold
        )
        Column(Modifier.selectableGroup()) {
            for (option in options) {
                val checked = option == selected
                Row(
                    modifier = Modifier.fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .selectable(
                            selected = checked,
                            role = Role.RadioButton,
                            onClick = { onSelect(option) }
                        )
                        .padding(vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    RadioButton(selected = checked, onClick = null)
                    Text(
                        text = stringResource(label(option)),
                        modifier = Modifier.padding(start = 12.dp),
                        fontSize = 16.sp
                    )
                }
            }
        }
    }
}
