#!/usr/bin/env python3
"""run: python tools/compat/test_soft_links.py"""
import pathlib
import sys
import unittest

sys.path.insert(0, str(pathlib.Path(__file__).resolve().parent))
import soft_links  # noqa: E402


def cls(*refs):
    return {"refs": set(refs), "sup": None, "ifs": []}


class Guard(unittest.TestCase):
    def test_behind_an_integration_class(self):
        cl = {"a/Main": cls("a/compat/LibCompat", "a/Used"), "a/compat/LibCompat": cls("a/model/LibTransformer"),
              "a/model/LibTransformer": cls(), "a/Used": cls()}
        self.assertEqual({"a/Main", "a/compat/LibCompat", "a/Used"}, soft_links.reached_directly(cl, ["a/Main"]))

    def test_also_reached_without_it(self):
        cl = {"a/Main": cls("a/LibCompat", "a/Screen"), "a/LibCompat": cls("a/Adapter"), "a/Screen": cls("a/Adapter"), "a/Adapter": cls()}
        self.assertIn("a/Adapter", soft_links.reached_directly(cl, ["a/Main"]))

    def test_root_and_lookalike_names(self):
        cl = {"a/compat/Mixin": cls("a/Behind"), "a/Behind": cls(), "a/Compatible": cls("a/Deeper"), "a/Deeper": cls()}
        self.assertEqual(set(cl), soft_links.reached_directly(cl, ["a/compat/Mixin", "a/Compatible"]))


if __name__ == "__main__":
    unittest.main()
