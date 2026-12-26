package ru.zograr.belguschedule;

/** Separate permission to resume a web session from the stored login used to fill the form. */
final class DekanatSession {
    private long revision;

    synchronized long revision() {
        return revision;
    }

    synchronized void end(Runnable removeTimestamp) {
        revision++;
        removeTimestamp.run();
    }

    synchronized void journalOpened(long request, boolean authenticatedOrResumed, Runnable refreshTimestamp) {
        // A reload inside an open journal neither establishes nor revokes permission.
        // Encryption of a previous login may also have completed after an account switch.
        if (request == revision && authenticatedOrResumed) refreshTimestamp.run();
    }
}
