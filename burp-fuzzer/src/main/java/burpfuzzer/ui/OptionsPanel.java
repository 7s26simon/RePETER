package burpfuzzer.ui;

import burpfuzzer.attack.MatchRule;

import javax.swing.*;
import javax.swing.table.AbstractTableModel;
import java.awt.*;
import java.util.ArrayList;
import java.util.List;

public class OptionsPanel extends JPanel {
    private final JSpinner threadsSpinner = new JSpinner(new SpinnerNumberModel(10, 1, 200, 1));
    private final JSpinner delaySpinner = new JSpinner(new SpinnerNumberModel(0, 0, 60_000, 50));
    private final JCheckBox urlEncodeBox = new JCheckBox("URL-encode payloads", false);

    private final MatchRulesModel rulesModel = new MatchRulesModel();
    private final JTable rulesTable = new JTable(rulesModel);

    public OptionsPanel() {
        super(new BorderLayout());

        JPanel top = new JPanel(new GridBagLayout());
        GridBagConstraints c = new GridBagConstraints();
        c.insets = new Insets(4, 6, 4, 6);
        c.anchor = GridBagConstraints.WEST;

        c.gridx = 0; c.gridy = 0;
        top.add(new JLabel("Threads:"), c);
        c.gridx = 1; top.add(threadsSpinner, c);
        c.gridx = 2; top.add(new JLabel("Delay between requests (ms):"), c);
        c.gridx = 3; top.add(delaySpinner, c);
        c.gridx = 4; top.add(urlEncodeBox, c);
        add(top, BorderLayout.NORTH);

        JPanel rulesPanel = new JPanel(new BorderLayout());
        rulesPanel.setBorder(BorderFactory.createTitledBorder(
            "Match rules — flag responses (regex against full response text)"));

        JPanel ruleButtons = new JPanel(new FlowLayout(FlowLayout.LEFT));
        JButton addRule = new JButton("Add rule");
        addRule.addActionListener(e -> rulesModel.add(new RuleRow("Match", "", false)));
        JButton removeRule = new JButton("Remove");
        removeRule.addActionListener(e -> {
            int r = rulesTable.getSelectedRow();
            if (r >= 0) rulesModel.remove(r);
        });
        JButton addCommon = new JButton("Add common");
        addCommon.addActionListener(e -> {
            rulesModel.add(new RuleRow("flag",        "flag\\{[^}]+\\}",       false));
            rulesModel.add(new RuleRow("error",       "(?i)error|exception",   false));
            rulesModel.add(new RuleRow("stacktrace",  "at [\\w.$]+\\([^)]+\\)", false));
            rulesModel.add(new RuleRow("not 404",     "^HTTP/[12](?:\\.\\d)?\\s+404", true));
        });

        ruleButtons.add(addRule);
        ruleButtons.add(removeRule);
        ruleButtons.add(addCommon);
        rulesPanel.add(ruleButtons, BorderLayout.NORTH);
        rulesPanel.add(new JScrollPane(rulesTable), BorderLayout.CENTER);

        add(rulesPanel, BorderLayout.CENTER);
    }

    public int threads() { return (int) threadsSpinner.getValue(); }
    public int requestDelayMs() { return (int) delaySpinner.getValue(); }
    public boolean urlEncodePayloads() { return urlEncodeBox.isSelected(); }

    public List<MatchRule> matchRules() {
        List<MatchRule> out = new ArrayList<>();
        for (RuleRow r : rulesModel.rows) {
            if (r.regex == null || r.regex.isEmpty()) continue;
            try {
                out.add(new MatchRule(r.label.isEmpty() ? r.regex : r.label, r.regex, r.negate));
            } catch (Exception ignored) {}
        }
        return out;
    }

    private static class RuleRow {
        String label;
        String regex;
        boolean negate;
        RuleRow(String l, String r, boolean n) { label = l; regex = r; negate = n; }
    }

    private static class MatchRulesModel extends AbstractTableModel {
        final List<RuleRow> rows = new ArrayList<>();
        final String[] cols = {"Label", "Regex", "Negate (mark when NOT matched)"};

        void add(RuleRow r) { rows.add(r); fireTableRowsInserted(rows.size() - 1, rows.size() - 1); }
        void remove(int i) { rows.remove(i); fireTableRowsDeleted(i, i); }

        @Override public int getRowCount() { return rows.size(); }
        @Override public int getColumnCount() { return cols.length; }
        @Override public String getColumnName(int c) { return cols[c]; }
        @Override public Class<?> getColumnClass(int c) { return c == 2 ? Boolean.class : String.class; }
        @Override public boolean isCellEditable(int r, int c) { return true; }

        @Override
        public Object getValueAt(int r, int c) {
            RuleRow row = rows.get(r);
            return switch (c) {
                case 0 -> row.label;
                case 1 -> row.regex;
                case 2 -> row.negate;
                default -> null;
            };
        }

        @Override
        public void setValueAt(Object v, int r, int c) {
            RuleRow row = rows.get(r);
            switch (c) {
                case 0 -> row.label = (String) v;
                case 1 -> row.regex = (String) v;
                case 2 -> row.negate = (Boolean) v;
            }
        }
    }
}
