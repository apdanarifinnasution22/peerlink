package com.kelompok2.peerlink.file;

@FunctionalInterface
public interface ProgressListener {

    void onProgress(int progress);

}