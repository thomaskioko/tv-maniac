"""Analysis tests of a fixture module that loads one compiler plugin through kmp_module."""

load("@rules_testing//lib:analysis_test.bzl", "analysis_test", "test_suite")

def _plugin_test(name, expected_target, jar_name, plugin_id, options):
    analysis_test(
        name = name,
        target = ":app_" + expected_target,
        impl = lambda env, target: _plugin_test_impl(env, target, jar_name, plugin_id, options),
    )

def _plugin_test_impl(env, target, jar_name, plugin_id, options):
    argv = env.expect.that_target(target).action_named("KotlinNativeCompile").actual.argv
    plugins = [arg for arg in argv if arg.startswith("-Xplugin=")]
    env.expect.that_collection(plugins).has_size(1)
    env.expect.that_str(plugins[0]).contains(jar_name)
    plugin_options = [arg for arg in argv if arg.startswith("plugin:")]
    env.expect.that_collection(plugin_options).contains_exactly(["plugin:%s:%s" % (plugin_id, option) for option in options]).in_order()

def _test_simulator(name, **kwargs):
    _plugin_test(name, "ios_simulator_arm64", **kwargs)

def _test_device(name, **kwargs):
    _plugin_test(name, "ios_arm64", **kwargs)

def plugin_test_suite(name, jar_name, plugin_id, options = []):
    """The analysis tests of both targets of `:app`: its one -Xplugin jar, and the -P options of the plugin.

    Args:
      name: The name of the test suite.
      jar_name: A part of the path of the plugin jar.
      plugin_id: The plugin id in the -P arguments.
      options: The options of the plugin, in order.
    """
    test_suite(
        name = name,
        tests = [_test_simulator, _test_device],
        test_kwargs = {"jar_name": jar_name, "plugin_id": plugin_id, "options": options},
    )
