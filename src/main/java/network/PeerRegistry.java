package com.kelompok2.peerlink.network;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;

/**
 * PeerRegistry — menyimpan daftar semua ClientHandler (peer) yang sedang terhubung.
 * Menggunakan CopyOnWriteArrayList agar thread-safe saat iterasi bersamaan.
 */
public class PeerRegistry {

    private static final List<ClientHandler> clients =
            new CopyOnWriteArrayList<>();

    // ========================
    // TAMBAH PEER
    // ========================

    public static void add(ClientHandler client) {
        clients.add(client);
        System.out.println("========== REGISTRY ==========");
        System.out.println("Peer Added   : " + client.getPeerAddress());
        System.out.println("Peer Name    : " + client.getPeerName());
        System.out.println("Total Peers  : " + clients.size());
        System.out.println("==============================");
    }

    // ========================
    // HAPUS PEER
    // ========================

    public static void remove(ClientHandler client) {
        clients.remove(client);
        System.out.println("========== REGISTRY ==========");
        System.out.println("Peer Removed : " + client.getPeerAddress());
        System.out.println("Total Peers  : " + clients.size());
        System.out.println("==============================");
    }

    // ========================
    // GET ALL CLIENTS
    // ========================

    public static List<ClientHandler> getClients() {
        return clients;
    }

    // ========================
    // GET PEER IP ADDRESSES
    // ========================

    public static List<String> getPeerAddresses() {
        List<String> addresses = new ArrayList<>();
        for (ClientHandler client : clients) {
            addresses.add(client.getPeerAddress());
        }
        return addresses;
    }

    // ========================
    // GET PEER NAMES (BUG-5 FIX)
    // ========================

    /**
     * Mengembalikan daftar "NamaPeer|IP" untuk setiap peer yang terhubung.
     * Format ini digunakan agar UI bisa tampilkan nama + IP sekaligus.
     */
    public static List<String> getPeerDisplayNames() {
        List<String> displayNames = new ArrayList<>();
        for (ClientHandler client : clients) {
            String name = client.getPeerName();
            String ip   = client.getPeerAddress();
            // Format: "NamaPeer (192.168.x.x)"
            if (name != null && !name.isBlank() && !name.equals("Unknown")) {
                displayNames.add(name + " (" + ip + ")");
            } else {
                displayNames.add(ip);
            }
        }
        return displayNames;
    }

    // ========================
    // FIND BY IP
    // ========================

    public static ClientHandler findByIp(String ip) {
        for (ClientHandler client : clients) {
            if (client.getPeerAddress().equals(ip)) {
                return client;
            }
        }
        return null;
    }

    // ========================
    // TOTAL COUNT
    // ========================

    public static int count() {
        return clients.size();
    }
}