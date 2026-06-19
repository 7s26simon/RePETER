package burpfuzzer;

import burp.api.montoya.BurpExtension;
import burp.api.montoya.MontoyaApi;
import burp.api.montoya.core.ToolType;
import burp.api.montoya.ui.contextmenu.ContextMenuEvent;
import burp.api.montoya.ui.contextmenu.ContextMenuItemsProvider;
import burpfuzzer.ui.FuzzerSuiteTab;
import burpfuzzer.ui.FuzzerTab;

import javax.swing.*;
import java.awt.*;
import java.util.List;

public class BurpFuzzerExtension implements BurpExtension {
    public static MontoyaApi api;
    private FuzzerSuiteTab suiteTab;

    @Override
    public void initialize(MontoyaApi api) {
        BurpFuzzerExtension.api = api;
        api.extension().setName("Fuzzer");

        suiteTab = new FuzzerSuiteTab(api);
        api.userInterface().registerSuiteTab("Fuzzer", suiteTab);

        api.userInterface().registerContextMenuItemsProvider(new ContextMenuItemsProvider() {
            @Override
            public List<Component> provideMenuItems(ContextMenuEvent event) {
                JMenuItem item = new JMenuItem("Send to Fuzzer");
                item.addActionListener(e -> {
                    event.messageEditorRequestResponse().ifPresentOrElse(
                        mer -> suiteTab.addTab(new FuzzerTab(api, mer.requestResponse().request())),
                        () -> {
                            if (!event.selectedRequestResponses().isEmpty()) {
                                suiteTab.addTab(new FuzzerTab(api,
                                    event.selectedRequestResponses().get(0).request()));
                            }
                        }
                    );
                });
                return List.of(item);
            }
        });

        // Default empty tab so the user can also paste a raw request
        suiteTab.addTab(new FuzzerTab(api, null));

        api.logging().logToOutput("Fuzzer loaded. Right-click a request -> 'Send to Fuzzer'.");
    }
}
