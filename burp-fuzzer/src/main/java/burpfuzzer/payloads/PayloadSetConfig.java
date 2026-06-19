package burpfuzzer.payloads;

public class PayloadSetConfig {
    public enum Type { SIMPLE_LIST, FILE, NUMBERS, BRUTE_FORCE, HEX }

    public Type type = Type.SIMPLE_LIST;

    // SIMPLE_LIST
    public String list = "";

    // FILE
    public String filePath = "";

    // NUMBERS
    public double from = 0;
    public double to = 100;
    public double step = 1;
    public String numberFormat = "%d"; // or "%.2f"

    // BRUTE_FORCE
    public String alphabet = "abcdefghijklmnopqrstuvwxyz";
    public int minLen = 1;
    public int maxLen = 3;

    // HEX (random hex strings)
    public int hexLength = 8;
    public int hexCount = 100;

    public PayloadGenerator build() {
        return switch (type) {
            case SIMPLE_LIST -> new SimpleListGenerator(list);
            case FILE -> new FileGenerator(filePath);
            case NUMBERS -> new NumbersGenerator(from, to, step, numberFormat);
            case BRUTE_FORCE -> new BruteForceGenerator(alphabet, minLen, maxLen);
            case HEX -> new HexGenerator(hexLength, hexCount);
        };
    }

    public String describe() {
        return switch (type) {
            case SIMPLE_LIST -> "Simple list (" + countLines(list) + " items)";
            case FILE -> "File: " + (filePath.isEmpty() ? "(none)" : filePath);
            case NUMBERS -> "Numbers " + from + " → " + to + " step " + step;
            case BRUTE_FORCE -> "Brute force [" + alphabet + "] len " + minLen + "-" + maxLen;
            case HEX -> "Hex (" + hexCount + " x " + hexLength + " chars)";
        };
    }

    private static int countLines(String s) {
        if (s == null || s.isEmpty()) return 0;
        int n = 0;
        for (String line : s.split("\\r?\\n")) if (!line.isEmpty()) n++;
        return n;
    }
}
