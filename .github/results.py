#!/usr/bin/env python3
"""Shows each test in JUnit files as an annotation. Usage: results.py <directory>"""
import pathlib
import sys
import xml.etree.ElementTree as ET

for file in pathlib.Path(sys.argv[1]).rglob("*.xml"):
    for case in ET.parse(file).iter("testcase"):
        failure = case.find("failure")
        if failure is None:
            print(f"::notice::passed {case.get('name')}")
        else:
            print(f"::error::FAILED {case.get('name')}: {(failure.text or '').splitlines()[0]}")
