import org.gradle.api.file.ArchiveOperations
import org.gradle.api.file.FileSystemOperations
import java.net.URI
import java.nio.file.Files
import java.nio.file.StandardCopyOption
import java.security.MessageDigest
import javax.inject.Inject

abstract class FetchSentryCocoa : DefaultTask() {
    @get:Input
    abstract val url: Property<String>

    @get:Input
    abstract val sha256: Property<String>

    @get:Input
    abstract val slice: Property<String>

    @get:OutputDirectory
    abstract val outputDirectory: DirectoryProperty

    @get:Inject
    abstract val archives: ArchiveOperations

    @get:Inject
    abstract val files: FileSystemOperations

    @TaskAction
    fun fetch() {
        val zip = temporaryDir.resolve("Sentry.xcframework.zip")
        URI(url.get()).toURL().openStream().use { Files.copy(it, zip.toPath(), StandardCopyOption.REPLACE_EXISTING) }
        val digest = MessageDigest.getInstance("SHA-256").digest(zip.readBytes()).joinToString("") { "%02x".format(it) }
        check(digest == sha256.get()) { "Sentry.xcframework.zip has SHA-256 $digest, expected ${sha256.get()}" }
        files.delete { delete(outputDirectory) }
        files.copy {
            from(archives.zipTree(zip)) { include("Sentry.xcframework/${slice.get()}/**") }
            into(outputDirectory)
        }
    }
}

val sentryCocoaVersion = "9.30.2"
val sentryCocoaSlice = "ios-arm64_x86_64-simulator"

tasks.register<FetchSentryCocoa>("fetchSentryCocoa") {
    url.set("https://github.com/getsentry/sentry-cocoa/releases/download/$sentryCocoaVersion/Sentry.xcframework.zip")
    sha256.set("593897dbdee24febeef45208b13960a4b389c5dbd25f64b1b3cb94c30291ed55")
    slice.set(sentryCocoaSlice)
    outputDirectory.set(layout.buildDirectory.dir("sentry-cocoa"))
}

val sentryCocoaFrameworkDir = layout.buildDirectory.dir("sentry-cocoa/Sentry.xcframework/$sentryCocoaSlice").get().asFile.path
val developerDir = providers.exec { commandLine("xcode-select", "-p") }.standardOutput.asText.map { it.trim() }

val sentryCocoaMacLinkerOpts = developerDir.map { developer ->
    listOf(
        "-F", sentryCocoaFrameworkDir,
        "-L", "$developer/Toolchains/XcodeDefault.xctoolchain/usr/lib/swift/iphonesimulator",
        "-rpath", "/usr/lib/swift",
    )
}

extra["sentryCocoaLinkerOpts"] = providers.systemProperty("os.name").flatMap { osName ->
    if (osName.startsWith("Mac")) sentryCocoaMacLinkerOpts else providers.provider { emptyList<String>() }
}
