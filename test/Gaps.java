package app.novyra.tawam;

import java.util.*;

/** The narrowest way through each level: for every row of hazards, the widest gap in u, in pixels. */
public class Gaps {
    public static void main(String[] a) {
        int W = 1080, H = 2340;
        for (int l = 0; l < 10; l++) {
            Sim s = new Sim();
            s.layout(W, H);
            s.setLevel(l);
            TreeMap<Integer, List<float[]>> rows = new TreeMap<Integer, List<float[]>>();
            for (Levels.Ob o : s.obsA) {
                if (o.kind == 5 || o.kind == 6) continue;
                int key = Math.round(o.v * 100f);
                List<float[]> row = rows.get(key);
                if (row == null) { row = new ArrayList<float[]>(); rows.put(key, row); }
                row.add(new float[]{o.u - o.w * 0.5f, o.u + o.w * 0.5f});
            }
            float narrow = 1e9f, narrowV = 0f;
            for (Map.Entry<Integer, List<float[]>> e : rows.entrySet()) {
                List<float[]> row = e.getValue();
                Collections.sort(row, new Comparator<float[]>() {
                    public int compare(float[] x, float[] y) { return Float.compare(x[0], y[0]); }
                });
                float prev = 0f, widest = 0f;
                for (float[] b : row) {
                    float gap = b[0] - prev;
                    if (gap > widest) widest = gap;
                    if (b[1] > prev) prev = b[1];
                }
                float tail = 1f - prev;
                if (tail > widest) widest = tail;
                if (widest < narrow) { narrow = widest; narrowV = e.getKey() / 100f; }
            }
            System.out.printf("level %d: narrowest row gap %.3f of the width = %.0f px (row v=%.2f), player diameter %.0f px%n",
                    l + 1, narrow, narrow * W, narrowV, 2 * s.r);
        }
    }
}
