package cn.wuji.app

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.*
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.core.tween
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.foundation.Image
import androidx.compose.material3.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.*
import java.time.LocalDate

import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.Crossfade
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.*
import android.app.Application
import androidx.lifecycle.AndroidViewModel

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val model = ViewModelProvider(this)[Museum::class.java]
        setContent {
            val dark = when (model.theme) { 1 -> false; 2 -> true; else -> isSystemInDarkTheme() }
            DisposableEffect(dark) {
                val bars = if (dark) SystemBarStyle.dark(0) else SystemBarStyle.light(0,0)
                enableEdgeToEdge(bars, bars)
                window.isNavigationBarContrastEnforced = false
                onDispose { }
            }
            MaterialTheme(colorScheme = if (dark) Night else Day) { App(model) }
            var showIntro by remember { mutableStateOf(savedInstanceState == null && android.animation.ValueAnimator.areAnimatorsEnabled()) }
            LaunchedEffect(Unit) {
                if (showIntro) {
                    delay(900)
                    showIntro = false
                }
            }
            AnimatedVisibility(visible = showIntro, enter = fadeIn(tween(180)),
                exit = fadeOut(tween(260))) {
                IntroScreen()
            }
        }
    }
}

@Composable
private fun IntroScreen() {
    var entered by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { entered = true }
    val progress by animateFloatAsState(if (entered) 1f else 0f,
        tween(650, easing = FastOutSlowInEasing), label = "相纸浮现")
    Box(Modifier.fillMaxSize().background(Espresso).pointerInput(Unit) {
        awaitPointerEventScope {
            while (true) awaitPointerEvent().changes.forEach { it.consume() }
        }
    },
        contentAlignment = Alignment.Center) {
        Column(horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.graphicsLayer {
                alpha = progress
                translationY = (1f - progress) * 20.dp.toPx()
                val size = .94f + progress * .06f
                scaleX = size
                scaleY = size
            }) {
            Image(painterResource(R.drawable.ic_memento), contentDescription = null,
                modifier = Modifier.size(112.dp))
            Spacer(Modifier.height(22.dp))
            androidx.compose.runtime.CompositionLocalProvider(LocalContentColor provides Print) { Brand() }
        }
    }
}

val Day = lightColorScheme(
    primary=Color(0xffa44012), onPrimary=Color.White, primaryContainer=Color(0xffffdec1),
    onPrimaryContainer=Color(0xff471a09), secondaryContainer=Color(0xfff1d8ba),
    onSecondaryContainer=Color(0xff452515), background=Color(0xfff7ecdc), surface=Color(0xfffff7e9),
    onBackground=Color(0xff27160e), onSurface=Color(0xff28180f), onSurfaceVariant=Color(0xff684d3d),
    surfaceVariant=Color(0xffeedfc9), outlineVariant=Color(0xffcdb69e), outline=Color(0xff937863),
    surfaceContainer=Color(0xfff5e7d4), surfaceContainerHigh=Color(0xfffcf0dd),
    surfaceContainerHighest=Color(0xfff2e4d3), surfaceTint=Color(0xffa44012),secondary=Color(0xff86431d)
)

val Night = darkColorScheme(
    primary=Color(0xffffae70), onPrimary=Color(0xff451904), primaryContainer=Color(0xff773514),
    onPrimaryContainer=Color(0xffffe6cf), secondaryContainer=Color(0xff553523),
    onSecondaryContainer=Print, background=Color(0xff211713), surface=Color(0xff30211b),
    onBackground=Print, onSurface=Print, onSurfaceVariant=Color(0xffd9bfa6),
    surfaceVariant=Color(0xff44332a), outlineVariant=Color(0xff715746), outline=Color(0xffbe9f82),
    surfaceContainer=Color(0xff38261c), surfaceContainerHigh=Color(0xff402e24),
    surfaceContainerHighest=Color(0xff4b392f),surfaceTint=Amber,secondary=Color(0xffffbd85)
)

class Museum(app: Application) : AndroidViewModel(app) {
    private val prefs = app.getSharedPreferences("view", 0)
    val store = Store(app)
    var theme by mutableIntStateOf(prefs.getInt("theme",0))
        private set
    var grid by mutableStateOf(prefs.getBoolean("grid",true))
        private set

    var coverId by mutableLongStateOf(prefs.getLong("cover",0L))
        private set

    fun setCover(id:Long) {
        coverId=id
        prefs.edit().putLong("cover",id).apply()
        notifyUser(if(id==0L) "已恢复最新收录封面" else "已设为相册封面")
    }

    fun changeView() {
        grid = !grid
        prefs.edit().putBoolean("grid",grid).apply()
    }

    var items by mutableStateOf<List<Item>>(emptyList())
        private set
    var loaded by mutableStateOf(false)
        private set
    var busy by mutableStateOf(false)
        private set
    var revision by mutableIntStateOf(0)
        private set
    data class Receipt(val id:Long, val nextPlace:String?)
    var saved by mutableStateOf<Receipt?>(null)
        private set
    init { update { } }

    fun submit(item:Item, more:Boolean) {
        if (saved != null) return
        update({ id ->
            val again = more && item.id == 0L
            saved = Receipt(id, if (again) item.place else null)
            notifyUser(when {
                again -> "已收录「${item.name.take(16)}」，可继续添加"
                item.id == 0L -> "已收录"
                else -> "修改已保存"
            })
        }) { save(item) }
    }

    fun acknowledgeSave() { saved = null }

    fun discardPhoto(path:String) {
        if (busy || saved != null) return
        viewModelScope.launch(Dispatchers.IO) {
            try { store.discardUnused(path) }
            catch (_: android.database.sqlite.SQLiteException) { /* Keep the file if usage is unknown. */ }
        }
    }

    fun applyTheme(value:Int) {
        theme = value
        prefs.edit().putInt("theme",value).apply()
    }

    fun notifyUser(message:String) = Toast.makeText(getApplication<Application>(), message, Toast.LENGTH_SHORT).show()

    fun <T> update(done:(T)->Unit = {}, action:Store.()->T) {
        if (busy) return
        busy = true
        viewModelScope.launch {
            try {
                val (result,list) = withContext(Dispatchers.IO) { store.action() to store.items() }
                items = list
                revision++
                loaded = true
                done(result)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                notifyUser("操作未完成，请检查文件或可用空间")
            } finally { busy = false }
        }
    }
    override fun onCleared() = store.close()
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun App(model:Museum) {
    var tab by rememberSaveable { mutableIntStateOf(0) }
    var stats by rememberSaveable { mutableStateOf(false) }
    var selected by rememberSaveable { mutableLongStateOf(0L) }
    var edit by rememberSaveable { mutableStateOf(false) }
    var search by rememberSaveable { mutableStateOf(false) }
    var draftPlace by rememberSaveable { mutableStateOf("") }
    var draftName by rememberSaveable { mutableStateOf("") }
    var camera by rememberSaveable { mutableStateOf(false) }
    var sequence by rememberSaveable { mutableIntStateOf(0) }
    var location by rememberSaveable { mutableStateOf<String?>(null) }
    fun begin(name:String="", place:String="", shoot:Boolean=false) {
        draftPlace = place
        draftName = name
        camera = shoot
        sequence++
        edit = true
    }
    fun showPlace(place:String?) {
        location = place
        tab = 1
    }
    // Deliver the result to the current Activity even if it rotated during a save.
    LaunchedEffect(model.saved) {
        val receipt = model.saved ?: return@LaunchedEffect
        if (receipt.nextPlace != null) {
            selected = 0L
            begin(place=receipt.nextPlace)
        }
        else {
            edit = false
            selected = receipt.id
        }
        model.acknowledgeSave()
    }
    var today by remember { mutableLongStateOf(LocalDate.now().toEpochDay()) }
    LaunchedEffect(Unit) {
        while (isActive) {
            today = LocalDate.now().toEpochDay()
            delay(30000)
        }
    }
    val holder = rememberSaveableStateHolder()
    val list = model.items
    val active = remember(list) { list.filterNot { it.archived } }
    val samples = remember(today) { samples(today) }
    val chosen = (if (selected < 0) samples else list).find { it.id == selected }
    val open:(Item)->Unit = { selected = it.id }
    BackHandler(!edit && (chosen != null || search || tab != 0)) {
        if (chosen != null) selected = 0L else if (search) {
            search = false
            holder.removeState("search")
        } else if (stats) stats=false else tab = 0
    }
    val rootPage = !edit && chosen==null && !search && !stats
    val album = rootPage && tab==0
    val view = androidx.compose.ui.platform.LocalView.current
    val dark = darkMode
    val keyboard = WindowInsets.isImeVisible
    SideEffect {
        val window=(view.context as? MainActivity)?.window ?: return@SideEffect
        val controller=androidx.core.view.WindowCompat.getInsetsController(window,view)
        controller.isAppearanceLightStatusBars= !dark && !album
        controller.isAppearanceLightNavigationBars= !dark && (!rootPage || keyboard)
    }
    Surface(Modifier.fillMaxSize(),color=palette.background) {
        if(album) Column(Modifier.fillMaxSize()) {
            Spacer(Modifier.fillMaxWidth().windowInsetsTopHeight(WindowInsets.statusBars).background(Espresso))
        }
        if(rootPage && !keyboard) Column(Modifier.fillMaxSize(),verticalArrangement=Arrangement.Bottom) {
            Spacer(Modifier.fillMaxWidth().windowInsetsBottomHeight(WindowInsets.navigationBars).background(Espresso))
        }
        Box(Modifier.fillMaxSize().safeDrawingPadding(), contentAlignment=Alignment.TopCenter) {
            Box(Modifier.widthIn(max=760.dp).fillMaxSize().fiber(.25f)) {
                when {
                    !model.loaded -> Column(Modifier.align(Alignment.Center).padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Text(if (model.busy) "正在打开相册…" else "暂时无法打开相册",
                            fontFamily = AlbumSerif, fontSize = 20.sp)
                        if (!model.busy) OutlinedButton({ model.update {} }) { Text("重新加载") }
                    }
                    edit -> key(sequence) {
                        val initial = remember { chosen?.takeIf { it.id>0 } ?: Item(name=draftName,place=draftPlace) }
                        val saving = model.busy || model.saved != null
                        Editor(initial, list, {edit=false}, camera, saving, model::discardPhoto, model::submit)
                        if (saving) {
                            Box(Modifier.fillMaxSize().pointerInput(Unit) {
                                awaitPointerEventScope {
                                    while (true) awaitPointerEvent().changes.forEach { it.consume() }
                                }
                            })
                        }
                    }
                    chosen != null -> Detail(model,chosen,today,{selected=0L},{begin(name=chosen.name)})
                    search -> holder.SaveableStateProvider("search") {
                        Library(model,today,open,{begin()},search=true,exit={search=false; holder.removeState("search")})
                    }
                    stats -> holder.SaveableStateProvider("stats") {
                        Column {
                            TextButton({stats=false}, Modifier.padding(start = 8.dp)) {
                                Icon(Icons.AutoMirrored.Outlined.ArrowBack, null, Modifier.size(20.dp))
                                Spacer(Modifier.width(8.dp))
                                Text("返回我的",fontFamily=AlbumSerif,fontSize=17.sp)
                            }
                            Insights(list,today,open)
                        }
                    }
                    else -> Column {
                        Box(Modifier.weight(1f)) {
                            Crossfade(tab, label="gallery") { page ->
                                holder.SaveableStateProvider(page) {
                                    when (page) {
                                        0 -> Gallery(active,samples,today,open,{search=true},
                                            { place ->
                                                holder.removeState(1)
                                                showPlace(place)
                                            },{ name,place -> begin(name,place) },{begin(shoot=true)},list.isNotEmpty(),model.coverId)
                                        1 -> Library(model,today,open,{begin(place=location.orEmpty())},
                                            place=location,setPlace={location=it})
                                        2 -> Journal(model,today,open)
                                        3 -> Settings(model,{stats=true},{holder.removeState(1);showPlace(null)})
                                    }
                                }
                            }
                        }
                        if (!WindowInsets.isImeVisible) Dock(tab,{tab=it},{
                            begin(place=if(tab==1) location.orEmpty() else "")
                        })
                    }
                }
                if(model.busy) {
                    LinearProgressIndicator(Modifier.fillMaxWidth())
                }
            }
        }
    }
}
