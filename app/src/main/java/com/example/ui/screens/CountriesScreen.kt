package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForwardIos
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.CountryFilter
import com.example.data.CountrySortOrder
import com.example.data.CountrySummary
import com.example.ui.components.EmptyStateView
import com.example.ui.components.SearchInputField
import com.example.ui.components.formatCount
import com.example.ui.theme.LocalStudioColors
import java.util.Locale

@Composable
fun CountriesScreen(
    countries: List<CountrySummary>,
    query: String,
    filter: CountryFilter,
    sortOrder: CountrySortOrder,
    onQueryChange: (String) -> Unit,
    onFilterChange: (CountryFilter) -> Unit,
    onSortOrderChange: (CountrySortOrder) -> Unit,
    onCountryClick: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val studio = LocalStudioColors.current
    val filteredCountries = remember(countries, query, filter, sortOrder) {
        val q = query.trim().lowercase(Locale.ROOT)
        val base = countries.filter { country ->
            val matchesFilter = when (filter) {
                CountryFilter.ALL -> true
                CountryFilter.ARAB -> country.isArab
            }
            val matchesQuery = q.isEmpty() ||
                country.arabicName.lowercase(Locale.ROOT).contains(q) ||
                country.englishName.lowercase(Locale.ROOT).contains(q) ||
                country.code.lowercase(Locale.ROOT).contains(q)
            matchesFilter && matchesQuery
        }
        when (sortOrder) {
            CountrySortOrder.COUNT_DESC -> base.sortedByDescending { it.count }
            CountrySortOrder.ALPHA_ASC -> base.sortedBy { it.arabicName }
        }
    }

    Column(modifier = modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp),
        ) {
            Text(
                text = stringResource(R.string.nav_countries),
                style = MaterialTheme.typography.headlineMedium,
                color = MaterialTheme.colorScheme.onBackground,
                fontWeight = FontWeight.Bold,
            )
            Text(
                text = "${filteredCountries.size} من أصل ${countries.size} دولة",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(modifier = Modifier.height(12.dp))
            SearchInputField(
                query = query,
                onQueryChange = onQueryChange,
                placeholder = stringResource(R.string.search_countries_placeholder),
                testTag = "countries_search_input",
            )
            Spacer(modifier = Modifier.height(8.dp))
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                FilterChip(
                    selected = filter == CountryFilter.ALL,
                    onClick = { onFilterChange(CountryFilter.ALL) },
                    label = { Text(stringResource(R.string.filter_all)) },
                    modifier = Modifier.testTag("countries_filter_all"),
                )
                FilterChip(
                    selected = filter == CountryFilter.ARAB,
                    onClick = { onFilterChange(CountryFilter.ARAB) },
                    label = { Text(stringResource(R.string.filter_arab_countries)) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = studio.amberContainer,
                        selectedLabelColor = studio.amber,
                    ),
                    modifier = Modifier.testTag("countries_filter_arab"),
                )
                Spacer(modifier = Modifier.weight(1f))
                FilterChip(
                    selected = sortOrder == CountrySortOrder.COUNT_DESC,
                    onClick = {
                        onSortOrderChange(
                            if (sortOrder == CountrySortOrder.COUNT_DESC) {
                                CountrySortOrder.ALPHA_ASC
                            } else {
                                CountrySortOrder.COUNT_DESC
                            }
                        )
                    },
                    label = {
                        Text(
                            stringResource(
                                if (sortOrder == CountrySortOrder.COUNT_DESC) {
                                    R.string.filter_most_channels
                                } else {
                                    R.string.filter_alpha
                                }
                            )
                        )
                    },
                )
            }
        }

        if (filteredCountries.isEmpty()) {
            EmptyStateView(
                icon = Icons.Rounded.Public,
                title = stringResource(R.string.empty_search_title),
                subtitle = stringResource(R.string.empty_search_subtitle),
            )
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 28.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                items(filteredCountries, key = { it.code }) { country ->
                    CountryRowCard(
                        country = country,
                        onClick = { onCountryClick(country.code) },
                    )
                }
            }
        }
    }
}

@Composable
private fun CountryRowCard(
    country: CountrySummary,
    onClick: () -> Unit,
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("country_row_${country.code}")
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.65f)),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = country.flagEmoji,
                style = MaterialTheme.typography.headlineSmall,
            )
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = country.arabicName,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = "${country.englishName} • ${country.code}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Surface(
                shape = RoundedCornerShape(999.dp),
                color = MaterialTheme.colorScheme.primaryContainer,
            ) {
                Text(
                    text = formatCount(country.count),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                )
            }
            Spacer(modifier = Modifier.width(8.dp))
            Icon(
                imageVector = Icons.AutoMirrored.Rounded.ArrowForwardIos,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(14.dp),
            )
        }
    }
}
