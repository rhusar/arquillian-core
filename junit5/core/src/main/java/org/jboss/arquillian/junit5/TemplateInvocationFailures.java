package org.jboss.arquillian.junit5;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Holds what the test method of a template invocation threw in the container, before any
 * {@link org.junit.jupiter.api.extension.TestExecutionExceptionHandler} had a chance to replace it.
 *
 * <p>Such handlers are registered on the client side too. An extension that retries failed invocations, for example,
 * turns a failure into an abort and decides whether to continue based on the original failure. The client side can only
 * come to the same decision as the container if it is given the original failure as well, rather than the abort.</p>
 *
 * <p>The state is static, because JUnit offers no way to hand an object from an extension to the listener of the
 * launcher running it.</p>
 */
public final class TemplateInvocationFailures {

    private static final Map<String, Throwable> FAILURES = new ConcurrentHashMap<>();

    private TemplateInvocationFailures() {
    }

    static void record(String uniqueId, Throwable failure) {
        FAILURES.put(uniqueId, failure);
    }

    /**
     * Removes and returns what the test method of the given invocation threw.
     *
     * @param uniqueId the unique id of the template invocation
     *
     * @return the original failure or {@code null} if the test method did not throw
     */
    public static Throwable remove(String uniqueId) {
        return FAILURES.remove(uniqueId);
    }
}
