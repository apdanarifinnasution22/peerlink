package com.kelompok2.peerlink.network;

import java.io.IOException;
import java.io.ObjectInputStream;
import java.io.ObjectOutputStream;
import java.net.Socket;
import java.util.function.Consumer;

public class PeerClient {

    // =========================
    // Attribute
    // =========================

    private Socket socket;
    private ObjectOutputStream output;
    private ObjectInputStream input;

    private Consumer<Message> messageListener;
    private int fileReceiverPort = 6000;

    // =========================
    // CONNECT
    // =========================

    public boolean connect(String host, int port) {

        try {

            // Connect ke peer/server
            socket = new Socket(host, port);

            // WAJIB dibuat dulu
            output = new ObjectOutputStream(socket.getOutputStream());
            output.flush();

            input = new ObjectInputStream(socket.getInputStream());

            // =========================
            // Kirim LOGIN
            // =========================

            Message login = new Message();

            login.setType(MessageType.LOGIN);

            login.setPeerName(System.getProperty("user.name"));

            login.setIpAddress(socket.getLocalAddress().getHostAddress());

            login.setPort(fileReceiverPort);

            sendMessage(login);

            System.out.println("==================================");
            System.out.println("Connected to " + host + ":" + port);
            System.out.println("Local IP  : " + socket.getLocalAddress().getHostAddress());
            System.out.println("Remote IP : " + socket.getInetAddress().getHostAddress());
            System.out.println("==================================");

            return true;

        } catch (Exception e) {

            System.out.println("========== CLIENT ERROR ==========");
            e.printStackTrace();
            System.out.println("==================================");

            return false;

        }

    }

    // Connect default port
    public boolean connect(String host) {
        return connect(host, 5000);
    }

    // =========================
    // SEND MESSAGE
    // =========================

    public void sendMessage(Message message) {

        try {

            if (output != null && socket != null && !socket.isClosed()) {

                message.ensureMessageId();
                output.writeObject(message);
                output.flush();
                output.reset();

            }

        } catch (IOException e) {

            e.printStackTrace();

        }

    }

    // Helper
    public void send(
            MessageType type,
            String sender,
            String receiver,
            String content
    ) {

        sendMessage(
                new Message(
                        type,
                        sender,
                        receiver,
                        content
                )
        );

    }

    // =========================
    // RECEIVE MESSAGE
    // =========================

    public Message receiveMessage() {

        try {

            if (input != null) {

                return (Message) input.readObject();

            }

        } catch (Exception e) {

            if (isConnected()) {
                e.printStackTrace();
            }

        }

        return null;

    }

    // =========================
    // START LISTENING
    // =========================

    public void startListening() {

        Thread listenerThread = new Thread(() -> {

            while (isConnected()) {

                Message message = receiveMessage();

                if (message != null) {

                    System.out.println("Message Received : " + message);

                    if (messageListener != null) {

                        messageListener.accept(message);

                    }

                }

            }

            System.out.println("Listener Stopped.");

        });

        listenerThread.setDaemon(true);
        listenerThread.start();

    }

    // =========================
    // LISTENER
    // =========================

    public void setMessageListener(Consumer<Message> listener) {

        this.messageListener = listener;

    }

    public void setFileReceiverPort(int fileReceiverPort) {
        this.fileReceiverPort = fileReceiverPort;
    }

    public int getFileReceiverPort() {
        return fileReceiverPort;
    }

    // =========================
    // STATUS
    // =========================

    public boolean isConnected() {

        return socket != null
                && socket.isConnected()
                && !socket.isClosed();

    }

    // =========================
    // GET SOCKET
    // =========================

    public Socket getSocket() {

        return socket;

    }

    // =========================
    // DISCONNECT
    // =========================

    public void disconnect() {

        try {

            if (output != null)
                output.close();

            if (input != null)
                input.close();

            if (socket != null && !socket.isClosed())
                socket.close();

            System.out.println("==================================");
            System.out.println("Disconnected");
            System.out.println("==================================");

        } catch (IOException e) {

            e.printStackTrace();

        }

    }

}
