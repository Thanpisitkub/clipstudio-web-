#!/usr/bin/env python3
# -*- coding: utf-8 -*-
"""Checks the Thai / English text tables against the Java code.
 - every key used by the code exists in both languages
 - both languages have exactly the same keys and the same {n} placeholders
 - calls such as Msg.chat(p, "key", a, b) pass enough arguments for the placeholders of the key
Exit code 1 on any problem."""
import json, os, re, sys

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
LANG_DIR = os.path.join(ROOT, "src", "main", "resources", "assets", "fantasyclasses", "mylang")
JAVA_DIR = os.path.join(ROOT, "src", "main", "java")

PREFIXES = ("msg", "party", "ui", "trait", "threat", "kit", "tooltip", "hud", "info", "cmd", "settings")
KEY_RE = re.compile(r'"((?:%s)\.[A-Za-z0-9_.]*[A-Za-z0-9_])"' % "|".join(PREFIXES))
PH_RE = re.compile(r"\{(\d+)\}")

def load(lang):
    with open(os.path.join(LANG_DIR, lang + ".json"), encoding="utf-8") as f:
        return json.load(f)

def java_files():
    for d, _, fs in os.walk(JAVA_DIR):
        for f in fs:
            if f.endswith(".java"):
                yield os.path.join(d, f)

def split_args(text, start):
    """text[start] is just after '('; returns (list of top-level argument strings, index after ')')"""
    depth, args, cur, i, in_str = 0, [], [], start, False
    while i < len(text):
        c = text[i]
        if in_str:
            cur.append(c)
            if c == "\\":
                i += 1
                cur.append(text[i])
            elif c == '"':
                in_str = False
        elif c == '"':
            in_str = True
            cur.append(c)
        elif c in "([{":
            depth += 1
            cur.append(c)
        elif c in ")]}":
            if depth == 0:
                args.append("".join(cur).strip())
                return [a for a in args if a != ""], i + 1
            depth -= 1
            cur.append(c)
        elif c == "," and depth == 0:
            args.append("".join(cur).strip())
            cur = []
        else:
            cur.append(c)
        i += 1
    return [a for a in args if a != ""], i

# method name -> number of leading arguments before the key
CALLS = {"Msg.chat": 1, "Msg.action": 1, "Msg.both": 1, "say": 1, "Lang.tr": 1, "Lang.t": 0, "t": 0, "ClientState.t": 0}

def main():
    th, en = load("th"), load("en")
    problems = []
    if set(th) != set(en):
        problems.append("keys only in th: %s" % sorted(set(th) - set(en)))
        problems.append("keys only in en: %s" % sorted(set(en) - set(th)))
    for k in th:
        if k in en and set(PH_RE.findall(th[k])) != set(PH_RE.findall(en[k])):
            problems.append("placeholders differ between languages in %s: th=%s en=%s" % (k, PH_RE.findall(th[k]), PH_RE.findall(en[k])))
    used = {}
    for path in java_files():
        with open(path, encoding="utf-8") as f:
            text = f.read()
        rel = os.path.relpath(path, ROOT)
        for m in KEY_RE.finditer(text):
            if text[max(0, m.start() - 11):m.start()] == "startsWith(":
                continue  # a prefix test, not a key
            used.setdefault(m.group(1), rel)
        for name, lead in CALLS.items():
            for m in re.finditer(r"(?<![A-Za-z0-9_.])" + re.escape(name) + r"\(", text):
                args, _ = split_args(text, m.end())
                if len(args) <= lead:
                    continue
                key = args[lead]
                km = re.fullmatch(r'"([^"]+)"', key)
                if not km:
                    continue
                k = km.group(1)
                if k not in th:
                    continue
                need = [int(x) for x in PH_RE.findall(th[k])]
                given = len(args) - lead - 1
                if need and max(need) + 1 > given:
                    line = text.count("\n", 0, m.start()) + 1
                    problems.append("%s:%d %s(\"%s\") passes %d argument(s) but the text needs %d" % (rel, line, name, k, given, max(need) + 1))
    # dynamic key families built in code
    dynamic = ["threat.%d" % i for i in range(5)]
    for k in dynamic:
        used.setdefault(k, "(dynamic)")
    for k, where in sorted(used.items()):
        if k not in th or k not in en:
            problems.append("missing text for %s (used in %s)" % (k, where))
    for k, v in list(th.items()) + list(en.items()):
        if not v.strip():
            problems.append("empty text for " + k)
    if problems:
        print("LANG CHECK FAILED")
        for p in problems:
            print(" -", p)
        sys.exit(1)
    print("lang check ok: %d keys, %d used by the code" % (len(th), len(used)))

if __name__ == "__main__":
    main()
