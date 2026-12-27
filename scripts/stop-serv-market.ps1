param(
    [switch]$Silent
)

$ErrorActionPreference = 'SilentlyContinue'

if (-not $Silent) {
    Add-Type -AssemblyName System.Windows.Forms
    Add-Type -AssemblyName System.Drawing
}

$ProjectRoot = Split-Path -Parent $PSScriptRoot
$BackendDir  = Join-Path $ProjectRoot 'backend'
$FrontendDir = Join-Path $ProjectRoot 'frontend'
$LogDir      = Join-Path $ProjectRoot 'logs'
$PidFile     = Join-Path $LogDir 'pids.json'

function Test-IsOurProcess([int]$ProcessId, [string]$Kind) {
    if ($ProcessId -le 4) { return $false }
    $baseProc = Get-Process -Id $ProcessId -ErrorAction SilentlyContinue
    if (-not $baseProc) { return $false }

    $cmd = $null
    try {
        $cimProc = Get-CimInstance Win32_Process -Filter "ProcessId = $ProcessId" -ErrorAction Stop
        if ($cimProc) { $cmd = $cimProc.CommandLine }
    } catch {}

    if ($cmd) {
        if ($Kind -eq 'backend') {
            return ($cmd -like "*$BackendDir*" -and ($cmd -like '*serv-market-backend*' -or $cmd -like '*ServMarketApplication*'))
        }
        if ($Kind -eq 'frontend') {
            return ($cmd -like '*vite*' -and $cmd -like "*$FrontendDir*")
        }
        return $false
    }

    if ($Kind -eq 'backend')  { return ($baseProc.ProcessName -eq 'java') }
    if ($Kind -eq 'frontend') { return ($baseProc.ProcessName -eq 'node') }
    return $false
}

function Stop-ProcessTree([int]$ParentPid) {
    if ($ParentPid -le 4) { return }
    try {
        $children = Get-CimInstance Win32_Process -Filter "ParentProcessId = $ParentPid" -ErrorAction Stop
        foreach ($child in $children) {
            Stop-ProcessTree -ParentPid $child.ProcessId
        }
    } catch {}
    Stop-Process -Id $ParentPid -Force -ErrorAction SilentlyContinue
}

$stoppedAny = $false
$freedPorts = New-Object System.Collections.Generic.List[string]

# 1. Stop PIDs recorded by launcher (strictly verifying process identity first)
if (Test-Path $PidFile) {
    try {
        $saved = Get-Content $PidFile -Raw | ConvertFrom-Json
        if ($saved.backend -and (Test-IsOurProcess -ProcessId ([int]$saved.backend) -Kind 'backend')) {
            Stop-ProcessTree -ParentPid ([int]$saved.backend)
            $stoppedAny = $true
            if ($saved.backendPort) { $freedPorts.Add("$($saved.backendPort)") }
        }
        if ($saved.frontend -and (Test-IsOurProcess -ProcessId ([int]$saved.frontend) -Kind 'frontend')) {
            Stop-ProcessTree -ParentPid ([int]$saved.frontend)
            $stoppedAny = $true
            if ($saved.frontendPort) { $freedPorts.Add("$($saved.frontendPort)") }
        }
    } catch {}
    Remove-Item $PidFile -Force -ErrorAction SilentlyContinue
}

# 2. Clean up any orphaned serv-market processes by command-line identity ONLY (never kills other projects by port)
$allProcs = @()
try {
    $allProcs = Get-CimInstance Win32_Process -ErrorAction Stop
} catch {}
foreach ($p in $allProcs) {
    if ($p.ProcessId -le 4 -or -not $p.CommandLine) { continue }
    $cmd = $p.CommandLine
    $isOurBackend  = ($cmd -like "*$BackendDir*") -and (($cmd -like '*serv-market-backend*.jar*') -or ($cmd -like '*ServMarketApplication*'))
    $isOurFrontend = ($cmd -like '*vite*') -and ($cmd -like "*$FrontendDir*")
    if ($isOurBackend -or $isOurFrontend) {
        Stop-ProcessTree -ParentPid ([int]$p.ProcessId)
        $stoppedAny = $true
    }
}

$portSummary = if ($freedPorts.Count -gt 0) {
    "端口 $($freedPorts -join ' / ') 已释放。"
} else {
    '仅停止本项目进程，未影响其他项目。'
}

$msg = if ($stoppedAny) { "前后端服务已停止，$portSummary" } else { '当前没有正在运行的 serv-market 服务。' }

if ($Silent) {
    Write-Output $msg
    exit 0
}

# Brief native Windows balloon notification (no console window)
$tray = $null
try {
    $tray = New-Object System.Windows.Forms.NotifyIcon
    $tray.Icon = [System.Drawing.SystemIcons]::Information
    $tray.Text = '营销及服务一体化管理系统'
    $tray.Visible = $true
    $tray.ShowBalloonTip(2500, '营销及服务一体化管理系统', $msg, [System.Windows.Forms.ToolTipIcon]::Info)
    Start-Sleep -Milliseconds 2200
} finally {
    if ($tray) {
        $tray.Visible = $false
        $tray.Dispose()
    }
}
