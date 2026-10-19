package com.github.hadasbro.jlogger.testClasses;

import com.github.hadasbro.jlogger.Logger;
import com.github.hadasbro.jlogger.classes.LoggerDetails;
import com.github.hadasbro.jlogger.loggerHandlers.LoggerHandler;
import com.github.hadasbro.jlogger.tagInterfaces.LoggableRequest;
import com.github.hadasbro.jlogger.tagInterfaces.LoggableResponse;
import org.springframework.http.ResponseEntity;

@SuppressWarnings("unused")
public
class TestMyController {

    @Logger(
            logResponseDurationTime = true,
            logRequestTime = true,
            includeStackTrace = false,
            logTypes = Logger.TYPE.ALL,
            loggerHandler = TestOwnHandler.class
    )
    public static TestResponse create(TestUserDto user) {
        return new TestResponse(1, "OK");
    }

    @Logger(loggerHandler = TestOwnHandler.class)
    public static TestResponse fail(TestUserDto user) {
        throw new IllegalStateException("boom");
    }

    @Logger(loggerHandler = BreakingHandler.class)
    public static String okDespiteHandler() {
        return "ok";
    }

    @Logger(logOnlyOnRequestValue = "id:1", loggerHandler = TestOwnHandler.class)
    public static TestResponse createIfId(TestUserDto user) {
        return new TestResponse(1, "OK");
    }

    @Logger(logOnlyOnRequestValue = "id:1", loggerHandler = TestOwnHandler.class)
    public static TestResponse failUnlessId(TestUserDto user) {
        throw new IllegalStateException("boom");
    }

    @Logger(timeZone = "Not/AZone", loggerHandler = TestOwnHandler.class)
    public static String withBadZone() {
        return "ran";
    }

    @Logger(logTypes = Logger.TYPE.ERROR, loggerHandler = TestOwnHandler.class)
    public static void failWithErrorLog(TestUserDto user) {
        throw new IllegalStateException("boom");
    }

    @Logger(logTypes = Logger.TYPE.TRACE, includeStackTrace = false, loggerHandler = TestOwnHandler.class)
    public static String traced() {
        return "ran";
    }

    @Logger(loggerHandler = TestOwnHandler.class)
    public static ResponseEntity<TestResponse> createEntity(TestUserDto user) {
        return new ResponseEntity<TestResponse>(new TestResponse(1, "OK"));
    }

    public static class BreakingHandler implements LoggerHandler {

        @Override
        public void init() {
            throw new IllegalStateException("handler");
        }

        @Override
        public void end() {}

        @Override
        public void logRequest(LoggableRequest request, LoggerDetails loggerDetails) {}

        @Override
        public void logResponse(LoggableResponse response, LoggerDetails loggerDetails) {}
    }

}