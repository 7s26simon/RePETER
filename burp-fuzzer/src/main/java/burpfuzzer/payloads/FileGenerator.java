package burpfuzzer.payloads;

import java.io.BufferedReader;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Iterator;
import java.util.NoSuchElementException;

public class FileGenerator implements PayloadGenerator {
    private final Path path;
    private final long lineCount;

    public FileGenerator(String path) {
        this.path = Path.of(path);
        long n = -1;
        try (var s = Files.lines(this.path, StandardCharsets.UTF_8)) {
            n = s.filter(l -> !l.isEmpty()).count();
        } catch (IOException ignored) {}
        this.lineCount = n;
    }

    @Override
    public long estimatedSize() { return lineCount; }

    @Override
    public Iterator<String> iterator() {
        try {
            BufferedReader br = Files.newBufferedReader(path, StandardCharsets.UTF_8);
            return new Iterator<>() {
                String next = advance();

                private String advance() {
                    try {
                        String line;
                        while ((line = br.readLine()) != null) {
                            if (!line.isEmpty()) return line;
                        }
                        br.close();
                        return null;
                    } catch (IOException e) {
                        try { br.close(); } catch (IOException ignored) {}
                        return null;
                    }
                }

                @Override public boolean hasNext() { return next != null; }
                @Override public String next() {
                    if (next == null) throw new NoSuchElementException();
                    String v = next;
                    next = advance();
                    return v;
                }
            };
        } catch (IOException e) {
            return new Iterator<>() {
                @Override public boolean hasNext() { return false; }
                @Override public String next() { throw new NoSuchElementException(); }
            };
        }
    }
}
