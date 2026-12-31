param(
    [ValidateSet('Build','Run','Test','Package')][string]$Task = 'Build',
    [string]$JavaFxHome = $env:JAVAFX_HOME,
    [string]$BuildDirectory = (Join-Path $PSScriptRoot 'build'),
    [string]$Destination = (Join-Path $PSScriptRoot 'dist')
)
$ErrorActionPreference = 'Stop'
if (-not $JavaFxHome) {
    if (Test-Path -LiteralPath 'D:\ElseEnv\javafx-sdk-25\lib\javafx.controls.jar') { $JavaFxHome = 'D:\ElseEnv\javafx-sdk-25' }
    else { throw 'Set JAVAFX_HOME or pass -JavaFxHome with the JavaFX 25 SDK directory.' }
}
$fxLib = Join-Path $JavaFxHome 'lib'
if (-not (Test-Path -LiteralPath (Join-Path $fxLib 'javafx.controls.jar'))) { throw 'JavaFX SDK not found.' }
$classes = Join-Path $BuildDirectory 'classes'
$testClasses = Join-Path $BuildDirectory 'test-classes'
$packageInput = Join-Path $BuildDirectory 'package-input'
New-Item -ItemType Directory -Force -Path $classes,$testClasses,$packageInput | Out-Null
$sources = @(Get-ChildItem -LiteralPath (Join-Path $PSScriptRoot 'src\main\java') -Filter '*.java' -Recurse | ForEach-Object FullName)
& javac -encoding UTF-8 --release 25 --module-path $fxLib --add-modules javafx.controls,javafx.swing -d $classes @sources
if ($LASTEXITCODE -ne 0) { throw 'Compilation failed.' }
Copy-Item -Path (Join-Path $PSScriptRoot 'src\main\resources\*') -Destination $classes -Recurse -Force
$jar = Join-Path $packageInput 'yinian-muyu.jar'
& jar --create --file $jar --main-class studio.yinian.muyu.Launcher -C $classes .
if ($LASTEXITCODE -ne 0) { throw 'JAR build failed.' }
switch ($Task) {
    'Run' {
        & java '--enable-native-access=javafx.graphics,ALL-UNNAMED' --module-path $fxLib --add-modules javafx.controls,javafx.swing -jar $jar
        if ($LASTEXITCODE -ne 0) { throw 'App exited with an error.' }
    }
    'Test' {
        $tests = @(Get-ChildItem -LiteralPath (Join-Path $PSScriptRoot 'src\test\java') -Filter '*.java' -Recurse | ForEach-Object FullName)
        & javac -encoding UTF-8 -cp $classes -d $testClasses @tests
        if ($LASTEXITCODE -ne 0) { throw 'Test compilation failed.' }
        & java -ea "-Dmuyu.testDir=$(Join-Path $BuildDirectory 'state-tests')" -cp "$classes;$testClasses" studio.yinian.muyu.StateTest
        if ($LASTEXITCODE -ne 0) { throw 'Tests failed.' }
    }
    'Package' {
        New-Item -ItemType Directory -Force -Path $Destination | Out-Null
        $appDir = Join-Path $Destination 'YinianMuyu'
        if (Test-Path -LiteralPath $appDir) { throw "Destination already exists: $appDir. Choose a new -Destination." }
        $packageArgs = @('--type','app-image','--name','YinianMuyu','--app-version','1.2.0','--vendor','Yinian Studio','--description','An interactive wooden fish on your desktop','--input',$packageInput,'--main-jar','yinian-muyu.jar','--main-class','studio.yinian.muyu.Launcher','--module-path',$fxLib,'--add-modules','javafx.controls,javafx.swing,java.desktop','--java-options','--enable-native-access=javafx.graphics,ALL-UNNAMED','--java-options','-Dfile.encoding=UTF-8','--dest',$Destination)
        $icon = Join-Path $PSScriptRoot 'assets\muyu.ico'
        if (Test-Path -LiteralPath $icon) { $packageArgs += @('--icon',$icon) }
        & jpackage @packageArgs
        if ($LASTEXITCODE -ne 0) { throw 'Packaging failed.' }
        # The JavaFX SDK keeps Windows native libraries beside, rather than inside, its JARs.
        $runtimeBin = Join-Path $appDir 'runtime\bin'
        Get-ChildItem -LiteralPath (Join-Path $JavaFxHome 'bin') -Filter '*.dll' | Where-Object { $_.Name -notin @('jfxwebkit.dll','jfxmedia.dll','fxplugins.dll','gstreamer-lite.dll','glib-lite.dll') } | Copy-Item -Destination $runtimeBin -Force
        $fxLegal = Join-Path $JavaFxHome 'legal'
        if (Test-Path -LiteralPath $fxLegal) { Copy-Item -LiteralPath $fxLegal -Destination (Join-Path $appDir 'javafx-legal') -Recurse }
        Write-Output "Ready: $(Join-Path $appDir 'YinianMuyu.exe')"
    }
    default { Write-Output "Built: $jar" }
}
