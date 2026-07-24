package com.kelompok2.peerlink.ui;

import com.kelompok2.peerlink.file.FileManager;
import com.kelompok2.peerlink.model.SharedFile;
import com.kelompok2.peerlink.network.Message;
import com.kelompok2.peerlink.network.MessageType;
import com.kelompok2.peerlink.network.PeerClient;
import com.kelompok2.peerlink.file.FileSender;
import com.kelompok2.peerlink.file.FileReceiver;
import com.kelompok2.peerlink.service.SearchService;
import com.kelompok2.peerlink.service.DownloadService;

import javax.swing.*;
import java.awt.*;
import java.awt.image.BufferedImage;
import java.io.File;
import java.io.IOException;
import java.net.ServerSocket;
import java.net.InetAddress;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;

/**
 * MainFrame — jendela utama aplikasi PeerLink.
 *
 * BUG FIX yang diterapkan:
 * BUG-6: selectedPeerIP sekarang di-set saat user klik item di daftar peers
 * BUG-7: logika search lokal dan broadcast tidak lagi duplikat/tidak sinkron
 * BUG-8: FILE_LIST handler sekarang menambah file ke model TANPA menghapus file lokal sendiri
 * BUG-10: ActionListener duplikat di MainPanel dihapus, semua di-handle di sini
 */
public class MainFrame extends JFrame {

    // =========================
    // VS Code Theme
    // =========================

    private static final Color BG          = new Color(37, 37, 38);
    private static final Color TOOLBAR     = new Color(45, 45, 48);
    private static final Color BUTTON_HOVER = new Color(62, 62, 66);
    private static final Color TEXT        = Color.WHITE;

    // =========================
    // State
    // =========================

    // BUG-6 FIX: selectedPeerIP sekarang di-set saat klik peer di daftar
    private String selectedPeerIP = null;
    private int localFileReceiverPort = 6000;

    /**
     * Set nama file lokal yang dimiliki sendiri, agar tidak di-replace oleh FILE_LIST dari peer lain.
     * BUG-8 FIX: Kita track file lokal sendiri.
     */
    private final Set<String> mySharedFileNames = new HashSet<>();
    private final Map<String, String> fileOwnerPeers = new HashMap<>();

    // =========================
    // Komponen
    // =========================

    private final MainPanel mainPanel;
    private final PeerClient client;
    private final FileManager fileManager;
    private final FileSender fileSender;
    private final FileReceiver fileReceiver;

    // BUG-2/3 FIX: Service layer sekarang dipakai
    private final SearchService searchService;
    private final DownloadService downloadService;

    // =========================
    // CONSTRUCTOR
    // =========================

    public MainFrame() {

        // --- Inisialisasi objek ---
        mainPanel     = new MainPanel();
        client        = new PeerClient();
        fileManager   = new FileManager();
        fileSender    = new FileSender();
        fileReceiver  = new FileReceiver();
        localFileReceiverPort = findAvailablePort(6000);
        client.setFileReceiverPort(localFileReceiverPort);

        // BUG-2/3 FIX: inisialisasi service layer
        searchService  = new SearchService(client);
        downloadService = new DownloadService(client, fileManager);

        // Pasang listener pesan masuk
        client.setMessageListener(this::handleIncomingMessage);

        // Progress upload (FileSender)
        fileSender.setProgressListener(progress ->
                SwingUtilities.invokeLater(() -> mainPanel.setProgress(progress))
        );

        // Progress download (FileReceiver)
        fileReceiver.setProgressListener(progress ->
                SwingUtilities.invokeLater(() -> mainPanel.setProgress(progress))
        );
        fileReceiver.setFileDestinationResolver(this::resolveDownloadDestination);

        // Setiap instance memakai port download yang tersedia agar bisa diuji di satu laptop.
        new Thread(() -> fileReceiver.startReceiver(localFileReceiverPort, "downloads")).start();

        // =========================
        // Konfigurasi JFrame
        // =========================

        setTitle("PeerLink • Decentralized File Sharing");
        setSize(1100, 700);
        setLocationRelativeTo(null);
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setLayout(new BorderLayout());
        getContentPane().setBackground(BG);

        // =========================
        // Toolbar
        // =========================

        JToolBar toolBar = new JToolBar();
        toolBar.setFloatable(false);
        toolBar.setBackground(TOOLBAR);
        toolBar.setBorder(BorderFactory.createEmptyBorder(6, 8, 6, 8));
        toolBar.setRollover(true);

        JButton deleteButton     = createToolbarButton("Delete");
        JButton infoButton       = createToolbarButton("Info");

        JButton browseButton     = createToolbarButton("📂 Browse");
        JButton shareButton      = createToolbarButton("📤 Share");
        JButton downloadButton   = createToolbarButton("⬇ Download");
        JButton connectButton    = createToolbarButton("🌐 Connect");
        JButton disconnectButton = createToolbarButton("❌ Disconnect");
        JButton aboutButton      = createToolbarButton("ℹ About");

        configureToolbarButton(browseButton, "Browse", "browse");
        configureToolbarButton(shareButton, "Share", "share");
        configureToolbarButton(downloadButton, "Download", "download");
        configureToolbarButton(connectButton, "Connect", "connect");
        configureToolbarButton(disconnectButton, "Disconnect", "disconnect");
        configureToolbarButton(aboutButton, "About", "about");
        configureToolbarButton(deleteButton, "Delete", "delete");
        configureToolbarButton(infoButton, "Info", "info");

        toolBar.add(browseButton);
        toolBar.add(shareButton);
        toolBar.add(downloadButton);
        toolBar.addSeparator();
        toolBar.add(connectButton);
        toolBar.add(disconnectButton);
        toolBar.addSeparator();
        toolBar.add(aboutButton);
        toolBar.add(deleteButton);
        toolBar.add(infoButton);
        add(toolBar, BorderLayout.NORTH);

        // =========================
        // Main Panel
        // =========================

        add(mainPanel, BorderLayout.CENTER);

        // =========================
        // BUG-6 FIX: Set selectedPeerIP saat user klik peer di daftar
        // =========================

        mainPanel.getPeersList().addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting()) {
                String selected = mainPanel.getPeersList().getSelectedValue();
                if (selected != null) {
                    // Format bisa "NamaPeer (192.168.x.x)" atau hanya "192.168.x.x"
                    // Ekstrak IP dari dalam tanda kurung jika ada
                    if (selected.contains("(") && selected.contains(")")) {
                        int start = selected.lastIndexOf("(") + 1;
                        int end   = selected.lastIndexOf(")");
                        selectedPeerIP = selected.substring(start, end).trim();
                    } else {
                        selectedPeerIP = selected.trim();
                    }
                    mainPanel.log("Selected peer: " + selectedPeerIP);
                }
            }
        });

        // ===========================================================
        // SEARCH BUTTON — BUG-7 FIX: sinkronkan lokal + broadcast
        // ===========================================================

        mainPanel.getSearchButton().addActionListener(e -> {

            String keyword = mainPanel.getSearchField().getText().trim();

            if (keyword.isBlank()) {
                JOptionPane.showMessageDialog(
                        this,
                        "Masukkan nama file yang ingin dicari!",
                        "Peringatan",
                        JOptionPane.WARNING_MESSAGE
                );
                return;
            }

            // 1. Cari dulu secara lokal
            int localIdx = searchService.searchLocal(keyword, mainPanel.getSharedFilesModel());

            if (localIdx >= 0) {
                mainPanel.selectSharedFile(localIdx);
                mainPanel.log("✓ File ditemukan lokal: " + mainPanel.getSharedFilesModel().get(localIdx));
            } else {
                mainPanel.clearSelection();
                mainPanel.log("File tidak ada di lokal, mencari ke jaringan...");
            }

            // 2. Broadcast search ke semua peer (P2P flooding)
            if (client.isConnected()) {
                searchService.broadcastSearch(keyword, System.getProperty("user.name"));
                mainPanel.log("🔍 Broadcast Search: " + keyword);
            } else {
                mainPanel.log("⚠ Tidak terhubung ke jaringan. Hanya hasil lokal.");
            }
        });

        // ===========================================================
        // BROWSE BUTTON
        // ===========================================================

        browseButton.addActionListener(e -> {

            JFileChooser chooser = new JFileChooser();
            int result = chooser.showOpenDialog(this);

            if (result == JFileChooser.APPROVE_OPTION) {
                File file = chooser.getSelectedFile();

                if (isSharedFileNameInUse(file.getName())) {
                    handleSharedFileNameConflict(file);
                    return;
                }

                fileManager.addFile(file);

                // BUG-8 FIX: track file milik sendiri
                mySharedFileNames.add(file.getName());
                fileOwnerPeers.put(file.getName(), getLocalIpAddress());

                mainPanel.addSharedFile(file.getName());
                mainPanel.log("📂 Browse: " + file.getName());
            }
        });

        // ===========================================================
        // SHARE BUTTON
        // ===========================================================

        shareButton.addActionListener(e -> {

            if (fileManager.getSharedFiles().isEmpty()) {
                JOptionPane.showMessageDialog(
                        this,
                        "Belum ada file yang dipilih! Klik Browse terlebih dahulu.",
                        "Warning",
                        JOptionPane.WARNING_MESSAGE
                );
                return;
            }

            if (!client.isConnected()) {
                JOptionPane.showMessageDialog(
                        this,
                        "Belum terhubung ke jaringan! Klik Connect terlebih dahulu.",
                        "Warning",
                        JOptionPane.WARNING_MESSAGE
                );
                return;
            }

            StringBuilder daftarFile = new StringBuilder();
            for (SharedFile file : fileManager.getSharedFiles()) {
                daftarFile.append(file.getFileName()).append(";");
            }

            Message message = new Message(
                    MessageType.FILE_LIST,
                    System.getProperty("user.name"),
                    "ALL",
                    daftarFile.toString()
            );

            client.sendMessage(message);

            mainPanel.log("📤 Sharing " + fileManager.getSharedFiles().size() + " file(s) ke jaringan...");
        });

        // ===========================================================
        // DOWNLOAD BUTTON — BUG-6 FIX: selectedPeerIP tidak null lagi
        // ===========================================================

        downloadButton.addActionListener(e -> {

            String selectedFile = mainPanel.getSelectedSharedFile();

            if (selectedFile == null) {
                JOptionPane.showMessageDialog(this, "Pilih file terlebih dahulu dari daftar!");
                return;
            }

            if (!client.isConnected()) {
                JOptionPane.showMessageDialog(this, "Belum terhubung ke jaringan!", "Error", JOptionPane.ERROR_MESSAGE);
                return;
            }

            // BUG-6 FIX: selectedPeerIP bisa null jika user tidak klik peer
            // Kita gunakan "ALL" sebagai fallback (broadcast download request)
            String targetIP = selectedPeerIP != null ? selectedPeerIP : "ALL";

            downloadService.requestDownload(
                    selectedFile,
                    targetIP,
                    System.getProperty("user.name")
            );

            mainPanel.setProgress(0);
            mainPanel.log("⬇ Download Request: " + selectedFile + " → " + targetIP);
        });

        deleteButton.addActionListener(e -> deleteSelectedFile());
        infoButton.addActionListener(e -> showFileInformation());

        // ===========================================================
        // CONNECT BUTTON
        // ===========================================================

        connectButton.addActionListener(e -> {

            String ip = JOptionPane.showInputDialog(
                    this,
                    "Masukkan IP Address Server/Peer:",
                    "Connect to PeerLink Network",
                    JOptionPane.PLAIN_MESSAGE
            );

            if (ip == null || ip.isBlank()) return;

            ip = ip.trim();

            boolean connected = client.connect(ip, 5000);

            if (connected) {
                client.startListening();
                mainPanel.setConnectionStatus(true);
                mainPanel.setProgress(0);
                mainPanel.log("🟢 Connected to " + ip + ":5000");

                JOptionPane.showMessageDialog(
                        this,
                        "Berhasil terhubung ke " + ip,
                        "Connected",
                        JOptionPane.INFORMATION_MESSAGE
                );
            } else {
                mainPanel.log("❌ Connection Failed to " + ip);
                JOptionPane.showMessageDialog(
                        this,
                        "Tidak bisa terhubung ke " + ip + "!\nPastikan server sudah berjalan.",
                        "Connection Error",
                        JOptionPane.ERROR_MESSAGE
                );
            }
        });

        // ===========================================================
        // DISCONNECT BUTTON
        // ===========================================================

        disconnectButton.addActionListener(e -> {
            client.disconnect();
            mainPanel.clearPeers();
            mainPanel.setConnectionStatus(false);
            selectedPeerIP = null; // BUG-6 FIX: reset selectedPeerIP saat disconnect
            mainPanel.log("🔴 Disconnected.");
        });

        // ===========================================================
        // ABOUT BUTTON
        // ===========================================================

        aboutButton.addActionListener(e -> JOptionPane.showMessageDialog(
                this,
                """
                PeerLink v1.0
                
                Decentralized File Sharing System
                Arsitektur: P2P Tidak Terstruktur (Unstructured P2P)
                Metode Pencarian: Broadcasting / Flooding
                
                Kelompok 2
                Mata Kuliah: Distributed System
                """,
                "About PeerLink",
                JOptionPane.INFORMATION_MESSAGE
        ));

    } // <-- akhir constructor

    // ===========================================================
    // HANDLE PESAN MASUK DARI SERVER
    // ===========================================================

    private void handleIncomingMessage(Message message) {

        SwingUtilities.invokeLater(() -> {

            switch (message.getType()) {

                // -----------------------------------------------
                // PEER LIST — update daftar peer online
                // -----------------------------------------------
                case PEER_LIST -> {
                    String content = message.getContent();
                    if (content != null && !content.isBlank()) {
                        String[] peers = content.split(";");
                        mainPanel.setPeers(peers);
                    } else {
                        mainPanel.clearPeers();
                    }
                    mainPanel.log("🌐 Peer list updated. Online: " + mainPanel.getPeersCount());
                }

                // -----------------------------------------------
                // FILE LIST — BUG-8 FIX: jangan hapus file lokal sendiri
                // Hanya tambahkan file dari peer lain yang belum ada di model
                // -----------------------------------------------
                case FILE_LIST -> {
                    String[] files = message.getContent().split(";");
                    DefaultListModel<String> model = mainPanel.getSharedFilesModel();

                    for (String file : files) {
                        if (!file.isBlank() && !modelContains(model, file)) {
                            model.addElement(file); // TAMBAH, bukan replace
                        }
                        if (!file.isBlank()) {
                            fileOwnerPeers.putIfAbsent(file, message.getIpAddress());
                        }
                    }

                    mainPanel.log("📋 File list received from " + message.getIpAddress());
                }

                // -----------------------------------------------
                // SEARCH REQUEST — cek apakah file ada di lokal
                // BUG-7 FIX: gunakan SearchService, bukan logika inline
                // -----------------------------------------------
                case FILE_REMOVE -> {
                    String fileName = message.getContent();
                    if (!mySharedFileNames.contains(fileName)
                            && message.getIpAddress().equals(fileOwnerPeers.get(fileName))) {
                        mainPanel.getSharedFilesModel().removeElement(fileName);
                        fileOwnerPeers.remove(fileName);
                        mainPanel.log("File removed by peer: " + fileName);
                    }
                }

                case SEARCH_REQUEST -> {
                    String keyword = message.getContent();
                    String requesterIP = message.getIpAddress();

                    DefaultListModel<String> model = mainPanel.getSharedFilesModel();

                    for (int i = 0; i < model.size(); i++) {
                        String fileName = model.get(i);
                        // Hanya respond jika file itu milik lokal sendiri
                        if (mySharedFileNames.contains(fileName) &&
                            fileName.toLowerCase().contains(keyword.toLowerCase())) {

                            searchService.sendSearchResponse(
                                    fileName,
                                    requesterIP,
                                    System.getProperty("user.name")
                            );

                            mainPanel.log("✓ Search matched: " + fileName + " → " + requesterIP);
                            break;
                        }
                    }
                }

                // -----------------------------------------------
                // SEARCH RESPONSE — tampilkan hasil pencarian dari peer lain
                // -----------------------------------------------
                case SEARCH_RESPONSE -> {
                    String foundFile = message.getContent();
                    String fromPeer  = message.getIpAddress();

                    DefaultListModel<String> model = mainPanel.getSharedFilesModel();
                    if (!modelContains(model, foundFile)) {
                        model.addElement(foundFile);
                    }
                    fileOwnerPeers.put(foundFile, fromPeer);

                    mainPanel.log("📡 Search result: " + foundFile + " (from " + fromPeer + ")");

                    JOptionPane.showMessageDialog(
                            this,
                            "File ditemukan di peer lain!\n" +
                            "Nama: " + foundFile + "\n" +
                            "Dari: " + fromPeer + "\n\n" +
                            "Pilih file di daftar, lalu klik ⬇ Download.",
                            "File Ditemukan",
                            JOptionPane.INFORMATION_MESSAGE
                    );
                }

                // -----------------------------------------------
                // DOWNLOAD REQUEST — peer lain minta file dari kita
                // BUG-3 FIX: gunakan DownloadService
                // -----------------------------------------------
                case DOWNLOAD_REQUEST -> {
                    String fileName    = message.getContent();
                    String requesterIP = message.getIpAddress();

                    // Cek apakah file ada di lokal kita
                    if (fileManager.getFileByName(fileName) != null) {
                        downloadService.respondToDownloadRequest(
                                fileName,
                                requesterIP,
                                System.getProperty("user.name")
                        );
                        mainPanel.log("📨 DOWNLOAD_RESPONSE sent: " + fileName + " → " + requesterIP);

                        mainPanel.setProgress(0);
                        mainPanel.log("📤 Direct TCP transfer: " + fileName + " → " + requesterIP + ":6000");
                        downloadService.sendFileToPeer(fileName, requesterIP, message.getPort() > 0 ? message.getPort() : 6000, () ->
                            SwingUtilities.invokeLater(() -> {
                                mainPanel.setProgress(100);
                                mainPanel.log("✓ Upload selesai: " + fileName);
                            })
                        );
                    }
                }

                // -----------------------------------------------
                // DOWNLOAD RESPONSE — peer mengkonfirmasi punya file,
                // kita mulai kirim direct TCP (atau terima)
                // BUG-3 FIX: gunakan DownloadService
                // -----------------------------------------------
                case DOWNLOAD_RESPONSE -> {
                    String fileName  = message.getContent();
                    String senderIP  = message.getIpAddress();

                    File file = fileManager.getFileByName(fileName);

                    if (file != null && file.exists()) {
                        // Kita yang punya file → kirim ke peer yang request (direct P2P)
                        mainPanel.setProgress(0);
                        mainPanel.log("📤 Uploading: " + fileName + " → " + senderIP);

                        downloadService.sendFileToPeer(fileName, senderIP, 6000, () ->
                            SwingUtilities.invokeLater(() -> {
                                mainPanel.setProgress(100);
                                mainPanel.log("✓ Upload selesai: " + fileName);
                            })
                        );

                    } else {
                        // Kita yang request → peer sudah OK, file akan datang ke port 6000
                        mainPanel.setProgress(0);
                        mainPanel.log("⬇ Menerima file: " + fileName + " dari " + senderIP + "...");
                    }
                }

                // -----------------------------------------------
                // SYSTEM — pesan dari server
                // -----------------------------------------------
                case SYSTEM -> {
                    mainPanel.log("💬 " + message.getContent());
                }

                // -----------------------------------------------
                // CHAT
                // -----------------------------------------------
                case CHAT -> {
                    mainPanel.log("[" + message.getSender() + "]: " + message.getContent());
                }

                default -> {
                    // abaikan tipe pesan yang tidak dikenal
                }
            }
        });
    }

    // ===========================================================
    // HELPER METHODS
    // ===========================================================

    /**
     * BUG-8 FIX helper: cek apakah nama file sudah ada di model
     * untuk menghindari duplikat saat FILE_LIST diterima.
     */
    private boolean modelContains(DefaultListModel<String> model, String fileName) {
        for (int i = 0; i < model.size(); i++) {
            if (model.get(i).equals(fileName)) return true;
        }
        return false;
    }

    // ===========================================================
    // SHARE FILE NAME CONFLICT
    // ===========================================================

    private void handleSharedFileNameConflict(File file) {
        String fileName = file.getName();
        String action = showSharedFileExistsDialog(fileName);

        if (action == null) {
            mainPanel.log("Share dibatalkan: " + fileName);
            return;
        }

        switch (action) {
            case "replace" -> {
                fileManager.replaceFile(file, fileName);
                mySharedFileNames.add(fileName);
                fileOwnerPeers.put(fileName, getLocalIpAddress());
                mainPanel.log("Shared file replaced: " + fileName);
            }
            case "keepBoth" -> addLocalSharedFile(file, createSharedCopyName(fileName));
            case "rename" -> {
                String newFileName = requestNewSharedFileName(fileName);
                if (newFileName != null) {
                    addLocalSharedFile(file, newFileName);
                }
            }
        }
    }

    private void addLocalSharedFile(File file, String sharedFileName) {
        fileManager.addFile(file, sharedFileName);
        mySharedFileNames.add(sharedFileName);
        fileOwnerPeers.put(sharedFileName, getLocalIpAddress());
        mainPanel.addSharedFile(sharedFileName);
        mainPanel.log("Shared file added: " + sharedFileName);
    }

    private String showSharedFileExistsDialog(String fileName) {
        JDialog dialog = new JDialog(this, "Shared File Already Exists", true);
        JPanel panel = new JPanel(new BorderLayout(10, 10));
        panel.setBorder(BorderFactory.createEmptyBorder(16, 18, 16, 18));
        panel.add(new JLabel("<html>A shared file with the same name already exists.<br><br>"
                + "File Name:<br><b>" + escapeHtml(fileName) + "</b><br><br>"
                + "Choose what you want to do.</html>"), BorderLayout.NORTH);

        JRadioButton replace = new JRadioButton("Replace Existing Shared File");
        JRadioButton keepBoth = new JRadioButton("Keep Both (Rename Automatically)");
        JRadioButton rename = new JRadioButton("Rename New File");
        JRadioButton cancelOption = new JRadioButton("Cancel", true);
        ButtonGroup choices = new ButtonGroup();
        choices.add(replace);
        choices.add(keepBoth);
        choices.add(rename);
        choices.add(cancelOption);

        JPanel options = new JPanel(new GridLayout(0, 1, 4, 4));
        options.add(replace);
        options.add(keepBoth);
        options.add(rename);
        options.add(cancelOption);
        panel.add(options, BorderLayout.CENTER);

        final String[] selectedAction = {null};
        JButton ok = new JButton("OK");
        JButton cancel = new JButton("Cancel");
        ok.addActionListener(e -> {
            if (replace.isSelected()) selectedAction[0] = "replace";
            if (keepBoth.isSelected()) selectedAction[0] = "keepBoth";
            if (rename.isSelected()) selectedAction[0] = "rename";
            dialog.dispose();
        });
        cancel.addActionListener(e -> dialog.dispose());

        JPanel buttons = new JPanel(new FlowLayout(FlowLayout.RIGHT));
        buttons.add(ok);
        buttons.add(cancel);
        panel.add(buttons, BorderLayout.SOUTH);

        dialog.setContentPane(panel);
        dialog.pack();
        dialog.setLocationRelativeTo(this);
        dialog.setVisible(true);
        return selectedAction[0];
    }

    private String createSharedCopyName(String fileName) {
        int extensionIndex = fileName.lastIndexOf('.');
        String baseName = extensionIndex > 0 ? fileName.substring(0, extensionIndex) : fileName;
        String extension = extensionIndex > 0 ? fileName.substring(extensionIndex) : "";
        int number = 1;
        String candidate;

        do {
            candidate = baseName + " (" + number++ + ")" + extension;
        } while (isSharedFileNameInUse(candidate));

        return candidate;
    }

    private String requestNewSharedFileName(String originalFileName) {
        while (true) {
            String newFileName = JOptionPane.showInputDialog(
                    this,
                    "Enter a new name for the shared file:",
                    originalFileName
            );

            if (newFileName == null) {
                return null;
            }

            newFileName = newFileName.trim();
            if (newFileName.isEmpty()) {
                JOptionPane.showMessageDialog(this, "File name cannot be empty.", "Invalid File Name", JOptionPane.ERROR_MESSAGE);
            } else if (isSharedFileNameInUse(newFileName)) {
                JOptionPane.showMessageDialog(this, "A shared file with that name already exists.", "Invalid File Name", JOptionPane.ERROR_MESSAGE);
            } else {
                return newFileName;
            }
        }
    }

    private boolean isSharedFileNameInUse(String fileName) {
        return fileManager.contains(fileName)
                || modelContains(mainPanel.getSharedFilesModel(), fileName);
    }

    private int findAvailablePort(int startPort) {
        for (int port = startPort; port <= startPort + 50; port++) {
            try (ServerSocket ignored = new ServerSocket(port)) {
                return port;
            } catch (IOException ignored) {
                // Coba port berikutnya jika port ini sedang dipakai.
            }
        }
        return startPort;
    }

    private void deleteSelectedFile() {
        String fileName = mainPanel.getSelectedSharedFile();
        if (fileName == null) {
            JOptionPane.showMessageDialog(this, "Pilih file terlebih dahulu dari daftar!");
            return;
        }
        if (!showDeleteConfirmation(fileName)) return;

        boolean localFile = mySharedFileNames.remove(fileName);
        fileManager.removeFile(fileName);
        fileOwnerPeers.remove(fileName);
        mainPanel.getSharedFilesModel().removeElement(fileName);
        mainPanel.log("File dihapus dari Shared Files: " + fileName);
        if (localFile && client.isConnected()) {
            client.sendMessage(new Message(MessageType.FILE_REMOVE,
                    System.getProperty("user.name"), "ALL", fileName));
        }
    }

    private boolean showDeleteConfirmation(String fileName) {
        JDialog dialog = new JDialog(this, "Delete File", true);
        JPanel panel = new JPanel(new BorderLayout(10, 10));
        panel.setBorder(BorderFactory.createEmptyBorder(16, 18, 16, 18));
        panel.add(new JLabel("<html>Are you sure you want to delete this file?<br><br>File Name :<br><b>"
                + escapeHtml(fileName) + "</b></html>"), BorderLayout.CENTER);
        JPanel buttons = new JPanel(new FlowLayout(FlowLayout.RIGHT));
        JButton delete = new JButton("Delete");
        JButton cancel = new JButton("Cancel");
        final boolean[] confirmed = {false};
        delete.addActionListener(e -> { confirmed[0] = true; dialog.dispose(); });
        cancel.addActionListener(e -> dialog.dispose());
        buttons.add(delete); buttons.add(cancel);
        panel.add(buttons, BorderLayout.SOUTH);
        dialog.setContentPane(panel);
        dialog.pack(); dialog.setLocationRelativeTo(this); dialog.setVisible(true);
        return confirmed[0];
    }

    private File resolveDownloadDestination(File folder, String fileName) {
        final File[] destination = {null};
        Runnable showDialog = () -> {
            JDialog dialog = new JDialog(this, "File Already Exists", true);
            JPanel panel = new JPanel(new BorderLayout(10, 10));
            panel.setBorder(BorderFactory.createEmptyBorder(16, 18, 16, 18));
            panel.add(new JLabel("<html>The file already exists.<br><br>Choose an action.</html>"), BorderLayout.CENTER);
            JPanel buttons = new JPanel(new FlowLayout(FlowLayout.RIGHT));
            JButton replace = new JButton("Replace Existing File");
            JButton keepBoth = new JButton("Keep Both");
            JButton cancel = new JButton("Cancel Download");
            replace.addActionListener(e -> { destination[0] = new File(folder, fileName); dialog.dispose(); });
            keepBoth.addActionListener(e -> { destination[0] = createCopyName(folder, fileName); dialog.dispose(); });
            cancel.addActionListener(e -> dialog.dispose());
            buttons.add(replace); buttons.add(keepBoth); buttons.add(cancel);
            panel.add(buttons, BorderLayout.SOUTH);
            dialog.setContentPane(panel);
            dialog.pack(); dialog.setLocationRelativeTo(this); dialog.setVisible(true);
        };
        try {
            if (SwingUtilities.isEventDispatchThread()) showDialog.run();
            else SwingUtilities.invokeAndWait(showDialog);
        } catch (Exception ignored) {
            return null;
        }
        return destination[0];
    }

    private File createCopyName(File folder, String fileName) {
        int extensionIndex = fileName.lastIndexOf('.');
        String baseName = extensionIndex > 0 ? fileName.substring(0, extensionIndex) : fileName;
        String extension = extensionIndex > 0 ? fileName.substring(extensionIndex) : "";
        int number = 1;
        File candidate;
        do { candidate = new File(folder, baseName + " (" + number++ + ")" + extension); }
        while (candidate.exists());
        return candidate;
    }

    private void showFileInformation() {
        String fileName = mainPanel.getSelectedSharedFile();
        if (fileName == null) {
            JOptionPane.showMessageDialog(this, "Pilih file terlebih dahulu dari daftar!");
            return;
        }
        SharedFile sharedFile = fileManager.findFile(fileName);
        boolean localFile = sharedFile != null;
        File file = localFile ? new File(sharedFile.getFilePath()) : null;
        String peerIp = localFile ? getLocalIpAddress() : fileOwnerPeers.getOrDefault(fileName, "Not available");
        String owner = localFile ? System.getProperty("user.name") : peerIp;
        String size = localFile ? formatFileSize(sharedFile.getFileSize()) : "Not available";
        String folder = localFile ? file.getParent() : "Peer network";
        String modified = localFile && file.exists() ? new java.text.SimpleDateFormat("dd MMM yyyy HH:mm").format(new java.util.Date(file.lastModified())) : "Not available";

        JDialog dialog = new JDialog(this, "File Information", true);
        JPanel details = new JPanel(new GridLayout(0, 2, 14, 8));
        details.setBorder(BorderFactory.createEmptyBorder(16, 18, 10, 18));
        addInfoRow(details, "File Name", fileName);
        addInfoRow(details, "File Size", size);
        addInfoRow(details, "File Type", getFileType(fileName));
        addInfoRow(details, "Owner Peer", owner);
        addInfoRow(details, "Peer IP", peerIp);
        addInfoRow(details, "Folder", folder);
        addInfoRow(details, "Status", localFile ? "Shared locally" : "Available from peer");
        addInfoRow(details, "Last Modified", modified);
        JButton close = new JButton("Close");
        close.addActionListener(e -> dialog.dispose());
        JPanel buttons = new JPanel(new FlowLayout(FlowLayout.RIGHT)); buttons.add(close);
        dialog.add(details, BorderLayout.CENTER); dialog.add(buttons, BorderLayout.SOUTH);
        dialog.pack(); dialog.setLocationRelativeTo(this); dialog.setVisible(true);
    }

    private void addInfoRow(JPanel panel, String label, String value) { panel.add(new JLabel(label)); panel.add(new JLabel(value)); }

    private String formatFileSize(long bytes) { return bytes >= 1024 * 1024 ? String.format("%.2f MB", bytes / (1024.0 * 1024.0)) : String.format("%.2f KB", bytes / 1024.0); }

    private String getFileType(String fileName) {
        int index = fileName.lastIndexOf('.');
        return index > 0 && index < fileName.length() - 1 ? fileName.substring(index + 1).toUpperCase() + " file" : "Unknown";
    }

    private String getLocalIpAddress() {
        try { return InetAddress.getLocalHost().getHostAddress(); }
        catch (Exception ignored) { return "Local"; }
    }

    private String escapeHtml(String value) { return value.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;"); }

    private void configureToolbarButton(JButton button, String label, String iconType) {
        button.setText(label);
        button.setIcon(createToolbarIcon(iconType));
        button.setIconTextGap(7);
        button.setHorizontalTextPosition(SwingConstants.RIGHT);
    }

    private Icon createToolbarIcon(String type) {
        BufferedImage image = new BufferedImage(18, 18, BufferedImage.TYPE_INT_ARGB);
        Graphics2D graphics = image.createGraphics();
        graphics.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        graphics.setStroke(new BasicStroke(1.8f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        Color color = switch (type) {
            case "delete", "disconnect" -> new Color(239, 99, 99);
            case "connect" -> new Color(94, 202, 130);
            case "info", "about" -> new Color(86, 176, 235);
            default -> new Color(220, 228, 235);
        };
        graphics.setColor(color);

        switch (type) {
            case "browse" -> {
                graphics.drawRoundRect(2, 5, 14, 10, 2, 2);
                graphics.drawLine(3, 5, 7, 5);
                graphics.drawLine(4, 3, 8, 3);
            }
            case "share" -> {
                graphics.fillOval(2, 7, 4, 4); graphics.fillOval(12, 2, 4, 4); graphics.fillOval(12, 12, 4, 4);
                graphics.drawLine(5, 8, 12, 5); graphics.drawLine(5, 10, 12, 13);
            }
            case "download" -> {
                graphics.drawLine(9, 2, 9, 11); graphics.drawLine(5, 8, 9, 12); graphics.drawLine(13, 8, 9, 12);
                graphics.drawLine(3, 15, 15, 15);
            }
            case "connect" -> {
                graphics.drawOval(2, 3, 9, 9); graphics.drawOval(7, 6, 9, 9);
                graphics.drawLine(7, 10, 11, 10);
            }
            case "disconnect" -> {
                graphics.drawOval(2, 3, 9, 9); graphics.drawOval(7, 6, 9, 9);
                graphics.drawLine(3, 3, 15, 15);
            }
            case "delete" -> {
                graphics.drawRoundRect(5, 5, 8, 10, 1, 1); graphics.drawLine(4, 4, 14, 4);
                graphics.drawLine(7, 2, 11, 2); graphics.drawLine(8, 7, 8, 12); graphics.drawLine(10, 7, 10, 12);
            }
            case "info", "about" -> {
                graphics.drawOval(2, 2, 14, 14); graphics.setFont(new Font("Segoe UI", Font.BOLD, 13));
                graphics.drawString("i", 7, 13);
            }
        }
        graphics.dispose();
        return new ImageIcon(image);
    }

    /**
     * Buat tombol toolbar dengan styling konsisten.
     * BUG-10 FIX: styleButton() dipindah dan disederhanakan.
     */
    private JButton createToolbarButton(String label) {
        JButton button = new JButton(label);
        button.setBackground(TOOLBAR);
        button.setForeground(TEXT);
        button.setFont(new Font("Segoe UI", Font.BOLD, 13));
        button.setBorder(BorderFactory.createEmptyBorder(8, 12, 8, 12));
        button.setFocusPainted(false);
        button.setBorderPainted(false);
        button.setCursor(new Cursor(Cursor.HAND_CURSOR));
        button.addMouseListener(new java.awt.event.MouseAdapter() {
            @Override
            public void mouseEntered(java.awt.event.MouseEvent e) {
                button.setBackground(BUTTON_HOVER);
            }
            @Override
            public void mouseExited(java.awt.event.MouseEvent e) {
                button.setBackground(TOOLBAR);
            }
        });
        return button;
    }
}
