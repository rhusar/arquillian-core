package org.jboss.arquillian.junit5;

import java.util.Collection;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;

/**
 * Wraps the exceptions collected while running a test in the container, keyed by the unique id of the test they
 * were reported for. It carries the exceptions of a failed test as well as of a test that was aborted, for example
 * by a failed assumption, and is unwrapped again on the client side.
 */
public class IdentifiedTestException extends RuntimeException {
    private static final long serialVersionUID = 1L;

    private final Map<String, Throwable> collectedExceptions;

    // The unique ids of all tests that ran in the container, or null if unknown
    private final Set<String> executedTests;

    public IdentifiedTestException(Map<String, Throwable> exceptions) {
        this(exceptions, null);
    }

    /**
     * @param exceptions    the collected exceptions, keyed by the unique id of the test
     * @param executedTests the unique ids of all tests that ran, including the successful ones, or {@code null} if
     *                      unknown
     */
    public IdentifiedTestException(Map<String, Throwable> exceptions, Collection<String> executedTests) {
        super(exceptions.values().stream().findFirst().orElse(null));
        this.collectedExceptions = exceptions;
        this.executedTests = executedTests == null ? null : new HashSet<>(executedTests);
    }

    public Map<String, Throwable> getCollectedExceptions() {
        return collectedExceptions;
    }

    /**
     * Returns whether the given test is known not to have run in the container.
     */
    boolean isKnownNotExecuted(String uniqueId) {
        return executedTests != null && !executedTests.contains(uniqueId);
    }

    @Override
    public String toString() {
        return "IdentifiedTestException [collectedExceptions=" + collectedExceptions + "]";
    }
}
