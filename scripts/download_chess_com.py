import requests
import time
import sys
import os

USERNAME = "tecnorap"
OUTPUT_FILE = r"C:\workspaces\projects\VoteChess\app\src\main\assets\offline_games\sergioChess.pgn"
TEMP_FILE = r"C:\workspaces\projects\VoteChess\scripts\tecnorap_new.pgn"

headers = {"User-Agent": "VoteChess/1.0 contact@sergiomc.org"}

print(f"Obteniendo archivos de {USERNAME}...")
resp = requests.get(f"https://api.chess.com/pub/player/{USERNAME}/games/archives", headers=headers)
archives = resp.json().get("archives", [])
print(f"Total de meses: {len(archives)}")

all_pgns = []
for i, url in enumerate(archives):
    pgn_url = url + "/pgn"
    print(f"[{i+1}/{len(archives)}] {url.split('/')[-2]}/{url.split('/')[-1]}...", end=" ")
    try:
        r = requests.get(pgn_url, headers=headers, timeout=30)
        if r.status_code == 200 and r.text.strip():
            all_pgns.append(r.text.strip())
            print(f"OK ({len(r.text)} bytes)")
        else:
            print(f"SKIP (status {r.status_code})")
    except Exception as e:
        print(f"ERROR: {e}")
    time.sleep(0.2)

new_content = "\n\n".join(all_pgns)
print(f"\nTotal partidas descargadas: {new_content.count('[Event ')}")

# Guardar temporalmente
with open(TEMP_FILE, "w", encoding="utf-8") as f:
    f.write(new_content)
print(f"Guardado temporal en: {TEMP_FILE}")

# Leer contenido actual del sergioChess.pgn
with open(OUTPUT_FILE, "r", encoding="utf-8", errors="replace") as f:
    existing = f.read().strip()

existing_count = existing.count('[Event ')
print(f"Partidas existentes en sergioChess.pgn: {existing_count}")

# Combinar: existentes + nuevas
combined = existing + "\n\n" + new_content
with open(OUTPUT_FILE, "w", encoding="utf-8") as f:
    f.write(combined)

total = combined.count('[Event ')
print(f"✅ Listo! sergioChess.pgn ahora tiene {total} partidas ({existing_count} anteriores + {total - existing_count} nuevas/duplicadas)")
print(f"Tamaño: {os.path.getsize(OUTPUT_FILE) / 1024:.1f} KB")

