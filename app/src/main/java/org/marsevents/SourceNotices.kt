package org.marsevents

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

@Composable internal fun SourceNotices() {
    val context=LocalContext.current
    var open by remember { mutableStateOf(false) }
    var notices by remember { mutableStateOf<String?>(null) }
    LaunchedEffect(Unit) { notices=withContext(Dispatchers.IO) { context.assets.open("SOURCE-NOTICES.txt").bufferedReader().use { it.readText() } } }
    MoreAction(stringResource(R.string.read_notices),R.drawable.ic_info,onClick={open=true},enabled=notices!=null)
    FileExport(stringResource(R.string.download_notices),"MarsEvents-sources-and-licences.txt","text/plain",notices!=null,uniform=true) { checkNotNull(notices).toByteArray(Charsets.UTF_8) }
    if(open) Dialog(onDismissRequest={open=false},properties=DialogProperties(usePlatformDefaultWidth=false)) {
        Surface(Modifier.fillMaxSize(),color=MaterialTheme.colorScheme.background) {
            Column(Modifier.fillMaxSize().padding(20.dp),verticalArrangement=Arrangement.spacedBy(12.dp)) {
                Text(stringResource(R.string.notices_title),style=MaterialTheme.typography.headlineSmall)
                Text(stringResource(R.string.extra_28),style=MaterialTheme.typography.bodySmall)
                TextButton(onClick={open=false}) { Text(stringResource(R.string.close)) }
                LazyColumn(Modifier.weight(1f),verticalArrangement=Arrangement.spacedBy(12.dp)) {
                    items(notices.orEmpty().split("\n\n")) { paragraph ->
                        SelectionContainer { Text(paragraph,style=MaterialTheme.typography.bodySmall) }
                    }
                }
            }
        }
    }
}
