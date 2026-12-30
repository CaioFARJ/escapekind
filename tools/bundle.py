"""Build a deterministic, offline single-file edition of the English demo."""

import base64
import json
import re
import zipfile
from pathlib import Path

ROOT = Path(__file__).resolve().parents[1]
ASSETS = ROOT / "src/main/resources/static"


def build():
    html = (ASSETS / "demo.html").read_text(encoding="utf-8")
    css = (ASSETS / "css/demo.css").read_text(encoding="utf-8")
    html = html.replace(
        '<link rel="stylesheet" href="css/demo.css">', f"<style>{css}</style>"
    )
    html = html.replace('href="demo.html"', 'href="EscapeKind.html"')
    html = html.replace(
        '<meta charset="utf-8">',
        """<meta charset="utf-8">
  <meta http-equiv="Content-Security-Policy" content="default-src 'none'; img-src data:; style-src 'unsafe-inline'; script-src 'unsafe-inline'">""",
    )
    scripts = re.findall(r'<script defer src="([^"]+)"></script>', html)
    if scripts != ["js/english.js", "js/engine.js", "js/demo.js"]:
        raise ValueError("Check the demo entry points before bundling")
    html = re.sub(r'  <script defer src="[^"]+"></script>\n', "", html)
    images = {
        f"img/{file.name}": "data:image/svg+xml;base64,"
        + base64.b64encode(file.read_bytes()).decode()
        for file in sorted((ASSETS / "img").glob("*.svg"))
    }
    story = json.loads((ASSETS / "narrative.json").read_text(encoding="utf-8"))
    # Only data loading changes. Keep the engine, scoring and controls identical.
    data = json.dumps(story, ensure_ascii=False, separators=(",", ":")).replace(
        "<", r"\u003c"
    )
    bootstrap = f"""
    const bundledImages = {json.dumps(images)};
    const fetch = async url => {{
      if (url !== '/narrative.json') throw Error('Offline demo');
      return {{ ok: true, json: async () => ({data}) }};
    }};
    """
    parts = [bootstrap]
    for name in scripts:
        code = (ASSETS / name).read_text(encoding="utf-8")
        if name == "js/demo.js":
            if code.count(".src = picture +") != 1:
                raise ValueError("Check image rendering before bundling")
            code = code.replace(".src = picture +", ".src = bundledImages[picture] +")
        if "</script" in code.lower():
            raise ValueError(f"Unsafe inline script in {name}")
        parts.append(code)
    script = "\n".join(f"<script>{part}</script>" for part in parts)
    return html.replace("</body>", script + "\n</body>")


if __name__ == "__main__":
    entry = zipfile.ZipInfo("EscapeKind.html", date_time=(1980, 1, 1, 0, 0, 0))
    entry.create_system = 3
    entry.external_attr = 0o100644 << 16
    with zipfile.ZipFile(ROOT / "docs/EscapeKind.zip", "w") as bundle:
        bundle.writestr(entry, build().encode("utf-8"))
