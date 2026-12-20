"""Analysis tests of a fixture module that generates SQLDelight code through kmp_module."""

load("@rules_testing//lib:analysis_test.bzl", "analysis_test", "test_suite")
load("@rules_testing//lib:truth.bzl", "matching")

visibility("//...")

def _test_generator(name, module, database, kotlin_package, dialect, source_files):
    bazel_package = native.package_name()
    analysis_test(
        name = name,
        target = ":%s_%s" % (module, database),
        impl = lambda env, target: _generator_test_impl(env, target, module, database, kotlin_package, dialect, source_files, bazel_package),
    )

def _generator_test_impl(env, target, module, database, kotlin_package, dialect, source_files, bazel_package):
    srcjar = "%s_%s.srcjar" % (module, database)
    env.expect.that_target(target).default_outputs().contains_exactly(["{package}/" + srcjar])
    action = env.expect.that_target(target).action_named("Genrule")
    for source_file in source_files:
        action.inputs().contains_predicate(matching.file_basename_equals(source_file))
    command = action.actual.argv[-1].split(";")[-1].strip().split(" ")
    env.expect.that_str(command[0]).contains("codegen/sqldelight/generator")
    env.expect.that_collection(command[1:-1]).contains_exactly([
        "--package",
        kotlin_package,
        "--class-name",
        database,
        "--module-name",
        module,
        "--dialect",
        dialect,
        "--source-folder",
        bazel_package + "/src/commonMain/sqldelight",
        "--srcjar",
    ]).in_order()
    env.expect.that_str(command[-1]).contains(srcjar)

def _klib_test(name, expected_target, module, database):
    analysis_test(
        name = name,
        target = ":%s_%s" % (module, expected_target),
        impl = lambda env, target: _klib_test_impl(env, target, module, database),
    )

def _klib_test_impl(env, klib, module, database):
    argv = env.expect.that_target(klib).action_named("KotlinNativeCompile").actual.argv
    srcjar_args = [arg for arg in argv if "%s_%s.srcjar" % (module, database) in arg]
    env.expect.that_collection(srcjar_args).has_size(1)
    env.expect.that_str(srcjar_args[0]).contains("commonMain=")

def _test_simulator(name, module, database, **generator_args):
    _klib_test(name, "ios_simulator_arm64", module, database)

def _test_device(name, module, database, **generator_args):
    _klib_test(name, "ios_arm64", module, database)

def sqldelight_test_suite(name, module, database, kotlin_package, dialect, source_files):
    """The analysis tests of the generator action of `module` and of the klib action of each target.

    Args:
      name: The name of the test suite.
      module: The name of the kmp_module in this package.
      database: The database class that kmp_module generates.
      kotlin_package: The package of the database class.
      dialect: The sqldelight_dialect of the module.
      source_files: The names of the .sq, .sqm and .db files that the generator must get.
    """
    test_suite(
        name = name,
        tests = [_test_generator, _test_simulator, _test_device],
        test_kwargs = {
            "module": module,
            "database": database,
            "kotlin_package": kotlin_package,
            "dialect": dialect,
            "source_files": source_files,
        },
    )
