package burpfuzzer.payloads;

import java.security.SecureRandom;
import java.util.Iterator;
import java.util.NoSuchElementException;

public class HexGenerator implements PayloadGenerator {
    private final int length, count;
    private final SecureRandom rng = new SecureRandom();
    private static final char[] HEX = "0123456789abcdef".toCharArray();

    public HexGenerator(int length, int count) {
        this.length = Math.max(1, length);
        this.count = Math.max(1, count);
    }

    @Override
    public long estimatedSize() { return count; }

    @Override
    public Iterator<String> iterator() {
        return new Iterator<>() {
            int i = 0;

            @Override public boolean hasNext() { return i < count; }

            @Override public String next() {
                if (!hasNext()) throw new NoSuchElementException();
                i++;
                char[] buf = new char[length];
                for (int j = 0; j < length; j++) buf[j] = HEX[rng.nextInt(16)];
                return new String(buf);
            }
        };
    }
}
