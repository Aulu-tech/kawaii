param([switch]$Check)

$ErrorActionPreference = 'Stop'
$originalJavaHome = $env:JAVA_HOME
$originalGradleHome = $env:GRADLE_USER_HOME
Push-Location $PSScriptRoot
try {
    # The workspace-local compiler is used when present. No machine settings change.
    $localTools = Join-Path (Split-Path $PSScriptRoot -Parent) '.kawaii-tools'
    $localJdk = Join-Path $localTools 'jdk'
    if (Test-Path -LiteralPath $localJdk) {
        $jdk = Get-ChildItem -LiteralPath $localJdk -Directory |
            Where-Object { Test-Path -LiteralPath (Join-Path $_.FullName 'bin\javac.exe') } |
            Select-Object -First 1
        if ($jdk) {
            $env:JAVA_HOME = $jdk.FullName
            $env:GRADLE_USER_HOME = Join-Path $localTools 'gradle-cache'
        }
    }
    if (!$env:JAVA_HOME -or !(Test-Path -LiteralPath (Join-Path $env:JAVA_HOME 'bin\javac.exe'))) {
        throw 'Set JAVA_HOME to a Java 11 JDK, then run this script again. See README.md.'
    }
    if ($Check) {
        & .\gradlew.bat :test :hd-integration:test --tests com.kawaii.hd.EmbeddedLifecycleTest --tests com.kawaii.hd.scene.PlayerEquipmentOverridesTest --tests com.kawaii.hd.scene.SourceColorOverrideTest --tests com.kawaii.hd.renderer.legacy.LegacyEquipmentUvTest :jar :preview :previewPack :prepareHdPack --no-daemon --console=plain
    } else {
        & .\gradlew.bat :run --console=plain
    }
    if ($LASTEXITCODE -ne 0) { throw "Gradle exited with code $LASTEXITCODE" }
} finally {
    $env:JAVA_HOME = $originalJavaHome
    $env:GRADLE_USER_HOME = $originalGradleHome
    Pop-Location
}
