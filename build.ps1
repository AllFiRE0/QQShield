<#
  QQShield - build script without Maven (javac + jar).
  ASCII-only on purpose: works in Windows PowerShell 5.1 regardless of file encoding.

  Put build.ps1 and build.bat into the project folder (next to pom.xml) and run build.bat.
  Result: target\QQShield-<version>.jar

  Optional parameters:
    -ApiDir     folder with leaf-*.jar and PlaceholderAPI-*.jar
    -ServerJar  path to server.jar (library source: Adventure etc.)
    -LeafJar    explicit path to the leaf jar
    -PapiJar    explicit path to the PlaceholderAPI jar
    -GuavaJar   explicit path to guava-*.jar (auto-detected / auto-downloaded if omitted)
    -Release    target bytecode version (default 21, same as pom.xml)
    -Deploy     server plugins folder: the built jar is copied there
#>
param(
    [string]$ApiDir    = 'C:\Users\LQDFIRE\Documents\openCodeProjects\server_api',
    [string]$ServerJar = 'C:\Users\LQDFIRE\Documents\openCodeProjects\server_jar\server.jar',
    [string]$LeafJar   = '',
    [string]$PapiJar   = '',
    [string]$GuavaJar  = '',
    [int]$Release      = 21,
    [string]$Deploy    = ''
)

$ErrorActionPreference = 'Continue'
$Project = $PSScriptRoot
if (-not $Project) { $Project = (Get-Location).Path }

function Info($m) { Write-Host $m -ForegroundColor Cyan }
function Ok($m)   { Write-Host $m -ForegroundColor Green }
function Warn($m) { Write-Host $m -ForegroundColor Yellow }
function Fail($m) { Write-Host ''; Write-Host "ERROR: $m" -ForegroundColor Red; exit 1 }

# ---------------------------------------------------------------- JDK
function Get-JavacMajor($javac) {
    $o = (& $javac -version 2>&1 | ForEach-Object { $_.ToString() }) -join ' '
    if ($o -match 'javac\s+(\d+)') { return [int]$Matches[1] }
    return 0
}

function Find-Javac {
    $cands = @()
    if ($env:JAVA_HOME) {
        $p = Join-Path $env:JAVA_HOME 'bin\javac.exe'
        if (Test-Path $p) { $cands += $p }
    }
    $cmd = Get-Command javac -ErrorAction SilentlyContinue
    if ($cmd) { $cands += $cmd.Source }
    $roots = @(
        "$env:ProgramFiles\Java", "$env:ProgramFiles\Eclipse Adoptium", "$env:ProgramFiles\Microsoft",
        "$env:ProgramFiles\Zulu", "$env:ProgramFiles\BellSoft", "$env:ProgramFiles\Amazon Corretto",
        "$env:ProgramFiles\Semeru", "$env:ProgramFiles\GraalVM", "$env:USERPROFILE\.jdks"
    )
    foreach ($r in $roots) {
        if (Test-Path $r) {
            Get-ChildItem -LiteralPath $r -Directory -ErrorAction SilentlyContinue | ForEach-Object {
                $p = Join-Path $_.FullName 'bin\javac.exe'
                if (Test-Path $p) { $cands += $p }
            }
        }
    }
    $best = $null; $bestVer = 0
    foreach ($c in ($cands | Select-Object -Unique)) {
        $v = Get-JavacMajor $c
        if ($v -gt $bestVer) { $best = $c; $bestVer = $v }
    }
    return @{ Path = $best; Major = $bestVer }
}

Info '=== QQShield: build ==='
Info "Project: $Project"

$jdk = Find-Javac
if (-not $jdk.Path) { Fail 'javac not found. Install JDK 25 (recommended, server 26.3 runs on Java 25) and/or set JAVA_HOME.' }
if ($jdk.Major -lt 21) { Fail "Found JDK $($jdk.Major) ($($jdk.Path)); JDK 21 or newer is required (25 recommended)." }
$javac = $jdk.Path
$jarTool = Join-Path (Split-Path $javac -Parent) 'jar.exe'
if (-not (Test-Path $jarTool)) { Fail "jar.exe not found next to javac ($jarTool)." }
Info "JDK: $($jdk.Major)  ($javac)"

# ---------------------------------------------------------------- project check
$srcRoot = Join-Path $Project 'src\main\java'
$resRoot = Join-Path $Project 'src\main\resources'
if (-not (Test-Path $srcRoot)) { Fail "Source folder not found: $srcRoot. Put build.ps1 into the project root (next to pom.xml)." }
if (-not (Test-Path (Join-Path $resRoot 'plugin.yml'))) { Fail "plugin.yml not found in $resRoot" }

# ---------------------------------------------------------------- dependencies
if (-not $LeafJar) {
    $f = Get-ChildItem -LiteralPath $ApiDir -Filter 'leaf*.jar' -ErrorAction SilentlyContinue | Sort-Object LastWriteTime -Descending | Select-Object -First 1
    if ($f) { $LeafJar = $f.FullName }
}
if (-not $PapiJar) {
    $f = Get-ChildItem -LiteralPath $ApiDir -Filter 'PlaceholderAPI*.jar' -ErrorAction SilentlyContinue | Sort-Object LastWriteTime -Descending | Select-Object -First 1
    if ($f) { $PapiJar = $f.FullName }
}
if (-not $LeafJar -or -not (Test-Path $LeafJar)) { Fail "leaf*.jar not found in '$ApiDir'. Use -LeafJar <path>." }
if (-not $PapiJar -or -not (Test-Path $PapiJar)) { Fail "PlaceholderAPI*.jar not found in '$ApiDir'. Use -PapiJar <path>." }
Info "Leaf:  $LeafJar"
Info "PAPI:  $PapiJar"

# ????? WorldGuard ? WorldEdit
$WgJar = Get-ChildItem -LiteralPath $ApiDir -Filter 'worldguard*.jar' -ErrorAction SilentlyContinue | Sort-Object LastWriteTime -Descending | Select-Object -First 1
$WeJar = Get-ChildItem -LiteralPath $ApiDir -Filter 'worldedit*.jar' -ErrorAction SilentlyContinue | Sort-Object LastWriteTime -Descending | Select-Object -First 1
if ($WgJar) { Info "WorldGuard: $($WgJar.FullName)" } else { Warn "worldguard*.jar not found in '$ApiDir'." }
if ($WeJar) { Info "WorldEdit:  $($WeJar.FullName)" } else { Warn "worldedit*.jar not found in '$ApiDir'." }

$buildDir = Join-Path $Project 'build'
$classes  = Join-Path $buildDir 'classes'
$libDir   = Join-Path $buildDir 'libs-cache'
$outDir   = Join-Path $Project 'target'
New-Item -ItemType Directory -Force -Path $libDir, $outDir | Out-Null
if (Test-Path $classes) { Remove-Item -LiteralPath $classes -Recurse -Force }
New-Item -ItemType Directory -Force -Path $classes | Out-Null

Add-Type -AssemblyName System.IO.Compression.FileSystem

# Paper/Leaf jar and server.jar are often "bundlers": the real classes and libraries live in
# META-INF/versions/*.jar and META-INF/libraries/*.jar. Extract them to a cache and add to classpath.
function Expand-Bundled($jar, $tag) {
    $result = @()
    $zip = [System.IO.Compression.ZipFile]::OpenRead($jar)
    try {
        foreach ($e in $zip.Entries) {
            if ($e.FullName -match '^META-INF/(versions|libraries)/.+\.jar$') {
                $dest = Join-Path $libDir ($tag + '__' + ($e.FullName -replace '[\\/]', '__'))
                if (-not (Test-Path $dest) -or (Get-Item $dest).Length -ne $e.Length) {
                    [System.IO.Compression.ZipFileExtensions]::ExtractToFile($e, $dest, $true)
                }
                $result += $dest
            }
        }
    } finally { $zip.Dispose() }
    return $result
}

$cp = New-Object System.Collections.Generic.List[string]
$cp.Add($LeafJar)
$cp.Add($PapiJar)
if ($WgJar) { $cp.Add($WgJar.FullName) }
if ($WeJar) { $cp.Add($WeJar.FullName) }

foreach ($pair in @(@($LeafJar, 'leaf'), @($ServerJar, 'server'))) {
    $jar = $pair[0]
    if ($jar -and (Test-Path $jar)) {
        $extra = Expand-Bundled $jar $pair[1]
        if ($extra.Count -gt 0) {
            Info ("Bundler {0}: extracted nested jars: {1}" -f (Split-Path $jar -Leaf), $extra.Count)
            foreach ($x in $extra) { $cp.Add($x) }
        }
    }
}
if ($ServerJar -and (Test-Path $ServerJar)) {
    $cp.Add($ServerJar)
} else {
    Warn "server.jar not found ($ServerJar) - building with Leaf and PlaceholderAPI only."
}

# javac must be able to read every class the API refers to (e.g. Guava is referenced by
# EntityDamageEvent). New server bundlers no longer ship Guava, so make sure it is on the classpath.
function Test-JarHasEntry($jar, $entry) {
    try {
        $z = [System.IO.Compression.ZipFile]::OpenRead($jar)
        try { return ($null -ne $z.GetEntry($entry)) } finally { $z.Dispose() }
    } catch { return $false }
}
$hasGuava = $false
if ($GuavaJar -and (Test-Path $GuavaJar)) { $cp.Add($GuavaJar); $hasGuava = $true }
if (-not $hasGuava) {
    foreach ($j in $cp) {
        if (Test-JarHasEntry $j 'com/google/common/base/Function.class') { $hasGuava = $true; break }
    }
}
if (-not $hasGuava) {
    $guava = $null
    $serverDir = ''
    if ($ServerJar) { $serverDir = Split-Path $ServerJar -Parent }
    $searchRoots = @(
        "$env:USERPROFILE\.m2\repository\com\google\guava\guava",
        "$env:USERPROFILE\.gradle\caches\modules-2\files-2.1\com.google.guava\guava",
        $serverDir, $ApiDir
    )
    foreach ($sr in $searchRoots) {
        if ($sr -and (Test-Path $sr)) {
            $g = Get-ChildItem -LiteralPath $sr -Recurse -Filter 'guava-*.jar' -ErrorAction SilentlyContinue |
                 Where-Object { $_.Name -notmatch 'sources|javadoc' } | Sort-Object LastWriteTime -Descending | Select-Object -First 1
            if ($g) { $guava = $g.FullName; break }
        }
    }
    if (-not $guava) {
        $guava = Join-Path $libDir 'guava-33.4.8-jre.jar'
        if (-not (Test-Path $guava)) {
            Info 'Guava not found locally - downloading from Maven Central...'
            try {
                [Net.ServicePointManager]::SecurityProtocol = [Net.SecurityProtocolType]::Tls12
                Invoke-WebRequest -UseBasicParsing -Uri 'https://repo1.maven.org/maven2/com/google/guava/guava/33.4.8-jre/guava-33.4.8-jre.jar' -OutFile $guava
            } catch {
                $guava = $null
                Warn "Could not download Guava: $($_.Exception.Message)"
            }
        }
    }
    if ($guava -and (Test-Path $guava)) {
        Info "Guava (compile-only): $guava"
        $cp.Add($guava)
    } else {
        Warn 'Guava is not available - compilation will probably fail. Pass -GuavaJar <path to guava-*.jar>.'
    }
}

# ---------------------------------------------------------------- compile
$sources = Get-ChildItem -LiteralPath $srcRoot -Recurse -Filter '*.java' | ForEach-Object { $_.FullName }
if (-not $sources) { Fail "No .java files in $srcRoot." }
Info "Source files: $($sources.Count)"

$utf8 = New-Object System.Text.UTF8Encoding($false)
$srcFile = Join-Path $buildDir 'sources.txt'
$cpFile  = Join-Path $buildDir 'classpath.txt'
[System.IO.File]::WriteAllLines($srcFile, [string[]]($sources | ForEach-Object { '"' + ($_ -replace '\\', '/') + '"' }), $utf8)
$cpString = ($cp | ForEach-Object { $_ -replace '\\', '/' }) -join ';'
[System.IO.File]::WriteAllLines($cpFile, [string[]]@('-cp', ('"' + $cpString + '"')), $utf8)

function Invoke-Javac([int]$rel) {
    $a = @('-encoding', 'UTF-8', '--release', "$rel", '-proc:none', '-Xlint:-options', '-Xmaxerrs', '200',
           '-d', $classes, "@$cpFile", "@$srcFile")
    $o = & $javac @a 2>&1 | ForEach-Object { $_.ToString() } | Where-Object { $_ -notmatch '^Picked up ' }
    return @{ Code = $LASTEXITCODE; Out = @($o) }
}

Info "Compiling (release $Release)..."
$r = Invoke-Javac $Release

if ($r.Code -ne 0 -and (($r.Out -join "`n") -match 'wrong version|invalid source release|invalid target release') -and $jdk.Major -ge 25 -and $Release -lt 25) {
    Warn 'API was built for a newer Java - retrying with release 25...'
    $Release = 25
    $r = Invoke-Javac $Release
}

$r.Out | ForEach-Object {
    if ($_ -match 'error:')       { Write-Host $_ -ForegroundColor Red }
    elseif ($_ -match 'warning:') { Write-Host $_ -ForegroundColor Yellow }
    else                          { Write-Host $_ }
}

if ($r.Code -ne 0) {
    $all = $r.Out -join "`n"
    Write-Host ''
    if ($all -match 'package (org\.bukkit|io\.papermc|net\.kyori)[\w.]* does not exist') {
        Warn 'Bukkit/Paper/Adventure classes not found. The leaf jar may be a bundler without usable nested jars.'
        Warn "Check the leaf-*.jar in '$ApiDir' or pass it explicitly with -LeafJar."
    }
    if ($all -match 'class file for [\w.]+ not found') {
        Warn 'A library class referenced by the API is missing from the classpath (see message above). Add that jar via the server libraries or place it in the ApiDir folder.'
    }
    if ($all -match 'wrong version') {
        Warn "JDK 25 is required (current: $($jdk.Major)). Install JDK 25 and run again."
    }
    Fail 'Compilation failed (see errors above).'
}
Ok 'Compilation OK.'

# ---------------------------------------------------------------- resources
Copy-Item -Path (Join-Path $resRoot '*') -Destination $classes -Recurse -Force

$pluginYml = Join-Path $resRoot 'plugin.yml'
$name = 'QQShield'; $ver = '1.0.0'; $main = ''
$quoteChars = [char[]]@([char]39, [char]34)
$m = Select-String -LiteralPath $pluginYml -Pattern '^name:\s*(\S+)' | Select-Object -First 1
if ($m) { $name = $m.Matches[0].Groups[1].Value.Trim($quoteChars) }
$m = Select-String -LiteralPath $pluginYml -Pattern '^version:\s*(\S+)' | Select-Object -First 1
if ($m) { $ver = $m.Matches[0].Groups[1].Value.Trim($quoteChars) }
$m = Select-String -LiteralPath $pluginYml -Pattern '^main:\s*(\S+)' | Select-Object -First 1
if ($m) { $main = $m.Matches[0].Groups[1].Value.Trim($quoteChars) }

if ($main) {
    $mainClass = Join-Path $classes (($main -replace '\.', '\') + '.class')
    if (-not (Test-Path $mainClass)) { Fail "Main class $main from plugin.yml was not found among compiled classes." }
}

# ---------------------------------------------------------------- package
$outJar = Join-Path $outDir ("{0}-{1}.jar" -f $name, $ver)
if (Test-Path $outJar) { Remove-Item -LiteralPath $outJar -Force }
$jo = & $jarTool --create --file $outJar -C $classes . 2>&1 | ForEach-Object { $_.ToString() } | Where-Object { $_ -notmatch '^Picked up ' }
if ($LASTEXITCODE -ne 0 -or -not (Test-Path $outJar)) { $jo | ForEach-Object { Write-Host $_ }; Fail 'Failed to create the jar.' }

$zip = [System.IO.Compression.ZipFile]::OpenRead($outJar)
try {
    $names = $zip.Entries | ForEach-Object { $_.FullName }
    $classCount = @($names | Where-Object { $_ -like '*.class' }).Count
    foreach ($need in @('plugin.yml', 'config.yml', 'lang.yml')) {
        if ($names -notcontains $need) { Warn "Jar does not contain $need" }
    }
} finally { $zip.Dispose() }

$size = [math]::Round((Get-Item $outJar).Length / 1KB, 1)
Write-Host ''
Ok "DONE: $outJar  ($size KB, classes: $classCount)"

if ($Deploy) {
    if (Test-Path $Deploy) {
        Copy-Item -LiteralPath $outJar -Destination $Deploy -Force
        Ok "Copied to: $Deploy"
    } else {
        Warn "-Deploy folder not found: $Deploy"
    }
}
exit 0