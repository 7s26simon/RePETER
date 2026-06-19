package burpfuzzer.attack;

import burp.api.montoya.http.message.requests.HttpRequest;
import burp.api.montoya.http.message.responses.HttpResponse;

import java.util.List;

public class AttackResult {
    public final int index;
    public final List<String> payloads;
    public final HttpRequest request;
    public final HttpResponse response; // may be null on error
    public final String error;          // null on success
    public final long durationMs;
    public final List<String> matchedLabels;

    public AttackResult(int index, List<String> payloads, HttpRequest request,
                        HttpResponse response, String error, long durationMs,
                        List<String> matchedLabels) {
        this.index = index;
        this.payloads = payloads;
        this.request = request;
        this.response = response;
        this.error = error;
        this.durationMs = durationMs;
        this.matchedLabels = matchedLabels;
    }

    public int status() {
        return response == null ? 0 : response.statusCode();
    }

    public int length() {
        return response == null ? 0 : response.body().length();
    }

    public String payloadDisplay() {
        if (payloads.size() == 1) return payloads.get(0);
        return String.join(" | ", payloads);
    }

    public String matchedDisplay() {
        if (matchedLabels.isEmpty()) return "";
        return String.join(", ", matchedLabels);
    }
}
