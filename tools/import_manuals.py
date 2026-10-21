#!/usr/bin/env python3
# -*- coding: utf-8 -*-
"""Build the official-manual index for Carchi from bama.ir.

The bama page lists owner manuals (PDF) for Iranian and imported cars. This
script:

1. parses that page into an index of every row + one preferred manual per
   brand/model pair (``data/manual-index.json``);
2. optionally downloads a selected PDF into ``data/.cache/manuals/``;
3. optionally validates and writes the curated service intervals that were
   read from those PDFs (``data/manual-extracts.json``).

The PDFs stay on bama's CDN. Only links and short factual intervals (km /
months + PDF page + a transcription) are stored. No page prose is copied into
the app.

Usage:
    # index only (no PDF download)
    python3 tools/import_manuals.py

    # use a saved copy of the page (useful offline / in CI)
    python3 tools/import_manuals.py --html /tmp/bama.html

    # write/validate the curated extracts using local PDFs
    python3 tools/import_manuals.py --html /tmp/bama.html --pdf-dir /tmp/manuals

    # download one or more manuals (politely, one at a time)
    python3 tools/import_manuals.py --download --only "ایران خودرو|تارا"
"""

from __future__ import annotations

import argparse
import hashlib
import html as html_mod
import json
import os
import re
import sys
import time
import urllib.error
import urllib.parse
import urllib.request
from datetime import datetime, timezone

SOURCE_URL = (
    "https://bama.ir/news/offer/"
    "دانلود-دفترچه-راهنمای-خودرو-داخلی-خودرو-وارداتی"
)
DEFAULT_HTML = "data/.cache/manuals/bama.html"
INDEX_PATH = "data/manual-index.json"
EXTRACTS_PATH = "data/manual-extracts.json"
CACHE_DIR = "data/.cache/manuals"
DEFAULT_UA = (
    "Mozilla/5.0 (Macintosh; Intel Mac OS X 10_15_7) "
    "AppleWebKit/537.36 (KHTML, like Gecko) Chrome/124.0 Safari/537.36"
)
MAX_PDF_BYTES = 80 * 1024 * 1024

PERSIAN_DIGITS = "۰۱۲۳۴۵۶۷۸۹"
ARABIC_DIGITS = "٠١٢٣٤٥٦٧٨٩"
DIGIT_MAP = str.maketrans(PERSIAN_DIGITS + ARABIC_DIGITS, "0123456789" * 2)
LETTER_MAP = str.maketrans({"ي": "ی", "ك": "ک", "ى": "ی", "ۀ": "ه"})
MONTHS = {
    "فروردین": 1,
    "اردیبهشت": 2,
    "خرداد": 3,
    "تیر": 4,
    "مرداد": 5,
    "شهریور": 6,
    "مهر": 7,
    "آبان": 8,
    "آذر": 9,
    "دی": 10,
    "بهمن": 11,
    "اسفند": 12,
}

# Rows that are not a car model.
NON_MODELS = {"همه محصولات", "گارانتی", "محصولات ماموت"}

# A few bama rows describe the same family; keep one entry with a clearer name.
MERGE_MODELS = {
    "ساندرو و استپ وی": "ساندرو و استپ وی",
    "کوارندو سایپا": "کوراندو سایپا",
    "سورن - سورن پلاس": "سورن پلاس",
}

MULTIMEDIA_WORDS = (
    "مالتی مدیا",
    "مالتی‌مدیا",
    "سیستم صوتی",
    "سیستم چندرسانه",
    "تهویه مطبوع",
    "کروز کنترل",
    "آپشن",
    "اپدیت",
    "لیست آپشن",
    "گارانتی",
    "سرویس و گارانتی",
)
MANUAL_WORDS = ("راهنما", "دفترچه", "سرویس")
PART_RE = re.compile(r"پارت\s*([0-9۰-۹]+)")
YEAR_RE = re.compile(r"(1[34][0-9]{2})")


def log(message: str) -> None:
    sys.stderr.write("[manuals] %s\n" % message)
    sys.stderr.flush()


def now_iso() -> str:
    return datetime.now(timezone.utc).replace(microsecond=0).isoformat().replace("+00:00", "Z")


def strip_tags(fragment: str) -> str:
    text = re.sub(r"<[^>]+>", " ", fragment or "")
    text = html_mod.unescape(text)
    return re.sub(r"\s+", " ", text.replace("\u200c", " ").replace("\xa0", " ")).strip()


def normalize_letters(text: str) -> str:
    return (text or "").translate(LETTER_MAP)


def normalize_key(text: str) -> str:
    """Loose key for duplicate detection (letters, ZWNJ and spacing)."""
    text = normalize_letters(text)
    text = text.replace("‌", " ").replace("\u200c", " ")
    text = text.translate(DIGIT_MAP).lower()
    text = re.sub(r"[^0-9a-zآ-ی]+", " ", text)
    return re.sub(r"\s+", " ", text).strip()


def model_key(brand: str, model: str) -> str:
    return "%s|%s" % (normalize_letters(brand).strip(), normalize_letters(model).strip())


def stable_id(brand: str, model: str) -> str:
    digest = hashlib.sha1(model_key(brand, model).encode("utf-8")).hexdigest()[:10]
    return "bama-%s" % digest


def parse_number(text: str):
    text = (text or "").translate(DIGIT_MAP)
    text = text.replace(",", "").replace("٬", "").replace(" ", "")
    return int(text) if re.fullmatch(r"\d+", text) else None


# --------------------------------------------------------------------------- #
# page parsing
# --------------------------------------------------------------------------- #
def parse_rows(page: str):
    """Return every PDF row in document order, with its section heading."""
    rows = []
    sections = re.split(r"<h2[^>]*>(.*?)</h2>", page, flags=re.S)
    for index in range(1, len(sections), 2):
        section = strip_tags(sections[index])
        body = sections[index + 1]
        for tr in re.findall(r"<tr[^>]*>(.*?)</tr>", body, flags=re.S):
            href = re.search(r'href="([^"]+\.pdf)"', tr, flags=re.I)
            if not href:
                continue
            cells = [
                strip_tags(cell)
                for cell in re.findall(r"<td[^>]*>(.*?)</td>", tr, flags=re.S)
            ]
            if len(cells) < 3:
                continue
            brand, model, description = cells[0], cells[1], cells[2]
            if not brand or not model:
                continue
            rows.append(
                {
                    "section": section,
                    "brand": normalize_letters(brand),
                    "model": normalize_letters(model),
                    "description": normalize_letters(description),
                    "url": html_mod.unescape(href.group(1).strip()),
                }
            )
    return rows


def description_rank(description: str) -> int:
    """Higher is a better owner manual; multimedia/warranty files lose."""
    text = normalize_key(description)
    score = 0
    if any(word in description for word in MANUAL_WORDS):
        score += 40
    if any(word in description for word in MULTIMEDIA_WORDS):
        score -= 120
    part = PART_RE.search(description)
    if part:
        number = parse_number(part.group(1)) or 1
        score += 8 if number == 1 else -min(number, 8)
    if "سری اول" in description:
        score += 1
    elif "سری دوم" in description:
        score += 2
    elif "سری سوم" in description:
        score += 3
    year = YEAR_RE.search(text)
    if year:
        score += int(year.group(1)) - 1300
    for month, number in MONTHS.items():
        if month in description:
            score += number / 100.0
            break
    return score


def select_manual(candidates):
    return max(candidates, key=lambda row: (description_rank(row["description"]), row["description"]))


def manual_title(brand: str, model: str, description: str) -> str:
    description = description.strip()
    if description and not YEAR_RE.search(description) and description not in ("راهنما", "سرویس"):
        suffix = description
    elif YEAR_RE.search(description):
        suffix = description
    else:
        suffix = description or "راهنما"
    return "دفترچه رسمی %s %s — %s" % (brand, model, suffix)


def build_index(rows):
    grouped = {}
    order = []
    for row in rows:
        if row["model"] in NON_MODELS:
            continue
        display_model = MERGE_MODELS.get(row["model"], row["model"])
        key = model_key(row["brand"], display_model)
        if key not in grouped:
            grouped[key] = {
                "key": key,
                "brand": row["brand"],
                "model": display_model,
                "rows": [],
            }
            order.append(key)
        grouped[key]["rows"].append(row)

    models = []
    for key in order:
        group = grouped[key]
        best = select_manual(group["rows"])
        models.append(
            {
                "key": key,
                "brand": group["brand"],
                "model": group["model"],
                "manual_url": best["url"],
                "manual_description": best["description"],
                "manual_title": manual_title(group["brand"], group["model"], best["description"]),
                "candidates": [
                    {
                        "description": row["description"],
                        "url": row["url"],
                        "score": round(description_rank(row["description"]), 2),
                    }
                    for row in sorted(
                        group["rows"],
                        key=lambda item: description_rank(item["description"]),
                        reverse=True,
                    )
                ],
            }
        )
    return models


# --------------------------------------------------------------------------- #
# curated, PDF-backed intervals
# --------------------------------------------------------------------------- #
def interval(km=None, months=None, page=None, anchor="", quote="", note=None):
    return {
        "km": km,
        "months": months,
        "page": page,
        "anchor": anchor,
        "quote": quote,
        "note": note,
    }


OIL_10K = dict(km=10000, months=12)
OIL_7K5 = dict(km=7500, months=6)

# Every entry was read from the linked PDF. `anchor` is a short verbatim
# fragment used to re-verify the page when --pdf-dir is supplied; `quote` is a
# readable transcription of the row (digits are re-ordered for RTL clarity).
CURATED_EXTRACTS = [
    {
        "bama_key": "ایران خودرو|تارا",
        "pdf": "ikco-tara-1400-10.pdf",
        "engine": "TU5P",
        "intervals": {
            "oil": interval(
                **OIL_10K,
                page=167,
                anchor="روغن موتور با فيلتر",
                quote="تعویض روغن موتور با فیلتر — هر ۱۰٬۰۰۰ کیلومتر یا ۱ سال (هر کدام زودتر)",
            ),
            "oilfilter": interval(
                **OIL_10K,
                page=167,
                anchor="روغن موتور با فيلتر",
                quote="تعویض روغن موتور با فیلتر — هر ۱۰٬۰۰۰ کیلومتر یا ۱ سال",
            ),
            "brakefluid": interval(
                km=40000,
                months=24,
                page=167,
                anchor="روغن ترمز",
                quote="تعویض روغن ترمز — هر ۴۰٬۰۰۰ کیلومتر یا ۲ سال",
            ),
            "timing": interval(
                km=80000,
                months=36,
                page=167,
                anchor="تسمه تایمينگ موتور و تسمه آلترناتور",
                quote="تعویض تسمه تایمینگ و تسمه آلترناتور — هر ۸۰٬۰۰۰ کیلومتر یا ۳ سال",
                note="موتور TU5P؛ تسمه تایم و تسمه آلترناتور",
            ),
            "coolant": interval(
                months=24,
                page=167,
                anchor="مایع سيستم خنک كننده",
                quote="تعویض مایع سیستم خنک‌کننده — هر دو سال یک‌بار",
                note="ضدیخ پایه آلی",
            ),
            "gearbox": interval(
                km=40000,
                months=60,
                page=167,
                anchor="روغن گيربكس اتوماتيك",
                quote="تعویض روغن گیربکس اتوماتیک ۶ سرعته DAE — هر ۴۰٬۰۰۰ کیلومتر یا ۵ سال",
                note="گیربکس اتوماتیک ۶ سرعته DAE",
            ),
        },
    },
    {
        "bama_key": "ایران خودرو|دنا - دنا پلاس",
        "pdf": "ikco-dena-all-1400-10.pdf",
        "engine": "EF7 / EF7-TC",
        "intervals": {
            "oil": interval(
                **OIL_10K,
                page=223,
                anchor="روغن موتور با فيلتر",
                quote="تعویض روغن موتور با فیلتر — هر ۱۰٬۰۰۰ کیلومتر یا ۱ سال",
            ),
            "oilfilter": interval(
                **OIL_10K,
                page=223,
                anchor="روغن موتور با فيلتر",
                quote="تعویض روغن موتور با فیلتر — هر ۱۰٬۰۰۰ کیلومتر یا ۱ سال",
            ),
            "brakefluid": interval(
                km=40000,
                months=24,
                page=223,
                anchor="روغن ترمز",
                quote="تعویض روغن ترمز (DOT4) — هر ۴۰٬۰۰۰ کیلومتر یا ۲ سال",
            ),
            "timing": interval(
                km=80000,
                months=36,
                page=223,
                anchor="تسمه تایم",
                quote="تعویض تسمه تایم و تسمه آلترناتور — هر ۸۰٬۰۰۰ کیلومتر یا ۳ سال",
                note="موتور EF7 / EF7-TC",
            ),
            "coolant": interval(
                months=24,
                page=223,
                anchor="خنک كننده",
                quote="تعویض مایع سیستم خنک‌کننده — هر ۲ سال یک‌بار",
                note="ضدیخ پایه آلی",
            ),
            "gearbox": interval(
                km=40000,
                months=60,
                page=223,
                anchor="روغن گيربكس اتوماتيك",
                quote="تعویض روغن گیربکس اتوماتیک — هر ۴۰٬۰۰۰ کیلومتر یا ۵ سال",
                note="گیربکس اتوماتیک EF7-TC",
            ),
        },
    },
    {
        "bama_key": "ایران خودرو|رانا پلاس",
        "pdf": "ikco-runna-plus-1400-11.pdf",
        "intervals": {
            "oil": interval(
                **OIL_10K,
                page=139,
                anchor="روغن موتور با فيلتر",
                quote="تعویض روغن موتور با فیلتر — هر ۱۰٬۰۰۰ کیلومتر یا ۱ سال",
            ),
            "oilfilter": interval(
                **OIL_10K,
                page=139,
                anchor="روغن موتور با فيلتر",
                quote="تعویض روغن موتور با فیلتر — هر ۱۰٬۰۰۰ کیلومتر یا ۱ سال",
            ),
            "brakefluid": interval(
                km=40000,
                months=24,
                page=139,
                anchor="روغن ترمز",
                quote="تعویض روغن ترمز — هر ۴۰٬۰۰۰ کیلومتر یا ۲ سال",
            ),
            "timing": interval(
                km=80000,
                months=36,
                page=139,
                anchor="تسمه تایم",
                quote="تعویض تسمه تایم و تسمه آلترناتور — هر ۸۰٬۰۰۰ کیلومتر یا ۳ سال",
            ),
            "coolant": interval(
                months=24,
                page=139,
                anchor="خنک كننده",
                quote="تعویض مایع سیستم خنک‌کننده — هر ۲ سال یک‌بار",
                note="ضدیخ پایه آلی",
            ),
        },
    },
    {
        "bama_key": "ایران خودرو|سورن پلاس",
        "pdf": "ikco-soren-1400-11.pdf",
        "intervals": {
            "oil": interval(
                **OIL_10K,
                page=205,
                anchor="روغن موتور با فيلتر",
                quote="تعویض روغن موتور با فیلتر — هر ۱۰٬۰۰۰ کیلومتر یا ۱ سال",
            ),
            "oilfilter": interval(
                **OIL_10K,
                page=205,
                anchor="روغن موتور با فيلتر",
                quote="تعویض روغن موتور با فیلتر — هر ۱۰٬۰۰۰ کیلومتر یا ۱ سال",
            ),
            "brakefluid": interval(
                km=40000,
                months=24,
                page=205,
                anchor="روغن ترمز",
                quote="تعویض روغن ترمز (DOT4) — هر ۴۰٬۰۰۰ کیلومتر یا ۲ سال",
            ),
            "timing": interval(
                km=80000,
                months=36,
                page=205,
                anchor="تسمه تا",
                quote="تعویض تسمه تایم و تسمه آلترناتور — هر ۸۰٬۰۰۰ کیلومتر یا ۳ سال",
                note="موتور EF7 / EF7-TC",
            ),
            "coolant": interval(
                months=24,
                page=205,
                anchor="خنک",
                quote="تعویض مایع سیستم خنک‌کننده — هر ۲ سال یک‌بار",
                note="ضدیخ پایه آلی",
            ),
        },
    },
    {
        "bama_key": "ایران خودرو|سمند LX",
        "pdf": "ikco-samand-lx-1400-6.pdf",
        "title": "دفترچه رسمی ایران خودرو سمند — شهریور ۱۴۰۰",
        "intervals": {
            "oil": interval(
                **OIL_10K,
                page=177,
                anchor="روغن موتور با فيلتر",
                quote="تعویض روغن موتور با فیلتر — هر ۱۰٬۰۰۰ کیلومتر یا ۱ سال",
            ),
            "oilfilter": interval(
                **OIL_10K,
                page=177,
                anchor="روغن موتور با فيلتر",
                quote="تعویض روغن موتور با فیلتر — هر ۱۰٬۰۰۰ کیلومتر یا ۱ سال",
            ),
            "brakefluid": interval(
                km=40000,
                months=24,
                page=177,
                anchor="روغن ترمز",
                quote="تعویض روغن ترمز — هر ۴۰٬۰۰۰ کیلومتر یا ۲ سال",
            ),
            "timing": interval(
                km=60000,
                months=36,
                page=177,
                anchor="تسمه تایمینگ موتور و تسمه آلترناتور",
                quote="تعویض تسمه تایمینگ و تسمه آلترناتور موتور XU7 — هر ۶۰٬۰۰۰ کیلومتر یا ۳ سال",
                note="موتور XU7؛ برای EF7 بازه ۸۰٬۰۰۰ کیلومتر است",
            ),
            "coolant": interval(
                months=24,
                page=177,
                anchor="مایع سیستم خنک کننده",
                quote="تعویض مایع سیستم خنک‌کننده — هر ۲ سال یک‌بار",
                note="ضدیخ پایه آلی",
            ),
        },
    },
    {
        "bama_key": "پژو|206",
        "pdf": "peugeot-206-1400-8.pdf",
        "intervals": {
            "oil": interval(
                **OIL_10K,
                page=151,
                anchor="روغن موتور با فيلتر",
                quote="تعویض روغن موتور با فیلتر — هر ۱۰٬۰۰۰ کیلومتر یا ۱ سال",
            ),
            "oilfilter": interval(
                **OIL_10K,
                page=151,
                anchor="روغن موتور با فيلتر",
                quote="تعویض روغن موتور با فیلتر — هر ۱۰٬۰۰۰ کیلومتر یا ۱ سال",
            ),
            "brakefluid": interval(
                km=40000,
                months=24,
                page=151,
                anchor="روغن ترمز",
                quote="تعویض روغن ترمز — هر ۴۰٬۰۰۰ کیلومتر یا ۲ سال",
            ),
            "timing": interval(
                km=80000,
                months=36,
                page=151,
                anchor="تسمه تایم",
                quote="تعویض تسمه تایم و تسمه آلترناتور — هر ۸۰٬۰۰۰ کیلومتر یا ۳ سال",
            ),
            "coolant": interval(
                months=24,
                page=151,
                anchor="مایع سيستم خنک كننده",
                quote="تعویض مایع سیستم خنک‌کننده — هر ۲ سال یک‌بار",
                note="ضدیخ پایه آلی",
            ),
        },
    },
    {
        "bama_key": "پژو|405",
        "pdf": "peugeot-405-1400-1.pdf",
        "intervals": {
            "oil": interval(
                **OIL_10K,
                page=139,
                anchor="روغن موتور با فيلتر",
                quote="تعویض روغن موتور با فیلتر — هر ۱۰٬۰۰۰ کیلومتر یا ۱ سال",
            ),
            "oilfilter": interval(
                **OIL_10K,
                page=139,
                anchor="روغن موتور با فيلتر",
                quote="تعویض روغن موتور با فیلتر — هر ۱۰٬۰۰۰ کیلومتر یا ۱ سال",
            ),
            "brakefluid": interval(
                km=40000,
                months=24,
                page=139,
                anchor="روغن ترمز",
                quote="تعویض روغن ترمز — هر ۴۰٬۰۰۰ کیلومتر یا ۲ سال",
            ),
            "timing": interval(
                km=60000,
                months=36,
                page=139,
                anchor="تسمه تایم",
                quote="تعویض تسمه تایم و تسمه آلترناتور — هر ۶۰٬۰۰۰ کیلومتر یا ۳ سال (موتور XU7)",
                note="موتور XU7؛ دفترچه برای موتور TU بازه ۸۰٬۰۰۰ کیلومتر می‌دهد",
            ),
            "coolant": interval(
                months=24,
                page=139,
                anchor="مایع سیستم خنک کننده",
                quote="تعویض مایع سیستم خنک‌کننده — هر ۲ سال یک‌بار",
                note="ضدیخ پایه آلی",
            ),
        },
    },
    {
        "bama_key": "پژو|پارس",
        "pdf": "peugeot-pars-1400-12.pdf",
        "intervals": {
            "oil": interval(
                **OIL_10K,
                page=197,
                anchor="روغن موتور با فيلتر",
                quote="تعویض روغن موتور با فیلتر — هر ۱۰٬۰۰۰ کیلومتر یا ۱ سال",
            ),
            "oilfilter": interval(
                **OIL_10K,
                page=197,
                anchor="روغن موتور با فيلتر",
                quote="تعویض روغن موتور با فیلتر — هر ۱۰٬۰۰۰ کیلومتر یا ۱ سال",
            ),
            "brakefluid": interval(
                km=40000,
                months=24,
                page=197,
                anchor="روغن ترمز",
                quote="تعویض روغن ترمز (DOT4) — هر ۴۰٬۰۰۰ کیلومتر یا ۲ سال",
            ),
            "timing": interval(
                km=60000,
                months=36,
                page=197,
                anchor="تسمه تایم",
                quote="تعویض تسمه تایم و تسمه آلترناتور — هر ۶۰٬۰۰۰ کیلومتر یا ۳ سال (XU7/XU7P)",
                note="موتور XU7/XU7P؛ برای TU5 بازه ۸۰٬۰۰۰ کیلومتر است",
            ),
            "coolant": interval(
                months=24,
                page=197,
                anchor="مایع سيستم خنک كننده",
                quote="تعویض مایع سیستم خنک‌کننده — هر ۲ سال یک‌بار",
                note="ضدیخ پایه آلی",
            ),
        },
    },
    {
        "bama_key": "سایپا|پراید X100",
        "pdf": "saipa-pride-X100-99-12-18.pdf",
        "intervals": {
            "oil": interval(
                **OIL_10K,
                page=122,
                anchor="روغن موتور",
                quote="تعویض روغن موتور — هر ۱۰٬۰۰۰ کیلومتر یا ۱۲ ماه (جدول شرایط عادی)",
                note="در شرایط سخت: هر ۵٬۰۰۰ کیلومتر یا ۶ ماه",
            ),
            "oilfilter": interval(
                **OIL_10K,
                page=122,
                anchor="فیلتر روغن",
                quote="تعویض فیلتر روغن — هر ۱۰٬۰۰۰ کیلومتر یا ۱۲ ماه",
                note="در شرایط سخت: هر ۵٬۰۰۰ کیلومتر یا ۶ ماه",
            ),
            "timing": interval(
                km=60000,
                page=122,
                anchor="تسمه تایمینگ",
                quote="تسمه تایمینگ در موتورهای Euro4 هر ۶۰ هزار کیلومتر تعویض شود",
                note="موتورهای Euro4؛ دفترچه سقف زمانی جدا ندارد",
            ),
            "coolant": interval(
                km=40000,
                months=24,
                page=122,
                anchor="مایع خنک کننده",
                quote="مایع خنک‌کننده — هر ۴۰٬۰۰۰ کیلومتر یا ۲۴ ماه",
            ),
            "plug": interval(
                km=40000,
                page=122,
                anchor="شمع",
                quote="شمع — در بازه پیمایش ۴۰٬۰۰۰ تا ۵۰٬۰۰۰ کیلومتر",
                note="دفترچه بازه ۴۰ تا ۵۰ هزار کیلومتر می‌دهد؛ ۴۰٬۰۰۰ محافظه‌کارانه است",
            ),
        },
    },
    {
        "bama_key": "سایپا|پراید 151",
        "pdf": "saipa-151-1401-01.pdf",
        "intervals": {
            "oil": interval(
                **OIL_10K,
                page=108,
                anchor="روغن موتور",
                quote="تعویض روغن موتور — هر ۱۰٬۰۰۰ کیلومتر یا ۱۲ ماه (جدول شرایط عادی)",
                note="در شرایط سخت: هر ۵٬۰۰۰ کیلومتر یا ۶ ماه",
            ),
            "oilfilter": interval(
                **OIL_10K,
                page=108,
                anchor="فیلتر روغن",
                quote="تعویض فیلتر روغن — هر ۱۰٬۰۰۰ کیلومتر یا ۱۲ ماه",
                note="در شرایط سخت: هر ۵٬۰۰۰ کیلومتر یا ۶ ماه",
            ),
            "timing": interval(
                km=60000,
                page=108,
                anchor="تسمه تایمینگ",
                quote="تسمه تایمینگ در موتورهای Euro5 هر ۶۰ هزار کیلومتر تعویض شود",
                note="موتور Euro5؛ دفترچه سقف زمانی جدا ندارد",
            ),
            "coolant": interval(
                km=60000,
                months=36,
                page=108,
                anchor="مایع خنک کننده",
                quote="مایع خنک‌کننده — هر ۶۰٬۰۰۰ کیلومتر یا ۳۶ ماه",
            ),
            "plug": interval(
                km=40000,
                page=108,
                anchor="شمع",
                quote="شمع — در بازه پیمایش ۴۰٬۰۰۰ تا ۵۰٬۰۰۰ کیلومتر",
                note="دفترچه بازه ۴۰ تا ۵۰ هزار کیلومتر می‌دهد؛ ۴۰٬۰۰۰ محافظه‌کارانه است",
            ),
        },
    },
    {
        "bama_key": "سایپا|ساینا",
        "pdf": "saipa-saina-S-G-CVT-CNG-1401-01.pdf",
        "intervals": {
            "oil": interval(
                **OIL_10K,
                page=226,
                anchor="روغن موتور",
                quote="تعویض روغن موتور — هر ۱۰٬۰۰۰ کیلومتر یا ۱۲ ماه (جدول شرایط عادی)",
                note="در شرایط سخت: هر ۵٬۰۰۰ کیلومتر یا ۶ ماه",
            ),
            "oilfilter": interval(
                **OIL_10K,
                page=226,
                anchor="فیلتر روغن",
                quote="تعویض فیلتر روغن — هر ۱۰٬۰۰۰ کیلومتر یا ۱۲ ماه",
                note="در شرایط سخت: هر ۵٬۰۰۰ کیلومتر یا ۶ ماه",
            ),
            "gearbox": interval(
                km=60000,
                months=24,
                page=226,
                anchor="روغن جعبه دنده اتوماتیک",
                quote="روغن جعبه دنده اتوماتیک (و فیلتر/واشر کارتل) — هر ۶۰٬۰۰۰ کیلومتر یا ۲۴ ماه",
                note="گیربکس اتوماتیک/CVT؛ فیلتر و واشر کارتل همراه روغن",
            ),
            "coolant": interval(
                km=60000,
                months=36,
                page=227,
                anchor="مایع خنک کننده موتور",
                quote="مایع خنک‌کننده موتور — هر ۶۰٬۰۰۰ کیلومتر یا ۳۶ ماه",
            ),
            "plug": interval(
                km=40000,
                page=226,
                anchor="شمع موتور",
                quote="شمع موتور — در بازه پیمایش ۴۰٬۰۰۰ تا ۵۰٬۰۰۰ کیلومتر",
                note="دفترچه بازه ۴۰ تا ۵۰ هزار کیلومتر می‌دهد؛ ۴۰٬۰۰۰ محافظه‌کارانه است",
            ),
        },
    },
    {
        "bama_key": "هایما|S5",
        "pdf": "haima-s5-1399-11.pdf",
        "intervals": {
            "oil": interval(
                **OIL_7K5,
                page=183,
                anchor="روغن موتور",
                quote="تعویض روغن موتور — هر ۷٬۵۰۰ کیلومتر یا ۶ ماه (پس از سرویس اولیه ۵٬۰۰۰ کیلومتری)",
                note="سرویس اولیه ۵٬۰۰۰ کیلومتر؛ سپس هر ۷٬۵۰۰ کیلومتر یا ۶ ماه",
            ),
            "oilfilter": interval(
                **OIL_7K5,
                page=183,
                anchor="فیلتر روغن",
                quote="تعویض فیلتر روغن — هر ۷٬۵۰۰ کیلومتر یا ۶ ماه",
                note="همراه روغن موتور",
            ),
            "brakefluid": interval(
                months=24,
                page=185,
                anchor="روغن ترمز",
                quote="تعویض روغن ترمز — هر ۲ سال؛ در شرایط سخت سالانه",
                note="در شرایط سخت (ترمز مکرر/رطوبت) سالانه",
            ),
        },
    },
]


def load_pdf_pages(path):
    from pypdf import PdfReader  # optional dependency, only for --pdf-dir

    reader = PdfReader(path)
    pages = []
    for page in reader.pages:
        try:
            pages.append(page.extract_text() or "")
        except Exception:  # noqa: BLE001 - malformed PDF page
            pages.append("")
    return pages


def normalize_for_match(text: str) -> str:
    text = normalize_letters(text).replace("\u200c", " ")
    text = text.translate(DIGIT_MAP)
    text = re.sub(r"\s+", " ", text)
    return text.strip()


def validate_extracts(extracts, index_models, pdf_dir):
    by_key = {model["key"]: model for model in index_models}
    problems = []
    checked = 0
    for entry in extracts:
        keys = [entry["bama_key"]] + entry.get("aliases", [])
        for key in keys:
            if key not in by_key:
                problems.append("unknown bama key: %s" % key)
        pdf_path = os.path.join(pdf_dir, entry["pdf"])
        if not os.path.exists(pdf_path):
            problems.append("missing PDF: %s" % entry["pdf"])
            continue
        pages = load_pdf_pages(pdf_path)
        for part_id, value in entry["intervals"].items():
            page = value.get("page")
            anchor = value.get("anchor") or ""
            if not page or page < 1 or page > len(pages):
                problems.append("%s/%s: page %s out of range" % (entry["pdf"], part_id, page))
                continue
            if anchor and normalize_for_match(anchor) not in normalize_for_match(pages[page - 1]):
                problems.append(
                    "%s/%s: anchor not found on page %s (%r)"
                    % (entry["pdf"], part_id, page, anchor)
                )
            checked += 1
    return checked, problems


def build_extracts(extracts, index_models):
    by_key = {model["key"]: model for model in index_models}
    output = {}
    for entry in extracts:
        target = by_key.get(entry["bama_key"])
        if target is None:
            raise SystemExit("unknown bama key in curated extracts: %s" % entry["bama_key"])
        keys = [entry["bama_key"]] + entry.get("aliases", [])
        for key in keys:
            model = by_key.get(key)
            if model is None:
                continue
            output[key] = {
                "title": entry.get("title") or model["manual_title"],
                "url": model["manual_url"],
                "pdf": entry["pdf"],
                "engine": entry.get("engine"),
                "intervals": {
                    part_id: {
                        "km": value.get("km"),
                        "months": value.get("months"),
                        "page": value.get("page"),
                        "quote": value.get("quote"),
                        "note": value.get("note"),
                    }
                    for part_id, value in entry["intervals"].items()
                },
            }
    return output


# --------------------------------------------------------------------------- #
# networking
# --------------------------------------------------------------------------- #
def iri_to_uri(url: str) -> str:
    parts = urllib.parse.urlsplit(url)
    path = urllib.parse.quote(parts.path, safe="/%:@!$&'()*+,;=~-._")
    query = urllib.parse.quote(parts.query, safe="=&%+,;:@/?-._~")
    return urllib.parse.urlunsplit((parts.scheme, parts.netloc, path, query, parts.fragment))


def fetch(url: str, timeout: float = 45, limit: int = MAX_PDF_BYTES):
    request = urllib.request.Request(
        iri_to_uri(url),
        headers={
            "User-Agent": DEFAULT_UA,
            "Accept": "text/html,application/pdf,*/*;q=0.8",
            "Accept-Language": "fa-IR,fa;q=0.9,en;q=0.6",
            "Connection": "close",
        },
    )
    with urllib.request.urlopen(request, timeout=timeout) as response:
        data = response.read(limit + 1)
    if len(data) > limit:
        raise RuntimeError("response larger than %d bytes" % limit)
    return data


def download_manual(url: str, destination: str):
    os.makedirs(os.path.dirname(os.path.abspath(destination)), exist_ok=True)
    tmp = destination + ".tmp"
    data = fetch(url)
    with open(tmp, "wb") as handle:
        handle.write(data)
    os.replace(tmp, destination)
    return len(data)


def write_json(path: str, payload):
    os.makedirs(os.path.dirname(os.path.abspath(path)), exist_ok=True)
    tmp = path + ".tmp"
    with open(tmp, "w", encoding="utf-8") as handle:
        json.dump(payload, handle, ensure_ascii=False, indent=1)
        handle.write("\n")
    os.replace(tmp, path)


def load_page(args):
    if args.html:
        with open(args.html, encoding="utf-8") as handle:
            return handle.read()
    if os.path.exists(DEFAULT_HTML) and not args.refresh:
        log("using cached page %s (pass --refresh to fetch)" % DEFAULT_HTML)
        with open(DEFAULT_HTML, encoding="utf-8") as handle:
            return handle.read()
    log("fetching %s" % SOURCE_URL)
    page = fetch(SOURCE_URL, timeout=args.timeout, limit=8 * 1024 * 1024).decode("utf-8", "replace")
    os.makedirs(os.path.dirname(DEFAULT_HTML), exist_ok=True)
    with open(DEFAULT_HTML, "w", encoding="utf-8") as handle:
        handle.write(page)
    return page


def parse_args(argv=None):
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--html", help="read the bama page from this local file")
    parser.add_argument("--refresh", action="store_true", help="ignore the cached page and fetch again")
    parser.add_argument("--out", default=INDEX_PATH, help="manual index output")
    parser.add_argument("--extracts", default=EXTRACTS_PATH, help="curated extracts output")
    parser.add_argument("--pdf-dir", help="folder with PDFs used to validate extracts")
    parser.add_argument("--skip-extracts", action="store_true", help="do not write manual-extracts.json")
    parser.add_argument("--download", action="store_true", help="download selected manuals into the cache")
    parser.add_argument(
        "--only",
        action="append",
        default=[],
        help="bama key to download, e.g. \"ایران خودرو|تارا\" (repeatable)",
    )
    parser.add_argument("--timeout", type=float, default=45.0, help="network timeout, seconds")
    parser.add_argument("--quiet", action="store_true")
    return parser.parse_args(argv)


def main(argv=None):
    args = parse_args(argv)
    page = load_page(args)
    rows = parse_rows(page)
    if not rows:
        log("FATAL: no PDF rows found; the page template may have changed")
        return 2
    models = build_index(rows)
    log(
        "parsed %d rows, %d unique models, %d with a manual"
        % (len(rows), len(models), sum(1 for model in models if model["manual_url"]))
    )

    payload = {
        "generated_at": now_iso(),
        "source": SOURCE_URL,
        "license_note": "links only; PDFs remain on bama.ir CDN",
        "rows": rows,
        "models": models,
    }
    write_json(args.out, payload)
    log("wrote %s" % args.out)

    if args.download:
        wanted = set(args.only)
        if not wanted:
            log("--download needs at least one --only key; nothing downloaded")
        for model in models:
            if model["key"] not in wanted:
                continue
            filename = urllib.parse.unquote(model["manual_url"].split("/")[-1])
            destination = os.path.join(CACHE_DIR, filename)
            log("downloading %s" % filename)
            try:
                size = download_manual(model["manual_url"], destination)
                log("  %.1f MB -> %s" % (size / (1024 * 1024), destination))
            except (urllib.error.URLError, RuntimeError, OSError) as exc:
                log("  FAILED: %s" % exc)
            time.sleep(0.6)

    if not args.skip_extracts:
        checked, problems = 0, []
        if args.pdf_dir:
            checked, problems = validate_extracts(CURATED_EXTRACTS, models, args.pdf_dir)
        if problems:
            log("VALIDATION PROBLEMS (%d):" % len(problems))
            for problem in problems:
                log("  - %s" % problem)
            return 1
        extracts = build_extracts(CURATED_EXTRACTS, models)
        write_json(
            args.extracts,
            {
                "generated_at": now_iso(),
                "source": SOURCE_URL,
                "note": "Intervals transcribed from the linked PDFs; page = 1-based PDF page.",
                "manuals": extracts,
            },
        )
        log(
            "wrote %s (%d models, %d intervals validated)"
            % (args.extracts, len(extracts), checked)
        )
    return 0


if __name__ == "__main__":
    sys.exit(main())
