import com.minecraft.client.Camera;
import com.minecraft.util.Mat4;

public class MathCheck {

    static float[] xform(Mat4 m, float x, float y, float z, float w) {
        float[] r = new float[4];
        for (int row = 0; row < 4; row++) {
            r[row] = m.m[row] * x + m.m[4 + row] * y + m.m[8 + row] * z + m.m[12 + row] * w;
        }
        return r;
    }

    static void p(String label, float[] v) {
        System.out.printf("%-46s (%.4f, %.4f, %.4f, %.4f)%n", label, v[0], v[1], v[2], v[3]);
    }

    public static void main(String[] args) {
        Camera cam = new Camera();

        // 1. yaw=0 pitch=0 at (10,20,30); point 5 ahead (-Z) must map to (0,0,-5).
        cam.set(10, 20, 30, 0, 0);
        p("ahead@yaw0 expect (0,0,-5):", xform(cam.viewMatrix(), 10, 20, 25, 1));

        // 2. point to the world right (+X) must map to eye +X.
        p("right@yaw0 expect (3,0,0):", xform(cam.viewMatrix(), 13, 20, 30, 1));

        // 3. yaw=+90deg (turned right): forward should be +X. Point at pos+(5,0,0) -> (0,0,-5).
        cam.set(10, 20, 30, (float) Math.toRadians(90), 0);
        double[] f = cam.forward();
        System.out.printf("forward@yaw90 expect (1,0,0): (%.4f, %.4f, %.4f)%n", f[0], f[1], f[2]);
        p("pos+X*5 @yaw90 expect (0,0,-5):", xform(cam.viewMatrix(), 15, 20, 30, 1));
        // world -Z (old forward) should now be on the LEFT (eye -X).
        p("pos-Z*5 @yaw90 expect (-5,0,0):", xform(cam.viewMatrix(), 10, 20, 25, 1));

        // 4. pitch=+30deg (looking down): forward.y must be negative; pos+f*5 -> (0,0,-5).
        cam.set(10, 20, 30, 0, (float) Math.toRadians(30));
        f = cam.forward();
        System.out.printf("forward@pitch30 expect (0,-0.5,-0.866): (%.4f, %.4f, %.4f)%n", f[0], f[1], f[2]);
        p("pos+f*5 @pitch30 expect (0,0,-5):", xform(cam.viewMatrix(),
                (float) (10 + f[0] * 5), (float) (20 + f[1] * 5), (float) (30 + f[2] * 5), 1));

        // 5. combined yaw=137deg pitch=-25deg: pos+f*7 -> (0,0,-7); pos+up'... just forward check.
        cam.set(-3, 64, 12, (float) Math.toRadians(137), (float) Math.toRadians(-25));
        f = cam.forward();
        p("combined expect (0,0,-7):", xform(cam.viewMatrix(),
                (float) (-3 + f[0] * 7), (float) (64 + f[1] * 7), (float) (12 + f[2] * 7), 1));

        // 6. perspective: eye (0,0,-near)->ndc z=-1 ; (0,0,-far)->ndc z=+1 ; eye +x -> ndc +x.
        Mat4 proj = Mat4.perspective((float) Math.toRadians(70), 16f / 9f, 0.05f, 1000f);
        float[] a = xform(proj, 0, 0, -0.05f, 1);
        float[] b = xform(proj, 0, 0, -1000f, 1);
        float[] c = xform(proj, 2, 0, -10f, 1);
        System.out.printf("ndcZ(near) expect -1: %.4f%n", a[2] / a[3]);
        System.out.printf("ndcZ(far)  expect +1: %.4f%n", b[2] / b[3]);
        System.out.printf("ndcX(eye+x) expect >0: %.4f, w expect 10: %.4f%n", c[0] / c[3], c[3]);

        // 7. ortho as used by HUD: (0,0) screen -> ndc (-1,+1) top-left; (w,h) -> (+1,-1).
        Mat4 o = Mat4.orthographic(0, 800, 600, 0, -1, 1);
        p("hud (0,0) expect (-1, 1, 0):", xform(o, 0, 0, 0, 1));
        p("hud (800,600) expect (1, -1, 0):", xform(o, 800, 600, 0, 1));

        // 8. mul associativity sanity: (Rx*Ry)*T vs Rx*(Ry*T) identical.
        Mat4 rx = Mat4.rotationX(0.7f);
        Mat4 ry = Mat4.rotationY(-1.3f);
        Mat4 t = Mat4.translation(3, -4, 9);
        float[] m1 = rx.mul(ry).mul(t).m;
        float[] m2 = rx.mul(ry.mul(t)).m;
        float maxDiff = 0;
        for (int i = 0; i < 16; i++) maxDiff = Math.max(maxDiff, Math.abs(m1[i] - m2[i]));
        System.out.printf("assoc maxDiff expect ~0: %.7f%n", maxDiff);

        // 9. Player wish-dir replication: yaw=90deg, forward input=1 -> wish == camera forward horiz.
        double yaw = Math.toRadians(90);
        double sin = Math.sin(yaw), cos = Math.cos(yaw);
        double wishX = 0 * cos + 1 * sin;   // strafe=0, forward=1
        double wishZ = 0 * sin - 1 * cos;
        cam.set(0, 0, 0, (float) yaw, 0);
        f = cam.forward();
        System.out.printf("wish (%.4f, %.4f) vs camera fwd (%.4f, %.4f)%n", wishX, wishZ, f[0], f[2]);
        double sx = 1 * cos + 0 * sin;      // strafe=1 (D)
        double sz = 1 * sin - 0 * cos;
        // right vector = fwd x up
        double rxv = -f[2], rzv = f[0];
        System.out.printf("strafe (%.4f, %.4f) vs right (%.4f, %.4f)%n", sx, sz, rxv, rzv);
    }
}
