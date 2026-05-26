#!/usr/bin/env python3
"""Use MediaWiki API to extract opening pages linked from 'Anexo:Aperturas_de_ajedrez'.
Generates JSON with entries {name_en, name_es, eco, moves, source}.
"""
import requests
import time
import json
import re
import argparse
import os
from urllib.parse import quote

API = "https://es.wikipedia.org/w/api.php"
HEADERS = {"User-Agent": "VoteChess Opening Importer (+https://example.com)"}
SAN_RE = re.compile(r"\b(O-O-O|O-O|[KQRBN]?[a-h]?[1-8]?x?[a-h][1-8](?:=[QRBN])?|[a-h][1-8])\b")


def get_links_from_annex():
    params = {
        'action': 'parse',
        'page': 'Anexo:Aperturas_de_ajedrez',
        'prop': 'links',
        'format': 'json'
    }
    r = requests.get(API, params=params, headers=HEADERS, timeout=20)
    r.raise_for_status()
    data = r.json()
    links = data.get('parse', {}).get('links', [])
    titles = [l['*'] for l in links if l.get('ns') == 0]
    return titles


def get_wikitext(title):
    params = {
        'action': 'parse',
        'page': title,
        'prop': 'wikitext|sections',
        'format': 'json'
    }
    r = requests.get(API, params=params, headers=HEADERS, timeout=20)
    r.raise_for_status()
    data = r.json()
    return data.get('parse', {}).get('wikitext', {}).get('*', '')


def extract_moves_from_wikitext(wikitext):
    # Remove comments
    wikitext = re.sub(r"<!--.*?-->", " ", wikitext, flags=re.DOTALL)
    # Find PGN-like blocks or movetext templates
    # Simple approach: find SAN tokens anywhere
    toks = SAN_RE.findall(wikitext)
    toks = [t if isinstance(t, str) else t[0] for t in toks]
    # normalize
    norm = []
    for t in toks:
        t = t.strip().replace('+', '').replace('#', '')
        if re.match(r"^\d+\.$", t):
            continue
        norm.append(t)
    # return first up to 8 moves
    return norm[:8]


def main():
    parser = argparse.ArgumentParser()
    parser.add_argument("--start", type=int, default=0, help="start index (0-based)")
    parser.add_argument("--end", type=int, default=None, help="end index (exclusive)")
    parser.add_argument("--out", type=str, default='app/src/main/resources/org/sergiomc/chess/domain/analysis/openings_wikipedia.json', help="output file")
    args = parser.parse_args()

    titles = get_links_from_annex()
    print(f"Found {len(titles)} linked pages in annex")

    start = max(0, args.start)
    end = args.end if args.end is not None else len(titles)
    slice_titles = titles[start:end]
    print(f"Processing range {start}..{end} ({len(slice_titles)} pages)")

    # Load existing entries if file exists
    entries = []
    if os.path.exists(args.out):
        try:
            with open(args.out, 'r', encoding='utf-8') as f:
                existing = json.load(f)
                entries = existing.get('entries', []) if isinstance(existing, dict) else []
        except Exception:
            entries = []

    existing_urls = {e.get('source') for e in entries}

    for idx, title in enumerate(slice_titles, start=start):
        print(f"[{idx+1}/{len(titles)}] {title}")
        try:
            wikitext = get_wikitext(title)
            moves = extract_moves_from_wikitext(wikitext)
            url = f"https://es.wikipedia.org/wiki/{quote(title.replace(' ', '_'))}"
            if moves and url not in existing_urls:
                entry = {
                    'name_en': None,
                    'name_es': title,
                    'eco': None,
                    'moves': moves,
                    'source': url
                }
                entries.append(entry)
                existing_urls.add(url)
                print(f"  extracted {len(moves)} moves: {moves}")
            else:
                print("  no moves detected or already present")
        except Exception as e:
            print(f"  error fetching {title}: {e}")
        time.sleep(0.6)

    out = args.out
    with open(out, 'w', encoding='utf-8') as f:
        json.dump({'source': 'https://es.wikipedia.org/wiki/Anexo:Aperturas_de_ajedrez', 'license': 'CC BY-SA', 'entries': entries}, f, ensure_ascii=False, indent=2)
    print(f"Saved {len(entries)} total entries to {out}")

if __name__ == '__main__':
    main()

