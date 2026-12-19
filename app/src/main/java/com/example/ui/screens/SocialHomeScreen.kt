package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.firebase.FirestoreSocialAndPodsRepository
import com.example.firebase.OpportunityAndSocialStore
import com.example.firebase.UiState
import com.example.ui.viewmodel.AtlasUiState

/**
 * Social-first entry point. The complete Circle experience remains available in
 * Resonance Network as well; both entries intentionally share the same store.
 */
@Composable
fun SocialHomeScreen(
    state: AtlasUiState,
    store: OpportunityAndSocialStore,
    socialRepo: FirestoreSocialAndPodsRepository?,
    onShowMessage: (String) -> Unit,
    onBlockResident: (String, String) -> Unit,
    onReportContent: (String, String, String) -> Unit,
    onMarkNotificationRead: (String) -> Unit,
    onOpenChart: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val chart = state.activeFrameChart ?: state.calculatedChart
    val savedCharts = (state.chartsState as? UiState.Success)?.data.orEmpty()

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentAlignment = Alignment.TopCenter,
    ) {
        when {
            chart != null -> Column(
                modifier = Modifier
                    .widthIn(max = 680.dp)
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp, vertical = 8.dp),
            ) {
                CircleSocialSection(
                    chart = chart,
                    savedCharts = savedCharts,
                    store = store,
                    state = state,
                    socialRepo = socialRepo,
                    onShowMessage = onShowMessage,
                    onBlockResident = onBlockResident,
                    onReportContent = onReportContent,
                    onMarkNotificationRead = onMarkNotificationRead,
                )
            }

            state.chartsState is UiState.Loading || state.isCalculatingChart -> Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(48.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                CircularProgressIndicator()
                Text(
                    text = "Preparing your Circle…",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }

            else -> Column(
                modifier = Modifier
                    .widthIn(max = 520.dp)
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(24.dp),
                verticalArrangement = Arrangement.Center,
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    shape = MaterialTheme.shapes.large,
                ) {
                    Column(
                        modifier = Modifier.padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(14.dp),
                    ) {
                        Text(
                            text = "Your Circle starts with your chart",
                            style = MaterialTheme.typography.headlineSmall,
                            textAlign = TextAlign.Center,
                        )
                        Text(
                            text = "Create or select a birth chart to personalize stories, posts, channels, and messages. Every existing chart tool is still available in the Chart workspace.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center,
                        )
                        Button(
                            onClick = onOpenChart,
                            modifier = Modifier.testTag("home_open_chart_button"),
                        ) {
                            Icon(Icons.Outlined.Add, contentDescription = null)
                            Text("Open Chart Workspace", modifier = Modifier.padding(start = 8.dp))
                        }
                    }
                }
            }
        }
    }
}
