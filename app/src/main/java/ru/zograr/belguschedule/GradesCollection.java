package ru.zograr.belguschedule;

/** UI-thread state for the last requested table, including an incomplete or failed refresh. */
final class GradesCollection<T> {
    private int version;
    private T rows;

    int begin() {
        rows = null;
        return ++version;
    }

    void cancel() {
        version++;
    }

    boolean current(int request) {
        return request == version;
    }

    boolean publish(int request, T value) {
        if (!current(request)) return false;
        rows = value;
        return true;
    }

    T last() {
        return rows;
    }
}
