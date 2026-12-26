package com.uptimemonitor.maintenance;

import com.uptimemonitor.db.Database;
import java.lang.System.Logger;
import java.lang.System.Logger.Level;
import java.sql.PreparedStatement;
import java.time.Clock;
import java.time.Duration;
import java.time.ZoneOffset;

/** Deletes old check results, so the database does not grow forever. Incidents and daily numbers are kept. */
public final class CheckCleanup {

    static final Duration RETENTION = Duration.ofDays(35);
    static final int BATCH_SIZE = 5_000;

    private static final Logger LOG = System.getLogger(CheckCleanup.class.getName());

    private final Database database;
    private final Clock clock;

    public CheckCleanup(Database database, Clock clock) {
        this.database = database;
        this.clock = clock;
    }

    /** Deletes in small batches, so no transaction is long. Returns the number of deleted rows. */
    public int run() {
        int total = 0;
        int deleted;
        do {
            deleted = deleteBatch();
            total += deleted;
        } while (deleted == BATCH_SIZE);
        if (total > 0) {
            LOG.log(Level.INFO, "Deleted " + total + " old check results");
        }
        return total;
    }

    private int deleteBatch() {
        return database.withConnection(connection -> {
            try (PreparedStatement statement = connection.prepareStatement(
                    "DELETE FROM checks WHERE id IN (SELECT id FROM checks WHERE checked_at < ? LIMIT ?)")) {
                statement.setObject(1, clock.instant().minus(RETENTION).atOffset(ZoneOffset.UTC));
                statement.setInt(2, BATCH_SIZE);
                return statement.executeUpdate();
            }
        });
    }
}
