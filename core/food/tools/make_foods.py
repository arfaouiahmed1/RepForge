# /// script
# requires-python = ">=3.12"
# dependencies = []
# ///
"""Writes src/main/assets/foods.db from three USDA FoodData Central downloads (public domain, CC0)
and the Tunisian recipes in dishes.json.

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

DATABASE_VERSION = 2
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
# The dietary survey's foods, mostly cooked dishes. They only add foods the releases above lack.
PREPARED = (
    "FoodData_Central_survey_food_json_2024-10-31.zip",
    "dfb06ae7ddc397ccd570b91c14b75438ab2ba39f64f22d321f61d4a52a77f3eb",
)
DISHES = Path(__file__).resolve().parent / "dishes.json"
OUTPUT = Path(__file__).resolve().parents[1] / "src" / "main" / "assets" / "foods.db"

DROPPED_CATEGORIES = {"Baby Foods", "Fast Foods", "Restaurant Foods"}
# The survey's categories and names that would only crowd the search.
DROPPED_PREPARED = ("Baby", "Formula", "Human milk")
DROPPED_VARIANTS = ("NS as to", "from fast food", "from restaurant")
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
        described = portion.get("portionDescription")
        if described:
            # The survey describes a portion in words; its modifier is only a code.
            label = "" if described == "Quantity not specified" else described.removeprefix("1 ")
        else:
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
    # "Not further specified" is the survey's way of saying the plain one.
    name = name.removesuffix(", NFS")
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


def same_food(name):
    """One key for "Bananas, raw" and "Banana, raw", or "Egg, raw, fresh" and "Egg, raw"."""
    words = re.findall(r"\w+", name.casefold())
    return " ".join(word.removesuffix("s") for word in words if word != "fresh")


def prepared(foods, rows):
    """The survey foods worth adding to rows, and how many were left out for each reason."""
    taken = {same_food(values[1]) for values in rows}
    added = []
    dropped = collections.Counter()
    for food in sorted(foods, key=lambda item: item["fdcId"]):
        category = (food.get("wweiaFoodCategory") or {}).get("wweiaFoodCategoryDescription", "")
        values = row(food)
        if category.startswith(DROPPED_PREPARED):
            dropped["baby food or formula"] += 1
        elif any(variant in values[1] for variant in DROPPED_VARIANTS):
            dropped["survey variant"] += 1
        elif is_branded(values[1]):
            dropped["brand name"] += 1
        elif values[2] is None:
            dropped["no energy value"] += 1
        elif same_food(values[1]) in taken:
            dropped["duplicate"] += 1
        else:
            taken.add(same_food(values[1]))
            added.append(values)
    return added, dropped


def dishes(book, foods):
    """A row for every recipe: what goes in, added up and divided by what comes out."""
    by_name = {}
    for food in foods:
        values = row(food)
        by_name[values[1]] = values
    rows = []
    for dish in book["dishes"]:
        totals = [0.0] * 4
        for ingredient, grams in dish["recipe"].items():
            name = book["ingredients"][ingredient]
            values = by_name.get(name)
            if values is None or None in values[2:6]:
                raise SystemExit(f"{dish['name']}: no complete USDA record called {name!r}")
            totals = [total + value * grams / 100 for total, value in zip(totals, values[2:6])]
        per_100 = [round(total * 100 / dish["finished_grams"], 1) for total in totals]
        rows.append((dish["id"], f"{dish['name']} (Tunisian estimate)", *per_100, dish["serving_grams"]))
    return rows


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
        survey = download(Path(folder), *PREPARED)
    rows, dropped = select(sources)
    added, left_out = prepared(survey, rows)
    book = json.loads(DISHES.read_text(encoding="utf-8"))
    # SR Legacy is the source the recipes name their ingredients from.
    home = dishes(book, sources[-1])
    write(sorted(rows + added + home))
    for reason, count in sorted((dropped + left_out).items()):
        print(f"dropped {count:>5}  {reason}")
    print(f"{len(rows)} foods, {len(added)} prepared, {len(home)} dishes, {OUTPUT.stat().st_size} bytes")


if __name__ == "__main__":
    main()
