"""Says how many of the auctions running now /ahs can complete, and what the list of items misses.

Only reads: `update-items` is what writes the list. Shows no seller and no auction ID.
"""

import argparse
import base64
import gzip
import http.client
import json
import re
import struct
import sys
import time
import unicodedata
from collections import defaultdict
from pathlib import Path

HOST = "api.hypixel.net"
PATH = "/v2/skyblock/auctions?page={}"
CATALOGUE = Path("src/main/resources/io/github/ciznia/hypixelautocomplete/completion/items.json")
ATTEMPTS = 6
SHOWN = 20
# Not 1, which any other failure gives, such as a download
UNDER_MINIMUM = 3


def download(connection, page):
    for attempt in range(1, ATTEMPTS + 1):
        try:
            # Opens the connection again if it was closed
            connection.request("GET", PATH.format(page), headers={"Accept-Encoding": "gzip", "User-Agent": "check-auctions"})
            response = connection.getresponse()
            body = response.read()
            if response.status != 200:
                raise ValueError(f"Hypixel answered {response.status} {response.reason}")
            if response.headers.get("Content-Encoding") == "gzip":
                body = gzip.decompress(body)
            answer = json.loads(body)
            if not answer.get("success"):
                raise ValueError(answer.get("cause", "Hypixel answered without success"))
            return answer
        except (OSError, EOFError, ValueError, http.client.HTTPException) as error:
            connection.close()
            if attempt == ATTEMPTS:
                sys.exit(f"Page {page} of the auctions failed to download {ATTEMPTS} times, so there is no percentage: {error}")
            time.sleep(attempt)


def running_auctions():
    # One connection for every page: a weak network fails when connections open, above all several at once
    connection = http.client.HTTPSConnection(HOST, timeout=10)
    first = download(connection, 0)
    pages = [first, *(download(connection, page) for page in range(1, first["totalPages"]))]
    connection.close()
    # An auction moves to the next page when another one starts during the download
    return list({auction["uuid"]: auction for page in pages for auction in page["auctions"]}.values())


class Nbt:
    """Reads NBT, Minecraft's binary format, which holds the ID of an auctioned item."""

    NUMBERS = {1: ">b", 2: ">h", 3: ">i", 4: ">q", 5: ">f", 6: ">d"}
    ARRAYS = {7: 1, 11: 4, 12: 8}

    def __init__(self, data):
        self.data = data
        self.at = 0

    def number(self, layout):
        (value,) = struct.unpack_from(layout, self.data, self.at)
        self.at += struct.calcsize(layout)
        return value

    def skip(self, length):
        self.at += length
        return self.data[self.at - length : self.at]

    def text(self):
        return self.skip(self.number(">H")).decode("utf-8", "replace")

    def value(self, kind):
        if kind in self.NUMBERS:
            return self.number(self.NUMBERS[kind])
        if kind in self.ARRAYS:
            return self.skip(self.number(">i") * self.ARRAYS[kind])
        if kind == 8:
            return self.text()
        if kind == 9:
            kind = self.number(">b")
            return [self.value(kind) for _ in range(self.number(">i"))]
        if kind == 10:
            fields = {}
            while (kind := self.number(">b")) != 0:
                name = self.text()
                fields[name] = self.value(kind)
            return fields
        raise ValueError(f"unknown NBT type {kind}")

    def root(self):
        kind = self.number(">b")
        self.text()
        return self.value(kind)


def item_id(auction):
    """The ID as items.json writes it. The rarity of a pet is left out, as in BAT;"""
    data = Nbt(gzip.decompress(base64.b64decode(auction["item_bytes"]))).root()
    fields = data["i"][0]["tag"].get("ExtraAttributes", {})
    item = fields.get("id", "no ID")
    if item == "PET":
        return json.loads(fields["petInfo"])["type"] + ";"
    if item in ("RUNE", "UNIQUE_RUNE") and fields.get("runes"):
        rune, level = next(iter(fields["runes"].items()))
        return f"{rune}_RUNE;{level}"
    if item == "POTION" and "potion" in fields:
        return f"POTION_{fields['potion'].upper()};{fields.get('potion_level', 1)}"
    return item


def words(text):
    """A space around each word, so that "bat" is not found in "combat"."""
    text = unicodedata.normalize("NFKD", re.sub("§.", "", text)).lower()
    return f" {' '.join(re.sub(r"[^\w' ]", ' ', text).split())} "


def has_any_name(title, names):
    parts = title.split()
    return any(
        f" {' '.join(parts[start:end])} " in names for start in range(len(parts)) for end in range(start + 1, len(parts) + 1)
    )


def percentage(part, total):
    # Rounded down, so that 100 % means all of them
    return f"{part * 10000 // total / 100:.2f} % ({part:,})"


def main():
    parser = argparse.ArgumentParser(prog="check-auctions", description=__doc__.splitlines()[0])
    parser.add_argument(
        "--minimum",
        type=float,
        metavar="PERCENT",
        help=f"exit with {UNDER_MINIMUM} when fewer titles than this have a suggested name of their item",
    )
    minimum = parser.parse_args().minimum

    items = [item for item in json.loads(CATALOGUE.read_text())["items"] if "auction" in item.get("in", [])]
    if not items:
        sys.exit(f"{CATALOGUE} has no item to auction")
    names = {words(item["name"]) for item in items}
    by_id = defaultdict(set)
    for item in items:
        by_id[item["id"]].add(words(item["name"]))
        if ";" in item["id"]:
            by_id[item["id"].split(";")[0] + ";"].add(words(item["name"]))

    print("Downloading the auctions running now", file=sys.stderr)
    auctions = running_auctions()
    if not auctions:
        sys.exit("Hypixel lists no auction, so there is no percentage")

    by_title = by_item = 0
    missing = defaultdict(list)
    for auction in auctions:
        title = words(auction["item_name"])
        by_title += has_any_name(title, names)
        item = item_id(auction)
        # The auction house has one ID for the hats of every colour, and the list has one for each
        own_names = by_id.get(item) or {name for key in by_id if key.startswith(item + "_") for name in by_id[key]}
        # Some old auctions have another ID than the list for the same item, such as COAL:1 for CHARCOAL
        if title in names or any(name in title for name in own_names):
            by_item += 1
        else:
            missing[item].append(auction["item_name"])

    print(f"{len(auctions):,} auctions running, {len(names):,} names suggested")
    print(f"Title has a suggested name:             {percentage(by_title, len(auctions))}")
    print(f"Title has a suggested name of its item: {percentage(by_item, len(auctions))}")
    if missing:
        ranked = sorted(missing.items(), key=lambda entry: (-len(entry[1]), entry[0]))
        print(f"\nMissing items, by number of auctions ({min(SHOWN, len(ranked))} of {len(ranked)}):")
        for item, titles in ranked[:SHOWN]:
            print(f"{len(titles):6}  {item.rstrip(';')}, such as \"{titles[0]}\"")

    if minimum is not None and by_item * 100 / len(auctions) < minimum:
        print(f"The list of items is under the minimum of {minimum:g} %", file=sys.stderr)
        sys.exit(UNDER_MINIMUM)


main()
