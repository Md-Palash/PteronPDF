#!/usr/bin/env python3
"""
Fetches the app fonts from the google/fonts repository, pins variable fonts to static Regular/Bold, trims them to
Latin, and writes them to app/src/main/res/font as <family>_regular.ttf / <family>_bold.ttf.

 * Fonts already present in res/font are left alone (so the ones committed to the repo win).
 * A font that can't be fetched is skipped with a warning; the app only lists fonts whose files exist.
 * Aptos is Microsoft-licensed and is not on Google Fonts, so it is not fetched; drop licensed files in by hand as
   aptos_regular.ttf / aptos_bold.ttf and it appears in the font list automatically.

Needs: pip install fonttools
"""
import json, os, re, sys, tempfile, urllib.request

OUT = os.path.join(os.path.dirname(__file__), "..", "app", "src", "main", "res", "font")
API = "https://api.github.com/repos/google/fonts/contents/"
LATIN = (list(range(0x20, 0x7F)) + list(range(0xA0, 0x100)) +
         [0x2013, 0x2014, 0x2018, 0x2019, 0x201C, 0x201D, 0x2022, 0x2026, 0x20AC])

# resource name -> (candidate directories in google/fonts, weights to produce)
FAMILIES = {
    "inter":       (["ofl/inter"], [400, 700]),
    "outfit":      (["ofl/outfit"], [400, 700]),
    "playfair":    (["ofl/playfairdisplay"], [400, 700]),
    "cinzel":      (["ofl/cinzel"], [400]),
    "roboto":      (["apache/roboto", "ofl/roboto"], [400, 700]),
    "lato":        (["ofl/lato"], [400, 700]),
    "playwrite_us": (["ofl/playwriteusmodern", "ofl/playwriteustrad", "ofl/playwriteus"], [400]),
}


def get(url):
    req = urllib.request.Request(url, headers={"User-Agent": "pteron-fonts"})
    tok = os.environ.get("GITHUB_TOKEN")
    if tok and "api.github.com" in url:
        req.add_header("Authorization", f"Bearer {tok}")
    with urllib.request.urlopen(req, timeout=60) as r:
        return r.read()


def list_dir(path):
    try:
        return json.loads(get(API + path))
    except Exception:
        return None


def pick(files, weight):
    """Returns (entry, is_variable). Prefers a non-italic variable font, else the static Regular/Bold file."""
    ttf = [f for f in files if f["name"].lower().endswith(".ttf") and "italic" not in f["name"].lower()]
    var = [f for f in ttf if "[" in f["name"]]
    if var:
        return var[0], True
    want = "-bold.ttf" if weight >= 600 else "-regular.ttf"
    stat = [f for f in ttf if f["name"].lower().endswith(want)]
    return (stat[0], False) if stat else (None, False)


def build(res, weight, entry, variable):
    from fontTools.ttLib import TTFont
    from fontTools import subset
    from fontTools.varLib import instancer

    data = get(entry["download_url"])
    with tempfile.NamedTemporaryFile(suffix=".ttf", delete=False) as tmp:
        tmp.write(data)
    try:
        font = TTFont(tmp.name)
        if variable and "fvar" in font:
            loc = {}
            for ax in font["fvar"].axes:
                target = weight if ax.axisTag == "wght" else (100 if ax.axisTag == "wdth" else ax.defaultValue)
                loc[ax.axisTag] = max(ax.minValue, min(ax.maxValue, target))
            font = instancer.instantiateVariableFont(font, loc)
        opts = subset.Options()
        opts.layout_features = ["kern", "liga"]
        opts.hinting = False
        opts.notdef_outline = True
        opts.name_IDs = [1, 2, 3, 4, 6]
        sub = subset.Subsetter(opts)
        sub.populate(unicodes=LATIN)
        sub.subset(font)
        suffix = "bold" if weight >= 600 else "regular"
        dest = os.path.join(OUT, f"{res}_{suffix}.ttf")
        font.save(dest)
        return dest, os.path.getsize(dest)
    finally:
        os.unlink(tmp.name)


def main():
    os.makedirs(OUT, exist_ok=True)
    for res, (dirs, weights) in FAMILIES.items():
        for w in weights:
            suffix = "bold" if w >= 600 else "regular"
            if any(os.path.exists(os.path.join(OUT, f"{res}_{suffix}.{e}")) for e in ("ttf", "otf")):
                print(f"= {res}_{suffix}: already in the repo")
                continue
            done = False
            for d in dirs:
                files = list_dir(d)
                if not files:
                    continue
                entry, variable = pick(files, w)
                if not entry:
                    continue
                try:
                    dest, size = build(res, w, entry, variable)
                    print(f"+ {os.path.basename(dest)}  {size // 1024} KB  (from {d}/{entry['name']})")
                    done = True
                    break
                except Exception as e:  # keep going: a missing font must never fail the build
                    print(f"! {res} {w}: {e}", file=sys.stderr)
            if not done:
                print(f"! {res}_{suffix}: not fetched (the app will simply not list this font)", file=sys.stderr)


if __name__ == "__main__":
    main()
