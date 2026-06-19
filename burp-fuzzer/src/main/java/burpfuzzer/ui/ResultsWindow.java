package burpfuzzer.ui;

import burp.api.montoya.MontoyaApi;
import burp.api.montoya.ui.editor.HttpRequestEditor;
import burp.api.montoya.ui.editor.HttpResponseEditor;
import burpfuzzer.attack.AttackEngine;
import burpfuzzer.attack.AttackResult;

import javax.swing.*;
import javax.swing.table.AbstractTableModel;
import javax.swing.table.TableRowSorter;
import java.awt.*;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.atomic.AtomicLong;
import java.util.regex.Pattern;

public class ResultsWindow extends JFrame {
    private final MontoyaApi api;
    private final ResultsTableModel model = new ResultsTableModel();
    private final JTable table = new JTable(model);
    private final TableRowSorter<ResultsTableModel> sorter = new TableRowSorter<>(model);

    private final HttpRequestEditor requestEditor;
    private final HttpResponseEditor responseEditor;

    private final JLabel progressLabel = new JLabel("0 / ?");
    private final JButton stopButton = new JButton("Stop");

    private final JTextField statusFilter = new JTextField(8);
    private final JTextField payloadFilter = new JTextField(15);
    private final JTextField responseFilter = new JTextField(15);
    private final JCheckBox onlyMatches = new JCheckBox("Only flagged");

    private final AtomicLong total = new AtomicLong(-1);
    private AttackEngine engine;

    public ResultsWindow(MontoyaApi api, String title) {
        super(title);
        this.api = api;
        this.requestEditor = api.userInterface().createHttpRequestEditor();
        this.responseEditor = api.userInterface().createHttpResponseEditor();

        setDefaultCloseOperation(DISPOSE_ON_CLOSE);
        setSize(1200, 750);
        setLocationByPlatform(true);

        table.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        table.setAutoCreateRowSorter(false);
        table.setRowSorter(sorter);
        table.setFont(new Font(Font.MONOSPACED, Font.PLAIN, 12));
        table.getSelectionModel().addListSelectionListener(e -> {
            if (e.getValueIsAdjusting()) return;
            int viewRow = table.getSelectedRow();
            if (viewRow < 0) return;
            int modelRow = table.convertRowIndexToModel(viewRow);
            AttackResult r = model.rows.get(modelRow);
            if (r.request != null) requestEditor.setRequest(r.request);
            if (r.response != null) responseEditor.setResponse(r.response);
        });

        JSplitPane viewers = new JSplitPane(JSplitPane.HORIZONTAL_SPLIT,
            requestEditor.uiComponent(), responseEditor.uiComponent());
        viewers.setResizeWeight(0.5);
        viewers.setDividerLocation(580);

        JSplitPane main = new JSplitPane(JSplitPane.VERTICAL_SPLIT,
            new JScrollPane(table), viewers);
        main.setResizeWeight(0.45);
        main.setDividerLocation(280);

        add(buildToolbar(), BorderLayout.NORTH);
        add(main, BorderLayout.CENTER);
    }

    private JPanel buildToolbar() {
        JPanel p = new JPanel(new FlowLayout(FlowLayout.LEFT));
        p.add(progressLabel);
        p.add(stopButton);
        stopButton.addActionListener(e -> {
            if (engine != null) engine.stop();
            stopButton.setEnabled(false);
        });

        p.add(new JSeparator(SwingConstants.VERTICAL));
        p.add(new JLabel("Status:"));
        p.add(statusFilter);
        p.add(new JLabel("Payload regex:"));
        p.add(payloadFilter);
        p.add(new JLabel("Response regex:"));
        p.add(responseFilter);
        p.add(onlyMatches);

        Runnable apply = this::applyFilter;
        addLive(statusFilter, apply);
        addLive(payloadFilter, apply);
        addLive(responseFilter, apply);
        onlyMatches.addActionListener(e -> apply.run());
        return p;
    }

    private void addLive(JTextField f, Runnable r) {
        f.getDocument().addDocumentListener(new javax.swing.event.DocumentListener() {
            public void insertUpdate(javax.swing.event.DocumentEvent e) { r.run(); }
            public void removeUpdate(javax.swing.event.DocumentEvent e) { r.run(); }
            public void changedUpdate(javax.swing.event.DocumentEvent e) { r.run(); }
        });
    }

    private void applyFilter() {
        String statusStr = statusFilter.getText().trim();
        Pattern payloadP = compile(payloadFilter.getText());
        Pattern respP = compile(responseFilter.getText());
        boolean flagged = onlyMatches.isSelected();

        sorter.setRowFilter(new javax.swing.RowFilter<>() {
            @Override
            public boolean include(Entry<? extends ResultsTableModel, ? extends Integer> entry) {
                AttackResult r = model.rows.get(entry.getIdentifier());
                if (!statusStr.isEmpty()) {
                    try { if (r.status() != Integer.parseInt(statusStr)) return false; }
                    catch (NumberFormatException nfe) {}
                }
                if (payloadP != null && !payloadP.matcher(r.payloadDisplay()).find()) return false;
                if (respP != null) {
                    String body = r.response == null ? "" : r.response.toString();
                    if (!respP.matcher(body).find()) return false;
                }
                if (flagged && r.matchedLabels.isEmpty()) return false;
                return true;
            }
        });
    }

    private Pattern compile(String s) {
        if (s == null || s.isEmpty()) return null;
        try { return Pattern.compile(s); } catch (Exception e) { return null; }
    }

    public void setEngine(AttackEngine engine) {
        this.engine = engine;
    }

    public void setTotal(long t) {
        total.set(t);
        SwingUtilities.invokeLater(this::updateProgress);
    }

    public void addResult(AttackResult r) {
        SwingUtilities.invokeLater(() -> {
            model.add(r);
            updateProgress();
        });
    }

    public void markFeederDone() {
        SwingUtilities.invokeLater(() -> {
            stopButton.setText("Done");
            stopButton.setEnabled(false);
        });
    }

    public void log(String s) {
        api.logging().logToOutput(s);
    }

    private void updateProgress() {
        long t = total.get();
        progressLabel.setText(model.rows.size() + " / " + (t < 0 ? "?" : t));
    }

    private static class ResultsTableModel extends AbstractTableModel {
        final List<AttackResult> rows = new ArrayList<>();
        final String[] cols = {"#", "Payload", "Status", "Length", "Time (ms)", "Matched"};

        void add(AttackResult r) {
            rows.add(r);
            int i = rows.size() - 1;
            fireTableRowsInserted(i, i);
        }

        @Override public int getRowCount() { return rows.size(); }
        @Override public int getColumnCount() { return cols.length; }
        @Override public String getColumnName(int c) { return cols[c]; }

        @Override
        public Class<?> getColumnClass(int c) {
            return switch (c) {
                case 0, 2, 3, 4 -> Integer.class;
                default -> String.class;
            };
        }

        @Override
        public Object getValueAt(int r, int c) {
            AttackResult x = rows.get(r);
            return switch (c) {
                case 0 -> x.index;
                case 1 -> x.payloadDisplay();
                case 2 -> x.status();
                case 3 -> x.length();
                case 4 -> (int) x.durationMs;
                case 5 -> x.error != null ? "ERR: " + x.error : x.matchedDisplay();
                default -> "";
            };
        }
    }
}
