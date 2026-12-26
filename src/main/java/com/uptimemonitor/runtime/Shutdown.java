package com.uptimemonitor.runtime;

import java.lang.System.Logger;
import java.lang.System.Logger.Level;

/** Closes the resources of the process when it ends. */
public final class Shutdown {

    private static final Logger LOG = System.getLogger(Shutdown.class.getName());

    private Shutdown() {
    }

    /** Closes the resources in the given order, so list those that use others first. */
    public static void onExit(AutoCloseable... resources) {
        Runtime.getRuntime().addShutdownHook(new Thread(() -> closeAll(resources), "shutdown"));
    }

    static void closeAll(AutoCloseable... resources) {
        for (AutoCloseable resource : resources) {
            try {
                resource.close();
            } catch (Exception e) {
                // The other resources must be closed anyway.
                LOG.log(Level.ERROR, "Could not close " + resource.getClass().getSimpleName(), e);
            }
        }
    }
}
