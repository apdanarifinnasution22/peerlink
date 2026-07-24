package com.kelompok2.peerlink.service;

import com.kelompok2.peerlink.network.Message;
import com.kelompok2.peerlink.network.MessageType;
import com.kelompok2.peerlink.network.PeerClient;

import javax.swing.DefaultListModel;

/**
 * SearchService — menangani logika pencarian file secara lokal
 * dan mengirim SEARCH_REQUEST ke jaringan (broadcasting).
 *
 * Konsep P2P Unstructured:
 * - SEARCH_REQUEST di-broadcast ke SEMUA peer (flooding)
 * - Setiap peer yang punya file akan membalas dengan SEARCH_RESPONSE
 */
public class SearchService {

    private final PeerClient client;

    public SearchService(PeerClient client) {
        this.client = client;
    }

    /**
     * Mencari file secara lokal di model daftar file yang di-share.
     *
     * @param keyword  Kata kunci pencarian
     * @param model    Model daftar file lokal
     * @return indeks file yang ditemukan, atau -1 jika tidak ada
     */
    public int searchLocal(String keyword, DefaultListModel<String> model) {
        if (keyword == null || keyword.isBlank()) return -1;

        for (int i = 0; i < model.size(); i++) {
            String fileName = model.get(i);
            if (fileName.toLowerCase().contains(keyword.toLowerCase())) {
                return i;
            }
        }
        return -1;
    }

    /**
     * Mengirim SEARCH_REQUEST ke semua peer melalui server relay.
     * Server akan meneruskan (broadcast/flood) ke semua peer.
     *
     * @param keyword  Kata kunci yang dicari
     * @param senderName Nama/IP pengirim
     */
    public void broadcastSearch(String keyword, String senderName) {
        if (keyword == null || keyword.isBlank()) return;
        if (!client.isConnected()) return;

        Message message = new Message(
                MessageType.SEARCH_REQUEST,
                senderName,
                "ALL",
                keyword
        );

        client.sendMessage(message);
    }

    /**
     * Mengirim SEARCH_RESPONSE ke peer yang meminta.
     * Dipanggil ketika peer lain mengirim SEARCH_REQUEST
     * dan file ditemukan di lokal.
     *
     * @param fileName       Nama file yang ditemukan
     * @param requesterIP    IP peer yang meminta
     * @param senderName     Nama/IP pengirim response
     */
    public void sendSearchResponse(String fileName, String requesterIP, String senderName) {
        if (!client.isConnected()) return;

        Message response = new Message(
                MessageType.SEARCH_RESPONSE,
                senderName,
                requesterIP,
                fileName
        );

        client.sendMessage(response);
    }
}
