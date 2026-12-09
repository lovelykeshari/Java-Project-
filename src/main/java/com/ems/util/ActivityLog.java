package com.ems.util;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Deque;
import java.util.List;
import java.util.concurrent.ConcurrentLinkedDeque;

/** Thread-safe bounded activity log for system monitoring. */
public final class ActivityLog {
    private static final Deque<String> ENTRIES = new ConcurrentLinkedDeque<>();
    private static final DateTimeFormatter FMT = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");
    private static final int MAX_ENTRIES = 200;

    private ActivityLog() {
    }

    public static void record(String message) {
        ENTRIES.addLast(LocalDateTime.now().format(FMT) + " | [" + Thread.currentThread().getName() + "] " + message);
        while (ENTRIES.size() > MAX_ENTRIES) {
            ENTRIES.pollFirst();
        }
    }

    public static List<String> recent(int count) {
        List<String> all = new ArrayList<>(ENTRIES);
        return all.subList(Math.max(0, all.size() - count), all.size());
    }
}
