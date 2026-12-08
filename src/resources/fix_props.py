import re
import sys

# Matches a single \uXXXX escape
ESCAPE_RE = re.compile(r"\\u([0-9a-fA-F]{4})")


def decode_escape_run(escapes):
    # Case 1: all values are single bytes (0x00..0xFF)
    if all(v <= 0xFF for v in escapes):
        raw = bytes(v & 0xFF for v in escapes)
        # Only try UTF-8 if there is at least one non-ASCII byte
        if any(b >= 0x80 for b in raw):
            try:
                decoded = raw.decode("utf-8")
                # Sanity: decoded text should be non-empty and not contain
                # replacement chars
                if decoded and "\ufffd" not in decoded:
                    return decoded
            except UnicodeDecodeError:
                pass
        # Fallback: treat as Latin-1 code units (true \u00XX escapes)
        return "".join(chr(v) for v in escapes)

    # Case 2: at least one escape is > 0xFF -> proper UTF-16 escapes.
    # Java \uXXXX are UTF-16 code units; surrogate pairs are possible.
    units = [v for v in escapes]
    chars = []
    i = 0
    while i < len(units):
        u = units[i]
        # High surrogate
        if (
            0xD800 <= u <= 0xDBFF
            and i + 1 < len(units)
            and 0xDC00 <= units[i + 1] <= 0xDFFF
        ):
            hi, lo = u, units[i + 1]
            cp = 0x10000 + ((hi - 0xD800) << 10) + (lo - 0xDC00)
            chars.append(chr(cp))
            i += 2
        else:
            chars.append(chr(u))
            i += 1
    return "".join(chars)


def convert_value(value):
    out = []
    i = 0
    n = len(value)
    while i < n:
        m = ESCAPE_RE.match(value, i)
        if m:
            # Collect the whole consecutive run of escapes
            run = []
            j = i
            while True:
                mm = ESCAPE_RE.match(value, j)
                if not mm:
                    break
                run.append(int(mm.group(1), 16))
                j = mm.end()
            out.append(decode_escape_run(run))
            i = j
        else:
            out.append(value[i])
            i += 1
    return "".join(out)


def convert_file(src_path, dst_path):
    with open(src_path, "r", encoding="utf-8") as f:
        text = f.read()

    lines = text.splitlines(keepends=True)
    result = []
    for line in lines:
        stripped = line.lstrip()
        # Keep comments / blank lines as-is
        if stripped.startswith("#") or stripped.startswith("!") or "=" not in line:
            result.append(line)
            continue

        # Split on the FIRST '=' only (keys can contain '=' rarely, values often do)
        key, sep, value = line.partition("=")
        # Preserve trailing newline if present in value
        newline = ""
        if value.endswith("\r\n"):
            newline, value = "\r\n", value[:-2]
        elif value.endswith("\n"):
            newline, value = "\n", value[:-1]
        elif value.endswith("\r"):
            newline, value = "\r", value[:-1]

        converted = convert_value(value)
        result.append(key + sep + converted + newline)

    with open(dst_path, "w", encoding="utf-8", newline="") as f:
        f.write("".join(result))
    print(f"Wrote {dst_path}")


if __name__ == "__main__":
    src = sys.argv[1] if len(sys.argv) > 1 else "Arabic.properties"
    dst = sys.argv[2] if len(sys.argv) > 2 else "Arabic_fixed.properties"
    convert_file(src, dst)
