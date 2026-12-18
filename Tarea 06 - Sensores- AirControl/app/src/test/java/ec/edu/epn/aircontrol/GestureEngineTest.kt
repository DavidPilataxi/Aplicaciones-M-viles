package ec.edu.epn.aircontrol

import org.junit.Assert.*
import org.junit.Test

class GestureEngineTest {
    private val engine = GestureEngine()
    private val detector = ShadowDetector().apply { calibrate(100f) }
    private fun sample(lux: Float, ms: Long): Gesture? =
        detector.update(lux, 1)?.let { engine.edge(it, ms) }

    @Test fun single() {
        sample(30f, 0)
        sample(90f, 500)
        assertNull(engine.tick(1349))
        assertEquals(Gesture.SINGLE,engine.tick(1350))
        assertNull(engine.tick(1500))
    }
    @Test fun doublePass() {
        sample(20f, 0)
        sample(90f, 400)
        sample(20f, 900)
        assertEquals(Gesture.DOUBLE,sample(90f, 1300))
        assertNull(engine.tick(2200))
    }
    @Test fun heldShadow() {
        sample(20f,0)
        assertEquals(Gesture.HOLD, sample(90f,1500))
    }
    @Test fun prolongedCoverAndNoise() {
        sample(20f,0)
        assertNull(sample(90f,2600))
        sample(20f,3000)
        assertNull(sample(90f,3050))
        assertNull(engine.tick(5000))
    }
    @Test fun pauseCancelsPendingPass() {
        sample(20f,0)
        sample(90f,300)
        engine.reset()
        assertNull(engine.tick(1400))
    }
    @Test fun thresholds() {
        assertNull(detector.update(60f,1))
        assertEquals(true,detector.update(45f,1))
        assertNull(detector.update(60f,1))
        assertEquals(false,detector.update(90f,1))
        detector.calibrate(2f)
        assertEquals(0f,detector.baseline,0f)
    }
}
