package com.kelompok2.peerlink.file;

import com.kelompok2.peerlink.model.SharedFile;

import java.io.File;
import java.util.ArrayList;
import java.util.List;

public class FileManager {

    private final List<SharedFile> sharedFiles;

    public FileManager() {
        sharedFiles = new ArrayList<>();
    }

    // Menambahkan file ke daftar shared
    public void addFile(File file) {

        addFile(file, file.getName());
    }

    // Menambahkan file dengan nama share yang dapat berbeda dari nama file asli.
    public void addFile(File file, String sharedFileName) {

        if (contains(sharedFileName)) {
            return;
        }

        sharedFiles.add(createSharedFile(file, sharedFileName));
    }

    // Mengganti metadata file share yang memiliki nama sama.
    public void replaceFile(File file, String sharedFileName) {

        for (int i = 0; i < sharedFiles.size(); i++) {
            if (sharedFiles.get(i).getFileName().equals(sharedFileName)) {
                sharedFiles.set(i, createSharedFile(file, sharedFileName));
                return;
            }
        }

        addFile(file, sharedFileName);
    }

    private SharedFile createSharedFile(File file, String sharedFileName) {
        return new SharedFile(
                sharedFileName,
                file.length(),
                file.getAbsolutePath()
        );
    }

    // Menghapus file
    public void removeFile(String fileName) {

        sharedFiles.removeIf(file ->
                file.getFileName().equals(fileName)
        );
    }

    // Mengambil semua file
    public List<SharedFile> getSharedFiles() {
        return sharedFiles;
    }

    // Mencari file berdasarkan nama
    public SharedFile findFile(String fileName) {

        for (SharedFile file : sharedFiles) {

            if (file.getFileName().equals(fileName)) {
                return file;
            }

        }

        return null;
    }

    // =========================
    // Ambil File Asli
    // =========================

    public File getFileByName(String fileName) {

        SharedFile sharedFile = findFile(fileName);

        if (sharedFile == null) {
            return null;
        }

        return new File(sharedFile.getFilePath());

    }


    // Mengecek apakah file sudah ada
    public boolean contains(String fileName) {

        return findFile(fileName) != null;

    }

}
