"""Prepared Java source validation."""

from .common import *


def validate_java_braces(path: Path) -> None:
    """Reject generated Java with unbalanced braces before invoking javac."""
    source = path.read_text(encoding="utf-8")
    stack: list[int] = []
    state = "code"
    escaped = False
    line = 1
    last_closed_opening = None
    last_close_line = None
    i = 0

    while i < len(source):
        ch = source[i]
        nxt = source[i + 1] if i + 1 < len(source) else ""

        if state == "line_comment":
            if ch == "\n":
                state = "code"
                line += 1
        elif state == "block_comment":
            if ch == "*" and nxt == "/":
                state = "code"
                i += 1
            elif ch == "\n":
                line += 1
        elif state in ("string", "char"):
            if escaped:
                escaped = False
            elif ch == "\\":
                escaped = True
            elif state == "string" and ch == '"':
                state = "code"
            elif state == "char" and ch == "'":
                state = "code"
            elif ch == "\n":
                line += 1
        else:
            if ch == "/" and nxt == "/":
                state = "line_comment"
                i += 1
            elif ch == "/" and nxt == "*":
                state = "block_comment"
                i += 1
            elif ch == '"':
                state = "string"
            elif ch == "'":
                state = "char"
            elif ch == "{":
                stack.append(line)
            elif ch == "}":
                if not stack:
                    fail(f"Generated Java has an unexpected closing brace at {path}:{line}")
                last_closed_opening = stack.pop()
                last_close_line = line
            elif ch == "\n":
                line += 1
        i += 1

    if state in ("string", "char", "block_comment"):
        fail(
            f"Generated Java has an unterminated {state} in {path}; "
            f"started before end of file near line {line}"
        )
    if stack:
        locations = ", ".join(str(value) for value in stack[-8:])
        lines = source.splitlines()
        context = []
        for opening_line in stack[-8:]:
            first = max(1, opening_line - 2)
            last = min(len(lines), opening_line + 3)
            context.extend(
                f"{number}: {lines[number - 1]}"
                for number in range(first, last + 1)
            )
        detail = "\n".join(context)
        closing_context = ""
        if last_closed_opening is not None:
            first = max(1, last_closed_opening - 2)
            last = min(len(lines), last_closed_opening + 3)
            closing_context = "\n".join(
                f"{number}: {lines[number - 1]}"
                for number in range(first, last + 1)
            )
        fail(
            f"Generated Java has unclosed block(s) in {path}; "
            f"opening line(s): {locations}. "
            f"The final closing brace at line {last_close_line} "
            f"matched the opening at line {last_closed_opening}.\n"
            f"Unclosed context:\n{detail}\n"
            f"Last-matched context:\n{closing_context}"
        )
