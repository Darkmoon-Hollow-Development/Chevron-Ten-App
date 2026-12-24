# Prepares a new release: bumps the version, commits and tags it. You push it afterwards.
# Usage (from the project folder):   .\scripts\release.ps1 1.0.1
# Before running: add a "## [1.0.1] - <date>" section to CHANGELOG.md.
param([Parameter(Mandatory = $true)][string]$Version)
$ErrorActionPreference = 'Stop'
Set-Location (Join-Path $PSScriptRoot '..')

if ($Version -notmatch '^\d+\.\d+\.\d+$') { throw "Use a version like 1.0.1" }
if (-not (Select-String -Path CHANGELOG.md -Pattern "^## \[$([regex]::Escape($Version))\]" -Quiet)) {
  throw "CHANGELOG.md has no '## [$Version]' section yet. Add the notes first."
}
if (git status --porcelain -- . ':!CHANGELOG.md') { throw "You have uncommitted changes other than CHANGELOG.md. Commit them first." }
if (git tag --list "v$Version") { throw "Tag v$Version already exists." }

$props = Get-Content version.properties
$code = [int](($props | Where-Object { $_ -match '^VERSION_CODE=' }) -replace 'VERSION_CODE=', '') + 1
$props = $props -replace '^VERSION_NAME=.*', "VERSION_NAME=$Version" -replace '^VERSION_CODE=.*', "VERSION_CODE=$code"
Set-Content -Path version.properties -Value $props

git add version.properties CHANGELOG.md
git commit -m "Release v$Version"
git tag -a "v$Version" -m "Chevron Ten app v$Version"
Write-Host ""
Write-Host "Ready: v$Version (version code $code)." -ForegroundColor Green
Write-Host "Push it with:   git push origin main --follow-tags"
