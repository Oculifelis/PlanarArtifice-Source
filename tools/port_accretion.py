"""Copies the accretion machines' data, assets and lang from the 26.1.2 build into this 1.21.1 build.

Run from anywhere: python neoforge-1.21.1/tools/port_accretion.py
Reads the 26.1.2 resources (the output of tools/gen_data.py) and writes 1.21.1 forms:
recipe ingredients become {"item": ...} / {"tag": ...} / {"type": "neoforge:components", ...} objects,
research "obtain" item ids become lists, item definitions (assets/*/items) become models/item files,
and tags and lang are merged into the files already here.
"""
import json
import os
import shutil

HERE = os.path.dirname(os.path.abspath(__file__))
PORT = os.path.dirname(HERE)
ROOT = os.path.dirname(PORT)
SRC = os.path.join(ROOT, "src", "main", "resources")
DST = os.path.join(PORT, "src", "main", "resources")
NS = "primalartifice"
IDS = ["crystal_block", "fortified_jar", "crystal_water", "flowing_crystal_water", "crystal_water_bucket", "crystal_bore",
       "aspect_combiner", "aura_charger", "crystal_lamp"]
FULL_IDS = {f"{NS}:{i}" for i in IDS}


def load(path):
    with open(path, encoding="utf-8") as f:
        return json.load(f)


def save(path, obj):
    os.makedirs(os.path.dirname(path), exist_ok=True)
    with open(path, "w", encoding="utf-8", newline="\n") as f:
        f.write(json.dumps(obj, indent=2, ensure_ascii=False))


def ingredient(i):
    if isinstance(i, str):
        return {"tag": i[1:]} if i.startswith("#") else {"item": i}
    if isinstance(i, list):
        return [ingredient(x) for x in i]
    if isinstance(i, dict) and "neoforge:ingredient_type" in i:
        out = {k: v for k, v in i.items() if k != "neoforge:ingredient_type"}
        out["type"] = i["neoforge:ingredient_type"]
        return out
    return i


def recipe(r):
    r = dict(r)
    if "key" in r:
        r["key"] = {k: ingredient(v) for k, v in r["key"].items()}
    for field in ("catalyst", "ingredient"):
        if field in r:
            r[field] = ingredient(r[field])
    for field in ("components", "ingredients"):
        if field in r and isinstance(r[field], list):
            r[field] = [ingredient(x) for x in r[field]]
    return r


def research(o):
    if isinstance(o, dict):
        o = {k: research(v) for k, v in o.items()}
        if "obtain" in o:
            for req in o["obtain"]:
                if isinstance(req.get("items"), str):
                    req["items"] = [req["items"]]
        return o
    if isinstance(o, list):
        return [research(x) for x in o]
    return o


def port_data():
    # The accretion files, as listed by their hand-written sources, read from the generated 26.1.2 output.
    srcroot = os.path.join(ROOT, "tools", "sources", "accretion", "data")
    for base, _, files in os.walk(srcroot):
        for f in files:
            rel = os.path.relpath(os.path.join(base, f), srcroot)
            obj = load(os.path.join(SRC, "data", NS, rel))
            if rel.startswith("recipe"):
                obj = recipe(obj)
            elif rel.startswith(os.path.join("thaumaturge", "research_entry")):
                obj = research(obj)
            save(os.path.join(DST, "data", NS, rel), obj)


def port_tags():
    datadir = os.path.join(SRC, "data")
    for base, _, files in os.walk(datadir):
        if os.sep + "tags" + os.sep not in base + os.sep:
            continue
        for f in files:
            src = os.path.join(base, f)
            values = [v for v in load(src).get("values", []) if (v if isinstance(v, str) else v.get("id")) in FULL_IDS]
            if not values:
                continue
            dst = os.path.join(DST, os.path.relpath(src, SRC))
            tag = load(dst) if os.path.exists(dst) else {"values": []}
            for v in values:
                if v not in tag["values"]:
                    tag["values"].append(v)
            save(dst, tag)


def port_lang():
    path = os.path.join(DST, "assets", NS, "lang", "en_us.json")
    lang = load(path)
    lang.update(load(os.path.join(ROOT, "tools", "sources", "accretion", "lang.json")))
    save(path, lang)


ITEM_MODELS = {
    # Machines show their block model with the rotor drawn in its rest pose.
    "crystal_bore": ("composite", "crystal_bore", "crystal_bore_rotor"),
    "aspect_combiner": ("composite", "aspect_combiner", "aspect_combiner_rotor"),
    "aura_charger": ("composite", "aura_charger", "aura_charger_rotor"),
    "crystal_lamp": ("block", "crystal_lamp"),
    "crystal_block": ("block", "crystal_block"),
    # Drawn by Thaumaturge's jar item renderer (block plus the essentia inside), as on 26.1.2.
    "fortified_jar": ("special",),
}


def port_assets():
    a_src = os.path.join(SRC, "assets", NS)
    a_dst = os.path.join(DST, "assets", NS)
    for name in ("crystal_block", "fortified_jar", "crystal_water", "crystal_bore", "aspect_combiner", "aura_charger", "crystal_lamp"):
        shutil.copy2(os.path.join(a_src, "blockstates", name + ".json"), os.path.join(a_dst, "blockstates", name + ".json"))
    for f in os.listdir(os.path.join(a_src, "models", "block")):
        if any(f.startswith(n) for n in ("crystal_", "fortified_jar", "aspect_combiner", "aura_charger")):
            shutil.copy2(os.path.join(a_src, "models", "block", f), os.path.join(a_dst, "models", "block", f))
    tex = os.path.join(a_src, "textures", "block")
    for f in os.listdir(tex):
        if any(f.startswith(n) for n in ("crystal_", "jar_side_fortified", "jar_top_fortified", "aspect_combiner", "aura_charger")):
            s = os.path.join(tex, f)
            d = os.path.join(a_dst, "textures", "block", f)
            if os.path.isdir(s):
                shutil.copytree(s, d, dirs_exist_ok=True)
            else:
                shutil.copy2(s, d)
    items = os.path.join(a_dst, "models", "item")
    for name, spec in ITEM_MODELS.items():
        if spec[0] == "block":
            save(os.path.join(items, name + ".json"), {"parent": f"{NS}:block/{spec[1]}"})
        elif spec[0] == "special":
            save(os.path.join(items, name + ".json"), {"parent": "thaumaturge:item/special_block_item_base"})
        else:
            save(os.path.join(items, name + ".json"), {
                "parent": "minecraft:block/block",
                "loader": "neoforge:composite",
                "children": {
                    "base": {"parent": f"{NS}:block/{spec[1]}"},
                    "rotor": {"parent": f"{NS}:block/{spec[2]}"},
                },
                "textures": {"particle": f"{NS}:block/{spec[1]}_model"},
            })
    save(os.path.join(items, "crystal_water_bucket.json"), {
        "parent": "neoforge:item/default",
        "loader": "neoforge:fluid_container",
        "fluid": f"{NS}:crystal_water",
        "textures": {
            "base": "minecraft:item/bucket",
            "fluid": "neoforge:item/mask/bucket_fluid",
            "cover": "neoforge:item/mask/bucket_fluid_cover",
        },
    })


if __name__ == "__main__":
    port_data()
    port_tags()
    port_lang()
    port_assets()
    print("ported accretion data, tags, lang and assets")
