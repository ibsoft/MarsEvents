package org.marsevents
import android.content.Context
import android.graphics.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.*
import org.marsevents.core.*
import java.io.ByteArrayOutputStream

internal fun studyRoiCsv(rows:List<Landform>):String="id,name,latitude_planetocentric_deg,longitude_east_deg,control_network,source\r\n"+rows.filter{it.roi!=null}.joinToString("\r\n",postfix="\r\n"){r->val q=checkNotNull(r.roi);listOf(Exports.csvCell(r.chapter.id),Exports.csvCell(q.name),q.latitude.toString(),q.longitudeEast.toString(),Exports.csvCell(q.network),Exports.csvCell(q.source)).joinToString(",")}
internal fun studyRoiBitmap(context:Context,rows:List<Landform>,selected:String,red:Boolean):Bitmap {
 val texture=MarsTexture.load(context);val src=Bitmap.createBitmap(texture.pixels,texture.width,texture.height,Bitmap.Config.ARGB_8888)
 val b=Bitmap.createBitmap(1400,980,Bitmap.Config.ARGB_8888);val c=Canvas(b);c.drawColor(if(red)Color.BLACK else Color.rgb(12,18,26));val p=Paint(Paint.ANTI_ALIAS_FLAG)
 if(red)p.colorFilter=ColorMatrixColorFilter(floatArrayOf(1f,0f,0f,0f,0f,0f,0f,0f,0f,0f,0f,0f,0f,0f,0f,0f,0f,0f,1f,0f))
 c.drawBitmap(src,null,RectF(0f,0f,1400f,700f),p);src.recycle();p.colorFilter=null
 fun x(lon:Double)=(((lon+180)%360)/360*1400).toFloat()
 fun y(lat:Double)=((90-lat)/180*700).toFloat()
 p.color=if(red)Color.RED else Color.WHITE;p.alpha=70;p.strokeWidth=1f
 for(lon in -180..180 step 30)c.drawLine(((lon+180)/360f)*1400,0f,((lon+180)/360f)*1400,700f,p)
 for(lat in -60..60 step 30)c.drawLine(0f,y(lat.toDouble()),1400f,y(lat.toDouble()),p)
 p.alpha=255
 rows.filter{it.roi!=null}.forEachIndexed{i,r->val q=checkNotNull(r.roi);p.color=if(red)Color.RED else if(r.chapter.id==selected)Color.YELLOW else Color.rgb(255,176,112)
  c.drawCircle(x(q.longitudeEast),y(q.latitude),if(r.chapter.id==selected)12f else 8f,p)
  p.textSize=26f;c.drawText("${i+1}",x(q.longitudeEast)+12,y(q.latitude)-10,p)
  p.textSize=23f;c.drawText("${i+1} · ${q.name}",20f+(i%2)*700f,800f+(i/2)*38,p)
 }
 p.color=if(red)Color.RED else Color.WHITE;p.textSize=26f;c.drawText(AppText.inContext(context,R.string.landforms_map),20f,739f,p)
 p.textSize=20f;c.drawText("Solar System Scope / INOVE · CC BY 4.0 · USGS/IAU · 0–360° E",20f,962f,p)
 return b
}
@Composable internal fun StudyRoiMap(rows:List<Landform>,initial:String,red:Boolean){
 val context=LocalContext.current;val links=LocalUriHandler.current;var selected by rememberSaveable{mutableStateOf(initial)}
 val bitmap by produceState<Bitmap?>(null,selected,red){value=withContext(Dispatchers.Default){studyRoiBitmap(context,rows,selected,red)}}
 LazyColumn(Modifier.fillMaxSize().testTag("study-roi-map"),contentPadding=PaddingValues(20.dp),verticalArrangement=Arrangement.spacedBy(14.dp)){
  item{Text(stringResource(R.string.landforms_map_note),style=MaterialTheme.typography.bodyMedium)}
  item{bitmap?.let{ZoomImage(it,stringResource(R.string.landforms_map),red)} ?: LinearProgressIndicator(Modifier.fillMaxWidth())}
  item{FileExport(stringResource(R.string.landforms_map_png),"MarsEvents-scientific-ROIs.png","image/png",bitmap!=null){val b=studyRoiBitmap(context,rows,selected,red);try{ByteArrayOutputStream().use{out->check(b.compress(Bitmap.CompressFormat.PNG,100,out));out.toByteArray()}}finally{b.recycle()}}}
  item{FileExport(stringResource(R.string.landforms_roi_csv),"MarsEvents-scientific-ROIs.csv","text/csv"){studyRoiCsv(rows).toByteArray()}}
  items(rows.filter{it.roi!=null},key={it.chapter.id}){r->val q=checkNotNull(r.roi)
   Card(modifier=Modifier.fillMaxWidth(),onClick={selected=r.chapter.id}){Column(Modifier.padding(16.dp),verticalArrangement=Arrangement.spacedBy(8.dp)){
    Text(r.chapter.title,style=MaterialTheme.typography.titleMedium,color=if(selected==r.chapter.id)MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface)
    Text(stringResource(R.string.landforms_coordinates,number(q.latitude,2),number(q.longitudeEast,2),q.network))
    Text(r.chapter.summary)
    TextButton(onClick={links.openUri(q.source)}){Text("USGS / IAU ↗")}
   }}
  }
 }
}
