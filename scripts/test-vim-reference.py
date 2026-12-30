#!/usr/bin/env python3
"""Compare SoulKeys text-motion destinations with Vim or Neovim on ASCII fixtures."""

from __future__ import annotations

import argparse
import base64
import os
from pathlib import Path
import shutil
import subprocess
import sys
import tempfile


ROOT = Path(__file__).resolve().parents[1]
CLASSES = ROOT / "build" / "foundation-tests"
CLI = "org.pocketworkstation.pckeyboard.SoulKeysVimMotionReferenceCli"


CASES = [
    ("one two three", 0, "w", 1, False),
    ("one two three", 0, "e", 1, False),
    ("one two three", 8, "b", 1, False),
    ("one two three", 4, "ge", 1, False),
    ("one,,two three", 0, "W", 1, False),
    ("  one two", 4, "^", 1, False),
    ("  one two", 4, "0", 1, False),
    ("one two  ", 0, "g_", 1, False),
    ("one two\nthree", 2, "$", 1, False),
    ("one two\n  three", 0, "G", 1, False),
    ("one two\nthree\nfour", 0, "G", 2, True),
    ("one two\nthree", 8, "gg", 1, False),
    ("one two three four", 0, "w", 2, True),
    ("one two three four", 8, "e", 2, True),
    ("aXbXc", 0, "fX", 1, False),
    ("aXbXc", 4, "FX", 1, False),
    ("call(outer(inner) tail) after", 18, "[(", 1, False),
    ("call(outer(inner) tail) after", 18, "])", 1, False),
    ("root { outer { inner } tail } after", 27, "[{", 1, False),
    ("root { outer { inner } tail } after", 27, "]}", 1, False),
]


def offset_to_line_col(text: str, offset: int) -> tuple[int, int]:
    before = text[:offset]
    line = before.count("\n") + 1
    column = offset - before.rfind("\n")
    return line, column


def line_col_to_offset(text: str, line: int, column: int) -> int:
    lines = text.split("\n")
    if line < 1 or line > len(lines):
        raise RuntimeError(f"Vim returned invalid line {line}")
    offset = sum(len(value) + 1 for value in lines[: line - 1])
    return offset + min(max(column - 1, 0), len(lines[line - 1]))


def vim_destination(binary: str, text: str, cursor: int, motion: str,
                    count: int, explicit_count: bool, directory: Path) -> int:
    buffer_path = directory / "buffer.txt"
    output_path = directory / "cursor.txt"
    script_path = directory / "motion.vim"
    with buffer_path.open("w", encoding="utf-8", newline="") as handle:
        handle.write(text)
    if output_path.exists():
        output_path.unlink()

    line, column = offset_to_line_col(text, cursor)
    command = (str(count) if explicit_count else "") + motion
    output_name = str(output_path).replace("'", "''")
    script_path.write_text(
        "set nomore\n"
        f"call cursor({line}, {column})\n"
        f"normal! {command}\n"
        f"call writefile([printf('%d %d', line('.'), col('.'))], '{output_name}')\n"
        "qa!\n",
        encoding="utf-8",
    )
    env = dict(os.environ)
    env["HOME"] = str(directory)
    env["LC_ALL"] = "C"
    result = subprocess.run(
        [binary, "-Nu", "NONE", "-i", "NONE", "-n", "-es",
         "-S", str(script_path), str(buffer_path)],
        cwd=directory,
        env=env,
        stdout=subprocess.PIPE,
        stderr=subprocess.PIPE,
        text=True,
        timeout=10,
        check=False,
    )
    if result.returncode != 0 or not output_path.exists():
        detail = (result.stderr or result.stdout).strip()
        raise RuntimeError(
            f"{binary} failed for {motion!r}: {detail or 'no cursor result'}"
        )
    values = output_path.read_text(encoding="utf-8").strip().split()
    if len(values) != 2:
        raise RuntimeError(f"Unexpected Vim cursor output for {motion!r}: {values}")
    return line_col_to_offset(text, int(values[0]), int(values[1]))


def soulkeys_destination(text: str, cursor: int, motion: str,
                         count: int, explicit_count: bool) -> int:
    encoded = base64.b64encode(text.encode("utf-8")).decode("ascii")
    result = subprocess.run(
        ["java", "-cp", str(CLASSES), CLI, encoded, str(cursor),
         motion, str(count), str(explicit_count).lower()],
        cwd=ROOT,
        stdout=subprocess.PIPE,
        stderr=subprocess.PIPE,
        text=True,
        timeout=10,
        check=False,
    )
    if result.returncode != 0:
        raise RuntimeError(
            f"SoulKeys resolver failed for {motion!r}: {result.stderr.strip()}"
        )
    value = result.stdout.strip()
    if value in {"UNSUPPORTED", "NOT_FOUND"}:
        raise RuntimeError(f"SoulKeys returned {value} for reference motion {motion!r}")
    return int(value.split(",", 1)[0])


def main() -> int:
    parser = argparse.ArgumentParser()
    parser.add_argument("--vim", help="Vim or Neovim executable to use")
    args = parser.parse_args()
    binary = args.vim or shutil.which("vim") or shutil.which("nvim")
    if not binary:
        print("SKIP: install Vim or Neovim to run differential motion checks")
        return 0
    if not CLASSES.is_dir():
        print("ERROR: run bash scripts/test-foundation.sh first", file=sys.stderr)
        return 2

    failures = []
    with tempfile.TemporaryDirectory(prefix="soulkeys-vim-reference-") as temporary:
        directory = Path(temporary)
        for index, case in enumerate(CASES, 1):
            text, cursor, motion, count, explicit_count = case
            expected = vim_destination(
                binary, text, cursor, motion, count, explicit_count, directory
            )
            actual = soulkeys_destination(
                text, cursor, motion, count, explicit_count
            )
            if actual != expected:
                failures.append(
                    f"{index:02d} {motion!r} at {cursor}: Vim={expected}, SoulKeys={actual}"
                )
    if failures:
        print("VIM MOTION DIFFERENTIAL FAILURES")
        print("\n".join(failures))
        return 1
    print(f"PASS: {len(CASES)} Vim motion destinations match {Path(binary).name}")
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
