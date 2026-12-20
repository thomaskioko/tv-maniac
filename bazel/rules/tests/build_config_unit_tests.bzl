"""Unit tests of the build_config repository rule: the properties parser, the secret lookup and the text of BuildConfig.kt.

Every value here is made up. None of them is a value of a real key or of the CI workflow.
"""

load("@bazel_skylib//lib:unittest.bzl", "asserts", "unittest")
load("//bazel/rules/codegen:build_config.bzl", "build_config_error", "build_config_source", "environment_names", "kotlin_string", "properties_values", "secret_values", "unicode_escape_error")

visibility("//...")

def _separators_impl(ctx):
    env = unittest.begin(ctx)
    for line in ["TOKEN=made-up", "TOKEN = made-up", "TOKEN=   made-up", "TOKEN:made-up", "TOKEN : made-up", "TOKEN made-up", "TOKEN\tmade-up", "  TOKEN=made-up"]:
        asserts.equals(env, {"TOKEN": "made-up"}, properties_values(line), "the line is %r" % line)
    asserts.equals(env, {"TOKEN": ""}, properties_values("TOKEN"))
    asserts.equals(env, {"TOKEN": ""}, properties_values("TOKEN="))
    asserts.equals(env, {"TOKEN": "=made-up"}, properties_values("TOKEN==made-up"))
    asserts.equals(env, {"TOKEN": "a:b=c"}, properties_values("TOKEN=a:b=c"))
    return unittest.end(env)

_separators_test = unittest.make(_separators_impl)

def _value_whitespace_impl(ctx):
    env = unittest.begin(ctx)
    asserts.equals(env, {"TOKEN": "made-up  "}, properties_values("TOKEN=  made-up  "))
    asserts.equals(env, {"TOKEN": "two words"}, properties_values("TOKEN=two words"))
    return unittest.end(env)

_value_whitespace_test = unittest.make(_value_whitespace_impl)

def _comments_and_blank_lines_impl(ctx):
    env = unittest.begin(ctx)
    text = "\n".join(["# TOKEN=commented", "! TOKEN=commented", "   # TOKEN=commented", "\t! TOKEN=commented", "", "   ", "KEEP=yes", "a#b=c"])
    asserts.equals(env, {"KEEP": "yes", "a#b": "c"}, properties_values(text))
    return unittest.end(env)

_comments_and_blank_lines_test = unittest.make(_comments_and_blank_lines_impl)

def _line_endings_impl(ctx):
    env = unittest.begin(ctx)
    expected = {"FIRST": "1", "SECOND": "2", "THIRD": "3"}
    asserts.equals(env, expected, properties_values("FIRST=1\r\nSECOND=2\rTHIRD=3\n"))
    return unittest.end(env)

_line_endings_test = unittest.make(_line_endings_impl)

def _repeated_key_impl(ctx):
    env = unittest.begin(ctx)
    asserts.equals(env, {"TOKEN": "second"}, properties_values("TOKEN=first\nTOKEN=second"))
    return unittest.end(env)

_repeated_key_test = unittest.make(_repeated_key_impl)

def _escapes_impl(ctx):
    env = unittest.begin(ctx)
    asserts.equals(env, {"URL": "tvmaniac://auth"}, properties_values("URL=tvmaniac\\://auth"))
    asserts.equals(env, {"URL": "a=b"}, properties_values("URL=a\\=b"))
    asserts.equals(env, {"PATH": "a\\b"}, properties_values("PATH=a\\\\b"))
    asserts.equals(env, {"TEXT": "a\tb\nc\rd\fe"}, properties_values("TEXT=a\\tb\\nc\\rd\\fe"))
    asserts.equals(env, {"TEXT": "q"}, properties_values("TEXT=\\q"))
    asserts.equals(env, {"TEXT": " lead"}, properties_values("TEXT=\\ lead"))
    asserts.equals(env, {"a b": "1", "a:b": "2", "a=b": "3"}, properties_values("a\\ b=1\na\\:b=2\na\\=b:3"))
    return unittest.end(env)

_escapes_test = unittest.make(_escapes_impl)

def _unicode_escapes_impl(ctx):
    env = unittest.begin(ctx)
    asserts.equals(env, {"TEXT": "A"}, properties_values("TEXT=\\u0041"))
    asserts.equals(env, {"TEXT": "caf\303\251"}, properties_values("TEXT=caf\\u00e9"))
    asserts.equals(env, {"TEXT": "caf\303\251"}, properties_values("TEXT=caf\\u00E9"))
    asserts.equals(env, {"TEXT": "\342\202\254"}, properties_values("TEXT=\\u20ac"))
    asserts.equals(env, {"TEXT": "\000"}, properties_values("TEXT=\\u0000"))
    asserts.equals(env, {"TEXT": "caf\303\251"}, properties_values("TEXT=caf\303\251"))
    asserts.equals(env, {"TEXT": "\360\237\230\200"}, properties_values("TEXT=\\ud83d\\ude00"))
    asserts.equals(env, {"TEXT": "a\360\237\230\200b"}, properties_values("TEXT=a\\uD83D\\uDE00b"))
    asserts.equals(env, {"OTHER": "\360\237\230\200", "TOKEN": "made-up"}, properties_values("OTHER=\\ud83d\\ude00\nTOKEN=made-up"))
    return unittest.end(env)

_unicode_escapes_test = unittest.make(_unicode_escapes_impl)

def _unicode_escape_error_impl(ctx):
    env = unittest.begin(ctx)
    for rest in ["12", "zz12", "d800", "", "004", "d83d\\u0041", "d83dx", "dc00", "de00\\ud83d"]:
        asserts.true(env, unicode_escape_error(rest) != None, "the text %r is an error" % rest)
    for rest in ["0041", "00E9", "20ac", "d83d\\ude00", "D83D\\uDE00", "0041 and more"]:
        asserts.equals(env, None, unicode_escape_error(rest), "the text %r is valid" % rest)
    return unittest.end(env)

_unicode_escape_error_test = unittest.make(_unicode_escape_error_impl)

def _continuation_impl(ctx):
    env = unittest.begin(ctx)
    asserts.equals(env, {"TOKEN": "onetwo"}, properties_values("TOKEN=one\\\n    two"))
    asserts.equals(env, {"TOKEN": "onetwothree"}, properties_values("TOKEN=one\\\n  two\\\n\tthree"))
    asserts.equals(env, {"TOKEN": "one#two"}, properties_values("TOKEN=one\\\n#two"))
    asserts.equals(env, {"TOKEN": "one NEXT=2"}, properties_values("TOKEN=one \\\nNEXT=2"))
    asserts.equals(env, {"TOKEN": "one\\", "NEXT": "2"}, properties_values("TOKEN=one\\\\\nNEXT=2"))
    asserts.equals(env, {"TOKEN": "one\\two"}, properties_values("TOKEN=one\\\\\\\ntwo"))
    asserts.equals(env, {"TOKEN": "onetwo"}, properties_values("TOKEN=one\\\r\n   two"))
    asserts.equals(env, {"TOKEN": "one"}, properties_values("TOKEN=one\\"))
    return unittest.end(env)

_continuation_test = unittest.make(_continuation_impl)

def _secret_order_impl(ctx):
    env = unittest.begin(ctx)
    names = ["FIRST", "SECOND", "THIRD", "FOURTH"]
    local_values = {"FIRST": "from-local", "SECOND": "local-wins", "FOURTH": "", "UNUSED": "not-asked"}
    environment_values = {"SECOND": "from-environment", "THIRD": "from-environment", "FOURTH": "from-environment"}
    secrets = secret_values(names, local_values, environment_values)
    asserts.equals(env, {"FIRST": "from-local", "SECOND": "local-wins", "THIRD": "from-environment", "FOURTH": ""}, secrets)
    asserts.equals(env, names, list(secrets.keys()))
    return unittest.end(env)

_secret_order_test = unittest.make(_secret_order_impl)

def _secret_missing_impl(ctx):
    env = unittest.begin(ctx)
    asserts.equals(env, {"TOKEN": ""}, secret_values(["TOKEN"], {}, {}))
    asserts.equals(env, {"TOKEN": ""}, secret_values(["TOKEN"], {"OTHER": "x"}, {"OTHER": "y"}))
    asserts.equals(env, {}, secret_values([], {"TOKEN": "x"}, {"TOKEN": "y"}))
    return unittest.end(env)

_secret_missing_test = unittest.make(_secret_missing_impl)

def _environment_names_impl(ctx):
    env = unittest.begin(ctx)
    asserts.equals(env, ["ABSENT"], environment_names(["EMPTY", "ABSENT"], {"EMPTY": ""}))
    return unittest.end(env)

_environment_names_test = unittest.make(_environment_names_impl)

def _kotlin_string_impl(ctx):
    env = unittest.begin(ctx)
    asserts.equals(env, '"plain"', kotlin_string("plain"))
    asserts.equals(env, '"a\\"b"', kotlin_string('a"b'))
    asserts.equals(env, '"a\\\\b"', kotlin_string("a\\b"))
    asserts.equals(env, '"\\$value"', kotlin_string("$value"))
    asserts.equals(env, '"a\\nb"', kotlin_string("a\nb"))
    asserts.equals(env, '"a\\rb"', kotlin_string("a\rb"))
    asserts.equals(env, '"a\\tb"', kotlin_string("a\tb"))
    asserts.equals(env, '"a\\bb"', kotlin_string("a\010b"))
    asserts.equals(env, '"\\u0000\\u0001\\u001b\\u001f\\u007f"', kotlin_string("\000\001\033\037\177"))
    asserts.equals(env, '"it\'s"', kotlin_string("it's"))
    asserts.equals(env, '"caf\303\251 \342\202\254"', kotlin_string("caf\303\251 \342\202\254"))
    asserts.equals(env, '"\\u0085 caf\303\251"', kotlin_string("\302\205 caf\303\251"))
    asserts.equals(env, '"\\u0080\\u009f\302\240"', kotlin_string("\302\200\302\237\302\240"))
    return unittest.end(env)

_kotlin_string_test = unittest.make(_kotlin_string_impl)

def _build_config_source_impl(ctx):
    env = unittest.begin(ctx)
    source = build_config_source("fixture.buildconfig", {"GREETING": "hello"}, {"TOKEN": "from-the-environment"}, {"IS_DEBUG": "true", "IS_OFF": "false"}, {"RETRIES": "3", "OFFSET": "-7"})
    asserts.equals(env, "\n".join([
        "package fixture.buildconfig",
        "",
        "public object BuildConfig {",
        '    public const val GREETING: String = "hello"',
        "",
        '    public const val TOKEN: String = "from-the-environment"',
        "",
        "    public const val IS_DEBUG: Boolean = true",
        "",
        "    public const val IS_OFF: Boolean = false",
        "",
        "    public const val RETRIES: Int = 3",
        "",
        "    public const val OFFSET: Int = -7",
        "}",
        "",
    ]), source)
    asserts.true(env, 'TOKEN: String = ""' in build_config_source("a.b", {}, {"TOKEN": ""}, {}, {}))
    return unittest.end(env)

_build_config_source_test = unittest.make(_build_config_source_impl)

def _build_config_error_impl(ctx):
    env = unittest.begin(ctx)
    asserts.equals(env, None, build_config_error({}, {}))
    asserts.equals(env, None, build_config_error({"IS_DEBUG": "true", "IS_OFF": "false"}, {"RETRIES": "3", "OFFSET": "-7", "ZERO": "0"}))
    for value in ["yes", "True", "TRUE", "", "1", " true"]:
        error = build_config_error({"IS_DEBUG": value}, {})
        asserts.true(env, error != None and "IS_DEBUG" in error and "true" in error, "the boolean %r is an error: %s" % (value, error))
    for value in ["1.5", "abc", "", "-", "--5", "5 ", "+5", "0x10", "1e3"]:
        error = build_config_error({}, {"RETRIES": value})
        asserts.true(env, error != None and "RETRIES" in error, "the int %r is an error: %s" % (value, error))
    return unittest.end(env)

_build_config_error_test = unittest.make(_build_config_error_impl)

def build_config_unit_tests(name):
    unittest.suite(
        name,
        _separators_test,
        _value_whitespace_test,
        _comments_and_blank_lines_test,
        _line_endings_test,
        _repeated_key_test,
        _escapes_test,
        _unicode_escapes_test,
        _unicode_escape_error_test,
        _continuation_test,
        _secret_order_test,
        _secret_missing_test,
        _environment_names_test,
        _kotlin_string_test,
        _build_config_source_test,
        _build_config_error_test,
    )
