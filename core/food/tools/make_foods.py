# /// script
# requires-python = ">=3.12"
# dependencies = []
# ///
"""Writes src/main/assets/foods.db from two USDA FoodData Central downloads (public domain, CC0).

The JSON downloads are used because the CSV archive of this Foundation Foods release has no food table.
Changing a release or the schema means raising DATABASE_VERSION here and in UsdaFoodCatalog, or phones
keep the copy they already have.

Run with: uv run core/food/tools/make_foods.py
"""

import collections
import hashlib
import json
import re
import sqlite3
import tempfile
import urllib.request
import zipfile
from pathlib import Path

DATABASE_VERSION = 1
DOWNLOADS = "https://fdc.nal.usda.gov/fdc-datasets/"
# (file, SHA-256), most preferred first: of two records for one food, the earlier source wins.
RELEASES = [
    (
        "FoodData_Central_foundation_food_json_2026-10-29.zip",
        "dd414cc9f1a132626bad354ef6655972c78b44aff14f16114dc899708663c579",
    ),
    (
        "FoodData_Central_sr_legacy_food_json_2018-04.zip",
        "0fe8ae486a2c8eb42cb96413f058deb51863a46c8fb8eeb4b1fb45006dd338ef",
    ),
]
OUTPUT = Path(__file__).resolve().parents[1] / "src" / "main" / "assets" / "foods.db"

DROPPED_CATEGORIES = {"Baby Foods", "Fast Foods", "Restaurant Foods"}
# USDA writes brand names in capitals. These capital words are not brands.
PLAIN_CAPITALS = {"BBQ", "DHA", "NFS", "USA", "USDA"}
# Manufacturers it writes in ordinary case.
MAKERS = (
    "Andrea's",
    "Archway",
    "Continental Mills",
    "George Weston",
    "Hormel",
    "Interstate Brands",
    "Kraft",
    "Lean Pockets",
    "Martha White",
    "Mary's Gone",
    "Mckee Baking",
    "Mission Foods",
    "Oscar Mayer",
    "Pepperidge Farm",
    "Pillsbury",
    "Reddi Wip",
    "Rudi's",
    "Sage Valley",
    "Udi's",
    "Van's",
)

# Nutrient ids, the preferred one first. Foundation Foods often give energy only as Atwater
# factors: 2048 is food specific, 2047 general.
ENERGY = (1008, 2048, 2047)
PROTEIN = (1003,)
CARBS = (1005, 1050)
FAT = (1004, 1085)

MASS_OR_VOLUME = re.compile(r"(oz|fl oz|lb|g|kg|ml|milliliter|cubic)\b", re.IGNORECASE)


def download(folder, name, digest):
    path = folder / name
    request = urllib.request.Request(DOWNLOADS + name, headers={"User-Agent": "food-database-builder"})
    with urllib.request.urlopen(request, timeout=120) as response:
        path.write_bytes(response.read())
    actual = hashlib.sha256(path.read_bytes()).hexdigest()
    if actual != digest:
        raise SystemExit(f"{name} has changed: expected SHA-256 {digest}, got {actual}")
    with zipfile.ZipFile(path) as archive:
        document = json.loads(archive.read(archive.infolist()[0]).decode("utf-8-sig"))
    return [food for food in next(iter(document.values())) if food]


def amount(amounts, ids):
    for nutrient in ids:
        if nutrient in amounts:
            # Carbohydrate "by difference" comes out slightly negative for some meats.
            return round(max(amounts[nutrient], 0.0), 2)
    return None


def serving_grams(portions):
    """A medium or large one, else the first household measure, else the FDA reference amount."""
    ranked = []
    for portion in portions:
        unit = portion["measureUnit"]["name"]
        label = " ".join(
            part for part in (unit if unit != "undetermined" else "", portion.get("modifier")) if part
        )
        grams = round(portion.get("gramWeight") or 0)
        if grams <= 0 or not label or MASS_OR_VOLUME.match(label):
            continue
        size = label.lower()
        rank = (
            0 if size.startswith("medium") else 1 if size.startswith("large") else 3 if unit == "RACC" else 2
        )
        ranked.append((rank, portion.get("sequenceNumber", 0), portion["id"], grams))
    return min(ranked)[-1] if ranked else None


def is_branded(name):
    capitals = re.findall(r"\b[A-Z][A-Z'&]{2,}", name)
    return name.startswith(MAKERS) or any(word.removesuffix("'S") not in PLAIN_CAPITALS for word in capitals)


def row(food):
    amounts = {
        entry["nutrient"]["id"]: entry["amount"]
        for entry in food["foodNutrients"]
        if entry.get("amount") is not None
    }
    name = re.sub(r"\s*\(Includes foods for USDA's Food Distribution Program\)", "", food["description"])
    return (
        food["fdcId"],
        " ".join(name.split()),
        amount(amounts, ENERGY),
        amount(amounts, PROTEIN),
        amount(amounts, CARBS),
        amount(amounts, FAT),
        serving_grams(food.get("foodPortions", [])),
    )


def known(values):
    return sum(value is not None for value in values[2:6])


def select(sources):
    """The rows to ship, and how many were left out for each reason."""
    rows = {}
    by_number = {}
    by_name = {}
    dropped = collections.Counter()
    for foods in sources:
        for food in sorted(foods, key=lambda item: item["fdcId"]):
            category = (food.get("foodCategory") or {}).get("description")
            values = row(food)
            if category in DROPPED_CATEGORIES:
                dropped[category] += 1
            elif is_branded(values[1]):
                dropped["brand name"] += 1
            elif values[2] is None:
                dropped["no energy value"] += 1
            else:
                number = food.get("ndbNumber")
                name = values[1].casefold()
                other = by_number.get(number) or by_name.get(name)
                if other is not None:
                    dropped["duplicate"] += 1
                    kept = rows[other]
                    # The preferred record stays unless it says less than this one. Either way the
                    # food gets the plainer of the two names, and a serving if one of them has it.
                    values, spare = (values, kept) if known(values) > known(kept) else (kept, values)
                    plain = min(values[1], spare[1], key=len)
                    values = (values[0], plain, *values[2:6], values[6] or spare[6])
                    name = plain.casefold()
                    del rows[other]
                rows[values[0]] = values
                by_name[name] = values[0]
                if number is not None:
                    by_number[number] = values[0]
    return [rows[key] for key in sorted(rows)], dropped


def write(rows):
    OUTPUT.parent.mkdir(parents=True, exist_ok=True)
    OUTPUT.unlink(missing_ok=True)
    database = sqlite3.connect(OUTPUT, isolation_level=None)
    database.execute("PRAGMA page_size = 4096")
    database.execute(f"PRAGMA user_version = {DATABASE_VERSION}")
    database.execute("BEGIN")
    database.execute(
        "CREATE TABLE food(id INTEGER PRIMARY KEY, name TEXT NOT NULL, kcal REAL, protein REAL, "
        "carbs REAL, fat REAL, serving_grams INTEGER)"
    )
    database.executemany("INSERT INTO food VALUES (?, ?, ?, ?, ?, ?, ?)", rows)
    # FTS4 because every Android has it; the index reads its text from the food table.
    database.execute('CREATE VIRTUAL TABLE food_search USING fts4(content="food", name, tokenize=unicode61)')
    database.execute("INSERT INTO food_search(food_search) VALUES ('rebuild')")
    database.execute("INSERT INTO food_search(food_search) VALUES ('optimize')")
    database.execute("COMMIT")
    database.execute("VACUUM")
    database.close()


def main():
    with tempfile.TemporaryDirectory() as folder:
        sources = [download(Path(folder), name, digest) for name, digest in RELEASES]
    rows, dropped = select(sources)
    write(rows)
    for reason, count in sorted(dropped.items()):
        print(f"dropped {count:>5}  {reason}")
    print(f"{len(rows)} foods, {OUTPUT.stat().st_size} bytes")


if __name__ == "__main__":
    main()
