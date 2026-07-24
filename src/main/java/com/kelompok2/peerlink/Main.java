package com.kelompok2.peerlink;

import com.formdev.flatlaf.FlatDarkLaf;
import com.kelompok2.peerlink.network.PeerServer;
import com.kelompok2.peerlink.ui.MainFrame;

import javax.swing.SwingUtilities;

public class Main {

    public static void main(String[] args) {

        // Aktifkan FlatLaf Dark Theme
        try {
            FlatDarkLaf.setup();
        } catch (Exception e) {
            e.printStackTrace();
        }

        // Menjalankan server di background
        PeerServer server = new PeerServer();

        new Thread(() -> {
            server.startServer(5000);
        }).start();

        // Menjalankan GUI
        SwingUtilities.invokeLater(() -> {
            MainFrame frame = new MainFrame();
            frame.setVisible(true);
        });

    }

}