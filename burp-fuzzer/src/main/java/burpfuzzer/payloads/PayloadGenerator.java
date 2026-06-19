package burpfuzzer.payloads;

import java.util.Iterator;

public interface PayloadGenerator extends Iterable<String> {
    /** -1 if unknown / unbounded. */
    long estimatedSize();

    @Override
    Iterator<String> iterator();
}
