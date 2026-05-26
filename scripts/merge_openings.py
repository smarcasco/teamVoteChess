#!/usr/bin/env python3
"""Merge openings_wikipedia.json into openings.json, normalize moves and deduplicate.
Writes merged result to app/src/main/resources/org/sergiomc/chess/domain/analysis/openings.json
"""
import json
import os

BASE_DIR = 'app/src/main/resources/org/sergiomc/chess/domain/analysis'
OPENINGS = os.path.join(BASE_DIR, 'openings.json')
WIKI = os.path.join(BASE_DIR, 'openings_wikipedia.json')
OUT = OPENINGS


def normalize_move(m):
    if not isinstance(m, str):
        return ''
    m = m.strip()
    m = m.replace('+','').replace('#','')
    # keep casing for piece letters if present, but lowercase files for matching
    return m


def key_for_entry(e):
    moves = e.get('moves', [])
    norm = [normalize_move(m).lower() for m in moves if normalize_move(m)]
    return '|'.join(norm)


def load_json(path):
    if not os.path.exists(path):
        return None
    with open(path, 'r', encoding='utf-8') as f:
        return json.load(f)


def main():
    base = load_json(OPENINGS) or []
    wiki = load_json(WIKI)
    wiki_entries = []
    if wiki:
        if isinstance(wiki, dict) and 'entries' in wiki:
            wiki_entries = wiki['entries']
        elif isinstance(wiki, list):
            wiki_entries = wiki

    # Normalize base entries into desired dict format
    merged = []
    seen = set()

    def add(entry):
        k = key_for_entry(entry)
        if not k:
            return False
        if k in seen:
            return False
        seen.add(k)
        merged.append(entry)
        return True

    # add curated base first
    for e in base:
        # ensure fields
        entry = {
            'name_en': e.get('name_en'),
            'name_es': e.get('name_es'),
            'eco': e.get('eco'),
            'moves': [normalize_move(m) for m in e.get('moves', []) if normalize_move(m)]
        }
        add(entry)

    # add wiki entries
    for e in wiki_entries:
        entry = {
            'name_en': e.get('name_en'),
            'name_es': e.get('name_es'),
            'eco': e.get('eco'),
            'moves': [normalize_move(m) for m in e.get('moves', []) if normalize_move(m)]
        }
        add(entry)

    # write out merged
    os.makedirs(BASE_DIR, exist_ok=True)
    with open(OUT, 'w', encoding='utf-8') as f:
        json.dump(merged, f, ensure_ascii=False, indent=2)

    print(f"Merged {len(merged)} openings into {OUT}")

if __name__ == '__main__':
    main()

