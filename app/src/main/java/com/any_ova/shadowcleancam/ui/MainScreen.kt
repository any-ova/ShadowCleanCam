package com.any_ova.shadowcleancam.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoFixHigh   // иконка "коррекция"
import androidx.compose.material.icons.filled.AutoFixOff   // иконка "коррекция выкл"
import androidx.compose.material.icons.filled.Camera
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.any_ova.shadowcleancam.MainUiState
import com.any_ova.shadowcleancam.MainViewModel
import com.any_ova.shadowcleancam.components.CameraPreviewComposable
import com.any_ova.shadowcleancam.components.ShadowOverlay

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MainScreen(
    viewModel: MainViewModel,
    state: MainUiState,
    onToggleShadowHighlight: () -> Unit,
    onToggleShadowRemoval: () -> Unit,        // ← ДОБАВЛЕНО
    onResetStats: () -> Unit,
    onCameraReady: () -> Unit,
    onPreviewSizeChanged: (Int, Int) -> Unit

) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        Column {
            TopAppBar(
                title = {
                    Text(
                        text = "ShadowCleanCam",
                        style = MaterialTheme.typography.titleLarge
                    )
                },
                actions = {
                    Icon(
                        imageVector = Icons.Filled.Camera,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary
                    )
                }
            )

            if (!state.hasCameraPermission) {
                NoPermissionView()
            } else {
                CameraAndStatsSection(
                    viewModel = viewModel,
                    state = state,
                    onToggleShadowHighlight = onToggleShadowHighlight,
                    onToggleShadowRemoval = onToggleShadowRemoval,   // ← ДОБАВЛЕНО
                    onResetStats = onResetStats,
                    onCameraReady = onCameraReady,
                    onPreviewSizeChanged = viewModel::onPreviewSizeChanged
                )
            }
        }
    }
}

@Composable
private fun NoPermissionView() {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .padding(24.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = "Нет доступа к камере. Разреши камеру в настройках.",
            style = MaterialTheme.typography.bodyLarge
        )
    }
}

@Composable
private fun CameraAndStatsSection(
    viewModel: MainViewModel,
    state: MainUiState,
    onToggleShadowHighlight: () -> Unit,
    onToggleShadowRemoval: () -> Unit,        // ← ДОБАВЛЕНО
    onResetStats: () -> Unit,
    onCameraReady: () -> Unit,
    onPreviewSizeChanged: (Int, Int) -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 12.dp)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .padding(top = 8.dp)
                .clip(MaterialTheme.shapes.large)
        ) {
            CameraPreviewComposable(
                modifier = Modifier.fillMaxSize(),
                viewModel = viewModel,
                onCameraReady = onCameraReady,
                onPreviewSizeChanged = onPreviewSizeChanged   // ← ДОБАВИТЬ
            )

            ShadowOverlay(
                modifier = Modifier.fillMaxSize(),
                facesInFrame = state.facesInFrame,
                shadowCoveragePercent = state.faceShadowCoveragePercent,
                faceBoundsNorm = state.faceBoundsNorm,
                shadowMask = state.shadowMask,
                correctedBitmap = state.correctedFaceBitmap,
                sourceWidth = state.sourceWidth,
                sourceHeight = state.sourceHeight,
                showHighlight = state.isShadowHighlightEnabled,
                showCorrected = state.isShadowRemovalEnabled

            )

            if (state.isProcessing) {
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) {
                    CircularProgressIndicator()
                }
            }
        }

        ControlPanel(
            state = state,
            onToggleShadowHighlight = onToggleShadowHighlight,
            onToggleShadowRemoval = onToggleShadowRemoval,           // ← ДОБАВЛЕНО
            onResetStats = onResetStats
        )
    }
}

@Composable
private fun ControlPanel(
    state: MainUiState,
    onToggleShadowHighlight: () -> Unit,
    onToggleShadowRemoval: () -> Unit,        // ← ДОБАВЛЕНО
    onResetStats: () -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surface
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = 6.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp)
        ) {
            // ── Переключатель подсветки теней (уже был) ──────────────────
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = if (state.isShadowHighlightEnabled)
                            Icons.Filled.Visibility else Icons.Filled.VisibilityOff,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary
                    )
                    Spacer(modifier = Modifier.size(8.dp))
                    Text(
                        text = "Подсветка теней",
                        style = MaterialTheme.typography.titleMedium
                    )
                }
                Switch(
                    checked = state.isShadowHighlightEnabled,
                    onCheckedChange = { onToggleShadowHighlight() }
                )
            }

            Spacer(modifier = Modifier.height(8.dp))

            // ── Переключатель коррекции теней (НОВЫЙ) ────────────────────
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = if (state.isShadowRemovalEnabled)
                            Icons.Filled.AutoFixHigh else Icons.Filled.AutoFixOff,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.secondary
                    )
                    Spacer(modifier = Modifier.size(8.dp))
                    Text(
                        text = "Коррекция теней",
                        style = MaterialTheme.typography.titleMedium
                    )
                }
                Switch(
                    checked = state.isShadowRemovalEnabled,
                    onCheckedChange = { onToggleShadowRemoval() }
                )
            }

            Spacer(modifier = Modifier.height(12.dp))

            // ── Метрики ───────────────────────────────────────────────────
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                MetricItem(
                    title = "Лиц в кадре",
                    value = state.facesInFrame.toString()
                )
                MetricItem(
                    title = "Тени на лице",
                    value = state.faceShadowCoveragePercent
                        ?.let { "${"%.1f".format(it)}%" } ?: "—"
                )
                MetricItem(
                    title = "Score",
                    value = state.lastFrameShadowScore
                        ?.let { "%.2f".format(it) } ?: "—"
                )
            }

            Spacer(modifier = Modifier.height(12.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End
            ) {
                IconButton(onClick = onResetStats) {
                    Icon(
                        imageVector = Icons.Filled.Refresh,
                        contentDescription = "Сбросить"
                    )
                }
            }

            state.errorMessage?.let {
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = it,
                    color = MaterialTheme.colorScheme.error,
                    style = MaterialTheme.typography.bodySmall
                )
            }
        }
    }
}

@Composable
private fun MetricItem(title: String, value: String) {
    Column {
        Text(text = title, style = MaterialTheme.typography.bodySmall)
        Text(
            text = value,
            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold)
        )
    }
}