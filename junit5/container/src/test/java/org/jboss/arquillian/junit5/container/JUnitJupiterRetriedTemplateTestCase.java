/*
 * JBoss, Home of Professional Open Source
 * Copyright 2026 Red Hat Inc. and/or its affiliates and other contributors
 * by the @authors tag. See the copyright.txt in the distribution for a
 * full listing of individual contributors.
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 * http://www.apache.org/licenses/LICENSE-2.0
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */
package org.jboss.arquillian.junit5.container;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;

import org.jboss.arquillian.junit5.container.fixtures.ClassWithRetriedTemplate;
import org.jboss.arquillian.junit5.extension.RunModeEvent;
import org.jboss.arquillian.test.spi.TestMethodExecutor;
import org.jboss.arquillian.test.spi.TestRunnerAdaptor;
import org.jboss.arquillian.test.spi.event.suite.TestLifecycleEvent;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.platform.launcher.listeners.TestExecutionSummary;
import org.opentest4j.TestAbortedException;

/**
 * Verifies that an extension retrying failed template invocations comes to the same outcome on the client side as in
 * the container. The container is the real {@link JUnitJupiterTestRunner}, run in this JVM.
 */
public class JUnitJupiterRetriedTemplateTestCase extends JUnitTestBaseClass {

    private static final Class<?> FIXTURE_CLASS = ClassWithRetriedTemplate.class;

    @BeforeEach
    public void resetFixture() {
        ClassWithRetriedTemplate.reset();
    }

    @Test
    public void shouldRetryUntilTheAttemptThatPassedInContainer() throws Exception {
        ClassWithRetriedTemplate.failure = new IllegalStateException("Flaky");
        ClassWithRetriedTemplate.failingAttempts = 2;

        assertOutcome(3, 1, 2, 0);
    }

    @Test
    public void shouldFailWhenEveryAttemptFailedInContainer() throws Exception {
        ClassWithRetriedTemplate.failure = new IllegalStateException("Broken");
        ClassWithRetriedTemplate.failingAttempts = 3;

        TestExecutionSummary result = assertOutcome(3, 0, 2, 1);
        Assertions.assertSame(ClassWithRetriedTemplate.failure, result.getFailures().get(0).getException());
    }

    @Test
    public void shouldNotRetryAnAbortedAttempt() throws Exception {
        ClassWithRetriedTemplate.failure = new TestAbortedException("Assumption failed");
        ClassWithRetriedTemplate.failingAttempts = 3;

        assertOutcome(1, 0, 1, 0);
    }

    @Test
    public void shouldNotPassAnAttemptTheContainerNeverRan() throws Exception {
        // The container does not retry a failed @BeforeEach method, but the client side does
        ClassWithRetriedTemplate.beforeEachFailure = new IllegalStateException("Setup failed");

        assertOutcome(0, 0, 2, 1);
    }

    private TestExecutionSummary assertOutcome(int attempts, int succeeded, int aborted, int failed) throws Exception {
        TestRunnerAdaptor adaptor = mock(TestRunnerAdaptor.class);
        executeAllLifeCycles(adaptor);
        doAnswer(invocation -> {
            TestLifecycleEvent event = invocation.getArgument(0);
            if (event instanceof RunModeEvent) {
                ((RunModeEvent) event).setRunAsClient(false);
            } else {
                event.getExecutor().invoke();
            }
            return null;
        }).when(adaptor).fireCustomLifecycle(any(TestLifecycleEvent.class));
        doAnswer(invocation -> new JUnitJupiterTestRunner().execute(FIXTURE_CLASS, "retriedTest"))
                .when(adaptor).test(any(TestMethodExecutor.class));

        TestExecutionSummary result = run(adaptor, FIXTURE_CLASS);

        Assertions.assertEquals(attempts, ClassWithRetriedTemplate.attempts, "attempts in the container");
        Assertions.assertEquals(succeeded, result.getTestsSucceededCount(), "succeeded");
        Assertions.assertEquals(aborted, result.getTestsAbortedCount(), "aborted");
        Assertions.assertEquals(failed, result.getTestsFailedCount(), "failed");
        verify(adaptor, times(1)).test(any(TestMethodExecutor.class));
        return result;
    }
}
