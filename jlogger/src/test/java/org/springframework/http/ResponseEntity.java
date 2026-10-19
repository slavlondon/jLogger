package org.springframework.http;

/**
 * Test stand-in for Spring's ResponseEntity. The aspect looks this class up by name.
 */
public class ResponseEntity<T> {

    private final T body;

    public ResponseEntity(T body) {
        this.body = body;
    }

    public T getBody() {
        return body;
    }
}
