"""Analysis tests of a fixture module that loads compiler plugins through kmp_module."""

load("@rules_testing//lib:analysis_test.bzl", "analysis_test", "test_suite")

visibility("//...")

def plugin(jar_name, plugin_id, options = []):
    """A compiler plugin that the module under test loads.

    Args:
      jar_name: A part of the path of the plugin jar.
      plugin_id: The plugin id in the -P arguments.
      options: The options of the plugin, in order.

    Returns:
      A struct for plugin_test_suite.
    """
    return struct(jar_name = jar_name, plugin_id = plugin_id, options = options)

def _plugin_test(name, expected_target, plugins):
    analysis_test(
        name = name,
        target = ":app_" + expected_target,
        impl = lambda env, target: _plugin_test_impl(env, target, plugins),
    )

def _plugin_test_impl(env, target, plugins):
    argv = env.expect.that_target(target).action_named("KotlinNativeCompile").actual.argv
    jars = [arg for arg in argv if arg.startswith("-Xplugin=")]
    env.expect.that_collection(jars).has_size(len(plugins))
    for jar, expected in zip(jars, plugins):
        env.expect.that_str(jar).contains(expected.jar_name)
    expected_options = ["plugin:%s:%s" % (expected.plugin_id, option) for expected in plugins for option in expected.options]
    env.expect.that_collection([arg for arg in argv if arg.startswith("plugin:")]).contains_exactly(expected_options).in_order()

def _test_simulator(name, **kwargs):
    _plugin_test(name, "ios_simulator_arm64", **kwargs)

def _test_device(name, **kwargs):
    _plugin_test(name, "ios_arm64", **kwargs)

def plugin_test_suite(name, plugins):
    """The analysis tests of both targets of `:app`: its -Xplugin jars in order, and the -P options of each plugin.

    Args:
      name: The name of the test suite.
      plugins: The plugin() values that kmp_module loads, in order.
    """
    test_suite(
        name = name,
        tests = [_test_simulator, _test_device],
        test_kwargs = {"plugins": plugins},
    )
