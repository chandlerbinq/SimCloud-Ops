param(
  [string]$ApiBase = "http://localhost:8080/api/v1",
  [string]$AdminUser = "admin",
  [string]$AdminPassword = "admin123"
)

$ErrorActionPreference = "Stop"

function Invoke-ApiJson {
  param([string]$Method, [string]$Url, $Body = $null, [hashtable]$Headers = @{})
  if ($null -eq $Body) {
    return Invoke-RestMethod -Method $Method -Uri $Url -Headers $Headers
  }
  $json = $Body | ConvertTo-Json -Depth 8
  $bytes = [System.Text.Encoding]::UTF8.GetBytes($json)
  return Invoke-RestMethod -Method $Method -Uri $Url -Headers $Headers -ContentType "application/json; charset=utf-8" -Body $bytes
}

$login = Invoke-ApiJson -Method Post -Url "$ApiBase/auth/login" -Body @{
  username = $AdminUser
  password = $AdminPassword
}
if ($login.code -ne 0) {
  Write-Host ("Login failed: code=" + $login.code + " message=" + $login.message)
  exit 1
}
$headers = @{ Authorization = "Bearer $($login.data.token)" }

$schema = @'
appCode: slurm-smoke
versions:
  - "1.0"
parameters:
  - id: JOB_NAME
    label: Job Name
    type: text
    required: true
    defaultValue: instabox_smoke
  - id: NCPU
    label: CPU Count
    type: select
    options: ["1", "2", "4"]
    defaultValue: "2"
  - id: QUEUE
    label: Partition
    type: select
    options: ["batch", "debug"]
    defaultValue: "batch"
  - id: CASE_DIR
    label: Work Dir
    type: text
    required: true
    defaultValue: /data/slurm-smoke
rules: []
'@

$scriptTemplate = @'
#!/usr/bin/env bash
set -euo pipefail
echo "[SimCloud] job=${JOB_NAME} version=${VERSION} ncpu=${NCPU}"
echo "host=$(hostname) date=$(date)"
sleep 3
echo "smoke test done"
'@

$tpl = Invoke-ApiJson -Method Post -Url "$ApiBase/apps" -Headers $headers -Body @{
  appCode        = "slurm-smoke"
  appName        = "InstaBox Slurm Smoke Test"
  category       = "SMOKE"
  schedulerType  = "SLURM"
  schemaYaml     = $schema
  scriptTemplate = $scriptTemplate
  enabled        = $true
}
if ($tpl.code -ne 0) {
  Write-Host ("Save template failed: code=" + $tpl.code + " message=" + $tpl.message)
  exit 1
}
Write-Host ("Template saved: " + $tpl.data.appCode + " schedulerType=" + $tpl.data.schedulerType)

$jobKey = "instabox-smoke-" + (Get-Date -Format "yyyyMMddHHmmss")
$resp = Invoke-ApiJson -Method Post -Url "$ApiBase/jobs" -Headers $headers -Body @{
  jobKey         = $jobKey
  appCode        = "slurm-smoke"
  appVersion     = "1.0"
  consoleSupport = $false
  submittedBy    = $AdminUser
  params         = @{
    JOB_NAME = "instabox-smoke"
    NCPU     = "2"
    QUEUE    = "batch"
    CASE_DIR = "/data/slurm-smoke"
  }
}
if ($resp.code -ne 0) {
  Write-Host ("Submit failed: code=" + $resp.code + " message=" + $resp.message)
  exit 1
}

$jobId = $resp.data.id
Write-Host ("Submitted jobId=" + $jobId + " externalJobId=" + $resp.data.externalJobId + " status=" + $resp.data.status)

for ($i = 0; $i -lt 8; $i++) {
  Start-Sleep -Seconds 2
  $sync = Invoke-ApiJson -Method Post -Url "$ApiBase/jobs/$jobId/sync" -Headers $headers
  if ($sync.code -ne 0) {
    Write-Host ("Sync failed: code=" + $sync.code + " message=" + $sync.message)
    break
  }
  Write-Host ("sync[" + $i + "] status=" + $sync.data.status + " externalJobId=" + $sync.data.externalJobId)
  if ($sync.data.status -eq "SUCCEEDED" -or $sync.data.status -eq "FAILED" -or $sync.data.status -eq "CANCELLED") {
    break
  }
}

$logs = Invoke-ApiJson -Method Get -Url "$ApiBase/jobs/$jobId/logs?maxLines=100" -Headers $headers
if ($logs.code -eq 0) {
  Write-Host "--- job logs ---"
  $logs.data | ForEach-Object { Write-Host $_ }
} else {
  Write-Host ("Get logs failed: code=" + $logs.code + " message=" + $logs.message)
}
