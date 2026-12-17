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
package org.jboss.arquillian.junit5.container.fixtures;

import java.util.Iterator;
import java.util.Spliterators;
import java.util.stream.Stream;
import java.util.stream.StreamSupport;

import org.junit.jupiter.api.extension.ExtensionContext;
import org.junit.jupiter.api.extension.TestExecutionExceptionHandler;
import org.junit.jupiter.api.extension.TestTemplateInvocationContext;
import org.junit.jupiter.api.extension.TestTemplateInvocationContextProvider;
import org.opentest4j.TestAbortedException;

/**
 * Runs a test template up to three times until it does not fail, reporting the failed attempts before the last one as
 * aborted. A genuine abort is not retried. This is how retry extensions such as JUnit Pioneer's work.
 */
public class RetryExtension implements TestTemplateInvocationContextProvider, TestExecutionExceptionHandler {

    private static final int MAX_ATTEMPTS = 3;

    @Override
    public boolean supportsTestTemplate(ExtensionContext context) {
        return true;
    }

    @Override
    public Stream<TestTemplateInvocationContext> provideTestTemplateInvocationContexts(ExtensionContext context) {
        Attempts attempts = new Attempts();
        store(context).put(Attempts.class, attempts);
        return StreamSupport.stream(Spliterators.spliteratorUnknownSize(attempts, 0), false);
    }

    @Override
    public void handleTestExecutionException(ExtensionContext context, Throwable throwable) throws Throwable {
        Attempts attempts = store(context).get(Attempts.class, Attempts.class);
        if (throwable instanceof TestAbortedException || attempts.started == MAX_ATTEMPTS) {
            throw throwable;
        }
        attempts.retry = true;
        throw new TestAbortedException("Attempt " + attempts.started + " failed, will retry", throwable);
    }

    private static ExtensionContext.Store store(ExtensionContext context) {
        return context.getStore(ExtensionContext.Namespace.create(RetryExtension.class));
    }

    private static class Attempts implements Iterator<TestTemplateInvocationContext> {
        private int started;
        private boolean retry = true;

        @Override
        public boolean hasNext() {
            return retry;
        }

        @Override
        public TestTemplateInvocationContext next() {
            started++;
            retry = false;
            return new TestTemplateInvocationContext() {
            };
        }
    }
}
