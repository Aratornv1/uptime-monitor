package com.uptimemonitor.runtime;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;

class ShutdownTest {

    @Test
    void closesEveryResourceInOrderEvenAfterAnError() {
        List<String> closed = new ArrayList<>();

        Shutdown.closeAll(
                () -> closed.add("checks"),
                () -> {
                    throw new IllegalStateException("broken");
                },
                () -> closed.add("database"));

        assertEquals(List.of("checks", "database"), closed);
    }
}
