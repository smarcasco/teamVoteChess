#!/usr/bin/env python3
"""Scrape Spanish Wikipedia "Anexo: Aperturas de ajedrez" and extract opening names and initial SAN moves.
Produces JSON with entries: {name_en, name_es, eco, moves, source}

Usage:
  python scripts/scrape_wikipedia_openings.py

This script is conservative: it respects robots.txt and throttles requests.
"""
import requests
from bs4 import BeautifulSoup
import json
import time
from urllib.parse import urljoin, urlparse

BASE = "https://es.wikipedia.org/wiki/Anexo:Aperturas_de_ajedrez"
HEADERS = {"User-Agent": "VoteChess Opening Importer (+https://example.com)"}

# Simple SAN token regex (not perfect, but good to extract common moves like e4, Nf3, Bc4, O-O)
import re
SAN_RE = re.compile(r"\b(O-O-O|O-O|[KQRBN]?[a-h]?[1-8]?x?[a-h][1-8](?:=[QRBN])?|[a-h][1-8])\b")


def allowed_by_robots(url):
    parsed = urlparse(url)
    robots_url = f"{parsed.scheme}://{parsed.netloc}/robots.txt"
    try:
        r = requests.get(robots_url, headers=HEADERS, timeout=10)
        if r.status_code != 200:
            return True
        txt = r.text.lower()
        # Very conservative: if Disallow: / present, refuse
        if "disallow: /" in txt:
            return False
        return True
    except Exception:
        return False


def extract_moves_from_page(url):
    try:
        r = requests.get(url, headers=HEADERS, timeout=15)
        r.raise_for_status()
    except Exception as e:
        print(f"Failed to fetch {url}: {e}")
        return []
    soup = BeautifulSoup(r.text, "html.parser")
    title = soup.find(id="firstHeading")
    title_text = title.get_text(strip=True) if title else url

    # Search areas likely to include move lists: tables, pre/code, paragraphs
    candidates = []
    # look for movetext tables, pre, code, and the intro paragraphs
    for selector in ["table", "pre", "code"]:
        for el in soup.select(selector):
            text = el.get_text(" ", strip=True)
            if len(text) > 20:
                candidates.append(text)
    # intro paragraphs
    content = soup.select_one("div.mw-parser-output")
    if content:
        paras = content.find_all("p", recursive=False)
        for p in paras[:3]:
            t = p.get_text(" ", strip=True)
            if len(t) > 20:
                candidates.append(t)
    # also consider lists
    for ul in soup.select("div.mw-parser-output ul"):
        candidates.append(ul.get_text(" ", strip=True))

    # Search for SAN tokens in candidates and pick the longest sequence found
    best = []
    for text in candidates:
        tokens = SAN_RE.findall(text)
        # SAN_RE.findall returns tuples when groups exist; normalize
        toks = [t if isinstance(t, str) else t[0] for t in tokens]
        if len(toks) > len(best):
            best = toks
    # Normalize moves: remove numeric prefixes like 1., 2., etc.
    normalized = []
    for tok in best:
        tok = tok.strip()
        # skip stray numbering
        if re.match(r"^\d+\.$", tok):
            continue
        # remove trailing punctuation
        tok = tok.replace("+", "").replace("#", "")
        normalized.append(tok)
    return title_text, normalized


def main():
    if not allowed_by_robots(BASE):
        print("Robots.txt disallows scraping. Aborting.")
        return

    print("Fetching index page...")
    r = requests.get(BASE, headers=HEADERS, timeout=15)
    r.raise_for_status()
    soup = BeautifulSoup(r.text, "html.parser")
    content = soup.select_one("div.mw-parser-output")
    if not content:
        print("Could not find content on the page.")
        return

    # Collect candidate links in the content area
    links = []
    for a in content.find_all("a", href=True):
        href = a["href"]
        if href.startswith("/wiki/") and ":" not in href:
            full = urljoin("https://es.wikipedia.org", href)
            text = a.get_text(strip=True)
            if text:
                links.append((text, full))

    # Deduplicate while preserving order
    seen = set()
    uniq = []
    for text, full in links:
        if full in seen: continue
        seen.add(full)
        uniq.append((text, full))

    print(f"Found {len(uniq)} links in the appendix. Scanning each (this may take a while)...")

    entries = []
    count = 0
    for text, url in uniq:
        count += 1
        print(f"[{count}/{len(uniq)}] {text} -> {url}")
        title, moves = extract_moves_from_page(url)
        if moves:
            entry = {
                "name_en": None,
                "name_es": title,
                "eco": None,
                "moves": moves,
                "source": url
            }
            entries.append(entry)
            print(f"  Extracted {len(moves)} moves: {moves[:8]}")
        else:
            print("  No moves detected.")
        time.sleep(0.8)

    out_path = "app/src/main/resources/org/sergiomc/chess/domain/analysis/openings_wikipedia.json"
    with open(out_path, "w", encoding="utf-8") as f:
        json.dump({"source": BASE, "license": "CC BY-SA (Wikipedia)", "entries": entries}, f, ensure_ascii=False, indent=2)

    print(f"Saved {len(entries)} entries to {out_path}")


if __name__ == '__main__':
    main()

