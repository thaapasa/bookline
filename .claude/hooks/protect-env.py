#!/usr/bin/env python3
"""Keeps Claude from reading the secrets in .env files by accident.

Exit code 2 blocks the tool call and shows the message to Claude. A script that
loads .env by itself still works, because its command doesn't name the file.
"""

import json
import re
import sys

TEMPLATES = r"(?!\.(?:example|sample|template)\b)"
ENV_NAME = re.compile(r"^\.env(?:[.*].*)?$")
ENV_IN_COMMAND = re.compile(rf"(?<![\w.\])}}-])\.env{TEMPLATES}(?![\w-])")
# A glob such as .e* or .??* can expand to .env.
DOT_GLOB = re.compile(r"(?:^|[\s/'\"=])\.(?:e|en|env)?[*?\[]")
EXCLUDES_ENV = re.compile(r"--exclude[= ]['\"]?\.env\*?['\"]?(?=\s|$)")
RECURSIVE_GREP = re.compile(
    r"\bgrep\b[^|;&\n]*\s(?:-[A-Za-z]*[rR][A-Za-z]*|--(?:dereference-)?recursive)\b"
)
UNIGNORED_SEARCH = re.compile(
    r"\brg\b[^|;&\n]*\s(?:-[A-Za-z]*u[A-Za-z]*|--no-ignore\S*|--unrestricted)\b"
    r"|\bgit\s+grep\b[^|;&\n]*\s--(?:no-index|no-exclude-standard)\b"
)


def block(reason):
    print(reason, file=sys.stderr)
    sys.exit(2)


def is_env_file(path):
    name = re.split(r"[\\/]", path)[-1]
    return bool(ENV_NAME.match(name)) and not re.search(
        r"\.(example|sample|template)$", name
    )


def main():
    call = json.load(sys.stdin)
    args = call.get("tool_input") or {}

    for key in ("file_path", "path", "notebook_path", "glob", "pattern"):
        if is_env_file(str(args.get(key) or "")):
            block("Blocked: .env files hold secrets. Don't read or edit them.")

    command = args.get("command")
    if not isinstance(command, str):
        return
    excluded = bool(EXCLUDES_ENV.search(command))
    command = EXCLUDES_ENV.sub("", command)
    if ENV_IN_COMMAND.search(command) or DOT_GLOB.search(command):
        block(
            "Blocked: this command can read .env, which holds secrets. A script can "
            "load the value it needs, as long as it never prints it."
        )
    if UNIGNORED_SEARCH.search(command) or (
        RECURSIVE_GREP.search(command) and not excluded
    ):
        block(
            "Blocked: this search can print the secrets in .env. Use `git grep`, or "
            "add --exclude='.env*' to grep."
        )


main()
