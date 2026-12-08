#!/usr/bin/env python3
# -*- coding: utf-8 -*-
"""Builds assets/fantasyclasses/mylang/{th,en}.json from the tables in tools/lang/*.py"""
import importlib.util, json, os, sys, glob

HERE = os.path.dirname(os.path.abspath(__file__))
OUT = os.path.join(HERE, "..", "src", "main", "resources", "assets", "fantasyclasses", "mylang")

def main():
    merged = {}
    for path in sorted(glob.glob(os.path.join(HERE, "lang", "*.py"))):
        spec = importlib.util.spec_from_file_location(os.path.basename(path)[:-3], path)
        mod = importlib.util.module_from_spec(spec)
        spec.loader.exec_module(mod)
        for k, v in mod.T.items():
            if k in merged:
                sys.exit("duplicate key across files: " + k)
            merged[k] = v
    os.makedirs(OUT, exist_ok=True)
    th = {k: v[0] for k, v in sorted(merged.items())}
    en = {k: v[1] for k, v in sorted(merged.items())}
    for name, d in (("th", th), ("en", en)):
        with open(os.path.join(OUT, name + ".json"), "w", encoding="utf-8") as f:
            json.dump(d, f, ensure_ascii=False, indent=1)
            f.write("\n")
    print("wrote %d keys" % len(merged))

if __name__ == "__main__":
    main()
