package org.marsevents

import android.graphics.*
import android.util.AtomicFile
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.*
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import kotlinx.coroutines.*
import org.marsevents.core.*
import java.io.File
import java.util.UUID
import kotlin.math.*

@Composable internal fun EquipmentEntry(g:MarsGeometry?,red:Boolean) {
 var open by rememberSaveable{mutableStateOf(false)}
 MoreAction(AppText.get(R.string.ui_32),R.drawable.ic_telescope,onClick={open=true})
 if(open)Dialog(onDismissRequest={open=false},properties=DialogProperties(usePlatformDefaultWidth=false)) {
  Surface(Modifier.fillMaxSize()){EquipmentView(g,red){open=false}}
 }
}
@Composable private fun EquipmentView(g:MarsGeometry?,red:Boolean,onClose:()->Unit) {
 val context=LocalContext.current;val scope=rememberCoroutineScope();val file=remember{AtomicFile(File(context.filesDir,"equipment-v1.json"))}
 var rigs by remember{mutableStateOf<List<Equipment>>(emptyList())};var loading by remember{mutableStateOf(true)};var busy by remember{mutableStateOf(false)}
 var failedLoad by remember{mutableStateOf(false)};var status by remember{mutableStateOf("")};var editor by remember{mutableStateOf<Equipment?>(null)};var adding by rememberSaveable{mutableStateOf(false)}
 var remove by remember{mutableStateOf<Equipment?>(null)};var incoming by remember{mutableStateOf<List<Equipment>?>(null)}
 var selected by rememberSaveable{mutableStateOf("")};var compare by rememberSaveable{mutableStateOf("")}
 LaunchedEffect(Unit){try{rigs=withContext(Dispatchers.IO){if(file.baseFile.exists())EquipmentBackup.decode(String(file.readFully()))else emptyList()}}catch(e:CancellationException){throw e}catch(_:Exception){failedLoad=true;status=AppText.get(R.string.ui_33)}finally{loading=false}}
 fun save(rows:List<Equipment>) {scope.launch{busy=true;try{withContext(Dispatchers.IO){val bytes=EquipmentBackup.encode(rows).toByteArray();val out=file.startWrite();try{out.write(bytes);file.finishWrite(out)}catch(e:Exception){file.failWrite(out);throw e}};rigs=rows;status=AppText.get(R.string.ui_34)}catch(e:CancellationException){throw e}catch(_:Exception){status=AppText.get(R.string.ui_35)}finally{busy=false}}}
 val importer=rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()){uri->if(uri!=null)scope.launch{try{incoming=withContext(Dispatchers.IO){checkNotNull(context.contentResolver.openInputStream(uri)).use{input->val out=java.io.ByteArrayOutputStream();val buffer=ByteArray(8192);while(true){val n=input.read(buffer);if(n<0)break;require(out.size()+n<=EquipmentBackup.maxBytes);out.write(buffer,0,n)};EquipmentBackup.decode(out.toString("UTF-8"))}}}catch(e:CancellationException){throw e}catch(_:Exception){status=AppText.get(R.string.ui_36)}}}
 val active=rigs.find{it.id==selected} ?: rigs.firstOrNull();val other=rigs.find{it.id==compare}
 LazyColumn(Modifier.systemBarsPadding().testTag("equipment-list"),contentPadding=PaddingValues(20.dp),verticalArrangement=Arrangement.spacedBy(12.dp)) {
  item {Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.SpaceBetween){Text(AppText.get(R.string.ui_21),style=MaterialTheme.typography.headlineMedium);TextButton(onClick=onClose){Text(AppText.get(R.string.ui_38))}}}
  item {Text(AppText.get(R.string.ui_39),style=MaterialTheme.typography.bodySmall)}
  if(loading||busy)item{LinearProgressIndicator(Modifier.fillMaxWidth())}
  if(status.isNotEmpty())item{Text(status)}
  item {MoreAction(AppText.get(R.string.ui_40),R.drawable.ic_plus,enabled=!loading&&!busy&&!failedLoad&&rigs.size<200,onClick={adding=true})}
  if(rigs.isEmpty()&&!loading)item{Text(AppText.get(R.string.ui_41))}
  rigs.forEach{rig->item(key=rig.id){Card(Modifier.fillMaxWidth()){Column(Modifier.padding(16.dp),verticalArrangement=Arrangement.spacedBy(6.dp)){
   Text(rig.name,style=MaterialTheme.typography.titleLarge);Text("${number(rig.apertureMm,0)} mm · f/${number(rig.focalRatio,1)} · ${rig.telescopeType}")
   Row(Modifier.horizontalScroll(rememberScrollState())){FilterChip(active?.id==rig.id,{selected=rig.id},label={Text(AppText.get(R.string.ui_43))});TextButton(onClick={compare=if(compare==rig.id)"" else rig.id}){Text(if(compare==rig.id)AppText.get(R.string.ui_44) else AppText.get(R.string.ui_45))};TextButton(enabled=!busy,onClick={editor=rig}){Text(AppText.get(R.string.ui_46))};TextButton(enabled=!busy,onClick={remove=rig}){Text(AppText.get(R.string.ui_47))}}
  }}}}
  active?.let{rig->item{EquipmentMetrics(rig,g)};if(other!=null&&other.id!=rig.id)item{EquipmentMetrics(other,g)}
   if(g!=null)item{Column(verticalArrangement=Arrangement.spacedBy(12.dp)){EquipmentFraming(rig,g,red)}}
  }
  item{FileExport(AppText.get(R.string.ui_48),"MarsEvents-equipment.csv","text/csv",rigs.isNotEmpty()){EquipmentBackup.csv(rigs).toByteArray()}}
  item{FileExport(AppText.get(R.string.ui_49),"MarsEvents-equipment-v1.json","application/json",rigs.isNotEmpty()){EquipmentBackup.encode(rigs).toByteArray()}}
  item{MoreAction(AppText.get(R.string.ui_50),R.drawable.ic_download,enabled=!busy&&!loading&&!failedLoad,onClick={importer.launch(arrayOf("application/json","text/plain"))})}
  item{Text(AppText.get(R.string.ui_51),style=MaterialTheme.typography.bodySmall)}
 }
 if(adding||editor!=null)EquipmentEditor(editor,onCancel={adding=false;editor=null}){rig->save(rigs.filterNot{it.id==rig.id}+rig);selected=rig.id;adding=false;editor=null}
 remove?.let{rig->AlertDialog(onDismissRequest={remove=null},title={Text(AppText.get(R.string.ui_52, rig.name))},text={Text(AppText.get(R.string.ui_53))},confirmButton={TextButton(onClick={save(rigs.filterNot{it.id==rig.id});remove=null}){Text(AppText.get(R.string.ui_47))}},dismissButton={TextButton(onClick={remove=null}){Text(AppText.get(R.string.ui_54))}})}
 incoming?.let{rows->AlertDialog(onDismissRequest={incoming=null},title={Text(AppText.get(R.string.ui_55, rows.size))},text={Text(AppText.get(R.string.ui_56, rows.take(8).joinToString{it.name}))},confirmButton={TextButton(enabled=rigs.size+rows.size<=200,onClick={save(EquipmentBackup.merge(rigs,rows));incoming=null}){Text(AppText.get(R.string.ui_57))}},dismissButton={TextButton(onClick={incoming=null}){Text(AppText.get(R.string.ui_54))}})}
}
@Composable private fun EquipmentMetrics(r:Equipment,g:MarsGeometry?) {
 Card(Modifier.fillMaxWidth()){Column(Modifier.padding(16.dp),verticalArrangement=Arrangement.spacedBy(6.dp)){
  Text(r.name,style=MaterialTheme.typography.titleLarge)
  Text(AppText.get(R.string.ui_58, number(r.effectiveFocalMm,1), number(r.focalRatio,2)))
  Text(AppText.get(R.string.ui_59, number(r.magnification,1), number(r.exitPupilMm,2)))
  Text(AppText.get(R.string.ui_62, number(r.eyepieceFieldDeg*60,2), if(r.fieldStopMm==null)AppText.get(R.string.ui_60)else AppText.get(R.string.ui_61)))
  Text(AppText.get(R.string.ui_63, number(r.cameraWidthDeg*60,2), number(r.cameraHeightDeg*60,2), number(r.pixelScaleArcsec,4)))
  g?.let{Text(AppText.get(R.string.ui_64, number(it.diameterArcsec,2), number(r.diskPixels(it.diameterArcsec),1)))}
  Text(AppText.get(R.string.ui_65, number(r.obstructionPercent,1), r.mount),style=MaterialTheme.typography.bodySmall)
 }}
}
@Composable private fun EquipmentEditor(original:Equipment?,onCancel:()->Unit,onSave:(Equipment)->Unit) {
 val fields=remember{linkedMapOf("name" to AppText.get(R.string.ui_67),"type" to AppText.get(R.string.ui_69),"aperture" to AppText.get(R.string.ui_71),"focal" to AppText.get(R.string.ui_73),"factor" to AppText.get(R.string.ui_75),"obstruction" to AppText.get(R.string.ui_77),"eyepiece" to AppText.get(R.string.ui_79),"apparent" to AppText.get(R.string.ui_81),"stop" to AppText.get(R.string.ui_83),"width" to AppText.get(R.string.ui_85),"height" to AppText.get(R.string.ui_87),"pixel" to AppText.get(R.string.ui_89),"bin" to AppText.get(R.string.ui_91),"mount" to AppText.get(R.string.ui_93),"rotation" to AppText.get(R.string.ui_95))}
 val values=remember{mutableStateMapOf<String,String>().apply{putAll(mapOf("name" to (original?.name ?: ""),"type" to (original?.telescopeType ?: ""),"aperture" to (original?.apertureMm?.toString() ?: ""),"focal" to (original?.focalMm?.toString() ?: ""),"factor" to (original?.multiplier?.toString() ?: "1"),"obstruction" to (original?.obstructionPercent?.toString() ?: "0"),"eyepiece" to (original?.eyepieceMm?.toString() ?: ""),"apparent" to (original?.apparentFieldDeg?.toString() ?: ""),"stop" to (original?.fieldStopMm?.toString() ?: ""),"width" to (original?.sensorWidthMm?.toString() ?: ""),"height" to (original?.sensorHeightMm?.toString() ?: ""),"pixel" to (original?.pixelMicrons?.toString() ?: ""),"bin" to (original?.binning?.toString() ?: "1"),"mount" to (original?.mount ?: ""),"rotation" to (original?.rotationDeg?.toString() ?: "0")))}}
 var mirror by rememberSaveable{mutableStateOf(original?.mirror ?: false)};var error by remember{mutableStateOf(false)}
 val fieldErrors=FormInput.equipment(values);val editorScroll=rememberLazyListState();val editorScope=rememberCoroutineScope()
 Dialog(onDismissRequest=onCancel,properties=DialogProperties(usePlatformDefaultWidth=false)){Surface(Modifier.fillMaxSize()){
  LazyColumn(Modifier.systemBarsPadding().imePadding().testTag("equipment-editor"),state=editorScroll,contentPadding=PaddingValues(20.dp),verticalArrangement=Arrangement.spacedBy(10.dp)){
   item{Text(if(original==null)AppText.get(R.string.ui_40)else AppText.get(R.string.ui_97),style=MaterialTheme.typography.headlineMedium)}
   fields.forEach{(key,label)->item{ValidatedTextField(values[key].orEmpty(),{values[key]=it},label={Text(label)},singleLine=true,modifier=Modifier.fillMaxWidth(),showErrors=error,validation={fieldErrors[key]})}}
   item{Row(horizontalArrangement=Arrangement.spacedBy(8.dp),verticalAlignment=androidx.compose.ui.Alignment.CenterVertically){Text(AppText.get(R.string.ui_98),Modifier.weight(1f));Switch(mirror,{mirror=it})}}
   if(error&&fieldErrors.isNotEmpty())item{Text(AppText.get(R.string.validation_summary),color=MaterialTheme.colorScheme.error)}
   item{Row(horizontalArrangement=Arrangement.spacedBy(8.dp)){Button(onClick={error=true;if(fieldErrors.isNotEmpty()){editorScope.launch{editorScroll.animateScrollToItem(1+fields.keys.indexOfFirst{it in fieldErrors})}}else try{fun d(k:String)=values[k].orEmpty().trim().replace(',','.').toDouble()
    onSave(Equipment(original?.id ?: UUID.randomUUID().toString(),values["name"].orEmpty().trim(),values["type"].orEmpty(),d("aperture"),d("focal"),d("factor"),d("obstruction"),d("eyepiece"),d("apparent"),values["stop"]?.takeIf{it.isNotBlank()}?.trim()?.replace(',','.')?.toDouble(),d("width"),d("height"),d("pixel"),values["bin"].orEmpty().trim().toInt(),values["mount"].orEmpty(),d("rotation"),mirror))
   }catch(_:Exception){error=true}}){Text(AppText.get(R.string.ui_100))};TextButton(onClick=onCancel){Text(AppText.get(R.string.ui_54))}}}
  }
 }}
}
@Composable private fun EquipmentFraming(r:Equipment,g:MarsGeometry,red:Boolean) {
 val context=LocalContext.current
 var camera by rememberSaveable{mutableStateOf(true)};var zoom by rememberSaveable{mutableFloatStateOf(1f)};var panX by rememberSaveable{mutableFloatStateOf(0f)};var panY by rememberSaveable{mutableFloatStateOf(0f)}
 val bitmap by produceState<Bitmap?>(null,r,g,red,camera,zoom,panX,panY){value=withContext(Dispatchers.Default){equipmentFrame(r,g,MarsTexture.load(context),red,camera,zoom,panX,panY)}}
 Row(horizontalArrangement=Arrangement.spacedBy(8.dp)){FilterChip(camera,{camera=true},label={Text(AppText.get(R.string.ui_101))});FilterChip(!camera,{camera=false},label={Text(AppText.get(R.string.ui_102))})}
 if(bitmap==null)LinearProgressIndicator(Modifier.fillMaxWidth())
 bitmap?.let{Image(it.asImageBitmap(),AppText.get(R.string.ui_103),Modifier.fillMaxWidth().aspectRatio(1f).pointerInput(Unit){detectTransformGestures{_,pan,z,_->zoom=(zoom*z).coerceIn(1f,16f);panX=(panX+pan.x/size.width).coerceIn(-2f,2f);panY=(panY+pan.y/size.height).coerceIn(-2f,2f)}})}
 Text(AppText.get(R.string.ui_104, number(zoom.toDouble(),1)),style=MaterialTheme.typography.bodySmall)
 Slider(zoom,{zoom=it},valueRange=1f..16f,modifier=Modifier.semantics{contentDescription=AppText.get(R.string.ui_105)})
 TextButton(onClick={zoom=1f;panX=0f;panY=0f}){Text(AppText.get(R.string.ui_106))}
 FileExport(AppText.get(R.string.ui_107),"MarsEvents-framing.png","image/png",bitmap!=null){val b=equipmentFrame(r,g,MarsTexture.load(context),red,camera,zoom,panX,panY);try{java.io.ByteArrayOutputStream().use{out->check(b.compress(Bitmap.CompressFormat.PNG,100,out));out.toByteArray()}}finally{b.recycle()}}
}
internal fun equipmentFrame(r:Equipment,g:MarsGeometry,map:MarsSurface,red:Boolean,camera:Boolean,zoom:Float,panX:Float,panY:Float):Bitmap {
 val b=Bitmap.createBitmap(900,900,Bitmap.Config.ARGB_8888);val c=android.graphics.Canvas(b);c.drawColor(Color.BLACK)
 val p=Paint(Paint.ANTI_ALIAS_FLAG).apply{color=if(red)Color.RED else Color.rgb(235,186,140);style=Paint.Style.STROKE;strokeWidth=2f}
 val width=(if(camera)r.cameraWidthDeg else r.eyepieceFieldDeg)*3600;val height=(if(camera)r.cameraHeightDeg else r.eyepieceFieldDeg)*3600
 val scale=720/max(width,height);val hw=(width*scale/2).toFloat();val hh=(height*scale/2).toFloat()
 c.save();c.clipRect(0,0,900,800);c.translate(panX*900,panY*800);c.scale(zoom,zoom,450f,400f)
 if(camera)c.drawRect(450-hw,400-hh,450+hw,400+hh,p)else c.drawCircle(450f,400f,hw,p)
 c.save();if(camera)c.clipRect(450-hw,400-hh,450+hw,400+hh)else{val path=Path().apply{addCircle(450f,400f,hw,Path.Direction.CW)};c.clipPath(path)}
 c.rotate(r.rotationDeg.toFloat(),450f,400f);c.scale(if(r.mirror)-1f else 1f,1f,450f,400f)
 val radius=(g.diameterArcsec/2*scale).toFloat();val disk=renderMarsBitmap(g,red,384,map);c.drawBitmap(disk,null,RectF(450-radius,400-radius,450+radius,400+radius),Paint(Paint.FILTER_BITMAP_FLAG));disk.recycle()
 moonOverlay(g)?.let{drawMoonPoints(c,it,g,450f,400f,radius,red)};c.restore();c.restore()
 p.style=Paint.Style.FILL;p.textSize=22f;c.drawText("MarsEvents · ${r.name.take(45)}",18f,826f,p);p.textSize=18f
 c.drawText(AppText.get(R.string.ui_109, if(camera)AppText.get(R.string.ui_101)else AppText.get(R.string.ui_102), number(width/60,2), number(height/60,2), number(zoom.toDouble(),1)),18f,852f,p)
 c.drawText(AppText.get(R.string.ui_110, g.instant),18f,880f,p);return b
}
