package org.marsevents.core
import java.io.DataInputStream
import java.time.Instant
import kotlin.math.*

/** Published JPL DE421 / IAU 2015 season table from Planetary Events, reused with permission.
 * Bounded interpolation only. Never extrapolates or substitutes zeros beyond its coverage. */
object ReferenceEphemeris {
    private val fields=listOf("D","k","i","q","P","De","Ds","CM","SSL","mag","Ls","LT","dist","r","ra","dec")
    private data class Table(val first:Long,val step:Long,val rows:List<DoubleArray>) {
        val last get()=first+step*(rows.size-1)
    }
    private val table:Table by lazy {
        DataInputStream(checkNotNull(javaClass.getResourceAsStream("/ephemerides/reference-mars-season.bin")).buffered()).use{s->
            require(s.readInt()==0x4d455031);val first=s.readLong();val step=s.readLong();val n=s.readInt();require(step==7200000L&&n in 2..10000)
            Table(first,step,List(n){DoubleArray(fields.size){s.readDouble().also{require(it.isFinite())}}}).also{require(s.read()==-1)}
        }
    }
    val first get()=Instant.ofEpochMilli(table.first)
    val last get()=Instant.ofEpochMilli(table.last)
    fun geometry(instant:Instant):MarsGeometry? {
        val t=instant.toEpochMilli();val data=table;if(t<data.first||t>data.last)return null
        val x=(t-data.first).toDouble()/data.step;val i=floor(x).toInt().coerceIn(0,data.rows.size-2);val f=x-i
        fun value(key:String,angular:Boolean=false):Double {val k=fields.indexOf(key);val a=data.rows[i][k];var b=data.rows[i+1][k]
            if(angular){if(b-a>180)b-=360;if(a-b>180)b+=360};val result=a+(b-a)*f;return if(angular)wrapDegrees(result) else result}
        val cmIndex=fields.indexOf("CM");val cm0=data.rows[i][cmIndex];val cm1=data.rows[i+1][cmIndex];val expected=350.892*data.step/86400000.0
        var delta=((cm1-cm0)-expected)%360;if(delta>180)delta-=360;if(delta< -180)delta+=360
        val cm=wrapDegrees(cm0+(expected+delta)*f)
        // Interpolate subsolar-relative longitude rather than the rapidly rotating absolute angle.
        val sslIndex=fields.indexOf("SSL");val a=wrapDegrees(data.rows[i][sslIndex]-cm0);var b=wrapDegrees(data.rows[i+1][sslIndex]-cm1)
        if(b-a>180)b-=360;if(a-b>180)b+=360
        val ssl=wrapDegrees(cm+a+(b-a)*f)
        fun rad(d:Double)=Math.toRadians(d)
        fun body(lat:Double,west:Double):Vec3 {val p=rad(lat);val l=rad(-west);return Vec3(cos(p)*cos(l),cos(p)*sin(l),sin(p))}
        val de=value("De");val ds=value("Ds");val p=rad(value("P",true));val lon=rad(-cm)
        val towards=body(de,cm);val right=Vec3(-sin(lon),cos(lon),0.0);val north=Vec3(-sin(rad(de))*cos(lon),-sin(rad(de))*sin(lon),cos(rad(de)))
        fun project(v:Vec3):Vec3 {val r=v.dot(right);val n=v.dot(north);return Vec3(r*cos(p)-n*sin(p),r*sin(p)+n*cos(p),v.dot(towards))}
        return MarsGeometry(instant,value("D"),value("k"),value("i"),cm,de,value("P",true),value("dist"),project(body(ds,ssl)),project(Vec3(1.0,0.0,0.0)),project(Vec3(0.0,1.0,0.0)),project(Vec3(0.0,0.0,1.0)),value("Ls",true),ds,value("mag"),value("r"),
            "JPL DE421 / IAU 2015 · Planetary Events 2-hour season table",value("q"),value("LT"),value("ra",true)/15,value("dec"))
    }
}
