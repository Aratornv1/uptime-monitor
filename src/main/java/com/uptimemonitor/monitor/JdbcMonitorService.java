package com.uptimemonitor.monitor;

import com.uptimemonitor.db.Database;
import java.util.Optional;

/** Keeps monitors in the database. */
public final class JdbcMonitorService implements MonitorService {

    private final Database database;
    private final MonitorRepository monitors = new MonitorRepository();
    private final MonitorSchedule schedule = new MonitorSchedule();

    public JdbcMonitorService(Database database) {
        this.database = database;
    }

    @Override
    public Listing list() {
        return database.withConnection(
                connection -> new Listing(monitors.findAll(connection), schedule.findPausedIds(connection)));
    }

    @Override
    public Optional<Monitor> find(long id) {
        return database.withConnection(connection -> monitors.find(connection, id));
    }

    @Override
    public void create(Monitor monitor) {
        database.withConnection(connection -> monitors.create(connection, monitor));
    }

    @Override
    public boolean update(Monitor monitor) {
        return database.withConnection(connection -> monitors.update(connection, monitor));
    }

    @Override
    public boolean pause(long id) {
        return database.withConnection(connection -> schedule.pause(connection, id));
    }

    @Override
    public boolean resume(long id) {
        return database.withConnection(connection -> schedule.resume(connection, id));
    }

    @Override
    public boolean delete(long id) {
        return database.withConnection(connection -> monitors.delete(connection, id));
    }
}
