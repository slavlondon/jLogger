package com.github.hadasbro.jlogger;

import com.github.hadasbro.jlogger.testClasses.TestMyController;
import com.github.hadasbro.jlogger.testClasses.TestOwnHandler;
import com.github.hadasbro.jlogger.testClasses.TestResponse;
import com.github.hadasbro.jlogger.testClasses.TestUserDto;
import org.junit.Test;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

public class MainTest {

    private static final String LOGGED =
            "<init> request: id: 1, nameTest user |  " +
                    "response: status:1, message: OK | <end>";

    @Test
    public void main() {

        TestUserDto user = new TestUserDto(1, "Test user");

        TestResponse res = TestMyController.create(user);

        assertEquals(LOGGED, TestOwnHandler.ACUMULATED_LOG);
        assertEquals("status:1, message: OK", res.toString());

    }

    @Test(expected = IllegalStateException.class)
    public void exceptionPropagates() {
        TestMyController.fail(new TestUserDto(1, "x"));
    }

    @Test
    public void handlerFailureDoesNotHideResult() {
        assertEquals("ok", TestMyController.okDespiteHandler());
    }

    @Test
    public void logsWhenRequestValueMatches() {
        TestMyController.createIfId(new TestUserDto(1, "Test user"));
        assertEquals(LOGGED, TestOwnHandler.ACUMULATED_LOG);
    }

    @Test
    public void skipsLogWhenRequestValueDoesNotMatch() {
        TestOwnHandler.ACUMULATED_LOG = "";
        TestResponse res = TestMyController.createIfId(new TestUserDto(2, "other"));
        assertEquals("", TestOwnHandler.ACUMULATED_LOG);
        assertEquals("status:1, message: OK", res.toString());
    }

    @Test
    public void logsSpringResponseEntityBody() {
        TestMyController.createEntity(new TestUserDto(1, "Test user"));
        assertEquals(LOGGED, TestOwnHandler.ACUMULATED_LOG);
    }

    @Test(expected = IllegalStateException.class)
    public void exceptionPropagatesWhenFilterSkips() {
        TestMyController.failUnlessId(new TestUserDto(2, "other"));
    }

    @Test
    public void nullFilterFieldDoesNotHideResult() {
        TestResponse res = TestMyController.createIfId(new TestUserDto(null, "other"));
        assertEquals("status:1, message: OK", res.toString());
    }

    @Test
    public void badTimeZoneDoesNotSkipMethod() {
        assertEquals("ran", TestMyController.withBadZone());
    }

    @Test
    public void logsErrorAndRethrows() {
        try {
            TestMyController.failWithErrorLog(new TestUserDto(1, "x"));
            throw new AssertionError("expected IllegalStateException");
        } catch (IllegalStateException e) {
            assertEquals("boom", e.getMessage());
        }
        assertEquals(
                "<init> error: java.lang.IllegalStateException: boom | <end>",
                TestOwnHandler.ACUMULATED_LOG
        );
    }

    @Test
    public void logsTrace() {
        assertEquals("ran", TestMyController.traced());
        String log = TestOwnHandler.ACUMULATED_LOG;
        assertTrue(log.startsWith("<init> trace: "));
        assertTrue(log.contains("TestMyController.traced"));
        assertTrue(log.endsWith(" | <end>"));
    }
}