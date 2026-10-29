# Run in PowerShell from the project directory: powershell -ExecutionPolicy Bypass -File .\gradle-jdk-fix.ps1
$ErrorActionPreference = 'Stop'
$project = Split-Path -Parent $MyInvocation.MyCommand.Path
$candidates = @()
if ($env:JAVA_HOME) { $candidates += $env:JAVA_HOME }
$candidates += @(
  'C:\Program Files\Eclipse Adoptium\jdk-17*',
  'C:\Program Files\Eclipse Adoptium\jdk-21*',
  'C:\Program Files\Java\jdk-17*',
  'C:\Program Files\Java\jdk-21*',
  'C:\Program Files\Microsoft\jdk-17*',
  'C:\Program Files\Microsoft\jdk-21*',
  'C:\Program Files\Android\Android Studio\jbr'
)
$found = $null
foreach ($entry in $candidates) {
  foreach ($dir in @(Get-Item -Path $entry -ErrorAction SilentlyContinue)) {
    $java = Join-Path $dir.FullName 'bin\java.exe'
    if (-not (Test-Path $java)) { continue }
    $v = & $java -version 2>&1 | Out-String
    if ($v -match 'version "(17|21|25)\.' -or $v -match 'openjdk (17|21|25)\.') {
      $found = $dir.FullName
      break
    }
  }
  if ($found) { break }
}
if (-not $found) {
  Write-Host 'Compatible JDK 17 or 21 not found. Install JDK 17 in Android Studio: Settings > Build Tools > Gradle > Gradle JDK > Download JDK.' -ForegroundColor Yellow
  exit 1
}
$normalized = $found.Replace('\','/').Replace(':','\:')
New-Item -ItemType Directory -Force -Path (Join-Path $project '.gradle') | Out-Null
Set-Content -Path (Join-Path $project '.gradle\config.properties') -Value "java.home=$normalized" -Encoding ASCII
Write-Host "Gradle JDK configured: $found" -ForegroundColor Green
Write-Host 'In Android Studio choose Gradle JDK = GRADLE_LOCAL_JAVA_HOME, then Sync Project.'

