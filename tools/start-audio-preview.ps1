# Inicia o serviço local de áudio da prévia, espera responder e abre a prévia no navegador padrão.
# Equivalente manual: node tools/preview-audio-server.cjs  →  http://127.0.0.1:8787/previews/welcome-motion-prototype.html
param([ValidateRange(1, 65535)][int]$Port = 8787)
$ErrorActionPreference = 'Stop'
$root = Split-Path -Parent $PSScriptRoot
$node = (Get-Command node -ErrorAction SilentlyContinue).Source
if (-not $node) { Write-Error 'Node.js não encontrado. Instale o Node 22 ou rode: node tools/preview-audio-server.cjs'; exit 1 }

$server = Start-Process -FilePath $node -ArgumentList @('tools/preview-audio-server.cjs', '--port', "$Port") -WorkingDirectory $root -NoNewWindow -PassThru
$base = "http://127.0.0.1:$Port"
$ready = $false
for ($i = 0; $i -lt 30 -and -not $server.HasExited; $i++) {
  try { $status = Invoke-RestMethod -Uri "$base/api/audio/status" -TimeoutSec 2; if ($status.provider -eq 'azure') { $ready = $true; break } } catch { Start-Sleep -Milliseconds 500 }
}
if (-not $ready) {
  if (-not $server.HasExited) { Stop-Process -Id $server.Id }
  Write-Error "O serviço não respondeu em $base. Rode manualmente: node tools/preview-audio-server.cjs --port $Port"
  exit 1
}
if (-not $status.configured) { Write-Host 'Voz neural não configurada: frases já geradas tocam do cache; as demais usam a voz do navegador. Veja docs/audio-da-previa.md.' }
Start-Process "$base/previews/welcome-motion-prototype.html"
Write-Host "Prévia aberta em $base. Ctrl+C encerra o serviço."
Wait-Process -Id $server.Id
