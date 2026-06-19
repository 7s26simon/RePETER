package burpfuzzer.ui;

import burp.api.montoya.MontoyaApi;
import burp.api.montoya.http.message.requests.HttpRequest;
import burpfuzzer.attack.AttackConfig;
import burpfuzzer.attack.AttackEngine;
import burpfuzzer.attack.AttackType;
import burpfuzzer.payloads.PayloadSetConfig;

import javax.swing.*;
import java.awt.*;
import java.util.ArrayList;
import java.util.List;

public class FuzzerTab extends JPanel {
    public static final char MARKER = '§'; // §

    private final MontoyaApi api;

    // Target
    private final JTextField hostField = new JTextField(30);
    private final JSpinner portSpinner = new JSpinner(new SpinnerNumberModel(443, 1, 65535, 1));
    private final JCheckBox tlsBox = new JCheckBox("HTTPS", true);

    private final JComboBox<AttackType> attackTypeBox = new JComboBox<>(AttackType.values());
    private final JTabbedPane subTabs = new JTabbedPane();

    private final PositionsPanel positionsPanel;
    private final PayloadsPanel payloadsPanel;
    private final OptionsPanel optionsPanel;

    public FuzzerTab(MontoyaApi api, HttpRequest seed) {
        super(new BorderLayout());
        this.api = api;

        positionsPanel = new PositionsPanel();
        payloadsPanel = new PayloadsPanel();
        optionsPanel = new OptionsPanel();

        // Top bar: target + attack type + start
        JPanel top = new JPanel(new GridBagLayout());
        GridBagConstraints c = new GridBagConstraints();
        c.insets = new Insets(3, 5, 3, 5);
        c.anchor = GridBagConstraints.WEST;

        c.gridx = 0; c.gridy = 0;
        top.add(new JLabel("Attack type:"), c);
        c.gridx = 1; top.add(attackTypeBox, c);
        c.gridx = 2; top.add(new JLabel("Host:"), c);
        c.gridx = 3; c.fill = GridBagConstraints.HORIZONTAL; c.weightx = 1;
        top.add(hostField, c);
        c.weightx = 0; c.fill = GridBagConstraints.NONE;
        c.gridx = 4; top.add(new JLabel("Port:"), c);
        c.gridx = 5; top.add(portSpinner, c);
        c.gridx = 6; top.add(tlsBox, c);
        c.gridx = 7;
        JButton startBtn = new JButton("Start attack");
        startBtn.setBackground(new Color(0xE6, 0x6D, 0x2C));
        startBtn.setForeground(Color.WHITE);
        startBtn.addActionListener(e -> startAttack());
        top.add(startBtn, c);

        add(top, BorderLayout.NORTH);

        subTabs.addTab("Positions", positionsPanel);
        subTabs.addTab("Payloads", payloadsPanel);
        subTabs.addTab("Options", optionsPanel);
        add(subTabs, BorderLayout.CENTER);

        positionsPanel.setOnPositionsChanged(payloadsPanel::setPositionContents);

        if (seed != null) loadFromRequest(seed);
    }

    private void loadFromRequest(HttpRequest req) {
        hostField.setText(req.httpService().host());
        portSpinner.setValue(req.httpService().port());
        tlsBox.setSelected(req.httpService().secure());
        positionsPanel.setRequest(req.toString());
        payloadsPanel.setPositionContents(positionsPanel.positionContents());
    }

    private void syncPayloadSets() {
        payloadsPanel.setPositionContents(positionsPanel.positionContents());
    }

    private void startAttack() {
        syncPayloadSets();

        String host = hostField.getText().trim();
        if (host.isEmpty()) {
            JOptionPane.showMessageDialog(this, "Set a target host first.");
            return;
        }
        int port = (int) portSpinner.getValue();
        boolean tls = tlsBox.isSelected();

        String template = positionsPanel.getRequestText();
        if (template.indexOf(MARKER) < 0) {
            JOptionPane.showMessageDialog(this, "No payload positions set. Use 'Add §' in the Positions tab.");
            return;
        }

        AttackType type = (AttackType) attackTypeBox.getSelectedItem();
        List<PayloadSetConfig> sets = new ArrayList<>(payloadsPanel.getConfigs());

        AttackConfig config = new AttackConfig(host, port, tls, type, template, sets,
            optionsPanel.threads(),
            optionsPanel.requestDelayMs(),
            optionsPanel.matchRules(),
            optionsPanel.urlEncodePayloads());

        ResultsWindow window = new ResultsWindow(api, "Fuzzer attack on " + host);
        AttackEngine engine = new AttackEngine(api, config, window);
        window.setEngine(engine);
        window.setVisible(true);
        engine.start();
    }
}
