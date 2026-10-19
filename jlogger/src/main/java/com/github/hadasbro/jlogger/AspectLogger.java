package com.github.hadasbro.jlogger;

import com.github.hadasbro.jlogger.classes.LoggerDetails;
import com.github.hadasbro.jlogger.classes.Utils;
import com.github.hadasbro.jlogger.loggerHandlers.DefaultLogger;
import com.github.hadasbro.jlogger.loggerHandlers.LoggerHandler;
import com.github.hadasbro.jlogger.tagInterfaces.LoggableRequest;
import com.github.hadasbro.jlogger.tagInterfaces.LoggableResponse;
import org.aspectj.lang.ProceedingJoinPoint;
import org.aspectj.lang.annotation.Around;
import org.aspectj.lang.annotation.Aspect;
import org.aspectj.lang.annotation.Pointcut;
import org.aspectj.lang.reflect.MethodSignature;

import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.time.DateTimeException;
import java.time.LocalTime;
import java.time.ZoneId;
import java.util.Arrays;
import java.util.function.Predicate;


@Aspect
@SuppressWarnings({
        "redundant",
        "cast",
        "unused",
        "WeakerAccess",
        "RedundantFieldInitialization",
        "unchecked"
})
public class AspectLogger {

    /**
     * LOGGER
     */
    private static final java.util.logging.Logger LOGGER = java.util.logging.Logger.getLogger(DefaultLogger.class.getName());

    /**
     * REQUEST_VALUE_SEPARATOR
     */
    public static final String REQUEST_VALUE_SEPARATOR = ":";

    /**
     * DEFAULT_TIMEZONE
     */
    public static final String DEFAULT_TIMEZONE = "UTC";

    /**
     * Spring 5 ResponseEntity class
     *
     * this class should be considered exceptionally if
     * the project is based on Spring this is very popular
     * response wrapper, allow this class to be
     * checked and logged if exists
     */
    public static final String SPRING_RESPONSE_ENTITY = "org.springframework.http.ResponseEntity";

    @Pointcut(
            "execution(* *(..)) && @annotation(com.github.hadasbro.jlogger.Logger)"
    )
    public void loggerLog() {}

    @Around("loggerLog()")
    public Object around(ProceedingJoinPoint point) throws Throwable {

        LoggerHandler loggerHandlerInstance = null;

        Method method = ((MethodSignature) point.getSignature()).getMethod();

        Logger logParams = method.getAnnotation(Logger.class);

        // logging details

        LoggerDetails loggerDetails = new LoggerDetails();

        // log in response time/duration if settled

        boolean logDuration = logParams.logResponseDurationTime();
        long start = 0;
        if(logDuration){
            start = System.currentTimeMillis();
        }

        Logger.TYPE[] logTypes = logParams.logTypes();
        boolean traceType = Arrays.stream(logTypes).anyMatch(el -> el == Logger.TYPE.TRACE);

        if(logParams.includeStackTrace() || traceType) {
            loggerDetails.setStackTrace(getStackTrace(logParams.filterStackTraceToPackage()));
        }

        // log request time

        if(logParams.logRequestTime()) {
            try {
                ZoneId zone = ZoneId.of(logParams.timeZone());
                loggerDetails.setRequestTime(LocalTime.now(zone));
            } catch (DateTimeException e) {
                LOGGER.warning(e.toString());
            }
        }

        // get log handler class

        Class<? extends LoggerHandler> loggerHandler = logParams.loggerHandler();

        try {
            loggerHandlerInstance = loggerHandler.getDeclaredConstructor().newInstance();
        } catch (
                InstantiationException
                | IllegalAccessException
                | InvocationTargetException
                | NoSuchMethodException e
        ) {
            LOGGER.warning(e.toString());
        }


        /*
            ----- parse RESPONSE -----
         */
        Object jpObj = null;
        Throwable thrown = null;

        try {
            jpObj = point.proceed();
        } catch (Throwable throwable) {
            thrown = throwable;
        }

        /* LoggableResponse */
        LoggableResponse response = null;

        if(jpObj instanceof LoggableResponse){
            response = (LoggableResponse) jpObj;
        } else if(jpObj != null) {

            /*
                exceptionally check if it is Spring5:ResponseEntity class
                and if so, then allow logger for this class as well
             */
            try {
                Class<?> responseEntityClazz = Class.forName(SPRING_RESPONSE_ENTITY);

                if(responseEntityClazz.isInstance(jpObj)) {

                    Object reqBody = responseEntityClazz.getMethod("getBody").invoke(jpObj);

                    if(reqBody instanceof LoggableResponse) {
                        response = (LoggableResponse) reqBody;
                    }
                }
            } catch (ClassNotFoundException ignored) {
                /* there is no ResponseEntity Class in the scope */
            } catch (ReflectiveOperationException e) {
                LOGGER.warning(e.toString());
            }
        }


        /*
            ----- parse REQUEST -----
         */
        LoggableRequest request = null;

        try {

            /* LoggableRequest */
            request = Arrays
                    .stream(
                            point.getArgs()
                    )
                    .filter(
                            obj -> obj instanceof LoggableRequest
                    )
                    .map(
                            obj -> (LoggableRequest) obj
                    )
                    .findFirst()
                    .orElse(null);

        } catch (Throwable throwable) {
            LOGGER.warning(throwable.toString());
        }

        // log only when Rqeuset containg value ...

        String logOnlyOnRequestValue = logParams.logOnlyOnRequestValue();

        if(!logOnlyOnRequestValue.equals("") && request != null) {

            String[] splitted = logOnlyOnRequestValue.split(REQUEST_VALUE_SEPARATOR);

            if(splitted.length == 2){

                try {

                    /*
                        check if request object contains required value and
                        if not, skip logging. The method has already run.
                     */
                    String strFieldValue = Utils.readFieldValue(
                            Utils.getField(request.getClass(), splitted[0].trim()), request
                    );

                    if(strFieldValue != null && !strFieldValue.equals(splitted[1].trim())) {
                        return complete(jpObj, thrown);
                    }

                } catch (IllegalAccessException | IllegalArgumentException e) {
                    LOGGER.warning(String.valueOf(e));
                }
            }
        }


        // check request duration if needed
        if(logDuration){
            loggerDetails.setDuration(System.currentTimeMillis() - start);
        }

        // get log types, log only request, response, both of them, etc.

        Predicate<Logger.TYPE> logAll = el -> el.equals(Logger.TYPE.ALL);
        Predicate<Logger.TYPE> logRequest = el -> el.equals(Logger.TYPE.REQUEST);
        Predicate<Logger.TYPE> logResponse = el -> el.equals(Logger.TYPE.RESPONSE);
        Predicate<Logger.TYPE> logError = el -> el.equals(Logger.TYPE.ERROR);

        if(loggerHandlerInstance != null) {
            try {
                loggerHandlerInstance.init();

                // log request
                if(Arrays.stream(logTypes).anyMatch(logAll.or(logRequest)) && request != null){
                    loggerHandlerInstance.logRequest(request, loggerDetails);
                }

                // log response
                if(Arrays.stream(logTypes).anyMatch(logAll.or(logResponse)) && response != null){
                    loggerHandlerInstance.logResponse(response, loggerDetails);
                }

                if(Arrays.stream(logTypes).anyMatch(logAll.or(logError)) && thrown != null){
                    loggerHandlerInstance.logError(thrown, loggerDetails);
                }

                if(traceType){
                    loggerHandlerInstance.logTrace(loggerDetails);
                }

                loggerHandlerInstance.end();
            } catch (Throwable handlerError) {
                LOGGER.warning(handlerError.toString());
            }
        }

        return complete(jpObj, thrown);

    }

    private Object complete(Object result, Throwable thrown) throws Throwable {
        if(thrown != null) {
            throw thrown;
        }
        return result;
    }

    /**
     * getStackTrace
     *
     * @return String
     */
    protected String getStackTrace() {
        return getStackTrace(null);
    }

    /**
     * getStackTrace
     *
     * @return String
     */
    protected String getStackTrace(String filterToPackage) {

        StackTraceElement[] elements = Thread.currentThread().getStackTrace();

        StringBuilder sb = new StringBuilder();

        for (int i = elements.length - 1; i >= 0; i--) {

            StackTraceElement s = elements[i];

            if(s.getClassName().trim().equalsIgnoreCase(getClass().getName().trim())){
                continue;
            }

            if(filterToPackage != null && !filterToPackage.trim().equals("") && !s.getClassName().contains(filterToPackage)){
                continue;
            }

            sb
                    .append(s.getClassName())
                    .append(".")
                    .append(s.getMethodName())
                    .append("(").append(s.getFileName())
                    .append(":")
                    .append(s.getLineNumber()).append(")")
                    .append(" -> ");
        }

        return Utils.trim(sb.toString(), " -> ");

    }

}