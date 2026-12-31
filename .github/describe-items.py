"""Writes the text of the pull request that updates items.json: what differs between two versions of it."""

import json
import sys
from collections import Counter, defaultdict
from pathlib import Path

USES = {"sack": "Sacks", "bazaar": "Bazaar", "craft": "Craft", "auction": "Auctions"}
SHOWN = 100
SACK_TEST = "src/test/resources/io/github/ciznia/hypixelautocomplete/completion/sack-items.txt"


def read(path):
    """The names of each ID and what each one is used for: an ID has one more line per other name on the auctions."""
    items = defaultdict(dict)
    for item in json.loads(Path(path).read_text())["items"]:
        items[item["id"]][item["name"]] = set(item.get("in", []))
    return items


def uses(names):
    return set().union(*names.values())


def code(text):
    # In a code span, a name can neither be formatting nor notify a GitHub user
    return "`" + text.replace("`", "'") + "`"


def listing(title, lines):
    if not lines:
        return []
    shown = [f"- {line}" for line in lines[:SHOWN]]
    if len(lines) > SHOWN:
        shown.append(f"- and {len(lines) - SHOWN} more")
    # Closed until clicked, as an update can bring a hundred items
    return ["", "<details>", f"<summary>{title}: {len(lines)}</summary>", "", *shown, "", "</details>"]


def described(items, ids):
    return [
        f"{code(id)}: {', '.join(map(code, items[id]))} ({', '.join(sorted(uses(items[id]))) or 'no use'})"
        for id in sorted(ids)
    ]


def main():
    before, after = read(sys.argv[1]), read(sys.argv[2])
    figures = Path(sys.argv[3]).read_text().strip() if len(sys.argv) > 3 else ""

    kept = before.keys() & after.keys()
    renamed = [
        f"{code(id)}: {', '.join(map(code, before[id]))} is now {', '.join(map(code, after[id]))}"
        for id in sorted(kept)
        if before[id].keys() != after[id].keys()
    ]
    moved = [
        f"{code(id)}: "
        + ", ".join(
            [f"+{use}" for use in sorted(uses(after[id]) - uses(before[id]))]
            + [f"-{use}" for use in sorted(uses(before[id]) - uses(after[id]))]
        )
        for id in sorted(kept)
        if uses(before[id]) != uses(after[id])
    ]

    text = [
        "Updates `items.json` from Hypixel's API and NotEnoughUpdates. Written by the `Update items` workflow.",
        "",
        "| Used for | Before | Now | Gained | Lost |",
        "| --- | ---: | ---: | ---: | ---: |",
    ]
    for use, label in {**USES, None: "All items"}.items():
        old, new = ({id for id, names in items.items() if use is None or use in uses(names)} for items in (before, after))
        text.append(f"| {label} | {len(old)} | {len(new)} | {len(new - old)} | {len(old - new)} |")

    text += listing("Added", described(after, after.keys() - before.keys()))
    text += listing("Removed", described(before, before.keys() - after.keys()))
    text += listing("Renamed, or sold under other names", renamed)
    text += listing("Used for something else", moved)

    sacks = [
        Counter((name.lower(), id.lower()) for id, names in items.items() for name, found in names.items() if "sack" in found)
        for items in (before, after)
    ]
    if sacks[0] != sacks[1]:
        lines = [
            *(f"-{id} {name}" for name, id in sorted(sacks[0] - sacks[1])),
            *(f"+{id} {name}" for name, id in sorted(sacks[1] - sacks[0])),
        ]
        text += [
            "",
            "> [!WARNING]",
            "> The sacks changed, so `SackItemsTest` fails until someone checks these lines, makes the same change in "
            f"`{SACK_TEST}` (sorted by name) and corrects the number of items in the test.",
            "",
            "```diff",
            *(line.replace("`", "'") for line in lines),
            "```",
        ]

    text += ["", "## Auctions covered by this list", ""]
    text += ["```text", figures, "```"] if figures else ["Unknown: the auctions could not be downloaded."]
    text += [
        "",
        "## Before merging",
        "",
        "`CI` waits for you: choose **Approve workflows to run** in the merge box. "
        "Without that button, close and reopen this pull request.",
    ]
    print("\n".join(text))


main()
