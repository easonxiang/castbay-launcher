#!/usr/bin/env python3
"""Render the public legal pages from the same text packaged in the Android app."""

import argparse
import html
import json
from pathlib import Path

ROOT = Path(__file__).resolve().parents[1]
SOURCE = ROOT / "legal" / "legal_content.json"
BASE = "https://launcher.castbay.app"


def render(locale, key, document, data):
    is_zh = locale == "zh"
    title = document["title"]
    h1 = html.escape(title)
    description = "映湾桌面隐私政策。" if is_zh and key == "privacy" else (
        "CastBay Launcher privacy policy." if key == "privacy" else
        "映湾桌面用户协议。" if is_zh else "CastBay Launcher user agreement."
    )
    date = f"更新日期：{data['updated']}" if is_zh else f"Last updated: {data['updated']}"
    home = "/zh/" if is_zh else "/"
    home_name = "映湾桌面" if is_zh else "CastBay Launcher"
    suffix = "terms" if key == "terms" else "privacy"
    current_path = f"/{'zh/' if is_zh else ''}{suffix}/"
    other = f"/{'' if is_zh else 'zh/'}{suffix}/"
    other_label = "English" if is_zh else "中文"
    font_line = "1.8" if is_zh else "1.7"
    sections = []
    for section in document["sections"]:
        sections.append(f"<h2>{html.escape(section['heading'])}</h2>")
        sections.extend(f"<p>{html.escape(paragraph)}</p>" for paragraph in section["paragraphs"])
    return f'''<!doctype html>
<html lang="{'zh-CN' if is_zh else 'en'}">
<head>
<meta charset="utf-8">
<meta name="viewport" content="width=device-width, initial-scale=1">
<meta name="description" content="{html.escape(description, quote=True)}">
<link rel="canonical" href="{BASE}{current_path}">
<link rel="alternate" hreflang="{'zh-CN' if is_zh else 'en'}" href="{BASE}{current_path}">
<link rel="alternate" hreflang="{'en' if is_zh else 'zh-CN'}" href="{BASE}{other}">
<title>{h1} · {html.escape(home_name)}</title>
<style>
body{{margin:0;background:#171322;color:#f4efff;font:16px/{font_line} system-ui,sans-serif}}main{{max-width:760px;margin:0 auto;padding:48px 24px 80px}}a{{color:#c7a8ff}}h1,h2{{line-height:1.3}}h1{{font-size:clamp(36px,8vw,58px)}}p{{color:#c6bfd2}}footer{{border-top:1px solid #393244;padding-top:24px;margin-top:48px;font-size:14px}}
</style>
</head>
<body><main>
<p><a href="{home}">{home_name}</a> · {title}</p>
<h1>{h1}</h1>
<p>{date}</p>
{''.join(sections)}
<footer><a href="{home}">{home_name}</a> · <a href="/{'zh/' if is_zh else ''}terms/">{'用户协议' if is_zh else 'User Agreement'}</a> · <a href="/{'zh/' if is_zh else ''}privacy/">{'隐私政策' if is_zh else 'Privacy Policy'}</a> · <a href="{other}" lang="{'en' if is_zh else 'zh-CN'}">{other_label}</a></footer>
</main></body></html>
'''


def outputs(data):
    result = {}
    for locale, translations in data["locales"].items():
        for key, document in translations.items():
            folder = "zh/" if locale == "zh" else ""
            result[ROOT / "site" / folder / key / "index.html"] = render(locale, key, document, data)
    return result


def main():
    parser = argparse.ArgumentParser()
    parser.add_argument("--check", action="store_true", help="fail if generated pages are out of date")
    args = parser.parse_args()
    data = json.loads(SOURCE.read_text(encoding="utf-8"))
    for path, content in outputs(data).items():
        if args.check:
            if not path.exists() or path.read_text(encoding="utf-8") != content:
                raise SystemExit(f"Generated legal page is out of date: {path.relative_to(ROOT)}")
        else:
            path.parent.mkdir(parents=True, exist_ok=True)
            path.write_text(content, encoding="utf-8")
    print("Legal pages are up to date" if args.check else "Rendered bilingual legal pages")


if __name__ == "__main__":
    main()
