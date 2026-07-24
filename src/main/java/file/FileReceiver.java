package com.kelompok2.peerlink.file;

import java.io.BufferedOutputStream;
import java.io.DataInputStream;
import java.io.File;
import java.io.FileOutputStream;
import java.nio.file.Files;
import java.nio.file.StandardCopyOption;
import java.net.ServerSocket;
import java.net.Socket;

/**
 * FileReceiver — mendengarkan koneksi masuk untuk menerima file secara langsung (P2P).
 *
 * BUG-9 FIX: Setiap koneksi masuk dihandle di thread terpisah,
 * sehingga bisa menerima multiple file secara bersamaan tanpa blocking.
 */
public class FileReceiver {

    private ProgressListener listener;
    private FileDestinationResolver destinationResolver;

    public interface FileDestinationResolver {
        File resolve(File folder, String fileName);
    }

    public void setProgressListener(ProgressListener listener) {
        this.listener = listener;
    }

    public void setFileDestinationResolver(FileDestinationResolver destinationResolver) {
        this.destinationResolver = destinationResolver;
    }

    /**
     * Mulai server penerima file di port yang ditentukan.
     * Setiap koneksi masuk diproses di thread terpisah.
     *
     * @param port       Port yang digunakan untuk menerima file
     * @param saveFolder Folder tujuan penyimpanan file
     */
    public void startReceiver(int port, String saveFolder) {

        try (ServerSocket serverSocket = new ServerSocket(port)) {

            System.out.println("[FileReceiver] Listening on port " + port + " → folder: " + saveFolder);

            // BUG-9 FIX: loop infinite menerima koneksi, setiap koneksi di thread baru
            while (true) {

                Socket socket = serverSocket.accept();

                String senderIp = socket.getInetAddress().getHostAddress();
                System.out.println("[FileReceiver] Incoming connection from " + senderIp);

                // Handle setiap koneksi di thread terpisah agar bisa terima multiple file
                Thread receiverThread = new Thread(() -> receiveFile(socket, saveFolder, senderIp));
                receiverThread.setDaemon(true);
                receiverThread.start();
            }

        } catch (Exception e) {
            System.err.println("[FileReceiver] Error: " + e.getMessage());
            e.printStackTrace();
        }
    }

    /**
     * Menerima file dari satu koneksi socket dan menyimpan ke folder tujuan.
     * Dipanggil dalam thread terpisah per koneksi.
     */
    private void receiveFile(Socket socket, String saveFolder, String senderIp) {

        try (socket; DataInputStream in = new DataInputStream(socket.getInputStream())) {

            // Baca metadata
            String fileName = in.readUTF();
            long fileSize   = in.readLong();

            System.out.println("[FileReceiver] Receiving: " + fileName + " (" + fileSize + " bytes) from " + senderIp);

            // Pastikan folder ada
            File folder = new File(saveFolder);
            if (!folder.exists()) {
                folder.mkdirs();
            }

            File outputFile = new File(folder, fileName);
            if (outputFile.exists() && destinationResolver != null) {
                outputFile = destinationResolver.resolve(folder, fileName);
            }
            if (outputFile == null) {
                System.out.println("[FileReceiver] Download dibatalkan: " + fileName);
                return;
            }
            File temporaryFile = File.createTempFile("peerlink-", ".part", folder);

            try (BufferedOutputStream bos = new BufferedOutputStream(new FileOutputStream(temporaryFile))) {

                byte[] buffer = new byte[8192]; // BUG-9 FIX: buffer lebih besar (4096 → 8192)
                int bytesRead;
                long totalRead = 0;

                while (totalRead < fileSize && (bytesRead = in.read(buffer)) != -1) {
                    bos.write(buffer, 0, bytesRead);
                    totalRead += bytesRead;

                    int progress = (int) ((totalRead * 100) / fileSize);

                    if (listener != null) {
                        listener.onProgress(progress);
                    }
                }

                bos.flush();
            }

            Files.move(temporaryFile.toPath(), outputFile.toPath(), StandardCopyOption.REPLACE_EXISTING);

            System.out.println("[FileReceiver] ✓ Download selesai: " + outputFile.getAbsolutePath());

        } catch (Exception e) {
            System.err.println("[FileReceiver] Error menerima file dari " + senderIp + ": " + e.getMessage());
            e.printStackTrace();
        }
    }
}
