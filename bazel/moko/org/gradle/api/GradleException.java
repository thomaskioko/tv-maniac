package org.gradle.api;

/** Stub of the Gradle type that moko's generator calls; see bazel/moko/BUILD.bazel. */
public class GradleException extends RuntimeException {
    public GradleException(String message) {
        super(message);
    }

    public GradleException(String message, Throwable cause) {
        super(message, cause);
    }
}
