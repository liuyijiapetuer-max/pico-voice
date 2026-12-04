#!/usr/bin/env python
# -*- coding: utf-8 -*-
"""verify_review_pdf.py — 交付前自检：页面尺寸 / 文字可提取 / 空页 / 目录链接 / 书签 / 每页留白"""
import json
import re
from pathlib import Path

from pypdf import PdfReader

BASE = Path(__file__).resolve().parent
PDF = BASE / "声之建筑-模拟器实测修改意见.pdf"
HTML_OUT = BASE / "声之建筑-模拟器实测修改意见.resolved.html"

A4_W, A4_H = 595.276, 841.89
TOL = 1.0

report = {"pdf": str(PDF)}
reader = PdfReader(str(PDF))
pages = reader.pages
report["pages"] = len(pages)

# 1. 页面尺寸
bad = []
for i, pg in enumerate(pages, 1):
    w, h = float(pg.mediabox.width), float(pg.mediabox.height)
    if abs(w - A4_W) > TOL or abs(h - A4_H) > TOL:
        bad.append({"page": i, "w": round(w, 2), "h": round(h, 2)})
report["page_size_bad"] = bad
report["page_size_ok"] = not bad
report["page_size_sample"] = {
    "w": round(float(pages[0].mediabox.width), 3),
    "h": round(float(pages[0].mediabox.height), 3),
}

# 2. 文字可提取 + 空页
texts = [(pg.extract_text() or "") for pg in pages]
report["extractable_chars_total"] = sum(len(t) for t in texts)
report["empty_pages"] = [i + 1 for i, t in enumerate(texts) if len(t.strip()) < 20]
report["pages_text_chars"] = [len(t.strip()) for t in texts]

# 3. 目录内部链接
idnum_to_page = {}
for idx, pg in enumerate(pages):
    ir = getattr(pg, "indirect_reference", None)
    if ir is not None:
        idnum_to_page[ir.idnum] = idx
named = {}
dests = reader.trailer["/Root"].get("/Dests")
if dests is not None:
    for name, val in dests.get_object().items():
        arr = val.get_object() if hasattr(val, "get_object") else val
        if isinstance(arr, list) and arr:
            first = arr[0]
            ir = getattr(first, "indirect_reference", None)
            nid = getattr(first, "idnum", None)
            key = ir.idnum if ir is not None else nid
            if key is not None and key in idnum_to_page:
                named[str(name)] = idnum_to_page[key] + 1
report["named_dests_total"] = len(named)

links = []
for i, pg in enumerate(pages, 1):
    for ann in (pg.get("/Annots") or []):
        ann = ann.get_object()
        if ann.get("/Subtype") != "/Link":
            continue
        d = ann.get("/Dest")
        if d is None:
            act = ann.get("/A")
            if act is not None:
                d = act.get_object().get("/D")
        if d is None:
            continue
        if isinstance(d, (str, bytes)):
            tgt = named.get(str(d))
        else:
            arr = d.get_object() if hasattr(d, "get_object") else d
            tgt = None
            if isinstance(arr, list) and arr:
                first = arr[0]
                ir = getattr(first, "indirect_reference", None)
                nid = getattr(first, "idnum", None)
                key = ir.idnum if ir is not None else nid
                if key is not None and key in idnum_to_page:
                    tgt = idnum_to_page[key] + 1
        if tgt:
            links.append({"page": i, "target_page": tgt})
report["internal_links_total"] = len(links)
report["internal_links_sample"] = links[:12]
report["outline_present"] = bool(reader.outline)
try:
    report["outline_top_count"] = len(reader.outline)
except Exception:
    report["outline_top_count"] = 0

# 4. 目录页码占位符是否已全部回填
if HTML_OUT.exists():
    html = HTML_OUT.read_text(encoding="utf-8")
    report["placeholders_left"] = len(re.findall(r"\{\{P:", html))
    rows = re.findall(r'<a class="toc-row[^"]*" href="#([^"]+)">', html)
    report["toc_rows"] = len(rows)
    miss = [r for r in rows if r not in named and ("/" + r) not in named]
    report["toc_anchors_without_dest"] = miss

# 5. 每页内容底部留白（按渲染 PNG 估算，缺 PNG 时跳过）
png_dir = BASE / "pages"
if png_dir.exists():
    from PIL import Image

    rows = []
    for f in sorted(png_dir.glob("p*.png")):
        im = Image.open(f).convert("L")
        w, h = im.size
        px = im.load()
        foot = int(h * 0.93)
        bottom = 0
        for y in range(foot - 1, 0, -1):
            row = [px[x, y] for x in range(0, w, 3)]
            if min(row) < 245:
                bottom = y
                break
        rows.append({"p": f.name, "blank_pct": round((foot - bottom) / foot * 100, 1)})
    report["page_fill"] = rows
    report["pages_over_33pct_blank"] = [r["p"] for r in rows if r["blank_pct"] > 33]

(BASE / "verify_report.json").write_text(
    json.dumps(report, ensure_ascii=False, indent=2), encoding="utf-8"
)

print("PAGES:", report["pages"])
print("PAGE_SIZE_OK:", report["page_size_ok"], report["page_size_sample"])
print("EXTRACT_CHARS:", report["extractable_chars_total"])
print("EMPTY_PAGES:", report["empty_pages"])
print("PAGES_TEXT_CHARS:", report["pages_text_chars"])
print("INTERNAL_LINKS:", report["internal_links_total"])
print("NAMED_DESTS:", report["named_dests_total"])
print("OUTLINE_PRESENT:", report["outline_present"], report["outline_top_count"])
print("PLACEHOLDERS_LEFT:", report.get("placeholders_left"))
print("TOC_ANCHORS_WITHOUT_DEST:", report.get("toc_anchors_without_dest"))
if "page_fill" in report:
    print("OVER_33_BLANK:", report["pages_over_33pct_blank"])
print("REPORT:", BASE / "verify_report.json")
