<#
Teslim paketini hazırlar: teslim\CAS-FMS-<tarih>.zip
  1. git'te izlenen dosyalar (git archive HEAD); node_modules, target, assets-raw, .env böylece dışarıda kalır
  2. raporlar\ klasörü: önceden çalıştırılmış verify, E2E ve agent testlerinin çıktılarından
  3. Güvenlik taraması: zip'teki her dosyada anahtar aranır; temiz değilse zip teslim\ klasörüne konmaz

Kullanım (repo kökünde):
  powershell -ExecutionPolicy Bypass -File scripts\teslim-paketi.ps1
  ... -Deneme   commit'lenmemiş değişikliklerle deneme paketi (adı -DENEME ile biter, teslim edilmez)
#>
param([switch]$Deneme)

$ErrorActionPreference = 'Stop'
$root = Split-Path $PSScriptRoot -Parent
Set-Location $root
Add-Type -AssemblyName System.IO.Compression, System.IO.Compression.FileSystem
[Console]::OutputEncoding = [Text.Encoding]::UTF8   # git ve node çıktısı UTF-8
$utf8 = New-Object Text.UTF8Encoding $false

function Stop-Package([string]$message) {
    Write-Host "DURDU: $message" -ForegroundColor Red
    exit 1
}
function Assert-Native([string]$step) {
    if ($LASTEXITCODE -ne 0) { Stop-Package "$step başarısız (çıkış kodu $LASTEXITCODE)." }
}
function Write-Report([string]$name, [string]$text) {
    [IO.File]::WriteAllText((Join-Path $reports $name), $text.Trim() + "`n", $utf8)
}

# --- 1. Çalışma dizini temiz mi ---
$changes = @(git -c core.quotepath=false status --porcelain)
Assert-Native 'git status'
if ($changes.Count -gt 0) {
    Write-Host "Commit'lenmemiş değişiklikler:" -ForegroundColor Yellow
    $changes | ForEach-Object { Write-Host "  $_" }
    if (-not $Deneme) { Stop-Package "Zip yalnızca commit'lenmiş dosyalardan oluşur. Önce commit'leyin." }
}
$behind = git rev-list --count 'HEAD..@{upstream}'
if ($LASTEXITCODE -eq 0 -and [int]$behind -gt 0) {
    Write-Host "UYARI: yerel dal GitHub'daki daldan $behind commit geride; onlar pakete girmez (git pull)." -ForegroundColor Yellow
}

$temp = Join-Path ([IO.Path]::GetTempPath()) ('casfms-teslim-' + [guid]::NewGuid().ToString('N'))
$reports = Join-Path $temp 'raporlar'
New-Item -ItemType Directory -Force $reports | Out-Null
try {
    # --- 2. Raporlar ---
    $tests = (node scripts/pipeline-ozet.mjs teslim) -join "`n"
    if ($LASTEXITCODE -ne 0) { Stop-Package 'Eksik veya eski test raporu var; yukarıdaki komutları çalıştırıp yeniden deneyin.' }
    Write-Report 'testler.md' $tests

    Copy-Item 'backend\target\site\jacoco-merged' (Join-Path $reports 'kapsam') -Recurse
    New-Item -ItemType Directory (Join-Path $reports 'ai-agent') | Out-Null
    Copy-Item 'agent\reports\agent-report.md', 'agent\reports\history.md', 'agent\reports\rejected' (Join-Path $reports 'ai-agent') -Recurse
    Copy-Item 'docs\izlenebilirlik.md' $reports

    # Depo adresi git remote'tan; son başarılı çalışma GitHub'ın herkese açık API'sinden
    $remote = git remote get-url origin
    Assert-Native 'git remote'
    if ($remote -notmatch 'github\.com[:/](?<repo>[^/]+/.+?)(\.git)?$') { Stop-Package "origin bir GitHub adresi değil." }
    $repo = $Matches.repo
    try {
        [Net.ServicePointManager]::SecurityProtocol = [Net.SecurityProtocolType]::Tls12
        $run = (Invoke-RestMethod "https://api.github.com/repos/$repo/actions/workflows/pipeline.yml/runs?branch=main&event=push&status=success&per_page=1").workflow_runs[0]
    } catch { Stop-Package "GitHub Actions'a ulaşılamadı: $($_.Exception.Message)" }
    if (-not $run) { Stop-Package "main dalında başarılı pipeline çalışması yok." }
    if ($run.head_sha -ne (git rev-parse HEAD)) {
        Write-Host "UYARI: son başarılı pipeline başka bir commit'in ($($run.head_sha.Substring(0, 7))); push edip pipeline bitince yeniden paketleyin." -ForegroundColor Yellow
    }
    # Aşama açıklamaları tek yerde durur: docs/pipeline.md
    $doc = [IO.File]::ReadAllText((Join-Path $root 'docs\pipeline.md')).Replace("`r`n", "`n")
    if ($doc -notmatch '(?s)\n## Aşamalar\n(?<stages>.+?)\n### ') { Stop-Package 'docs/pipeline.md içinde "Aşamalar" bölümü bulunamadı.' }
    $stages = $Matches.stages.Trim()
    $runDate = ([datetimeoffset]$run.created_at).ToOffset([timespan]::FromHours(3)).ToString('dd.MM.yyyy HH:mm')
    Write-Report 'pipeline.md' @"
# CI/CD pipeline

**Son başarılı çalışma:** [#$($run.run_number)]($($run.html_url)) · $runDate · commit ``$($run.head_sha.Substring(0, 7))``

Tüm çalışmalar: https://github.com/$repo/actions/workflows/pipeline.yml

Sayfada aşama grafiği, altında özet tablolar (test, kapsam, kalite kapısı) ve indirilebilir raporlar görülür. Altı aşama sırayla koşar; biri kalırsa sonrakiler koşmaz.

$stages

Diyagram, kalite kapısı ve teknik ayrıntılar: ``docs/pipeline.md`` · Tanım: ``.github/workflows/pipeline.yml``
"@

    Write-Report 'README.md' @'
# Raporlar

Bu klasör `scripts/teslim-paketi.ps1` tarafından üretilmiştir; elle düzenlenmez.

| Dosya | İçerik |
|---|---|
| [testler.md](testler.md) | Unit, integration, E2E ve agent testlerinin sayısı, sonucu, süresi; kapsam özeti |
| [kapsam/index.html](kapsam/index.html) | JaCoCo kapsam raporu (unit + integration birleşik). Çift tıklayınca tarayıcıda açılır; paket → sınıf → satır düzeyine inilir |
| [pipeline.md](pipeline.md) | Son başarılı GitHub Actions çalışmasının bağlantısı ve altı aşamanın açıklaması |
| [izlenebilirlik.md](izlenebilirlik.md) | Hangi gereksinimi hangi test doğruluyor |
| [ai-agent/agent-report.md](ai-agent/agent-report.md) | AI Agent'ın repodaki son raporu: hedefler, denemeler, kapsam önce → sonra |
| [ai-agent/history.md](ai-agent/history.md) | Agent çalıştırmalarının ve insan incelemelerinin kaydı |
| [ai-agent/rejected/](ai-agent/rejected/) | Reddedilen testler ve gerekçeleri |
'@

    # --- 3. Zip: git archive + raporlar ---
    $tree = 'HEAD'
    if ($Deneme) {
        # Geçici index: gerçek index'e ve commit geçmişine dokunmaz
        $index = Join-Path $temp 'index'
        Copy-Item (git rev-parse --git-path index) $index
        $env:GIT_INDEX_FILE = $index
        try {
            git -c core.safecrlf=false add -A
            Assert-Native 'git add'
            $tree = git write-tree
            Assert-Native 'git write-tree'
        } finally { Remove-Item Env:GIT_INDEX_FILE }
    }
    # Satır sonları: mvnw (Linux/macOS) LF, mvnw.cmd (Windows) CRLF
    $attributes = Join-Path $temp 'attributes'
    [IO.File]::WriteAllText($attributes, "*.cmd text eol=crlf`n", $utf8)
    $suffix = if ($Deneme) { '-DENEME' } else { '' }
    $name = "CAS-FMS-$(Get-Date -Format 'yyyy-MM-dd')$suffix.zip"
    $draft = Join-Path $temp $name
    git -c core.autocrlf=false -c "core.attributesFile=$($attributes.Replace('\', '/'))" archive --format=zip --prefix=CAS-FMS/ -o $draft $tree
    Assert-Native 'git archive'

    $zip = [IO.Compression.ZipFile]::Open($draft, 'Update')
    try {
        foreach ($file in Get-ChildItem $reports -Recurse -File) {
            $entry = 'CAS-FMS/raporlar/' + $file.FullName.Substring($reports.Length + 1).Replace('\', '/')
            [void][IO.Compression.ZipFileExtensions]::CreateEntryFromFile($zip, $file.FullName, $entry)
        }
    } finally { $zip.Dispose() }

    # --- 4. Güvenlik taraması: bitmiş zip'in içindeki her dosya ---
    # Google anahtarı 39 karakterdir; SecretRedactorTest'teki kısa sahte örnek bu yüzden eşleşmez
    $patterns = [ordered]@{
        'Google API anahtarı (AIza...)' = 'AIza[0-9A-Za-z_\-]{20,}'
        'GEMINI_API_KEY değeri'         = 'GEMINI_API_KEY["'']?\s*[=:]\s*["'']?[0-9A-Za-z_\-]{8,}'
        'Özel anahtar'                  = '-----BEGIN [A-Z ]*PRIVATE KEY'
    }
    $forbidden = '(^|/)(node_modules|target|assets-raw|dry-run)/|(^|/)\.env$'
    $findings = @()
    $latin1 = [Text.Encoding]::GetEncoding(28591)
    $zip = [IO.Compression.ZipFile]::OpenRead($draft)
    try {
        $entries = @($zip.Entries | Where-Object { -not $_.FullName.EndsWith('/') } |
            Select-Object FullName, Length, CompressedLength)
        foreach ($entry in $zip.Entries) {
            if ($entry.FullName -match $forbidden) { $findings += "$($entry.FullName): pakete girmemesi gereken dosya" }
            if ($entry.Length -eq 0) { continue }
            $reader = New-Object IO.StreamReader($entry.Open(), $latin1)
            try { $content = $reader.ReadToEnd() } finally { $reader.Dispose() }
            foreach ($kind in $patterns.Keys) {
                if ($content -cmatch $patterns[$kind]) { $findings += "$($entry.FullName): $kind" }
            }
        }
    } finally { $zip.Dispose() }
    if ($findings.Count -gt 0) {
        $findings | ForEach-Object { Write-Host "  $_" -ForegroundColor Red }
        Stop-Package 'Güvenlik taraması temiz değil; zip oluşturulmadı.'
    }
    Write-Host "Güvenlik taraması temiz: $($entries.Count) dosya tarandı." -ForegroundColor Green

    # --- 5. Çıktı ---
    New-Item -ItemType Directory -Force 'teslim' | Out-Null
    $output = Join-Path $root "teslim\$name"
    Move-Item $draft $output -Force
    Write-Host ("Paket: {0} ({1:N1} MB, {2} dosya)" -f $output, ((Get-Item $output).Length / 1MB), $entries.Count) -ForegroundColor Green
    Write-Host 'En büyük 10 dosya (açılmış boyut):'
    $entries | Sort-Object Length -Descending | Select-Object -First 10 |
        ForEach-Object { Write-Host ('  {0,8:N0} KB  {1}' -f ($_.Length / 1KB), $_.FullName) }
    if ($Deneme) { Write-Host 'DENEME paketidir: commit''lenmemiş dosyalar içerir, teslim edilmez.' -ForegroundColor Yellow }
} finally {
    Remove-Item $temp -Recurse -Force
}
