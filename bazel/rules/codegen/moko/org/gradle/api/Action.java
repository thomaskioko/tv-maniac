package org.gradle.api;

/** Stub of the Gradle type that moko's generator calls; see BUILD.bazel. */
public interface Action<T> {
    void execute(T target);
}
