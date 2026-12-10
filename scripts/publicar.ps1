# Publica una versión nueva de TiquiLauncher.
#
# Ya no compila en tu PC: sube la etiqueta vX.Y.Z y GitHub Actions (.github/workflows/release.yml)
# compila Windows y Linux, firma el actualizador y crea el release con todo.
#
# Antes de correrlo:
#   1. Sube la versión en package.json, src-tauri/Cargo.toml y src-tauri/tauri.conf.json.
#   2. Escribe las novedades en notas/<versión>.md (las primeras líneas salen en el aviso).
#   3. Haz commit y sube los cambios a main.
#
# Uso (desde la carpeta del proyecto):
#   powershell -ExecutionPolicy Bypass -File scripts\publicar.ps1

$ErrorActionPreference = "Stop"
$root = Split-Path -Parent $PSScriptRoot
Set-Location $root

$conf = Get-Content "src-tauri\tauri.conf.json" -Raw | ConvertFrom-Json
$version = $conf.version
$tag = "v$version"
Write-Host "Publicando TiquiLauncher $version..." -ForegroundColor Green

$pkg = Get-Content "package.json" -Raw | ConvertFrom-Json
if ($pkg.version -ne $version) { throw "package.json dice $($pkg.version) y tauri.conf.json dice $version." }
if (-not (Select-String -Path "src-tauri\Cargo.toml" -Pattern "^version = `"$([regex]::Escape($version))`"" -Quiet)) {
  throw "src-tauri\Cargo.toml no tiene la versión $version."
}
if (-not (Test-Path "notas\$version.md")) { throw "Falta notas\$version.md con las novedades de la versión." }

$branch = (git rev-parse --abbrev-ref HEAD).Trim()
if ($branch -ne "main") { throw "Estás en la rama '$branch'. Cámbiate a main para publicar." }
if (git status --porcelain) { throw "Hay cambios sin commit. Haz commit primero." }
git fetch origin main --tags --quiet
if ((git rev-parse HEAD).Trim() -ne (git rev-parse origin/main).Trim()) {
  throw "Tu main no es igual a origin/main. Haz pull o push primero."
}
if (git tag --list $tag) { throw "La etiqueta $tag ya existe. Sube la versión." }

git tag -a $tag -m "TiquiLauncher $version"
git push origin $tag
if ($LASTEXITCODE -ne 0) { throw "No se pudo subir la etiqueta $tag." }

$repo = (gh repo view --json nameWithOwner | ConvertFrom-Json).nameWithOwner
Write-Host "Listo. GitHub está compilando (unos 15 minutos):" -ForegroundColor Green
Write-Host "  https://github.com/$repo/actions/workflows/release.yml"
Write-Host "Cuando termine, la versión queda en https://github.com/$repo/releases/tag/$tag"
