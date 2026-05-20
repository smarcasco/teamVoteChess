"""
Ordena las partidas de un fichero PGN por fecha (más nuevas primero).
"""
import re
import os

INPUT_FILE = r"C:\workspaces\projects\VoteChess\app\src\main\assets\offline_games\sergioChess.pgn"

def extract_tag(game_text, tag):
    m = re.search(rf'\[{tag}\s+"([^"]*)"\]', game_text)
    return m.group(1) if m else ""

def split_games(text):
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

def game_sort_key(game_text):
    date = extract_tag(game_text, "Date")        # "2024.11.03"
    time = extract_tag(game_text, "StartTime")   # "18:45:00" (chess.com)
    end  = extract_tag(game_text, "EndTime")     # fallback
    # Normalizar: reemplazar '?' por '0' para ordenar correctamente
    date_norm = date.replace("?", "0")
    time_norm = (time or end or "00:00:00").replace("?", "0")
    return (date_norm, time_norm)

print(f"Leyendo {INPUT_FILE}...")
with open(INPUT_FILE, "r", encoding="utf-8", errors="replace") as f:
    text = f.read()

games = split_games(text)
print(f"Partidas: {len(games)}")

games.sort(key=game_sort_key, reverse=True)  # más nuevas primero

output = "\n\n".join(games) + "\n"
TEMP_FILE = INPUT_FILE + ".tmp"
with open(TEMP_FILE, "w", encoding="utf-8") as f:
    f.write(output)
os.replace(TEMP_FILE, INPUT_FILE)

print(f"✅ Ordenado. Primera partida: {extract_tag(games[0], 'Date')} | {extract_tag(games[0], 'White')} vs {extract_tag(games[0], 'Black')}")
print(f"   Última partida:  {extract_tag(games[-1], 'Date')} | {extract_tag(games[-1], 'White')} vs {extract_tag(games[-1], 'Black')}")
print(f"Tamaño: {os.path.getsize(INPUT_FILE)/1024:.1f} KB")

