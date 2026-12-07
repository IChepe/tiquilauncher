# Compila el mod TiquiCapes (mod/tiquicapes) y copia el jar a src-tauri/mods,
# que es de donde el launcher lo toma para instalarlo en las instancias.
#
# Uso (desde la carpeta del proyecto):
#   powershell -ExecutionPolicy Bypass -File scripts\compilar-mod.ps1
#
# Necesita Java 25 o más nuevo. Se compila en una carpeta con ruta corta porque
# Gradle y Windows se llevan mal con rutas muy largas.

$ErrorActionPreference = "Stop"
$root = Split-Path -Parent $PSScriptRoot
$tmp = Join-Path $env:USERPROFILE ".tiqui-build\tiquicapes"

# robocopy aguanta rutas largas (Copy-Item no). Códigos < 8 = éxito.
robocopy "$root\mod\tiquicapes" $tmp /MIR /XD .gradle build run /NFL /NDL /NJH /NJS /NP | Out-Null
if ($LASTEXITCODE -ge 8) { throw "No se pudo copiar el mod (robocopy $LASTEXITCODE)" }

$mc = (Select-String -Path "$tmp\gradle.properties" -Pattern '^minecraft_version=(.+)$').Matches[0].Groups[1].Value.Trim()
Write-Host "Compilando TiquiCapes para Minecraft $mc..." -ForegroundColor Green

Push-Location $tmp
try {
  .\gradlew.bat build --no-daemon
  if ($LASTEXITCODE -ne 0) { throw "Falló la compilación" }
} finally {
  Pop-Location
}

$jar = Get-ChildItem "$tmp\build\libs\tiquicapes-$mc-*.jar" | Where-Object { $_.Name -notmatch "sources" } | Sort-Object LastWriteTime -Descending | Select-Object -First 1
if (-not $jar) { throw "No se encontró el jar compilado" }
New-Item -ItemType Directory -Force "$root\src-tauri\mods" | Out-Null
Copy-Item $jar.FullName "$root\src-tauri\mods\tiquicapes-$mc.jar" -Force
Write-Host "Listo: src-tauri\mods\tiquicapes-$mc.jar ($([math]::Round($jar.Length / 1KB, 1)) KB)" -ForegroundColor Green
Write-Host "Si es una versión nueva de Minecraft, agrégala a MOD_JARS en src-tauri\src\capes.rs."
