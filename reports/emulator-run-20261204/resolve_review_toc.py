#!/usr/bin/env python
# -*- coding: utf-8 -*-
"""resolve_review_toc.py — 解析 PDF 命名目的地，回填目录页码，并注入 PDF 书签

用法:
  python resolve_review_toc.py resolve   # 读 PDF 命名目的地 -> 把 {{P:id}} 换成页码 -> 写 resolved HTML
  python resolve_review_toc.py outline   # 读 resolved HTML 的目录行 -> 给最终 PDF 加书签
"""
import json
import re
import shutil
import sys
from pathlib import Path

from pypdf import PdfReader, PdfWriter

BASE = Path(__file__).resolve().parent
HTML_SRC = BASE / "声之建筑-模拟器实测修改意见.html"
HTML_OUT = BASE / "声之建筑-模拟器实测修改意见.resolved.html"
PDF = BASE / "声之建筑-模拟器实测修改意见.pdf"
MAP = BASE / "toc_map.json"

MODE = sys.argv[1] if len(sys.argv) > 1 else "resolve"


def dest_map(pdf_path):
    """命名目的地 -> 目标页码(1 起)"""
    reader = PdfReader(str(pdf_path))
    idnum_to_page = {}
    for idx, pg in enumerate(reader.pages):
        ir = getattr(pg, "indirect_reference", None)
        if ir is not None:
            idnum_to_page[ir.idnum] = idx

    out = {}
    dests = reader.trailer["/Root"].get("/Dests")
    if dests is None:
        return out
    for name, val in dests.get_object().items():
        arr = val.get_object() if hasattr(val, "get_object") else val
        if not isinstance(arr, list) or not arr:
            continue
        first = arr[0]
        ir = getattr(first, "indirect_reference", None)
        nid = getattr(first, "idnum", None)
        key = ir.idnum if ir is not None else nid
        if key is not None and key in idnum_to_page:
            out[str(name)] = idnum_to_page[key] + 1
    return out


def toc_rows(html):
    """从目录区解析 (标题, 锚点) 顺序表"""
    rows = []
    for m in re.finditer(
        r'<a class="toc-row([^"]*)" href="#([^"]+)">(.*?)</a>', html, re.S
    ):
        cls, anchor, inner = m.group(1), m.group(2), m.group(3)
        tm = re.search(r'<span class="t">(.*?)</span>', inner, re.S)
        title = re.sub(r"<[^>]+>", "", tm.group(1)).strip() if tm else anchor
        level = 2 if "sub" in cls else 1
        rows.append((title, anchor, level))
    return rows


if MODE == "resolve":
    dests = dest_map(PDF)
    html = HTML_SRC.read_text(encoding="utf-8")
    ids = re.findall(r"\{\{P:([a-zA-Z0-9\-_]+)\}\}", html)
    mapping = {}
    for i in ids:
        key = "/" + i
        if key in dests:
            mapping[i] = dests[key]
        elif i in dests:
            mapping[i] = dests[i]
    missing = [i for i in ids if i not in mapping]
    left = html
    for i, pg in mapping.items():
        left = left.replace("{{P:%s}}" % i, str(pg))
    HTML_OUT.write_text(left, encoding="utf-8")
    MAP.write_text(json.dumps(mapping, ensure_ascii=False, indent=2), encoding="utf-8")
    print("IDS:", len(ids), "RESOLVED:", len(mapping), "MISSING:", missing)
    print("PLACEHOLDERS_LEFT:", len(re.findall(r"\{\{P:", left)))
    print("WROTE:", HTML_OUT)
elif MODE == "outline":
    html = HTML_OUT.read_text(encoding="utf-8")
    mapping = json.loads(MAP.read_text(encoding="utf-8"))
    rows = toc_rows(html)
    tmp = BASE / "_outlined.pdf"
    writer = PdfWriter(clone_from=str(PDF))
    parent = writer.add_outline_item("目录", 0)
    for title, anchor, level in rows:
        pg = mapping.get(anchor)
        if not pg:
            continue
        if level == 1:
            writer.add_outline_item(title, pg - 1, parent=parent)
        else:
            writer.add_outline_item(title, pg - 1)
    with open(tmp, "wb") as fh:
        writer.write(fh)
    shutil.move(str(tmp), str(PDF))
    print("OUTLINE_ADDED items=%d -> %s" % (len(rows), PDF))
else:
    print("unknown mode:", MODE)
    sys.exit(1)
