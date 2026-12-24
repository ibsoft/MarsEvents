package org.marsevents

import android.app.Application
import android.content.Context
import androidx.datastore.preferences.core.*
import androidx.datastore.preferences.preferencesDataStore
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.*
import org.marsevents.core.*
import org.marsevents.core.Target
import org.json.JSONArray
import org.json.JSONObject
import java.time.*

private val Context.settings by preferencesDataStore("observing_profiles_v1")
data class Preferences(val sites: List<Site> = emptyList(), val activeId: String? = null, val red: Boolean = false, val utc: Boolean = false, val minAltitude: Double = 25.0, val maxSun: Double = -6.0) {
    val site get() = sites.find { it.id == activeId } ?: sites.firstOrNull()
}
class ProfileStore(private val context: Context) {
    private val key = stringPreferencesKey("profiles")
    private val red = booleanPreferencesKey("red")
    private val utc = booleanPreferencesKey("utc")
    private val minAlt = doublePreferencesKey("min_alt")
    private val maxSun = doublePreferencesKey("max_sun")
    private fun decode(p: androidx.datastore.preferences.core.Preferences): Preferences {
        val data = p[key]?.let(::JSONObject) ?: JSONObject().put("version", 1).put("sites", JSONArray())
        require(data.getInt("version") == 1)
        val a = data.getJSONArray("sites")
        require(a.length() <= 100)
        val sites = (0 until a.length()).map { i -> a.getJSONObject(i).let {
            Site(it.getString("id"), it.getString("name"), it.getDouble("latitude"), it.getDouble("longitude"),
                it.getDouble("elevation"), it.getString("zone"), it.getDouble("horizon"))
        } }
        require(sites.map { it.id }.distinct().size == sites.size)
        return Preferences(sites, data.optString("active").takeIf { it.isNotBlank() }, p[red] ?: false, p[utc] ?: false, p[minAlt] ?: 25.0, p[maxSun] ?: -6.0)
    }
    val data = context.settings.data.map(::decode)
    suspend fun sites(change: (Preferences) -> Preferences) {
        context.settings.edit { p ->
            val next = change(decode(p))
            require(next.sites.size <= 100)
            val a = JSONArray()
            next.sites.forEach { s -> a.put(JSONObject().put("id",s.id).put("name",s.name).put("latitude",s.latitude)
                .put("longitude",s.longitude).put("elevation",s.elevation).put("zone",s.zoneId).put("horizon",s.horizon)) }
            p[key] = JSONObject().put("version",1).put("active",next.activeId ?: "").put("sites",a).toString()
        }
    }
    suspend fun thresholds(alt:Double,sun:Double) { require(alt in 0.0..90.0 && sun in -18.0..0.0); context.settings.edit {it[minAlt]=alt;it[maxSun]=sun} }
    suspend fun red(value: Boolean) { context.settings.edit { it[red] = value };context.getSharedPreferences("launch_appearance",Context.MODE_PRIVATE).edit().putBoolean("red",value).apply() }
    suspend fun utc(value: Boolean) { context.settings.edit { it[utc] = value } }
}

data class ScreenData(val positions: List<Position>, val night: Calculation<Night>, val geometry: Calculation<MarsGeometry>, val samples: List<SkySample>, val windows: List<ObservingWindow>)
data class UiState(val preferences: Preferences? = null, val loading: Boolean = true, val error: Boolean = false)
class SkyViewModel(app: Application, private val saved: SavedStateHandle): AndroidViewModel(app) {
    private val store = ProfileStore(app)
    private val engine: Ephemeris = AstronomyEngine()
    private val _state = MutableStateFlow(UiState())
    val state = _state.asStateFlow()
    private val _instant = MutableStateFlow(saved.get<String>("instant")?.let { runCatching { Instant.parse(it) }.getOrNull() } ?: Clock.systemUTC().instant())
    val instant = _instant.asStateFlow()
    private val _target = MutableStateFlow(Target.MARS)
    val target = _target.asStateFlow()
    private val _calculation = MutableStateFlow<Calculation<ScreenData>?>(null)
    val calculation = _calculation.asStateFlow()
    private val science = MarsScience(engine)
    private val _live = MutableStateFlow(false)
    val live = _live.asStateFlow()
    private val _playing = MutableStateFlow(false)
    val playing = _playing.asStateFlow()
    private val _speed = MutableStateFlow(saved.get<Long>("speed") ?: 60L)
    val speed = _speed.asStateFlow()
    private var playbackBounds:Pair<Instant,Instant>?=null
    fun playbackRange(start:Instant,end:Instant) {require(end>start&&Duration.between(start,end)<=Duration.ofDays(32));playbackBounds=start to end}
    private var cachedNight: Triple<Site, LocalDate, Pair<Calculation<Night>,List<SkySample>>>? = null
    init {
        viewModelScope.launch {live.collectLatest {enabled->if(enabled)while(isActive){setTime(Clock.systemUTC().instant());delay(1000)}}}
        viewModelScope.launch { playing.collectLatest { play -> if(play) { var before=System.nanoTime();while(isActive) {delay(500);val now=System.nanoTime();val elapsed=now-before;before=now;val next=instant.value.plusNanos(elapsed*speed.value);val bounds=playbackBounds;val bounded=if(bounds!=null&&(next>=bounds.second||next<bounds.first))bounds.first else next;if(AstronomyEngine().supported(bounded))setTime(bounded) else pause()} } } }

        viewModelScope.launch {
            store.data.catch { _state.value = UiState(loading=false, error=true) }
                .collect { _state.value = UiState(it, loading=false) }
        }
        viewModelScope.launch {
            combine(state, instant, target) { state, instant, target -> Triple(state.preferences, instant, target) }
                .distinctUntilChanged().collectLatest { (preferences, time, target) ->
                    val site=preferences?.site
                    if (site != null) {
                        if(cachedNight?.first!=site) _calculation.value=null
                        _calculation.value = try { withContext(Dispatchers.Default) {
                            val positions = Target.entries.map { t -> ensureActive(); engine.position(t,time,site) }
                            if (positions.any { it is Calculation.OutOfCoverage }) Calculation.OutOfCoverage
                            else {
                                val p = positions.mapNotNull { (it as? Calculation.Available)?.value }
                                val local = time.atZone(site.zone)
                                val date = local.toLocalDate().let { if (local.hour < 12) it.minusDays(1) else it }
                                val cache=cachedNight
                                val (night,samples)=if(cache?.first==site && cache.second==date) cache.third else {
                                    val n=engine.night(date,target,site)
                                    val samples=(n as? Calculation.Available)?.value?.let { science.samples(it.start,it.end,site) } ?: emptyList()
                                    (n to samples).also { cachedNight=Triple(site,date,it) }
                                }
                                Calculation.Available(ScreenData(p,night,science.geometry(time),samples,
                                    science.windows(samples,maxOf(preferences.minAltitude,site.horizon),preferences.maxSun)))
                            }
                        } } catch (e: CancellationException) { throw e } catch (_: Exception) { Calculation.Unavailable }
                    }
                }
        }
    }
    fun select(target: Target) { _target.value = target }
    private fun setTime(value:Instant){_instant.value=value;saved["instant"]=value.toString()}
    fun time(value: Instant) {pause();_live.value=false;setTime(value)}
    fun toggleLive(){pause();_live.value=!_live.value}
    fun background(){pause();_live.value=false}
    fun togglePlayback() {_live.value=false;_playing.value=!_playing.value}
    fun pause() {_playing.value=false}
    fun speed(value:Long) {require(value in listOf(1L,60L,600L,3600L,21600L));_speed.value=value;saved["speed"]=value}
    fun thresholds(alt:Double,sun:Double)=write {store.thresholds(alt,sun)}
    fun now() {pause();time(Clock.systemUTC().instant())}
    private fun write(block: suspend () -> Unit) { viewModelScope.launch { try { block() } catch (e: CancellationException) { throw e } catch (_: Exception) { _state.update { it.copy(error=true) } } } }
    fun importSites(incoming:List<Site>) = write {store.sites {it.copy(sites=SiteBackup.merge(it.sites,incoming))}}
    fun save(site: Site) = write { store.sites { p -> p.copy(sites=p.sites.filterNot { it.id==site.id }+site, activeId=site.id) } }
    fun use(site: Site) = write { store.sites { it.copy(activeId=site.id) } }
    fun delete(site: Site) = write { store.sites { val remaining=it.sites.filterNot { s->s.id==site.id }; it.copy(sites=remaining, activeId=if(it.activeId==site.id) remaining.firstOrNull()?.id else it.activeId) } }
    fun red(value: Boolean) = write { store.red(value) }
    fun utc(value: Boolean) = write { store.utc(value) }
}
