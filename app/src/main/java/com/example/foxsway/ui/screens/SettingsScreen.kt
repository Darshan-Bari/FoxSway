package com.example.foxsway.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.foxsway.FoxSwayApplication
import com.example.foxsway.R
import com.example.foxsway.ui.components.ExtensionSettings
import com.example.foxsway.ui.theme.AmoledBlack
import com.example.foxsway.ui.theme.FoxOrange
import com.example.foxsway.ui.theme.SurfaceElevated
import com.example.foxsway.ui.theme.TextSecondary
import java.text.DateFormat
import java.text.NumberFormat
import java.util.Date

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val context       = LocalContext.current
    val app           = context.applicationContext as FoxSwayApplication
    val counter = app.adBlocker.counter
    val sessionCount by counter.session.collectAsState()
    val status by app.filters.status.collectAsState()
    val lastUpdateText = if (status.lastUpdate > 0L) {
        DateFormat.getDateTimeInstance().format(Date(status.lastUpdate))
    } else {
        stringResource(R.string.filters_never_updated)
    }

    val numFmt = NumberFormat.getNumberInstance()

    Scaffold(
        modifier       = modifier.fillMaxSize(),
        containerColor = AmoledBlack,
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.settings)) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor    = AmoledBlack,
                    titleContentColor = MaterialTheme.colorScheme.onBackground,
                ),
            )
        },
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(20.dp),
        ) {

            ExtensionSettings(app)
            HorizontalDivider(color = TextSecondary.copy(alpha = 0.15f))
            Text("Spotify filters", style = MaterialTheme.typography.titleLarge)
            Card(
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = SurfaceElevated),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text("Requests blocked", style = MaterialTheme.typography.titleMedium)
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        BlockedCount("This session", numFmt.format(sessionCount), Modifier.weight(1f))
                        BlockedCount("Since install", numFmt.format(counter.total), Modifier.weight(1f))
                    }
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text  = stringResource(R.string.filter_lists),
                    style = MaterialTheme.typography.titleMedium,
                )
                Text(
                    text  = stringResource(R.string.filters_last_updated, lastUpdateText),
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary,
                )
                Text(
                    text = stringResource(R.string.domain_filter_scope, stringResource(R.string.app_name)),
                    style = MaterialTheme.typography.bodySmall,
                )
                Button(
                    onClick = app::updateFilters,
                    enabled = !status.updating,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(stringResource(if (status.updating) R.string.updating_filters else R.string.update_filters))
                }
                status.failed?.let { failed ->
                    val message = when {
                        failed.isEmpty() -> stringResource(R.string.filters_updated)
                        failed.size == 3 -> "Couldn’t update filters. Existing rules are still active."
                        else -> "Updated available lists. Kept existing rules for ${failed.joinToString()}."
                    }
                    Text(message, style = MaterialTheme.typography.bodySmall)
                }
            }

            HorizontalDivider(color = TextSecondary.copy(alpha = 0.15f))

            Text(
                text  = stringResource(R.string.about_blurb),
                style = MaterialTheme.typography.bodySmall,
                color = TextSecondary,
            )
        }
    }
}

@Composable
private fun BlockedCount(label: String, total: String, modifier: Modifier) {
    Column(modifier) {
        Text(total, color = FoxOrange, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
        Text(label, style = MaterialTheme.typography.bodySmall, color = TextSecondary)
    }
}
