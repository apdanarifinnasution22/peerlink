package com.kelompok2.peerlink.service;

import com.kelompok2.peerlink.file.FileManager;
import com.kelompok2.peerlink.file.FileSender;
import com.kelompok2.peerlink.file.ProgressListener;
import com.kelompok2.peerlink.network.Message;
import com.kelompok2.peerlink.network.MessageType;
import com.kelompok2.peerlink.network.PeerClient;

import java.io.File;

/**
 * DownloadService — menangani logika download file antar peer secara langsung (P2P).
 *
 * Alur Download (P2P Unstructured):
 * 1. Peer A kirim DOWNLOAD_REQUEST (broadcast) ke semua peer melalui server
 * 2. Server meneruskan ke Peer B (yang punya file)
 * 3. Peer B membalas DOWNLOAD_RESPONSE ke Peer A melalui server
 * 4. Server route DOWNLOAD_RESPONSE khusus ke Peer A
 * 5. Peer B melakukan direct TCP transfer ke port receiver Peer A
 */
public class DownloadService {

    private final PeerClient client;
    private final FileManager fileManager;
    private final FileSender fileSender;

    private ProgressListener progressListener;

    public DownloadService(PeerClient client, FileManager fileManager) {
        this.client = client;
        this.fileManager = fileManager;
        this.fileSender = new FileSender();
    }

    public void setProgressListener(ProgressListener listener) {
        this.progressListener = listener;
        this.fileSender.setProgressListener(listener);
    }

    /**
     * Mengirim DOWNLOAD_REQUEST ke semua peer (broadcast).
     * Server akan meneruskan ke peer yang terhubung.
     *
     * @param fileName      Nama file yang ingin didownload
     * @param targetPeerIP  IP peer yang diperkirakan punya file (bisa "ALL")
     * @param senderName    Nama/IP pengirim request
     */
    public void requestDownload(String fileName, String targetPeerIP, String senderName) {
        if (fileName == null || fileName.isBlank()) return;
        if (!client.isConnected()) return;

        Message request = new Message(
                MessageType.DOWNLOAD_REQUEST,
                senderName,
                targetPeerIP != null ? targetPeerIP : "ALL",
                fileName
        );
        request.setPort(client.getFileReceiverPort());

        client.sendMessage(request);
    }

    /**
     * Merespons DOWNLOAD_REQUEST dari peer lain.
     * Dipanggil saat menerima request dan file ditemukan secara lokal.
     *
     * @param fileName      Nama file yang diminta
     * @param requesterIP   IP peer yang meminta file
     * @param senderName    Nama/IP kita sebagai pengirim response
     */
    public void respondToDownloadRequest(String fileName, String requesterIP, String senderName) {
        if (!client.isConnected()) return;

        Message response = new Message(
                MessageType.DOWNLOAD_RESPONSE,
                senderName,
                requesterIP,
                fileName
        );
        response.setPort(client.getFileReceiverPort());

        client.sendMessage(response);
    }

    /**
     * Mengirim file secara langsung (direct P2P TCP transfer) ke peer yang meminta.
     * Dipanggil setelah menerima DOWNLOAD_RESPONSE yang mengkonfirmasi file tersedia.
     *
     * @param fileName  Nama file yang akan dikirim
     * @param targetIP  IP tujuan (peer yang akan menerima file)
     * @param port      Port file receiver di peer tujuan (default 6000)
     * @param onDone    Callback ketika upload selesai
     */
    public void sendFileToPeer(String fileName, String targetIP, int port, Runnable onDone) {
        File file = fileManager.getFileByName(fileName);

        if (file == null || !file.exists()) {
            System.err.println("[DownloadService] File tidak ditemukan: " + fileName);
            return;
        }

        // Direct P2P transfer di thread terpisah agar UI tidak freeze
        new Thread(() -> {
            fileSender.sendFile(file, fileName, targetIP, port);
            if (onDone != null) {
                onDone.run();
            }
        }).start();
    }
}
