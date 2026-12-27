"""Copies the measured HD list and the channel order from the phone's page, so both apps sort alike."""
import json, re, sys
page = open("web/index.html", encoding="utf-8").read()
ids = lambda pattern: re.search(pattern + r"'([\d,]+)'", page)[1].split(",")
json.dump({"top": ids(r"TOP="), "hd": ids(r"HD=new Set\(")}, open(sys.argv[1], "w"), separators=(",", ":"))
