package org.marsevents.core
import kotlin.math.*
data class HeightGuide(val heightKm:Int,val points:List<Vec3?>,val opacity:List<Float>,val thicknessKm:Double)
object HeightGuides {
    /** Reference campaign night-limb guides: orange 90 km, green band 140–160 km.
     * Only display radius is exaggerated. Brightness indicates night-limb geometry, not emission. */
    fun at(g:MarsGeometry,exaggeration:Double):List<HeightGuide> {
        require(exaggeration.isFinite()&&exaggeration in 1.0..8.0)
        return listOf(90 to 6.0,150 to 20.0).map{(height,width)->
            val radius=1+height/3396.19*exaggeration
            val normals=(0..360).map{val t=Math.toRadians(it.toDouble());Vec3(cos(t),sin(t),0.0)}
            val darkness=normals.map{-it.dot(g.sunInView)}
            HeightGuide(height,normals.mapIndexed{i,p->if(darkness[i]>1e-12)p*radius else null},darkness.map{if(it>1e-12)min(.9,.12+it*2.5).toFloat() else 0f},width)
        }
    }
}
