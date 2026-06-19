package burpfuzzer.ui;

import burpfuzzer.payloads.PayloadSetConfig;

import javax.swing.*;
import java.awt.*;
import java.util.ArrayList;
import java.util.List;

public class PayloadsPanel extends JPanel {
    private final JComboBox<Integer> setSelector = new JComboBox<>();
    private final CardLayout cards = new CardLayout();
    private final JPanel editorHolder = new JPanel(cards);
    private final List<PayloadSetEditor> editors = new ArrayList<>();
    private final JLabel countLabel = new JLabel(" ");
    private final JTextField originalField = new JTextField();
    private List<String> positionContents = new ArrayList<>();

    public PayloadsPanel() {
        super(new BorderLayout());

        JPanel top = new JPanel(new GridBagLayout());
        GridBagConstraints c = new GridBagConstraints();
        c.insets = new Insets(4, 6, 4, 6);
        c.anchor = GridBagConstraints.WEST;

        c.gridx = 0; c.gridy = 0;
        top.add(new JLabel("Payload set:"), c);
        c.gridx = 1; top.add(setSelector, c);
        c.gridx = 2; top.add(countLabel, c);

        c.gridx = 0; c.gridy = 1;
        top.add(new JLabel("Original value:"), c);
        c.gridx = 1; c.gridwidth = 2; c.fill = GridBagConstraints.HORIZONTAL; c.weightx = 1;
        originalField.setEditable(false);
        originalField.setFont(new Font(Font.MONOSPACED, Font.PLAIN, 12));
        top.add(originalField, c);

        add(top, BorderLayout.NORTH);
        add(editorHolder, BorderLayout.CENTER);

        setSelector.addActionListener(e -> {
            Object sel = setSelector.getSelectedItem();
            if (sel instanceof Integer i) {
                cards.show(editorHolder, "set-" + i);
                updateOriginalField(i - 1);
            }
        });

        setNumberOfSets(1);
    }

    public void setPositionContents(List<String> contents) {
        this.positionContents = new ArrayList<>(contents);
        setNumberOfSets(Math.max(1, contents.size()));
        int selIdx = Math.max(0, setSelector.getSelectedIndex());
        updateOriginalField(selIdx);
    }

    private void updateOriginalField(int idx) {
        if (idx < 0 || idx >= positionContents.size()) {
            originalField.setText("(no position selected — add §…§ around a value in the Positions tab)");
        } else {
            originalField.setText(positionContents.get(idx));
            originalField.setCaretPosition(0);
        }
    }

    public void setNumberOfSets(int n) {
        if (n < 1) n = 1;
        while (editors.size() < n) {
            int idx = editors.size();
            PayloadSetEditor ed = new PayloadSetEditor();
            editors.add(ed);
            editorHolder.add(ed, "set-" + (idx + 1));
        }
        while (editors.size() > n) {
            int idx = editors.size() - 1;
            editorHolder.remove(editors.remove(idx));
        }
        Object prev = setSelector.getSelectedItem();
        setSelector.removeAllItems();
        for (int i = 1; i <= n; i++) setSelector.addItem(i);
        if (prev instanceof Integer p && p >= 1 && p <= n) setSelector.setSelectedItem(p);
        countLabel.setText("  (" + n + " set" + (n == 1 ? "" : "s") + ")");
    }

    public List<PayloadSetConfig> getConfigs() {
        List<PayloadSetConfig> out = new ArrayList<>();
        for (PayloadSetEditor ed : editors) out.add(ed.snapshot());
        return out;
    }
}
