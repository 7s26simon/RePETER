package burpfuzzer.attack;

import burpfuzzer.payloads.PayloadSetConfig;

import java.util.List;

public class AttackConfig {
    public final String host;
    public final int port;
    public final boolean tls;
    public final AttackType type;
    public final String requestTemplate;
    public final List<PayloadSetConfig> payloadSets;
    public final int threads;
    public final int delayMs;
    public final List<MatchRule> matchRules;
    public final boolean urlEncodePayloads;

    public AttackConfig(String host, int port, boolean tls, AttackType type,
                        String requestTemplate, List<PayloadSetConfig> payloadSets,
                        int threads, int delayMs, List<MatchRule> matchRules,
                        boolean urlEncodePayloads) {
        this.host = host;
        this.port = port;
        this.tls = tls;
        this.type = type;
        this.requestTemplate = requestTemplate;
        this.payloadSets = payloadSets;
        this.threads = threads;
        this.delayMs = delayMs;
        this.matchRules = matchRules;
        this.urlEncodePayloads = urlEncodePayloads;
    }
}
