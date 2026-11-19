# Grava a chave e a região do Azure Speech em .acclivitas-audio.env (raiz do repositório, ignorado pelo Git).
# A chave é digitada sem eco e nunca é impressa. Não cria contas nem recursos no Azure.
$ErrorActionPreference = 'Stop'
$root = Split-Path -Parent $PSScriptRoot
$target = Join-Path $root '.acclivitas-audio.env'

$secure = Read-Host -Prompt 'Chave do recurso Azure Speech (não aparece na tela)' -AsSecureString
$bstr = [Runtime.InteropServices.Marshal]::SecureStringToBSTR($secure)
try { $key = [Runtime.InteropServices.Marshal]::PtrToStringBSTR($bstr).Trim() }
finally { [Runtime.InteropServices.Marshal]::ZeroFreeBSTR($bstr) }
if ($key -notmatch '^[A-Za-z0-9]{16,128}$') { $key = $null; Write-Error 'Chave em formato inesperado. Nada foi gravado.' }

$region = (Read-Host -Prompt 'Região do recurso (ex.: brazilsouth)').Trim().ToLowerInvariant()
if ($region -notmatch '^[a-z0-9]{2,40}$') { $key = $null; Write-Error 'Região inválida. Nada foi gravado.' }

$content = "AZURE_SPEECH_KEY=$key`nAZURE_SPEECH_REGION=$region`n"
[System.IO.File]::WriteAllText($target, $content, (New-Object System.Text.UTF8Encoding($false)))
$key = $null; $content = $null
Write-Host "Configuração gravada em .acclivitas-audio.env (ignorado pelo Git). Inicie com: node tools/preview-audio-server.cjs"
