package burpfuzzer.payloads;

import java.util.Iterator;
import java.util.NoSuchElementException;

public class NumbersGenerator implements PayloadGenerator {
    private final double from, to, step;
    private final String fmt;
    private final boolean integral;

    public NumbersGenerator(double from, double to, double step, String fmt) {
        this.from = from;
        this.to = to;
        this.step = step == 0 ? 1 : step;
        this.fmt = (fmt == null || fmt.isEmpty()) ? "%s" : fmt;
        this.integral = this.fmt.contains("%d") || this.fmt.contains("%x")
                        || this.fmt.contains("%o") || this.fmt.contains("%X");
    }

    @Override
    public long estimatedSize() {
        if (step > 0 && to < from) return 0;
        if (step < 0 && to > from) return 0;
        return (long) Math.floor(Math.abs((to - from) / step)) + 1;
    }

    @Override
    public Iterator<String> iterator() {
        return new Iterator<>() {
            double current = from;

            @Override
            public boolean hasNext() {
                return step > 0 ? current <= to : current >= to;
            }

            @Override
            public String next() {
                if (!hasNext()) throw new NoSuchElementException();
                String s = integral ? String.format(fmt, (long) current) : String.format(fmt, current);
                current += step;
                return s;
            }
        };
    }
}
