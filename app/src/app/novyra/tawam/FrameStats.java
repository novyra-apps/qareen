package app.novyra.tawam;

/** The frame summary the log prints. It lives outside the Android view so the off-device suite can
 *  run it on every sample count, including the one-sample first frame after launch: a percentile of
 *  one sample is index zero, and reading index -1 there closed the app on 2.7.0. */
final class FrameStats {

    private FrameStats() { }

    /** One log line for these samples, unsorted. Safe for any length above zero. */
    static String line(long[] samples) {
        if (samples == null || samples.length == 0) return "frames=0";
        long[] a = java.util.Arrays.copyOf(samples, samples.length);
        java.util.Arrays.sort(a);
        long sum = 0;
        for (long v : a) sum += v;
        int jank = 0;
        for (long v : a) if (v > 16666667L) jank++;
        int pi = (int) (a.length * 0.95f) - 1;
        if (pi < 0) pi = 0;
        long p95 = a[pi];
        return String.format(java.util.Locale.US,
                "frames=%d avg=%.1fms p95=%.1fms max=%.1fms jank=%d(>16.7ms)",
                a.length, sum / 1e6 / a.length, p95 / 1e6, a[a.length - 1] / 1e6, jank);
    }
}
