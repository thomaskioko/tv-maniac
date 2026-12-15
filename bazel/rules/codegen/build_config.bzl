"""BuildConfig.kt of a module, in the shape of the BuildConfig plugin of app-gradle-plugins.

It differs from the plugin in these ways: a secret that neither local.properties nor the environment holds is an empty string,
where Gradle fails the task; BuildConfig.kt has no KDoc header; the package name is not checked; the literal strings come
before the secrets, where Gradle writes them in the order of their declaration; a non-ASCII byte of local.properties is
read as UTF-8, where Gradle reads it as ISO-8859-1; and a \\u escape of a lone surrogate fails the fetch, where Gradle keeps
it as one UTF-16 unit.

A repository rule, so the secret values never enter an action key or the disk cache: each one comes
from local.properties first, then from the environment variable of the same name, as in Gradle.
"""

visibility("//...")

# Starlark has no chr() or ord(), and a string holds the bytes of a file, one character for each byte.
_BYTES = (
    "\000\001\002\003\004\005\006\007\010\011\012\013\014\015\016\017" +
    "\020\021\022\023\024\025\026\027\030\031\032\033\034\035\036\037" +
    "\040\041\042\043\044\045\046\047\050\051\052\053\054\055\056\057" +
    "\060\061\062\063\064\065\066\067\070\071\072\073\074\075\076\077" +
    "\100\101\102\103\104\105\106\107\110\111\112\113\114\115\116\117" +
    "\120\121\122\123\124\125\126\127\130\131\132\133\134\135\136\137" +
    "\140\141\142\143\144\145\146\147\150\151\152\153\154\155\156\157" +
    "\160\161\162\163\164\165\166\167\170\171\172\173\174\175\176\177" +
    "\200\201\202\203\204\205\206\207\210\211\212\213\214\215\216\217" +
    "\220\221\222\223\224\225\226\227\230\231\232\233\234\235\236\237" +
    "\240\241\242\243\244\245\246\247\250\251\252\253\254\255\256\257" +
    "\260\261\262\263\264\265\266\267\270\271\272\273\274\275\276\277" +
    "\300\301\302\303\304\305\306\307\310\311\312\313\314\315\316\317" +
    "\320\321\322\323\324\325\326\327\330\331\332\333\334\335\336\337" +
    "\340\341\342\343\344\345\346\347\350\351\352\353\354\355\356\357" +
    "\360\361\362\363\364\365\366\367\370\371\372\373\374\375\376\377"
)

_HEX_DIGITS = "0123456789abcdef"
_PROPERTIES_WHITESPACE = " \t\014"
_PROPERTIES_ESCAPES = {"t": "\t", "n": "\n", "r": "\r", "f": "\014"}
_KOTLIN_ESCAPES = {
    _BYTES[code]: "\\u00" + _HEX_DIGITS[code // 16] + _HEX_DIGITS[code % 16]
    for code in list(range(32)) + [127]
} | {
    "\\": "\\\\",
    '"': '\\"',
    "$": "\\$",
    "\010": "\\b",
    "\t": "\\t",
    "\n": "\\n",
    "\r": "\\r",
}
_KOTLIN_C1_ESCAPES = {
    "\302" + _BYTES[code]: "\\u00" + _HEX_DIGITS[code // 16] + _HEX_DIGITS[code % 16]
    for code in range(0x80, 0xA0)
}

def kotlin_string(value):
    """The Kotlin string literal of `value`, with the characters that Kotlin reads inside a string escaped as KotlinPoet escapes them.

    The one difference is `$`, which is written as `\\$` where KotlinPoet writes `${'$'}`, with the same result.
    """
    escaped = "".join([_KOTLIN_ESCAPES.get(char, char) for char in value.elems()])
    for sequence, escape in _KOTLIN_C1_ESCAPES.items():
        escaped = escaped.replace(sequence, escape)
    return '"%s"' % escaped

def build_config_error(booleans, ints):
    """The first boolean that is not "true" or "false" and the first int that is not a whole number, as an error text, or None."""
    for name, value in booleans.items():
        if value not in ["true", "false"]:
            return "boolean %s is %r, and a Bazel string dict holds \"true\" or \"false\"" % (name, value)
    for name, value in ints.items():
        digits = value[1:] if value.startswith("-") else value
        if not digits.isdigit():
            return "int %s is %r, and it must be a whole number" % (name, value)
    return None

def build_config_source(package_name, strings, secrets, booleans, ints):
    """The text of BuildConfig.kt.

    Args:
      package_name: The Kotlin package of the BuildConfig object.
      strings: String field name -> its value.
      secrets: String field name -> its value, in the order that the fields are written.
      booleans: Boolean field name -> "true" or "false".
      ints: Int field name -> its value, as a whole number in a string.
    """
    error = build_config_error(booleans, ints)
    if error:
        fail(error)
    fields = []
    for name, value in strings.items():
        fields.append("    public const val %s: String = %s" % (name, kotlin_string(value)))
    for name, value in secrets.items():
        fields.append("    public const val %s: String = %s" % (name, kotlin_string(value)))
    for name, value in booleans.items():
        fields.append("    public const val %s: Boolean = %s" % (name, value))
    for name, value in ints.items():
        fields.append("    public const val %s: Int = %d" % (name, int(value)))
    return "package %s\n\npublic object BuildConfig {\n%s\n}\n" % (package_name, "\n\n".join(fields))

def _is_hex(digits):
    return len(digits) == 4 and not [digit for digit in digits.lower().elems() if digit not in _HEX_DIGITS]

def unicode_escape_error(rest):
    """The error text of the \\u escape that starts `rest`, which is the text after the `\\u`, or None.

    A character beyond the Basic Multilingual Plane is two escapes, a high surrogate and a low surrogate, as in java.util.Properties.
    """
    if not _is_hex(rest[:4]):
        return "local.properties has a \\u escape that is not followed by four hexadecimal digits"
    code = int(rest[:4], 16)
    if 0xDC00 <= code and code <= 0xDFFF:
        return "local.properties has a \\u escape of a low surrogate without a high surrogate before it"
    if 0xD800 <= code and code <= 0xDBFF:
        low = rest[6:10]
        if rest[4:6] != "\\u" or not _is_hex(low) or int(low, 16) < 0xDC00 or int(low, 16) > 0xDFFF:
            return "local.properties has a \\u escape of a high surrogate that is not followed by a \\u escape of a low surrogate"
    return None

def _utf8(rest):
    error = unicode_escape_error(rest)
    if error:
        fail(error)
    code = int(rest[:4], 16)
    if code >= 0xD800 and code <= 0xDBFF:
        code = 0x10000 + ((code - 0xD800) << 10) + int(rest[6:10], 16) - 0xDC00
    if code < 0x80:
        return _BYTES[code]
    if code < 0x800:
        return _BYTES[0xC0 | (code >> 6)] + _BYTES[0x80 | (code & 0x3F)]
    if code < 0x10000:
        return _BYTES[0xE0 | (code >> 12)] + _BYTES[0x80 | ((code >> 6) & 0x3F)] + _BYTES[0x80 | (code & 0x3F)]
    return _BYTES[0xF0 | (code >> 18)] + _BYTES[0x80 | ((code >> 12) & 0x3F)] + _BYTES[0x80 | ((code >> 6) & 0x3F)] + _BYTES[0x80 | (code & 0x3F)]

def _unescape(text):
    characters = text.elems()
    parts = []
    skipped = 0
    for index, character in enumerate(characters):
        if skipped:
            skipped -= 1
        elif character != "\\":
            parts.append(character)
        elif index + 1 < len(characters):
            escaped = characters[index + 1]
            if escaped == "u":
                utf8 = _utf8(text[index + 2:index + 12])
                parts.append(utf8)
                skipped = 11 if len(utf8) == 4 else 5
            else:
                parts.append(_PROPERTIES_ESCAPES.get(escaped, escaped))
                skipped = 1
    return "".join(parts)

def _property(values, line):
    key_end = len(line)
    escaped = False
    for index, character in enumerate(line.elems()):
        if escaped:
            escaped = False
        elif character == "\\":
            escaped = True
        elif character in "=:" + _PROPERTIES_WHITESPACE:
            key_end = index
            break
    value = line[key_end:].lstrip(_PROPERTIES_WHITESPACE)
    if value[:1] in ["=", ":"]:
        value = value[1:].lstrip(_PROPERTIES_WHITESPACE)
    values[_unescape(line[:key_end])] = _unescape(value)

def properties_values(text):
    """The entries of a properties file, read as java.util.Properties reads it, which is how the Gradle plugin reads local.properties.

    Gradle reads the raw bytes of the file as ISO-8859-1, and this parser keeps them as UTF-8.

    Args:
      text: The content of the file.
    """
    values = {}
    logical_line = None
    for line in text.replace("\r\n", "\n").replace("\r", "\n").split("\n"):
        line = line.lstrip(_PROPERTIES_WHITESPACE)
        if logical_line == None:
            if not line or line[0] in "#!":
                continue
            logical_line = ""
        trailing_backslashes = len(line) - len(line.rstrip("\\"))
        if trailing_backslashes % 2 == 1:
            logical_line += line[:-1]
        else:
            _property(values, logical_line + line)
            logical_line = None
    if logical_line != None:
        _property(values, logical_line)
    return values

def environment_names(names, local_values):
    """The names of `names` that `local_values` lacks, which are the ones that the environment can supply."""
    return [name for name in names if name not in local_values]

def secret_values(names, local_values, environment_values):
    """The value of each secret in `names`: from `local_values`, else from `environment_values`, else an empty string."""
    return {name: local_values[name] if name in local_values else environment_values.get(name, "") for name in names}

def _local_values(rctx):
    path = rctx.workspace_root.get_child("local.properties")
    rctx.watch(path)
    return properties_values(rctx.read(path)) if path.exists else {}

def _build_config_impl(rctx):
    local_values = _local_values(rctx)
    environment_values = {name: rctx.getenv(name, "") for name in environment_names(rctx.attr.secrets, local_values)}
    secrets = secret_values(rctx.attr.secrets, local_values, environment_values)
    rctx.file("BuildConfig.kt", build_config_source(rctx.attr.package_name, rctx.attr.strings, secrets, rctx.attr.booleans, rctx.attr.ints))
    rctx.file("BUILD.bazel", 'exports_files(["BuildConfig.kt"])\n')

build_config = repository_rule(
    implementation = _build_config_impl,
    attrs = {
        "package_name": attr.string(mandatory = True, doc = "The Kotlin package of the BuildConfig object."),
        "strings": attr.string_dict(doc = "Fields with a literal value."),
        "secrets": attr.string_list(doc = "Fields read from local.properties, then from the environment variable of the same name."),
        "booleans": attr.string_dict(doc = "Boolean fields, as \"true\" or \"false\"."),
        "ints": attr.string_dict(doc = "Int fields, with the value as a whole number in a string."),
    },
    doc = "Writes BuildConfig.kt of one module into an external repository.",
)
