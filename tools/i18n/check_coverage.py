#!/usr/bin/env python3
"""Translation coverage + hygiene check for Flippy.

`values/strings.xml` is the English source of truth. Every other
`values-<tag>/strings.xml` is a (partial) translation; anything missing
there falls back to English at runtime.

This script reports, per locale:
  * how many of the source keys are translated (coverage),
  * keys present in the locale but absent from the source (EXTRA — these
    trigger Android's ExtraTranslation lint and should be removed),
  * duplicate keys inside the locale,
  * leftover upstream brand tokens in the values ("Dolphy" and its
    transliterations), which should read "Flippy".

Run from the repo root:

    python tools/i18n/check_coverage.py

Exit code is non-zero if any EXTRA keys, duplicates, or brand leaks are
found, so it can be wired into CI if desired.
"""
from __future__ import annotations

import collections
import glob
import os
import re
import sys
import xml.dom.minidom

RES_DIR = os.path.join("app", "src", "main", "res")
DEFAULT = os.path.join(RES_DIR, "values", "strings.xml")

# Brand tokens that must never reach the UI. ".dolphyplugin" (the plugin file
# extension) and "DolphyPrefs" (the preferences file name) are deliberately
# kept, so the Latin matcher skips them with a negative lookahead.
LATIN_BRAND = re.compile(r"[Dd]olphy(?!plugin|[Pp]refs)")
TRANSLITERATIONS = [
    "دولفي",        # Arabic
    "डॉल्फी",        # Hindi
    "ドルフィー",     # Japanese (long)
    "ドルフィ",       # Japanese
    "돌피",          # Korean
    "多菲",          # Chinese (phonetic)
    "海豚",          # Chinese (semantic: "dolphin")
    "Долфі", "долфі", "Дольфі", "дольфі",  # Ukrainian/Russian
]


def names(path: str) -> list[str]:
    doc = xml.dom.minidom.parse(path)
    return [n.getAttribute("name") for n in doc.getElementsByTagName("string")]


def main() -> int:
    if not os.path.exists(DEFAULT):
        print(f"error: {DEFAULT} not found (run from the repo root)", file=sys.stderr)
        return 2

    source = set(names(DEFAULT))
    total = len(source)
    print(f"source keys (values/): {total}\n")

    problems = 0
    for path in sorted(glob.glob(os.path.join(RES_DIR, "values-*", "strings.xml"))):
        tag = os.path.basename(os.path.dirname(path))
        locale_names = names(path)
        locale_set = set(locale_names)

        translated = len(locale_set & source)
        extra = sorted(locale_set - source)
        dups = sorted(k for k, v in collections.Counter(locale_names).items() if v > 1)

        text = open(path, encoding="utf-8").read()
        brand = len(LATIN_BRAND.findall(text)) + sum(text.count(t) for t in TRANSLITERATIONS)

        pct = 100.0 * translated / total if total else 0.0
        line = f"{tag:14} {translated:5}/{total} ({pct:5.1f}%)"
        flags = []
        if extra:
            flags.append(f"EXTRA={len(extra)}")
        if dups:
            flags.append(f"DUPS={len(dups)}")
        if brand:
            flags.append(f"BRAND_LEAK={brand}")
        print(line + ("   " + "  ".join(flags) if flags else ""))

        if extra:
            print(f"               extra: {', '.join(extra[:12])}" + (" ..." if len(extra) > 12 else ""))
            problems += 1
        if dups:
            print(f"               dups:  {', '.join(dups)}")
            problems += 1
        if brand:
            problems += 1

    print()
    if problems:
        print(f"FAIL: {problems} hygiene issue(s) found.")
        return 1
    print("OK: every locale is a clean subset of the source, no brand leaks.")
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
