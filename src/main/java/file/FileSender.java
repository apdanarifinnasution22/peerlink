package com.kelompok2.peerlink.file;

import java.io.BufferedInputStream;
import java.io.DataOutputStream;
import java.io.File;
import java.io.FileInputStream;
import java.net.Socket;

public class FileSender {

    private ProgressListener listener;

    public void setProgressListener(ProgressListener listener) {
        this.listener = listener;
    }

    public void sendFile(File file, String ipAddress, int port) {
        sendFile(file, file.getName(), ipAddress, port);
    }

    public void sendFile(File file, String sharedFileName, String ipAddress, int port) {

        try (
                Socket socket = new Socket(ipAddress, port);

                DataOutputStream out =
                        new DataOutputStream(socket.getOutputStream());

                BufferedInputStream bis =
                        new BufferedInputStream(
                                new FileInputStream(file)
                        );
        ) {

            // =========================
            // Kirim Metadata
            // =========================

            out.writeUTF(sharedFileName);

            out.writeLong(file.length());

            // =========================
            // Kirim Isi File
            // =========================

            byte[] buffer = new byte[4096];

            int bytesRead;

            long totalSent = 0;

            long fileSize = file.length();

            while ((bytesRead = bis.read(buffer)) != -1) {

                out.write(buffer, 0, bytesRead);

                totalSent += bytesRead;

                int progress =
                        (int) ((totalSent * 100) / fileSize);

                if (listener != null) {

                    listener.onProgress(progress);

                }

            }

            out.flush();

            System.out.println(
                    "Upload selesai : "
                            + file.getName()
            );

        } catch (Exception e) {

            e.printStackTrace();

        }

    }

}
