package com.kelompok2.peerlink.ui;

import javax.swing.*;
import javax.swing.border.TitledBorder;
import java.awt.*;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;

/**
 * MainPanel — panel utama berisi daftar file, daftar peer, log, dan search bar.
 *
 * BUG-10 FIX: ActionListener duplikat di constructor dihapus.
 *             Semua event handling ada di MainFrame.
 */
public class MainPanel extends JPanel {

    // =========================
    // VS Code Theme
    // =========================

    private static final Color BG     = new Color(30, 30, 30);
    private static final Color PANEL  = new Color(37, 37, 38);
    private static final Color BORDER = new Color(60, 60, 60);
    private static final Color BUTTON = new Color(14, 99, 156);
    private static final Color TEXT   = new Color(212, 212, 212);

    private static final Font UI_FONT    = new Font("Segoe UI", Font.PLAIN, 14);
    private static final Font TITLE_FONT = new Font("Segoe UI", Font.BOLD, 14);

    private static final DateTimeFormatter TIME_FORMAT =
            DateTimeFormatter.ofPattern("HH:mm:ss");

    // =========================
    // Komponen
    // =========================

    private final DefaultListModel<String> sharedFilesModel;
    private final JList<String> sharedFilesList;

    private final DefaultListModel<String> peersModel;
    private final JList<String> peersList;

    private final JProgressBar progressBar;
    private final JTextArea logArea;

    private final JTextField searchField;
    private final JButton searchButton;
    private final JLabel statusLabel;

    // =========================
    // CONSTRUCTOR
    // =========================

    public MainPanel() {

        setLayout(new BorderLayout(10, 10));
        setBackground(BG);
        setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));

        // =========================
        // SEARCH PANEL
        // =========================

        JPanel searchPanel = new JPanel(new BorderLayout(8, 8));
        searchPanel.setBackground(BG);

        JLabel searchLabel = new JLabel("🔍 Search File");
        searchLabel.setForeground(TEXT);
        searchLabel.setFont(TITLE_FONT);

        searchField = new JTextField();
        searchField.setBackground(PANEL);
        searchField.setForeground(TEXT);
        searchField.setCaretColor(Color.WHITE);
        searchField.setFont(UI_FONT);

        searchButton = new JButton("SEARCH");
        searchButton.setBackground(BUTTON);
        searchButton.setForeground(Color.WHITE);
        searchButton.setFont(TITLE_FONT);
        searchButton.setFocusPainted(false);
        searchButton.setCursor(new Cursor(Cursor.HAND_CURSOR));

        searchPanel.add(searchLabel, BorderLayout.WEST);
        searchPanel.add(searchField, BorderLayout.CENTER);
        searchPanel.add(searchButton, BorderLayout.EAST);

        add(searchPanel, BorderLayout.NORTH);

        // =========================
        // SHARED FILES (kiri)
        // =========================

        sharedFilesModel = new DefaultListModel<>();
        sharedFilesList  = new JList<>(sharedFilesModel);

        sharedFilesList.setBackground(PANEL);
        sharedFilesList.setForeground(TEXT);
        sharedFilesList.setSelectionBackground(BUTTON);
        sharedFilesList.setSelectionForeground(Color.WHITE);
        sharedFilesList.setFont(UI_FONT);

        JPanel leftPanel = new JPanel(new BorderLayout());
        leftPanel.setBackground(PANEL);

        TitledBorder leftBorder = BorderFactory.createTitledBorder(
                BorderFactory.createLineBorder(BORDER),
                "📂 Shared Files"
        );
        leftBorder.setTitleColor(TEXT);
        leftPanel.setBorder(leftBorder);
        leftPanel.add(new JScrollPane(sharedFilesList));

        // =========================
        // ONLINE PEERS (kanan)
        // =========================

        peersModel = new DefaultListModel<>();
        peersList  = new JList<>(peersModel);

        peersList.setBackground(PANEL);
        peersList.setForeground(TEXT);
        peersList.setSelectionBackground(BUTTON);
        peersList.setSelectionForeground(Color.WHITE);
        peersList.setFont(UI_FONT);

        JPanel rightPanel = new JPanel(new BorderLayout());
        rightPanel.setBackground(PANEL);

        TitledBorder rightBorder = BorderFactory.createTitledBorder(
                BorderFactory.createLineBorder(BORDER),
                "🌐 Online Peers"
        );
        rightBorder.setTitleColor(TEXT);
        rightPanel.setBorder(rightBorder);
        rightPanel.add(new JScrollPane(peersList));

        // =========================
        // SPLIT PANE
        // =========================

        JSplitPane splitPane = new JSplitPane(
                JSplitPane.HORIZONTAL_SPLIT,
                leftPanel,
                rightPanel
        );
        splitPane.setResizeWeight(0.5);
        splitPane.setDividerSize(5);

        add(splitPane, BorderLayout.CENTER);

        // =========================
        // BOTTOM PANEL
        // =========================

        progressBar = new JProgressBar(0, 100);
        progressBar.setStringPainted(true);
        progressBar.setString("Idle");

        logArea = new JTextArea(6, 20);
        logArea.setEditable(false);
        logArea.setBackground(new Color(24, 24, 24));
        logArea.setForeground(TEXT);
        logArea.setCaretColor(Color.WHITE);
        logArea.setFont(new Font("Consolas", Font.PLAIN, 13));

        JPanel bottomPanel = new JPanel(new BorderLayout());
        bottomPanel.setBackground(BG);
        bottomPanel.add(progressBar, BorderLayout.NORTH);
        bottomPanel.add(new JScrollPane(logArea), BorderLayout.CENTER);

        statusLabel = new JLabel("🔴 Disconnected");
        statusLabel.setForeground(Color.RED);
        statusLabel.setFont(new Font("Segoe UI", Font.BOLD, 13));
        bottomPanel.add(statusLabel, BorderLayout.SOUTH);

        add(bottomPanel, BorderLayout.SOUTH);

        // BUG-10 FIX: ActionListener duplikat DIHAPUS dari sini.
        // Semua event handling dilakukan di MainFrame.java.

        log("PeerLink started. Selamat datang!");
    }

    // =========================
    // PUBLIC METHODS — FILE LIST
    // =========================

    public void addSharedFile(String fileName) {
        if (!sharedFilesModel.contains(fileName)) {
            sharedFilesModel.addElement(fileName);
        }
    }

    public DefaultListModel<String> getSharedFilesModel() {
        return sharedFilesModel;
    }

    public JList<String> getSharedFilesList() {
        return sharedFilesList;
    }

    public String getSelectedSharedFile() {
        return sharedFilesList.getSelectedValue();
    }

    public void selectSharedFile(int index) {
        if (index >= 0 && index < sharedFilesModel.size()) {
            sharedFilesList.setSelectedIndex(index);
            sharedFilesList.ensureIndexIsVisible(index);
        }
    }

    public void clearSelection() {
        sharedFilesList.clearSelection();
    }

    // =========================
    // PUBLIC METHODS — PEER LIST
    // =========================

    /** BUG-6 FIX: expose peersList agar MainFrame bisa pasang ListSelectionListener */
    public JList<String> getPeersList() {
        return peersList;
    }

    public void addPeer(String peer) {
        if (!peersModel.contains(peer)) {
            peersModel.addElement(peer);
        }
    }

    public void setPeers(String[] peers) {
        peersModel.clear();
        for (String peer : peers) {
            if (!peer.isBlank()) {
                peersModel.addElement(peer);
            }
        }
    }

    public void clearPeers() {
        peersModel.clear();
    }

    /** Jumlah peer yang sedang online */
    public int getPeersCount() {
        return peersModel.size();
    }

    // =========================
    // PUBLIC METHODS — STATUS & LOG
    // =========================

    public void setConnectionStatus(boolean connected) {
        if (connected) {
            statusLabel.setText("🟢 Connected");
            statusLabel.setForeground(new Color(0, 220, 0));
        } else {
            statusLabel.setText("🔴 Disconnected");
            statusLabel.setForeground(Color.RED);
        }
    }

    public void setProgress(int value) {
        progressBar.setValue(value);
        progressBar.setString(value == 100 ? "Done!" : (value == 0 ? "Idle" : value + "%"));
    }

    public void log(String text) {
        String time = LocalTime.now().format(TIME_FORMAT);
        logArea.append("[" + time + "] " + text + "\n");
        // Auto-scroll ke bawah
        logArea.setCaretPosition(logArea.getDocument().getLength());
    }

    // =========================
    // PUBLIC METHODS — SEARCH
    // =========================

    public JTextField getSearchField() {
        return searchField;
    }

    public JButton getSearchButton() {
        return searchButton;
    }
}