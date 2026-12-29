package app.novyra.tawam;

/** The frame summary must not throw on the first frame after launch, when it has one sample. */
public class FrameTest {
    public static void main(String[] args) {
        int pass = 0, fail = 0;
        for (int n = 1; n <= 300; n++) {
            long[] s = new long[n];
            for (int i = 0; i < n; i++) s[i] = (i + 1) * 1000000L;
            try {
                String line = FrameStats.line(s);
                if (!line.startsWith("frames=" + n + " ")) { fail++; System.out.println("FAIL n=" + n + " -> " + line); }
                else pass++;
            } catch (Throwable t) {
                fail++;
                System.out.println("FAIL n=" + n + " threw " + t);
            }
        }
        System.out.println("  n=1 -> " + FrameStats.line(new long[]{14000000L}));
        System.out.println("  n=1 zero -> " + FrameStats.line(new long[]{0L}));
        System.out.println("  empty -> " + FrameStats.line(new long[0]));
        System.out.println("frame stats: " + pass + " pass, " + fail + " fail");
        if (fail > 0) System.exit(1);
    }
}
