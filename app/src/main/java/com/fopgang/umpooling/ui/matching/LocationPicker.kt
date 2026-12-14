package com.fopgang.umpooling.ui.matching

import com.fopgang.umpooling.ui.theme.LocalBrandPalette
import com.fopgang.umpooling.ui.theme.darkBrandGlass

import androidx.compose.foundation.clickable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Place
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import android.content.Context
import androidx.compose.ui.platform.LocalContext
import com.fopgang.umpooling.R
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.fopgang.umpooling.data.CampusLocation
import com.fopgang.umpooling.data.CampusLocationProvider
import com.fopgang.umpooling.ui.theme.PoolDesign

/**
 * Reusable location selector Composable backed by the 80 verified UM campus locations,
 * equipped with both a fast search list and an interactive visual Map Picker (FR2.1).
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LocationSelectorField(
    label: String,
    selectedLocation: CampusLocation?,
    onLocationSelected: (CampusLocation) -> Unit,
    modifier: Modifier = Modifier
) {
    val dark = LocalBrandPalette.current.dark
    val shape = if (dark) RoundedCornerShape(6.dp) else androidx.compose.material3.OutlinedTextFieldDefaults.shape
    LocationPicker(selectedLocation, onLocationSelected, modifier) { chooseFromList, chooseOnMap ->
        OutlinedTextField(
            value = selectedLocation?.name ?: "",
            onValueChange = {},
            readOnly = true,
            label = { Text(label, maxLines = 1, overflow = TextOverflow.Ellipsis) },
            singleLine = true,
            placeholder = { Text(stringResource(R.string.location_picker_placeholder), color = PoolDesign.Placeholder) },
            trailingIcon = {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = chooseOnMap) {
                        Icon(
                            Icons.Default.Place,
                            contentDescription = stringResource(R.string.location_picker_map_action),
                            tint = if (dark) MaterialTheme.colorScheme.primary else Color(0xFF8A3524)
                        )
                    }
                    IconButton(onClick = chooseFromList) {
                        Icon(Icons.Default.ArrowDropDown, contentDescription = stringResource(R.string.location_picker_list_action))
                    }
                }
            },
            modifier = Modifier.fillMaxWidth().darkBrandGlass(shape).clickable(onClick = chooseFromList),
            shape = shape,
            enabled = false,
            colors = androidx.compose.material3.OutlinedTextFieldDefaults.colors(
                disabledTextColor = MaterialTheme.colorScheme.onSurface,
                disabledBorderColor = if (dark) Color.Transparent else MaterialTheme.colorScheme.outline,
                disabledLabelColor = MaterialTheme.colorScheme.onSurfaceVariant,
                disabledPlaceholderColor = MaterialTheme.colorScheme.onSurfaceVariant,
                disabledTrailingIconColor = MaterialTheme.colorScheme.onSurfaceVariant
            )
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun LocationPicker(
    selectedLocation: CampusLocation?,
    onLocationSelected: (CampusLocation) -> Unit,
    modifier: Modifier = Modifier,
    trigger: @Composable (chooseFromList: () -> Unit, chooseOnMap: () -> Unit) -> Unit,
) {
    var showSheet by rememberSaveable { mutableStateOf(false) }
    var showMapDialog by rememberSaveable { mutableStateOf(false) }
    var searchQuery by rememberSaveable { mutableStateOf("") }

    Box(modifier = modifier) {
        trigger({ showSheet = true }, { showMapDialog = true })
    }

    // Modal Bottom Sheet with Search and Map Picker CTA
    if (showSheet) {
        ModalBottomSheet(
            onDismissRequest = {
                showSheet = false
                searchQuery = ""
            },
            sheetState = rememberModalBottomSheetState()
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
                    .heightIn(max = 520.dp)
            ) {
                // Interactive Map Shortcut Button
                OutlinedButton(
                    onClick = {
                        showSheet = false
                        searchQuery = ""
                        showMapDialog = true
                    },
                    modifier = Modifier.fillMaxWidth(),
                    colors = ButtonDefaults.outlinedButtonColors(
                        contentColor = Color(0xFF8A3524)
                    )
                ) {
                    Icon(Icons.Default.Place, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(stringResource(R.string.location_picker_open_map))
                }

                Spacer(modifier = Modifier.height(10.dp))

                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    placeholder = { Text(stringResource(R.string.location_picker_search), color = PoolDesign.Placeholder) },
                    singleLine = true,
                    trailingIcon = {
                        if (searchQuery.isNotEmpty()) {
                            IconButton(onClick = { searchQuery = "" }) {
                                Icon(Icons.Default.Clear, contentDescription = stringResource(R.string.location_picker_clear))
                            }
                        }
                    },
                    modifier = Modifier.fillMaxWidth()
                )

                Spacer(modifier = Modifier.height(8.dp))

                val filtered = remember(searchQuery) {
                    CampusLocationProvider.search(searchQuery)
                }

                LazyColumn(modifier = Modifier.fillMaxWidth()) {
                    items(filtered, key = { it.id }) { loc ->
                        ListItem(
                            headlineContent = { Text(loc.name) },
                            supportingContent = {
                                val category = LocalContext.current.locationCategoryLabel(loc.category)
                                Text(if (loc.lat != null && loc.lng != null) {
                                    stringResource(R.string.location_picker_coordinates, category, loc.lat, loc.lng)
                                } else {
                                    stringResource(R.string.location_picker_no_coordinates, category)
                                })
                            },
                            leadingContent = {
                                Icon(
                                    Icons.Default.Place,
                                    contentDescription = null,
                                    tint = if (loc.id.startsWith("kk")) Color(0xFF2E7D32) else Color(0xFFF08F76)
                                )
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    onLocationSelected(loc)
                                    showSheet = false
                                    searchQuery = ""
                                }
                        )
                    }
                }
            }
        }
    }

    // Interactive Map Picker Dialog
    if (showMapDialog) {
        MapPickerDialog(
            initialLocation = selectedLocation,
            onLocationConfirmed = { loc ->
                onLocationSelected(loc)
                showMapDialog = false
            },
            onDismiss = { showMapDialog = false }
        )
    }
}

internal fun Context.locationCategoryLabel(category: String): String {
    val label = when (category) {
        "Faculties, Academies & Academic Institutes" -> R.string.location_category_faculties
        "Residential Colleges (Kolej Kediaman KK1 - KK13)" -> R.string.location_category_colleges
        "Central Facilities, Landmarks & Health Services" -> R.string.location_category_facilities
        "Campus Gates & Vehicular Access Points" -> R.string.location_category_gates
        "Public Transit & Rail Stations (Feeder Hubs)" -> R.string.location_category_transit
        "Off-Campus Student Residential Zones (Survey Aligned)" -> R.string.location_category_residential
        "Campus Landmark" -> R.string.location_category_landmark
        "Custom Location" -> R.string.location_category_custom
        else -> return category
    }
    return getString(label)
}
