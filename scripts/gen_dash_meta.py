"""Generates helper/dash_meta.go (Title IDs + LaunchBox art URLs per catalog index).

Uses tools/make_helper_catalog.py's own parsers so every catalog index `id`
matches embeddedCatalog.Games[id] (the index enqueueGame takes). Asserts name
order against catalog.json before writing anything.
"""
import json
import os
import re
import sys

HERE = os.path.dirname(os.path.abspath(__file__))
ROOT = os.path.abspath(os.path.join(HERE, ".."))
REPO = os.path.abspath(os.path.join(ROOT, "..", "..", "tmp-issue157", "repo"))
sys.path.insert(0, os.path.join(REPO, "tools"))

import make_helper_catalog as mhc  # noqa: E402

tids = []
regions = []


def disc_meta(header, items_array, discs_array, release_discs_array, releases_array, games_array, game_count_define, cat):
    text = mhc.header(header)
    discs = []
    for body in mhc.entries(text, discs_array):
        s = mhc.strings(body)
        n = mhc.nums(body)
        discs.append((n[0], s[0]))
    release_discs = mhc.nums(mhc.block(text, release_discs_array))
    releases = []
    for body in mhc.entries(text, releases_array):
        s = mhc.strings(body)
        n = mhc.nums(body)
        releases.append((n[0], n[1], n[2]))
    out_t, out_r = [], []
    for body in mhc.entries(text, games_array):
        s = mhc.strings(body)
        n = mhc.nums(body)
        tid, reg, first_release, release_count = n[0], n[1], n[2], n[3]
        if release_count == 0:
            continue
        out_t.append(tid)
        out_r.append(reg)
    assert len(out_t) == len(cat), (header, len(out_t), len(cat))
    return out_t, out_r


def arcade_meta(header, games_array, game_count_define, cat):
    text = mhc.header(header)
    out_t = []
    for body in mhc.entries(text, games_array):
        s = mhc.strings(body)
        n = mhc.nums(body)
        # n: size(0), titleId(1), contentType(2), packages(3), item(4)
        out_t.append(n[1])
    assert len(out_t) == len(cat), (header, len(out_t), len(cat))
    return out_t


def disc_names(header, games_array, game_count_define):
    text = mhc.header(header)
    out = []
    for body in mhc.entries(text, games_array):
        s = mhc.strings(body)
        n = mhc.nums(body)
        if n[3] == 0:
            continue
        out.append(s[0])
    return out


def arcade_names(header, games_array, game_count_define):
    text = mhc.header(header)
    return [mhc.strings(b)[0] for b in mhc.entries(text, games_array)]


def main():
    with open(os.path.join(REPO, "helper", "catalog.json"), encoding="utf-8") as f:
        catalog_games = json.load(f)["games"]

    x360 = [g for g in catalog_games if g["p"] == "x360"]
    xbox = [g for g in catalog_games if g["p"] == "xbox"]
    xbla = [g for g in catalog_games if g["p"] == "xbla"]
    xblig = [g for g in catalog_games if g["p"] == "xblig"]

    assert disc_names("StoreTitles.h", "kStoreGames", "STORE_GAME_COUNT") == [g["n"] for g in x360], "x360 order mismatch"
    assert disc_names("XboxTitles.h", "kXboxGames", "XBOX_GAME_COUNT") == [g["n"] for g in xbox], "xbox order mismatch"
    assert arcade_names("XblaTitles.h", "kXblaGames", "XBLA_GAME_COUNT") == [g["n"] for g in xbla], "xbla order mismatch"
    assert arcade_names("XbligTitles.h", "kXbligGames", "XBLIG_GAME_COUNT") == [g["n"] for g in xblig], "xblig order mismatch"

    # Full catalog order is x360 + xbox + xbla + xblig (make_helper_catalog.main).
    assert catalog_games == x360 + xbox + xbla + xblig, "catalog platform order differs from make_helper_catalog.py"

    t360, r360 = disc_meta("StoreTitles.h", "kStoreItems", "kStoreDiscs", "kStoreReleaseDiscs", "kStoreReleases", "kStoreGames", "STORE_GAME_COUNT", x360)
    txbox, rxbox = disc_meta("XboxTitles.h", "kXboxItems", "kXboxDiscs", "kXboxReleaseDiscs", "kXboxReleases", "kXboxGames", "XBOX_GAME_COUNT", xbox)
    tbla = arcade_meta("XblaTitles.h", "kXblaGames", "XBLA_GAME_COUNT", xbla)
    tlig = arcade_meta("XbligTitles.h", "kXbligGames", "XBLIG_GAME_COUNT", xblig)

    tids = t360 + txbox + tbla + tlig
    regs = r360 + rxbox + [0] * len(tbla) + [0] * len(tlig)
    assert len(tids) == len(catalog_games) and len(regs) == len(catalog_games)

    # LaunchBox cover/background file tables for title IDs present in catalog.
    tid_set = {t for t in tids if t != 0}

    def lb_map(header_name, array_name):
        txt = mhc.header(header_name)
        m = re.search(r"\b" + re.escape(array_name) + r"\[\]\s*=\s*\{(.*?)\};", txt, re.S)
        out = {}
        if not m:
            return out
        body = re.sub(r"//[^\n]*", "", m.group(1))
        for body_ent in mhc.entries(body + "{}", "x") if False else re.findall(r"\{([^{}]*)\}", body):
            hm = re.search(r"0[xX][0-9A-Fa-f]+", body_ent)
            sm = re.search(r'"([^"]+)"', body_ent)
            if hm and sm:
                key = int(hm.group(0), 16)
                if key in tid_set:
                    out[key] = sm.group(1)
        return out

    lb_bg = lb_map("LaunchBoxBackgrounds.h", "kLaunchBoxBackgrounds")
    lb_cov = lb_map("LaunchBoxFronts.h", "kLaunchBoxFronts")

    lines = [
        "// Code generated by OmniDash scripts/gen_dash_meta.py from Omni360 store tables. DO NOT EDIT.",
        "package main",
        "",
        "// dashCatalogMeta is parallel to embeddedCatalog.Games (same index as enqueueGame).",
        "type dashCatalogMeta struct {",
        "\tTitleID uint32",
        "\tRegions uint32",
        "}",
        "",
        "var dashCatalogMetas = []dashCatalogMeta{",
    ]
    for t, r in zip(tids, regs):
        lines.append(f"\t{{0x{t:08X}, 0x{r:X}}},")
    lines.append("}")
    lines.append("")

    def write_map(name, d):
        lines.append(f"var {name} = map[uint32]string{{")
        for k in sorted(d):
            lines.append(f"\t0x{k:08X}: {json.dumps(d[k])},")
        lines.append("}")
        lines.append("")

    write_map("dashLBBackgrounds", lb_bg)
    write_map("dashLBFronts", lb_cov)

    out = os.path.join(REPO, "helper", "dash_meta.go")
    with open(out, "w", encoding="utf-8", newline="\n") as f:
        f.write("\n".join(lines))
    non_zero = sum(1 for t in tids if t)
    print(f"wrote {out}: {len(tids)} entries, {non_zero} with TitleID, LB bg {len(lb_bg)}, LB cover {len(lb_cov)}")


if __name__ == "__main__":
    main()
