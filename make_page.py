"""Inlines icons and fonts from web/ into one page, so the app never loads anything from the network."""
import base64, json, os, re, sys, urllib.parse
html = open("web/index.html", encoding="utf-8").read().replace("/*MATCH*/", open("web/match.js", encoding="utf-8").read())
names = sorted(set(re.findall(r"var\(--i-([\w-]+)\)", html)))
icon = lambda n: open(f"web/icons/{n}.svg", encoding="utf-8").read()
html = html.replace("/*ICONS*/", "".join(f'--i-{n}:url("data:image/svg+xml,{urllib.parse.quote(icon(n))}");' for n in names))
font = lambda m: "url(data:font/woff2;base64," + base64.b64encode(open("web/" + m[1], "rb").read()).decode() + ")"
html = re.sub(r"url\((fonts/\w+\.woff2)\)", font, html)
words = json.load(open("web/words.json", encoding="utf-8"))
missing = set(re.findall(r"\bt\('((?:[^'\\]|\\.)*)'", html)) - set(words)
assert not missing, f"add these to web/words.json: {missing}"
assert all(len(v) == 2 and all(v) for v in words.values()), "each entry needs English and Hindi"
assert all(re.findall(r"\{\d\}", k) == re.findall(r"\{\d\}", x) for k, v in words.items() for x in v), "placeholders differ"
html = html.replace("/*WORDS*/{}", json.dumps(words, ensure_ascii=False, separators=(",", ":")))
out = sys.argv[1]; os.makedirs(os.path.dirname(out), exist_ok=True)
open(out, "w", encoding="utf-8").write(html)
