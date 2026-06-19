package burpfuzzer.payloads;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;

public class SimpleListGenerator implements PayloadGenerator {
    private final List<String> items = new ArrayList<>();

    public SimpleListGenerator(String text) {
        if (text == null) return;
        for (String line : text.split("\\r?\\n")) {
            if (!line.isEmpty()) items.add(line);
        }
    }

    @Override
    public long estimatedSize() { return items.size(); }

    @Override
    public Iterator<String> iterator() { return items.iterator(); }
}
