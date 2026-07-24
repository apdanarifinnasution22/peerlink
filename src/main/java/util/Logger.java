package com.kelompok2.peerlink.util;

import java.time.LocalTime;
import java.time.format.DateTimeFormatter;

/**
 * Logger utilitas untuk mencetak log ke console dengan timestamp.
 */
public class Logger {

    private static final DateTimeFormatter TIME_FORMAT =
            DateTimeFormatter.ofPattern("HH:mm:ss");

    public static void info(String message) {
        System.out.println("[INFO  " + now() + "] " + message);
    }

    public static void warn(String message) {
        System.out.println("[WARN  " + now() + "] " + message);
    }

    public static void error(String message) {
        System.err.println("[ERROR " + now() + "] " + message);
    }

    public static void error(String message, Throwable t) {
        System.err.println("[ERROR " + now() + "] " + message);
        t.printStackTrace();
    }

    public static void debug(String message) {
        System.out.println("[DEBUG " + now() + "] " + message);
    }

    private static String now() {
        return LocalTime.now().format(TIME_FORMAT);
    }
}
