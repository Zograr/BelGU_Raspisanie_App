#!/usr/bin/env python3
"""Regenerate the offline teacher catalog from the public schedule selector."""
import argparse
from concurrent.futures import ThreadPoolExecutor
from datetime import datetime, timedelta, timezone
from html.parser import HTMLParser
import json
from pathlib import Path
import threading
import time
from urllib.parse import urlencode
from urllib.request import Request, urlopen

BASE = "https://bsuedu.ru/bsu/education/schedule/teachers/"
INTERVAL_SECONDS = 0.24
request_lock = threading.Lock()
next_request = 0.0


class FacultyParser(HTMLParser):
    def __init__(self):
        super().__init__()
        self.faculties = {}
        self.in_select = False
        self.current_id = None
        self.parts = []

    def handle_starttag(self, tag, attributes):
        attributes = dict(attributes)
        if tag == "select" and attributes.get("id") == "faculty":
            self.in_select = True
        elif self.in_select and tag == "option":
            self.current_id = attributes.get("id", "")
            self.parts = []

    def handle_data(self, data):
        if self.current_id is not None:
            self.parts.append(data)

    def handle_endtag(self, tag):
        if tag == "option" and self.current_id is not None:
            if self.current_id.isdecimal():
                self.faculties[self.current_id] = clean("".join(self.parts))
            self.current_id = None
        elif tag == "select":
            self.in_select = False


def clean(text):
    return " ".join(text.split())


def download(relative=""):
    global next_request
    for attempt in range(3):
        try:
            with request_lock:
                now = time.monotonic()
                wait = max(0, next_request - now)
                next_request = max(now, next_request) + INTERVAL_SECONDS
            time.sleep(wait)
            request = Request(BASE + relative, headers={"User-Agent": "BelGUScheduleCatalog/1.21"})
            with urlopen(request, timeout=15) as response:
                return response.read().decode("utf-8-sig")
        except Exception:
            if attempt == 2:
                raise
            time.sleep(attempt + 1)


def options(endpoint, parameter, identifier):
    values = json.loads(download(endpoint + "?" + urlencode({parameter: identifier})))
    if not isinstance(values, list):
        raise ValueError(f"Unexpected options response for {parameter}={identifier}")
    entries = {}
    for row in values:
        if not isinstance(row, list) or len(row) < 2 or not str(row[0]).isdecimal():
            raise ValueError(f"Unexpected entry for {parameter}={identifier}")
        name = clean(row[1])
        if not name:
            raise ValueError(f"Empty label for {parameter}={identifier}")
        entries[str(row[0])] = name
    return entries


def build_catalog(as_of):
    parser = FacultyParser()
    parser.feed(download())
    if not parser.faculties:
        raise ValueError("No faculties found on the official schedule page")
    with ThreadPoolExecutor(max_workers=3) as pool:
        faculty_ids = list(parser.faculties)
        departments_by_faculty = list(pool.map(
            lambda identifier: options("cath_json.php", "fac", identifier), faculty_ids
        ))
        departments = {}
        for faculty, values in zip(faculty_ids, departments_by_faculty):
            for identifier, name in values.items():
                if identifier not in departments:
                    departments[identifier] = {"name": name, "faculties": []}
                departments[identifier]["faculties"].append(faculty)
        if not departments:
            raise ValueError("No departments found in the official schedule")
        choices = list(pool.map(
            lambda identifier: options("teach_json.php", "cath", identifier), departments
        ))
    teachers = {}
    for identifier, entries in zip(departments, choices):
        departments[identifier]["teachers"] = list(entries)
        for teacher, name in entries.items():
            existing = teachers.get(teacher)
            if existing is not None and existing != name:
                raise ValueError(f"Different names for the same official teacher ID {teacher}")
            teachers[teacher] = name
    if not teachers:
        raise ValueError("The official schedule returned no teachers")
    return {
        "source": BASE,
        "asOf": as_of,
        "faculties": parser.faculties,
        "departments": departments,
        "teachers": teachers,
    }


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--output", type=Path, default=Path("app/src/main/assets/teacher_catalog.json"))
    parser.add_argument("--as-of", default=datetime.now(timezone(timedelta(hours=3))).date().isoformat())
    args = parser.parse_args()
    catalog = build_catalog(args.as_of)
    args.output.parent.mkdir(parents=True, exist_ok=True)
    args.output.write_text(json.dumps(catalog, ensure_ascii=False, separators=(",", ":")) + "\n", encoding="utf-8", newline="\n")
    print(f"{len(catalog['faculties'])} faculties, {len(catalog['departments'])} departments, "
          f"{len(catalog['teachers'])} teacher IDs")


if __name__ == "__main__":
    main()
