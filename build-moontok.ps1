param(
    [string]$Apk = "apk/tiktok.apk",
    [string]$Jdk = $env:JAVA_HOME,
    [string]$OutputApk = "build/Moontok-1.0.16.apk"
)
$ErrorActionPreference = 'Stop'
Push-Location $PSScriptRoot
try {
    if (!$Jdk) { $Jdk = 'C:/MoonBuild/jdk-17.0.21.1+2' }
    if (!(Test-Path "$Jdk/bin/javac.exe")) { throw "Set JAVA_HOME to your JDK 17 directory." }
    $env:JAVA_HOME = $Jdk
    $env:Path = "$Jdk/bin;$env:Path"
    $env:MARGYT_CACHE = Join-Path $PWD 'tools/cache'
    $env:MARGYT_WORKERS = '3'
    $env:MARGYT_JOBS = '4'
    $env:MARGYT_COMPACT_CACHE = '1'
    $env:MARGYT_NO_PARTY = '1'
    $env:JAVA_TOOL_OPTIONS = '-Dfile.encoding=UTF-8'
    $env:PYTHONUTF8 = '1'
    $python = if (Test-Path 'tools/python/python.exe') { 'tools/python/python.exe' } else { 'python' }
    & $python -X utf8 -u -m margyt $Apk --work work/alpha -o $OutputApk
    if ($LASTEXITCODE) { throw "Moontok build failed ($LASTEXITCODE)" }
    Get-FileHash -LiteralPath $OutputApk
} finally {
    Pop-Location
}
