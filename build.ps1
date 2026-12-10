param(
  [string]$NativeJar,
  [string]$NativeDll,
  [string]$Output,
  [switch]$Test
)
$ErrorActionPreference = 'Stop'
$python = Get-Command python -CommandType Application -ErrorAction SilentlyContinue | Select-Object -First 1
if (!$python) { $python = Get-Command py -CommandType Application -ErrorAction Stop | Select-Object -First 1 }
$invokeArgs = @()
if ($python.Name -in @('py', 'py.exe')) { $invokeArgs += '-3' }
$invokeArgs += (Join-Path $PSScriptRoot 'tools/build.py')
if ($NativeJar) { $invokeArgs += @('--native-jar', $NativeJar) }
if ($NativeDll) { $invokeArgs += @('--native-dll', $NativeDll) }
if ($Output) { $invokeArgs += @('--output', $Output) }
if ($Test) { $invokeArgs += '--test' }
& $python.Source @invokeArgs
if ($LASTEXITCODE -ne 0) { throw "Build failed with exit code $LASTEXITCODE." }
