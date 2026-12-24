package org.marsevents.core

import java.io.Reader
import java.text.Normalizer
import java.time.ZoneId
import java.util.Locale

data class City(val id:String,val name:String,val country:String,val latitude:Double,val longitude:Double,val elevation:Double,val zoneId:String,internal val terms:String)
class CityIndex(reader:Reader) {
    private val zones=ZoneId.getAvailableZoneIds()
    private val cities=reader.buffered().useLines{lines->lines.mapNotNull {line->
        val c=line.split('\t')
        if(c.size!=9||c[8] !in zones)null else runCatching {
            val lat=c[4].toDouble();val lon=c[5].toDouble();val h=c[7].toDouble()
            require(lat.isFinite()&&lat in -90.0..90.0&&lon.isFinite()&&lon in -180.0..180.0&&h.isFinite()&&h in -500.0..10000.0)
            City(c[0],c[1],c[6],lat,lon,h,c[8],normalize("${c[1]} ${c[2]} ${c[3]} ${c[6]}"))
        }.getOrNull()
    }.toList()}
    fun search(query:String,limit:Int=20):List<City> {
        require(limit in 1..100)
        val q=normalize(query.trim());if(q.length<2)return emptyList()
        val words=q.split(Regex("\\s+")).filter{it.isNotBlank()}
        val countries=cities.map{it.country.lowercase(Locale.ROOT)}.toSet()
        val country=words.lastOrNull()?.takeIf{it.length==2&&it in countries}
        val names=if(country!=null)words.dropLast(1) else words
        return cities.asSequence().filter {c->(country==null||c.country.lowercase(Locale.ROOT)==country)&&names.all{it in c.terms}}.sortedBy {c->val n=normalize(c.name);when{n==q->0;n.startsWith(q)->1;else->2}}.take(limit).toList()
    }
    companion object {
        private val accents=Regex("\\p{M}+")
        fun normalize(text:String)=Normalizer.normalize(text,Normalizer.Form.NFD).replace(accents,"").lowercase(Locale.ROOT)
    }
}
