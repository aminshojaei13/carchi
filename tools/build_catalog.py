#!/usr/bin/env python3
"""
کاتالوگ اپ را از سه منبع می‌سازد:

1. data/manual-index.json   — فهرست مدل‌ها و لینک دفترچه‌های رسمی bama.ir
2. data/manual-extracts.json — بازه‌های تعویض خوانده‌شده از همان دفترچه‌ها
3. data/models.json         — مشخصات فنی از khodrobank (فقط واقعیت‌ها)

خروجی: android/app/src/main/assets/catalog.json

اجرا:
    python3 tools/build_catalog.py
"""

from __future__ import annotations

import json
import re
import sys
import unicodedata
from pathlib import Path

ROOT = Path(__file__).resolve().parent.parent
MANUAL_INDEX = ROOT / "data" / "manual-index.json"
MANUAL_EXTRACTS = ROOT / "data" / "manual-extracts.json"
MODELS = ROOT / "data" / "models.json"
KHODRO45 = ROOT / "data" / "khodro45-models.json"
CATALOG = ROOT / "android" / "app" / "src" / "main" / "assets" / "catalog.json"

# ---------------------------------------------------------------------------
# اجزای پایه کاتالوگ
# ---------------------------------------------------------------------------

BASE_PARTS = [
    {"id": "oil", "name": "روغن موتور", "km": 8000, "months": 6, "hint": "سینتتیک تا ۱۲٬۰۰۰"},
    {"id": "oilfilter", "name": "فیلتر روغن", "km": 8000, "months": 6},
    {"id": "airfilter", "name": "فیلتر هوا", "km": 15000, "months": 12},
    {"id": "cabin", "name": "فیلتر کابین", "km": 15000, "months": 12},
    {"id": "plug", "name": "شمع", "km": 30000, "months": 36, "hint": "ایریدیوم تا ۱۰۰٬۰۰۰"},
    {"id": "timing", "name": "تسمه تایم", "km": 70000, "months": 60, "safety": True, "beltOnly": True},
    {"id": "serp", "name": "تسمه دینام", "km": 50000, "months": 48},
    {"id": "brakefluid", "name": "روغن ترمز", "km": 40000, "months": 24, "safety": True, "hint": "DOT4"},
    {"id": "brakeF", "name": "لنت جلو", "km": 40000, "months": 24, "safety": True},
    {"id": "brakeR", "name": "لنت عقب", "km": 60000, "months": 36, "safety": True},
    {"id": "gearbox", "name": "روغن گیربکس", "km": 60000, "months": 48},
    {"id": "coolant", "name": "مایع خنک‌کننده", "km": 60000, "months": 48},
    {"id": "tire", "name": "لاستیک", "km": 50000, "months": 60, "safety": True},
    {"id": "battery", "name": "باتری", "km": 0, "months": 36},
]

# مدل‌های فعلی اپ؛ شناسه‌ها برای سازگاری با داده ذخیره‌شده حفظ می‌شوند.
EXISTING_MODELS = [
    ("pride131", "سایپا", "پراید ۱۳۱"),
    ("pride111", "سایپا", "پراید ۱۱۱"),
    ("pride132", "سایپا", "پراید ۱۳۲"),
    ("tiba", "سایپا", "تیبا صندوقدار"),
    ("tibah", "سایپا", "تیبا هاچبک"),
    ("saina", "سایپا", "ساینا"),
    ("quickR", "سایپا", "کوییک R"),
    ("quickS", "سایپا", "کوییک S"),
    ("p206t2", "پژو", "۲۰۶ تیپ ۲"),
    ("p206t5", "پژو", "۲۰۶ تیپ ۵"),
    ("p405", "پژو", "۴۰۵"),
    ("pars", "پژو", "پارس"),
    ("p2008", "پژو", "۲۰۰۸"),
    ("samandLX", "ایران خودرو", "سمند LX"),
    ("samandEF", "ایران خودرو", "سمند EF7"),
    ("dena", "ایران خودرو", "دنا پلاس"),
    ("rana", "ایران خودرو", "رانا پلاس"),
    ("shahin", "ایران خودرو", "شاهین G"),
    ("tara", "ایران خودرو", "تارا اتوماتیک"),
    ("haimaS5", "هایما", "S5"),
    ("tiggo7", "چری", "تیگو ۷"),
    ("arrizo5", "چری", "آریزو ۵ توربو"),
    ("mvm315", "ام وی ام", "۳۱۵"),
]

CHAIN_EXISTING = {"p2008", "haimaS5", "tiggo7", "arrizo5"}

# مشخصات فنی مدل‌های فعلی؛ (شناسه khodrobank، توضیح دقت تطبیق)
EXISTING_SPECS = {
    "pride111": ("kb-396", "مطابق تیپ پراید ۱۱۱"),
    "pride131": ("kb-489", "نزدیک‌ترین تیپ: ۱۳۱"),
    "pride132": ("kb-97", "مطابق تیپ پراید ۱۳۲"),
    "tiba": ("kb-122", "مطابق تیبا"),
    "tibah": ("kb-293", "مطابق تیبا ۲ (هاچبک)"),
    "saina": ("kb-552", "مطابق ساینا S"),
    "quickR": ("kb-450", "مطابق کوییک R"),
    "quickS": ("kb-484", "مطابق کوییک S"),
    "p206t2": ("kb-58", "مطابق ۲۰۶ تیپ ۲"),
    "p206t5": ("kb-153", "مطابق ۲۰۶ تیپ ۵"),
    "p405": ("kb-39", "نزدیک‌ترین تیپ: ۴۰۵ GLX"),
    "pars": ("kb-156", "نزدیک‌ترین تیپ: پارس LX"),
    "p2008": ("kb-377", "مطابق ۲۰۰۸"),
    "samandLX": ("kb-51", "نزدیک‌ترین تیپ: سمند LX (XU7)"),
    "samandEF": ("kb-147", "نزدیک‌ترین تیپ: سمند LX EF7"),
    "dena": ("kb-360", "مطابق دنا پلاس"),
    "rana": ("kb-447", "مطابق رانا پلاس"),
    "shahin": ("kb-444", "مطابق شاهین"),
    "tara": ("kb-487", "مطابق تارا اتوماتیک"),
    "haimaS5": ("kb-409", "مطابق S5"),
    "tiggo7": ("kb-379", "مطابق تیگو ۷"),
    "arrizo5": ("kb-405", "مطابق آریزو ۵ توربو"),
    "mvm315": ("kb-182", "مطابق ۳۱۵"),
}

# مدل‌های bama که به مدل‌های فعلی وصل می‌شوند (تا مدل تکراری ساخته نشود).
MERGE_INTO = {
    "سایپا|پراید X100": ["pride111", "pride131", "pride132"],
    "سایپا|ساینا": ["saina"],
    "ایران خودرو|سمند LX": ["samandLX"],
    "ایران خودرو|دنا - دنا پلاس": ["dena"],
    "ایران خودرو|رانا - رانا پلاس": ["rana"],
    "ایران خودرو|رانا پلاس": ["rana"],
    "ایران خودرو|تارا": ["tara"],
    "پژو|206": ["p206t2", "p206t5"],
    "پژو|405": ["p405"],
    "پژو|پارس": ["pars"],
    "پژو|2008": ["p2008"],
    "هایما|S5": ["haimaS5"],
    "چری|تیگو 7": ["tiggo7"],
    "چری|آریزو 5 توربو TE": ["arrizo5"],
    "چری|آریزو 5 توربو IE": ["arrizo5"],
    "ام وی ام|315": ["mvm315"],
}

# دفترچه‌هایی که بازه رسمی‌شان داریم. «رانا - رانا پلاس» نسخه قدیمی‌تر است و
# عمداً بعد از «رانا پلاس» قرار نگرفته تا نسخه جدیدتر بازنویسی نشود.
OFFICIAL_KEYS = [
    "ایران خودرو|تارا",
    "ایران خودرو|دنا - دنا پلاس",
    "ایران خودرو|رانا پلاس",
    "ایران خودرو|سورن پلاس",
    "ایران خودرو|سمند LX",
    "پژو|206",
    "پژو|405",
    "پژو|پارس",
    "سایپا|پراید X100",
    "سایپا|پراید 151",
    "سایپا|ساینا",
    "هایما|S5",
]

# تطبیق‌های دستی مشخصات فنی برای مدل‌های تازه bama.
SPEC_ALIASES = {
    "ایران خودرو|دنا - دنا پلاس": ("kb-360", "مطابق دنا پلاس"),
    "ایران خودرو|رانا - رانا پلاس": ("kb-447", "مطابق رانا پلاس"),
    "ایران خودرو|سورن ELX": ("kb-73", "مطابق سمند سورن ELX"),
    "ایران خودرو|سمند LX": ("kb-51", "نزدیک‌ترین تیپ: سمند LX (XU7)"),
    "ایران خودرو|سمند SE": ("kb-150", "مطابق سمند SE"),
    "ایران خودرو|وانت آریسان": ("kb-349", "مطابق آریسان"),
    "ایران خودرو|وانت آریسان 2": ("kb-522", "مطابق آریسان ۲"),
    "سایپا|کاروان": ("kb-395", "نزدیک‌ترین مدل: پراید وانت"),
    "سایپا|پراید X100": (None, None),
    "پژو|207": ("kb-107", "نزدیک‌ترین تیپ: ۲۰۷ آی"),
    "پژو|301": ("kb-380", "مطابق ۳۰۱"),
    "پژو|508": ("kb-376", "مطابق ۵۰۸"),
    "ام وی ام|X22 CVT": ("kb-369", "مطابق X22"),
    "ام وی ام|X22 PRO": ("kb-479", "مطابق X22 پرو"),
    "ام وی ام|X33S-CVT": ("kb-342", "مطابق X33S"),
    "ام وی ام|315 پلاس": ("kb-498", "مطابق ۳۱۵ پلاس"),
    "ام جی|350": ("kb-250", "مطابق ام‌جی ۳۵۰"),
    "ام جی|6 جدید": ("kb-138", "نزدیک‌ترین تیپ: MG 6"),
    "بایک|سابرینا": ("kb-276", "مطابق سابرینا هاچ‌بک"),
    "برلیانس|کراس": ("kb-402", "مطابق C3 کراس"),
    "تویوتا|کمری هیبرید": ("kb-338", "مطابق کمری هیبریدی"),
    "تویوتا|کرولا E170": ("kb-272", "نزدیک‌ترین نسل: کرولا"),
    "جیلی|GC6 جدید": ("kb-392", "نزدیک‌ترین تیپ: GC6"),
    "چری|آریزو 5 توربو TE": ("kb-405", "مطابق آریزو ۵ توربو"),
    "چری|آریزو 5 توربو IE": ("kb-405", "مطابق آریزو ۵ توربو"),
    "چری|تیگو 5 توربو TE": ("kb-327", "نزدیک‌ترین تیپ: تیگو ۵"),
    "رنو|داستر": ("kb-262", "مطابق داستر اتوماتیک"),
    "رنو|ساندرو و استپ وی": ("kb-339", "مطابق ساندرو استپ وی"),
    "رنو|کولیوس 2011": ("kb-137", "نزدیک‌ترین نسل: کولیوس"),
    "رنو|کولیوس 2014": ("kb-137", "نزدیک‌ترین نسل: کولیوس"),
    "رنو|کولیوس 2017": ("kb-371", "مطابق کولیوس جدید"),
    "زامیاد|کارون دوکابین": ("kb-519", "نزدیک‌ترین تیپ: کارون"),
    "سانگ یانگ|موسو مرتب خودرو": ("kb-438", "مطابق موسو"),
    "سانگ یانگ|تیوولی رامک خودرو": ("kb-324", "مطابق تیوولی"),
    "سیتروئن|زانتیا": ("kb-99", "نزدیک‌ترین تیپ: زانتیا SX2000"),
    "سیتروئن|C5 new": ("kb-100", "مطابق New C5"),
    "سوزوکی|کیزاشی": ("kb-145", "مطابق کیزاشی فول"),
    "لیفان|620 موتور 1600": ("kb-132", "نزدیک‌ترین تیپ: ۶۲۰"),
    "لیفان|620 موتور 1800": ("kb-194", "مطابق ۶۲۰ ۱۸۰۰"),
    "نیسان|پیکاپ": ("kb-297", "مطابق پیکاپ دوکابین"),
    "نیسان|ماکسیما": ("kb-7", "نزدیک‌ترین تیپ: ماکسیما اتوماتیک"),
    "نیسان|مورانو Z50": ("kb-34", "مطابق مورانو"),
    "نیسان|مورانو Z51": ("kb-34", "مطابق مورانو"),
    "فولکس واگن|تیگوان": ("kb-387", "مطابق تیگوان"),
    "فونیکس|تیگو 8 پرو": ("kb-544", "مطابق تیگو ۸ پرو مکس"),
    "کیا|اپتیما TF": ("kb-30", "نزدیک‌ترین تیپ: اپتیما MG"),
    "کیا|اپتیما JF": ("kb-141", "مطابق اپتیما JF"),
    "کیا|اسپورتیج QL": ("kb-404", "مطابق اسپورتیج QL"),
    "کیا|پیکانتو TA": ("kb-171", "مطابق پیکانتو"),
    "کیا|سراتو TD سایپا": ("kb-304", "مطابق سراتو ۱۶۰۰ سایپا"),
    "کیا|سراتو YD": ("kb-238", "نزدیک‌ترین تیپ: سراتو ۱۶۰۰"),
    "کیا|سورنتو UM": ("kb-313", "نزدیک‌ترین تیپ: سورنتو"),
    "کیا|ریو سایپا": ("kb-98", "نزدیک‌ترین تیپ: ریو LS"),
    "کیا|کارنز RP": ("kb-14", "نزدیک‌ترین تیپ: کارنز"),
    "گریت وال|هاوال H6 عظیم خودرو": ("kb-310", "مطابق هاوال H6"),
    "هاوال|H2 بهمن موتور": ("kb-403", "مطابق H2"),
    "هاوال|H9 بهمن موتور": ("kb-430", "مطابق H9"),
    "هیوندای|النترا AD": ("kb-393", "نزدیک‌ترین تیپ: النترا"),
    "هیوندای|سانتافه DM": ("kb-233", "نزدیک‌ترین تیپ: سانتافه"),
    "هیوندای|سوناتا LF هیبرید": ("kb-363", "نزدیک‌ترین تیپ: سوناتا هیبریدی"),
    "هیوندای|i20 مونتاژ": ("kb-364", "مطابق i20"),
    "هایما|S7 Plus": ("kb-493", "مطابق S7 پلاس"),
    "فیدلیتی|پرایم": ("kb-468", "نزدیک‌ترین تیپ: فیدلیتی"),
    "دیگنیتی|پرایم": ("kb-462", "نزدیک‌ترین تیپ: دیگنیتی"),
    "لندمارک|V7": ("kb-280", "نزدیک‌ترین تیپ: لندمارک"),
    "آمیکو|آسنا": ("kb-497", "مطابق آسنا اتوماتیک"),
}

# بعضی بازه‌های دفترچه فقط برای یک نوع گیربکس/موتور خاص‌اند و به مدل عمومی
# نباید تعمیم داده شوند.
DROP_OFFICIAL = {
    "dena": {"gearbox"},
    "saina": {"gearbox"},
    "samandEF": {"gearbox"},
}

# برندهای محبوب اول لیست برندها می‌آیند.
POPULAR_BRANDS = [
    "ایران خودرو",
    "سایپا",
    "پژو",
    "هایما",
    "چری",
    "ام وی ام",
    "رنو",
    "کیا",
    "هیوندای",
    "تویوتا",
    "نیسان",
    "ام جی",
    "بی ام و",
    "مرسدس بنز",
    "بی وای دی",
    "هوندا",
    "فولکس واگن",
    "مزدا",
]

BRAND_EN = {
    "آمیکو": "amico",
    "ایسوزو": "isuzu",
    "ایران خودرو": "ikco",
    "ام وی ام": "mvm",
    "ام جی": "mg",
    "بایک": "baic",
    "ب ام و": "bmw",
    "برلیانس": "brilliance",
    "بسترن": "besturn",
    "بنز": "benz",
    "فیدلیتی": "fidelity",
    "دیگنیتی": "dignity",
    "پژو": "peugeot",
    "تویوتا": "toyota",
    "جیلی": "geely",
    "چانگان": "changan",
    "چری": "chery",
    "دانگ فنگ": "dongfeng",
    "رنو": "renault",
    "زامیاد": "zamyad",
    "سانگ یانگ": "ssangyong",
    "سایپا": "saipa",
    "سیتروئن": "citroen",
    "سوزوکی": "suzuki",
    "لندمارک": "landmark",
    "لیفان": "lifan",
    "مزدا": "mazda",
    "نیسان": "nissan",
    "فوتون": "foton",
    "فولکس واگن": "volkswagen",
    "فونیکس": "fenix",
    "فیات": "fiat",
    "کاپرا": "capra",
    "کیا": "kia",
    "گریت وال": "greatwall",
    "هایما": "haima",
    "هاوال": "haval",
    "هیوندای": "hyundai",
}

BRAND_KB_ALIAS = {"ب ام و": "بی ام و", "بنز": "مرسدس بنز"}
BRAND_DISPLAY = {"ب ام و": "بی ام و", "بنز": "مرسدس بنز"}

# شناسه‌های خواناتر برای مدل‌های تازه‌ای که بیشتر دیده می‌شوند.
ID_OVERRIDES = {
    "ایران خودرو|سمند SE": "samandSE",
    "ایران خودرو|سورن ELX": "sorenELX",
    "ایران خودرو|سورن پلاس": "sorenPlus",
    "ایران خودرو|وانت آریسان": "arisan",
    "ایران خودرو|وانت آریسان 2": "arisan2",
    "ایران خودرو|وانت باردو": "bardu",
    "ایران خودرو|ون وانا یورو4": "vana",
    "سایپا|پراید 151": "pride151",
    "سایپا|آریو": "ario",
    "سایپا|کاروان": "karavan",
    "پژو|207": "p207",
    "پژو|207 جدید": "p207new",
    "هایما|S7": "haimaS7",
    "هایما|S7 Plus": "haimaS7plus",
    "هایما|S5 جدید": "haimaS5new",
    "چری|آریزو 6": "arrizo6",
    "چری|تیگو 5": "tiggo5",
    "چری|تیگو 5 توربو TE": "tiggo5turbo",
    "ام وی ام|315 پلاس": "mvm315plus",
    "ام وی ام|110": "mvm110",
    "ام وی ام|110S": "mvm110s",
    "ام وی ام|X22": "mvmX22",
    "ام وی ام|X22 CVT": "mvmX22cvt",
    "ام وی ام|X22 PRO": "mvmX22pro",
    "ام وی ام|X33": "mvmX33",
    "ام وی ام|X33S-CVT": "mvmX33s",
    "ام وی ام|X55": "mvmX55",
}

LETTERS = {
    "ا": "a", "آ": "a", "أ": "a", "إ": "e", "ب": "b", "پ": "p", "ت": "t",
    "ث": "s", "ج": "j", "چ": "ch", "ح": "h", "خ": "kh", "د": "d", "ذ": "z",
    "ر": "r", "ز": "z", "ژ": "zh", "س": "s", "ش": "sh", "ص": "s", "ض": "z",
    "ط": "t", "ظ": "z", "ع": "a", "غ": "gh", "ف": "f", "ق": "gh", "ک": "k",
    "گ": "g", "ل": "l", "م": "m", "ن": "n", "و": "v", "ه": "h", "ی": "y",
    "ي": "y", "ك": "k", "ء": "", "ئ": "y", "ؤ": "o", "ة": "h", "ى": "y",
}

PERSIAN_DIGITS = "۰۱۲۳۴۵۶۷۸۹"
ASCII_DIGITS = "0123456789"
EN_DIGITS = str.maketrans(ASCII_DIGITS, PERSIAN_DIGITS)
FA_TO_EN = str.maketrans(PERSIAN_DIGITS, ASCII_DIGITS)


def fa_num(value: int) -> str:
    return str(value).translate(EN_DIGITS)


def clean(text: str) -> str:
    text = (text or "").replace("ي", "ی").replace("ك", "ک")
    text = text.replace("\u200c", " ").replace("ـ", "").replace("\u200f", "")
    return re.sub(r"\s+", " ", text).strip()


def display_name(text: str) -> str:
    """اعداد مستقل را فارسی می‌کند، اما X22 و H320 را دست نمی‌زند."""
    out = []
    for token in clean(text).split(" "):
        out.append(token.translate(EN_DIGITS) if token.isdigit() else token)
    return " ".join(out)


def norm(text: str) -> str:
    text = clean(text).translate(FA_TO_EN)
    text = unicodedata.normalize("NFKC", text).lower()
    text = re.sub(r"[^\w\s]", " ", text)
    return re.sub(r"\s+", " ", text).strip()


def slug(text: str) -> str:
    text = clean(text)
    out = []
    for ch in text:
        if ch in LETTERS:
            out.append(LETTERS[ch])
        elif ch.isascii() and (ch.isalnum()):
            out.append(ch.lower())
        elif ch in PERSIAN_DIGITS:
            out.append(ASCII_DIGITS[PERSIAN_DIGITS.index(ch)])
        else:
            out.append("-")
    value = re.sub(r"-+", "-", "".join(out)).strip("-")
    return value or "model"


def exact_specs(bama_brand: str, bama_model: str, kb_models: list[dict]):
    """فقط تطبیق دقیق نام؛ تطبیق‌های تقریبی خودکار انجام نمی‌شود."""
    brand_key = norm(BRAND_KB_ALIAS.get(bama_brand, bama_brand))
    model_key = norm(bama_model)
    hits = [
        m for m in kb_models
        if brand_key == norm(m["brand"]) and model_key == norm(m["name"])
    ]
    if len(hits) == 1:
        return hits[0], "مطابق نام تیپ"
    return None, None


def specs_json(kb: dict, note: str) -> dict:
    s = kb.get("specs") or {}
    out = {
        "engineCc": s.get("engine_cc"),
        "powerHp": s.get("power_hp"),
        "torqueNm": s.get("torque_nm"),
        "transmission": s.get("transmission"),
        "fuel": s.get("fuel"),
        "body": s.get("body"),
        "weightKg": s.get("weight_kg"),
        "source": kb.get("source_url") or "https://www.khodrobank.com",
    }
    # فیلدهای خالی را نمی‌نویسیم تا JSON کوچک بماند.
    return {k: v for k, v in out.items() if v is not None}


def official_parts(manual: dict, part_ids: set[str]) -> list[dict]:
    title = manual["title"]
    result = []
    for part_id, iv in manual["intervals"].items():
        if part_id not in part_ids:
            continue
        page = iv.get("page")
        source = f"{title}، ص {fa_num(page)}" if page else title
        entry = {
            "partId": part_id,
            "km": iv.get("km") or 0,
            "months": iv.get("months") or 0,
            "source": source,
        }
        if page:
            entry["page"] = page
        if iv.get("quote"):
            entry["quote"] = iv["quote"]
        if iv.get("note"):
            entry["note"] = iv["note"]
        result.append(entry)
        # دفترچه‌های ایران خودرو و پژو تسمه تایم و دینام را با هم می‌گویند.
        if part_id == "timing" and "آلترناتور" in (iv.get("quote") or "") and "serp" in part_ids:
            result.append({
                "partId": "serp",
                "km": iv.get("km") or 0,
                "months": iv.get("months") or 0,
                "source": source,
                "page": page,
                "quote": iv["quote"],
                "note": "همراه تسمه تایم تعویض می‌شود",
            })
    order = {p["id"]: i for i, p in enumerate(BASE_PARTS)}
    result.sort(key=lambda e: order.get(e["partId"], 99))
    return result


def load_json(path: Path) -> dict:
    with path.open(encoding="utf-8") as f:
        return json.load(f)


def main() -> int:
    index = load_json(MANUAL_INDEX)["models"]
    manuals = load_json(MANUAL_EXTRACTS)["manuals"]
    kb_models = load_json(MODELS)["models"]
    kb_by_id = {m["id"]: m for m in kb_models}
    part_ids = {p["id"] for p in BASE_PARTS}

    # --- مدل‌های فعلی ---
    models: dict[str, dict] = {}
    for mid, brand, name in EXISTING_MODELS:
        models[mid] = {
            "id": mid,
            "brand": brand,
            "name": name,
            "chain": mid in CHAIN_EXISTING,
            "timingKnown": True,
        }

    # --- افزودن مدل‌های bama ---
    used_ids = set(models)
    slug_source = {}
    index_by_key = {f"{m['brand']}|{m['model']}": m for m in index}
    merged_keys = set(MERGE_INTO)

    for entry in index:
        key = f"{entry['brand']}|{entry['model']}"
        if key in merged_keys:
            continue
        brand = BRAND_DISPLAY.get(clean(entry["brand"]), clean(entry["brand"]))
        name = display_name(entry["model"])
        base = ID_OVERRIDES.get(key) or f"{BRAND_EN.get(brand, slug(brand))}-{slug(entry['model'])}"
        mid = base
        n = 2
        while mid in used_ids:
            mid = f"{base}-{n}"
            n += 1
        used_ids.add(mid)
        slug_source[mid] = key
        models[mid] = {
            "id": mid,
            "brand": brand,
            "name": name,
            "chain": False,
            "timingKnown": False,
            "manualTitle": entry.get("manual_title"),
            "manualUrl": entry.get("manual_url"),
        }

    # --- افزودن مدل‌های khodro45 (قیمت روز) ---
    if KHODRO45.exists():
        for entry in load_json(KHODRO45).get("models", []):
            mid = entry.get("id")
            if not mid or mid in models:
                continue
            models[mid] = {
                "id": mid,
                "brand": entry["brand"],
                "name": entry["name"],
                # نوع تسمه تایم این مدل‌ها معلوم نیست؛ بازه حدسی نمایش داده نشود.
                "timingKnown": False,
            }
            used_ids.add(mid)

    # --- وصل کردن دفترچه به مدل‌های فعلی ---
    for key, ids in MERGE_INTO.items():
        entry = index_by_key.get(key)
        if not entry:
            continue
        for mid in ids:
            # اگر دفترچه دقیق‌تری قبلاً وصل شده، نسخه با امتیاز بالاتر می‌ماند.
            current = models[mid].get("manualUrl")
            if current is None:
                models[mid]["manualUrl"] = entry.get("manual_url")
                models[mid]["manualTitle"] = entry.get("manual_title")
            elif entry["model"] == "رانا پلاس":
                models[mid]["manualUrl"] = entry.get("manual_url")
                models[mid]["manualTitle"] = entry.get("manual_title")

    # --- بازه‌های رسمی ---
    key_to_ids: dict[str, list[str]] = {k: list(v) for k, v in MERGE_INTO.items()}
    for mid, key in slug_source.items():
        key_to_ids.setdefault(key, []).append(mid)

    for key in OFFICIAL_KEYS:
        manual = manuals.get(key)
        if not manual:
            continue
        entries = official_parts(manual, part_ids)
        if not entries:
            continue
        for mid in key_to_ids.get(key, []):
            model = models.get(mid)
            if not model:
                continue
            dropped = DROP_OFFICIAL.get(mid, set())
            kept = [e for e in entries if e["partId"] not in dropped]
            if not kept:
                continue
            model["officialParts"] = kept
            model["manualUrl"] = manual["url"]
            model["manualTitle"] = manual["title"]
            model["chain"] = False
            model["timingKnown"] = True

    # سمند EF7 دفترچه جداگانه در فهرست bama ندارد؛ بازه‌های موتور EF7 از
    # دفترچه دنا (همان موتور) با ذکر صریح منبع به ارث می‌رسد.
    ef7 = manuals.get("ایران خودرو|دنا - دنا پلاس")
    if ef7:
        kept = [e for e in official_parts(ef7, part_ids) if e["partId"] != "gearbox"]
        models["samandEF"]["officialParts"] = kept
        models["samandEF"]["manualTitle"] = (
            "دفترچه رسمی ایران خودرو دنا - دنا پلاس — دی 1400 (موتور EF7 مشترک)"
        )
        models["samandEF"]["manualUrl"] = ef7["url"]
        models["samandEF"]["timingKnown"] = True

    # --- مشخصات فنی ---
    for mid, (kb_id, note) in EXISTING_SPECS.items():
        kb = kb_by_id.get(kb_id)
        if kb:
            models[mid]["specs"] = specs_json(kb, note)
            models[mid]["specsNote"] = f"مشخصات فنی: {note}"

    for mid, model in models.items():
        if model.get("specs"):
            continue
        key = slug_source.get(mid)
        if key is None:
            # مدل‌های khodro45 یا فعلی: فقط تطبیق دقیق برند و نام.
            kb, note = exact_specs(model["brand"], model["name"], kb_models)
            if kb:
                model["specs"] = specs_json(kb, note)
                model["specsNote"] = f"مشخصات فنی: {note}"
            continue
        if key in SPEC_ALIASES:
            kb_id, note = SPEC_ALIASES[key]
            if kb_id is None:
                continue
            kb = kb_by_id.get(kb_id)
            if kb:
                model["specs"] = specs_json(kb, note)
                model["specsNote"] = f"مشخصات فنی: {note}"
            continue
        brand, name = key.split("|", 1)
        kb, note = exact_specs(brand, name, kb_models)
        if kb:
            model["specs"] = specs_json(kb, note)
            model["specsNote"] = f"مشخصات فنی: {note}"

    # --- مرتب‌سازی ---
    brand_rank = {b: i for i, b in enumerate(POPULAR_BRANDS)}

    def model_key(m: dict):
        return (norm(m["name"]).translate(FA_TO_EN), m["id"])

    ordered = sorted(
        models.values(),
        key=lambda m: (brand_rank.get(m["brand"], 10_000), m["brand"], model_key(m)),
    )

    # فیلدهای پیش‌فرض را حذف می‌کنیم.
    for m in ordered:
        if m.get("timingKnown", True):
            m.pop("timingKnown", None)
        if not m.get("chain"):
            m.pop("chain", None)
        for field in ("manualTitle", "manualUrl", "specs", "specsNote", "officialParts"):
            if not m.get(field):
                m.pop(field, None)

    catalog = {
        "version": 4,
        "models": ordered,
        "parts": BASE_PARTS,
    }

    CATALOG.parent.mkdir(parents=True, exist_ok=True)
    with CATALOG.open("w", encoding="utf-8") as f:
        json.dump(catalog, f, ensure_ascii=False, indent=2)
        f.write("\n")

    total = len(ordered)
    with_specs = sum(1 for m in ordered if m.get("specs"))
    with_manual = sum(1 for m in ordered if m.get("manualUrl"))
    with_official = sum(1 for m in ordered if m.get("officialParts"))
    official_count = sum(len(m.get("officialParts", [])) for m in ordered)
    print(f"models: {total}")
    print(f"  with manual:   {with_manual}")
    print(f"  with specs:    {with_specs}")
    print(f"  with official: {with_official} ({official_count} intervals)")
    print(f"brands: {len({m['brand'] for m in ordered})}")
    print(f"wrote {CATALOG.relative_to(ROOT)}")
    return 0


if __name__ == "__main__":
    sys.exit(main())
