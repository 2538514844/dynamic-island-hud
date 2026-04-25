$ErrorActionPreference = "Stop"

$ProjectRoot = Split-Path -Parent $PSScriptRoot
$LocalJdkHome = Join-Path $ProjectRoot ".gradle\local-jdk-21"
$TempJdkHome = Join-Path $env:TEMP "temurin-jdk-21"
$JdkDownloadUrl = "https://api.adoptium.net/v3/binary/latest/21/ga/windows/x64/jdk/hotspot/normal/eclipse"

function Get-JavaMajorVersion {
	param([string] $JavaExe)

	if (-not (Test-Path $JavaExe)) {
		return $null
	}

	$VersionOutput = cmd /c "`"$JavaExe`" -version 2>&1"
	$VersionLine = ($VersionOutput | Select-Object -First 1) -as [string]
	if ($VersionLine -match '"(?<version>[0-9]+)(\.|")') {
		return [int] $Matches.version
	}

	return $null
}

function Find-Jdk21 {
	$Candidates = @()

	if ($env:JAVA_HOME) {
		$Candidates += $env:JAVA_HOME
	}

	$Candidates += $LocalJdkHome
	$Candidates += $TempJdkHome
	$Candidates += "C:\Program Files\Eclipse Adoptium"
	$Candidates += "C:\Program Files\Java"

	foreach ($Candidate in $Candidates) {
		if (-not (Test-Path $Candidate)) {
			continue
		}

		if (Test-Path (Join-Path $Candidate "bin\java.exe")) {
			$Version = Get-JavaMajorVersion (Join-Path $Candidate "bin\java.exe")
			if ($Version -ge 21) {
				return $Candidate
			}
		}

		Get-ChildItem -Path $Candidate -Directory -ErrorAction SilentlyContinue |
			ForEach-Object {
				$JavaExe = Join-Path $_.FullName "bin\java.exe"
				$Version = Get-JavaMajorVersion $JavaExe
				if ($Version -ge 21) {
					return $_.FullName
				}
			}
	}

	return $null
}

function Install-LocalJdk21 {
	$JavaExe = Join-Path $LocalJdkHome "bin\java.exe"
	if ((Get-JavaMajorVersion $JavaExe) -ge 21) {
		return $LocalJdkHome
	}

	Write-Host "Java 21 not found. Downloading a local Temurin JDK 21..." -ForegroundColor Yellow

	$DownloadsDir = Join-Path $ProjectRoot ".gradle\downloads"
	$ExtractDir = Join-Path $ProjectRoot ".gradle\jdk-extract"
	$ZipPath = Join-Path $DownloadsDir "temurin-jdk-21-windows-x64.zip"

	New-Item -ItemType Directory -Force -Path $DownloadsDir | Out-Null

	if (-not (Test-Path $ZipPath)) {
		Invoke-WebRequest -Uri $JdkDownloadUrl -OutFile $ZipPath
	}

	if (Test-Path $ExtractDir) {
		Remove-Item -LiteralPath $ExtractDir -Recurse -Force
	}
	New-Item -ItemType Directory -Force -Path $ExtractDir | Out-Null

	Expand-Archive -Path $ZipPath -DestinationPath $ExtractDir -Force
	$ExtractedJdk = Get-ChildItem -Path $ExtractDir -Directory | Select-Object -First 1
	if ($null -eq $ExtractedJdk) {
		throw "Could not find extracted JDK directory."
	}

	if (Test-Path $LocalJdkHome) {
		Remove-Item -LiteralPath $LocalJdkHome -Recurse -Force
	}
	Move-Item -LiteralPath $ExtractedJdk.FullName -Destination $LocalJdkHome
	Remove-Item -LiteralPath $ExtractDir -Recurse -Force

	return $LocalJdkHome
}

Set-Location $ProjectRoot

$JdkHome = Find-Jdk21
if (-not $JdkHome) {
	$JdkHome = Install-LocalJdk21
}

$env:JAVA_HOME = $JdkHome
$env:Path = (Join-Path $JdkHome "bin") + ";" + $env:Path

Write-Host "Using Java:" -ForegroundColor Cyan
cmd /c "java -version 2>&1"

Write-Host ""
Write-Host "Building Dynamic Island HUD..." -ForegroundColor Cyan
& (Join-Path $ProjectRoot "gradlew.bat") build
if ($LASTEXITCODE -ne 0) {
	exit $LASTEXITCODE
}

Write-Host ""
Write-Host "Jar ready: $ProjectRoot\build\libs\dynamic-island-1.0.0.jar" -ForegroundColor Green
