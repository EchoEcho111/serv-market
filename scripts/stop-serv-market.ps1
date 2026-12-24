$ErrorActionPreference = 'SilentlyContinue'

Add-Type -AssemblyName System.Windows.Forms
Add-Type -AssemblyName System.Drawing

$ProjectRoot = Split-Path -Parent $PSScriptRoot
$LogDir      = Join-Path $ProjectRoot 'logs'
$PidFile     = Join-Path $LogDir 'pids.json'
$Ports       = @(8080, 5173)

function Stop-ProcessTree([int]$ParentPid) {
    if ($ParentPid -le 4) { return }
    $children = Get-CimInstance Win32_Process -Filter "ParentProcessId = $ParentPid" -ErrorAction SilentlyContinue
    foreach ($child in $children) {
        Stop-ProcessTree -ParentPid $child.ProcessId
    }
    Stop-Process -Id $ParentPid -Force -ErrorAction SilentlyContinue
}

$stoppedAny = $false

# 1. Stop PIDs recorded by launcher
if (Test-Path $PidFile) {
    try {
        $saved = Get-Content $PidFile -Raw | ConvertFrom-Json
        foreach ($procId in @($saved.backend, $saved.frontend)) {
            if ($procId -and (Get-Process -Id $procId -ErrorAction SilentlyContinue)) {
                Stop-ProcessTree -ParentPid ([int]$procId)
                $stoppedAny = $true
            }
        }
    } catch {}
    Remove-Item $PidFile -Force -ErrorAction SilentlyContinue
}

# 2. Also clean up any remaining listeners on 8080 / 5173
foreach ($port in $Ports) {
    $conns = Get-NetTCPConnection -LocalPort $port -State Listen -ErrorAction SilentlyContinue
    if ($conns) {
        $procIds = $conns | Select-Object -ExpandProperty OwningProcess -Unique
        foreach ($procId in $procIds) {
            if ($procId -le 4) { continue }
            Stop-ProcessTree -ParentPid ([int]$procId)
            $stoppedAny = $true
        }
    }
}

# Brief native Windows balloon notification (no console window)
$tray = $null
try {
    $tray = New-Object System.Windows.Forms.NotifyIcon
    $tray.Icon = [System.Drawing.SystemIcons]::Information
    $tray.Text = '营销及服务一体化管理系统'
    $tray.Visible = $true
    $msg = if ($stoppedAny) { '前后端服务已停止，8080 / 5173 端口已释放。' } else { '当前没有正在运行的服务。' }
    $tray.ShowBalloonTip(2500, '营销及服务一体化管理系统', $msg, [System.Windows.Forms.ToolTipIcon]::Info)
    Start-Sleep -Milliseconds 2200
} finally {
    if ($tray) {
        $tray.Visible = $false
        $tray.Dispose()
    }
}
