package org.marsevents

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.graphics.BitmapFactory
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Color
import android.graphics.pdf.PdfDocument
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import java.io.File
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.*
import org.marsevents.core.*
import java.io.ByteArrayOutputStream
import java.time.Instant
import kotlin.math.*

internal data class MarsSurface(val width:Int,val height:Int,val pixels:IntArray,val magnetic:Boolean=false)
internal object MarsTexture {
    @Volatile private var cached:MarsSurface?=null
    @Synchronized fun load(context:Context):MarsSurface {
        cached?.let{return it}
        val b=context.assets.open("mars-map.jpg").use{checkNotNull(BitmapFactory.decodeStream(it))}
        val pixels=IntArray(b.width*b.height);b.getPixels(pixels,0,b.width,0,0,b.width,b.height)
        return MarsSurface(b.width,b.height,pixels).also {cached=it;b.recycle()}
    }
}
internal fun renderMarsBitmap(g:MarsGeometry,red:Boolean,n:Int,map:MarsSurface?=null):Bitmap {
    require(n in 64..2048)
    val pixels=IntArray(n*n)
    for(j in 0 until n)for(i in 0 until n) {
        val x=(i+.5-n/2.0)/(n/2.0);val y=-(j+.5-n/2.0)/(n/2.0);val q=x*x+y*y
        if(q<=1) {
            val z=sqrt(1-q);val light=max(0.0,x*g.sunInView.x+y*g.sunInView.y+z*g.sunInView.z)
            var intensity=if(map?.magnetic==true).35+.65*sqrt(light) else .035+.965*sqrt(light)
            var cr=205;var cg=118;var cb=78
            val normal=Vec3(x,y,z)
            val longitude=atan2(normal.dot(g.eastInView),normal.dot(g.primeInView))
            val latitude=asin(normal.dot(g.poleInView).coerceIn(-1.0,1.0))
            if(map!=null) {
                val u=((longitude/(2*PI)+.5)*map.width).toInt().floorMod(map.width)
                val v=((.5-latitude/PI)*map.height).toInt().coerceIn(0,map.height-1)
                val rgb=map.pixels[v*map.width+u];cr=Color.red(rgb);cg=Color.green(rgb);cb=Color.blue(rgb)
            }
            val region=if(map?.magnetic!=true&&latitude<Math.toRadians(5.0))ReferenceRegion.classification(Math.toDegrees(latitude),wrapDegrees(-Math.toDegrees(longitude))) else 0
            when(region) {
                2->if(light==0.0){cr=70;cg=40;cb=115;intensity=1.0}else{cr=(cr*.55+60).toInt().coerceAtMost(255);cg=(cg*.45+20).toInt();cb=(cb*.5+120).toInt().coerceAtMost(255)}
                1->{cr=(cr*.8+28).toInt().coerceAtMost(255);cg=(cg*.75+10).toInt();cb=(cb*.8+55).toInt().coerceAtMost(255)}
            }
            val alpha=(255*((1-sqrt(q))*n/2+.5).coerceIn(0.0,1.0)).toInt()
            pixels[j*n+i]=Color.argb(alpha,((if(red&&(map?.magnetic==true||region>0))maxOf(cr,cg,cb) else cr)*intensity).toInt(),if(red)0 else(cg*intensity).toInt(),if(red)0 else(cb*intensity).toInt())
        }
    }
    return Bitmap.createBitmap(pixels,n,n,Bitmap.Config.ARGB_8888)
}
private fun Int.floorMod(n:Int)=((this%n)+n)%n
internal fun imageExport(g:MarsGeometry,map:MarsSurface):ByteArray {
    val b=Bitmap.createBitmap(1200,1400,Bitmap.Config.ARGB_8888);val c=Canvas(b);c.drawColor(Color.rgb(11,14,20))
    val p=Paint(Paint.ANTI_ALIAS_FLAG).apply {color=Color.rgb(239,177,141);textSize=48f}
    c.drawText("MarsEvents",60f,90f,p)
    val globe=renderMarsBitmap(g,false,1000,map);c.drawBitmap(globe,100f,150f,null);globe.recycle()
    p.color=Color.WHITE;p.textSize=26f;c.drawText(g.instant.toString(),60f,1200f,p)
    p.textSize=22f;c.drawText("Geocentric, north up. Astronomy Engine 2.1.19 / IAU",60f,1250f,p)
    c.drawText("Illustrative map: Solar System Scope / INOVE, CC BY 4.0.",60f,1290f,p)
    return ByteArrayOutputStream().use {b.compress(Bitmap.CompressFormat.PNG,100,it);b.recycle();it.toByteArray()}
}
internal fun reportExport(data:ScreenData,map:MarsSurface):ByteArray {
    val doc=PdfDocument();val page=doc.startPage(PdfDocument.PageInfo.Builder(595,842,1).create());val c=page.canvas
    val p=Paint(Paint.ANTI_ALIAS_FLAG).apply {color=Color.BLACK;textSize=26f}
    c.drawText("MarsEvents observation geometry",36f,54f,p);p.textSize=11f
    val g=(data.geometry as? Calculation.Available)?.value
    if(g!=null) {
        c.drawText(g.instant.toString(),36f,82f,p)
        val b=renderMarsBitmap(g,false,300,map);c.drawBitmap(b,148f,110f,null);b.recycle()
        c.drawText("Diameter: ${number(g.diameterArcsec,2)} arcsec",36f,445f,p)
        c.drawText("Illumination: ${number(g.illuminatedFraction*100,1)}%",36f,465f,p)
        c.drawText("Central meridian: ${number(g.centralMeridianWest,1)} deg west",36f,485f,p)
    }
    var y=525f
    data.positions.forEach {pos->c.drawText("${pos.target}: altitude ${number(pos.altitude,2)} deg; azimuth ${number(pos.azimuth,2)} deg",36f,y,p);y+=20}
    p.textSize=10f
    listOf("Airless topocentric positions. Geocentric disk, north up.","Experimental. Not a photograph or a forecast of clouds or aurorae.","Source: Astronomy Engine 2.1.19 (MIT); IAU rotation; IERS time table.","Source/model limitations: github.com/cosinekitty/astronomy", "Map: Solar System Scope / INOVE, CC BY 4.0 (illustrative).", "https://www.solarsystemscope.com/textures/", "Site name and exact location omitted.").forEach {c.drawText(it,36f,y+28,p);y+=17}
    doc.finishPage(page)
    return ByteArrayOutputStream().use {doc.writeTo(it);doc.close();it.toByteArray()}
}

@Composable internal fun Downloads(data:ScreenData?,prefs:Preferences,onImport:(List<Site>)->Unit) {
    val context=LocalContext.current;val scope=rememberCoroutineScope()
    var pendingPath by rememberSaveable { mutableStateOf<String?>(null) }
    var busy by remember { mutableStateOf(false) }
    var status by remember { mutableIntStateOf(0) }
    var imported by remember { mutableStateOf<List<Site>?>(null) }
    var backupConfirm by remember { mutableStateOf(false) }
    val saver=rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) {result ->
        val path=pendingPath;pendingPath=null
        val file=path?.let{File(context.cacheDir,it)}
        val uri=if(result.resultCode==Activity.RESULT_OK)result.data?.data else null
        if(uri!=null&&file!=null) scope.launch {busy=true;status=try {withContext(Dispatchers.IO) {file.inputStream().use{input->checkNotNull(context.contentResolver.openOutputStream(uri,"wt")).use{input.copyTo(it)}}};R.string.export_saved}catch(e:CancellationException){throw e}catch(_:Exception){R.string.export_error}finally{file.delete()};busy=false}
        else file?.delete()
    }
    fun export(name:String,produce:()->ByteArray) {
        scope.launch {busy=true;status=0;try {
            pendingPath=withContext(Dispatchers.IO){File.createTempFile("marsevents-export-",".tmp",context.cacheDir).also{it.writeBytes(produce())}.name}
            val mime=when(name.substringAfterLast('.')) {"png"->"image/png";"pdf"->"application/pdf";"csv"->"text/csv";"ics"->"text/calendar";else->"application/json"}
            saver.launch(Intent(Intent.ACTION_CREATE_DOCUMENT).addCategory(Intent.CATEGORY_OPENABLE).setType(mime).putExtra(Intent.EXTRA_TITLE,name))
        }catch(e:CancellationException){throw e}catch(_:Exception){status=R.string.export_error};busy=false}
    }
    val importer=rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) {uri->if(uri!=null)scope.launch{
        busy=true;status=try {imported=withContext(Dispatchers.IO){checkNotNull(context.contentResolver.openInputStream(uri)).use {input->
            val bytes=ByteArrayOutputStream();val buffer=ByteArray(8192);var count=0
            while(true){val n=input.read(buffer);if(n<0)break;count+=n;require(count<=SiteBackup.maxBytes);bytes.write(buffer,0,n)}
            SiteBackup.decode(bytes.toString("UTF-8"))}};0
        }catch(e:CancellationException){throw e}catch(_:Exception){R.string.import_error};busy=false
    }}
    SectionHeading(R.drawable.ic_download,R.string.downloads)
    Text(stringResource(R.string.downloads_note),style=MaterialTheme.typography.bodySmall)
    if(busy)LinearProgressIndicator(Modifier.fillMaxWidth())
    val g=(data?.geometry as? Calculation.Available)?.value
    val events=(data?.night as? Calculation.Available)?.value?.crossings
    val stamp=g?.instant?.toString()?.replace(':','-') ?: "sites"
    fun name(ext:String)="MarsEvents-$stamp.$ext"
    Column(verticalArrangement=Arrangement.spacedBy(12.dp)) {
        ExportButton(R.string.save_image,!busy&&g!=null){export(name("png")){imageExport(checkNotNull(g),MarsTexture.load(context))}}
        ExportButton(R.string.save_geometry,!busy&&g!=null){export("MarsEvents-geometry-$stamp.csv"){Exports.geometryCsv(checkNotNull(g)).toByteArray()}}
        ExportButton(R.string.save_altitudes,!busy&&data!=null){export("MarsEvents-altitudes-$stamp.csv"){Exports.altitudeCsv(checkNotNull(data).samples).toByteArray()}}
        ExportButton(R.string.save_report,!busy&&data!=null){export(name("pdf")){reportExport(checkNotNull(data),MarsTexture.load(context))}}
        ExportButton(R.string.save_csv,!busy&&events!=null){export(name("csv")){Exports.eventsCsv(checkNotNull(events)).toByteArray()}}
        ExportButton(R.string.save_ics,!busy&&events!=null){export(name("ics")){Exports.calendar(checkNotNull(events),prefs.site?.id ?: "none",Instant.now()).toByteArray()}}
        ExportButton(R.string.save_positions,!busy&&data!=null){export("MarsEvents-positions-$stamp.csv"){Exports.positionsCsv(checkNotNull(data).positions).toByteArray()}}
        ExportButton(R.string.save_backup,!busy){backupConfirm=true}
        MoreAction(stringResource(R.string.import_backup),R.drawable.ic_plus,onClick={importer.launch(arrayOf("application/json","application/octet-stream"))},enabled=!busy)
    }
    if(status!=0)Text(stringResource(status),color=MaterialTheme.colorScheme.primary)
    if(backupConfirm)AlertDialog(onDismissRequest={backupConfirm=false},title={Text(stringResource(R.string.save_backup))},
        text={Text(stringResource(R.string.backup_private))},confirmButton={TextButton(onClick={backupConfirm=false;export("MarsEvents-sites.json"){SiteBackup.encode(prefs.sites).toByteArray()}}){Text(stringResource(R.string.save))}},dismissButton={TextButton(onClick={backupConfirm=false}){Text(stringResource(R.string.cancel))}})
    imported?.let{sites->AlertDialog(onDismissRequest={imported=null},title={Text(stringResource(R.string.import_backup))},
        text={Text(stringResource(R.string.import_preview,sites.size))},confirmButton={TextButton(onClick={onImport(sites);imported=null}){Text(stringResource(R.string.apply))}},dismissButton={TextButton(onClick={imported=null}){Text(stringResource(R.string.cancel))}})}
}
@Composable private fun ExportButton(label:Int,enabled:Boolean,onClick:()->Unit) {
    MoreAction(stringResource(label),R.drawable.ic_download,onClick=onClick,enabled=enabled)
}


internal object MagneticTexture {
    private var cached:MarsSurface?=null
    @Synchronized fun load():MarsSurface=cached ?: run {
        val field=MagneticMap.bundled()
        val pixels=IntArray(360*180){index->
            val row=index/360;val col=index%360
            val value=field.sample(89.5-row,wrapDegrees(179.5-col))
            if(value==null)Color.rgb(24,24,24) else {
                val amount=(abs(value)/30).coerceIn(0.0,1.0)
                if(value>=0)Color.rgb((65+190*amount).toInt(),(65*(1-amount)).toInt(),(65*(1-amount)).toInt())
                else Color.rgb((65*(1-amount)).toInt(),(65+75*amount).toInt(),(65+190*amount).toInt())
            }
        }
        MarsSurface(360,180,pixels,true).also{cached=it}
    }
}
