package org.marsevents

import android.graphics.*
import org.marsevents.core.*
import kotlin.math.*

internal data class MoonOverlayData(val positions:List<MoonPosition>,val tracks:Map<MarsMoon,List<Pair<Double,Double>>>)
internal fun moonOverlay(g:MarsGeometry):MoonOverlayData? {
    val science=MoonScience.bundled()
    return science.positions(g.instant)?.let{MoonOverlayData(it,science.tracks(g.instant))}
}
internal fun drawMoonPoints(canvas:Canvas,data:MoonOverlayData,g:MarsGeometry,cx:Float,cy:Float,radius:Float,red:Boolean) {
    val scale=radius/(g.diameterArcsec/2)
    val paint=Paint(Paint.ANTI_ALIAS_FLAG).apply{textSize=10f; textAlign=Paint.Align.LEFT}
    data.positions.filterNot{it.behindDisk}.forEach {p->
        val x=cx+(p.westArcsec*scale).toFloat();val y=cy-(p.northArcsec*scale).toFloat()
        paint.color=if(red){if(p.inShadow)Color.rgb(110,0,0)else Color.RED}else if(p.inShadow)Color.GRAY else Color.rgb(232,222,193)
        canvas.drawCircle(x,y,2.4f,paint);canvas.drawText(if(p.moon==MarsMoon.PHOBOS)"P" else "D",x+5,y-4,paint)
    }
}
internal fun drawMoonInset(canvas:Canvas,data:MoonOverlayData,g:MarsGeometry,rect:RectF,red:Boolean) {
    val p=Paint(Paint.ANTI_ALIAS_FLAG);val ink=if(red)Color.RED else Color.rgb(222,224,237)
    p.color=if(red)Color.argb(225,4,0,0)else Color.argb(225,4,5,9);canvas.drawRoundRect(rect,8f,8f,p)
    p.color=ink;p.alpha=130;p.style=Paint.Style.STROKE;canvas.drawRoundRect(rect,8f,8f,p);p.alpha=255;p.style=Paint.Style.FILL
    val cx=rect.centerX();val cy=rect.centerY()+4;val range=max(g.diameterArcsec, data.tracks.values.flatten().maxOfOrNull{hypot(it.first,it.second)} ?: 1.0)*1.12
    val scale=min(rect.width()*.44,rect.height()*.32)/range
    fun x(w:Double)=cx+(w*scale).toFloat()
    fun y(n:Double)=cy-(n*scale).toFloat()
    p.color=if(red)Color.rgb(150,0,0)else Color.rgb(184,94,58);canvas.drawCircle(cx,cy,(g.diameterArcsec/2*scale).toFloat(),p)
    data.tracks.forEach{(moon,points)->
        p.color=if(red)Color.RED else if(moon==MarsMoon.PHOBOS)Color.rgb(249,194,111)else Color.rgb(112,201,216);p.alpha=110;p.style=Paint.Style.STROKE;p.strokeWidth=.8f
        val path=Path();points.forEachIndexed{i,v->if(i==0)path.moveTo(x(v.first),y(v.second))else path.lineTo(x(v.first),y(v.second))};canvas.drawPath(path,p)
    }
    p.alpha=255;p.style=Paint.Style.FILL;p.textSize=9f
    data.positions.forEach{m->p.color=if(red){if(m.inShadow)Color.rgb(110,0,0)else Color.RED}else if(m.inShadow)Color.GRAY else ink
        p.style=if(m.behindDisk)Paint.Style.STROKE else Paint.Style.FILL;canvas.drawCircle(x(m.westArcsec),y(m.northArcsec),2.3f,p);p.style=Paint.Style.FILL
        canvas.drawText(if(m.moon==MarsMoon.PHOBOS)"P"else"D",x(m.westArcsec)+4,y(m.northArcsec)-3,p)
    }
    p.color=ink;p.textSize=9f;canvas.drawText("JPL · N ↑  W →",rect.left+6,rect.top+13,p)
    p.textSize=8f;canvas.drawText(AppText.get(R.string.ui_724),rect.left+6,rect.bottom-6,p)
}
internal fun drawMeridianLabels(canvas:Canvas,g:MarsGeometry,cx:Float,cy:Float,radius:Float,red:Boolean) {
    val pen=Paint(Paint.ANTI_ALIAS_FLAG).apply{color=if(red)Color.RED else Color.rgb(255,215,150);textSize=10f;textAlign=Paint.Align.CENTER}
    for(lon in 0 until 360 step 30){val v=g.surface(0.0,lon.toDouble());if(v.z>.15){val x=cx+v.x.toFloat()*radius;val y=cy-v.y.toFloat()*radius
        pen.color=Color.argb(190,0,0,0);canvas.drawRoundRect(x-16,y-9,x+16,y+5,3f,3f,pen);pen.color=if(red)Color.RED else Color.rgb(255,215,150);canvas.drawText("${lon}°",x,y+2,pen)}}
    val path=Path();(-90..90 step 2).forEachIndexed{i,lat->val v=g.surface(lat.toDouble(),g.centralMeridianWest);val x=cx+v.x.toFloat()*radius;val y=cy-v.y.toFloat()*radius;if(i==0)path.moveTo(x,y)else path.lineTo(x,y)}
    pen.style=Paint.Style.STROKE;pen.strokeWidth=1.2f;canvas.drawPath(path,pen)
}
