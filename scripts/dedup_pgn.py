"""
Elimina partidas duplicadas de un fichero PGN.
Clave de deduplicación: Site + Date + White + Black + (primeros movimientos)
"""
import re
import sys

INPUT_FILE = r"C:\workspaces\projects\VoteChess\app\src\main\assets\offline_games\sergioChess.pgn"
OUTPUT_FILE = INPUT_FILE  # sobreescribe el mismo fichero

def extract_tag(game_text, tag):
    m = re.search(rf'\[{tag}\s+"([^"]*)"\]', game_text)
    return m.group(1) if m else ""

def split_games(text):
    """Separa el texto en partidas individuales."""
    games = []
    current = []
    for line in text.splitlines(keepends=True):
        if line.startswith("[Event ") and current:
            games.append("".join(current).strip())
            current = []
        current.append(line)
    if current:
        last = "".join(current).strip()
        if last:
            games.append(last)
    return games

def game_key(game_text):
    site  = extract_tag(game_text, "Site")
    date  = extract_tag(game_text, "Date")
    white = extract_tag(game_text, "White").lower()
    black = extract_tag(game_text, "Black").lower()
    # Primeros 40 chars de movimientos como desempate
    moves_match = re.search(r'\n\n(.+)', game_text, re.DOTALL)
    moves_snippet = moves_match.group(1)[:40].strip() if moves_match else ""
    return (site, date, white, black, moves_snippet)

print(f"Leyendo {INPUT_FILE}...")
with open(INPUT_FILE, "r", encoding="utf-8", errors="replace") as f:
    text = f.read()

games = split_games(text)
total = len(games)
print(f"Partidas totales: {total}")

seen = {}
unique = []
dupes = 0
for g in games:
    k = game_key(g)
    if k not in seen:
        seen[k] = True
        unique.append(g)
    else:
        dupes += 1

print(f"Duplicados eliminados: {dupes}")
print(f"Partidas únicas: {len(unique)}")

output = "\n\n".join(unique) + "\n"
with open(OUTPUT_FILE, "w", encoding="utf-8") as f:
    f.write(output)

import os
print(f"✅ Guardado: {OUTPUT_FILE} ({os.path.getsize(OUTPUT_FILE)/1024:.1f} KB)")

