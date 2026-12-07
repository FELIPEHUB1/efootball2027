#!/data/data/com.termux/files/usr/bin/bash
# Nexilon: tema, teclas extras e comando buildapk
set -e
pkg update -y && pkg upgrade -y
pkg install -y git gh unzip curl
mkdir -p ~/.termux
cat > ~/.termux/colors.properties <<'C'
background=#0B1220
foreground=#E6EDF3
cursor=#3DFF8A
color0=#0B1220
color1=#FF6B6B
color2=#3DFF8A
color3=#FFD166
color4=#5AA9FF
color5=#C792EA
color6=#4DD8E6
color7=#E6EDF3
color8=#4B5870
color9=#FF8A8A
color10=#7CFFB2
color11=#FFE08A
color12=#8CC4FF
color13=#DDB0FF
color14=#8FEAF2
color15=#FFFFFF
C
cat > ~/.termux/termux.properties <<'C'
extra-keys = [['ESC','/','-','HOME','UP','END','PGUP'],['TAB','CTRL','ALT','LEFT','DOWN','RIGHT','PGDN']]
C
cat > $PREFIX/bin/buildapk <<'B'
#!/data/data/com.termux/files/usr/bin/bash
# Uso: buildapk "mensagem"  (dentro da pasta do projeto ligada ao GitHub)
set -e
git add -A; git commit -m "${1:-build}" || true
git push
echo "Compilando no GitHub..."; sleep 10
ID=$(gh run list -L1 --json databaseId -q '.[0].databaseId')
gh run watch "$ID" --exit-status
mkdir -p ~/storage/downloads/APKs
gh run download "$ID" -D ~/storage/downloads/APKs/$ID
echo "Pronto! APK em Downloads/APKs/$ID"
B
chmod +x $PREFIX/bin/buildapk
termux-reload-settings || true
echo "Nexilon configurado. Agora rode: gh auth login --with-token  (cole o token e Enter)"
