package burp;

import burp.api.montoya.BurpExtension;
import burp.api.montoya.MontoyaApi;
import burpfuzzer.BurpFuzzerExtension;

/**
 * Legacy-named entry point. Some Burp versions probe for {@code burp.BurpExtender}
 * directly instead of (or in addition to) the {@code META-INF/services} ServiceLoader
 * file. Delegates to the real implementation.
 */
public class BurpExtender implements BurpExtension {
    private final BurpFuzzerExtension delegate = new BurpFuzzerExtension();

    @Override
    public void initialize(MontoyaApi api) {
        delegate.initialize(api);
    }
}
