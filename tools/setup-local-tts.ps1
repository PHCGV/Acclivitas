<#
.SYNOPSIS
  Instala a voz neural LOCAL da prévia Acclivitas (Piper 1.8.0 + 5 vozes aprovadas) numa pasta privada deste repositório.

.DESCRIPTION
  Rode numa sessão normal do Windows (usuário comum, sem administrador):
      powershell -NoProfile -File tools\setup-local-tts.ps1 -PlanOnly   # só mostra o plano
      powershell -NoProfile -File tools\setup-local-tts.ps1             # instala

  Tudo fica em <repo>\.acclivitas-tts-local\ (ignorado pelo Git). Não altera PATH, não instala o launcher "py",
  não pede chave/conta/cobrança e não mexe em Python de outros projetos.
  Rede SÓ nesta instalação: python.org (instalador oficial, assinatura Authenticode da PSF conferida antes de executar),
  PyPI (piper-tts==1.8.0 e onnxruntime==1.31.1, somente wheels) e Hugging Face (rhasspy/piper-voices, numa revisão única).
  Download total aproximado: algumas centenas de MB. Depois disso a geração de áudio é offline (CPU local).
  A configuração ativa (.acclivitas-local-tts.json na raiz) só é gravada no FIM, depois de tudo verificado;
  qualquer erro deixa a configuração anterior intacta. Instalações anteriores não são apagadas.
  Licenças: o motor Piper é GPL-3.0 (ferramenta separada); cada voz tem a sua licença no MODEL_CARD copiado junto.
  Este script não é parecer jurídico. Veja docs/vozes-locais.md.
#>
[CmdletBinding()]
param([switch]$PlanOnly)

Set-StrictMode -Version 3
$ErrorActionPreference = 'Stop'
$ProgressPreference = 'SilentlyContinue'   # a barra de progresso do Windows PowerShell 5.1 deixa downloads muito lentos

# ---------- versões e fontes fixas ----------
$PythonVersion   = '3.14.10'
$PythonUrl       = "https://www.python.org/ftp/python/$PythonVersion/python-$PythonVersion-amd64.exe"
$PythonSigner    = 'O=Python Software Foundation'
$PiperVersion    = '1.8.0'
$OnnxVersion     = '1.31.1'
$HfRepo          = 'rhasspy/piper-voices'
$HfBase          = 'https://huggingface.co'

# Vozes aprovadas (todas "medium"). Marcas exigidas no MODEL_CARD da revisão baixada; qualquer divergência aborta.
$Voices = @(
  @{ Lang = 'en'; Id = 'en_US-ljspeech-medium'; Dir = 'en/en_US/ljspeech/medium'; Locale = 'en_US'; Dataset = 'ljspeech'; License = 'public domain'
     LicenseRe = 'public[\s-]+domain'; ChainRe = '(?im)^\s*Trained\s+from\s+scratch\.?\s*$'; Chain = 'treinada do zero (from scratch)' },
  @{ Lang = 'es'; Id = 'es_ES-davefx-medium'; Dir = 'es/es_ES/davefx/medium'; Locale = 'es_ES'; Dataset = 'davefx'; License = 'CC0'
     LicenseRe = 'CC[\s-]*0|publicdomain/zero'; ChainRe = '(?im)^\s*Fine[- ]?tuned\s+from[^\r\n]*\brdh\b[^\r\n]*$'; Chain = 'base rdh' },
  @{ Lang = 'fr'; Id = 'fr_FR-siwis-medium'; Dir = 'fr/fr_FR/siwis/medium'; Locale = 'fr_FR'; Dataset = 'siwis'; License = 'CC BY 4.0'
     LicenseRe = 'CC[\s-]*BY[\s-]*4\.0|licenses/by/4\.0'; ChainRe = '(?im)^\s*Fine[- ]?tuned\s+from[^\r\n]*\bhifi_tts_92\b[^\r\n]*$'; Chain = 'base hifi_tts_92 (CC BY 4.0)' },
  @{ Lang = 'it'; Id = 'it_IT-serena-medium'; Dir = 'it/it_IT/serena/medium'; Locale = 'it_IT'; Dataset = 'serena'; License = 'CC BY 4.0'
     LicenseRe = 'CC[\s-]*BY[\s-]*4\.0|licenses/by/4\.0'; ChainRe = '(?im)^\s*Trained\s+from\s+scratch\.?\s*$'; Chain = 'treinada do zero (from scratch)' },
  @{ Lang = 'de'; Id = 'de_DE-thorsten-medium'; Dir = 'de/de_DE/thorsten/medium'; Locale = 'de_DE'; Dataset = 'thorsten'; License = 'CC0'
     LicenseRe = 'CC[\s-]*0|publicdomain/zero'; ChainRe = '(?im)^\s*Fine[- ]?tuned\s+from[^\r\n]*\brdh\b[^\r\n]*$'; Chain = 'base rdh' }
)
$ForbiddenRe = 'lessac|paola|riccardo'   # vozes/bases não aprovadas para o produto

# ---------- raiz validada ----------
$Root = [IO.Path]::GetFullPath((Join-Path $PSScriptRoot '..'))
if (-not (Test-Path -LiteralPath (Join-Path $Root 'tools\preview-audio-server.cjs') -PathType Leaf) -or
    -not (Test-Path -LiteralPath (Join-Path $Root 'design\acclivitas') -PathType Container)) {
  throw "Raiz do repositório Acclivitas não reconhecida: $Root"
}
$Install    = Join-Path $Root '.acclivitas-tts-local'
$PyDir      = Join-Path $Install 'python'
$PyExe      = Join-Path $PyDir 'python.exe'
$Downloads  = Join-Path $Install 'downloads'
$Reports    = Join-Path $Install 'reports'
$ConfigFile = Join-Path $Root '.acclivitas-local-tts.json'

function Assert-Inside([string]$Path) {
  $full = [IO.Path]::GetFullPath($Path)
  if (-not $full.StartsWith($Install + '\', [StringComparison]::OrdinalIgnoreCase)) { throw "Caminho fora da pasta privada: $full" }
  $check = $full
  while ($check -and $check.Length -ge $Install.Length) {
    if (Test-Path -LiteralPath $check) {
      if ((Get-Item -LiteralPath $check -Force).Attributes -band [IO.FileAttributes]::ReparsePoint) { throw "Link/juncao nao permitido na instalacao: $check" }
    }
    $check = [IO.Path]::GetDirectoryName($check)
  }
  return $full
}
function Get-Sha256([string]$Path) { (Get-FileHash -LiteralPath $Path -Algorithm SHA256).Hash.ToLowerInvariant() }
# Hash de objeto Git (blob) para arquivos pequenos fora do LFS: sha1("blob <tamanho>\0" + conteúdo).
function Get-GitBlobSha1([string]$Path) {
  $bytes = [IO.File]::ReadAllBytes($Path)
  $header = [Text.Encoding]::ASCII.GetBytes("blob $($bytes.Length)`0")
  $sha = [Security.Cryptography.SHA1]::Create()
  try {
    [void]$sha.TransformBlock($header, 0, $header.Length, $header, 0)
    [void]$sha.TransformFinalBlock($bytes, 0, $bytes.Length)
    return (($sha.Hash | ForEach-Object { $_.ToString('x2') }) -join '')
  } finally { $sha.Dispose() }
}
function Get-Field($Object, [string]$Name) {
  if ($null -eq $Object) { return $null }
  $p = $Object.PSObject.Properties[$Name]
  if ($null -eq $p) { return $null } else { return $p.Value }
}
# Download para <destino>.part dentro da pasta privada; só vira arquivo final se o tamanho bater.
function Save-Url([string]$Url, [string]$Dest, [long]$ExpectedSize = -1) {
  $Dest = Assert-Inside $Dest
  $part = "$Dest.part"
  if (Test-Path -LiteralPath $part) { Remove-Item -LiteralPath $part -Force }
  Invoke-WebRequest -Uri $Url -OutFile $part -UseBasicParsing -MaximumRedirection 10
  $size = (Get-Item -LiteralPath $part).Length
  if ($ExpectedSize -ge 0 -and $size -ne $ExpectedSize) { Remove-Item -LiteralPath $part -Force; throw "Tamanho inesperado em $Url ($size bytes, esperado $ExpectedSize)." }
  [void](Assert-Inside $part)
  Move-Item -LiteralPath $part -Destination (Assert-Inside $Dest)
}
function Write-Utf8([string]$Path, [string]$Text) { [IO.File]::WriteAllText($Path, $Text, (New-Object Text.UTF8Encoding $false)) }
# Windows CRT: cada argumento fica entre aspas; barras antes de aspas e no fim
# precisam ser duplicadas. Nao passa pelo binder nativo do PowerShell 5.1.
function ConvertTo-NativeArgument([string]$Value) {
  if ($Value.IndexOf([char]0) -ge 0) { throw 'Argumento nativo contem NUL.' }
  $escaped = [regex]::Replace($Value, '(\\*)"', '$1$1\"')
  $escaped = [regex]::Replace($escaped, '(\\+)\z', '$1$1')
  return '"' + $escaped + '"'
}
function Invoke-Py([string[]]$Arguments) {
  $info = New-Object Diagnostics.ProcessStartInfo
  $info.FileName = $PyExe
  $info.Arguments = (($Arguments | ForEach-Object { ConvertTo-NativeArgument $_ }) -join ' ')
  $info.UseShellExecute = $false
  $info.CreateNoWindow = $true
  $info.RedirectStandardOutput = $true
  $info.RedirectStandardError = $true
  $info.StandardOutputEncoding = New-Object Text.UTF8Encoding $false
  $info.StandardErrorEncoding = New-Object Text.UTF8Encoding $false
  $info.EnvironmentVariables['PYTHONUTF8'] = '1'
  $info.EnvironmentVariables['PYTHONIOENCODING'] = 'utf-8'
  $proc = New-Object Diagnostics.Process
  $proc.StartInfo = $info
  try {
    [void]$proc.Start()
    # Drena ambos os pipes antes de esperar para nao bloquear pip/probes.
    $stdoutTask = $proc.StandardOutput.ReadToEndAsync()
    $stderrTask = $proc.StandardError.ReadToEndAsync()
    $proc.WaitForExit()
    $stdout = $stdoutTask.GetAwaiter().GetResult()
    $stderr = $stderrTask.GetAwaiter().GetResult()
    if ($proc.ExitCode -ne 0) { throw "Python falhou ($($proc.ExitCode)): $stderr" }
    if ($stderr) { [Console]::Error.Write($stderr) }
    # Preserva o contrato anterior: uma string por linha para probe/freeze.
    if ($stdout.Length -gt 0) { return ($stdout -replace '\r?\n\z', '') -split '\r?\n' }
  } finally { $proc.Dispose() }
}

Write-Host "Acclivitas - voz neural local (Piper $PiperVersion)"
Write-Host "Pasta privada: $Install"
Write-Host "Vozes: $(($Voices | ForEach-Object { $_.Id }) -join ', ')"
Write-Host 'Download aproximado: algumas centenas de MB (Python, runtime ONNX e 5 modelos). Sem administrador, sem PATH, sem chaves.'
if ($PlanOnly) {
  Write-Host "Plano: 1) Python $PythonVersion por usuário em $PyDir (instalador oficial, assinatura PSF conferida)"
  Write-Host "       2) pip: piper-tts==$PiperVersion onnxruntime==$OnnxVersion (--only-binary=:all:) só nesse Python"
  Write-Host "       3) $HfRepo numa revisão única (commit SHA), MODEL_CARD conferido antes dos pesos, SHA-256 do LFS conferido"
  Write-Host "       4) grava $ConfigFile só no fim"
  return
}

[Net.ServicePointManager]::SecurityProtocol = [Net.ServicePointManager]::SecurityProtocol -bor [Net.SecurityProtocolType]::Tls12
[void](Assert-Inside (Join-Path $Install 'probe'))
foreach ($d in @($Install, $Downloads, $Reports, (Join-Path $Install 'tmp'), (Join-Path $Install 'voices'))) { [void](New-Item -ItemType Directory -Force -Path $d) }
# Arquivo Python evita o quoting ambiguo de -c/aspas no Windows PowerShell 5.1.
$helper = Assert-Inside (Join-Path $Install 'setup-helper.py')
Write-Utf8 $helper @'
import sys, struct, pathlib, shutil
if sys.argv[1] == 'version':
    print('%d.%d.%d-%d' % (sys.version_info[:3] + (struct.calcsize('P') * 8,)))
elif sys.argv[1] == 'probe':
    import piper, onnxruntime, importlib.metadata as m
    print(m.version('piper-tts'))
    print(m.version('onnxruntime'))
elif sys.argv[1] == 'licenses':
    import importlib.metadata as m
    d = m.distribution('piper-tts')
    files = [f for f in d.files if 'license' in f.name.lower() or 'copying' in f.name.lower()]
    assert files, 'Wheel sem licenca do motor'
    for f in files:
        shutil.copyfile(d.locate_file(f), pathlib.Path(sys.argv[2]) / f.name)
else:
    raise ValueError('unknown setup operation')
'@

# ---------- 1) Python privado ----------
function Get-PyVersion {
  if (Test-Path -LiteralPath $PyExe -PathType Leaf) {
    $version = Invoke-Py @('-I', $helper, 'version')
    return $version
  }
  return $null
}
$current = Get-PyVersion
if ($current) {
  if ($current -notmatch '^3\.14\.\d+-64$') { throw "Já existe $PyExe com versão $current; não será alterado. Remova/renomeie essa pasta manualmente se quiser reinstalar." }
  Write-Host "Python privado já presente: $current"
} else {
  if (Test-Path -LiteralPath $PyDir) { throw "$PyDir existe mas não contém python.exe utilizável; nada foi apagado. Revise a pasta manualmente." }
  # Um Python compativel existente so e usado para criar venv; nunca recebe pip install.
  foreach ($regKey in @('HKCU:\Software\Python\PythonCore\3.14\InstallPath', 'HKLM:\Software\Python\PythonCore\3.14\InstallPath')) {
    $reg = Get-ItemProperty -Path $regKey -ErrorAction SilentlyContinue
    if ($reg) {
      $candidate = Get-Field $reg 'ExecutablePath'
      if (-not $candidate) { $candidate = Join-Path ([string](Get-Field $reg '(default)')) 'python.exe' }
      $PyExe = [string]$candidate
      $current = Get-PyVersion
      if ($current -notmatch '^3\.14\.\d+-64$') { throw 'Python 3.14 registrado nao e compativel; nenhuma instalacao foi alterada.' }
      break
    }
  }
  if (-not $current) {
  $exe = Join-Path $Downloads "python-$PythonVersion-amd64.exe"
  Write-Host "Baixando $PythonUrl"
  if (Test-Path -LiteralPath $exe) { Remove-Item -LiteralPath (Assert-Inside $exe) -Force }
  Save-Url $PythonUrl $exe
  $sig = Get-AuthenticodeSignature -LiteralPath $exe
  if ($sig.Status -ne 'Valid' -or $null -eq $sig.SignerCertificate -or $sig.SignerCertificate.Subject -notmatch [regex]::Escape($PythonSigner)) {
    throw "Assinatura do instalador do Python inválida ou de outro emissor ($($sig.Status)); nada foi executado."
  }
  Write-Host "Assinatura válida: $($sig.SignerCertificate.Subject)"
  $log = Join-Path $Reports 'python-install.log'
  $installerArgs = "/quiet InstallAllUsers=0 `"TargetDir=$PyDir`" PrependPath=0 Include_launcher=0 InstallLauncherAllUsers=0 Include_pip=1 Include_test=0 Include_doc=0 Include_tcltk=0 Shortcuts=0 AssociateFiles=0 /log `"$log`""
  $proc = Start-Process -FilePath $exe -ArgumentList $installerArgs -WindowStyle Hidden -Wait -PassThru
  if ($proc.ExitCode -ne 0) { throw "Instalador do Python terminou com código $($proc.ExitCode). Log: $log" }
  $current = Get-PyVersion
  if ($current -ne "$PythonVersion-64") { throw "Python instalado com versão inesperada: $current" }
  }
}

# ---------- 2) Piper + ONNX Runtime só neste Python ----------
$pythonActualVersion = $current
$runId = [Guid]::NewGuid().ToString('N')
$runtimeDir = Assert-Inside (Join-Path $Install "runtime-$runId")
Invoke-Py @('-I', '-m', 'venv', $runtimeDir) | Out-Host
$PyExe = Join-Path $runtimeDir 'Scripts\python.exe'
$report = Join-Path $Reports "pip-install-$runId.json"
Invoke-Py @('-I', '-m', 'pip', 'install', '--isolated', '--disable-pip-version-check', '--no-input', '--no-warn-script-location',
  '--only-binary=:all:', '--report', $report, "piper-tts==$PiperVersion", "onnxruntime==$OnnxVersion") | Out-Host
$versions = @(Invoke-Py @('-I', $helper, 'probe'))
if ($versions.Count -ne 2) { throw 'Probe do runtime nao devolveu duas versoes.' }
if ($versions[0] -ne $PiperVersion -or $versions[1] -ne $OnnxVersion) { throw "Versões instaladas inesperadas: $($versions -join ', ')" }
Invoke-Py @('-I', '-m', 'piper', '--help') | Out-Null
Write-Utf8 (Join-Path $Reports "pip-freeze-$runId.txt") ((Invoke-Py @('-I', '-m', 'pip', 'freeze', '--all', '--isolated')) -join "`n")
Write-Utf8 (Join-Path (Split-Path $PyExe) 'acclivitas-runtime.json') (@{ pythonPath = $PyExe; piper = $PiperVersion; onnxruntime = $OnnxVersion } | ConvertTo-Json)
Write-Host "piper-tts $PiperVersion e onnxruntime $OnnxVersion instalados em $runtimeDir"

# ---------- 3) Vozes numa revisão única do Hugging Face ----------
$meta = Invoke-RestMethod -Uri "$HfBase/api/models/$HfRepo" -UseBasicParsing
$revision = [string](Get-Field $meta 'sha')
if ($revision -notmatch '^[0-9a-f]{40}$') { throw 'A API do Hugging Face não devolveu um commit SHA válido; nada foi baixado.' }
Write-Host "Revisão $HfRepo@$revision"

$stamp = $runId
$staging = Assert-Inside (Join-Path $Install "staging-$stamp")
$final = Join-Path $Install "voices\$revision"
if (Test-Path -LiteralPath $final) { $final = "$final-$stamp" }
$final = Assert-Inside $final
[void](New-Item -ItemType Directory -Path $staging)
$active = [ordered]@{}
try {
  $baseCards = @(
    @{ Lang = 'base-rdh'; Id = 'nl_BE-rdh-medium'; Dir = 'nl/nl_BE/rdh/medium'; License = 'CC0'; LicenseRe = 'CC[\s-]*0|publicdomain/zero'; ChainRe = '(?im)^\s*Trained\s+from\s+scratch\.?\s*$'; Chain = 'from scratch'; CardOnly = $true },
    @{ Lang = 'base-hifi'; Id = 'en_US-hifi_tts_92-medium'; Dir = 'en/en_US/hifi_tts_92/medium'; License = 'CC BY 4.0'; LicenseRe = 'CC[\s-]*BY[\s-]*4\.0|licenses/by/4\.0'; ChainRe = '(?im)^\s*Trained\s+from\s+scratch\.?\s*$'; Chain = 'from scratch'; CardOnly = $true }
  )
  foreach ($v in @($Voices) + @($baseCards)) {
    $dir = Join-Path $staging $v.Lang
    [void](New-Item -ItemType Directory -Path $dir)
    $tree = @(Invoke-RestMethod -Uri "$HfBase/api/models/$HfRepo/tree/$revision/$($v.Dir)" -UseBasicParsing)
    $files = @{}
    foreach ($e in $tree) {
      if ((Get-Field $e 'type') -eq 'file') {
        $entryPath = [string](Get-Field $e 'path')
        if ($files.ContainsKey($entryPath)) { throw "Metadados duplicados para $entryPath." }
        $files[$entryPath] = $e
      }
    }
    $names = @('MODEL_CARD', "$($v.Id).onnx.json", "$($v.Id).onnx")   # pequenos primeiro: o cartão é validado antes do peso
    if ($v.ContainsKey('CardOnly')) { $names = @('MODEL_CARD') }
    $hashes = @{}
    foreach ($name in $names) {
      $entry = $files["$($v.Dir)/$name"]
      if ($null -eq $entry) { throw "Arquivo ausente na revisão: $($v.Dir)/$name" }
      $lfs = Get-Field $entry 'lfs'
      $dest = Join-Path $dir $name
      if ($lfs) {
        $oid = Get-Field $lfs 'oid'; $sha256 = Get-Field $lfs 'sha256'
        if ($oid -and $sha256 -and $oid -ne $sha256) { throw "Hashes LFS ambiguos para $name." }
        $want = [string]$oid; if (-not $want) { $want = [string]$sha256 }
        $rawSize = Get-Field $lfs 'size'; if ($null -eq $rawSize) { throw "Tamanho LFS ausente para $name." }
        $size = [long]$rawSize
        if ($want -notmatch '^[0-9a-f]{64}$' -or $size -le 0) { throw "Metadados LFS ambíguos para $name; nada ativado." }
        Save-Url "$HfBase/$HfRepo/resolve/$revision/$($v.Dir)/$name" $dest $size
        $got = Get-Sha256 $dest
        if ($got -ne $want) { throw "SHA-256 divergente em $name." }
      } else {
        if ($name -like '*.onnx') { throw "O modelo $name não veio com metadados LFS (SHA-256); nada ativado." }
        $want = [string](Get-Field $entry 'oid'); $rawSize = Get-Field $entry 'size'
        if ($null -eq $rawSize) { throw "Tamanho ausente para $name." }
        $size = [long]$rawSize
        if ($want -notmatch '^[0-9a-f]{40}$') { throw "Metadados ambíguos para $name; nada ativado." }
        Save-Url "$HfBase/$HfRepo/resolve/$revision/$($v.Dir)/$name" $dest $size
        if ((Get-GitBlobSha1 $dest) -ne $want) { throw "Hash Git divergente em $name." }
      }
      $hashes[$name] = Get-Sha256 $dest
      if ($name -eq 'MODEL_CARD') {
        $card = [IO.File]::ReadAllText($dest)
        if ($card -match $ForbiddenRe) { throw "MODEL_CARD de $($v.Id) cita voz/base não aprovada ($ForbiddenRe)." }
        $datasetSection = [regex]::Match($card, '(?ims)^##\s+Dataset\s*\r?\n(.*?)(?=^##\s|\z)').Groups[1].Value
        $trainingSection = [regex]::Match($card, '(?ims)^##\s+Training\s*\r?\n(.*?)(?=^##\s|\z)').Groups[1].Value
        if ($datasetSection -notmatch "(?im)^\s*\*?\s*License:[^\r\n]*($($v.LicenseRe))" -or $datasetSection -match 'BY.NC|BY.SA|non.commercial') { throw "MODEL_CARD de $($v.Id) não confirma a licença esperada ($($v.License))." }
        if ($trainingSection -notmatch $v.ChainRe -or $trainingSection -match 'ryan|non.commercial|BY.NC|BY.SA') { throw "MODEL_CARD de $($v.Id) não confirma a cadeia esperada ($($v.Chain))." }
      } elseif ($name -like '*.onnx.json') {
        $cfg = Get-Content -LiteralPath $dest -Raw -Encoding UTF8 | ConvertFrom-Json
        $code = Get-Field (Get-Field $cfg 'language') 'code'; $dataset = Get-Field $cfg 'dataset'
        if (-not $code -or $code -ne $v.Locale) { throw "Config de $($v.Id) declara idioma $code." }
        if ($dataset -and $dataset -ne $v.Dataset) { throw "Config de $($v.Id) declara dataset $dataset." }
      }
    }
    if ($v.ContainsKey('CardOnly')) { $active[$v.Lang] = @{ cardSha256 = $hashes['MODEL_CARD']; source = "$HfBase/$HfRepo/tree/$revision/$($v.Dir)" }; continue }
    $active[$v.Lang] = @{ id = $v.Id; license = $v.License; chain = $v.Chain; sha256 = $hashes["$($v.Id).onnx"]
      configSha256 = $hashes["$($v.Id).onnx.json"]; cardSha256 = $hashes['MODEL_CARD']; revision = $revision; source = "$HfBase/$HfRepo/tree/$revision/$($v.Dir)" }
    Write-Host "OK $($v.Id) ($($v.License); $($v.Chain))"
  }
  $attrib = @("Vozes Piper instaladas para a prévia Acclivitas. Fonte: $HfBase/$HfRepo (revisão $revision).",
    'Motor: Piper (OHF-Voice/piper1-gpl) GPL-3.0, executado como ferramenta separada. Cada pasta mantém o MODEL_CARD original.', '')
  foreach ($v in $Voices) { $attrib += "$($v.Lang): $($v.Id) - licença $($v.License); $($v.Chain); MODEL_CARD em $($v.Lang)\MODEL_CARD" }
  $attrib += @('SIWIS: corpus frances SIWIS/Idiap; fonte e creditos completos em fr/MODEL_CARD.',
    'Hi-Fi TTS: NVIDIA, Hi-Fi Multi-Speaker English TTS Dataset (OpenSLR 109), leitor 92 Cori Samuel. CC BY 4.0. https://www.openslr.org/109/',
    'Serena: committa/serena-synthetic-it-27h. CC BY 4.0. https://huggingface.co/datasets/committa/serena-synthetic-it-27h',
    'Modelos e cartoes copiados sem alteracoes; WAVs sao sintese gerada por IA. Nao implica endosso dos autores.',
    'Bases: base-rdh/MODEL_CARD e base-hifi/MODEL_CARD. Conservar cartoes, licencas e este aviso com os arquivos e audios distribuidos.')
  Write-Utf8 (Join-Path $staging 'ATTRIBUTIONS.txt') ($attrib -join "`r`n")
  $legal = Join-Path $staging 'licenses'; [void](New-Item -ItemType Directory -Path $legal)
  Save-Url 'https://creativecommons.org/licenses/by/4.0/legalcode.txt' (Join-Path $legal 'CC-BY-4.0.txt')
  Save-Url 'https://creativecommons.org/publicdomain/zero/1.0/legalcode.txt' (Join-Path $legal 'CC0-1.0.txt')
  # Conserva a licenca do motor instalada no wheel e referencia a fonte da versao exata.
  Invoke-Py @('-I', $helper, 'licenses', $legal) | Out-Null
  Write-Utf8 (Join-Path $legal 'SOURCES.txt') "Engine GPL-3.0-or-later: https://github.com/OHF-Voice/piper1-gpl/tree/v$PiperVersion`nSource archive: https://github.com/OHF-Voice/piper1-gpl/archive/refs/tags/v$PiperVersion.tar.gz`nVoices: $HfBase/$HfRepo/tree/$revision`n"
  $legalHashes = [ordered]@{}
  Get-ChildItem -LiteralPath $legal -File | ForEach-Object { $legalHashes[$_.Name] = Get-Sha256 $_.FullName }
  Write-Utf8 (Join-Path $staging 'PROVENANCE.json') (@{ revision = $revision; entries = $active; licenses = $legalHashes } | ConvertTo-Json -Depth 7)
  [void](Assert-Inside $staging)
  Move-Item -LiteralPath $staging -Destination (Assert-Inside $final)
} catch {
  if (Test-Path -LiteralPath $staging) { Remove-Item -LiteralPath (Assert-Inside $staging) -Recurse -Force }
  throw
}

# ---------- 4) Configuração ativa (só agora) ----------
$voicesCfg = [ordered]@{}
foreach ($v in $Voices) {
  $a = $active[$v.Lang]; $dir = Join-Path $final $v.Lang
  $voicesCfg[$v.Lang] = [ordered]@{ id = $a.id; modelPath = (Join-Path $dir "$($v.Id).onnx"); configPath = (Join-Path $dir "$($v.Id).onnx.json")
    cardPath = (Join-Path $dir 'MODEL_CARD'); sha256 = $a.sha256; configSha256 = $a.configSha256; cardSha256 = $a.cardSha256
    revision = $a.revision; license = $a.license; chain = $a.chain; source = $a.source }
}
$config = [ordered]@{ v = 1; engine = 'piper'; pythonPath = $PyExe; runtimeVersion = $PiperVersion; onnxruntimeVersion = $OnnxVersion
  pythonVersion = $pythonActualVersion; revision = $revision; installedAt = (Get-Date).ToUniversalTime().ToString('o'); voices = $voicesCfg }
$part = Assert-Inside (Join-Path $Install "config-$runId.json.part")
Write-Utf8 $part ($config | ConvertTo-Json -Depth 6)
if ((Test-Path -LiteralPath $ConfigFile) -and ((Get-Item -LiteralPath $ConfigFile -Force).Attributes -band [IO.FileAttributes]::ReparsePoint)) { throw 'Configuracao ativa e um link; nada foi substituido.' }
if (Test-Path -LiteralPath $ConfigFile) { [IO.File]::Replace($part, $ConfigFile, $null) } else { [IO.File]::Move($part, $ConfigFile) }
Write-Host "Configuração ativa gravada: $ConfigFile"
Write-Host 'Pronto. Reinicie o serviço da prévia (tools\start-audio-preview.ps1 ou node tools\preview-audio-server.cjs).'
