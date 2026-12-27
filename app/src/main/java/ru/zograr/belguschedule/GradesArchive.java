package ru.zograr.belguschedule;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.IOException;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.TimeZone;

/** Bounded, account-local snapshots. No HTML, credentials, cookies, or names of teachers. */
final class GradesArchive {
    static final int MAX_BYTES = 512 * 1024;
    static final long KEEP_MS = 180L * 24 * 60 * 60 * 1000;
    private static final int FORMAT = 1;
    private static final int MAX_TERMS = 3;
    private static final int MAX_WEEKS = 64;
    private static final int MAX_ROWS = 512;
    private static final int MAX_MARKS = 64;
    private final Map<String, Entry> terms = new LinkedHashMap<>();

    static final class Entry {
        final String term;
        final GradesReport report;
        final int expected;
        final long updated;
        final long scanned;

        Entry(String term, GradesReport report, int expected, long updated, long scanned) {
            this.term = term;
            this.report = report;
            this.expected = Math.max(report.weeks.size(), expected);
            this.updated = updated;
            this.scanned = scanned;
        }

        boolean current(long now) {
            if (scanned <= 0 || scanned > now) return false;
            Calendar date = Calendar.getInstance(TimeZone.getTimeZone("Europe/Moscow"));
            date.setTimeInMillis(now);
            String current = ScheduleDataHelper.weekKey(date, false);
            date.setTimeInMillis(scanned);
            return current.equals(ScheduleDataHelper.weekKey(date, false));
        }

        boolean partial() {
            return report.weeks.size() < expected;
        }
    }

    /** The site sometimes switches between slash and dot dates for exactly the same week. */
    static List<GradesReport.Row> find(GradesReport report, String label) {
        if (report == null) return null;
        List<GradesReport.Row> direct = report.weeks.get(label);
        if (direct != null && !direct.isEmpty()) return direct;
        int date = GradesWeek.firstDay(label);
        if (date != 0) {
            for (Map.Entry<String, List<GradesReport.Row>> week : report.weeks.entrySet()) {
                if (!week.getValue().isEmpty() && GradesWeek.firstDay(week.getKey()) == date) return week.getValue();
            }
        }
        return null;
    }

    static List<String> missing(List<String> labels, GradesReport known) {
        if (known == null) return labels;
        List<String> result = new ArrayList<>();
        for (String label : labels) if (find(known, label) == null) result.add(label);
        return result;
    }

    /** A partial or interrupted scan cannot replace a known table with an error or a blank. */
    static Entry merge(Entry old, String term, GradesReport fresh, List<String> calendar, long now) {
        if (old != null && !old.term.equals(term)) old = null;
        GradesReport combined = new GradesReport();
        boolean scan = !calendar.isEmpty();
        // Keep the rest of a known calendar if the journal's picker only returned some options.
        // A completely different calendar with the same semester label starts a new report.
        boolean overlap = !scan;
        if (old != null && scan) {
            for (String label : calendar) {
                if (find(old.report, label) != null) {
                    overlap = true;
                    break;
                }
            }
        }
        if (old != null && overlap) {
            for (String label : old.report.weeks.keySet()) {
                if (find(fresh, label) == null) combined.put(label, old.report.weeks.get(label));
            }
        }
        for (String label : fresh.weeks.keySet()) {
            List<GradesReport.Row> rows = fresh.weeks.get(label);
            if (!rows.isEmpty()) combined.put(label, rows);
        }
        if (combined.weeks.isEmpty()) return old;
        int expected = Math.max(calendar.size(), old != null && overlap ? old.expected : 0);
        long checked = scan ? now : old == null ? 0 : old.scanned;
        long updated = fresh.weeks.isEmpty() && old != null ? old.updated : now;
        return new Entry(term, combined, expected, updated, checked);
    }

    Entry get(String term) {
        return terms.get(term);
    }

    List<Entry> newestFirst() {
        List<Entry> result = new ArrayList<>(terms.values());
        Collections.reverse(result);
        return result;
    }

    void put(Entry entry) {
        if (entry == null || entry.term.isEmpty() || entry.report.weeks.isEmpty()) return;
        terms.remove(entry.term);
        terms.put(entry.term, entry);
        while (terms.size() > MAX_TERMS) terms.remove(terms.keySet().iterator().next());
    }

    boolean prune(long now) {
        int before = terms.size();
        for (Entry entry : new ArrayList<>(terms.values())) {
            if (entry.updated <= 0 || now - entry.updated >= KEEP_MS) terms.remove(entry.term);
        }
        return before != terms.size();
    }

    private static int bounded(int number, int max) throws IOException {
        if (number < 0 || number > max) throw new IOException("Invalid grade count");
        return number;
    }

    byte[] encode() throws IOException {
        ByteArrayOutputStream bytes = new ByteArrayOutputStream();
        try (DataOutputStream out = new DataOutputStream(bytes)) {
            out.writeInt(FORMAT);
            out.writeInt(terms.size());
            for (Entry entry : terms.values()) {
                out.writeUTF(entry.term);
                out.writeLong(entry.updated);
                out.writeLong(entry.scanned);
                out.writeInt(bounded(entry.expected, MAX_WEEKS));
                out.writeInt(bounded(entry.report.weeks.size(), MAX_WEEKS));
                for (Map.Entry<String, List<GradesReport.Row>> week : entry.report.weeks.entrySet()) {
                    out.writeUTF(week.getKey());
                    out.writeInt(bounded(week.getValue().size(), MAX_ROWS));
                    for (GradesReport.Row row : week.getValue()) {
                        out.writeUTF(row.date);
                        out.writeUTF(row.slot);
                        out.writeUTF(row.subject);
                        out.writeBoolean(row.absent);
                        out.writeBoolean(row.closed);
                        out.writeInt(bounded(row.marks.size(), MAX_MARKS));
                        for (String mark : row.marks) out.writeUTF(mark);
                        if (bytes.size() > MAX_BYTES) throw new IOException("Grade archive too large");
                    }
                }
            }
        }
        return bytes.toByteArray();
    }

    static GradesArchive decode(byte[] bytes) throws IOException {
        bounded(bytes.length, MAX_BYTES);
        GradesArchive archive = new GradesArchive();
        try (DataInputStream in = new DataInputStream(new ByteArrayInputStream(bytes))) {
            if (in.readInt() != FORMAT) throw new IOException("Unknown grade archive");
            int count = bounded(in.readInt(), MAX_TERMS);
            for (int i = 0; i < count; i++) {
                String term = in.readUTF();
                long updated = in.readLong();
                long scanned = in.readLong();
                int expected = bounded(in.readInt(), MAX_WEEKS);
                int weeks = bounded(in.readInt(), MAX_WEEKS);
                GradesReport report = new GradesReport();
                for (int w = 0; w < weeks; w++) {
                    String label = in.readUTF();
                    int size = bounded(in.readInt(), MAX_ROWS);
                    List<GradesReport.Row> rows = new ArrayList<>(size);
                    for (int r = 0; r < size; r++) {
                        String date = in.readUTF();
                        String slot = in.readUTF();
                        String subject = in.readUTF();
                        boolean absent = in.readBoolean();
                        boolean closed = in.readBoolean();
                        int n = bounded(in.readInt(), MAX_MARKS);
                        List<String> marks = new ArrayList<>(n);
                        for (int m = 0; m < n; m++) marks.add(in.readUTF());
                        rows.add(new GradesReport.Row(date, slot, subject, marks, absent, closed));
                    }
                    report.put(label, rows);
                }
                archive.put(new Entry(term, report, expected, updated, scanned));
            }
            if (in.read() != -1) throw new IOException("Unexpected grade data");
        }
        return archive;
    }
}
