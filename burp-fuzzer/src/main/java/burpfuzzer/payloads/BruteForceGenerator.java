package burpfuzzer.payloads;

import java.util.Iterator;
import java.util.NoSuchElementException;

public class BruteForceGenerator implements PayloadGenerator {
    private final char[] alphabet;
    private final int minLen, maxLen;

    public BruteForceGenerator(String alphabet, int minLen, int maxLen) {
        this.alphabet = alphabet == null || alphabet.isEmpty() ? new char[]{'a'} : alphabet.toCharArray();
        this.minLen = Math.max(1, minLen);
        this.maxLen = Math.max(this.minLen, maxLen);
    }

    @Override
    public long estimatedSize() {
        long total = 0;
        for (int len = minLen; len <= maxLen; len++) {
            total += (long) Math.pow(alphabet.length, len);
        }
        return total;
    }

    @Override
    public Iterator<String> iterator() {
        return new Iterator<>() {
            int currentLen = minLen;
            int[] idx = new int[currentLen];
            boolean exhausted = currentLen > maxLen;

            @Override
            public boolean hasNext() { return !exhausted; }

            @Override
            public String next() {
                if (exhausted) throw new NoSuchElementException();
                StringBuilder sb = new StringBuilder(currentLen);
                for (int i : idx) sb.append(alphabet[i]);
                advance();
                return sb.toString();
            }

            private void advance() {
                for (int i = currentLen - 1; i >= 0; i--) {
                    if (++idx[i] < alphabet.length) return;
                    idx[i] = 0;
                }
                currentLen++;
                if (currentLen > maxLen) { exhausted = true; return; }
                idx = new int[currentLen];
            }
        };
    }
}
