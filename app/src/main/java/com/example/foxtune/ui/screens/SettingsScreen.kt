package com.example.foxtune.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.foxtune.FoxTuneApplication
import com.example.foxtune.R
import com.example.foxtune.ui.components.ExtensionSettings
import com.example.foxtune.ui.theme.AmoledBlack
import com.example.foxtune.ui.theme.FoxOrange
import com.example.foxtune.ui.theme.SurfaceDark
import com.example.foxtune.ui.theme.SurfaceElevated
import com.example.foxtune.ui.theme.TextSecondary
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
    val app           = context.applicationContext as FoxTuneApplication
    val counter = app.adBlocker.counter
    val sessionCount by counter.session.collectAsState()
    val status by app.filters.status.collectAsState()
    val lastUpdateText = if (status.lastUpdate > 0L) {
        DateFormat.getDateTimeInstance().format(Date(status.lastUpdate))
    } else {
        stringResource(R.string.filters_never_updated)
    }

    val numFmt = NumberFormat.getNumberInstance()  // formats 1234567 → "1,234,567"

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
            Text("Spotify WebView", style = MaterialTheme.typography.titleLarge)

            // ── Blocked requests ─────────────────────────────────
            Card(
                shape  = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = SurfaceElevated),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    // Shield emoji + label
                    Text(
                        text  = "Spotify browser · legacy filters",
                        style = MaterialTheme.typography.labelMedium,
                        color = TextSecondary,
                    )

                    Spacer(Modifier.height(8.dp))

                    // Big number — total across all sessions
                    Text(
                        text       = numFmt.format(counter.total),
                        fontSize   = 52.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color      = FoxOrange,
                        textAlign  = TextAlign.Center,
                    )
                    Text(
                        text  = "requests blocked since install",
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextSecondary,
                        textAlign = TextAlign.Center,
                    )

                    Spacer(Modifier.height(8.dp))
                    HorizontalDivider(color = SurfaceDark)
                    Spacer(Modifier.height(8.dp))

                    // Session counter (updates live while browsing)
                    Row(
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment     = Alignment.CenterVertically,
                    ) {
                        Text(
                            text       = numFmt.format(sessionCount),
                            fontWeight = FontWeight.Bold,
                            color      = FoxOrange,
                            fontSize   = 20.sp,
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text  = "blocked this session",
                            style = MaterialTheme.typography.bodySmall,
                            color = TextSecondary,
                        )
                    }
                }
            }

            HorizontalDivider(color = TextSecondary.copy(alpha = 0.15f))

            // ── Filter List Update ───────────────────────────────────────────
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
                    text = "These domain lists only affect Spotify inside FoxTune. They do not update uBlock Origin.",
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

            // ── About ────────────────────────────────────────────────────────
            Text(
                text  = stringResource(R.string.about_blurb),
                style = MaterialTheme.typography.bodySmall,
                color = TextSecondary,
            )
        }
    }
}
