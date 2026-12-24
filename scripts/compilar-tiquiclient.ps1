# Compila TiquiClient (mod/tiquiclient) para todas sus versiones de Minecraft y copia los jars a
# src-tauri/mods, que es de donde el launcher los toma (MOD_JARS en src-tauri/src/tiquiclient.rs).
#
# Uso (desde la carpeta del proyecto):
#   powershell -ExecutionPolicy Bypass -File scripts\compilar-tiquiclient.ps1
#   powershell -ExecutionPolicy Bypass -File scripts\compilar-tiquiclient.ps1 1.8.9      (solo una)
#
# Se compila en una carpeta con ruta corta porque Gradle y Windows se llevan mal con rutas muy largas.

param([string[]]$Versiones = @("1.21.11", "1.20.1", "1.16.5", "1.8.9"))

$ErrorActionPreference = "Stop"
$root = Split-Path -Parent $PSScriptRoot
$tmp = Join-Path $env:USERPROFILE ".tiqui-build\tc"

# robocopy aguanta rutas largas (Copy-Item no). Códigos < 8 = éxito.
robocopy "$root\mod\tiquiclient" $tmp /MIR /XD .gradle build run bin /NFL /NDL /NJH /NJS /NP | Out-Null
if ($LASTEXITCODE -ge 8) { throw "No se pudo copiar el mod (robocopy $LASTEXITCODE)" }
New-Item -ItemType Directory -Force "$root\src-tauri\mods" | Out-Null

foreach ($mc in $Versiones) {
  Write-Host "Compilando TiquiClient para Minecraft $mc..." -ForegroundColor Green
  Push-Location "$tmp\$mc"
  try {
    ..\gradlew.bat clean build
    if ($LASTEXITCODE -ne 0) { throw "Falló la compilación de $mc" }
  } finally {
    Pop-Location
  }
  $jar = Get-ChildItem "$tmp\$mc\build\libs\tiquiclient-$mc-*.jar" | Where-Object { $_.Name -notmatch "sources" } | Sort-Object LastWriteTime -Descending | Select-Object -First 1
  if (-not $jar) { throw "No se encontró el jar de $mc" }
  Copy-Item $jar.FullName "$root\src-tauri\mods\tiquiclient-$mc.jar" -Force
  Write-Host "Listo: src-tauri\mods\tiquiclient-$mc.jar ($([math]::Round($jar.Length / 1KB, 1)) KB)" -ForegroundColor Green
}
