"""Inlines icons and fonts from web/ into one page, so the app never loads anything from the network."""
import base64, os, re, sys, urllib.parse
html = open("web/index.html", encoding="utf-8").read()
names = sorted(set(re.findall(r"var\(--i-([\w-]+)\)", html)))
icon = lambda n: open(f"web/icons/{n}.svg", encoding="utf-8").read()
html = html.replace("/*ICONS*/", "".join(f'--i-{n}:url("data:image/svg+xml,{urllib.parse.quote(icon(n))}");' for n in names))
font = lambda m: "url(data:font/woff2;base64," + base64.b64encode(open("web/" + m[1], "rb").read()).decode() + ")"
html = re.sub(r"url\((fonts/\w+\.woff2)\)", font, html)
out = sys.argv[1]; os.makedirs(os.path.dirname(out), exist_ok=True)
open(out, "w", encoding="utf-8").write(html)
