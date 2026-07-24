package com.kelompok2.peerlink.network;

import java.io.IOException;
import java.net.ServerSocket;
import java.net.Socket;

public class PeerServer {

    private ServerSocket serverSocket;
    private boolean running;

    public void startServer(int port) {

        try {

            serverSocket = new ServerSocket(port);
            running = true;

            System.out.println("====================================");
            System.out.println("      PeerLink Server Started");
            System.out.println("====================================");
            System.out.println("Listening on port : " + port);
            System.out.println();

            while (running) {

                Socket clientSocket = serverSocket.accept();

                String ip = clientSocket.getInetAddress().getHostAddress();

                System.out.println("[NEW CONNECTION] " + ip);

                ClientHandler handler = new ClientHandler(clientSocket);

                handler.start();

                System.out.println(
                        "Online Peers : "
                                + PeerRegistry.getClients().size()
                );

                System.out.println("------------------------------------");

            }

        } catch (IOException e) {

            if (running) {
                System.out.println("Server Error : " + e.getMessage());
            }

        }

    }

    public void stopServer() {

        running = false;

        try {

            if (serverSocket != null && !serverSocket.isClosed()) {
                serverSocket.close();
            }

            System.out.println("Server Stopped");

        } catch (IOException e) {

            e.printStackTrace();

        }

    }

}