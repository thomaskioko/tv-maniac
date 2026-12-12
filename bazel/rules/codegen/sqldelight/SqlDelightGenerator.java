package tvmaniac.bazel.sqldelight;

import app.cash.sqldelight.core.SqlDelightCompilationUnit;
import app.cash.sqldelight.core.SqlDelightDatabaseName;
import app.cash.sqldelight.core.SqlDelightDatabaseProperties;
import app.cash.sqldelight.core.SqlDelightEnvironment;
import app.cash.sqldelight.core.SqlDelightSourceFolder;
import app.cash.sqldelight.dialect.api.SqlDelightDialect;
import java.io.File;
import java.io.IOException;
import java.io.OutputStream;
import java.lang.reflect.Constructor;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.ServiceLoader;
import java.util.Set;
import java.util.stream.Stream;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;
import kotlin.Unit;
import kotlin.jvm.internal.DefaultConstructorMarker;

/**
 * Generates the Kotlin of one SQLDelight database into a srcjar, as the Gradle task GenerateInterfaces does.
 *
 * <p>SQLDelight ships only a Gradle plugin, so this calls its compiler API, which is internal: the version is
 * pinned in MODULE.bazel, and the output must match Gradle's.
 *
 * <p>Arguments: --package, --class-name, --module-name, --dialect (such as sqlite_3_25), --source-folder, --srcjar.
 */
public final class SqlDelightGenerator {
    public static void main(String[] args) throws Exception {
        Map<String, String> flags = new HashMap<>();
        for (int index = 0; index + 1 < args.length; index += 2) flags.put(args[index], args[index + 1]);
        File sourceFolder = new File(flags.get("--source-folder")).getAbsoluteFile();
        File outDir = Files.createTempDirectory("sqldelight").toFile();
        SqlDelightCompilationUnit unit = new CommonMainUnit(sourceFolder, outDir);
        SqlDelightDatabaseProperties properties = new Properties(
            // The project directory, as in Gradle: src/commonMain/sqldelight is three levels below it.
            flags.get("--package"), flags.get("--class-name"), unit, sourceFolder.getParentFile().getParentFile().getParentFile());

        // Gradle passes null lists and mask 96, so the environment computes them from the source folders.
        Constructor<SqlDelightEnvironment> constructor = SqlDelightEnvironment.class.getDeclaredConstructor(
            SqlDelightDatabaseProperties.class, SqlDelightCompilationUnit.class, boolean.class,
            SqlDelightDialect.class, String.class, List.class, List.class, int.class, DefaultConstructorMarker.class);
        SqlDelightEnvironment environment = constructor.newInstance(
            properties, unit, true, dialect(flags.get("--dialect")), flags.get("--module-name"), null, null, 96, null);
        // The messages are timings, which Gradle logs at info level.
        SqlDelightEnvironment.CompilationStatus status = environment.generateSqlDelightFiles(message -> Unit.INSTANCE);
        if (status instanceof SqlDelightEnvironment.CompilationStatus.Failure failure) {
            failure.getErrors().forEach(System.err::println);
            System.exit(1);
        }
        writeSrcjar(outDir.toPath(), Path.of(flags.get("--srcjar")));
    }

    /** The dialect from its jar, such as sqlite-3-25-dialect for sqlite_3_25: each dialect jar also lists the older dialects it extends. */
    private static SqlDelightDialect dialect(String name) {
        String jarPrefix = name.replace('_', '-') + "-dialect-";
        for (SqlDelightDialect dialect : ServiceLoader.load(SqlDelightDialect.class)) {
            String jar = new File(dialect.getClass().getProtectionDomain().getCodeSource().getLocation().getPath()).getName();
            if (jar.startsWith(jarPrefix)) return dialect;
        }
        throw new IllegalArgumentException("no SQLDelight dialect named " + name + " is in the generator");
    }

    private static void writeSrcjar(Path dir, Path srcjar) throws IOException {
        try (OutputStream out = Files.newOutputStream(srcjar); ZipOutputStream zip = new ZipOutputStream(out);
             Stream<Path> files = Files.walk(dir)) {
            for (Path file : (Iterable<Path>) files.filter(Files::isRegularFile).sorted()::iterator) {
                ZipEntry entry = new ZipEntry(dir.relativize(file).toString());
                entry.setTime(0);
                zip.putNextEntry(entry);
                Files.copy(file, zip);
                zip.closeEntry();
            }
        }
    }

    private record Folder(File getFolder, boolean getDependency) implements SqlDelightSourceFolder {}

    private record CommonMainUnit(File folder, File getOutputDirectoryFile) implements SqlDelightCompilationUnit {
        @Override public String getName() { return "commonMain"; }
        @Override public Set<SqlDelightSourceFolder> getSourceFolders() { return Set.of(new Folder(folder, false)); }
    }

    /** The defaults of the Gradle extension's SqlDelightDatabase. */
    private record Properties(String getPackageName, String getClassName, SqlDelightCompilationUnit unit, File getRootDirectory)
        implements SqlDelightDatabaseProperties {
        @Override public List<SqlDelightCompilationUnit> getCompilationUnits() { return List.of(unit); }
        @Override public List<SqlDelightDatabaseName> getDependencies() { return List.of(); }
        @Override public boolean getDeriveSchemaFromMigrations() { return false; }
        @Override public boolean getTreatNullAsUnknownForEquality() { return false; }
        @Override public boolean getGenerateAsync() { return false; }
        @Override public boolean getExpandSelectStar() { return true; }
    }
}
