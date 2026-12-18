package ec.edu.epn.aircontrol;

/** Procesa aceleración en m/s² y giro alrededor de Z en rad/s. */
public final class MotionDetector {
    private long firstPeak, quietUntil, lastTurn, lastImpact;
    private float angle;
    private boolean armed;
    public MotionDetector() { reset(); }
    public void reset() {
        firstPeak = lastTurn = -1;
        quietUntil = 0;
        lastImpact = -1000;
        angle = 0;
        armed = true;
    }
    public void silence(long now, long duration) {
        quietUntil = now + duration;
        firstPeak = lastTurn = -1;
        angle = 0;
        armed = true;
    }
    public boolean shake(float x, float y, float z, long now) {
        if (now < quietUntil) return false;
        double delta = Math.abs(Math.sqrt(x*x + y*y + z*z) - 9.81);
        if (delta < 4) armed = true;
        if (delta < 8 || !armed) return false;
        armed = false;
        lastImpact = now;
        angle = 0;
        if (firstPeak < 0 || now - firstPeak > 520) {
            firstPeak = now;
            return false;
        }
        if (now - firstPeak < 65) return false;
        silence(now, 950);
        return true;
    }
    // Sentido horario visto desde la pantalla = derecha = +1.
    public int turn(float z, long now) {
        long dt = now - lastTurn;
        boolean gap = lastTurn < 0 || dt > 140 || dt <= 0;
        lastTurn = now;
        if (gap || now < quietUntil || now - lastImpact < 300 || Math.abs(z) < 0.45f) {
            angle = 0;
            return 0;
        }
        if (angle * z < 0) angle = 0;
        angle += z * dt / 1000f;
        if (Math.abs(angle) < 0.42f) return 0;
        int direction = angle < 0 ? 1 : -1;
        silence(now, 950);
        return direction;
    }
}
