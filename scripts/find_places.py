"""Finds your campus places on OpenStreetMap, writes data/campus/places.csv,
then runs LabelMaker so every place gets its nearest junction.

Run from the project folder:   python scripts/find_places.py
Needs internet the first time (answers are saved in data/campus/osm_names.json).
Only uses the Python standard library.
"""
import csv
import json
import re
import subprocess
import sys
import urllib.parse
import urllib.request
from pathlib import Path

CAMPUS = Path("data/campus")
CACHE = CAMPUS / "osm_names.json"
MANUAL = CAMPUS / "places_manual.csv"      # your own lines, they always win
SERVERS = ["https://overpass-api.de/api/interpreter",
           "https://overpass.kumi.systems/api/interpreter"]

# what you call it -> words to look for in the OpenStreetMap names, best guess first
PLACES = {
    "Zakariya Hostel": ["zakariya hostel", "zakaria hostel", "zakariya"],
    "NUST Gate 1": ["nust gate 1", "gate 1"],
    "NUST Gate 2": ["nust gate 2", "gate 2"],
    "Concordia 1": ["concordia 1", "concordia i"],
    "Concordia 2": ["concordia 2", "concordia ii"],
    "South Edge Cafe": ["south edge"],
    "Central Library": ["central library"],
    "Main Office": ["main office", "administration block"],
    "Gate 10": ["gate 10"],
    "NSTP": ["nstp", "national science and technology park", "science and technology park"],
    "SINES": ["sines", "interdisciplinary engineering"],
    "HBL Ground": ["hbl ground", "hbl"],
    "Amna Hostel": ["amna hostel", "amna"],
    "SEECS": ["seecs", "electrical engineering and computer science"],
    "SMME": ["smme", "mechanical and manufacturing engineering"],
    "SADA": ["sada", "art design and architecture"],
    "SNS": ["sns", "natural sciences"],
    "NBS": ["nbs", "nust business school", "business school"],
    "S3H": ["s3h", "social sciences and humanities"],
    "CIPS": ["cips", "international peace and stability", "peace and stability"],
    "SCME": ["scme", "chemical and materials engineering"],
    "ASAB": ["asab", "applied biosciences"],
    "NICE": ["nice", "institute of civil engineering"],
    "Sports Complex": ["sports complex"],
}
NAME_KEYS = ["name", "alt_name", "short_name", "official_name", "old_name", "name:en", "abbr", "loc_name"]


def norm(text):
    return " ".join(re.sub(r"[^a-z0-9]+", " ", text.lower()).split())


def campus_box(pad=0.004):
    rows = list(csv.reader(open(CAMPUS / "vertices.csv")))[1:]
    lats = [float(r[2]) for r in rows]
    lons = [float(r[3]) for r in rows]
    return min(lats) - pad, min(lons) - pad, max(lats) + pad, max(lons) + pad


def download(box):
    query = '[out:json][timeout:60];nwr["name"](%f,%f,%f,%f);out tags center;' % box
    body = urllib.parse.urlencode({"data": query}).encode()
    for url in SERVERS:
        try:
            request = urllib.request.Request(url, body, {"User-Agent": "sssp-campus-routing student project"})
            with urllib.request.urlopen(request, timeout=90) as answer:
                return json.load(answer)["elements"]
        except Exception as problem:
            print("  %s failed: %s" % (url, problem))
    sys.exit("Could not reach OpenStreetMap. Check your internet and run again.")


def features():
    if not CACHE.exists() or "--refresh" in sys.argv:
        print("asking OpenStreetMap for named places inside the campus box...")
        CACHE.write_text(json.dumps(download(campus_box())))
    found = []
    for item in json.loads(CACHE.read_text()):
        lat = item.get("lat") or item.get("center", {}).get("lat")
        lon = item.get("lon") or item.get("center", {}).get("lon")
        if lat is None:
            continue
        names = [(item["tags"][k], norm(item["tags"][k])) for k in NAME_KEYS if k in item["tags"]]
        found.append((item["tags"].get("name", ""), item["tags"].get("amenity", item["tags"].get("building", "")),
                      float(lat), float(lon), names))
    return found


# a match like "SEECS Car parking" is almost never the building you want
SIDE_THINGS = ["parking", "car park", "cafe", "canteen", "construction", "mosque", "atm", "bus stop",
               "restaurant", "shop", "bank", "toilet", "under construction", "ground"]


def best_match(place, terms, all_features):
    scored = []
    for name, kind, lat, lon, names in all_features:
        score = 0
        for rank, term in enumerate(terms):
            bonus = (len(terms) - rank) * 0.1
            short = " " not in term and len(term) <= 5   # abbreviations like NICE must be written in capitals
            for raw, tag in names:
                if tag == term:
                    score = max(score, 3 + bonus)
                elif short:
                    if re.search(r"(?<![A-Za-z0-9])%s(?![A-Za-z0-9])" % re.escape(term.upper()), raw):
                        score = max(score, 2 + bonus)
                elif re.search(r"(?<![a-z0-9])%s(?![a-z0-9])" % re.escape(term), tag):
                    score = max(score, 1 + bonus - len(tag) / 1000)
        if score:
            text = norm(name)
            if any(word in text and word not in norm(place) for word in SIDE_THINGS):
                score -= 1.5
            if kind in ("university", "yes", "school", "college", "library", "dormitory", "hostel", "sports_centre"):
                score += 0.2
            scored.append((score, name, kind, lat, lon))
    scored.sort(key=lambda s: -s[0])
    return scored


def main():
    all_features = features()
    print("%d named things in the campus box\n" % len(all_features))
    manual = {}
    if MANUAL.exists():
        for row in list(csv.reader(open(MANUAL)))[1:]:
            if len(row) >= 3:
                manual[row[0].strip()] = (float(row[1]), float(row[2]))

    rows, missing = [], []
    for place, terms in PLACES.items():
        if place in manual:
            rows.append((place,) + manual[place])
            print("%-18s from places_manual.csv" % place)
            continue
        hits = best_match(place, [norm(t) for t in terms], all_features)
        if not hits:
            missing.append(place)
            print("%-18s NOT FOUND" % place)
            continue
        score, name, kind, lat, lon = hits[0]
        close = [h for h in hits[1:] if abs(h[0] - score) < 0.05]
        flag = "   <-- %d equally good matches, check" % (len(close) + 1) if close else ""
        print("%-18s = \"%s\" (%s)%s" % (place, name, kind or "?", flag))
        for other in close[:3]:
            print("%-18s   also: \"%s\" (%s)" % ("", other[1], other[2] or "?"))
        rows.append((place, lat, lon))
    for place, (lat, lon) in manual.items():
        if place not in PLACES:
            rows.append((place, lat, lon))

    with open(CAMPUS / "places.csv", "w", newline="") as out:
        out.write("name,lat,lon\n")
        for place, lat, lon in rows:
            out.write("%s,%.7f,%.7f\n" % (place, lat, lon))
    print("\nsaved data/campus/places.csv with %d places" % len(rows))

    if missing:
        print("\nNot found: " + ", ".join(missing))
        print("Add them yourself: right-click the spot in Google Maps, copy the coordinates, and add a line")
        print("to data/campus/places_manual.csv, like   SADA,33.6412,72.9921   (first line: name,lat,lon)")
        print("then run this script again.")

    if "--no-label" not in sys.argv and Path("target/classes").exists():
        print("\nfinding the nearest junction for each place...\n")
        subprocess.run(["java", "-cp", "target/classes", "sssp.LabelMaker"])


main()