package burpfuzzer.attack;

import java.util.regex.Pattern;

public class MatchRule {
    public final String label;
    public final Pattern pattern;
    public final boolean negate;

    public MatchRule(String label, String regex, boolean negate) {
        this.label = label;
        this.pattern = Pattern.compile(regex);
        this.negate = negate;
    }

    public boolean matches(String haystack) {
        boolean found = pattern.matcher(haystack).find();
        return negate != found;
    }
}
