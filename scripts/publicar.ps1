# Publica una versión nueva de TiquiLauncher en GitHub Releases.
#
# Antes de correrlo:
#   1. Sube la versión en package.json, src-tauri/Cargo.toml y src-tauri/tauri.conf.json.
#   2. Escribe las novedades en notas/<versión>.md (las primeras líneas salen en el aviso).
#
# Uso (desde la carpeta del proyecto):
#   powershell -ExecutionPolicy Bypass -File scripts\publicar.ps1
#
# Necesita la clave privada de firma en %USERPROFILE%\.tauri\tiquilauncher.key
# (o en la variable TAURI_SIGNING_PRIVATE_KEY). ¡Nunca la subas a GitHub!

$ErrorActionPreference = "Stop"
$root = Split-Path -Parent $PSScriptRoot
Set-Location $root

$conf = Get-Content "src-tauri\tauri.conf.json" -Raw | ConvertFrom-Json
$version = $conf.version
$tag = "v$version"
Write-Host "Publicando TiquiLauncher $version..." -ForegroundColor Green

$notesFile = "notas\$version.md"
if (-not (Test-Path $notesFile)) { throw "Falta $notesFile con las novedades de la versión." }

if (-not $env:TAURI_SIGNING_PRIVATE_KEY) {
  $keyPath = Join-Path $env:USERPROFILE ".tauri\tiquilauncher.key"
  if (-not (Test-Path $keyPath)) { throw "No encuentro la clave de firma en $keyPath" }
  $env:TAURI_SIGNING_PRIVATE_KEY = (Get-Content $keyPath -Raw).Trim()
}
if ($null -eq $env:TAURI_SIGNING_PRIVATE_KEY_PASSWORD) { $env:TAURI_SIGNING_PRIVATE_KEY_PASSWORD = "" }

$env:Path += ";$env:USERPROFILE\.cargo\bin"
npm run tauri build
if ($LASTEXITCODE -ne 0) { throw "La compilación falló." }

# Carpeta de compilación (respeta src-tauri/.cargo/config.toml o CARGO_TARGET_DIR).
# cargo solo lee ese config si se corre desde src-tauri.
Push-Location src-tauri
$target = (cargo metadata --format-version 1 --no-deps | ConvertFrom-Json).target_directory
Pop-Location
$nsis = Join-Path $target "release\bundle\nsis"
$setupName = "TiquiLauncher_${version}_x64-setup.exe"
$setup = Join-Path $nsis $setupName
$sig = "$setup.sig"
if (-not (Test-Path $setup) -or -not (Test-Path $sig)) { throw "No encuentro $setupName o su firma .sig" }

$repo = (gh repo view --json nameWithOwner | ConvertFrom-Json).nameWithOwner
# Se lee con [IO.File] (no Get-Content): en PowerShell 5.1 Get-Content agrega propiedades
# ocultas que ConvertTo-Json mete en el JSON, y además no lee bien UTF-8 sin BOM.
$utf8 = New-Object Text.UTF8Encoding $false
$latest = [ordered]@{
  version   = [string]$version
  notes     = [IO.File]::ReadAllText((Resolve-Path $notesFile), $utf8)
  pub_date  = (Get-Date).ToUniversalTime().ToString("yyyy-MM-ddTHH:mm:ssZ")
  platforms = [ordered]@{
    "windows-x86_64" = [ordered]@{
      signature = [IO.File]::ReadAllText($sig, $utf8).Trim()
      url       = "https://github.com/$repo/releases/download/$tag/$setupName"
    }
  }
}
$latestPath = Join-Path $nsis "latest.json"
# UTF-8 sin BOM: el actualizador no acepta BOM.
[IO.File]::WriteAllText($latestPath, ($latest | ConvertTo-Json -Depth 5), (New-Object Text.UTF8Encoding $false))

gh release create $tag $setup $latestPath --repo $repo --title "TiquiLauncher $version" --notes-file $notesFile --latest
if ($LASTEXITCODE -ne 0) { throw "No se pudo crear la versión en GitHub." }
Write-Host "Listo: https://github.com/$repo/releases/tag/$tag" -ForegroundColor Green
