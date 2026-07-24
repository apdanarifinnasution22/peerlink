package com.kelompok2.peerlink.network;

import java.io.EOFException;
import java.io.IOException;
import java.io.ObjectInputStream;
import java.io.ObjectOutputStream;
import java.net.Socket;
import java.net.SocketException;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

/**
 * ClientHandler — thread yang menangani komunikasi dengan satu peer yang terhubung ke server.
 *
 * Bertanggung jawab untuk:
 * - Menerima pesan dari peer
 * - Meneruskan (broadcast) pesan ke semua peer lain
 * - Merouting pesan langsung ke peer tertentu
 * - Mengelola lifecycle koneksi (LOGIN, DISCONNECT)
 */
public class ClientHandler extends Thread {

    private static final Set<String> processedBroadcasts = ConcurrentHashMap.newKeySet();

    private final Socket socket;

    private ObjectInputStream in;
    private ObjectOutputStream out;

    // BUG-4 FIX: peerName dan peerPort sekarang dipakai saat broadcast peer list
    private String peerName = "Unknown";
    private int peerPort = 6000;
    private String peerAddress;

    public ClientHandler(Socket socket) {
        this.socket = socket;
        this.peerAddress = socket.getInetAddress().getHostAddress();
    }

    // ========================
    // GETTER
    // ========================

    public String getPeerAddress() {
        return peerAddress;
    }

    /** BUG-4 FIX: getter peerName agar PeerRegistry bisa include nama */
    public String getPeerName() {
        return peerName;
    }

    public int getPeerPort() {
        return peerPort;
    }

    // ========================
    // RUN (main loop)
    // ========================

    @Override
    public void run() {

        try {

            out = new ObjectOutputStream(socket.getOutputStream());
            out.flush();

            in = new ObjectInputStream(socket.getInputStream());

            System.out.println("[CLIENT CONNECTED] " + peerAddress);

            // Daftarkan ke registry
            PeerRegistry.add(this);

            // Kirim peer list terbaru ke semua
            broadcastPeerList();

            // Sambutan
            sendMessage(new Message(
                    MessageType.SYSTEM,
                    "SERVER",
                    "ALL",
                    "Welcome to PeerLink! Peers online: " + PeerRegistry.count()
            ));

            // Loop terima pesan
            while (!socket.isClosed()) {

                Object obj = in.readObject();

                if (!(obj instanceof Message)) continue;

                Message message = (Message) obj;

                // Server selalu isi IP dengan IP asli client (keamanan)
                message.setIpAddress(peerAddress);

                System.out.println("[MSG] " + message);

                switch (message.getType()) {

                    case LOGIN -> {
                        // BUG-4 FIX: simpan nama dan port peer yang login
                        peerName = message.getPeerName() != null
                                ? message.getPeerName()
                                : "Unknown";
                        peerPort = message.getPort() > 0
                                ? message.getPort()
                                : 6000;

                        System.out.println("[LOGIN] " + peerName + " @ " + peerAddress);

                        // Broadcast peer list yang sudah include nama
                        broadcastPeerList();
                    }

                    case SEARCH_REQUEST -> {
                        // Flood ke semua peer (P2P Unstructured broadcasting)
                        broadcast(message);
                    }

                    case SEARCH_RESPONSE -> {
                        // Response pencarian langsung ke peer yang melakukan request
                        sendToReceiver(message);
                    }

                    case DOWNLOAD_REQUEST -> {
                        // Flood download request ke semua peer
                        broadcast(message);
                    }

                    case DOWNLOAD_RESPONSE -> {
                        // Response download hanya ke peer yang request (routing langsung)
                        sendToReceiver(message);
                    }

                    case FILE_LIST -> {
                        // Broadcast daftar file peer ke semua peer lain
                        broadcast(message);
                    }

                    case CHAT -> {
                        broadcast(message);
                    }

                    default -> {
                        broadcast(message);
                    }
                }
            }

        } catch (EOFException | SocketException e) {
            // Peer disconnect secara normal
            System.out.println("[DISCONNECTED] " + peerName + " @ " + peerAddress);

        } catch (Exception e) {
            System.out.println("========== SERVER ERROR ==========");
            System.out.println("Peer: " + peerAddress);
            e.printStackTrace();
            System.out.println("==================================");

        } finally {
            // Selalu hapus dari registry dan tutup koneksi
            PeerRegistry.remove(this);

            try {
                if (socket != null && !socket.isClosed()) {
                    socket.close();
                }
            } catch (IOException ignored) {}

            // Broadcast peer list yang updated setelah disconnect
            broadcastPeerList();
        }
    }

    // ========================
    // KIRIM KE SATU CLIENT
    // ========================

    public synchronized void sendMessage(Message message) {
        try {
            if (out != null && !socket.isClosed()) {
                out.writeObject(message);
                out.flush();
                // Reset stream agar tidak cache object lama
                out.reset();
            }
        } catch (IOException e) {
            System.out.println("[SEND FAILED] " + peerAddress + " — " + e.getMessage());
        }
    }

    // ========================
    // BROADCAST KE SEMUA PEER
    // ========================

    /**
     * Mengirim pesan ke semua peer kecuali pengirim asli.
     * Ini adalah inti P2P unstructured: tidak ada indeks file pusat,
     * request disebar ke semua tetangga dan dibatasi TTL.
     */
    private void broadcast(Message message) {
        message.ensureMessageId();

        if (!processedBroadcasts.add(message.getMessageId())) {
            System.out.println("[BROADCAST SKIPPED] Duplicate message: " + message.getMessageId());
            return;
        }

        if (!message.decreaseTtl()) {
            System.out.println("[BROADCAST SKIPPED] TTL expired: " + message.getMessageId());
            return;
        }

        System.out.println("[BROADCAST] " + message.getType()
                + " id=" + message.getMessageId()
                + " ttl=" + message.getTtl()
                + " -> " + PeerRegistry.count() + " peers");

        for (ClientHandler client : PeerRegistry.getClients()) {
            if (client != this) {
                System.out.println("  -> " + client.getPeerAddress());
                client.sendMessage(message);
            }
        }
    }

    // ========================
    // KIRIM KE PEER SPESIFIK
    // ========================

    /**
     * Mengirim pesan hanya ke peer tertentu berdasarkan IP receiver.
     * Digunakan untuk DOWNLOAD_RESPONSE (tidak perlu flood).
     */
    private void sendToReceiver(Message message) {
        String receiverIp = message.getReceiver();

        if (receiverIp == null || receiverIp.isBlank()) {
            System.out.println("[SEND TO RECEIVER] Receiver IP kosong, fallback ke broadcast");
            broadcast(message);
            return;
        }

        for (ClientHandler client : PeerRegistry.getClients()) {
            if (client.getPeerAddress().equals(receiverIp)) {
                System.out.println("[ROUTE] " + message.getType() + " → " + receiverIp);
                client.sendMessage(message);
                return;
            }
        }

        System.out.println("[ROUTE] Peer tidak ditemukan: " + receiverIp);
    }

    // ========================
    // BROADCAST PEER LIST
    // ========================

    /**
     * BUG-4 FIX: Broadcast daftar peer yang include nama (bukan hanya IP).
     * Format content: "NamaPeer (IP);NamaPeer2 (IP2);..."
     */
    private void broadcastPeerList() {
        // Gunakan display names yang include nama peer
        String peers = String.join(";", PeerRegistry.getPeerDisplayNames());

        System.out.println("========== PEER LIST ==========");
        System.out.println("Peers: " + peers);
        System.out.println("===============================");

        Message message = new Message(
                MessageType.PEER_LIST,
                "SERVER",
                "ALL",
                peers
        );

        for (ClientHandler client : PeerRegistry.getClients()) {
            client.sendMessage(message);
        }
    }
}
