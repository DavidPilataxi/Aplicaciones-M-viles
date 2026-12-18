import ec.edu.epn.aircontrol.MotionDetector;

public class MotionCheck {
    public static void main(String[] args) {
        MotionDetector m = new MotionDetector();
        for (int t = 0; t < 1000; t += 20)
            if (m.shake(0, 0, 9.81f, t)) throw new AssertionError("Reposo");
        if (m.shake(22, 0, 0, 1000)) throw new AssertionError("Primer pico");
        m.shake(0, 0, 10, 1080);
        if (!m.shake(-22, 0, 0, 1180)) throw new AssertionError("Sacudida");
        if (m.shake(22, 0, 0, 1300)) throw new AssertionError("Repetición");
        for (int dir : new int[]{-1,1}) {
            m.reset();
            int count = 0;
            for (int t = 0; t <= 300; t += 20) count += m.turn(dir * 2f,t);
            if (count != -dir) throw new AssertionError("Giro");
            for (int t = 320; t <= 620; t += 20)
                if (m.turn(-dir * 2f,t) != 0) throw new AssertionError("Retorno");
        }
        m.reset();
        m.silence(0,200);
        if (m.shake(24,0,0,20) || m.shake(0,0,10,90) || m.shake(25,0,0,150))
            throw new AssertionError("Vibración");
        System.out.println("OK: reposo, picos, sacudida, bloqueo, ambos giros, retorno y vibración simulada");
    }
}
