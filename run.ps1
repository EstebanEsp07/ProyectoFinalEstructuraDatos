# Compila y ejecuta el corrector Trie + Huffman.
# Uso:
#   .\run.ps1                        (usa $env:JAVAFX_HOME o .\javafx-sdk\lib)
#   .\run.ps1 -JavaFx "C:\javafx-sdk-21.0.5"

param(
    [string]$JavaFx = "",
    [string]$Jdk = "",
    [switch]$Demo
)

$ErrorActionPreference = "Stop"
$raiz = $PSScriptRoot
Set-Location $raiz

function Buscar-JavaFx {
    param([string]$indicado)

    $candidatos = @()
    if ($indicado)        { $candidatos += $indicado }
    if ($env:JAVAFX_HOME) { $candidatos += $env:JAVAFX_HOME }
    $candidatos += (Join-Path $raiz "javafx-sdk")
    $candidatos += (Join-Path $raiz "javafx-sdk-21.0.5")

    foreach ($c in $candidatos) {
        if (-not $c) { continue }
        $lib = if (Test-Path (Join-Path $c "lib")) { Join-Path $c "lib" } else { $c }
        if (Test-Path (Join-Path $lib "javafx.controls.jar")) { return (Resolve-Path $lib).Path }
    }
    return $null
}

# ---------------------------------------------------------------- JDK
function Buscar-Jdk {
    param([string]$indicado)

    $candidatos = @()
    if ($indicado)        { $candidatos += $indicado }
    if ($env:JAVA_HOME)   { $candidatos += $env:JAVA_HOME }
    if (Get-Command "javac.exe" -ErrorAction SilentlyContinue) {
        $candidatos += (Split-Path (Split-Path (Get-Command "javac.exe").Source))
    }
    $candidatos += (Get-ChildItem "C:\Program Files\Java" -Directory -ErrorAction SilentlyContinue |
                    Sort-Object Name -Descending | ForEach-Object FullName)
    $candidatos += (Get-ChildItem "C:\Program Files\Eclipse Adoptium" -Directory -ErrorAction SilentlyContinue |
                    ForEach-Object FullName)
    # Último recurso en esta máquina: el JDK 17 que instala el launcher de Minecraft.
    $candidatos += (Get-ChildItem "$env:APPDATA\.minecraft\runtime" -Directory -ErrorAction SilentlyContinue |
                    ForEach-Object { Join-Path $_.FullName "windows\java-runtime-gamma" })
    $candidatos += (Get-ChildItem "$env:APPDATA\.minecraft\runtime" -Directory -ErrorAction SilentlyContinue |
                    ForEach-Object FullName)

    foreach ($c in $candidatos) {
        if (-not $c) { continue }
        $javac = Join-Path $c "bin\javac.exe"
        if (Test-Path $javac) { return (Resolve-Path $c).Path }
    }
    return $null
}

$jdk = Buscar-Jdk $Jdk
if (-not $jdk) {
    throw "No se encontró un JDK 17+. Instálalo o ejecuta: .\run.ps1 -Jdk 'C:\ruta\al\jdk'"
}
$javac = Join-Path $jdk "bin\javac.exe"
$java  = Join-Path $jdk "bin\java.exe"

# ---------------------------------------------------------------- JavaFX
$lib = Buscar-JavaFx $JavaFx
if (-not $lib) {
    throw 'No se encontró el JavaFX SDK. Ejecuta: .\run.ps1 -JavaFx "C:\ruta\javafx-sdk-21.0.5"'
}

# ---------------------------------------------------------------- compilar
"JDK:     $jdk"
"JavaFX:  $lib"
"Compilando..."
$fuentes = Get-ChildItem -Recurse -Filter *.java (Join-Path $raiz "src\main\java") | ForEach-Object FullName
$salida  = Join-Path $raiz "build\classes"
New-Item -ItemType Directory -Force -Path $salida | Out-Null

& $javac --module-path $lib --add-modules javafx.controls -encoding UTF-8 -d $salida $fuentes
if ($LASTEXITCODE -ne 0) { throw "La compilación falló." }

Copy-Item (Join-Path $raiz "src\main\resources\app.css") (Join-Path $salida "app.css") -Force

# ---------------------------------------------------------------- ejecutar
$bin = Join-Path (Split-Path $lib) "bin"
$extra = @()
if (Test-Path $bin) { $extra = @("-Djava.library.path=$bin") }

if ($Demo) {
    & $java -cp $salida demo.Main
} else {
    & $java @extra --module-path $lib --add-modules javafx.controls -cp $salida app.Launcher
}
