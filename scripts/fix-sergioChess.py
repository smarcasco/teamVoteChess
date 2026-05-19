#!/usr/bin/env python3
"""
Script para detectar y eliminar partidas duplicadas en sergioChess.pgn
y ordenarlas de más antigua a más reciente por fecha y hora.
"""

import re
import sys
from datetime import datetime

PGN_PATH = r"c:\workspaces\projects\VoteChess\app\src\main\assets\offline_games\sergioChess.pgn"

def parse_pgn_games(content):
    """Parse all PGN games from content, returning list of (headers_dict, moves_text, raw_text)."""
    games = []
    # Split by game boundaries: lines starting with [Event
    # A game starts at [Event and ends before the next [Event or end of file
    # We split on blank lines followed by [Event

    # Find all game start positions
    game_pattern = re.compile(r'(\[Event\s+"[^"]*"\].*?)(?=\[Event\s+"[^"]*"\]|\Z)', re.DOTALL)
    matches = list(game_pattern.finditer(content))

    for match in matches:
        raw = match.group(1).strip()
        if not raw:
            continue

        # Parse headers
        headers = {}
        header_pattern = re.compile(r'\[(\w+)\s+"([^"]*)"\]')
        for h in header_pattern.finditer(raw):
            headers[h.group(1)] = h.group(2)

        # Extract moves (everything after last header line)
        lines = raw.split('\n')
        moves_lines = []
        in_moves = False
        for line in lines:
            if in_moves:
                moves_lines.append(line)
            elif not line.strip().startswith('[') and line.strip():
                in_moves = True
                moves_lines.append(line)

        moves_text = '\n'.join(moves_lines).strip()

        games.append({
            'headers': headers,
            'moves': moves_text,
            'raw': raw,
        })

    return games

def game_key(game):
    """Unique key for identifying a game (to detect duplicates)."""
    h = game['headers']
    date = h.get('Date', '')
    white = h.get('White', '')
    black = h.get('Black', '')
    end_time = h.get('EndTime', '')
    result = h.get('Result', '')
    # Use EndTime as primary differentiator, fall back to first move if no EndTime
    return (date, white.lower(), black.lower(), end_time, result)

def game_sort_key(game):
    """Sort key: date + end time."""
    h = game['headers']
    date_str = h.get('Date', '0000.00.00')
    end_time_str = h.get('EndTime', '00:00:00 GMT+0000')

    try:
        date_part = datetime.strptime(date_str, '%Y.%m.%d')
    except:
        date_part = datetime.min

    # Parse end time (format: "HH:MM:SS GMT+0000")
    time_match = re.match(r'(\d+):(\d+):(\d+)', end_time_str)
    if time_match:
        h_val = int(time_match.group(1))
        m_val = int(time_match.group(2))
        s_val = int(time_match.group(3))
        seconds = h_val * 3600 + m_val * 60 + s_val
    else:
        seconds = 0

    return (date_part, seconds)

def game_quality(game):
    """Higher = better quality (prefer version with clock annotations)."""
    raw = game['raw']
    clk_count = raw.count('[%clk')
    return clk_count

def format_game(game):
    """Format a game back to PGN string."""
    h = game['headers']
    lines = []

    # Standard header order
    header_keys = ['Event', 'Site', 'Date', 'Round', 'White', 'Black', 'Result',
                   'Variant', 'SetUp', 'FEN', 'WhiteElo', 'BlackElo', 'TimeControl',
                   'EndTime', 'Termination']

    for key in header_keys:
        if key in h:
            lines.append(f'[{key} "{h[key]}"]')

    # Add any extra headers not in standard list
    for key, val in h.items():
        if key not in header_keys:
            lines.append(f'[{key} "{val}"]')

    lines.append('')  # blank line before moves

    if game['moves']:
        lines.append(game['moves'])

    return '\n'.join(lines)

def main():
    print(f"Leyendo {PGN_PATH}...")
    with open(PGN_PATH, 'r', encoding='utf-8') as f:
        content = f.read()

    print("Parseando partidas...")
    games = parse_pgn_games(content)
    print(f"Total partidas encontradas: {len(games)}")

    # Deduplicate: keep the best quality version for each key
    seen = {}
    for game in games:
        key = game_key(game)
        if key not in seen:
            seen[key] = game
        else:
            # Keep higher quality (more clock annotations)
            current_quality = game_quality(seen[key])
            new_quality = game_quality(game)
            if new_quality > current_quality:
                seen[key] = game

    unique_games = list(seen.values())
    duplicates_removed = len(games) - len(unique_games)
    print(f"Partidas duplicadas eliminadas: {duplicates_removed}")
    print(f"Partidas únicas: {len(unique_games)}")

    # Sort by date + end time (oldest first)
    unique_games.sort(key=game_sort_key)

    # Show summary
    print("\nResumen por fecha:")
    date_counts = {}
    for g in unique_games:
        d = g['headers'].get('Date', 'unknown')
        date_counts[d] = date_counts.get(d, 0) + 1
    for d in sorted(date_counts.keys()):
        print(f"  {d}: {date_counts[d]} partida(s)")

    # Write output
    output_parts = []
    for game in unique_games:
        output_parts.append(format_game(game))

    output = '\n\n'.join(output_parts) + '\n'

    # Backup original
    backup_path = PGN_PATH + '.bak'
    print(f"\nCreando backup en {backup_path}...")
    with open(backup_path, 'w', encoding='utf-8') as f:
        f.write(content)

    print(f"Escribiendo {PGN_PATH} con {len(unique_games)} partidas ordenadas...")
    with open(PGN_PATH, 'w', encoding='utf-8') as f:
        f.write(output)

    print("¡Listo!")

if __name__ == '__main__':
    main()

