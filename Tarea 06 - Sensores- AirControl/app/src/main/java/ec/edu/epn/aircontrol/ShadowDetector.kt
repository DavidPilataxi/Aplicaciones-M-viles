package ec.edu.epn.aircontrol

/** A falling edge starts a gesture. A separate rising threshold avoids flicker. */
class ShadowDetector {
    var baseline = 0f
        private set
    var covered = false
        private set
    fun calibrate(lux: Float) {
        baseline = if (lux.isFinite() && lux >= 5f) lux else 0f
        covered = false
    }
    fun enterRatio(level: Int) = when (level) { 0 -> .35f; 2 -> .75f; else -> .55f }
    fun update(lux: Float, level: Int): Boolean? {
        if (!lux.isFinite() || lux < 0f) return null
        if (baseline == 0f) { calibrate(lux); return null }
        val ratio = enterRatio(level)
        if (!covered && lux <= baseline * ratio) {
            covered = true
            return true
        }
        if (covered && lux >= baseline * (ratio + .15f)) {
            covered = false
            return false
        }
        return null
    }
}
