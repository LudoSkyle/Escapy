#!/usr/bin/env python3
# Checks each translation against the English source: XML, keys in order, placeholders, plural categories.
# Usage: scripts/check_translations.py [language...]   (all the languages but English by default)
import os, re, sys, xml.etree.ElementTree as ET
# The root of the repository, above this folder
ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
LANGS = sys.argv[1:] or ["fr", "de", "es", "it", "ja", "ko", "nl", "pt", "ru", "tr", "zh"]
CATS = {"ja": {"other"}, "ko": {"other"}, "zh": {"other"}, "ru": {"one", "few", "many", "other"}}
PH = re.compile(r"%\d+\$[sd]")
def load(path):
    root = ET.parse(path).getroot()
    out = []
    for el in root:
        if el.get("translatable") == "false":
            continue
        if el.tag == "string":
            out.append((el.get("name"), "s", el.text or ""))
        elif el.tag == "plurals":
            out.append((el.get("name"), "p", {i.get("quantity"): i.text or "" for i in el}))
    return out
for module in ("shared", "designSystem"):
    src = load(f"{ROOT}/{module}/src/commonMain/composeResources/values/strings.xml")
    for lang in LANGS:
        path = f"{ROOT}/{module}/src/commonMain/composeResources/values-{lang}/strings.xml"
        try:
            tr = load(path)
        except Exception as e:
            print(f"{module} {lang}: {e}"); continue
        problems = []
        if [k for k, _, _ in tr] != [k for k, _, _ in src]:
            problems.append(f"keys differ: missing {sorted(set(k for k,_,_ in src)-set(k for k,_,_ in tr))[:5]} extra {sorted(set(k for k,_,_ in tr)-set(k for k,_,_ in src))[:5]}")
        trd = {k: (t, v) for k, t, v in tr}
        for k, t, v in src:
            if k not in trd: continue
            tt, tv = trd[k]
            if t == "s":
                if sorted(PH.findall(v)) != sorted(PH.findall(tv)):
                    problems.append(f"{k}: placeholders {PH.findall(v)} -> {PH.findall(tv)}")
                if "\\'" in tv: problems.append(f"{k}: escaped apostrophe")
            else:
                want = CATS.get(lang, {"one", "other"})
                if set(tv) != want: problems.append(f"{k}: categories {sorted(tv)}")
                srcph = set(PH.findall(" ".join(v.values())))
                for q, text in tv.items():
                    if not set(PH.findall(text)) <= srcph or not PH.findall(text) and srcph and q != "one":
                        problems.append(f"{k}[{q}]: placeholders {PH.findall(text)}")
        print(f"{module} {lang}: {'OK' if not problems else ''} {len(tr)} entries")
        for p in problems[:8]: print("   ", p)
