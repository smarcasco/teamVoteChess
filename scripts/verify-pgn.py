import re
with open(r'c:\workspaces\projects\VoteChess\app\src\main\assets\offline_games\sergioChess.pgn', 'r', encoding='utf-8') as f:
    content = f.read()

dates = re.findall(r'\[Date "([^"]+)"\]', content)
ends = re.findall(r'\[EndTime "([^"]+)"\]', content)
whites = re.findall(r'\[White "([^"]+)"\]', content)
blacks = re.findall(r'\[Black "([^"]+)"\]', content)

print(f'Total partidas: {len(dates)}')
print()
print('Primera partida:')
print(f'  Fecha: {dates[0]}  EndTime: {ends[0] if ends else "?"}  {whites[0]} vs {blacks[0]}')
print()
print('Ultima partida:')
print(f'  Fecha: {dates[-1]}  EndTime: {ends[-1] if ends else "?"}  {whites[-1]} vs {blacks[-1]}')
print()

errors = []
for i in range(1, len(dates)):
    if dates[i] < dates[i-1]:
        errors.append(f'Partida {i+1}: {dates[i-1]} -> {dates[i]} (ordenacion rota)')
if not errors:
    print('OK: Todas las partidas estan ordenadas por fecha (antiguas a recientes)')
else:
    for e in errors[:5]:
        print('ERROR:', e)

