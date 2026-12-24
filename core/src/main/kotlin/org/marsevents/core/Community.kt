package org.marsevents.core
import java.time.*
import java.text.Normalizer
import kotlin.math.*

data class PublicObservingSite(val latitude:Double,val longitude:Double,val name:String,val country:String,val submissions:Int,val lastVisit:LocalDate?)
data class PublicSiteGroup(val latitude:Double,val longitude:Double,val names:List<String>,val country:String,val lastVisit:LocalDate?)
data class CommunitySnapshot(val sites:List<PublicObservingSite>,val total:Int,val visits:Map<String,Int>) {
    /** Match the reference's approximate 12 km/name grouping; counts are not counts of people. */
    fun grouped():List<PublicSiteGroup> {
        fun normalized(s:String)=Normalizer.normalize(s.substringBefore(','),Normalizer.Form.NFD).replace(Regex("\\p{M}+"),"").lowercase().trim()
        val groups=mutableListOf<PublicSiteGroup>()
        sites.forEach {s->
            val i=groups.indexOfFirst{g->val dx=Math.toRadians(s.longitude-g.longitude)*cos(Math.toRadians((s.latitude+g.latitude)/2));val dy=Math.toRadians(s.latitude-g.latitude)
                6371*hypot(dx,dy)<12&&(s.name.isEmpty()||g.names.isEmpty()||g.names.any{normalized(it)==normalized(s.name)})}
            if(i<0)groups+=PublicSiteGroup(s.latitude,s.longitude,listOf(s.name).filter{it.isNotBlank()},s.country,s.lastVisit)
            else {val g=groups[i];groups[i]=g.copy(names=(g.names+listOf(s.name).filter{it.isNotBlank()}).distinct(),country=g.country.ifEmpty{s.country},lastVisit=listOfNotNull(g.lastVisit,s.lastVisit).maxOrNull())}
        }
        return groups
    }
    fun csv()="latitude_deg,longitude_deg,place,country,submissions_not_people,last_visit\r\n"+sites.joinToString(""){"${it.latitude},${it.longitude},${Exports.csvCell(it.name)},${Exports.csvCell(it.country)},${it.submissions},${it.lastVisit ?: ""}\r\n"}
}
data class VisitCount(val date:LocalDate,val country:String,val count:Int)
data class CommunityVisits(val since:LocalDate?,val rows:List<VisitCount>) {
    fun daily()=rows.groupBy{it.date}.mapValues{(_,rows)->rows.sumOf{it.count.toLong()}}.toSortedMap()
    fun csv()="date,country,website_visits\r\n"+rows.joinToString(""){"${it.date},${Exports.csvCell(it.country)},${it.count}\r\n"}
}
object CommunityContract {
    fun sites(text:String):CommunitySnapshot {
        val o=PublicJson.parse(text).asJsonObject;val array=o.getAsJsonArray("sites");require(array.size()<=10000)
        val sites=array.map{value->val a=value.asJsonArray;require(a.size()>=6)
            PublicObservingSite(PublicJson.number(a[0],-90.0,90.0),PublicJson.number(a[1],-180.0,180.0),if(a[2].isJsonNull)"" else PublicJson.text(a[2],200),if(a[3].isJsonNull)"" else PublicJson.text(a[3],8),a[4].asString.toInt().also{require(it>=0)},a[5].takeUnless{it.isJsonNull||it.asString.isEmpty()}?.asString?.let(LocalDate::parse))
        }
        val total=o["total"].asString.toInt();require(total>=0)
        val visits=mutableMapOf<String,Int>();o.getAsJsonObject("visits")?.let{v->for(k in listOf("today","month","all","countries"))v[k]?.let{visits[k]=it.asString.toInt().also{n->require(n>=0)}}}
        return CommunitySnapshot(sites,total,visits)
    }
    fun visits(text:String):CommunityVisits {
        val o=PublicJson.parse(text).asJsonObject;val a=o.getAsJsonArray("days");require(a.size()<=100000)
        return CommunityVisits(o["since"]?.takeUnless{it.isJsonNull||it.asString.isBlank()}?.asString?.let(LocalDate::parse),a.map{v->val row=v.asJsonArray;require(row.size()==3);VisitCount(LocalDate.parse(row[0].asString),PublicJson.text(row[1],8),row[2].asString.toInt().also{require(it>=0)})})
    }
}
