package burpfuzzer.attack;

import burp.api.montoya.MontoyaApi;
import burp.api.montoya.core.ByteArray;
import burp.api.montoya.http.HttpService;
import burp.api.montoya.http.message.HttpRequestResponse;
import burp.api.montoya.http.message.requests.HttpRequest;
import burp.api.montoya.http.message.responses.HttpResponse;
import burpfuzzer.payloads.PayloadGenerator;
import burpfuzzer.payloads.PayloadSetConfig;
import burpfuzzer.ui.ResultsWindow;
import burpfuzzer.ui.FuzzerTab;

import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Iterator;
import java.util.List;
import java.util.NoSuchElementException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.atomic.AtomicInteger;

public class AttackEngine {
    private final MontoyaApi api;
    private final AttackConfig config;
    private final ResultsWindow window;
    private final List<Position> positions;

    private volatile boolean stopped = false;
    private ExecutorService executor;
    private Thread feeder;
    private final AtomicInteger counter = new AtomicInteger(0);

    public AttackEngine(MontoyaApi api, AttackConfig config, ResultsWindow window) {
        this.api = api;
        this.config = config;
        this.window = window;
        this.positions = parsePositions(config.requestTemplate);
    }

    public void start() {
        if (positions.isEmpty()) {
            window.log("No payload positions found.");
            return;
        }
        Iterator<List<String>> payloads = buildIterator();
        long total = estimateTotal();
        window.setTotal(total);

        executor = Executors.newFixedThreadPool(Math.max(1, config.threads));
        feeder = new Thread(() -> {
            try {
                while (!stopped && payloads.hasNext()) {
                    List<String> tuple = payloads.next();
                    int idx = counter.getAndIncrement();
                    while (!stopped) {
                        try {
                            executor.submit(() -> processOne(idx, tuple));
                            break;
                        } catch (Exception e) {
                            try { Thread.sleep(50); } catch (InterruptedException ie) { return; }
                        }
                    }
                    if (config.delayMs > 0) {
                        try { Thread.sleep(config.delayMs); } catch (InterruptedException e) { break; }
                    }
                }
            } finally {
                if (executor != null) executor.shutdown();
                window.markFeederDone();
            }
        }, "fuzzer-feeder");
        feeder.setDaemon(true);
        feeder.start();
    }

    public void stop() {
        stopped = true;
        if (feeder != null) feeder.interrupt();
        if (executor != null) executor.shutdownNow();
    }

    private void processOne(int idx, List<String> rawPayloads) {
        long start = System.currentTimeMillis();
        try {
            List<String> processed = new ArrayList<>(rawPayloads.size());
            for (String p : rawPayloads) {
                processed.add(config.urlEncodePayloads
                    ? URLEncoder.encode(p, StandardCharsets.UTF_8)
                    : p);
            }
            String raw = substitute(processed);
            HttpService service = HttpService.httpService(config.host, config.port, config.tls);
            HttpRequest req = HttpRequest.httpRequest(service,
                ByteArray.byteArray(raw.getBytes(StandardCharsets.ISO_8859_1)));
            if (req.body().length() > 0 && req.hasHeader("Content-Length")) {
                req = req.withUpdatedHeader("Content-Length", String.valueOf(req.body().length()));
            }
            HttpRequestResponse rr = api.http().sendRequest(req);
            HttpResponse resp = rr.response();
            List<String> matched = evaluateMatchRules(resp);
            window.addResult(new AttackResult(idx, rawPayloads, req, resp, null,
                System.currentTimeMillis() - start, matched));
        } catch (Throwable t) {
            window.addResult(new AttackResult(idx, rawPayloads, null, null,
                t.getClass().getSimpleName() + ": " + t.getMessage(),
                System.currentTimeMillis() - start, List.of()));
        }
    }

    private String substitute(List<String> payloads) {
        StringBuilder sb = new StringBuilder(config.requestTemplate.length());
        int cursor = 0;
        for (int i = 0; i < positions.size(); i++) {
            Position p = positions.get(i);
            sb.append(config.requestTemplate, cursor, p.markerStart);
            sb.append(payloads.get(i));
            cursor = p.markerEnd;
        }
        sb.append(config.requestTemplate, cursor, config.requestTemplate.length());
        return sb.toString();
    }

    private List<String> evaluateMatchRules(HttpResponse resp) {
        if (resp == null || config.matchRules.isEmpty()) return List.of();
        String text = resp.toString();
        List<String> matched = new ArrayList<>();
        for (MatchRule r : config.matchRules) {
            try { if (r.matches(text)) matched.add(r.label); } catch (Exception ignored) {}
        }
        return matched;
    }

    private long estimateTotal() {
        return switch (config.type) {
            case SNIPER -> {
                long base = config.payloadSets.isEmpty() ? 0 : config.payloadSets.get(0).build().estimatedSize();
                yield base < 0 ? -1 : base * positions.size();
            }
            case BATTERING_RAM -> config.payloadSets.isEmpty() ? 0 : config.payloadSets.get(0).build().estimatedSize();
            case PITCHFORK -> {
                long min = Long.MAX_VALUE;
                for (int i = 0; i < positions.size(); i++) {
                    long s = setForPosition(i).build().estimatedSize();
                    if (s < 0) { min = -1; break; }
                    if (s < min) min = s;
                }
                yield min == Long.MAX_VALUE ? 0 : min;
            }
            case CLUSTER_BOMB -> {
                long product = 1;
                for (int i = 0; i < positions.size(); i++) {
                    long s = setForPosition(i).build().estimatedSize();
                    if (s < 0) { product = -1; break; }
                    product *= s;
                }
                yield product;
            }
        };
    }

    private PayloadSetConfig setForPosition(int i) {
        if (config.payloadSets.isEmpty()) return new PayloadSetConfig();
        if (i < config.payloadSets.size()) return config.payloadSets.get(i);
        return config.payloadSets.get(config.payloadSets.size() - 1);
    }

    private Iterator<List<String>> buildIterator() {
        return switch (config.type) {
            case SNIPER -> sniperIterator();
            case BATTERING_RAM -> batteringRamIterator();
            case PITCHFORK -> pitchforkIterator();
            case CLUSTER_BOMB -> clusterBombIterator();
        };
    }

    private Iterator<List<String>> sniperIterator() {
        PayloadSetConfig set = config.payloadSets.isEmpty() ? new PayloadSetConfig() : config.payloadSets.get(0);
        return new Iterator<>() {
            int posIdx = 0;
            Iterator<String> curr = set.build().iterator();

            @Override
            public boolean hasNext() {
                while (posIdx < positions.size()) {
                    if (curr.hasNext()) return true;
                    posIdx++;
                    if (posIdx < positions.size()) curr = set.build().iterator();
                }
                return false;
            }

            @Override
            public List<String> next() {
                if (!hasNext()) throw new NoSuchElementException();
                String p = curr.next();
                List<String> tuple = new ArrayList<>(positions.size());
                for (int i = 0; i < positions.size(); i++) {
                    tuple.add(i == posIdx ? p : positions.get(i).originalContent);
                }
                return tuple;
            }
        };
    }

    private Iterator<List<String>> batteringRamIterator() {
        PayloadSetConfig set = config.payloadSets.isEmpty() ? new PayloadSetConfig() : config.payloadSets.get(0);
        Iterator<String> it = set.build().iterator();
        return new Iterator<>() {
            @Override public boolean hasNext() { return it.hasNext(); }
            @Override public List<String> next() {
                String p = it.next();
                return Collections.nCopies(positions.size(), p);
            }
        };
    }

    private Iterator<List<String>> pitchforkIterator() {
        List<Iterator<String>> iters = new ArrayList<>();
        for (int i = 0; i < positions.size(); i++) {
            iters.add(setForPosition(i).build().iterator());
        }
        return new Iterator<>() {
            @Override
            public boolean hasNext() {
                for (Iterator<String> it : iters) if (!it.hasNext()) return false;
                return !iters.isEmpty();
            }

            @Override
            public List<String> next() {
                if (!hasNext()) throw new NoSuchElementException();
                List<String> tuple = new ArrayList<>(iters.size());
                for (Iterator<String> it : iters) tuple.add(it.next());
                return tuple;
            }
        };
    }

    private Iterator<List<String>> clusterBombIterator() {
        List<List<String>> sets = new ArrayList<>();
        for (int i = 0; i < positions.size(); i++) {
            List<String> list = new ArrayList<>();
            PayloadGenerator g = setForPosition(i).build();
            for (String s : g) list.add(s);
            if (list.isEmpty()) list.add(positions.get(i).originalContent);
            sets.add(list);
        }
        int[] idx = new int[sets.size()];
        boolean[] done = {sets.isEmpty()};
        return new Iterator<>() {
            @Override public boolean hasNext() { return !done[0]; }

            @Override
            public List<String> next() {
                if (done[0]) throw new NoSuchElementException();
                List<String> tuple = new ArrayList<>(sets.size());
                for (int i = 0; i < sets.size(); i++) tuple.add(sets.get(i).get(idx[i]));
                for (int i = 0; i < sets.size(); i++) {
                    if (++idx[i] < sets.get(i).size()) return tuple;
                    idx[i] = 0;
                }
                done[0] = true;
                return tuple;
            }
        };
    }

    public static List<Position> parsePositions(String template) {
        List<Position> out = new ArrayList<>();
        int i = 0;
        while (i < template.length()) {
            int start = template.indexOf(FuzzerTab.MARKER, i);
            if (start < 0) break;
            int end = template.indexOf(FuzzerTab.MARKER, start + 1);
            if (end < 0) break;
            out.add(new Position(start, end + 1, template.substring(start + 1, end)));
            i = end + 1;
        }
        return out;
    }

    public int positionCount() { return positions.size(); }
}
