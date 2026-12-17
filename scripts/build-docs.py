"""Assemble GitHub Pages from Dokka output and the canonical Markdown guides."""
from html import escape
from pathlib import Path
from shutil import copytree, rmtree

import re

import markdown

root = Path(__file__).resolve().parents[1]
site = root / "build/site"
api = root / "odin/build/dokka/html"
if not (api / "index.html").is_file() or not any(api.rglob("com.valhalla.superuser/-shell/index.html")):
    raise SystemExit("Missing API reference. Run ./gradlew :odin:dokkaGeneratePublicationHtml")
if site.exists():
    rmtree(site)
copytree(api, site / "api")
skill = root / ".agents/skills/odin"
pages = {"index": root / "docs/USAGE.md", "migration": root / "docs/MIGRATION.md",
         "skill": skill / "SKILL.md"}
pages.update({p.stem: p for p in (skill / "references").glob("*.md")})
for name, path in pages.items():
    source = path.read_text()
    if source.startswith("---\n"):
        source = source.split("\n---\n", 1)[1]
    for slug in pages:
        source = source.replace(f"(references/{slug}.md", f"({slug}.html")
    # Python Markdown collapses consecutive hyphens in heading IDs.
    source = re.sub(r"\(#[a-z0-9-]+\)", lambda m: m[0].replace("--", "-"), source)
    title = re.search(r"^# (.+)$", source, re.MULTILINE)
    label = title.group(1) if title else path.stem.replace("-", " ").title()
    label = label.removeprefix("Odin ")
    body = markdown.markdown(source, extensions=["fenced_code", "tables", "toc", "sane_lists"])
    (site / f"{name}.html").write_text(f"""<!doctype html>
<html lang="en"><meta charset="utf-8"><meta name="viewport" content="width=device-width, initial-scale=1">
<title>Odin · {escape(label)}</title>
<style>body{{font:17px/1.6 system-ui;max-width:54rem;margin:auto;padding:2rem;color:#17263a}}
nav{{display:flex;gap:1rem;flex-wrap:wrap;border-bottom:1px solid #ccd;padding-bottom:1rem}}
a{{color:#14589b}}pre,table{{overflow:auto;display:block}}pre{{background:#eef4fa;padding:1rem}}
td,th{{padding:.5rem;border-bottom:1px solid #ccd}}code{{overflow-wrap:anywhere}}</style>
<nav><a href="index.html">Odin usage</a><a href="api/index.html">API</a>
<a href="migration.html">Migration</a><a href="skill.html">Agent skill</a>
<a href="https://github.com/trinadhthatakula/Odin">GitHub</a></nav>
<p>Development documentation · Check your installed version before using new APIs.</p>
<main>{body}</main></html>""")
