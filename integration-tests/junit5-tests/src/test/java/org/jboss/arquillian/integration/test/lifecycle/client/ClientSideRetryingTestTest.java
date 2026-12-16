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
package org.jboss.arquillian.integration.test.lifecycle.client;

import static org.jboss.arquillian.integration.test.common.lifecycle.RunsWhere.CLIENT;
import static org.jboss.arquillian.integration.test.lifecycle.api.FileWriterExtension.appendToFile;
import static org.jboss.arquillian.integration.test.lifecycle.api.TestOutcomeRecorder.Outcome.ABORTED;
import static org.jboss.arquillian.integration.test.lifecycle.api.TestOutcomeRecorder.Outcome.SUCCESSFUL;

import java.net.URL;
import java.util.Map;
import java.util.concurrent.atomic.AtomicInteger;

import org.jboss.arquillian.container.test.api.RunAsClient;
import org.jboss.arquillian.integration.test.common.lifecycle.RunsWhere;
import org.jboss.arquillian.integration.test.common.lifecycle.TraceStep;
import org.jboss.arquillian.integration.test.lifecycle.api.AbstractRetryingTest;
import org.jboss.arquillian.integration.test.lifecycle.api.ArquillianIntegrationTest;
import org.jboss.arquillian.integration.test.lifecycle.api.TestOutcomeRecorder;
import org.jboss.arquillian.test.api.ArquillianResource;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.MethodOrderer;
import org.junit.jupiter.api.Order;
import org.junit.jupiter.api.TestMethodOrder;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junitpioneer.jupiter.RetryingTest;

/**
 * Verifies that JUnit Pioneer's {@link RetryingTest} works with {@link RunAsClient @RunAsClient} tests: each
 * attempt gets its own Arquillian lifecycle (enrichment, {@code @BeforeEach} and {@code @AfterEach}), the deployment
 * is created only once, failed attempts are reported as aborted and the retries stop at the first successful attempt.
 */
@ArquillianIntegrationTest({
        @TraceStep(name = "deployment", runsWhere = CLIENT, order = 0),
        @TraceStep(name = "before_all", runsWhere = CLIENT, order = 1),
        // The flaky test fails twice and succeeds on the third attempt
        @TraceStep(name = "before_each", runsWhere = CLIENT, order = 2),
        @TraceStep(name = "flaky_test", runsWhere = CLIENT, order = 3),
        @TraceStep(name = "after_each", runsWhere = CLIENT, order = 4),
        @TraceStep(name = "before_each", runsWhere = CLIENT, order = 5),
        @TraceStep(name = "flaky_test", runsWhere = CLIENT, order = 6),
        @TraceStep(name = "after_each", runsWhere = CLIENT, order = 7),
        @TraceStep(name = "before_each", runsWhere = CLIENT, order = 8),
        @TraceStep(name = "flaky_test", runsWhere = CLIENT, order = 9),
        @TraceStep(name = "after_each", runsWhere = CLIENT, order = 10),
        // The stable test succeeds on the first attempt and is not retried
        @TraceStep(name = "before_each", runsWhere = CLIENT, order = 11),
        @TraceStep(name = "stable_test", runsWhere = CLIENT, order = 12),
        @TraceStep(name = "after_each", runsWhere = CLIENT, order = 13),
        @TraceStep(name = "after_all", runsWhere = CLIENT, order = 14),
})
@RunAsClient
@ExtendWith(TestOutcomeRecorder.class)
@TestMethodOrder(MethodOrderer.OrderAnnotation.class)
class ClientSideRetryingTestTest extends AbstractRetryingTest {

    private static final AtomicInteger FLAKY_ATTEMPTS = new AtomicInteger();

    @ArquillianResource
    private URL url;

    @BeforeAll
    static void beforeAll() {
        appendToFile("before_all");
    }

    @BeforeEach
    void beforeEach() {
        Assertions.assertNotNull(url, "The URL should have been injected before each attempt");
        appendToFile("before_each");
    }

    @Order(1)
    @RetryingTest(3)
    void flakyTest(@ArquillianResource URL parameterUrl) {
        appendToFile("flaky_test");
        Assertions.assertNotNull(url, "The URL should have been injected into the instance of each attempt");
        Assertions.assertNotNull(parameterUrl, "The URL should have been injected as a parameter of each attempt");
        int attempt = FLAKY_ATTEMPTS.incrementAndGet();
        if (attempt < 3) {
            Assertions.fail("Simulated failure of attempt " + attempt);
        }
    }

    @Order(2)
    @RetryingTest(3)
    void stableTest(@ArquillianResource URL parameterUrl) {
        appendToFile("stable_test");
        Assertions.assertNotNull(url, "The URL should have been injected into the instance");
        Assertions.assertNotNull(parameterUrl, "The URL should have been injected as a parameter");
    }

    @AfterEach
    void afterEach() {
        appendToFile("after_each");
    }

    @AfterAll
    static void afterAll() {
        appendToFile("after_all");
        if (RunsWhere.isRunningOnClient()) {
            Assertions.assertEquals(Map.of(
                    "flakyTest [1]", ABORTED,
                    "flakyTest [2]", ABORTED,
                    "flakyTest [3]", SUCCESSFUL,
                    "stableTest [1]", SUCCESSFUL),
                    TestOutcomeRecorder.outcomes(ClientSideRetryingTestTest.class));
        }
    }
}
