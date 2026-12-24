package org.marsevents

import android.app.Activity
import android.content.Intent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.material3.*
import androidx.compose.foundation.layout.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import kotlinx.coroutines.*
import java.io.File

/** Stage a file privately before opening Android's document picker. Never request storage permission. */
@Composable internal fun FileExport(label:String,name:String,mime:String,enabled:Boolean=true,uniform:Boolean=true,produce:()->ByteArray) {
    val context=LocalContext.current;val scope=rememberCoroutineScope()
    var path by rememberSaveable {mutableStateOf<String?>(null)}
    var busy by remember {mutableStateOf(false)}
    var status by remember {mutableIntStateOf(0)}
    val save=rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) {result->
        val staged=path?.let{File(context.cacheDir,it)};path=null
        val uri=if(result.resultCode==Activity.RESULT_OK)result.data?.data else null
        if(uri!=null&&staged!=null)scope.launch {
            busy=true
            try {withContext(Dispatchers.IO){staged.inputStream().use{input->checkNotNull(context.contentResolver.openOutputStream(uri,"wt")).use{input.copyTo(it)}}};status=R.string.export_saved}
            catch(e:CancellationException){throw e}catch(_:Exception){status=R.string.export_error}
            finally{staged.delete();busy=false}
        }else staged?.delete()
    }
    val exportAction:()->Unit = {scope.launch {
        busy=true;status=0
        var staged:File?=null
        try {
            val file=File.createTempFile("marsevents-export-",".tmp",context.cacheDir);staged=file
            withContext(Dispatchers.IO){file.writeBytes(produce())}
            path=file.name
            save.launch(Intent(Intent.ACTION_CREATE_DOCUMENT).addCategory(Intent.CATEGORY_OPENABLE).setType(mime).putExtra(Intent.EXTRA_TITLE,name))
            staged=null
        }catch(e:CancellationException){staged?.delete();throw e}catch(_:Exception){staged?.delete();path?.let{File(context.cacheDir,it).delete()};path=null;status=R.string.export_error}
        finally{busy=false}
    }}
    val displayLabel=if(busy)stringResource(R.string.export_preparing) else label
    Column(verticalArrangement=Arrangement.spacedBy(8.dp)) {
    if(uniform)MoreAction(displayLabel,R.drawable.ic_download,onClick=exportAction,enabled=enabled&&!busy&&path==null)
    else OutlinedButton(enabled=enabled&&!busy&&path==null,onClick=exportAction){Icon(painterResource(R.drawable.ic_download),null,Modifier.size(18.dp));Spacer(Modifier.width(8.dp));Text(displayLabel)}

    if(status!=0)Text(stringResource(status),style=MaterialTheme.typography.bodySmall)
    }
}
