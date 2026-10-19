package com.github.hadasbro.jlogger.loggerHandlers;

import com.github.hadasbro.jlogger.classes.LoggerDetails;
import com.github.hadasbro.jlogger.tagInterfaces.LoggableRequest;
import com.github.hadasbro.jlogger.tagInterfaces.LoggableResponse;

@SuppressWarnings("unused")
public interface LoggerHandler {
    void init();
    void end();
    <S extends LoggableRequest> void logRequest(S request, LoggerDetails loggerDetails);
    <T extends LoggableResponse> void logResponse(T response, LoggerDetails loggerDetails);

    /**
     * Called when the method throws and ERROR or ALL is selected.
     * The exception is rethrown after this returns.
     */
    default void logError(Throwable error, LoggerDetails loggerDetails) {}

    /**
     * Called when TRACE is selected.
     */
    default void logTrace(LoggerDetails loggerDetails) {}
}
