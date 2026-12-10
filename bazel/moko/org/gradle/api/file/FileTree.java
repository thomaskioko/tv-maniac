package org.gradle.api.file;

import java.io.File;
import java.util.Set;
import org.gradle.api.Action;
import org.gradle.api.tasks.util.PatternFilterable;

/** Stub of the Gradle type that moko's generator calls; see bazel/moko/BUILD.bazel. */
public interface FileTree {
    FileTree matching(Action<? super PatternFilterable> filter);

    Set<File> getFiles();
}
