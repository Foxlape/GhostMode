package com.ghostmode.app.ui.tools

import android.text.format.Formatter
import androidx.compose.foundation.background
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberTopAppBarState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.ghostmode.app.R
import com.ghostmode.app.ui.MainViewModel
import com.ghostmode.app.ui.ReportError
import com.ghostmode.app.ui.ReportPhase
import com.ghostmode.app.ui.components.GhostCard
import com.ghostmode.app.ui.components.ScreenPadding
import com.ghostmode.app.ui.components.SubScreenTopBar
import com.ghostmode.app.ui.components.rememberCopyToClipboard
import com.ghostmode.app.ui.theme.LocalGhostColors
import com.ghostmode.app.ui.theme.MonoStyle

/** Lines per preview block: a whole report is thousands of lines, one composable each would be wasteful. */
private const val PREVIEW_CHUNK_LINES = 40

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ReportScreen(vm: MainViewModel, onBack: () -> Unit) {
    val state by vm.report.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val copy = rememberCopyToClipboard()
    val scrollBehavior = TopAppBarDefaults.exitUntilCollapsedScrollBehavior(rememberTopAppBarState())
    var comment by rememberSaveable { mutableStateOf("") }
    var showText by rememberSaveable { mutableStateOf(false) }
    val chunks = remember(state.text) { state.text.lines().chunked(PREVIEW_CHUNK_LINES) { it.joinToString("\n") } }
    val size = remember(state.text) { Formatter.formatShortFileSize(context, state.text.toByteArray().size.toLong()) }

    LaunchedEffect(Unit) { vm.prepareReport() }

    Scaffold(
        modifier = Modifier.nestedScroll(scrollBehavior.nestedScrollConnection),
        topBar = { SubScreenTopBar(stringResource(R.string.report_title), onBack, scrollBehavior) }
    ) { padding ->
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(
                start = ScreenPadding,
                end = ScreenPadding,
                top = padding.calculateTopPadding() + 4.dp,
                bottom = padding.calculateBottomPadding() + 24.dp
            )
        ) {
            if (state.phase == ReportPhase.SENT) {
                item { SentCard(state.reportId.orEmpty(), onCopy = copy, onDone = onBack) }
                return@LazyColumn
            }
            item {
                Column(Modifier.padding(horizontal = 4.dp).padding(bottom = 16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(stringResource(R.string.report_intro), style = MaterialTheme.typography.bodyMedium)
                    Text(
                        stringResource(R.string.report_tip),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            if (state.phase == ReportPhase.IDLE || state.phase == ReportPhase.COLLECTING) {
                item {
                    Row(
                        Modifier.fillMaxWidth().padding(vertical = 24.dp),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        CircularProgressIndicator(Modifier.size(24.dp), strokeWidth = 2.dp)
                        Spacer(Modifier.width(12.dp))
                        Text(stringResource(R.string.report_collecting))
                    }
                }
                return@LazyColumn
            }
            val sending = state.phase == ReportPhase.SENDING
            if (state.systemLogsMissing) {
                item {
                    Text(
                        stringResource(R.string.report_no_shell),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.error,
                        modifier = Modifier.padding(horizontal = 4.dp).padding(bottom = 12.dp)
                    )
                }
            }
            item {
                OutlinedTextField(
                    value = comment,
                    onValueChange = { comment = it },
                    label = { Text(stringResource(R.string.report_comment_label)) },
                    minLines = 3,
                    enabled = !sending,
                    modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp)
                )
            }
            item {
                Text(
                    stringResource(R.string.report_size, size),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = 4.dp).padding(bottom = 12.dp)
                )
            }
            if (state.error != ReportError.NONE) {
                item {
                    Text(
                        stringResource(if (state.error == ReportError.RATE_LIMITED) R.string.report_rate_limited else R.string.report_failed),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.error,
                        modifier = Modifier.padding(horizontal = 4.dp).padding(bottom = 12.dp)
                    )
                }
            }
            item {
                Row(Modifier.fillMaxWidth().padding(bottom = 16.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    OutlinedButton(onClick = { showText = !showText }, modifier = Modifier.weight(1f)) {
                        Text(stringResource(if (showText) R.string.report_hide else R.string.report_show))
                    }
                    Button(onClick = { vm.sendReport(comment) }, enabled = !sending, modifier = Modifier.weight(1f)) {
                        if (sending) {
                            CircularProgressIndicator(Modifier.size(18.dp), strokeWidth = 2.dp)
                            Spacer(Modifier.width(8.dp))
                        }
                        Text(stringResource(R.string.report_send))
                    }
                }
            }
            if (showText) {
                items(chunks) { chunk ->
                    Text(
                        chunk,
                        style = MonoStyle.copy(fontSize = 10.sp, lineHeight = 14.sp, textDirection = TextDirection.Ltr),
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(MaterialTheme.colorScheme.surfaceContainer)
                            .padding(horizontal = 12.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun SentCard(reportId: String, onCopy: (String) -> Unit, onDone: () -> Unit) {
    GhostCard {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Outlined.CheckCircle, null, tint = LocalGhostColors.current.success)
            Spacer(Modifier.width(12.dp))
            Text(stringResource(R.string.report_sent_title), style = MaterialTheme.typography.titleMedium)
        }
        Spacer(Modifier.height(10.dp))
        Text(
            stringResource(R.string.report_sent_text),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(Modifier.height(14.dp))
        Text(reportId, style = MonoStyle.copy(fontSize = 22.sp, lineHeight = 28.sp, textDirection = TextDirection.Ltr))
        Spacer(Modifier.height(14.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            OutlinedButton(onClick = { onCopy(reportId) }) {
                Icon(Icons.Outlined.ContentCopy, null, Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text(stringResource(R.string.action_copy))
            }
            Button(onClick = onDone) { Text(stringResource(R.string.action_close)) }
        }
    }
}
