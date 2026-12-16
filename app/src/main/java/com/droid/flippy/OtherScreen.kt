package com.droid.flippy

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.navigation.NavController
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun OtherScreen(navController: NavController, spamViewModel: SpamViewModel) {
    val haptics = LocalHapticFeedback.current
    val context = LocalContext.current
    val accent = MaterialTheme.colorScheme.primary
    val sections = functionDestinationSections()

    var query by remember { mutableStateOf("") }

    // Filter each section's destinations by title + description. Only the
    // rendered copy is filtered; the catalog (functionDestinationSections)
    // stays the source of truth, so clearing the field restores everything.
    val needle = query.trim().lowercase(Locale.getDefault())
    val visibleSections = if (needle.isEmpty()) {
        sections
    } else {
        sections.mapNotNull { (section, destinations) ->
            val matches = destinations.filter {
                it.title.lowercase(Locale.getDefault()).contains(needle) ||
                    it.description.lowercase(Locale.getDefault()).contains(needle)
            }
            if (matches.isEmpty()) null else section to matches
        }
    }

    MaterialBackground(accentColor = accent) {
        Scaffold(containerColor = MaterialTheme.colorScheme.background) { paddingValues ->
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(paddingValues)
                    .padding(horizontal = 16.dp),
            ) {
                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 20.dp, bottom = 8.dp),
                    placeholder = { Text(stringResource(R.string.functions_search_hint)) },
                    leadingIcon = {
                        Icon(Icons.Default.Search, contentDescription = stringResource(R.string.cd_search))
                    },
                    trailingIcon = {
                        if (query.isNotEmpty()) {
                            IconButton(onClick = { query = "" }) {
                                Icon(Icons.Default.Clear, contentDescription = stringResource(R.string.cd_clear))
                            }
                        }
                    },
                    singleLine = true,
                    shape = MaterialTheme.shapes.extraLarge,
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                )

                if (visibleSections.isEmpty()) {
                    Box(
                        modifier = Modifier.fillMaxSize(),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = stringResource(R.string.functions_search_empty),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                } else {
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        verticalArrangement = Arrangement.spacedBy(24.dp),
                        contentPadding = PaddingValues(top = 12.dp, bottom = 120.dp),
                    ) {
                        visibleSections.forEach { (section, destinations) ->
                            item(key = section) {
                                FunctionSectionBlock(
                                    title = localizedSectionTitle(section),
                                    items = destinations,
                                    accent = accent,
                                    onClick = { destination ->
                                        haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                                        openFunctionDestination(destination, navController, context)
                                    },
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun FunctionSectionBlock(
    title: String,
    items: List<FunctionDestination>,
    accent: androidx.compose.ui.graphics.Color,
    onClick: (FunctionDestination) -> Unit,
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        M3SegmentedListSectionHeader(title = title)
        M3SegmentedList(items = items) { index, count, item ->
            M3SegmentedListItem(
                index = index,
                count = count,
                headline = item.title,
                supporting = item.description.takeIf { it.isNotBlank() },
                leadingIcon = item.icon,
                showChevron = !item.requiresRoot,
                trailingContent = if (item.requiresRoot) {
                    {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            RootBadge(accentColor = accent)
                            Spacer(Modifier.width(4.dp))
                            Icon(
                                imageVector = Icons.Default.ChevronRight,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(20.dp),
                            )
                        }
                    }
                } else null,
                onClick = { onClick(item) },
            )
        }
    }
}
