package ec.edu.epn.aircontrol

enum class Gesture(val label: String) {
    SINGLE("Pasada simple"), DOUBLE("Pasada doble"), HOLD("Sostenido"),
    SHAKE("Sacudida"), RIGHT("Giro a la derecha"), LEFT("Giro a la izquierda")
}

// Los tiempos provienen del reloj monotónico. Solo se clasifica al retirar la mano.
class GestureEngine {
    private var start: Long? = null
    private var deadline: Long? = null
    fun reset() { start = null; deadline = null }
    fun tick(now: Long): Gesture? {
        val end = deadline ?: return null
        if (start != null || now < end) return null
        deadline = null
        return Gesture.SINGLE
    }
    fun edge(covered: Boolean, now: Long): Gesture? {
        if (covered) {
            val pending = tick(now)
            if (start == null) start = now
            return pending
        }
        val duration = now - (start ?: return null)
        start = null
        if (duration < 70) return tick(now)
        val second = deadline != null
        deadline = null
        return when {
            duration > 2500 -> null
            duration >= 1100 -> Gesture.HOLD
            second -> Gesture.DOUBLE
            else -> { deadline = now + 850; null }
        }
    }
}
