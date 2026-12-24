"""Checks jls.py itself: python3 -m unittest discover -s experiments/testing/jls"""

import subprocess
import sys
import tempfile
import unittest
from pathlib import Path

import jls

TOOL = str(Path(__file__).with_name("jls.py"))


def run(*arguments):
    return subprocess.run([sys.executable, TOOL, *arguments], capture_output=True, text=True)


class Sentences(unittest.TestCase):
    def test_brackets_and_abbreviations_do_not_split(self):
        self.assertEqual(jls.sentences("A type (e.g. int. Or long) is x, i.e. Object. It is y."),
                         ["A type (e.g. int. Or long) is x, i.e. Object.", "It is y."])

    def test_kinds(self):
        self.assertEqual(jls.kind("It is a compile-time error if x.", "norm-static", "8.1"), "error")
        self.assertEqual(jls.kind("m1 and m2 have the same name.", "norm-error", "8.4"), "error")
        self.assertEqual(jls.kind("V is assigned after e.", "norm-static", "16.1"), "must")
        self.assertEqual(jls.kind("Then an ArithmeticException is thrown.", "norm-dynamic", "15.17"), "throws")


class Table(unittest.TestCase):
    def test_cached_edition_and_indexes_agree(self):
        sections, rows, unanchored = jls.read(25)
        in_rows = sum(row[-1].count("compile-time error") for row in rows)
        self.assertEqual(in_rows, 516)
        self.assertEqual(unanchored["note", True], 78)
        self.assertEqual(set(row[1] for row in rows) - set(sections), set())
        result = run("check")
        self.assertEqual(result.returncode, 0, result.stdout + result.stderr)

    def test_anchor_names_and_section_headings_are_independent(self):
        rows = {row[0]: row[1] for row in jls.load()}
        self.assertEqual(rows["18.1.4-410-B"], "18.1.3")
        for number in range(310, 351, 10):
            self.assertEqual(rows[f"4.2.4-{number}"], "15.4")
        result = run("show", "4.2.4-310")
        self.assertEqual(result.returncode, 0, result.stderr)
        self.assertIn("jls-15.html#jls-4.2.4-310", result.stdout)

    def test_sentence_suffix_uses_the_paragraph_url(self):
        result = run("show", "15.17.2-210#3")
        self.assertEqual(result.returncode, 0, result.stderr)
        self.assertEqual(result.stdout.count("jls-15.html#jls-15.17.2-210"), 1)
        self.assertTrue(result.stdout.startswith("15.17.2-210#3 "))

    def test_report(self):
        with tempfile.TemporaryDirectory() as directory:
            test = Path(directory, "Divide.java")
            test.write_text("// jls: 15.17.2-210#3, 8.4.8.3-300-A\n// jls: 15.17.2-200#*\nclass Divide {}\n")
            good = run("report", directory, "--section", "15.17.2")
            self.assertEqual(good.returncode, 0, good.stderr)
            self.assertIn(" 4 ", good.stdout.splitlines()[-1])
            self.assertNotEqual(run("report", directory, "--complete").returncode, 0)
            self.assertNotEqual(run("report", directory, "--section", "18.1.4").returncode, 0)
            for bad, message in (("15.17.2-210", "3 sentences"), ("15.17.2-999", "no row"), ("15.17.2", "not a row name")):
                test.write_text(f"// jls: {bad}\n")
                result = run("report", directory)
                self.assertEqual(result.returncode, 1)
                self.assertIn(message, result.stderr)

    def test_waived(self):
        with tempfile.TemporaryDirectory() as directory:
            waived = Path(directory, "waived.tsv")
            waived.write_text("12.6\tno finalizers\n")
            tests = Path(directory, "tests")
            tests.mkdir()
            self.assertEqual(run("report", str(tests), "--waived", str(waived)).returncode, 0)
            waived.write_text("12.6\n")
            self.assertEqual(run("report", str(tests), "--waived", str(waived)).returncode, 1)


if __name__ == "__main__":
    unittest.main()
