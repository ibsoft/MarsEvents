package org.marsevents

import android.os.Bundle
import android.content.Intent
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.compose.BackHandler
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import androidx.activity.SystemBarStyle
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import org.marsevents.core.*
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.activity.viewModels
import androidx.compose.foundation.background
import androidx.compose.foundation.BorderStroke
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.draw.clip
import org.marsevents.core.Target
import java.time.*
import java.time.format.DateTimeFormatter
import java.util.Locale
import java.util.UUID

class MainActivity: ComponentActivity() {
    private val startupModel:SkyViewModel by viewModels()
    override fun attachBaseContext(newBase:android.content.Context){super.attachBaseContext(AppLanguage.wrap(newBase))}
    private var incoming by mutableStateOf<String?>(null)
    private var linkHandled=false
    override fun onNewIntent(intent:Intent){super.onNewIntent(intent);setIntent(intent);linkHandled=false;incoming=intent.dataString}
    override fun onSaveInstanceState(outState:Bundle){outState.putBoolean("linkHandled",linkHandled);super.onSaveInstanceState(outState)}
    override fun onCreate(savedInstanceState: Bundle?) {
        if(getSharedPreferences("launch_appearance",MODE_PRIVATE).getBoolean("red",false))setTheme(R.style.MarsStartingTheme_Red)
        val splash=installSplashScreen()
        super.onCreate(savedInstanceState)
        splash.setKeepOnScreenCondition{startupModel.state.value.loading}
        splash.setOnExitAnimationListener {provider->
            StartupInternetNotice.show(this)
            if(android.animation.ValueAnimator.areAnimatorsEnabled())provider.view.animate().alpha(0f).setDuration(220).withEndAction{provider.remove()}.start() else provider.remove()
        }
        enableEdgeToEdge(statusBarStyle=SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),navigationBarStyle=SystemBarStyle.dark(android.graphics.Color.TRANSPARENT))
        linkHandled=savedInstanceState?.getBoolean("linkHandled") ?: false
        incoming=if(linkHandled)null else intent.dataString
        setContent { MarsEventsApp(incoming=incoming,onLinkHandled={linkHandled=true;incoming=null}) }
    }
}

@Composable fun MarsEventsApp(vm: SkyViewModel = viewModel(),incoming:String?=null,onLinkHandled:()->Unit={}) {
    val compact=androidx.compose.ui.platform.LocalConfiguration.current.screenHeightDp<480
    val appContext=androidx.compose.ui.platform.LocalContext.current.applicationContext
    LaunchedEffect(Unit){kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO){runCatching{ReminderScheduler.reconcile(appContext)}}}
    val state by vm.state.collectAsStateWithLifecycle()
    val instant by vm.instant.collectAsStateWithLifecycle()
    val target by vm.target.collectAsStateWithLifecycle()
    val live by vm.live.collectAsStateWithLifecycle()
    val playing by vm.playing.collectAsStateWithLifecycle()
    val speed by vm.speed.collectAsStateWithLifecycle()
    val lifecycle=LocalLifecycleOwner.current.lifecycle
    DisposableEffect(lifecycle) {val observer=LifecycleEventObserver { _,event->if(event==Lifecycle.Event.ON_STOP)vm.background() };lifecycle.addObserver(observer);onDispose{lifecycle.removeObserver(observer)}}
    val result by vm.calculation.collectAsStateWithLifecycle()
    val prefs = state.preferences ?: Preferences()
    val colors = if(prefs.red) darkColorScheme(
        primary=Color(0xFFFF0000),onPrimary=Color.Black,primaryContainer=Color(0xFF330000),onPrimaryContainer=Color(0xFFFF0000),
        secondary=Color(0xFFFF0000),onSecondary=Color.Black,secondaryContainer=Color(0xFF330000),onSecondaryContainer=Color(0xFFFF0000),
        tertiary=Color(0xFFFF0000),onTertiary=Color.Black,tertiaryContainer=Color(0xFF330000),onTertiaryContainer=Color(0xFFFF0000),
        background=Color.Black,onBackground=Color(0xFFFF0000),surface=Color(0xFF100000),onSurface=Color(0xFFFF0000),
        surfaceVariant=Color(0xFF220000),onSurfaceVariant=Color(0xFFEE0000),surfaceTint=Color(0xFFFF0000),
        surfaceContainer=Color(0xFF160000),surfaceContainerLow=Color(0xFF100000),surfaceContainerLowest=Color.Black,
        surfaceContainerHigh=Color(0xFF220000),surfaceContainerHighest=Color(0xFF280000),surfaceBright=Color(0xFF220000),surfaceDim=Color.Black,
        inverseSurface=Color(0xFF550000),inverseOnSurface=Color.Black,inversePrimary=Color.Black,
        error=Color(0xFFFF0000),onError=Color.Black,errorContainer=Color(0xFF330000),onErrorContainer=Color(0xFFFF0000),
        outline=Color(0xFFBB0000),outlineVariant=Color(0xFF660000),scrim=Color.Black)
        else darkColorScheme(primary=Color(0xFFEFB18D),onPrimary=Color(0xFF30180D),primaryContainer=Color(0xFF412B22),onPrimaryContainer=Color(0xFFFFDCC5),
            secondary=Color(0xFFADC5D9),onSecondary=Color(0xFF132633),secondaryContainer=Color(0xFF253544),onSecondaryContainer=Color(0xFFDCEBF6),
            background=Color(0xFF080B11),surface=Color(0xFF10151D),surfaceVariant=Color(0xFF1E2834),onBackground=Color(0xFFF2F3F5),
            onSurface=Color(0xFFF2F3F5),onSurfaceVariant=Color(0xFFA5B1C0),surfaceContainer=Color(0xFF151C26),
            surfaceContainerLow=Color(0xFF111720),surfaceContainerHigh=Color(0xFF1B2430),surfaceContainerHighest=Color(0xFF242E3C),
            outline=Color(0xFF657183),outlineVariant=Color(0xFF303B49))
    MaterialTheme(colorScheme=colors,typography=MarsTypography,shapes=MarsShapes) {
        var showLaunch by rememberSaveable { mutableStateOf(true) }
        LaunchedEffect(state.loading) { if(!state.loading){kotlinx.coroutines.delay(6800);showLaunch=false} }
        if(showLaunch&&!state.loading){MarsLaunchView(prefs.red);return@MaterialTheme}

        var tab by rememberSaveable { mutableIntStateOf(0) }
        LaunchedEffect(tab){if(tab!=2)vm.pause()}
        var editing by remember { mutableStateOf<Site?>(null) }
        var editor by rememberSaveable { mutableStateOf(false) }
        var deleting by remember { mutableStateOf<Site?>(null) }
        BackHandler(enabled=tab!=0) { tab=0 }
        val tabs=listOf(R.string.tonight,R.string.events,R.string.solar_system,R.string.sites_short,R.string.more)
        val icons=listOf(R.drawable.nav_tonight,R.drawable.nav_events,R.drawable.nav_mars,R.drawable.nav_sites,R.drawable.nav_more)
        Scaffold(topBar={MarsBrandBar(prefs.red,compact){vm.red(!prefs.red)}},bottomBar={
            if(!compact) NavigationBar(modifier=Modifier.padding(horizontal=12.dp,vertical=6.dp).clip(RoundedCornerShape(26.dp)),containerColor=MaterialTheme.colorScheme.surfaceContainerLow,tonalElevation=0.dp) {
                tabs.forEachIndexed { index,label -> NavigationBarItem(
                    selected=tab==index,onClick={tab=index},
                    icon={Icon(painterResource(icons[index]),contentDescription=null,modifier=Modifier.size(24.dp))},
                    label={Text(stringResource(if(index==4)R.string.nav_more_short else label),style=MaterialTheme.typography.labelSmall,maxLines=1,softWrap=false,overflow=androidx.compose.ui.text.style.TextOverflow.Ellipsis)},
                    colors=NavigationBarItemDefaults.colors(indicatorColor=MaterialTheme.colorScheme.primaryContainer,
                        selectedIconColor=MaterialTheme.colorScheme.primary,selectedTextColor=MaterialTheme.colorScheme.primary)) }
            }
        }) { padding ->
            Row(Modifier.fillMaxSize().padding(padding)) {
              if(compact) NavigationRail(containerColor=MaterialTheme.colorScheme.surfaceContainerLow,windowInsets=WindowInsets(0,0,0,0),modifier=Modifier.width(64.dp).fillMaxHeight().verticalScroll(rememberScrollState())) {
                tabs.forEachIndexed { index,label -> NavigationRailItem(selected=tab==index,onClick={tab=index},icon={Icon(painterResource(icons[index]),stringResource(label),Modifier.size(24.dp))},modifier=Modifier.height(48.dp)) }
              }
              Column(Modifier.weight(1f).fillMaxHeight()) {
                if (state.loading) LinearProgressIndicator(Modifier.fillMaxWidth())
                if(state.error) Text(stringResource(R.string.storage_error),color=MaterialTheme.colorScheme.error,modifier=Modifier.padding(16.dp))
                when(tab) {
                    3 -> SitesScreen(prefs,onAdd={editing=null;editor=true},onEdit={editing=it;editor=true},onUse=vm::use,onDelete={deleting=it})
                    4 -> MoreScreen(prefs,vm::red,vm::utc,vm::thresholds,(result as? Calculation.Available)?.value,vm::importSites)
                    else -> {
                        val site=prefs.site
                        if(site==null) EmptySite(prefs.red) { tab=3;editing=null;editor=true }
                        else {
                            TimeControls(site,instant,prefs.utc,live,vm::toggleLive,vm::now,vm::time,compact)
                            when(val data=result) {
                                null -> MarsLaunchView(prefs.red)
                                is Calculation.Available -> when(tab) {
                                    0 -> TonightScreen(data.value,site,instant,prefs.utc,target,prefs.red,vm::time) { tab=2 }
                                    1 -> EventBrowser(data.value.night,site,prefs,instant,vm::time)
                                    2 -> MarsScreen(data.value,site,instant,prefs.utc,prefs.red,playing,speed,prefs.minAltitude,prefs.maxSun,vm::time,vm::togglePlayback,vm::pause,vm::speed,vm::playbackRange)
                                }
                                Calculation.OutOfCoverage -> Message(R.string.out_of_coverage)
                                else -> Message(R.string.calculation_error)
                            }
                        }
                    }
                }
              }
            }
        }
        if(incoming!=null) {
            val shared=remember(incoming){runCatching{ObservationLinks.parse(incoming)}.getOrNull()}
            val sharedName=stringResource(R.string.shared_site)
            AlertDialog(onDismissRequest=onLinkHandled,title={Text(stringResource(if(shared==null)R.string.invalid_link else R.string.open_observation))},text={
                Text(if(shared==null)stringResource(R.string.invalid_link_note) else shared.instant.toString()+"\n"+if(shared.site==null)stringResource(R.string.link_time_only) else stringResource(R.string.link_includes_location))
            },confirmButton={TextButton(onClick={
                if(shared!=null){shared.site?.let{vm.save(it.copy(id=UUID.randomUUID().toString(),name=sharedName))};vm.time(shared.instant);tab=2};onLinkHandled()
            }){Text(stringResource(if(shared==null)R.string.close else R.string.apply))}},dismissButton={if(shared!=null)TextButton(onClick=onLinkHandled){Text(stringResource(R.string.cancel))}})
        }
        if(editor) SiteEditor(editing,onClose={editor=false},onSave={vm.save(it);editor=false})
        deleting?.let { site -> AlertDialog(onDismissRequest={deleting=null},title={Text(stringResource(R.string.delete_site))},
            text={Text(site.name)},confirmButton={TextButton(onClick={vm.delete(site);deleting=null}){Text(stringResource(R.string.delete))}},
            dismissButton={TextButton(onClick={deleting=null}){Text(stringResource(R.string.cancel))}}) }
    }
}

@Composable private fun Message(id: Int) { Text(stringResource(id),modifier=Modifier.padding(20.dp)) }
@Composable private fun EmptySite(red:Boolean,onAdd: () -> Unit) { MarsWelcome(red,onAdd) }
internal fun displayTime(t: Instant,site: Site,utc:Boolean):String = DateTimeFormatter.ofPattern("dd MMM yyyy · HH:mm z",Locale.getDefault())
    .withZone(if(utc) ZoneOffset.UTC else site.zone).format(t)
internal fun number(v:Double,decimals:Int=1):String=String.format(Locale.getDefault(),"%.${decimals}f",v)
@Composable private fun TimeControls(site:Site,instant:Instant,utc:Boolean,live:Boolean,onLive:()->Unit,onNow:()->Unit,onTime:(Instant)->Unit,compact:Boolean=false) {
    var editing by rememberSaveable { mutableStateOf(false) }
    Column(Modifier.fillMaxWidth().padding(horizontal=20.dp,vertical=4.dp).clip(RoundedCornerShape(18.dp)).background(MaterialTheme.colorScheme.surfaceContainerLow).padding(horizontal=12.dp,vertical=8.dp),verticalArrangement=Arrangement.spacedBy(4.dp)) {
        Row(verticalAlignment=Alignment.CenterVertically) {
            Icon(painterResource(R.drawable.ic_location),null,Modifier.size(16.dp),tint=MaterialTheme.colorScheme.primary)
            Spacer(Modifier.width(6.dp));Text(if(compact)site.name+" · "+displayTime(instant,site,utc) else site.name,style=if(compact)MaterialTheme.typography.bodySmall else MaterialTheme.typography.labelLarge,color=MaterialTheme.colorScheme.secondary)
        }
        if(!compact)Text(displayTime(instant,site,utc),style=MaterialTheme.typography.bodyMedium)
        Row(Modifier.horizontalScroll(rememberScrollState())) {
            TextButton(onClick={onTime(instant.minusSeconds(3600))}) {Text(stringResource(R.string.minus_hour))}
            TextButton(onClick=onNow) {Text(stringResource(R.string.now))}
            FilterChip(live,onLive,label={Text(stringResource(R.string.live_clock))})
            TextButton(onClick={onTime(instant.plusSeconds(3600))}) {Text(stringResource(R.string.plus_hour))}
            TextButton(onClick={editing=true}) {Text(stringResource(R.string.set_time))}
        }
    }
    if(editing) TimeEditor(instant,site,onClose={editing=false},onTime={onTime(it);editing=false})
}
@Composable private fun TonightScreen(data:ScreenData,site:Site,instant:Instant,utc:Boolean,target:Target,red:Boolean,onTime:(Instant)->Unit,onTarget:()->Unit) {
    LazyColumn(contentPadding=PaddingValues(20.dp),verticalArrangement=Arrangement.spacedBy(16.dp)) {
        item { Text(stringResource(R.string.tonight),style=MaterialTheme.typography.headlineMedium) }
        data.positions.find {it.target==target}?.let { p -> item {
            Card(modifier=Modifier.fillMaxWidth(),onClick=onTarget,
                colors=CardDefaults.cardColors(containerColor=MaterialTheme.colorScheme.surfaceContainerLow),shape=RoundedCornerShape(28.dp),border=BorderStroke(1.dp,MaterialTheme.colorScheme.primary.copy(alpha=.22f))) {
                Column(Modifier.background(Brush.linearGradient(listOf(MaterialTheme.colorScheme.primary.copy(alpha=.08f),MaterialTheme.colorScheme.surfaceContainerLow))).padding(22.dp),verticalArrangement=Arrangement.spacedBy(14.dp)) {
                    Row(verticalAlignment=Alignment.CenterVertically) {
                        Text(targetName(p.target),style=MaterialTheme.typography.titleLarge,modifier=Modifier.weight(1f))
                        Icon(painterResource(R.drawable.ic_arrow),null,tint=MaterialTheme.colorScheme.primary)
                    }
                    Row(verticalAlignment=Alignment.CenterVertically) {
                        Column(Modifier.weight(1f),verticalArrangement=Arrangement.spacedBy(6.dp)) {
                            Text("${number(p.altitude)}°",style=MaterialTheme.typography.displaySmall.copy(fontWeight=FontWeight.Light))
                            Text(stringResource(R.string.altitude),style=MaterialTheme.typography.labelMedium,color=MaterialTheme.colorScheme.onSurfaceVariant)
                            Text(stringResource(R.string.azimuth)+" ${number(p.azimuth)}°",style=MaterialTheme.typography.bodyMedium,color=MaterialTheme.colorScheme.secondary)
                        }
                        (data.geometry as? Calculation.Available)?.value?.let {g ->
                            MarsDisk(g,red,1f,0f,false,{},Modifier.weight(1.25f).height(150.dp),showGrid=false)
                        }
                    }
                    HorizontalDivider(color=MaterialTheme.colorScheme.outlineVariant)
                    Row(verticalAlignment=Alignment.CenterVertically) {
                        Icon(painterResource(R.drawable.ic_eye),null,Modifier.size(18.dp),tint=MaterialTheme.colorScheme.primary)
                        Spacer(Modifier.width(8.dp));Text(stringResource(if(p.altitude>=site.horizon)R.string.above_horizon else R.string.below_horizon),style=MaterialTheme.typography.labelMedium)
                    }
                }
            }
        } }
        item { MarsNowCard() }
        item { ExploreEntry(red) }
        item { Row(verticalAlignment=Alignment.CenterVertically) {
            Icon(painterResource(R.drawable.ic_info),null,Modifier.size(16.dp),tint=MaterialTheme.colorScheme.primary)
            Spacer(Modifier.width(8.dp));Text(stringResource(R.string.experimental),style=MaterialTheme.typography.labelSmall,color=MaterialTheme.colorScheme.onSurfaceVariant)
        } }
        data.positions.find{it.target==Target.SUN}?.let { p -> item {
            Text(stringResource(R.string.sun_altitude,number(p.altitude)),style=MaterialTheme.typography.titleMedium)
        } }
        item { Text(stringResource(R.string.airless_note),style=MaterialTheme.typography.bodySmall) }
        item { SectionHeading(R.drawable.ic_clock,R.string.next_crossing) }
        val next=(data.night as? Calculation.Available)?.value?.crossings?.firstOrNull{it.instant>instant}
        item { if(next!=null) CrossingRow(next,site,utc,target) else Text(stringResource(R.string.no_crossing)) }
        item { SectionHeading(R.drawable.ic_chart,R.string.observing_windows) }
        if(data.windows.isEmpty()) item { Text(stringResource(R.string.no_window)) }
        items(data.windows) { window -> Text(displayTime(window.start,site,utc)+" — "+displayTime(window.end,site,utc)) }
        item { AltitudePlot(data.samples,instant) }
        item { Text(stringResource(R.string.window_note)) }
        item {Column(verticalArrangement=Arrangement.spacedBy(12.dp)) {WeatherView(site,instant,utc,red,onTime)}}
        item { Text(stringResource(R.string.source_short),style=MaterialTheme.typography.bodySmall) }
    }
}
@Composable private fun EventsScreen(result:Calculation<Night>,site:Site,utc:Boolean,target:Target) {
    val night=(result as? Calculation.Available)?.value
    LazyColumn(contentPadding=PaddingValues(20.dp),verticalArrangement=Arrangement.spacedBy(12.dp)) {
        item { Text(stringResource(R.string.events),style=MaterialTheme.typography.headlineMedium) }
        item { Text(stringResource(R.string.night_definition)) }
        item { Text(stringResource(R.string.crossing_note),style=MaterialTheme.typography.bodySmall) }
        if(night==null) item { Text(stringResource(R.string.out_of_coverage)) }
        else {
            item { Text(displayTime(night.start,site,utc)+" — "+displayTime(night.end,site,utc)) }
            if(night.crossings.isEmpty()) item { Text(stringResource(R.string.no_crossing)) }
            items(night.crossings) { CrossingRow(it,site,utc,target);HorizontalDivider(Modifier.padding(top=12.dp)) }
        }
    }
}
@Composable private fun CrossingRow(event:Crossing,site:Site,utc:Boolean,target:Target) {
    Column(verticalArrangement=Arrangement.spacedBy(4.dp)) {
        Text(crossingName(event.kind,target),style=MaterialTheme.typography.titleMedium)
        Text(displayTime(event.instant,site,utc),color=MaterialTheme.colorScheme.secondary)
    }
}
@Composable private fun SitesScreen(prefs:Preferences,onAdd:()->Unit,onEdit:(Site)->Unit,onUse:(Site)->Unit,onDelete:(Site)->Unit) {
    LazyColumn(contentPadding=PaddingValues(20.dp),verticalArrangement=Arrangement.spacedBy(16.dp)) {
        item { Text(stringResource(R.string.observatory),style=MaterialTheme.typography.headlineMedium) }
        item { Text(stringResource(R.string.manual_privacy)) }
        item { MoreAction(stringResource(R.string.add_site),R.drawable.ic_plus,onClick=onAdd,enabled=prefs.sites.size<100) }
        items(prefs.sites,key={it.id}) { site ->
            Card(Modifier.fillMaxWidth()) { Column(Modifier.padding(16.dp),verticalArrangement=Arrangement.spacedBy(8.dp)) {
                Text(site.name,style=MaterialTheme.typography.titleLarge)
                Text("${number(site.latitude,4)}°, ${number(site.longitude,4)}° · ${site.zoneId}")
                Row(Modifier.horizontalScroll(rememberScrollState())) {
                    TextButton(onClick={onUse(site)},enabled=prefs.site?.id!=site.id){Text(stringResource(if(prefs.site?.id==site.id)R.string.active else R.string.use_site))}
                    TextButton(onClick={onEdit(site)}){Text(stringResource(R.string.edit))}
                    TextButton(onClick={onDelete(site)}){Text(stringResource(R.string.delete))}
                }
            } }
        }
    }
}
@Composable private fun SiteEditor(site:Site?,onClose:()->Unit,onSave:(Site)->Unit) {
    var searching by rememberSaveable {mutableStateOf(false)}
    var name by rememberSaveable { mutableStateOf(site?.name ?: "") }
    var lat by rememberSaveable { mutableStateOf(site?.latitude?.toString() ?: "") }
    var lon by rememberSaveable { mutableStateOf(site?.longitude?.toString() ?: "") }
    var elevation by rememberSaveable { mutableStateOf(site?.elevation?.toString() ?: "0") }
    var zone by rememberSaveable { mutableStateOf(site?.zoneId ?: "UTC") }
    var horizon by rememberSaveable { mutableStateOf(site?.horizon?.toString() ?: "0") }
    var error by rememberSaveable { mutableStateOf(false) }
    AlertDialog(onDismissRequest=onClose,title={Text(stringResource(if(site==null)R.string.add_site else R.string.edit))},text={
        Column(Modifier.verticalScroll(rememberScrollState()),verticalArrangement=Arrangement.spacedBy(8.dp)) {
            OutlinedButton(onClick={searching=true}){Icon(painterResource(R.drawable.ic_location),null,Modifier.size(18.dp));Spacer(Modifier.width(8.dp));Text(stringResource(R.string.city_search))}
            ValidatedTextField(name,{name=it},label={Text(stringResource(R.string.site_name))},singleLine=true,showErrors=error,validation={FormInput.text(it.trim(),100,true)})
            DeviceLocation{latitude,longitude->lat=latitude.toString();lon=longitude.toString();error=false}
            NumberField(lat,{lat=it},R.string.latitude,error,-90.0,90.0);NumberField(lon,{lon=it},R.string.longitude,error,-180.0,180.0)
            NumberField(elevation,{elevation=it},R.string.elevation,error,-500.0,10000.0)
            ValidatedTextField(zone,{zone=it},label={Text(stringResource(R.string.timezone))},singleLine=true,showErrors=error,validation=FormInput::zone)
            Text(stringResource(R.string.zone_help),style=MaterialTheme.typography.bodySmall)
            NumberField(horizon,{horizon=it},R.string.horizon,error,0.0,60.0)
            
        }
    },confirmButton={TextButton(onClick={
        try { fun parse(s:String)=s.trim().replace(',','.').toDouble()
            onSave(Site(site?.id ?: UUID.randomUUID().toString(),name.trim(),parse(lat),parse(lon),parse(elevation),zone.trim(),parse(horizon)))
        }catch(_:Exception){error=true}
    }){Text(stringResource(R.string.save))}},dismissButton={TextButton(onClick=onClose){Text(stringResource(R.string.cancel))}})
    if(searching)CityPicker(onClose={searching=false}){city->name=city.name.take(100);lat=city.latitude.toString();lon=city.longitude.toString();elevation=city.elevation.toString();zone=city.zoneId;error=false;searching=false}
}
@Composable private fun NumberField(value:String,change:(String)->Unit,label:Int,showErrors:Boolean,min:Double,max:Double) {
    ValidatedTextField(value,change,label={Text(stringResource(label))},singleLine=true,keyboardOptions=KeyboardOptions(keyboardType=KeyboardType.Decimal),showErrors=showErrors,validation={FormInput.decimal(it,min,max)})
}
@Composable private fun MoreScreen(prefs:Preferences,onRed:(Boolean)->Unit,onUtc:(Boolean)->Unit,onThresholds:(Double,Double)->Unit,data:ScreenData?,onImport:(List<Site>)->Unit) {
    LazyColumn(contentPadding=PaddingValues(20.dp),verticalArrangement=Arrangement.spacedBy(16.dp)) {
        item { Row(verticalAlignment=Alignment.CenterVertically){Icon(painterResource(R.drawable.nav_more),null,Modifier.size(32.dp),tint=MaterialTheme.colorScheme.primary);Spacer(Modifier.width(12.dp));Text(stringResource(R.string.more),style=MaterialTheme.typography.headlineMedium)} }
        item { Card(colors=CardDefaults.cardColors(containerColor=MaterialTheme.colorScheme.surfaceContainerLow)){Column(Modifier.padding(18.dp),verticalArrangement=Arrangement.spacedBy(12.dp)){
            Toggle(stringResource(R.string.red_mode),prefs.red,onRed)
            Toggle(stringResource(R.string.utc_times),prefs.utc,onUtc)
            var altitude by remember(prefs.minAltitude) { mutableFloatStateOf(prefs.minAltitude.toFloat()) }
            var darkness by remember(prefs.maxSun) { mutableFloatStateOf(prefs.maxSun.toFloat()) }
            Text(stringResource(R.string.minimum_altitude,number(altitude.toDouble(),0)))
            Slider(altitude,{altitude=it},valueRange=0f..60f,steps=11,onValueChangeFinished={onThresholds(altitude.toDouble(),darkness.toDouble())})
            Text(stringResource(R.string.maximum_sun,number(darkness.toDouble(),0)))
            Slider(darkness,{darkness=it},valueRange=-18f..0f,steps=2,onValueChangeFinished={onThresholds(altitude.toDouble(),darkness.toDouble())})
        }}}
        item { LanguageControl() }
        item { ExploreEntry(prefs.red) }
        item { LandformsEntry(prefs.red) }
        item { LandformsEntry(prefs.red,true) }
        item { CommunityEntry(prefs.red) }
        item { EquipmentEntry((data?.geometry as? Calculation.Available)?.value,prefs.red) }
        item { JournalEntry(prefs.site,(data?.geometry as? Calculation.Available)?.value) }
        item { MarsEventAlertsEntry(prefs.site,prefs.utc) }
        item { RemindersEntry(prefs.site) }
        item { Column(verticalArrangement=Arrangement.spacedBy(12.dp)){Downloads(data,prefs,onImport)} }
        item { Text(stringResource(R.string.source_heading),style=MaterialTheme.typography.titleLarge) }
        item { Text(stringResource(R.string.source_detail)) }
        item { Column(verticalArrangement=Arrangement.spacedBy(12.dp)){SourceNotices()} }
        item { Text(stringResource(R.string.time_model)) }
        item { Text(stringResource(R.string.privacy_detail)) }
        item { ReleaseIdentity() }
        item { AboutEntry(prefs.red) }
    }
}
@Composable private fun Toggle(label:String,checked:Boolean,onChange:(Boolean)->Unit) {
    Row(Modifier.fillMaxWidth(),verticalAlignment=Alignment.CenterVertically) { Text(label,Modifier.weight(1f));Switch(checked,onChange) }
}
private fun targetName(t:Target)=AppText.get(when(t){
    Target.SUN->R.string.sun;Target.MOON->R.string.moon;Target.MARS->R.string.mars
})
internal fun crossingName(k:Crossing.Kind,t:Target):String = when(k) {
    Crossing.Kind.TARGET_RISE->AppText.get(R.string.target_rise,targetName(t));Crossing.Kind.TARGET_SET->AppText.get(R.string.target_set,targetName(t))
    else->AppText.get(when(k) {
        Crossing.Kind.SUNRISE->R.string.sunrise;Crossing.Kind.SUNSET->R.string.sunset;
        Crossing.Kind.CIVIL_DAWN->R.string.civil_dawn;Crossing.Kind.CIVIL_DUSK->R.string.civil_dusk;
        Crossing.Kind.NAUTICAL_DAWN->R.string.nautical_dawn;Crossing.Kind.NAUTICAL_DUSK->R.string.nautical_dusk;
        Crossing.Kind.ASTRO_DAWN->R.string.astro_dawn;else->R.string.astro_dusk
    })
}

@Composable internal fun SectionHeading(icon:Int,label:Int) {
    Row(verticalAlignment=Alignment.CenterVertically,modifier=Modifier.semantics{heading()}) {
        Box(Modifier.size(34.dp).clip(RoundedCornerShape(10.dp)).background(MaterialTheme.colorScheme.primary.copy(alpha=.10f)),contentAlignment=Alignment.Center){Icon(painterResource(icon),null,Modifier.size(18.dp),tint=MaterialTheme.colorScheme.primary)}
        Spacer(Modifier.width(10.dp));Text(stringResource(label),style=MaterialTheme.typography.titleMedium)
    }
}

@Composable private fun ReleaseIdentity(){
    val context=androidx.compose.ui.platform.LocalContext.current
    val version=remember { context.packageManager.getPackageInfo(context.packageName,0).versionName.orEmpty() }
    val debug=(context.applicationInfo.flags and android.content.pm.ApplicationInfo.FLAG_DEBUGGABLE)!=0
    Text(if(debug)stringResource(R.string.development_build)else "MarsEvents $version · "+stringResource(R.string.private_release),style=MaterialTheme.typography.bodySmall)
}
