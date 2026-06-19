package burpfuzzer.ui;

import burp.api.montoya.MontoyaApi;

import javax.swing.*;
import java.awt.*;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.util.concurrent.atomic.AtomicInteger;

public class FuzzerSuiteTab extends JPanel {
    private final MontoyaApi api;
    private final JTabbedPane tabs = new JTabbedPane();
    private final AtomicInteger counter = new AtomicInteger(1);

    public FuzzerSuiteTab(MontoyaApi api) {
        super(new BorderLayout());
        this.api = api;
        add(tabs, BorderLayout.CENTER);

        JButton newTab = new JButton("+");
        newTab.setToolTipText("New empty fuzzer tab");
        newTab.addActionListener(e -> addTab(new FuzzerTab(api, null)));

        // Use trailing tab component if available
        tabs.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent e) {
                if (SwingUtilities.isMiddleMouseButton(e)) {
                    int idx = tabs.indexAtLocation(e.getX(), e.getY());
                    if (idx >= 0) tabs.removeTabAt(idx);
                }
            }
        });

        JPanel north = new JPanel(new FlowLayout(FlowLayout.LEFT));
        north.add(newTab);
        north.add(new JLabel("(middle-click a tab to close it)"));
        add(north, BorderLayout.NORTH);
    }

    public void addTab(FuzzerTab tab) {
        SwingUtilities.invokeLater(() -> {
            String title = String.valueOf(counter.getAndIncrement());
            tabs.addTab(title, tab);
            tabs.setSelectedComponent(tab);
        });
    }
}
