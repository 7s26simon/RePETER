package burpfuzzer.attack;

public enum AttackType {
    SNIPER("Sniper"),
    BATTERING_RAM("Battering ram"),
    PITCHFORK("Pitchfork"),
    CLUSTER_BOMB("Cluster bomb");

    private final String label;

    AttackType(String label) {
        this.label = label;
    }

    @Override
    public String toString() {
        return label;
    }
}
