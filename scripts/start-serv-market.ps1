param(
    [switch]$NoBrowser
)

$ErrorActionPreference = 'Stop'

Add-Type -AssemblyName System.Windows.Forms
Add-Type -AssemblyName System.Drawing

$ProjectRoot = Split-Path -Parent $PSScriptRoot
$BackendDir  = Join-Path $ProjectRoot 'backend'
$FrontendDir = Join-Path $ProjectRoot 'frontend'
$LogDir      = Join-Path $ProjectRoot 'logs'
$PidFile     = Join-Path $LogDir 'pids.json'

$BackendPort  = 8080
$FrontendPort = 5173
$HealthUrl    = "http://127.0.0.1:$BackendPort/api/system/health"
$FrontendPing = "http://127.0.0.1:$FrontendPort/"
$FrontendUrl  = "http://localhost:$FrontendPort"

$script:TrayIcon = $null

function Show-Notice([string]$Title, [string]$Message, [int]$TimeoutMs = 3000) {
    try {
        if (-not $script:TrayIcon) {
            $script:TrayIcon = New-Object System.Windows.Forms.NotifyIcon
            $script:TrayIcon.Icon = [System.Drawing.SystemIcons]::Application
            $script:TrayIcon.Text = '营销及服务一体化管理系统'
            $script:TrayIcon.Visible = $true
        }
        $script:TrayIcon.ShowBalloonTip($TimeoutMs, $Title, $Message, [System.Windows.Forms.ToolTipIcon]::Info)
    } catch {}
}

function Show-ErrorDialog([string]$Message) {
    [void][System.Windows.Forms.MessageBox]::Show(
        $Message,
        '营销及服务一体化管理系统 - 启动失败',
        [System.Windows.Forms.MessageBoxButtons]::OK,
        [System.Windows.Forms.MessageBoxIcon]::Error
    )
}

function Test-HttpOk([string]$Url) {
    try {
        $req = [System.Net.HttpWebRequest]::Create($Url)
        $req.Timeout = 350
        $req.Method = 'GET'
        $resp = $req.GetResponse()
        $code = [int]$resp.StatusCode
        $resp.Close()
        return ($code -ge 200 -and $code -lt 400)
    } catch {
        return $false
    }
}

function Test-PortOpen([int]$Port) {
    $client = $null
    try {
        $client = New-Object System.Net.Sockets.TcpClient
        $iar = $client.BeginConnect('127.0.0.1', $Port, $null, $null)
        if ($iar.AsyncWaitHandle.WaitOne(150, $false)) {
            $client.EndConnect($iar)
            return $true
        }
        return $false
    } catch {
        return $false
    } finally {
        if ($client) { $client.Dispose() }
    }
}

function Resolve-MavenCommand {
    $cmd = Get-Command mvn.cmd -ErrorAction SilentlyContinue
    if ($cmd) { return $cmd.Source }

    $cmdAny = Get-Command mvn -CommandType Application -ErrorAction SilentlyContinue | Select-Object -First 1
    if ($cmdAny) { return $cmdAny.Source }

    $candidates = @()
    if ($env:MAVEN_HOME) { $candidates += (Join-Path $env:MAVEN_HOME 'bin\mvn.cmd') }
    if ($env:M2_HOME)    { $candidates += (Join-Path $env:M2_HOME 'bin\mvn.cmd') }
    $candidates += Join-Path $env:USERPROFILE 'Desktop\station\apache-maven-3.9.11\bin\mvn.cmd'

    foreach ($p in $candidates) {
        if ($p -and (Test-Path $p)) { return $p }
    }
    return $null
}

function Get-LatestWriteTime([string[]]$Paths) {
    $latest = [datetime]::MinValue
    foreach ($p in $Paths) {
        if (-not (Test-Path $p)) { continue }
        $item = Get-Item $p
        if (-not $item.PSIsContainer) {
            if ($item.LastWriteTime -gt $latest) { $latest = $item.LastWriteTime }
        } else {
            $top = Get-ChildItem -Path $p -Recurse -File -ErrorAction SilentlyContinue |
                Sort-Object LastWriteTime -Descending |
                Select-Object -First 1
            if ($top -and $top.LastWriteTime -gt $latest) { $latest = $top.LastWriteTime }
        }
    }
    return $latest
}

function Get-BackendJar {
    $targetDir = Join-Path $BackendDir 'target'
    if (-not (Test-Path $targetDir)) { return $null }
    return Get-ChildItem -Path $targetDir -Filter '*.jar' -ErrorAction SilentlyContinue |
        Where-Object { $_.Name -notlike '*.original' } |
        Sort-Object LastWriteTime -Descending |
        Select-Object -First 1
}

# Prevent duplicate concurrent launches
$createdNew = $false
$mutex = New-Object System.Threading.Mutex($true, 'Local\ServMarketFastLauncher', [ref]$createdNew)
if (-not $createdNew) {
    exit 0
}

try {
    if (-not (Test-Path $LogDir)) {
        New-Item -ItemType Directory -Path $LogDir -Force | Out-Null
    }

    # Fast path: already running -> open browser immediately
    if ((Test-HttpOk $HealthUrl) -and (Test-PortOpen $FrontendPort)) {
        Start-Process $FrontendUrl | Out-Null
        exit 0
    }

    Show-Notice '营销及服务一体化管理系统' '正在后台快速启动，请稍候（约 5 秒）...' 4000

    $pids = @{ backend = $null; frontend = $null }
    if (Test-Path $PidFile) {
        try {
            $old = Get-Content $PidFile -Raw | ConvertFrom-Json
            if ($old.backend)  { $pids.backend  = $old.backend }
            if ($old.frontend) { $pids.frontend = $old.frontend }
        } catch {}
    }

    # 1. Start Frontend (direct node + vite.js, ~0.9s, zero popup window)
    if (-not (Test-PortOpen $FrontendPort)) {
        $nodeCmd = Get-Command node.exe -ErrorAction SilentlyContinue
        if (-not $nodeCmd) {
            Show-ErrorDialog '未检测到 Node.js（node.exe），请先安装 Node.js。'
            exit 1
        }

        $viteJs = Join-Path $FrontendDir 'node_modules\vite\bin\vite.js'
        if (-not (Test-Path $viteJs)) {
            $pnpmCmd = Get-Command pnpm.cmd -ErrorAction SilentlyContinue
            $npmCmd  = Get-Command npm.cmd  -ErrorAction SilentlyContinue
            $mgrPath = if ($pnpmCmd) { $pnpmCmd.Source } elseif ($npmCmd) { $npmCmd.Source } else { $null }
            if (-not $mgrPath) {
                Show-ErrorDialog '缺少前端依赖且未检测到 pnpm/npm，请先安装依赖。'
                exit 1
            }
            Show-Notice '营销及服务一体化管理系统' '首次启动正在后台安装前端依赖，请稍候...' 5000
            $inst = Start-Process -FilePath $mgrPath -ArgumentList 'install' `
                -WorkingDirectory $FrontendDir -WindowStyle Hidden -Wait -PassThru `
                -RedirectStandardOutput (Join-Path $LogDir 'frontend-install.log') `
                -RedirectStandardError  (Join-Path $LogDir 'frontend-install-err.log')
            if ($inst.ExitCode -ne 0 -or -not (Test-Path $viteJs)) {
                Show-ErrorDialog "前端依赖安装失败，请查看日志：`r`n$LogDir\frontend-install-err.log"
                exit 1
            }
        }

        # Use fast prebuilt `vite preview` when dist is up-to-date; fall back to `vite` dev when src is newer
        $distIndex = Join-Path $FrontendDir 'dist\index.html'
        $feSrcLatest = Get-LatestWriteTime @(
            (Join-Path $FrontendDir 'src'),
            (Join-Path $FrontendDir 'index.html'),
            (Join-Path $FrontendDir 'vite.config.ts')
        )
        $usePreview = (Test-Path $distIndex) -and ((Get-Item $distIndex).LastWriteTime -ge $feSrcLatest)

        $feArgs = if ($usePreview) {
            @("`"$viteJs`"", 'preview', '--port', "$FrontendPort", '--strictPort')
        } else {
            @("`"$viteJs`"", '--port', "$FrontendPort", '--strictPort')
        }

        $feProc = Start-Process -FilePath $nodeCmd.Source -ArgumentList $feArgs `
            -WorkingDirectory $FrontendDir -WindowStyle Hidden -PassThru `
            -RedirectStandardOutput (Join-Path $LogDir 'frontend.log') `
            -RedirectStandardError  (Join-Path $LogDir 'frontend-err.log')
        $pids.frontend = $feProc.Id
    }

    # 2. Start Backend (direct java -jar, ~5s, auto-repackage only when backend code changes)
    if (-not (Test-PortOpen $BackendPort)) {
        $javaCmd = Get-Command java.exe -ErrorAction SilentlyContinue
        if (-not $javaCmd) {
            Show-ErrorDialog '未检测到 Java（需要 JDK 21），请先配置 JAVA_HOME 与 PATH。'
            exit 1
        }

        $jar = Get-BackendJar
        $beSrcLatest = Get-LatestWriteTime @(
            (Join-Path $BackendDir 'src'),
            (Join-Path $BackendDir 'pom.xml')
        )
        $needBuild = (-not $jar) -or ($jar.LastWriteTime -lt $beSrcLatest)

        if ($needBuild) {
            $mvnPath = Resolve-MavenCommand
            if (-not $mvnPath) {
                Show-ErrorDialog '后端需要打包但未检测到 Maven（mvn），请检查 PATH 或 MAVEN_HOME。'
                exit 1
            }
            Show-Notice '营销及服务一体化管理系统' '检测到后端代码更新，正在后台打包（仅此一次）...' 6000
            $buildProc = Start-Process -FilePath $mvnPath `
                -ArgumentList '-DskipTests', 'package', '-q' `
                -WorkingDirectory $BackendDir -WindowStyle Hidden -Wait -PassThru `
                -RedirectStandardOutput (Join-Path $LogDir 'backend-build.log') `
                -RedirectStandardError  (Join-Path $LogDir 'backend-build-err.log')
            if ($buildProc.ExitCode -ne 0) {
                Show-ErrorDialog "后端打包失败，请查看日志：`r`n$LogDir\backend-build.log"
                exit 1
            }
            $jar = Get-BackendJar
        }

        if (-not $jar) {
            Show-ErrorDialog '未找到后端可执行 JAR 包。'
            exit 1
        }

        $javaArgs = @(
            '-XX:TieredStopAtLevel=1',
            '-Dspring.jmx.enabled=false',
            '-Dspring.output.ansi.enabled=NEVER',
            '-jar', "`"$($jar.FullName)`""
        )

        $beProc = Start-Process -FilePath $javaCmd.Source -ArgumentList $javaArgs `
            -WorkingDirectory $BackendDir -WindowStyle Hidden -PassThru `
            -RedirectStandardOutput (Join-Path $LogDir 'backend.log') `
            -RedirectStandardError  (Join-Path $LogDir 'backend-err.log')
        $pids.backend = $beProc.Id
    }

    # Save PIDs for fast clean stop
    $pids | ConvertTo-Json | Set-Content -Path $PidFile -Encoding UTF8

    # 3. Wait for both services (fast 150ms polling)
    $sw = [System.Diagnostics.Stopwatch]::StartNew()
    $backendReady  = $false
    $frontendReady = $false

    while ($sw.Elapsed.TotalSeconds -lt 45) {
        if (-not $frontendReady) { $frontendReady = Test-HttpOk $FrontendPing }
        if (-not $backendReady)  { $backendReady  = Test-HttpOk $HealthUrl }
        if ($backendReady -and $frontendReady) { break }
        Start-Sleep -Milliseconds 150
    }

    if ($backendReady -and $frontendReady) {
        if (-not $NoBrowser) { Start-Process $FrontendUrl | Out-Null }
    } elseif ($frontendReady) {
        if (-not $NoBrowser) { Start-Process $FrontendUrl | Out-Null }
        Show-Notice '营销及服务一体化管理系统' '前端已打开，后端仍在初始化中，请稍候刷新。' 4000
        Start-Sleep -Seconds 2
    } else {
        Show-ErrorDialog "服务启动超时，请查看日志目录：`r`n$LogDir"
        exit 1
    }
} finally {
    if ($script:TrayIcon) {
        $script:TrayIcon.Visible = $false
        $script:TrayIcon.Dispose()
    }
    if ($mutex) {
        try { $mutex.ReleaseMutex() } catch {}
        $mutex.Dispose()
    }
}
