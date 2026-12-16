param(
  [Parameter(Mandatory=$true)][string]$Keystore,
  [string]$BuildTools = "$env:LOCALAPPDATA\Android\Sdk\build-tools\36.0.0"
)
$ErrorActionPreference = 'Stop'
$baseName = 'PeanutsNative_0.2.2.1_KO2_v1'
$apk = Join-Path $PSScriptRoot ($baseName + '_unsigned.apk')
$outFile = Join-Path $PSScriptRoot ($baseName + '.apk')
$expected = 'bd4fe96ecfd47926d79fe5adad33b012c297ea8e68190fc8a62b842a02f5d528'
$report = Get-Content -Raw (Join-Path $PSScriptRoot 'verification.json') | ConvertFrom-Json
if ((Get-FileHash $apk -Algorithm SHA256).Hash -ne $report.apk_sha256) { throw 'Candidate hash mismatch' }
if (Test-Path $outFile) { throw 'Signed APK already exists' }
$tempDir = New-Item -ItemType Directory -Path (Join-Path $PSScriptRoot ([guid]::NewGuid().ToString()))
try {
  $aligned = Join-Path $tempDir.FullName 'aligned.apk'
  $signed = Join-Path $tempDir.FullName 'signed.apk'
  $align = Join-Path $BuildTools 'zipalign.exe'
  $sign = Join-Path $BuildTools 'apksigner.bat'
  & $align -P 16 4 $apk $aligned
  if ($LASTEXITCODE) { throw 'Alignment failed' }
  & $sign sign --ks $Keystore --ks-key-alias peanuts-ko2 --out $signed $aligned
  if ($LASTEXITCODE) { throw 'Signing failed' }
  $details = & $sign verify --verbose --print-certs $signed
  if ($LASTEXITCODE -or ($details -notcontains "Signer #1 certificate SHA-256 digest: $expected")) { throw 'KO2 signer verification failed' }
  & $align -c -P 16 4 $signed
  if ($LASTEXITCODE) { throw 'Alignment verification failed' }
  Move-Item -LiteralPath $signed -Destination $outFile
  Get-FileHash $outFile -Algorithm SHA256
} finally {
  Remove-Item -LiteralPath $tempDir.FullName -Recurse -Force
}
