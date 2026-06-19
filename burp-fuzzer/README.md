# Burp Fuzzer

A Burp Suite extension that re-implements an Intruder-style fuzzer, built on the
Montoya API. Built for CTF use.

## Features

- **Send to Fuzzer** right-click action on any request (Proxy history, Repeater,
  etc.). Adds a new tab inside the **Fuzzer** suite tab.
- Four attack types: **Sniper**, **Battering ram**, **Pitchfork**, **Cluster bomb**.
- **Auto §** — heuristically marks URL query, form, JSON and cookie values as
  payload positions. Add/clear markers manually with the **Add §** / **Clear §**
  buttons (or wrap a selection with `Cmd+J`).
- Per-position payload sets, each one configurable as:
  - **Simple list** (paste, load from file)
  - **File** (streamed line-by-line)
  - **Numbers** (`from`, `to`, `step`, printf-style `format`)
  - **Brute force** (alphabet + min/max length)
  - **Hex** (random hex strings)
- **Options**: thread count, inter-request delay, URL-encode payloads, and
  regex-based **Match rules** that flag interesting responses. An "Add common"
  shortcut seeds `flag{...}`, errors, stack traces, and non-404 responses.
- A floating **Results** window with:
  - Sortable table (`#`, payload, status, length, time, matched labels)
  - Live filters by status code, payload regex, response regex, or
    "Only flagged"
  - Full Burp request/response editors so the inspector view from your screenshot
    is one click away
  - Stop button

## Build

Requires JDK 17+ and Gradle (or use the wrapper if you add one).

```sh
cd burp-fuzzer
gradle jar
# → build/libs/burp-fuzzer-1.0.0.jar
```

## Load into Burp

1. Burp → **Extensions** → **Installed** → **Add**.
2. Type: **Java**.
3. Pick the jar from `build/libs/`.
4. A new top-level tab named **Fuzzer** appears.

## Workflow

1. In Proxy history (or Repeater), right-click a request → **Send to Fuzzer**.
2. In the new tab:
   - The target host/port/HTTPS are pre-filled.
   - The request appears in the **Positions** sub-tab.
   - Click **Auto §** to auto-mark parameters, or select the value you want to
     fuzz and click **Add §**.
3. Switch to **Payloads**. The number of payload-set slots tracks the number of
   `§…§` positions. Pick a generator type and fill it in. (Sniper and Battering
   ram only use set 1.)
4. (Optional) **Options** — set threads, a per-request delay, URL-encoding, and
   any match rules.
5. Click **Start attack**. The Results window opens and streams rows as the
   requests come back. Click any row to see its full request and response in
   the bottom panes.

## File layout

```
src/main/java/burpfuzzer/
  BurpFuzzerExtension.java          # entry point + context menu
  attack/
    AttackConfig.java               # all attack params
    AttackEngine.java               # threading, substitution, send loop
    AttackResult.java
    AttackType.java                 # Sniper / Battering ram / Pitchfork / Cluster bomb
    MatchRule.java
    Position.java
  payloads/
    PayloadGenerator.java
    PayloadSetConfig.java
    SimpleListGenerator.java
    FileGenerator.java
    NumbersGenerator.java
    BruteForceGenerator.java
    HexGenerator.java
  ui/
    FuzzerSuiteTab.java             # holds multiple FuzzerTabs
    FuzzerTab.java                  # one attack config (target + sub-tabs)
    PositionsPanel.java             # request editor + Add/Clear/Auto §
    PayloadsPanel.java              # per-set selector
    PayloadSetEditor.java           # one generator's UI
    OptionsPanel.java               # threads, delay, match rules
    ResultsWindow.java              # floating results JFrame
```
