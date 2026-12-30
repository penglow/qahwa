#!/usr/bin/env python3
"""Table of the testable statements in the Java Language Specification, and which tests cover them.

This tool uses the specification's paragraph anchors, such as jls-8.4.8.3-300-A, as row names.
It splits paragraphs into sentences and stores only identifiers, classifications and hashes.
`show` prints the source link and sentence from the ignored local HTML cache.

    jls.py extract            write rows.tsv and sections.tsv from the specification
    jls.py check              compare the stored rows with the specification (after a new edition)
    jls.py counts             rows per chapter and kind
    jls.py show 8.4.8.3-300   print the sentences of a row, a paragraph or a section
    jls.py report DIR...      which rows the tests under DIR point at, and which are empty

Kinds: error (rejected at compile time), warning, throws (an exception at run time), must (another
requirement; all of 14.22, 16 and 18), run (other run-time behaviour), static (other compile-time
rules, many of them definitions) and text (introductions). The first match wins.

A test points at rows with a comment:   // jls: 8.4.8.3-300-A, 15.17.2-210#3
"""

import argparse
import hashlib
import os
import re
import sys
import urllib.request
from collections import Counter, defaultdict
from html.parser import HTMLParser
from pathlib import Path

HERE = Path(__file__).resolve().parent
ROOT = HERE.parents[2]
CHAPTERS = [3, 4, 5, 6, 7, 8, 9, 10, 11, 12, 13, 14, 15, 16, 18]
ANCHOR = re.compile(r"^jls-(\d+(?:\.\d+)*)(-.+)?$")

# The first match decides the kind of a sentence.
KINDS = [
    ("error", re.compile(r"compile-time error|\bsyntax error|\bis (?:not permitted|not allowed|illegal|ill-formed)\b", re.I)),
    ("warning", re.compile(r"\bwarning\b", re.I)),
    ("throws", re.compile(
        r"\b(?:is|are|be) thrown\b|\bthrows? an?\b|\w(?:Exception|Error)\b|completes? abruptly", re.I)),
    ("must", re.compile(
        r"\bmust\b|\bmay not\b|\bcannot\b|\bcan not\b|\bmay only\b|\brequired\b|\bnot permitted\b|\bnever\b|\bimpossible\b", re.I)),
]


class Reader(HTMLParser):
    """Collects section IDs and anchored paragraphs of one chapter."""

    def __init__(self):
        super().__init__(convert_charrefs=True)
        self.section = None
        self.sections = []
        self.paragraphs = []  # [anchor, section, class, text]
        self.in_title = False
        self.open = None  # paragraph being read
        self.unanchored = Counter()  # paragraphs without an anchor, by class

    def handle_starttag(self, tag, attributes):
        attributes = dict(attributes)
        css = attributes.get("class", "")
        if tag == "p":
            self.close()
            self.open = [None, css, ""]
        elif tag in ("h1", "h2", "h3", "h4", "h5", "h6") and css == "title":
            self.in_title = True
        elif tag == "a" and "name" in attributes:
            found = ANCHOR.match(attributes["name"])
            if found and found.group(2) is None and self.in_title:
                self.section = found.group(1)
                self.sections.append(self.section)
            elif found and found.group(2) is not None and self.open is not None and self.open[0] is None:
                self.open[0] = found.group(1) + found.group(2)
        elif tag == "br" and self.open is not None:
            self.open[2] += " "

    def handle_endtag(self, tag):
        if tag == "p":
            self.close()
        elif tag in ("h1", "h2", "h3", "h4", "h5", "h6"):
            self.in_title = False

    def handle_data(self, data):
        if self.open is not None:
            self.open[2] += data

    def close(self):
        if self.open is None:
            return
        anchor, css, text = self.open
        self.open = None
        text = squeeze(text)
        if not text:
            return
        if anchor is None:
            self.unanchored[(css, "compile-time error" in text)] += 1
        elif css != "note":
            self.paragraphs.append([anchor, self.section, css, text])


def squeeze(text):
    return re.sub(r"\s+", " ", text).strip()


def sentences(text):
    """Split at a full stop outside brackets that is followed by something that starts a sentence."""
    out, start, depth = [], 0, 0
    for i, c in enumerate(text):
        if c in "([{":
            depth += 1
        elif c in ")]}":
            depth = max(0, depth - 1)
        elif c in ".?!" and depth == 0:
            rest = text[i + 1:i + 3]
            before = text[max(0, i - 4):i + 1]
            if len(rest) == 2 and rest[0] == " " and (rest[1].isupper() or rest[1] in "\"'@(§") \
                    and not re.search(r"(?:e\.g|i\.e|etc|vs|\. \.|\.\.)\.$|\. \.$", before):
                out.append(text[start:i + 1].strip())
                start = i + 1
    rest = text[start:].strip()
    if rest:
        out.append(rest)
    return out


def kind(sentence, css, section):
    for name, pattern in KINDS:
        if pattern.search(sentence):
            return name
    # These are nothing but rules, written without "must" or "error". Oracle marks 14.22 as general text.
    if section == "14.22":
        return "must"
    static = "must" if re.match(r"(16|18)(\.|$)", section) else "static"
    if css in ("norm", "norm-norm", ""):
        return "text"
    return {"norm-error": "error", "norm-warning": "warning", "norm-dynamic": "run"}.get(css, static)


def digest(sentence):
    return hashlib.sha256(sentence.encode()).hexdigest()[:12]


def chapter_url(edition, chapter):
    return f"https://docs.oracle.com/javase/specs/jls/se{edition}/html/jls-{chapter}.html"


def fetch(edition, chapter):
    """The chapter's HTML, from the local copy if there is one."""
    directory = ROOT / ".tools" / f"jls{edition}"
    path = directory / f"jls-{chapter}.html"
    if not path.exists():
        directory.mkdir(parents=True, exist_ok=True)
        with urllib.request.urlopen(chapter_url(edition, chapter), timeout=60) as reply:
            body = reply.read()
        partial = path.with_suffix(f".{os.getpid()}.part")
        partial.write_bytes(body)
        partial.rename(path)
    return path.read_text(encoding="utf-8")


def read(edition):
    """All sections and rows. A row is (name, section, kind, class, hash, sentence)."""
    sections, rows, unanchored = [], [], Counter()
    for chapter in CHAPTERS:
        reader = Reader()
        reader.feed(fetch(edition, chapter))
        reader.close()
        unanchored.update(reader.unanchored)
        sections.extend(reader.sections)
        for anchor, section, css, text in reader.paragraphs:
            parts = sentences(text)
            for number, sentence in enumerate(parts, 1):
                name = anchor if len(parts) == 1 else f"{anchor}#{number}"
                rows.append((name, section, kind(sentence, css, section), css.replace("norm-", "") or "none",
                             digest(sentence), sentence))
    names = Counter(row[0] for row in rows)
    repeated = [name for name, count in names.items() if count > 1]
    if repeated:
        sys.exit(f"the same row name appears twice: {repeated[:5]}")
    return sections, rows, unanchored


def load():
    path = HERE / "rows.tsv"
    if not path.exists():
        sys.exit("rows.tsv is missing: run `jls.py extract`")
    lines = path.read_text(encoding="utf-8").splitlines()
    return [tuple(line.split("\t")) for line in lines[1:]]


def load_sections():
    lines = (HERE / "sections.tsv").read_text(encoding="utf-8").splitlines()
    return [tuple(line.split("\t")) for line in lines[1:]]


def section_counts(sections, rows):
    count = Counter(row[1] for row in rows)
    return [(section, str(count[section])) for section in sections]


def chapter_of(section):
    return int(section.split(".")[0])


def table(head, lines):
    widths = [max(len(str(line[i])) for line in [head] + lines) for i in range(len(head))]
    for line in [head] + lines:
        print("  ".join(str(cell).rjust(width) if i else str(cell).ljust(width)
                        for i, (cell, width) in enumerate(zip(line, widths))))


def extract(options):
    sections, rows, unanchored = read(options.edition)
    with open(HERE / "rows.tsv", "w", encoding="utf-8") as out:
        out.write("row\tsection\tkind\tclass\thash\n")
        for row in rows:
            out.write("\t".join(row[:-1]) + "\n")
    with open(HERE / "sections.tsv", "w", encoding="utf-8") as out:
        out.write("section\trows\n")
        for section, count in section_counts(sections, rows):
            out.write(f"{section}\t{count}\n")
    print(f"{len(rows)} rows from {len(set(row[0].split('#')[0] for row in rows))} "
          f"paragraphs in {len(sections)} sections")
    notes = sum(n for (css, error), n in unanchored.items() if error)
    print(f"skipped {sum(unanchored.values())} paragraphs without an anchor (notes and examples); "
          f"{notes} of them mention a compile-time error")


KIND_NAMES = ["error", "warning", "throws", "must", "run", "static", "text"]


def counts(options):
    rows = load()
    by = defaultdict(Counter)
    for row in rows:
        by[chapter_of(row[1])][row[2]] += 1
    lines = [[c] + [by[c][k] for k in KIND_NAMES] + [sum(by[c].values())] for c in CHAPTERS]
    lines.append(["all"] + [sum(by[c][k] for c in CHAPTERS) for k in KIND_NAMES] + [len(rows)])
    table(["chapter"] + KIND_NAMES + ["rows"], lines)


def check(options):
    """Compare the stored table with an edition. Exit 1 when a row changed, so that its tests are looked at again."""
    old = {row[0]: row for row in load()}
    sections, rows, _ = read(options.edition)
    new = {row[0]: row[:-1] for row in rows}
    gone = [name for name in old if name not in new]
    added = [name for name in new if name not in old]
    changed = [name for name in old if name in new and old[name] != new[name]]
    sections_changed = load_sections() != section_counts(sections, rows)
    same = len(old) - len(gone) - len(changed)
    print(f"{same} rows unchanged, {len(changed)} changed, {len(gone)} gone, {len(added)} new")
    if sections_changed:
        print("section table differs")
    if options.verbose:
        for title, names in (("changed", changed), ("gone", gone), ("new", added)):
            for name in names:
                print(f"{title}\t{name}")
    if gone or added or changed or sections_changed:
        sys.exit(1)


def show(options):
    _, rows, _ = read(options.edition)
    stored = {row[0]: row for row in load()}
    found = False
    for name, section, kind_, css, hash_, sentence in rows:
        wanted = options.name
        anchor = name.split("#")[0]
        if name == wanted or section == wanted or anchor == wanted:
            found = True
            stale = "" if stored.get(name) == (name, section, kind_, css, hash_) else "  (differs from rows.tsv)"
            print(f"{name}  [{kind_}, {css}]{stale}\n    {sentence}")
            print(f"    {chapter_url(options.edition, chapter_of(section))}#jls-{anchor}")
    if not found:
        sys.exit(f"no row named {options.name}")


REFERENCE = re.compile(r"\bjls:\s*([0-9].*?)\s*(?:\*/.*)?$")
NAME = re.compile(r"^\d+(?:\.\d+)*-[0-9A-Za-z]+(?:[-.][0-9A-Za-z]+)*(?:#(?:\d+|\*))?$")


def report(options):
    rows = load()
    if options.section and options.section not in dict(load_sections()):
        sys.exit(f"no such section: {options.section}")
    names = {row[0] for row in rows}
    groups = defaultdict(list)  # paragraph -> its sentences, when it has several
    for name in names:
        if "#" in name:
            groups[name.split("#")[0]].append(name)
    tests = defaultdict(set)
    problems = []
    for directory in options.directories:
        if not Path(directory).exists():
            sys.exit(f"no such directory: {directory}")
        for path in sorted(p for p in Path(directory).rglob("*") if p.is_file()):
            try:
                text = path.read_text(encoding="utf-8")
            except UnicodeDecodeError:
                continue
            for number, line in enumerate(text.splitlines(), 1):
                found = REFERENCE.search(line)
                if not found:
                    continue
                for name in re.split(r"[,\s]+", found.group(1).strip()):
                    if not name:
                        continue
                    where = f"{path}:{number}"
                    if name in names:
                        tests[name].add(str(path))
                    elif name.endswith("#*") and groups.get(name[:-2]):
                        for one in groups[name[:-2]]:
                            tests[one].add(str(path))
                    elif name in groups:
                        problems.append(f"{where}: {name} has {len(groups[name])} sentences: name one, or write {name}#*")
                    elif NAME.match(name):
                        problems.append(f"{where}: there is no row {name}")
                    else:
                        problems.append(f"{where}: {name} is not a row name")
    waived = {}
    for waivers in options.waived:
        for number, line in enumerate(Path(waivers).read_text(encoding="utf-8").splitlines(), 1):
            if not line.strip() or line.startswith("#"):
                continue
            name, _, reason = line.partition("\t")
            matching = [row[0] for row in rows if row[0] == name or row[1] == name or row[1].startswith(name + ".")]
            if not matching or not reason.strip():
                problems.append(f"{waivers}:{number}: needs a known row or section, a tab and a reason")
            for one in matching:
                waived[one] = reason.strip()
    for name in sorted(set(waived) & set(tests)):
        problems.append(f"{name} is waived but has a test")

    wanted = set(options.kinds.split(","))
    unknown = wanted - set(KIND_NAMES)
    if unknown:
        sys.exit(f"unknown kinds: {', '.join(sorted(unknown))}")
    rows = [row for row in rows if row[2] in wanted and (
        not options.section or row[1] == options.section or row[1].startswith(options.section + "."))]
    by = defaultdict(Counter)
    for row in rows:
        state = "tested" if row[0] in tests else "waived" if row[0] in waived else "empty"
        by[chapter_of(row[1])][state] += 1
        if state == "empty" and options.empty:
            print(f"{row[0]}\t{row[1]}\t{row[2]}")
    if not options.empty:
        lines = [[c, by[c]["tested"], by[c]["waived"], by[c]["empty"], sum(by[c].values())]
                 for c in CHAPTERS if by[c]]
        lines.append(["all"] + [sum(by[c][s] for c in CHAPTERS) for s in ("tested", "waived", "empty")] + [len(rows)])
        table(["chapter", "tested", "waived", "empty", "rows"], lines)
    for problem in problems:
        print(problem, file=sys.stderr)
    empty = sum(by[c]["empty"] for c in CHAPTERS)
    if problems or (options.complete and empty):
        sys.exit(1)


def main():
    parser = argparse.ArgumentParser(description=__doc__, formatter_class=argparse.RawDescriptionHelpFormatter)
    commands = parser.add_subparsers(dest="command", required=True)
    for name, action in (("extract", extract), ("check", check), ("counts", counts), ("show", show), ("report", report)):
        command = commands.add_parser(name)
        command.set_defaults(action=action)
        if name in ("extract", "check", "show"):
            command.add_argument("--edition", type=int, default=25)
        if name == "check":
            command.add_argument("--verbose", action="store_true", help="list the rows")
        if name == "show":
            command.add_argument("name")
        if name == "report":
            command.add_argument("directories", nargs="+")
            command.add_argument("--kinds", default="error,warning,throws,must,run", help="default leaves out `static` and `text`")
            command.add_argument("--section", help="only this section and those inside it")
            command.add_argument("--empty", action="store_true", help="list the empty rows instead of counting")
            command.add_argument("--waived", action="append", default=[], help="file of rows or sections that need no test: name, tab, reason")
            command.add_argument("--complete", action="store_true", help="fail when a row is empty")
    options = parser.parse_args()
    options.action(options)


if __name__ == "__main__":
    main()
