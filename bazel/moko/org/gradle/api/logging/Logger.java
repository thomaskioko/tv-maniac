package org.gradle.api.logging;

/** Stub of the Gradle type that moko's generator calls; see bazel/moko/BUILD.bazel. */
public interface Logger {
    void warn(String message);
}
