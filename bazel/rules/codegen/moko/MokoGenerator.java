package tvmaniac.bazel.moko;

import com.squareup.kotlinpoet.ClassName;
import com.squareup.kotlinpoet.FileSpec;
import com.squareup.kotlinpoet.FunSpec;
import com.squareup.kotlinpoet.KModifier;
import com.squareup.kotlinpoet.ParameterizedTypeName;
import com.squareup.kotlinpoet.PropertySpec;
import com.squareup.kotlinpoet.TypeName;
import com.squareup.kotlinpoet.TypeSpec;
import dev.icerock.gradle.MRVisibility;
import dev.icerock.gradle.MRVisibilityKt;
import dev.icerock.gradle.generator.Constants;
import dev.icerock.gradle.generator.FlatPropertiesGenerationStrategy;
import dev.icerock.gradle.generator.PlatformResourceGenerator;
import dev.icerock.gradle.generator.ResourceTypeGenerator;
import dev.icerock.gradle.generator.ResourcesFiles;
import dev.icerock.gradle.generator.ResourcesGenerator;
import dev.icerock.gradle.generator.container.AppleContainerGenerator;
import dev.icerock.gradle.generator.container.NOPContainerGenerator;
import dev.icerock.gradle.generator.resources.NOPResourceGenerator;
import dev.icerock.gradle.generator.resources.plural.ApplePluralResourceGenerator;
import dev.icerock.gradle.generator.resources.plural.PluralResourceGenerator;
import dev.icerock.gradle.generator.resources.string.AppleStringResourceGenerator;
import dev.icerock.gradle.generator.resources.string.StringResourceGenerator;
import dev.icerock.gradle.metadata.container.ContainerMetadata;
import dev.icerock.gradle.metadata.container.ResourceType;
import dev.icerock.gradle.metadata.resource.PluralMetadata;
import dev.icerock.gradle.metadata.resource.StringMetadata;
import java.io.File;
import java.io.IOException;
import java.io.OutputStream;
import java.nio.file.FileSystems;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Stream;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;
import kotlin.Unit;
import kotlin.jvm.JvmClassMappingKt;
import kotlin.jvm.functions.Function1;
import org.gradle.api.Action;
import org.gradle.api.file.FileTree;
import org.gradle.api.logging.Logger;
import org.gradle.api.tasks.util.PatternFilterable;

/**
 * Generates the moko-resources code of a module for commonMain and the iOS simulator, as Gradle's
 * generateMRcommonMain and generateMRiosSimulatorArm64Main tasks do, with moko's own generator classes.
 *
 * <p>Only strings and plurals: the module has no other moko resources, and the tool fails if one appears.
 * With --resource-keys it also writes StringResourceKey and PluralsResourceKey, as the convention plugin's
 * generateMokoStrings task does.
 *
 * <p>Arguments: --package, --class-name, --visibility, --strict-line-breaks, --bundle-id,
 * --base-localization-region, --resources-dir, --resource-keys, --common-srcjar, --ios-srcjar, --resources-zip.
 */
public final class MokoGenerator {
    private static final String COMMON = "commonMain";
    private static final String IOS = "iosSimulatorArm64Main";

    public static void main(String[] args) throws IOException {
        Map<String, String> flags = new HashMap<>();
        for (int index = 0; index + 1 < args.length; index += 2) flags.put(args[index], args[index + 1]);
        String packageName = flags.get("--package");
        String className = flags.get("--class-name");
        boolean strictLineBreaks = Boolean.parseBoolean(flags.get("--strict-line-breaks"));
        String region = flags.get("--base-localization-region");
        KModifier modifier = MRVisibilityKt.toModifier(MRVisibility.valueOf(flags.get("--visibility")));
        File resourcesDir = new File(flags.get("--resources-dir")).getAbsoluteFile();
        checkOnlyStringsAndPlurals(resourcesDir);

        Path work = Files.createTempDirectory("moko");
        File commonSources = work.resolve("common").toFile();
        File iosSources = work.resolve("ios").toFile();
        File resources = work.resolve("res").toFile();
        Logger logger = message -> System.err.println("warning: " + message);
        DirTree common = new DirTree(resourcesDir, List.of());

        List<ContainerMetadata> metadata = new ResourcesGenerator(
            logger, new NOPContainerGenerator(),
            List.of(
                strings(packageName, modifier, strictLineBreaks, new NOPResourceGenerator<>()),
                plurals(packageName, modifier, strictLineBreaks, new NOPResourceGenerator<>())),
            packageName, className, COMMON, modifier, commonSources
        ).generateCommonKotlin(new ResourcesFiles(new ResourcesFiles.SourceSetResources(COMMON, common), List.of()), List.of());

        ResourcesGenerator ios = new ResourcesGenerator(
            logger, new AppleContainerGenerator(flags.get("--bundle-id")),
            List.of(
                strings(packageName, modifier, strictLineBreaks, new AppleStringResourceGenerator(region, resources)),
                plurals(packageName, modifier, strictLineBreaks, new ApplePluralResourceGenerator(region, resources))),
            packageName, className, IOS, modifier, iosSources);
        ResourcesFiles iosFiles = new ResourcesFiles(
            new ResourcesFiles.SourceSetResources(IOS, new DirTree(new File(resourcesDir.getParentFile().getParentFile(), IOS + "/moko-resources"), List.of())),
            List.of(new ResourcesFiles.SourceSetResources(COMMON, common)));
        ios.generateResources(ios.generateTargetKotlin(iosFiles, metadata));

        if (Boolean.parseBoolean(flags.get("--resource-keys"))) {
            writeResourceKeys(new File(commonSources, packageName.replace('.', '/')), packageName, commonSources);
        }
        zip(commonSources.toPath(), Path.of(flags.get("--common-srcjar")));
        zip(iosSources.toPath(), Path.of(flags.get("--ios-srcjar")));
        zip(resources.toPath(), Path.of(flags.get("--resources-zip")));
    }

    private static ResourceTypeGenerator<StringMetadata> strings(
        String packageName, KModifier modifier, boolean strictLineBreaks, PlatformResourceGenerator<StringMetadata> platform) {
        return new ResourceTypeGenerator<>(
            new FlatPropertiesGenerationStrategy<>(), Constants.INSTANCE.getStringResourceName(), ResourceType.STRINGS,
            JvmClassMappingKt.getKotlinClass(StringMetadata.class), modifier, new StringResourceGenerator(strictLineBreaks),
            platform, include("**/strings*.xml"), packageName, ResourceTypeGenerator.DEFAULT_BATCH_SIZE);
    }

    private static ResourceTypeGenerator<PluralMetadata> plurals(
        String packageName, KModifier modifier, boolean strictLineBreaks, PlatformResourceGenerator<PluralMetadata> platform) {
        return new ResourceTypeGenerator<>(
            new FlatPropertiesGenerationStrategy<>(), Constants.INSTANCE.getPluralsResourceName(), ResourceType.PLURALS,
            JvmClassMappingKt.getKotlinClass(PluralMetadata.class), modifier, new PluralResourceGenerator(strictLineBreaks),
            platform, include("**/plurals*.xml"), packageName, ResourceTypeGenerator.DEFAULT_BATCH_SIZE);
    }

    private static Function1<PatternFilterable, Unit> include(String pattern) {
        return filter -> {
            filter.include(pattern);
            return Unit.INSTANCE;
        };
    }

    private static void checkOnlyStringsAndPlurals(File dir) throws IOException {
        try (Stream<Path> files = Files.walk(dir.toPath())) {
            List<Path> others = files.filter(Files::isRegularFile)
                .filter(file -> !file.getFileName().toString().matches("(strings|plurals).*\\.xml"))
                .toList();
            if (!others.isEmpty()) {
                throw new IllegalStateException("the moko generator supports only strings and plurals, not " + others);
            }
        }
    }

    /** The files under a directory that match Gradle-style include patterns, in path order. */
    private record DirTree(File root, List<String> includes) implements FileTree {
        @Override
        public FileTree matching(Action<? super PatternFilterable> filter) {
            List<String> patterns = new ArrayList<>(includes);
            filter.execute(new PatternFilterable() {
                @Override
                public PatternFilterable include(String... more) {
                    patterns.addAll(List.of(more));
                    return this;
                }
            });
            return new DirTree(root, patterns);
        }

        @Override
        public Set<File> getFiles() {
            Set<File> matches = new LinkedHashSet<>();
            if (!root.isDirectory()) return matches;
            try (Stream<Path> files = Files.walk(root.toPath())) {
                files.filter(Files::isRegularFile).sorted()
                    .filter(file -> includes.isEmpty() || includes.stream().anyMatch(include -> matches(include, root.toPath().relativize(file))))
                    .forEach(file -> matches.add(file.toFile()));
            } catch (IOException exception) {
                throw new RuntimeException(exception);
            }
            return matches;
        }

        // Gradle's "**/" also matches no directory at all.
        private static boolean matches(String pattern, Path relative) {
            return FileSystems.getDefault().getPathMatcher("glob:" + pattern).matches(relative)
                || pattern.startsWith("**/") && FileSystems.getDefault().getPathMatcher("glob:" + pattern.substring(3)).matches(relative);
        }
    }

    /** The port of MokoResourceGeneratorTask from app-gradle-plugins: sealed key classes over MR. */
    private static void writeResourceKeys(File mokoSources, String packageName, File outputDir) throws IOException {
        List<String> contents = new ArrayList<>();
        File[] sources = mokoSources.listFiles(file -> file.getName().endsWith(".kt"));
        for (File source : sources == null ? new File[0] : sources) contents.add(Files.readString(source.toPath()));
        ClassName mr = new ClassName(packageName, "MR");
        keyFile(packageName, "StringResourceKey", "StringResource", "strings", keys(contents, "strings", "StringResource"), mr).writeTo(outputDir);
        keyFile(packageName, "PluralsResourceKey", "PluralsResource", "plurals", keys(contents, "plurals", "PluralsResource"), mr).writeTo(outputDir);
    }

    private static List<String> keys(List<String> contents, String accessor, String resourceType) {
        Pattern declaration = Pattern.compile("\\bval MR\\." + accessor + "\\.(\\w+): " + resourceType + "\\b");
        List<String> keys = new ArrayList<>();
        for (String content : contents) {
            Matcher matcher = declaration.matcher(content);
            while (matcher.find()) keys.add(matcher.group(1));
        }
        keys.sort(null);
        return keys;
    }

    private static FileSpec keyFile(
        String packageName, String className, String resourceTypeName, String accessor, List<String> keys, ClassName mr) {
        ClassName resourceType = new ClassName("dev.icerock.moko.resources", resourceTypeName);
        TypeName lazy = ParameterizedTypeName.get(new ClassName("kotlin", "Lazy"), resourceType);
        TypeSpec.Builder type = TypeSpec.classBuilder(className)
            .addModifiers(KModifier.SEALED)
            .primaryConstructor(FunSpec.constructorBuilder().addParameter("resourceProvider", lazy).build())
            .addProperty(PropertySpec.builder("resourceId", resourceType)
                .getter(FunSpec.getterBuilder().addStatement("return resourceProvider.value").build())
                .build())
            .addProperty(PropertySpec.builder("resourceProvider", lazy)
                .initializer("resourceProvider")
                .addModifiers(KModifier.PRIVATE)
                .build());
        for (String key : keys) {
            type.addType(TypeSpec.objectBuilder(pascalCase(key))
                .addModifiers(KModifier.DATA)
                .superclass(new ClassName(packageName, className))
                .addSuperclassConstructorParameter("lazy { %T." + accessor + ".%N }", mr, key)
                .build());
        }
        return FileSpec.builder(packageName, className).addType(type.build()).build();
    }

    private static String pascalCase(String name) {
        StringBuilder result = new StringBuilder();
        for (String part : name.split("_", -1)) {
            if (!part.isEmpty()) result.append(Character.toUpperCase(part.charAt(0))).append(part.substring(1));
        }
        return result.toString();
    }

    private static void zip(Path dir, Path zip) throws IOException {
        try (OutputStream out = Files.newOutputStream(zip); ZipOutputStream entries = new ZipOutputStream(out)) {
            if (!Files.isDirectory(dir)) return;
            try (Stream<Path> files = Files.walk(dir)) {
                for (Path file : (Iterable<Path>) files.filter(Files::isRegularFile).sorted()::iterator) {
                    ZipEntry entry = new ZipEntry(dir.relativize(file).toString());
                    entry.setTime(0);
                    entries.putNextEntry(entry);
                    Files.copy(file, entries);
                    entries.closeEntry();
                }
            }
        }
    }
}
