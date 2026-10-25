#!/usr/bin/env python3
"""ساخت فهرست مدل‌های خودرو از قیمت‌های روز khodro45.

خروجی این اسکریپت `data/khodro45-models.json` است و در زمان اجرای اپ
استفاده نمی‌شود؛ `tools/build_catalog.py` آن را با بقیه منابع ادغام می‌کند.

منبع: https://khodro45.com/pricing/
API عمومی صفحه: /api/v1/pricing/dailycars/
"""

from __future__ import annotations

import argparse
import json
import re
import sys
import unicodedata
import urllib.request
from datetime import date
from pathlib import Path

ROOT = Path(__file__).resolve().parent.parent
OUT = ROOT / "data" / "khodro45-models.json"
CATALOG = ROOT / "android" / "app" / "src" / "main" / "assets" / "catalog.json"
API = "https://khodro45.com/api/v1/pricing/dailycars/?limit=500&offset=0"
SOURCE = "https://khodro45.com/pricing/"
UA = "Mozilla/5.0 (Macintosh; Intel Mac OS X 10_15_7) AppleWebKit/537.36 Chrome/124.0 Safari/537.36"

# برندهای زیرمجموعه در khodro45 به سازنده اصلی نرمال می‌شوند تا با
# مدل‌های فعلی اپ (که برند سازنده را نگه می‌دارند) یکی شوند.
BRAND_DISPLAY = {
    "فولکس": "فولکس واگن",
    "اُپل": "اوپل",
    "آرتابان (ای ام جی)": "آرتابان",
    "بک (بی ای سی)": "بک",
    "گک (جی ای سی)": "جی ای سی",
    "سانگ یانگ (کی جی ام)": "سانگ یانگ",
    "آی ام موتورز": "آی ام",
    "زد اکس اتو": "زد اکس",
    "مکث موتور": "مکث",
}

# برندهای ایرانی که در khodro45 به‌صورت خانواده محصول آمده‌اند.
IRANIAN_SUB_BRANDS = {
    "پراید": "سایپا",
    "ساینا": "سایپا",
    "کوییک": "سایپا",
    "شاهین": "سایپا",
    "سهند": "سایپا",
    "اطلس": "سایپا",
    "تارا": "ایران خودرو",
    "دنا": "ایران خودرو",
    "رانا": "ایران خودرو",
    "سمند": "ایران خودرو",
    "آریسان": "ایران خودرو",
    "ری را": "ایران خودرو",
}

# مدل‌هایی که تیپ/نسلِ مدل موجود در کاتالوگ‌اند و افزودنشان لیست را
# تکراری می‌کند. کلید = «برند خام|مدل خام».
SKIP = {
    "تارا|V1",
    "تارا|V1 پلاس",
    "تارا|V2",
    "تارا|V4 اتوماتیک",
    "دنا|پلاس",
    "دنا|پلاس EF7P",
    "رانا|پلاس",
    "ساینا|GX",
    "ساینا|S",
    "شاهین|G",
    "شاهین|GL",
    "شاهین|پلاس اتوماتیک",
    "کوییک|GX",
    "کوییک|GXR",
    "کوییک|S",
    "کوییک|SR",
    "پراید|151",
    "سمند|سورن",
    "آریسان|2",
    "زامیاد|وانت نیسان",
    "زامیاد|پادرا پلاس",
    "زامیاد|کارون",
    "تویوتا|راوفور",
    "تویوتا|C-HR هیبرید",
    "تویوتا|کرولا",
    "کیا|اسپورتیج",
    "کیا|سراتو",
    "کیا|سورنتو",
    "هیوندای|النترا",
    "رنو|کولیوس",
    "مرسدس بنز|کلاس E",
}


def clean(text: str) -> str:
    """نرمال‌سازی فارسی: ی/ك عربی، نیم‌فاصله، ارقام و فاصله‌ها."""
    text = unicodedata.normalize("NFKC", text or "")
    text = (
        text.replace("ي", "ی")
        .replace("ك", "ک")
        .replace("\u200c", " ")
        .replace("\u200f", " ")
        .replace("ـ", "")
    )
    text = text.translate(str.maketrans("۰۱۲۳۴۵۶۷۸۹٠١٢٣٤٥٦٧٨٩", "01234567890123456789"))
    text = re.sub(r"[^\w\s\u0600-\u06FF.+-]", " ", text)
    return re.sub(r"\s+", " ", text).strip()


# واژه‌های تیپ که در کاتالوگ فارسی و در khodro45 لاتین نوشته شده‌اند.
TRANSLIT = {
    "پرو": "pro",
    "پلاس": "plus",
    "کراس": "cross",
    "هیبرید": "hybrid",
    "اتوماتیک": "automatic",
    "توربو": "turbo",
    "اسپرت": "sport",
    "جدید": "new",
    "تیپ": "type",
}


def match_key(text: str) -> str:
    words = [TRANSLIT.get(word, word) for word in clean(text).lower().split()]
    return " ".join(words)


def load_catalog_index() -> set[tuple[str, str]]:
    if not CATALOG.exists():
        return set()
    with CATALOG.open(encoding="utf-8") as f:
        catalog = json.load(f)
    return {
        (match_key(m["brand"]), match_key(m["name"]))
        for m in catalog.get("models", [])
    }


def fetch() -> dict:
    request = urllib.request.Request(
        API, headers={"User-Agent": UA, "Accept": "application/json"}
    )
    with urllib.request.urlopen(request, timeout=60) as response:
        return json.load(response)


def parse(data: dict) -> tuple[list[dict], list[dict]]:
    existing = load_catalog_index()
    models: dict[str, dict] = {}
    skipped: list[dict] = []

    for brand_entry in data.get("results", []):
        brand_title = brand_entry["brand"]["title"]
        brand_raw = clean(brand_title)
        brand = (
            IRANIAN_SUB_BRANDS.get(brand_raw)
            or BRAND_DISPLAY.get(brand_title)
            or BRAND_DISPLAY.get(brand_raw)
            or brand_raw
        )
        for model_entry in brand_entry.get("models", []):
            model_raw = clean(model_entry["model"]["title"])
            slug = model_entry["model"].get("seo_slug") or ""
            key = f"{brand_raw}|{model_raw}"

            name = (
                f"{brand_raw} {model_raw}"
                if brand_raw in IRANIAN_SUB_BRANDS
                else model_raw
            )
            if key in SKIP:
                skipped.append({"brand": brand_raw, "model": model_raw, "reason": "trim of existing model"})
                continue
            if (match_key(brand), match_key(name)) in existing:
                skipped.append({"brand": brand_raw, "model": model_raw, "reason": "already in catalog"})
                continue

            items = model_entry.get("items", [])
            years = sorted(
                {
                    int(item["trimyear"]["year"]["title"])
                    for item in items
                    if str(item.get("trimyear", {}).get("year", {}).get("title", "")).isdigit()
                }
            )
            trims = sorted(
                {
                    clean(item["trimyear"]["trim"]["title"])
                    for item in items
                    if item.get("trimyear", {}).get("trim")
                }
            )
            prices = []
            for item in items:
                for kind in ("market", "company", "agency"):
                    price = (item.get("prices") or {}).get(kind, {}).get("price")
                    if isinstance(price, int) and price > 0:
                        prices.append(price)

            candidate = {
                "id": f"k45-{slug}" if slug else f"k45-{len(models) + 1}",
                "brand": brand,
                "name": name,
                "slug": slug,
                "trims": trims,
                "years": years,
                "priceMin": min(prices) if prices else None,
                "priceMax": max(prices) if prices else None,
                "source": SOURCE,
            }
            models.setdefault(candidate["id"], candidate)

    return list(models.values()), skipped


def main() -> int:
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--json", type=Path, help="پاسخ ذخیره‌شده API به‌جای دریافت دوباره")
    parser.add_argument("--dry-run", action="store_true", help="فقط گزارش، بدون نوشتن فایل")
    args = parser.parse_args()

    if args.json:
        with args.json.open(encoding="utf-8") as f:
            data = json.load(f)
    else:
        data = fetch()

    models, skipped = parse(data)
    models.sort(key=lambda m: (m["brand"], match_key(m["name"])))

    result = {
        "source": SOURCE,
        "fetched": date.today().isoformat(),
        "count": len(models),
        "models": models,
        "skipped": skipped,
    }

    print(f"khodro45: {len(models)} new models, {len(skipped)} skipped")
    for item in skipped:
        print(f"  skip {item['brand']} | {item['model']} ({item['reason']})")
    if args.dry_run:
        for model in models:
            print(f"  add  {model['brand']} | {model['name']}")
        return 0

    OUT.parent.mkdir(parents=True, exist_ok=True)
    with OUT.open("w", encoding="utf-8") as f:
        json.dump(result, f, ensure_ascii=False, indent=2)
        f.write("\n")
    print(f"wrote {OUT.relative_to(ROOT)}")
    return 0


if __name__ == "__main__":
    sys.exit(main())
