package burpfuzzer.ui;

import burpfuzzer.attack.AttackEngine;
import burpfuzzer.attack.Position;

import javax.swing.*;
import java.awt.*;
import java.awt.event.KeyAdapter;
import java.awt.event.KeyEvent;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public class PositionsPanel extends JPanel {
    private final JTextArea editor = new JTextArea(20, 100);
    private final JLabel statusLabel = new JLabel(" ");
    private Consumer<List<String>> onPositionsChanged = c -> {};

    public void setOnPositionsChanged(Consumer<List<String>> cb) {
        this.onPositionsChanged = cb == null ? c -> {} : cb;
    }

    public List<String> positionContents() {
        List<String> out = new ArrayList<>();
        for (Position p : AttackEngine.parsePositions(editor.getText())) out.add(p.originalContent);
        return out;
    }

    public PositionsPanel() {
        super(new BorderLayout());

        editor.setFont(new Font(Font.MONOSPACED, Font.PLAIN, 12));
        editor.setLineWrap(false);
        editor.getDocument().addDocumentListener(new javax.swing.event.DocumentListener() {
            public void insertUpdate(javax.swing.event.DocumentEvent e) { updateStatus(); }
            public void removeUpdate(javax.swing.event.DocumentEvent e) { updateStatus(); }
            public void changedUpdate(javax.swing.event.DocumentEvent e) { updateStatus(); }
        });

        JButton addBtn = new JButton("Add §");
        addBtn.setToolTipText("Wrap selection with § markers, or insert one at the cursor");
        addBtn.addActionListener(e -> addMarker());

        JButton clearBtn = new JButton("Clear §");
        clearBtn.addActionListener(e -> editor.setText(editor.getText().replace("§", "")));

        JButton autoBtn = new JButton("Auto §");
        autoBtn.setToolTipText("Heuristically mark URL query, form, JSON, and cookie values");
        autoBtn.addActionListener(e -> autoMark());

        editor.addKeyListener(new KeyAdapter() {
            @Override
            public void keyPressed(KeyEvent e) {
                if (e.isMetaDown() && e.getKeyCode() == KeyEvent.VK_J) addMarker();
            }
        });

        JPanel buttons = new JPanel(new FlowLayout(FlowLayout.LEFT));
        buttons.add(new JLabel("Positions"));
        buttons.add(addBtn);
        buttons.add(clearBtn);
        buttons.add(autoBtn);
        buttons.add(statusLabel);
        add(buttons, BorderLayout.NORTH);
        add(new JScrollPane(editor), BorderLayout.CENTER);
    }

    public String getRequestText() { return editor.getText(); }

    public void setRequest(String text) { editor.setText(text); editor.setCaretPosition(0); }

    public int countPositions() {
        return AttackEngine.parsePositions(editor.getText()).size();
    }

    private void updateStatus() {
        List<String> contents = positionContents();
        int n = contents.size();
        statusLabel.setText("  " + n + " payload position" + (n == 1 ? "" : "s"));
        onPositionsChanged.accept(contents);
    }

    private void addMarker() {
        int s = editor.getSelectionStart();
        int e = editor.getSelectionEnd();
        if (s == e) {
            editor.insert("§", s);
        } else {
            String sel = editor.getSelectedText();
            editor.replaceSelection("§" + sel + "§");
        }
    }

    public void autoMark() {
        String text = editor.getText();
        if (text.isEmpty()) return;

        // Clear existing markers first
        text = text.replace("§", "");

        StringBuilder out = new StringBuilder(text.length() + 32);
        int cursor = 0;

        // Split into request line/headers and body
        int bodyStart = indexOfBodyStart(text);
        String headers = bodyStart < 0 ? text : text.substring(0, bodyStart);
        String body = bodyStart < 0 ? "" : text.substring(bodyStart);

        // Mark URL query parameters in request line (first line)
        int firstNl = headers.indexOf('\n');
        String requestLine = firstNl < 0 ? headers : headers.substring(0, firstNl);
        String restHeaders = firstNl < 0 ? "" : headers.substring(firstNl);

        requestLine = markQueryParams(requestLine);

        // Mark cookie values
        restHeaders = markCookieValues(restHeaders);

        // Mark body
        String markedBody = body;
        if (!body.isEmpty()) {
            String trimmed = body.trim();
            if (trimmed.startsWith("{") || trimmed.startsWith("[")) {
                markedBody = markJsonStringValues(body);
            } else if (body.contains("=")) {
                markedBody = markFormBody(body);
            }
        }

        editor.setText(requestLine + restHeaders + markedBody);
        editor.setCaretPosition(0);
    }

    private static int indexOfBodyStart(String text) {
        int i = text.indexOf("\r\n\r\n");
        if (i >= 0) return i + 4;
        i = text.indexOf("\n\n");
        if (i >= 0) return i + 2;
        return -1;
    }

    private static String markQueryParams(String requestLine) {
        int q = requestLine.indexOf('?');
        if (q < 0) return requestLine;
        int sp = requestLine.indexOf(' ', q);
        if (sp < 0) sp = requestLine.length();
        String prefix = requestLine.substring(0, q + 1);
        String query = requestLine.substring(q + 1, sp);
        String suffix = requestLine.substring(sp);
        return prefix + markKvPairs(query, '&') + suffix;
    }

    private static String markCookieValues(String headers) {
        Pattern p = Pattern.compile("(?im)^(Cookie:\\s*)(.*)$");
        Matcher m = p.matcher(headers);
        StringBuilder sb = new StringBuilder();
        while (m.find()) {
            m.appendReplacement(sb, Matcher.quoteReplacement(m.group(1) + markKvPairs(m.group(2), ';')));
        }
        m.appendTail(sb);
        return sb.toString();
    }

    private static String markFormBody(String body) {
        return markKvPairs(body, '&');
    }

    private static String markKvPairs(String s, char sep) {
        StringBuilder sb = new StringBuilder();
        int i = 0;
        while (i < s.length()) {
            int j = s.indexOf(sep, i);
            if (j < 0) j = s.length();
            String token = s.substring(i, j);
            int eq = token.indexOf('=');
            if (eq >= 0) {
                String key = token.substring(0, eq);
                String val = token.substring(eq + 1);
                // strip surrounding whitespace for value position but preserve
                int leading = 0;
                while (leading < val.length() && val.charAt(leading) == ' ') leading++;
                String pre = val.substring(0, leading);
                String core = val.substring(leading);
                sb.append(key).append('=').append(pre);
                if (!core.isEmpty()) sb.append('§').append(core).append('§');
            } else {
                sb.append(token);
            }
            if (j < s.length()) sb.append(sep);
            i = j + 1;
        }
        return sb.toString();
    }

    private static String markJsonStringValues(String body) {
        // Mark scalar string values: "key": "value" → "key": "§value§"
        // Also mark numbers/booleans: "key": 42 → "key": §42§
        Pattern strVal = Pattern.compile("(\"[^\"\\\\]*(?:\\\\.[^\"\\\\]*)*\"\\s*:\\s*)\"((?:[^\"\\\\]|\\\\.)*)\"");
        Matcher m1 = strVal.matcher(body);
        StringBuilder sb = new StringBuilder();
        while (m1.find()) {
            m1.appendReplacement(sb, Matcher.quoteReplacement(m1.group(1) + "\"§" + m1.group(2) + "§\""));
        }
        m1.appendTail(sb);

        Pattern numVal = Pattern.compile("(\"[^\"\\\\]*(?:\\\\.[^\"\\\\]*)*\"\\s*:\\s*)(-?\\d+(?:\\.\\d+)?|true|false|null)");
        Matcher m2 = numVal.matcher(sb.toString());
        StringBuilder sb2 = new StringBuilder();
        while (m2.find()) {
            m2.appendReplacement(sb2, Matcher.quoteReplacement(m2.group(1) + "§" + m2.group(2) + "§"));
        }
        m2.appendTail(sb2);
        return sb2.toString();
    }
}
