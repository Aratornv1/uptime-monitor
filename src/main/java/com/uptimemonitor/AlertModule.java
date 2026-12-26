package com.uptimemonitor;

import com.uptimemonitor.alert.AlertSender;
import com.uptimemonitor.alert.LogSender;
import com.uptimemonitor.alert.Notifier;
import com.uptimemonitor.alert.Outbox;
import com.uptimemonitor.alert.TelegramSender;
import com.uptimemonitor.config.Config;
import com.uptimemonitor.db.Database;
import com.uptimemonitor.runtime.PeriodicTask;
import java.time.Duration;

/** Connects the parts that send alerts. */
final class AlertModule {

    private AlertModule() {
    }

    /** Returns what stops the sending: first the task, then the sender that it uses. */
    static AutoCloseable start(Config config, Database database) {
        AlertSender sender = config.telegram()
                .<AlertSender>map(telegram ->
                        new TelegramSender(TelegramSender.TELEGRAM, telegram.token(), telegram.chatId()))
                .orElseGet(LogSender::new);
        Notifier notifier = new Notifier(new Outbox(database), sender);
        PeriodicTask task = PeriodicTask.start("notifier", Duration.ZERO, Duration.ofSeconds(5), notifier::sendDue);
        return () -> {
            task.close();
            sender.close();
        };
    }
}
