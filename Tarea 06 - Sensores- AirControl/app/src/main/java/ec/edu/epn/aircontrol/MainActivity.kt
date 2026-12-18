package ec.edu.epn.aircontrol

import android.content.Intent
import android.media.AudioManager
import android.os.VibrationEffect
import android.os.Vibrator
import androidx.compose.ui.res.painterResource
import android.os.Bundle
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import java.time.LocalTime
import java.time.format.DateTimeFormatter

private val navy = Color(0xFF203047)
private val steel = Color(0xFF365A7D)
private val ink = Color(0xFF252A30)
private val green = Color(0xFF28705A)
private val clock = DateTimeFormatter.ofPattern("HH:mm:ss")
private enum class Screen(val title: String, val bar: Color = navy, val icon: Int? = null) {
    HOME("AirControl"),
    COOK("Cocina", Color(0xFFA65332), R.drawable.utensils),
    MEDIA("Multimedia", steel, R.drawable.music),
    LIGHT("Sensores", Color(0xFF28665E), R.drawable.pulse),
    SETTINGS("Ajustes")
}
private val recipe = listOf(
    "Ingredientes · 8 panqueques" to "125 g de harina de trigo, 2 cucharaditas de polvo de hornear, 1 cucharada de azúcar y una pizca de sal. Añade 1 huevo, 200 ml de leche, 2 cucharadas de mantequilla derretida y 1 cucharadita de vainilla.",
    "Mezcla los secos" to "Tamiza la harina y el polvo de hornear en un recipiente grande. Incorpora el azúcar y la sal. Haz un hueco en el centro para añadir los líquidos.",
    "Prepara los líquidos" to "Bate el huevo en otro recipiente hasta unir la clara y la yema. Agrega la leche y la vainilla. Incorpora la mantequilla derretida cuando esté tibia.",
    "Forma la masa" to "Vierte los líquidos en el hueco. Mezcla con una espátula hasta que desaparezca la harina seca. Deja los grumos pequeños y reposa la masa 5 minutos.",
    "Cocina la primera cara" to "Calienta una sartén antiadherente a fuego medio y engrásala ligeramente. Vierte un cuarto de taza de masa por panqueque. Espera unos 2 minutos, hasta que se abran burbujas y los bordes se vean secos.",
    "Voltea y sirve" to "Da la vuelta con una espátula y cocina de 1 a 2 minutos más, hasta que el centro esté cocido. Repite con el resto de la masa y sirve con fruta o miel."
)

class MainActivity : ComponentActivity() {
    private val prefs by lazy { getSharedPreferences("simple", MODE_PRIVATE) }
    private lateinit var input: LightInput
    private var page by mutableStateOf(Screen.HOME)
    private var previous = Screen.HOME
    private var step by mutableIntStateOf(0)
    private var history by mutableStateOf(emptyList<Pair<String,String>>())
    private var enabled by mutableStateOf(false)
    private var resumed by mutableStateOf(false)
    private var dark by mutableStateOf(false)
    private var player by mutableStateOf("")
    private var message by mutableStateOf("")
    private var haptics by mutableStateOf(true)
    private val motor by lazy { getSystemService(Vibrator::class.java) }
    private fun volume(up: Boolean) {
        val audio = getSystemService(AudioManager::class.java) ?: return
        message = runCatching {
            if (audio.isVolumeFixed) return@runCatching "Este dispositivo tiene volumen fijo."
            val direction = if (up) AudioManager.ADJUST_RAISE else AudioManager.ADJUST_LOWER
            audio.adjustStreamVolume(AudioManager.STREAM_MUSIC, direction, AudioManager.FLAG_SHOW_UI)
            "Volumen multimedia · " + audio.getStreamVolume(AudioManager.STREAM_MUSIC) + "/" +
                audio.getStreamMaxVolume(AudioManager.STREAM_MUSIC)
        }.getOrDefault("No se pudo modificar el volumen.")
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        input = LightInput(this, ::gesture)
        input.sensitivity(prefs.getInt("level",1))
        dark = prefs.getBoolean("dark", false)
        haptics = prefs.getBoolean("haptic", true)
        setContent {
            val colors = if (dark) darkColorScheme(primary = Color(0xFFB4CFEB), surface = navy,
                background = Color(0xFF15212F), onBackground = Color.White, onSurface = Color.White)
            else lightColorScheme(primary = page.bar, onPrimary = Color.White, background = Color(0xFFF2F4F7),
                surface = Color.White, onBackground = ink, onSurface = ink)
            MaterialTheme(colorScheme = colors) { Layout() }
        }
    }
    override fun onResume() {
        super.onResume()
        resumed = true
        if (enabled) input.start()
    }
    override fun onPause() {
        resumed = false
        input.stop()
        super.onPause()
    }
    private fun navigate(next: Screen) {
        input.resetGesture()
        if (next == Screen.SETTINGS) previous = page
        page = next
        message = ""
    }
    private fun back() = navigate(if (page == Screen.SETTINGS) previous else Screen.HOME)
    private fun move(delta: Int) { step = (step + delta).coerceIn(recipe.indices) }
    private fun media(action: String) {
        message = MediaActions.execute(this,action,player)
    }
    private fun gesture(g: Gesture) {
        if (!resumed || !enabled) return
        if (page == Screen.COOK && g !in listOf(Gesture.SINGLE, Gesture.DOUBLE, Gesture.SHAKE)) return
        input.suppressFeedback(g == Gesture.SHAKE || g == Gesture.RIGHT || g == Gesture.LEFT)
        if (haptics) runCatching {
            motor?.takeIf { it.hasVibrator() }?.vibrate(VibrationEffect.createOneShot(32L, VibrationEffect.DEFAULT_AMPLITUDE))
        }
        history = (listOf(LocalTime.now().format(clock) to g.label) + history).take(2)
        when (page) {
            Screen.COOK -> when (g) {
                Gesture.SINGLE -> move(1)
                Gesture.DOUBLE -> move(-1)
                Gesture.SHAKE -> step = 0
                else -> Unit
            }
            Screen.MEDIA -> when (g) {
                Gesture.SINGLE -> media("next")
                Gesture.DOUBLE -> media("previous")
                Gesture.HOLD -> media("toggle")
                Gesture.SHAKE -> media("restart")
                Gesture.RIGHT -> volume(true)
                Gesture.LEFT -> volume(false)
            }
            else -> Unit
        }
    }

    @Composable private fun Layout() {
        BackHandler(enabled = page != Screen.HOME) { back() }
        var menu by remember { mutableStateOf(false) }
        Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
            Column(Modifier.navigationBarsPadding()) {
                Row(Modifier.fillMaxWidth().background(page.bar).statusBarsPadding().heightIn(min = 56.dp)
                    .padding(horizontal = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                    if (page != Screen.HOME) IconButton(onClick = { back() }, modifier = Modifier.semantics { contentDescription = "Volver" }) {
                        Text("←", color = Color.White, fontSize = 25.sp)
                    }
                    Text(page.title, Modifier.weight(1f).padding(start = 8.dp), color = Color.White,
                        fontSize = 21.sp, fontWeight = FontWeight.SemiBold)
                    if (page != Screen.SETTINGS) Box {
                        IconButton(onClick = { menu = true }, modifier = Modifier.semantics { contentDescription = "Más opciones" }) {
                            Canvas(Modifier.size(24.dp)) {
                                for (i in 1..3) drawCircle(Color.White, 2.dp.toPx(), Offset(size.width/2, size.height*i/4))
                            }
                        }
                        DropdownMenu(expanded = menu, onDismissRequest = { menu = false }) {
                            DropdownMenuItem(text = { Text("Ajustes") }, onClick = { menu = false; navigate(Screen.SETTINGS) })
                        }
                    }
                }
                Status()
                key(page) {
                    Column(Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState()).padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        when (page) {
                            Screen.HOME -> listOf(Screen.COOK,Screen.MEDIA,Screen.LIGHT).forEach { dest ->
                                Button(onClick = { navigate(dest) }, shape = RectangleShape,
                                    colors = ButtonDefaults.buttonColors(containerColor = dest.bar, contentColor = Color.White),
                                    modifier = Modifier.fillMaxWidth().heightIn(min = 60.dp)) {
                                    dest.icon?.let { Icon(painterResource(it), null, Modifier.size(25.dp)) }
                                    Text(dest.title, Modifier.weight(1f).padding(start = 16.dp), fontSize = 18.sp)
                                }
                            }
                            Screen.COOK -> Cooking()
                            Screen.MEDIA -> Multimedia()
                            Screen.LIGHT -> Sensors()
                            Screen.SETTINGS -> Preferences()
                        }
                        Guide()
                    }
                }
            }
        }
    }
    @Composable private fun Status() {
        Surface(Modifier.fillMaxWidth()) {
            Column(Modifier.padding(horizontal = 18.dp, vertical = 8.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    val status = when {
                        input.sensor == null && input.accelerometer == null && input.gyro == null -> "Sin sensores"
                        !enabled -> "Detección apagada"
                        !input.active -> "Sensor inactivo"
                        input.sensor == null -> "Solo movimiento"
                        input.lux == null -> "Esperando luz"
                        input.reference == 0f -> "Poca luz · movimiento activo"
                        input.shadow -> "Sombra detectada"
                        else -> "Detección activa"
                    }
                    Text(status, Modifier.weight(1f), fontWeight = FontWeight.SemiBold,
                        color = if (input.active && !dark) green else MaterialTheme.colorScheme.onSurface)
                    Switch(checked = enabled, enabled = input.sensor != null || input.accelerometer != null || input.gyro != null, onCheckedChange = {
                        enabled = it
                        if (it && resumed) input.start() else input.stop()
                    })
                }
                HorizontalDivider()
                Text("Últimos gestos", Modifier.padding(vertical = 5.dp), fontWeight = FontWeight.Medium, fontSize = 14.sp)
                repeat(2) { index ->
                    val row = history.getOrNull(index)
                    Row(Modifier.fillMaxWidth()) {
                        Text(row?.first ?: "—", Modifier.width(88.dp), fontSize = 14.sp)
                        Text(row?.second ?: "—", fontSize = 14.sp)
                    }
                }
            }
        }
    }
    @Composable private fun Cooking() {
        Block {
            Text("Panqueques", fontSize = 24.sp, fontWeight = FontWeight.Bold)
            Text("Paso ${step + 1} de ${recipe.size}", color = MaterialTheme.colorScheme.primary)
            LinearProgressIndicator(progress = { (step + 1f)/recipe.size }, modifier = Modifier.fillMaxWidth())
            Text(recipe[step].first, fontSize = 19.sp, fontWeight = FontWeight.SemiBold)
            Text(recipe[step].second, fontSize = 17.sp, lineHeight = 25.sp)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(onClick = { move(-1) }, enabled = step > 0, shape = RectangleShape, modifier = Modifier.weight(1f)) { Text("Anterior") }
                Button(onClick = { move(1) }, enabled = step < recipe.lastIndex, shape = RectangleShape, modifier = Modifier.weight(1f)) { Text("Siguiente") }
            }
        }
    }

    @Composable private fun Multimedia() {
        var access by remember { mutableStateOf(false) }
        var players by remember { mutableStateOf(emptyList<Pair<String,String>>()) }
        var title by remember { mutableStateOf("") }
        var artist by remember { mutableStateOf("") }
        var expanded by remember { mutableStateOf(false) }
        LaunchedEffect(resumed, player) {
            while (resumed) {
                access = MediaActions.authorized(this@MainActivity)
                players = MediaActions.sessions(this@MainActivity).map { c ->
                    val pkg = c.packageName
                    pkg to runCatching { packageManager.getApplicationLabel(packageManager.getApplicationInfo(pkg,0)).toString() }.getOrDefault(pkg)
                }.distinct()
                val data = MediaActions.selected(this@MainActivity,player)?.metadata
                title = data?.getString(android.media.MediaMetadata.METADATA_KEY_TITLE).orEmpty()
                artist = data?.getString(android.media.MediaMetadata.METADATA_KEY_ARTIST).orEmpty()
                delay(1000)
            }
        }
        Block {
            if (!access) {
                Text("Acceso multimedia", fontSize = 20.sp, fontWeight = FontWeight.Bold)
                Text("Para controlar la música, permite a AirControl acceder a las notificaciones de Android. La app usa este acceso para consultar las sesiones multimedia.")
                Button(onClick = {
                    runCatching { startActivity(Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS)) }
                        .onFailure { message = "Busca Acceso a notificaciones en los ajustes de Android." }
                }, shape = RectangleShape) { Text("Abrir permisos") }
            } else {
                Box {
                    OutlinedButton(onClick = { expanded = true }, shape = RectangleShape) {
                        Text(players.firstOrNull { it.first == player }?.second ?: player.ifBlank { "Reproductor automático" })
                    }
                    DropdownMenu(expanded, { expanded = false }) {
                        DropdownMenuItem(text = { Text("Automático") },onClick = { player = ""; expanded = false })
                        players.forEach { (pkg,name) ->
                            DropdownMenuItem(text = { Text(name) },onClick = { player = pkg; expanded = false })
                        }
                    }
                }
                Text(title.ifBlank { "Inicia una canción y vuelve a AirControl" }, fontSize = 21.sp, fontWeight = FontWeight.Bold)
                if (artist.isNotBlank()) Text(artist)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf("previous" to "Anterior", "toggle" to "Play / pausa", "next" to "Siguiente").forEach { (action,label) ->
                        Button(onClick = { media(action) }, shape = RectangleShape, contentPadding = PaddingValues(4.dp),
                            modifier = Modifier.weight(1f).heightIn(min = 48.dp)) { Text(label, fontSize = 13.sp) }
                    }
                }
            }
            if (message.isNotBlank()) Text(message, fontSize = 14.sp)
        }
    }
    @Composable private fun Sensors() {
        Block {
            Text("Luz ambiental", fontWeight = FontWeight.Bold, fontSize = 21.sp)
            Text(input.sensor?.name ?: "Sin sensor disponible")
            input.sensor?.let { Text(it.vendor + " · Rango máximo " + it.maximumRange + " lux", fontSize = 14.sp) }
            Text(input.lux?.let { "%.1f lux".format(it) } ?: "Sin lectura", fontSize = 28.sp)
            val samples = input.samples
            val color = MaterialTheme.colorScheme.primary
            if (input.active && samples.isNotEmpty()) {
                Canvas(Modifier.fillMaxWidth().height(105.dp).background(color.copy(alpha = .06f))) {
                    val max = maxOf(samples.maxOrNull() ?: 0f,input.reference,1f)
                    fun point(i: Int) = Offset(size.width*i/maxOf(1,samples.lastIndex), size.height*(1f-samples[i]/max))
                    for (i in 1..samples.lastIndex) drawLine(color, point(i-1),point(i),2.dp.toPx())
                    drawCircle(color,3.dp.toPx(),point(samples.lastIndex))
                }
            }
            Calibration()
        }
        Block {
            Text("Acelerómetro", fontWeight = FontWeight.Bold, fontSize = 21.sp)
            Axes(input.accelerometer?.name, input.acceleration, "m/s²")
            val values = input.movement
            val line = MaterialTheme.colorScheme.primary
            if (values.isNotEmpty()) {
                Text("Intensidad del movimiento · %.1f m/s²".format(values.last()),fontSize = 14.sp)
                Canvas(Modifier.fillMaxWidth().height(96.dp).background(line.copy(alpha = .06f))) {
                    val peak = maxOf(12f,values.maxOrNull() ?: 0f)
                    fun pos(i: Int) = Offset(size.width*i/maxOf(1,values.lastIndex),size.height*(1-values[i]/peak))
                    for (i in 1..values.lastIndex) drawLine(line,pos(i-1),pos(i),2.dp.toPx())
                }
            }
        }
        Block {
            Text("Giroscopio", fontWeight = FontWeight.Bold, fontSize = 21.sp)
            Axes(input.gyro?.name, input.rotation, "rad/s")
            if (input.gyro == null) Text("Usa los botones de volumen del teléfono.")
        }
        OutlinedButton(onClick = { history = emptyList() },shape = RectangleShape) { Text("Limpiar historial") }
    }
    @Composable private fun Axes(name: String?, values: List<Float>, unit: String) {
        Text(name ?: "No disponible")
        if (name == null) return
        if (values.size < 3) Text(if (enabled) "Esperando lectura" else "Detección apagada")
        else {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                listOf("X","Y","Z").forEachIndexed { index, axis ->
                    Column {
                        Text(axis, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                        Text("%.2f".format(values[index]))
                    }
                }
            }
            Text(unit, fontSize = 14.sp)
        }
    }
    @Composable private fun Guide() {
        val cook = page == Screen.COOK
        val mediaPage = page == Screen.MEDIA
        Block {
            Text("Guía de gestos", fontSize = 18.sp, fontWeight = FontWeight.SemiBold)
            val lines = buildList<String> {
                add(if (cook) "Una pasada avanza un paso." else if (mediaPage) "Una pasada cambia a la siguiente canción." else "Haz sombra medio segundo y retira la mano.")
                add(if (cook) "Dos pasadas vuelven al paso anterior." else if (mediaPage) "Dos pasadas vuelven a la canción anterior." else "Para una doble pasada, repite antes de 0,85 s.")
                if (!cook) add(if (mediaPage) "Mantén la sombra de 1,1 a 2,5 s y retira la mano para pausar o continuar." else "Mantén la sombra de 1,1 a 2,5 s para un gesto sostenido.")
                add(when {
                    input.accelerometer == null -> "Sacudida no disponible en este teléfono."
                    cook -> "Agita el teléfono para volver a los ingredientes."
                    mediaPage -> "Agita el teléfono para reiniciar la pista."
                    else -> "Agita brevemente para reiniciar la receta o la canción."
                })
                if (!cook && input.gyro != null) {
                    add("Gira el teléfono a la derecha como un volante para subir el volumen en Multimedia.")
                    add("Gira a la izquierda para bajarlo.")
                } else if (mediaPage) add("Sin giroscopio. Ajusta el volumen con los botones del teléfono.")
            }
            lines.forEach { line ->
                Row { Text("•",Modifier.width(18.dp), color = MaterialTheme.colorScheme.primary); Text(line,Modifier.weight(1f),fontSize = 15.sp,lineHeight = 21.sp) }
            }
        }
    }
    @Composable private fun ColumnScope.Calibration() {
        if (input.reference > 0f) Text("Referencia %.1f lux · Umbral %.1f lux".format(input.reference,input.threshold))
        Text("Activa la detección y deja el sensor descubierto. Calibra con al menos 5 lux si cambia la iluminación.")
        Button(onClick = { input.calibrate() }, enabled = input.active && (input.lux ?: 0f) >= 5f,
            shape = RectangleShape) { Text("Calibrar luz") }
    }
    @Composable private fun Preferences() {
        Block {
            Text("Sensibilidad",fontSize = 19.sp,fontWeight = FontWeight.Bold)
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                listOf("Baja","Media","Alta").forEachIndexed { index,label ->
                    FilterChip(selected = input.level == index,onClick = {
                        input.sensitivity(index)
                        prefs.edit().putInt("level",index).apply()
                    },label = { Text(label) },shape = RectangleShape)
                }
            }
            Calibration()
            HorizontalDivider()
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("Vibración al detectar gestos",Modifier.weight(1f))
                Switch(checked = haptics,onCheckedChange = { haptics = it; prefs.edit().putBoolean("haptic",it).apply() })
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("Tema oscuro",Modifier.weight(1f))
                Switch(checked = dark,onCheckedChange = { dark = it; prefs.edit().putBoolean("dark",it).apply() })
            }
        }
    }
}

@Composable private fun Block(content: @Composable ColumnScope.() -> Unit) {
    Surface(Modifier.fillMaxWidth(),shape = RectangleShape) {
        Column(Modifier.padding(16.dp),verticalArrangement = Arrangement.spacedBy(12.dp),content = content)
    }
}
