/**
 * Logback: the reliable, generic, fast and flexible logging framework.
 * Copyright (C) 1999-2015, QOS.ch. All rights reserved.
 *
 * This program and the accompanying materials are dual-licensed under
 * either the terms of the Eclipse Public License v1.0 as published by
 * the Eclipse Foundation
 *
 *   or (per the licensee's choosing)
 *
 * under the terms of the GNU Lesser General Public License version 2.1
 * as published by the Free Software Foundation.
 */
package ch.qos.logback.access.boolex;

import ch.qos.logback.access.dummy.DummyRequest;
import ch.qos.logback.access.dummy.DummyResponse;
import ch.qos.logback.access.dummy.DummyServerAdapter;
import ch.qos.logback.access.spi.AccessContext;
import ch.qos.logback.access.spi.AccessEvent;
import ch.qos.logback.access.spi.IAccessEvent;
import ch.qos.logback.core.boolex.EvaluationException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Disabled;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assertions.fail;

public class JaninoEventEvaluatorTest {

    final String expectedURL1 = "testUrl1";
    final String expectedURL2 = "testUrl2";
    // Context context = new ContextBase();
    JaninoEventEvaluator evaluator;
    DummyRequest request;
    DummyResponse response;
    DummyServerAdapter serverAdapter;
    AccessContext accessContext = new AccessContext();

    @BeforeEach
    public void setUp() throws Exception {
        evaluator = new JaninoEventEvaluator();
        evaluator.setContext(accessContext);
        request = new DummyRequest();
        response = new DummyResponse();
        serverAdapter = new DummyServerAdapter(request, response);
    }

    // Janino-based evaluation is disabled (CVE-2024-12798)
    @Disabled
    @Test
    public void smoke() throws EvaluationException {
        evaluator.setExpression("event.getProtocol().equals(\"testProtocol\")");
        evaluator.start();
        IAccessEvent ae = new AccessEvent(accessContext, request, response, serverAdapter);
        assertTrue(evaluator.evaluate(ae));
    }

    // Janino-based evaluation is disabled (CVE-2024-12798)
    @Disabled
    @Test
    public void block() throws EvaluationException {
        evaluator.setExpression("String protocol = event.getProtocol();" + "return protocol.equals(\"testProtocol\");");
        evaluator.start();
        IAccessEvent ae = new AccessEvent(accessContext, request, response, serverAdapter);
        assertTrue(evaluator.evaluate(ae));
    }

    @Test
    public void invalidExpression() throws EvaluationException {
        evaluator.setExpression("return true");
        evaluator.start();
        IAccessEvent ae = new AccessEvent(accessContext, request, response, serverAdapter);
        try {
            evaluator.evaluate(ae);
            fail("Was expecting an exception");
        } catch (IllegalStateException e) {
        }
    }

    // CVE-2024-12798: the expression must never be compiled nor executed
    @Test
    public void expressionIsNeverExecuted() throws EvaluationException {
        String key = "JaninoEventEvaluatorTest.sideEffect";
        System.clearProperty(key);
        try {
            evaluator.setExpression("System.setProperty(\"" + key + "\", event.getProtocol()) == null");
            evaluator.start();
            assertFalse(evaluator.isStarted());

            IAccessEvent ae = new AccessEvent(accessContext, request, response, serverAdapter);
            try {
                evaluator.evaluate(ae);
                fail("Was expecting an exception");
            } catch (IllegalStateException e) {
            }
            assertNull(System.getProperty(key));
        } finally {
            System.clearProperty(key);
        }
    }
}
