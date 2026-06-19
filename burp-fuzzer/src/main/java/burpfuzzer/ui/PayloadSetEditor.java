package burpfuzzer.ui;

import burpfuzzer.payloads.PayloadSetConfig;

import javax.swing.*;
import java.awt.*;
import java.nio.file.Files;

public class PayloadSetEditor extends JPanel {
    private final JComboBox<PayloadSetConfig.Type> typeBox = new JComboBox<>(PayloadSetConfig.Type.values());
    private final CardLayout cards = new CardLayout();
    private final JPanel cardHolder = new JPanel(cards);

    // SIMPLE_LIST
    private final JTextArea listArea = new JTextArea(15, 40);

    // FILE
    private final JTextField fileField = new JTextField(40);

    // NUMBERS
    private final JTextField fromField = new JTextField("0", 8);
    private final JTextField toField = new JTextField("100", 8);
    private final JTextField stepField = new JTextField("1", 6);
    private final JTextField fmtField = new JTextField("%d", 8);

    // BRUTE_FORCE
    private final JTextField alphabetField = new JTextField("abcdefghijklmnopqrstuvwxyz", 32);
    private final JSpinner minSpinner = new JSpinner(new SpinnerNumberModel(1, 1, 32, 1));
    private final JSpinner maxSpinner = new JSpinner(new SpinnerNumberModel(3, 1, 32, 1));

    // HEX
    private final JSpinner hexLenSpinner = new JSpinner(new SpinnerNumberModel(8, 1, 1024, 1));
    private final JSpinner hexCountSpinner = new JSpinner(new SpinnerNumberModel(100, 1, 1_000_000, 100));

    public PayloadSetEditor() {
        super(new BorderLayout());

        JPanel top = new JPanel(new FlowLayout(FlowLayout.LEFT));
        top.add(new JLabel("Payload type:"));
        top.add(typeBox);
        add(top, BorderLayout.NORTH);

        cardHolder.add(buildSimpleListPanel(), "SIMPLE_LIST");
        cardHolder.add(buildFilePanel(), "FILE");
        cardHolder.add(buildNumbersPanel(), "NUMBERS");
        cardHolder.add(buildBruteForcePanel(), "BRUTE_FORCE");
        cardHolder.add(buildHexPanel(), "HEX");
        add(cardHolder, BorderLayout.CENTER);

        typeBox.addActionListener(e -> cards.show(cardHolder,
            ((PayloadSetConfig.Type) typeBox.getSelectedItem()).name()));
    }

    private JPanel buildSimpleListPanel() {
        JPanel p = new JPanel(new BorderLayout());
        listArea.setFont(new Font(Font.MONOSPACED, Font.PLAIN, 12));
        JPanel left = new JPanel(new GridLayout(0, 1, 2, 2));
        JButton paste = new JButton("Paste");
        paste.addActionListener(e -> {
            try {
                String s = (String) Toolkit.getDefaultToolkit().getSystemClipboard()
                    .getData(java.awt.datatransfer.DataFlavor.stringFlavor);
                if (s != null) {
                    String existing = listArea.getText();
                    listArea.setText(existing + (existing.isEmpty() || existing.endsWith("\n") ? "" : "\n") + s);
                }
            } catch (Exception ex) {}
        });
        JButton load = new JButton("Load…");
        load.addActionListener(e -> {
            JFileChooser fc = new JFileChooser();
            if (fc.showOpenDialog(this) == JFileChooser.APPROVE_OPTION) {
                try {
                    String content = Files.readString(fc.getSelectedFile().toPath());
                    String existing = listArea.getText();
                    listArea.setText(existing + (existing.isEmpty() || existing.endsWith("\n") ? "" : "\n") + content);
                } catch (Exception ex) {
                    JOptionPane.showMessageDialog(this, "Failed: " + ex.getMessage());
                }
            }
        });
        JButton clear = new JButton("Clear");
        clear.addActionListener(e -> listArea.setText(""));
        left.add(paste); left.add(load); left.add(clear);

        JPanel west = new JPanel(new BorderLayout());
        west.add(left, BorderLayout.NORTH);

        p.add(west, BorderLayout.WEST);
        p.add(new JScrollPane(listArea), BorderLayout.CENTER);
        return p;
    }

    private JPanel buildFilePanel() {
        JPanel p = new JPanel(new FlowLayout(FlowLayout.LEFT));
        p.add(new JLabel("File path:"));
        p.add(fileField);
        JButton browse = new JButton("Browse…");
        browse.addActionListener(e -> {
            JFileChooser fc = new JFileChooser();
            if (fc.showOpenDialog(this) == JFileChooser.APPROVE_OPTION) {
                fileField.setText(fc.getSelectedFile().getAbsolutePath());
            }
        });
        p.add(browse);
        return p;
    }

    private JPanel buildNumbersPanel() {
        JPanel p = new JPanel(new FlowLayout(FlowLayout.LEFT));
        p.add(new JLabel("From:")); p.add(fromField);
        p.add(new JLabel("To:")); p.add(toField);
        p.add(new JLabel("Step:")); p.add(stepField);
        p.add(new JLabel("Format:")); p.add(fmtField);
        p.add(new JLabel("(e.g. %d, %04d, %.2f, %x)"));
        return p;
    }

    private JPanel buildBruteForcePanel() {
        JPanel p = new JPanel(new FlowLayout(FlowLayout.LEFT));
        p.add(new JLabel("Alphabet:")); p.add(alphabetField);
        p.add(new JLabel("Min len:")); p.add(minSpinner);
        p.add(new JLabel("Max len:")); p.add(maxSpinner);
        return p;
    }

    private JPanel buildHexPanel() {
        JPanel p = new JPanel(new FlowLayout(FlowLayout.LEFT));
        p.add(new JLabel("Length (chars):")); p.add(hexLenSpinner);
        p.add(new JLabel("Count:")); p.add(hexCountSpinner);
        return p;
    }

    public PayloadSetConfig snapshot() {
        PayloadSetConfig c = new PayloadSetConfig();
        c.type = (PayloadSetConfig.Type) typeBox.getSelectedItem();
        c.list = listArea.getText();
        c.filePath = fileField.getText().trim();
        try { c.from = Double.parseDouble(fromField.getText().trim()); } catch (Exception e) {}
        try { c.to = Double.parseDouble(toField.getText().trim()); } catch (Exception e) {}
        try { c.step = Double.parseDouble(stepField.getText().trim()); } catch (Exception e) {}
        c.numberFormat = fmtField.getText().trim();
        c.alphabet = alphabetField.getText();
        c.minLen = (int) minSpinner.getValue();
        c.maxLen = (int) maxSpinner.getValue();
        c.hexLength = (int) hexLenSpinner.getValue();
        c.hexCount = (int) hexCountSpinner.getValue();
        return c;
    }
}
