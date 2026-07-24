package com.kelompok2.peerlink.network;

import java.io.Serializable;
import java.util.UUID;

public class Message implements Serializable {

    private static final long serialVersionUID = 1L;

    // =========================
    // Message Information
    // =========================

    private MessageType type;

    private String messageId;
    private String sender;
    private String receiver;

    private String peerName;
    
    private String content;

    // =========================
    // File Information
    // =========================

    private String fileName;

    private long fileSize;

    // =========================
    // Network Information
    // =========================

    private String ipAddress;

    private int port;
    private int ttl = 5;

    // =========================

    public Message() {
    }

    public Message(
            MessageType type,
            String sender,
            String receiver,
            String content
    ) {

        this.type = type;
        this.messageId = UUID.randomUUID().toString();
        this.sender = sender;
        this.receiver = receiver;
        this.content = content;

    }

    // =========================
    // Getter Setter
    // =========================

    public MessageType getType() {
        return type;
    }

    public void setType(MessageType type) {
        this.type = type;
    }

    public String getMessageId() {
        return messageId;
    }

    public void setMessageId(String messageId) {
        this.messageId = messageId;
    }

    public void ensureMessageId() {
        if (messageId == null || messageId.isBlank()) {
            messageId = UUID.randomUUID().toString();
        }
    }

    public String getSender() {
        return sender;
    }

    public void setSender(String sender) {
        this.sender = sender;
    }

    public String getReceiver() {
        return receiver;
    }

    public void setReceiver(String receiver) {
        this.receiver = receiver;
    }

    public String getContent() {
        return content;
    }

    public void setContent(String content) {
        this.content = content;
    }

    public String getFileName() {
        return fileName;
    }

    public void setFileName(String fileName) {
        this.fileName = fileName;
    }

    public long getFileSize() {
        return fileSize;
    }

    public void setFileSize(long fileSize) {
        this.fileSize = fileSize;
    }

    public String getIpAddress() {
        return ipAddress;
    }

    public void setIpAddress(String ipAddress) {
        this.ipAddress = ipAddress;
    }

    public int getPort() {
        return port;
    }

    public void setPort(int port) {
        this.port = port;
    }

    public int getTtl() {
        return ttl;
    }

    public void setTtl(int ttl) {
        this.ttl = ttl;
    }

    public boolean decreaseTtl() {
        ttl--;
        return ttl >= 0;
    }

    public String getPeerName() {
    return peerName;
    }

    public void setPeerName(String peerName) {
        this.peerName = peerName;
    }

    @Override
    public String toString() {

        return "[" + type + "] "
                + sender
                + " -> "
                + receiver
                + " | "
                + content;

    }

}
