package com.uptimemonitor.alert;

import static org.junit.jupiter.api.Assertions.assertEquals;

import com.uptimemonitor.check.CheckError;
import com.uptimemonitor.db.Database;
import com.uptimemonitor.db.TestDatabase;
import com.uptimemonitor.incident.IncidentRepository;
import com.uptimemonitor.monitor.Monitor;
import com.uptimemonitor.monitor.MonitorRepository;
import java.net.URI;
import java.sql.ResultSet;
import java.sql.Statement;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class NotifierTest {

    private static final Instant START = Instant.parse("2026-12-26T10:00:00Z");

    private final Database database = TestDatabase.migrated();
    private final List<String> sent = new ArrayList<>();
    private boolean telegramIsDown;

    private final Notifier notifier = new Notifier(database, new Outbox(), message -> {
        if (telegramIsDown) {
            throw new SendFailedException("Telegram is unavailable");
        }
        sent.add(message);
    });

    @BeforeEach
    void createAnIncidentThatIsOver() {
        database.withConnection(connection -> {
            Monitor monitor = new MonitorRepository().create(connection,
                    Monitor.withDefaults(Monitor.UNSAVED_ID, "Shop", URI.create("https://example.com")));
            IncidentRepository incidents = new IncidentRepository();
            long id = incidents.open(connection, monitor.id(), START, CheckError.DNS_ERROR);
            new AlertRepository().queue(connection, id, AlertKind.DOWN);
            incidents.closeOpen(connection, monitor.id(), START.plusSeconds(3900));
            new AlertRepository().queue(connection, id, AlertKind.RECOVERED);
            return null;
        });
    }

    @AfterEach
    void closeDatabase() {
        notifier.close();
        database.close();
    }

    @Test
    void sendsBothAlertsInOrderAndOnlyOnce() throws InterruptedException {
        notifier.sendDue();
        notifier.sendDue();
        notifier.sendDue();

        assertEquals(List.of(
                "Shop is down\nSince: 26 Dec 2026, 10:00 UTC\nReason: dns error",
                "Shop is working again\nDowntime: 1 h 5 min"), sent);
    }

    @Test
    void keepsAnAlertDuringAnOutage() throws InterruptedException {
        telegramIsDown = true;
        notifier.sendDue();
        notifier.sendDue();

        assertEquals("1", query("SELECT attempts FROM alerts WHERE kind = 'DOWN'"));
        assertEquals("0", query("SELECT attempts FROM alerts WHERE kind = 'RECOVERED'"));
        assertEquals("t", query("SELECT next_attempt_at > now() + interval '20 s' FROM alerts WHERE kind = 'DOWN'"));

        telegramIsDown = false;
        execute("UPDATE alerts SET next_attempt_at = now()");
        notifier.sendDue();
        notifier.sendDue();

        assertEquals(2, sent.size());
    }

    @Test
    void waitsLongerAfterEveryFailure() {
        assertEquals(Duration.ofSeconds(30), RetryPolicy.delay(0, Duration.ZERO));
        assertEquals(Duration.ofSeconds(120), RetryPolicy.delay(2, Duration.ZERO));
        assertEquals(Duration.ofHours(1), RetryPolicy.delay(500, Duration.ZERO));
        assertEquals(Duration.ofSeconds(90), RetryPolicy.delay(0, Duration.ofSeconds(90)));
    }

    private void execute(String sql) {
        database.withConnection(connection -> {
            try (Statement statement = connection.createStatement()) {
                return statement.execute(sql);
            }
        });
    }

    private String query(String sql) {
        return database.withConnection(connection -> {
            try (Statement statement = connection.createStatement(); ResultSet rows = statement.executeQuery(sql)) {
                rows.next();
                return rows.getString(1);
            }
        });
    }
}
