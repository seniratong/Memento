package cn.wuji.app

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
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
        }
    }
}

val Day = lightColorScheme(
    primary=Color(0xff1c5042), onPrimary=Color.White, primaryContainer=Color(0xffd5e8de),
    onPrimaryContainer=Color(0xff133d32), secondaryContainer=Color(0xffe0ebe4),
    onSecondaryContainer=Color(0xff204737), background=Color(0xfff8f7f3), surface=Color.White,
    onBackground=Color(0xff192823), onSurface=Color(0xff192823), onSurfaceVariant=Color(0xff606962),
    surfaceVariant=Color(0xffeeede6), outlineVariant=Color(0xffe2e2da), outline=Color(0xff737e78),
    surfaceContainer=Color(0xfff5f3ee), surfaceContainerHigh=Color(0xfffaf9f6)
)

val Night = darkColorScheme(
    primary=Color(0xffa4d6be), onPrimary=Color(0xff133d32), primaryContainer=Color(0xff295844),
    onPrimaryContainer=Color(0xffc8f3dd), secondaryContainer=Color(0xff30473d),
    onSecondaryContainer=Color(0xffc6ead6), background=Color(0xff121a18), surface=Color(0xff1e2825),
    onBackground=Color(0xfff4f3ec), onSurface=Color(0xfff4f3ec), onSurfaceVariant=Color(0xffbac4bd),
    surfaceVariant=Color(0xff29342f), outlineVariant=Color(0xff374742), outline=Color(0xffa4b1a9),
    surfaceContainer=Color(0xff24332d), surfaceContainerHigh=Color(0xff25372f)
)

class Museum(app: Application) : AndroidViewModel(app) {
    private val prefs = app.getSharedPreferences("view", 0)
    val store = Store(app)
    var theme by mutableIntStateOf(prefs.getInt("theme",0))
        private set
    var grid by mutableStateOf(prefs.getBoolean("grid",true))
        private set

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
        if (receipt.nextPlace != null) begin(place=receipt.nextPlace)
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
        } else tab = 0
    }
    Surface(Modifier.fillMaxSize(),color=MaterialTheme.colorScheme.background) {
        Box(Modifier.fillMaxSize().safeDrawingPadding(), contentAlignment=Alignment.TopCenter) {
            Box(Modifier.widthIn(max=760.dp).fillMaxSize()) {
                when {
                    !model.loaded -> if (!model.busy) Button({model.update{}},Modifier.align(Alignment.Center)) {Text("重新加载")}
                    edit -> key(sequence) {
                        val initial = remember { chosen ?: Item(name=draftName,place=draftPlace) }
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
                    chosen != null -> Detail(model,chosen,today,{selected=0L},{begin()})
                    search -> holder.SaveableStateProvider("search") {
                        Library(model,today,open,{begin()},search=true,exit={search=false; holder.removeState("search")})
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
                                            },{ begin(it) },{begin(shoot=true)},list.isNotEmpty())
                                        1 -> Library(model,today,open,{begin(place=location.orEmpty())},
                                            place=location,setPlace={location=it})
                                        2 -> Insights(list,today,open)
                                        3 -> Settings(model)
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
