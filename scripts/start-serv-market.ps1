param(
    [switch]$NoBrowser,
    [int]$BackendPort = 0,
    [int]$FrontendPort = 0
)

$ErrorActionPreference = 'Stop'

if (-not $NoBrowser) {
    Add-Type -AssemblyName System.Windows.Forms
    Add-Type -AssemblyName System.Drawing
}

$ProjectRoot = Split-Path -Parent $PSScriptRoot
$BackendDir  = Join-Path $ProjectRoot 'backend'
$FrontendDir = Join-Path $ProjectRoot 'frontend'
$LogDir      = Join-Path $ProjectRoot 'logs'
$PidFile     = Join-Path $LogDir 'pids.json'

if ($BackendPort -le 0) {
    $BackendPort = if ($env:SERV_MARKET_BACKEND_PORT) { [int]$env:SERV_MARKET_BACKEND_PORT } else { 18080 }
}
if ($FrontendPort -le 0) {
    $FrontendPort = if ($env:SERV_MARKET_FRONTEND_PORT) { [int]$env:SERV_MARKET_FRONTEND_PORT } else { 15173 }
}

$script:TrayIcon = $null

function Show-Notice([string]$Title, [string]$Message, [int]$TimeoutMs = 3000) {
    if ($NoBrowser) {
        Write-Output "[$Title] $Message"
        return
    }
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
    if ($NoBrowser) {
        Write-Error $Message
        return
    }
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
        $req.Proxy = $null
        $req.Timeout = 500
        $req.Method = 'GET'
        $resp = $req.GetResponse()
        $code = [int]$resp.StatusCode
        $resp.Close()
        return ($code -ge 200 -and $code -lt 400)
    } catch {
        return $false
    }
}

function Test-BackendSelfHealthy([int]$Port) {
    if ($Port -le 0) { return $false }
    try {
        $req = [System.Net.HttpWebRequest]::Create("http://127.0.0.1:$Port/api/system/health")
        $req.Proxy = $null
        $req.Timeout = 600
        $req.Method = 'GET'
        $resp = $req.GetResponse()
        $reader = New-Object System.IO.StreamReader($resp.GetResponseStream(), [System.Text.Encoding]::UTF8)
        $body = $reader.ReadToEnd()
        $reader.Close()
        $resp.Close()
        return ($body -like '*serv-market-backend*')
    } catch {
        return $false
    }
}

function Test-PortAvailable([int]$Port) {
    if ($Port -lt 1024 -or $Port -gt 65535) { return $false }
    try {
        $existing = Get-NetTCPConnection -LocalPort $Port -State Listen -ErrorAction Stop
        if ($existing) { return $false }
    } catch {}

    $listener = $null
    try {
        $listener = New-Object System.Net.Sockets.TcpListener([System.Net.IPAddress]::Loopback, $Port)
        $listener.Start()
        return $true
    } catch {
        return $false
    } finally {
        if ($listener) {
            try { $listener.Stop() } catch {}
        }
    }
}

function Find-FreePort([int]$PreferredPort, [int]$MaxAttempts = 30, [int[]]$ExcludePorts = @()) {
    for ($i = 0; $i -lt $MaxAttempts; $i++) {
        $candidate = $PreferredPort + $i
        if ($ExcludePorts -contains $candidate) { continue }
        if (Test-PortAvailable $candidate) { return $candidate }
    }
    throw "从端口 $PreferredPort 起连续 $MaxAttempts 个端口均不可用，请释放端口或指定其他端口。"
}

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
        if ($p) {
            try {
                if (Test-Path $p) { return $p }
            } catch {}
        }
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

    $saved = $null
    if (Test-Path $PidFile) {
        try {
            $saved = Get-Content $PidFile -Raw | ConvertFrom-Json
        } catch {}
    }

    $savedBePid  = if ($saved -and $saved.backend)      { [int]$saved.backend }      else { 0 }
    $savedFePid  = if ($saved -and $saved.frontend)     { [int]$saved.frontend }     else { 0 }
    $savedBePort = if ($saved -and $saved.backendPort)  { [int]$saved.backendPort }  else { 0 }
    $savedFePort = if ($saved -and $saved.frontendPort) { [int]$saved.frontendPort } else { 0 }

    $beAlive = ($savedBePid -gt 0) -and (Test-IsOurProcess -ProcessId $savedBePid -Kind 'backend') -and (Test-BackendSelfHealthy -Port $savedBePort)
    $feAlive = ($savedFePid -gt 0) -and (Test-IsOurProcess -ProcessId $savedFePid -Kind 'frontend') -and ($savedFePort -gt 0) -and (Test-HttpOk "http://127.0.0.1:$savedFePort/")

    # Fast path: both of OUR processes are already running and healthy
    if ($beAlive -and $feAlive) {
        $existingUrl = "http://localhost:$savedFePort"
        if (-not $NoBrowser) { Start-Process $existingUrl | Out-Null }
        else { Write-Output "ALREADY_RUNNING frontend=$existingUrl backend=http://127.0.0.1:$savedBePort" }
        exit 0
    }

    Show-Notice '营销及服务一体化管理系统' '正在后台快速启动（独立端口，不与其他项目冲突），请稍候...' 4000

    $beProc = $null
    $feProc = $null

    # 1. Start or reuse Backend (strictly verified as serv-market-backend)
    if ($beAlive) {
        $chosenBackendPort = $savedBePort
        $backendPid = $savedBePid
    } else {
        $chosenBackendPort = Find-FreePort -PreferredPort $BackendPort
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
            if ($mvnPath) {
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
            } elseif (-not $jar) {
                Show-ErrorDialog '后端需要打包但未检测到 Maven（mvn），请检查 PATH 或 MAVEN_HOME。'
                exit 1
            }
        }

        if (-not $jar) {
            Show-ErrorDialog '未找到后端可执行 JAR 包。'
            exit 1
        }

        $javaArgs = @(
            '-XX:TieredStopAtLevel=1',
            '-Dspring.jmx.enabled=false',
            '-Dspring.output.ansi.enabled=NEVER',
            "-Dserver.port=$chosenBackendPort",
            '-jar', "`"$($jar.FullName)`""
        )

        $beProc = Start-Process -FilePath $javaCmd.Source -ArgumentList $javaArgs `
            -WorkingDirectory $BackendDir -WindowStyle Hidden -PassThru `
            -RedirectStandardOutput (Join-Path $LogDir 'backend.log') `
            -RedirectStandardError  (Join-Path $LogDir 'backend-err.log')
        $backendPid = $beProc.Id
    }

    # If a stale frontend process is pointing to a different backend port, restart it cleanly
    if ($feAlive -and ($savedBePort -ne $chosenBackendPort)) {
        Stop-ProcessTree -ParentPid $savedFePid
        $feAlive = $false
    }

    # 2. Start or reuse Frontend (direct node + vite.js, proxying dynamically to $chosenBackendPort)
    if ($feAlive) {
        $chosenFrontendPort = $savedFePort
        $frontendPid = $savedFePid
    } else {
        $chosenFrontendPort = Find-FreePort -PreferredPort $FrontendPort -ExcludePorts @($chosenBackendPort)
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

        $env:VITE_PORT         = "$chosenFrontendPort"
        $env:VITE_BACKEND_PORT = "$chosenBackendPort"
        $env:VITE_API_TARGET   = "http://127.0.0.1:$chosenBackendPort"

        $feArgs = if ($usePreview) {
            @("`"$viteJs`"", 'preview', '--port', "$chosenFrontendPort", '--strictPort')
        } else {
            @("`"$viteJs`"", '--port', "$chosenFrontendPort", '--strictPort')
        }

        $feProc = Start-Process -FilePath $nodeCmd.Source -ArgumentList $feArgs `
            -WorkingDirectory $FrontendDir -WindowStyle Hidden -PassThru `
            -RedirectStandardOutput (Join-Path $LogDir 'frontend.log') `
            -RedirectStandardError  (Join-Path $LogDir 'frontend-err.log')
        $frontendPid = $feProc.Id
    }

    $FrontendUrl  = "http://localhost:$chosenFrontendPort"
    $FrontendPing = "http://127.0.0.1:$chosenFrontendPort/"

    # Save PIDs and actual ports for fast clean stop
    $state = [ordered]@{
        backend      = $backendPid
        frontend     = $frontendPid
        backendPort  = $chosenBackendPort
        frontendPort = $chosenFrontendPort
        backendUrl   = "http://127.0.0.1:$chosenBackendPort"
        frontendUrl  = $FrontendUrl
        startedAt    = (Get-Date).ToString('o')
    }
    $state | ConvertTo-Json | Set-Content -Path $PidFile -Encoding UTF8

    # 3. Wait for both services (fast 150ms polling with early crash detection)
    $sw = [System.Diagnostics.Stopwatch]::StartNew()
    $backendReady  = $beAlive
    $frontendReady = $feAlive

    while ($sw.Elapsed.TotalSeconds -lt 45) {
        if ($beProc -and $beProc.HasExited) {
            Show-ErrorDialog "后端进程异常退出（代码 $($beProc.ExitCode)），请查看日志：`r`n$LogDir\backend.log"
            exit 1
        }
        if ($feProc -and $feProc.HasExited) {
            Show-ErrorDialog "前端进程异常退出（代码 $($feProc.ExitCode)），请查看日志：`r`n$LogDir\frontend-err.log"
            exit 1
        }
        if (-not $frontendReady) { $frontendReady = Test-HttpOk $FrontendPing }
        if (-not $backendReady)  { $backendReady  = Test-BackendSelfHealthy $chosenBackendPort }
        if ($backendReady -and $frontendReady) { break }
        Start-Sleep -Milliseconds 150
    }

    if ($backendReady -and $frontendReady) {
        if (-not $NoBrowser) {
            Start-Process $FrontendUrl | Out-Null
            if ($chosenBackendPort -ne $BackendPort -or $chosenFrontendPort -ne $FrontendPort) {
                Show-Notice '营销及服务一体化管理系统' "已自动避让冲突端口，访问地址：$FrontendUrl（后端 $chosenBackendPort）" 4000
                Start-Sleep -Seconds 2
            }
        } else {
            Write-Output "STARTED frontend=$FrontendUrl backend=http://127.0.0.1:$chosenBackendPort"
        }
    } elseif ($frontendReady) {
        if (-not $NoBrowser) { Start-Process $FrontendUrl | Out-Null }
        Show-Notice '营销及服务一体化管理系统' "前端已打开（$FrontendUrl），后端仍在初始化中，请稍候刷新。" 4000
        if (-not $NoBrowser) { Start-Sleep -Seconds 2 }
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
