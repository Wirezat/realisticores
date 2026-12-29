package de.wirezat.realisticores.worldgen;

import java.util.concurrent.Executor;
import java.util.concurrent.ForkJoinPool;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/** Background threads for surveys and map searches, and the log of failed background tasks. */
public final class Surveys {
    private static final Logger LOGGER = LoggerFactory.getLogger(Surveys.class);
    private static final Executor EXECUTOR = new ForkJoinPool(1);
    private static final Executor MAP_EXECUTOR =
            new ForkJoinPool(Math.max(1, Runtime.getRuntime().availableProcessors() / 2));

    private Surveys() {
    }

    /**
     * Gives the background thread for surveys such as the locate command.
     *
     * @return executor with one thread
     */
    public static Executor executor() {
        return EXECUTOR;
    }

    /**
     * Gives the background threads for the searches of survey maps.
     *
     * @return executor with half as many threads as the machine has processors, at least one
     */
    public static Executor mapExecutor() {
        return MAP_EXECUTOR;
    }

    /**
     * Logs the failure of a background task; meant for {@link java.util.concurrent.CompletableFuture#whenComplete}.
     *
     * @param result result of the task, ignored
     * @param failure what went wrong, or null if the task succeeded
     */
    public static void logFailure(Object result, Throwable failure) {
        if (failure != null) {
            LOGGER.error("Background survey task failed", failure);
        }
    }
}
