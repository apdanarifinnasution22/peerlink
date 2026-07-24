package com.kelompok2.peerlink.model;

public class SharedFile {

    private String fileName;
    private long fileSize;
    private String filePath;
    private long lastModified;

    public SharedFile(String fileName, long fileSize, String filePath) {
        this.fileName = fileName;
        this.fileSize = fileSize;
        this.filePath = filePath;
        this.lastModified = new java.io.File(filePath).lastModified();
    }

    public String getFileName() {
        return fileName;
    }

    public long getFileSize() {
        return fileSize;
    }

    public String getFilePath() {
        return filePath;
    }

    public long getLastModified() {
        return lastModified;
    }

    @Override
    public String toString() {
        return fileName;
    }
}
