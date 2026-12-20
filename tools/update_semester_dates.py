#!/usr/bin/env python3
"""Extract semester boundaries from BelGU's published study calendars.

Download the relevant «График» PDFs from https://dekanat.bsuedu.ru/blocks/bsu_nabor/nabor.php
into one directory. Install pdfplumber, then run this tool with that directory
and the first year of the academic year. Check a sample against the PDFs before release.
"""
import argparse
from collections import defaultdict
from datetime import date, timedelta
import hashlib
import re
from pathlib import Path

import pdfplumber


def x(word):
    return (word["x0"] + word["x1"]) / 2


def y(word):
    return (word["top"] + word["bottom"]) / 2


def day_number(lines, mark, top, bottom):
    # Each week contains six cells from Monday through Saturday. Their grid
    # can be shorter than the group row when many groups share a calendar.
    edges = sorted({round(line["top"], 2) for line in lines
                    if top <= line["top"] <= bottom and line["x0"] < x(mark) < line["x1"]})
    for start in range(len(edges) - 6):
        days = edges[start:start + 7]
        height = (days[-1] - days[0]) / 6
        if not 6 <= height <= 18:
            continue
        if any(abs(a + height - b) > .25 for a, b in zip(days, days[1:])):
            continue
        offset = (y(mark) - days[0]) / height
        if 0 < offset < 6 and abs(offset - int(offset) - .5) < .20:
            return int(offset)
    return None


def page_dates(page, year):
    words = page.extract_words(x_tolerance=.25, y_tolerance=.65)
    end = next((w for w in words if w["text"] == "52" and x(w) > .8 * page.width), None)
    if not end:
        return
    cols = {int(w["text"]): x(w) for w in words if abs(y(w) - y(end)) < 1.5
            and re.fullmatch(r"[0-9]{1,2}", w["text"])}
    if not all(i in cols for i in range(1, 53)) or any(cols[i] + 4 >= cols[i+1] for i in range(1, 52)):
        return
    lines = [line for line in page.lines if line["height"] < .2]
    groups = defaultdict(list)
    for word in words:
        if x(word) >= cols[1] or not re.fullmatch(r"[0-9]{8}", word["text"]):
            continue
        borders = [line["top"] for line in lines if line["x0"] < x(word) < line["x1"]]
        top = max((v for v in borders if v < y(word) - 1), default=0)
        bottom = min((v for v in borders if v > y(word) + 1), default=0)
        if top > y(end) and bottom > top + 20:
            groups[top, bottom].append(word["text"])
    first = date(year, 9, 1)
    monday = first - timedelta(days=first.weekday())
    markers = [w for w in words if w["text"].lower() == "кэ" and x(w) > cols[12]]
    for (top, bottom), numbers in groups.items():
        dates = set()
        for mark in markers:
            if not top < y(mark) < bottom:
                continue
            week = min(cols, key=lambda n: abs(cols[n] - x(mark)))
            if abs(cols[week] - x(mark)) > 3:
                continue
            day = day_number(lines, mark, top, bottom)
            if day is not None:
                dates.add(monday + timedelta(weeks=week - 1, days=day))
        winter = [d for d in dates if date(year, 12, 1) <= d <= date(year + 1, 3, 31)]
        summer = [d for d in dates if date(year + 1, 4, 1) <= d <= date(year + 1, 8, 31)]
        if len(winter) == 1:
            for number in numbers:
                yield number, winter[0], summer[0] if len(summer) == 1 else None


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("directory", type=Path)
    parser.add_argument("year", type=int)
    parser.add_argument("--output", type=Path, default=Path(__file__).resolve().parents[1]
                        / "app/src/main/assets/semester_dates.tsv")
    args = parser.parse_args()
    years = re.compile(rf"\b{args.year}\s*/\s*{args.year + 1}\b")
    results = defaultdict(lambda: (set(), set()))
    seen = set()
    for path in sorted(args.directory.glob("*.pdf")):
        digest = hashlib.sha256(path.read_bytes()).digest()
        if digest in seen:
            continue
        seen.add(digest)
        with pdfplumber.open(path) as pdf:
            if not pdf.pages or not years.search(pdf.pages[0].extract_text() or ""):
                continue
            for page in pdf.pages:
                for group, winter, summer in page_dates(page, args.year):
                    results[group][0].add(winter)
                    if summer:
                        results[group][1].add(summer)
    rows = ["# BelGU study calendars, https://dekanat.bsuedu.ru/blocks/bsu_nabor/nabor.php",
            "# academic year start / group / autumn end / spring end (yyyymmdd, 0 if unknown)"]
    for group, (winter, summer) in sorted(results.items()):
        if len(winter) != 1 or len(summer) > 1:
            print("Skipping conflicting dates for", group)
            continue
        second = next(iter(summer)).strftime("%Y%m%d") if summer else "0"
        rows.append(f"{args.year}\t{group}\t{next(iter(winter)):%Y%m%d}\t{second}")
    if len(rows) == 2:
        parser.error("No verified calendars found. Check the directory and academic year.")
    args.output.write_text("\n".join(rows) + "\n", encoding="utf-8")
    print(f"{len(rows) - 2} groups from {len(seen)} distinct files")


if __name__ == "__main__":
    main()
