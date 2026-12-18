package ec.edu.epn.aircontrol

import android.content.Context
import android.hardware.*
import android.os.*
import androidx.compose.runtime.*

class LightInput(context: Context, private val emit: (Gesture) -> Unit) : SensorEventListener {
    private val manager = context.getSystemService(Context.SENSOR_SERVICE) as SensorManager
    val sensor = manager.getDefaultSensor(Sensor.TYPE_LIGHT)
    val accelerometer = manager.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)
    val gyro = manager.getDefaultSensor(Sensor.TYPE_GYROSCOPE)
    private val motion = MotionDetector()
    var acceleration by mutableStateOf(emptyList<Float>())
        private set
    var rotation by mutableStateOf(emptyList<Float>())
        private set
    var movement by mutableStateOf(emptyList<Float>())
        private set
    private var lastAccel = -100L
    private var lastGyro = -100L
    private var ignoreShadowUntil = 0L
    fun suppressFeedback(isMotion: Boolean) {
        val now = SystemClock.elapsedRealtime()
        if (isMotion) {
            resetGesture()
            ignoreShadowUntil = now + 650
        }
        motion.silence(now, if (isMotion) 950 else 200)
    }
    private val detector = ShadowDetector()
    private val engine = GestureEngine()
    private val handler = Handler(Looper.getMainLooper())
    private val finish = Runnable { if (active) engine.tick(SystemClock.elapsedRealtime())?.let(emit) }
    var active by mutableStateOf(false)
        private set
    var lux by mutableStateOf<Float?>(null)
        private set
    var reference by mutableFloatStateOf(0f)
        private set
    var shadow by mutableStateOf(false)
        private set
    var level by mutableIntStateOf(1)
        private set
    var samples by mutableStateOf(emptyList<Float>())
        private set
    val threshold get() = reference * detector.enterRatio(level)
    fun resetGesture() {
        handler.removeCallbacks(finish)
        engine.reset()
        motion.reset()
    }
    fun sensitivity(value: Int) {
        level = value.coerceIn(0,2)
        resetGesture()
    }
    fun calibrate() {
        resetGesture()
        detector.calibrate(lux ?: 0f)
        reference = detector.baseline
        shadow = false
    }
    fun start() {
        if (active) return
        lux = null
        samples = emptyList()
        movement = emptyList()
        ignoreShadowUntil = 0L
        calibrate()
        active = listOfNotNull(sensor, accelerometer, gyro).map {
            manager.registerListener(this, it, SensorManager.SENSOR_DELAY_GAME)
        }.any { it }
    }
    fun stop() {
        active = false
        manager.unregisterListener(this)
        acceleration = emptyList()
        rotation = emptyList()
        movement = emptyList()
        resetGesture()
        lux = null
        reference = 0f
        shadow = false
    }
    override fun onSensorChanged(event: SensorEvent) {
        if (!active) return
        val now = SystemClock.elapsedRealtime()
        val v = event.values
        when (event.sensor.type) {
            Sensor.TYPE_ACCELEROMETER -> {
                if (now - lastAccel >= 70) {
                    lastAccel = now
                    acceleration = v.take(3)
                    val net = kotlin.math.abs(kotlin.math.sqrt(v[0]*v[0]+v[1]*v[1]+v[2]*v[2]) - 9.81f)
                    movement = (movement + net).takeLast(64)
                }
                if (motion.shake(v[0],v[1],v[2],now)) emit(Gesture.SHAKE)
                return
            }
            Sensor.TYPE_GYROSCOPE -> {
                if (now - lastGyro >= 80) {
                    lastGyro = now
                    rotation = v.take(3)
                }
                when (motion.turn(v[2],now)) {
                    1 -> emit(Gesture.RIGHT)
                    -1 -> emit(Gesture.LEFT)
                }
                return
            }
            Sensor.TYPE_LIGHT -> Unit
            else -> return
        }
        val value = event.values[0]
        if (!value.isFinite() || value < 0f) return
        lux = value
        samples = (samples + value).takeLast(64)
        val change = detector.update(value,level)
        reference = detector.baseline
        shadow = detector.covered
        if (change != null && now >= ignoreShadowUntil) {
            handler.removeCallbacks(finish)
            engine.edge(change, SystemClock.elapsedRealtime())?.let(emit)
            if (!change) handler.postDelayed(finish, 855)
        }
    }
    override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) = Unit
}
