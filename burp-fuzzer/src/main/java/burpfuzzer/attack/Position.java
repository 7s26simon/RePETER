package burpfuzzer.attack;

public class Position {
    public final int markerStart;
    public final int markerEnd;
    public final String originalContent;

    public Position(int markerStart, int markerEnd, String originalContent) {
        this.markerStart = markerStart;
        this.markerEnd = markerEnd;
        this.originalContent = originalContent;
    }
}
