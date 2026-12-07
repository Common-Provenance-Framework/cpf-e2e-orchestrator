package org.commonprovenanceframework.e2e.assertion;

import org.springframework.stereotype.Component;

import java.time.Duration;

/**
 * Stops the calling thread for some time. It exists so that the tests of checks that wait do not have to
 * wait.
 */
@Component
public class Pause {

    /**
     * Stops the calling thread for the given time. If the thread is interrupted, the method sets the
     * interrupt flag again and throws an exception that names the time.
     *
     * @param duration how long to wait
     */
    public void pause(Duration duration) {
        try {
            Thread.sleep(duration);
        } catch (InterruptedException interrupted) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException(
                    String.format("the wait of %s was interrupted", duration), interrupted);
        }
    }
}
