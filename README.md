## Aspect I/O Method handler


![picture](https://img.shields.io/badge/Java-11%E2%80%9325%2B-green)
![picture](https://img.shields.io/badge/aspectj-1.9.25-%23FF453C.svg)

**Log a method's input and output**

This is convinient input/output handler & logger. You can use it to handle and/or log any input and/or output from any method. You can also use this module as Request/Response logger for any controller or REST controller or any other purpose.


![picture](/jlogger/files/jlogger.png)


*Runs on every Java from 11 through 25, including the releases in between, and on newer JDKs. AspectJ weaving with 1.9.25 is supported through Java 25.*

*Module is compatible with Spring 5, you can use it in any from your projects (not only Spring ones) but also you can use it with Spring 5 and org.springframework.http.ResponseEntity class*

---

## Install

Maven:

```xml
<dependency>
    <groupId>com.github.hadasbro</groupId>
    <artifactId>jlogger</artifactId>
    <version>2.0.1</version>
</dependency>
```

Gradle:

```groovy
implementation 'com.github.hadasbro:jlogger:2.0.1'
```

```kotlin
implementation("com.github.hadasbro:jlogger:2.0.1")
```

`@Logger` logs nothing until the aspect is applied. Use one of the setups below.

Load-time weaving: add `org.aspectj:aspectjweaver:1.9.25` (optional dependency of this library; in Gradle `implementation 'org.aspectj:aspectjweaver:1.9.25'`) and start the JVM with `-javaagent` pointing at that jar. This library ships `META-INF/aop-ajc.xml`, which registers `AspectLogger`.

Compile-time weaving: weave your module with `dev.aspectj:aspectj-maven-plugin` and put `com.github.hadasbro:jlogger` in `aspectLibraries`. Do not let `maven-compiler-plugin` compile the same sources afterwards, or it overwrites the woven classes.

Spring: register the aspect as a bean. Spring AOP proxies Spring beans only. Static methods, private methods and self-invocation are not intercepted; use load-time or compile-time weaving for those.

```java
@Configuration
@EnableAspectJAutoProxy
public class JLoggerConfig {
    @Bean
    public AspectLogger aspectLogger() {
        return new AspectLogger();
    }
}
```

Publish with `mvn deploy -P release`. In `settings.xml`, add a server with id `central` and a token from [central.sonatype.com](https://central.sonatype.com). Artifacts are signed with GPG.


---

## Overview

To use this module just simply add a @Logger annotation to your function/method/clousure or rest controller method as below.

```java
class MyController{

    @Logger  // <- add this annotation to start logging method's input and output
    public ResponseEntity<WalletResponseDto> method(){}
    
}
```

You can also set some additional options and customize handling behaviour or even set up your own I/O handller.
    
```java
class MyController{    
    @Logger(
            logResponseDurationTime = true,
            logRequestTime = true,
            timeZone = "UTC",
            includeStackTrace = true,
            filterStackTraceToPackage = "com.github.hadasbro.jlogger",
            logOnlyOnRequestValue = "userId:350",
            logTypes = {Logger.TYPE.REQUEST, Logger.TYPE.RESPONSE},
            loggerHandler = MyOwnhandler.class
    
    )
    public ResponseEntity<WalletResponseDto> method(){}
}
```

The method argument you want to log must implement *LoggableRequest*.

The value you want to log must implement *LoggableResponse*. A Spring `ResponseEntity` is logged when its body implements *LoggableResponse*.

A custom handler must implement *LoggerHandler*.

An exception thrown by the annotated method is propagated to the caller. Logging does not replace it. With `TYPE.ERROR` or `TYPE.ALL`, `logError` runs before the exception is rethrown.

---

## Options

If you don't specify any additional options, module will be working as a simple I/O logger, so every method input and output will be logged to log as "info". You can also customize this behaviour and also set up your own handler as below.

1. logResponseDurationTime [ default: true ] - add/log **duration** (e.g. for REST controller this is gonna be just response time).
	    
    ```java
    @Logger(logResponseDurationTime = true)
    ```
		
2. logRequestTime [ default: true ] - add **request/input datetime** to log.
	
    ```java
    @Logger(logRequestTime = true)
    ```
	
3. timeZone [ default: "UTC" ] - set up timezone for request/input, to be loggeg/handled.
	
    ```java
    @Logger(timeZone = "Europe/Warsaw")
    ```

4. includeStackTrace [ default: false ] - add stack trace to log/handler.
	
    ```java 
    @Logger(includeStackTrace = true)
    ```

5. filterStackTraceToPackage [ default: not settled, no limit ] - limit stack trace log to wanted package only.
	
    ```java
    @Logger(filterStackTraceToPackage = "org.bitbucket.slawekhaa")
    ```

6. logOnlyOnRequestValue - handle/log input **only if** method/function contains param "param" and INPUT.param == value
        
    ```java
    // log only if the request has a field userId whose value is 350
    @Logger(logOnlyOnRequestValue = "userId:350")
    ```

    > You can use this option to log in your REST controller request - responses conditionally, only if input contains required parameter and value*

7. logTypes - log the request, the response, the error, the stack trace, or a combination. `ALL` includes request, response and error. `TRACE` is separate, so a plain `@Logger` does not dump a stack trace.
	
    ```java
    // log or handle request and response, input and output
    @Logger(logTypes = {Logger.TYPE.REQUEST, Logger.TYPE.RESPONSE}) 
    
    // log or handle request/input only
    @Logger(logTypes = Logger.TYPE.REQUEST)

    // log the exception, then rethrow it
    @Logger(logTypes = Logger.TYPE.ERROR)

    // log the stack trace
    @Logger(logTypes = Logger.TYPE.TRACE)
    ```

8. loggerHandler - **declare custom handler** for all I/O action/log

    ```java
    // use your own handler class
    @Logger(loggerHandler = MyOwnhandler.class) 
    
    // handler must implement interface LoggerHandler for example:
    public class MyOwnhandler implements LoggerHandler {
    
        private static String JOIN_SEPARATOR = " | ";
    
        private StringBuilder logResult = new StringBuilder();
    
        // this method will be called first, at the beginnig of Handler creation
        // this is kind of constructor, you can use this method to init your handler
        @Override
        public void init() {}
    
        // this method will be callest last, finally when module finish work
        // this is kind of destructor, you can use this method to finish work, e.g. to log result etc.
        @Override
        public void end() {
            // log to database
            StringUtils.strip(logResult.toString(), JOIN_SEPARATOR);
        }
    
        // this method will be called on request/input and will have an input object injested as a parameter
        @Override
        public void logRequest(LoggableRequest request, LoggerDetails loggerDetails) {
            logResult.append(" request: ").append(request).append(JOIN_SEPARATOR);
        }
    
        // this method will be called on response/output and will have an output object injested as a parameter
        @Override
        public void logResponse(LoggableResponse response, LoggerDetails loggerDetails) {
        
            logResult.append(" response: ").append(response).append(JOIN_SEPARATOR);
        
            if(!loggerDetails.getStackTrace().equals("")) {
                logResult.append(" trace: ").append(loggerDetails.getStackTrace());
            }
        }

        @Override
        public void logError(Throwable error, LoggerDetails loggerDetails) {
            logResult.append(" error: ").append(error).append(JOIN_SEPARATOR);
        }

        @Override
        public void logTrace(LoggerDetails loggerDetails) {
            logResult.append(" trace: ").append(loggerDetails.getStackTrace()).append(JOIN_SEPARATOR);
        }
    }
    ```

    > Above handler class is a simple REST logger, every request & response handled by REST controller methods which are marked as @Logger(loggerHandler = MyOwnhandler.class) will be logged into a log.*

---

## Real example

This is REST controller/service logger example. 
A request whose `id` is 1, and the response of *MyRestController::create*, will be logged.


```java
package org.bitbucket.slawekhaa;

public class UserDto implements LoggableRequest {

    public Integer id;
    public String name;
    
    public String toString(){
        return "id: " + id + ", name" + name;
    }
}

public class Response implements LoggableResponse {

    public Integer status;
    public String message;
    
    Response(Integer status, String message) {
        this.status  = status;
        this.message  = message;
    }
    public String toString(){
        return "status:" + status + ", message: " + message;
    }
}

// example of request:
// {"id":1,"name":"super user}

@RestController
@RequestMapping("/rest/")
class MyRestController {

    @Logger(
        logResponseDurationTime = true,
        logRequestTime = true,
        includeStackTrace = true,
        filterStackTraceToPackage = "org.bitbucket.slawekhaa",
        logOnlyOnRequestValue = "id:1",
        logTypes = Logger.TYPE.ALL, 
        loggerHandler = MyOwnhandler.class

    )
    @RequestMapping(value="create", method = RequestMethod.POST)
    public ResponseEntity<? extends Response> create(@RequestBody UserDto user) {

            // ... do some stuff
            return ResponseEntity.ok(new Response(1, "OK"));

    }
    
}
```


> Result: a request whose field `id` is `1`, and the response of `MyRestController::create`, are passed to `MyOwnhandler`, including a stack trace limited to package `org.bitbucket.slawekhaa`.


    2019-04-01 12:00:28 request: [id: 1, name: super user] | response: [status: 1, message: OK] | duration: 245ms | trace:  ... -> MyRestController.create()
    


## Authors

* **Slawomir Hadas** - *author* - [Github](https://github.com/hadasbro)

