#!/usr/bin/env python3
# -*- coding: utf-8 -*-
"""Cross-checks the pictures / JSON of the mod against the names used by the Java code, so no
purple-black "missing texture" square can reach the game.   Run:  python3 tools/check_assets.py
Exit code 0 = fine, 1 = problems (listed)."""
import json
import os
import re
import sys

from PIL import Image

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
JAVA = os.path.join(ROOT, "src", "main", "java", "com", "fantasyclasses")
RES = os.path.join(ROOT, "src", "main", "resources")
ASSETS = os.path.join(RES, "assets", "fantasyclasses")
MODID = "fantasyclasses"

errors = []


def err(msg):
    errors.append(msg)


def read(path):
    with open(path, encoding="utf-8") as f:
        return f.read()


def load_json(path):
    try:
        with open(path, encoding="utf-8") as f:
            return json.load(f)
    except Exception as e:  # noqa
        err("bad JSON %s: %s" % (os.path.relpath(path, ROOT), e))
        return None


def check_png(path, w, h):
    if not os.path.isfile(path):
        err("missing file %s" % os.path.relpath(path, ROOT))
        return
    try:
        im = Image.open(path)
        im.load()
    except Exception as e:  # noqa
        err("unreadable PNG %s: %s" % (os.path.relpath(path, ROOT), e))
        return
    if im.mode != "RGBA":
        err("%s is %s, expected RGBA" % (os.path.relpath(path, ROOT), im.mode))
    if (w, h) != (None, None) and im.size != (w, h):
        err("%s is %dx%d, expected %dx%d" % (os.path.relpath(path, ROOT), im.size[0], im.size[1], w, h))
    if im.mode == "RGBA" and im.getchannel("A").getextrema()[1] == 0:
        err("%s is fully transparent" % os.path.relpath(path, ROOT))


def main():
    # ---- names used by the code
    skills = re.findall(r'^\s*[A-Z_]+\("([a-z_]+)",\s*ClassType\.', read(os.path.join(JAVA, "core", "SkillType.java")), re.M)
    classes = re.findall(r'^\s*[A-Z_]+\("([a-z_]+)",\s*"', read(os.path.join(JAVA, "core", "ClassType.java")), re.M)
    particles = re.findall(r'PARTICLES\.register\("([a-z_]+)"', read(os.path.join(JAVA, "registry", "ModParticles.java")))
    effects = re.findall(r'EFFECTS\.register\("([a-z_]+)"', read(os.path.join(JAVA, "registry", "ModEffects.java")))
    keys_src = read(os.path.join(JAVA, "client", "Keys.java"))
    key_names = set(re.findall(r'"(key\.' + MODID + r'\.[a-z_]+)"', keys_src))
    key_names = {k for k in key_names if not k.endswith("_")}  # "skill_" is only the prefix of "skill_" + (i + 1)
    key_names |= {"key.fantasyclasses.skill_%d" % i for i in range(1, 7)}
    category = re.search(r'CATEGORY\s*=\s*"([^"]+)"', keys_src).group(1)

    if len(skills) != 27:
        err("expected 27 skills in SkillType, found %d" % len(skills))
    if len(classes) != 6:
        err("expected 6 classes in ClassType, found %d" % len(classes))
    if len(particles) != 3:
        err("expected 3 particles in ModParticles, found %d" % len(particles))
    if sorted(effects) != ["bleed", "blessing"]:
        err("effects in ModEffects changed: %s (update tools/gen_assets.py)" % effects)

    # ---- pictures
    for s in skills:
        check_png(os.path.join(ASSETS, "textures", "skill", s + ".png"), 32, 32)
    for c in classes:
        check_png(os.path.join(ASSETS, "textures", "class", c + ".png"), 32, 32)
    for e in effects:
        check_png(os.path.join(ASSETS, "textures", "mob_effect", e + ".png"), 18, 18)
    for p in particles:
        check_png(os.path.join(ASSETS, "textures", "particle", p + ".png"), None, None)
        pj = os.path.join(ASSETS, "particles", p + ".json")
        if not os.path.isfile(pj):
            err("missing particle definition particles/%s.json" % p)
        else:
            data = load_json(pj)
            if data is not None:
                want = [MODID + ":" + p]
                if data.get("textures") != want:
                    err("particles/%s.json textures = %s, expected %s" % (p, data.get("textures"), want))

    # ---- every .mcmeta needs its picture, every JSON must parse
    for base, _dirs, files in os.walk(RES):
        for f in files:
            full = os.path.join(base, f)
            if f.endswith(".json") or f.endswith(".mcmeta"):
                load_json(full)
            if f.endswith(".png.mcmeta") and not os.path.isfile(full[:-len(".mcmeta")]):
                err("orphan %s" % os.path.relpath(full, ROOT))

    # ---- Minecraft language files
    en = load_json(os.path.join(ASSETS, "lang", "en_us.json")) or {}
    th = load_json(os.path.join(ASSETS, "lang", "th_th.json")) or {}
    need = set(key_names) | {category} | {"effect.%s.%s" % (MODID, e) for e in effects}
    for k in sorted(need):
        if k not in en:
            err("lang/en_us.json lacks %s" % k)
        if k not in th:
            err("lang/th_th.json lacks %s" % k)
    for k in sorted(set(en) ^ set(th)):
        err("lang key only in one language file: %s" % k)
    for k in sorted(set(en) - need):
        err("lang key not used by the code: %s" % k)

    # ---- pack / mods metadata
    pm = load_json(os.path.join(RES, "pack.mcmeta"))
    if pm and pm.get("pack", {}).get("pack_format") != 15:
        err("pack.mcmeta pack_format must be 15 for 1.20.1")
    toml = read(os.path.join(RES, "META-INF", "mods.toml"))
    if 'modId="%s"' % MODID not in toml.replace(" ", ""):
        err("mods.toml has no modId=%s" % MODID)

    if errors:
        print("asset check FAILED (%d problems):" % len(errors))
        for e in errors:
            print("  - " + e)
        return 1
    print("asset check ok: %d skill icons, %d class icons, %d particles, %d effects, %d MC lang keys"
          % (len(skills), len(classes), len(particles), len(effects), len(en)))
    return 0


if __name__ == "__main__":
    sys.exit(main())
