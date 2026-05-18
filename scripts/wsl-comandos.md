# Upload finales
wsl -e bash -c "cd /mnt/c/workspaces/projects/VoteChess && node scripts/upload-finales.js"

# Borrado de huerfanos.
wsl -e bash -c "cd /mnt/c/workspaces/projects/VoteChess && node scripts/delete-orphan-positions.js"

