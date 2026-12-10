package org.gradle.api.tasks.util;

/** Stub of the Gradle type that moko's generator calls; see bazel/moko/BUILD.bazel. */
public interface PatternFilterable {
    PatternFilterable include(String... includes);
}
