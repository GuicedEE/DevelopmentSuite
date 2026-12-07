param(
    [Parameter(Mandatory = $true)] [ValidateSet('mail', 'kafka', 'rabbit', 'ibmmq')] [string] $Lane,
    [Parameter(Mandatory = $true)] [string] $Evidence,
    [string] $DockerEndpoint,
    [switch] $Jvm,
    [ValidateSet('spi', 'scan')] [string] $DiscoveryMode = 'spi',
    [switch] $SmtpTls,
    [switch] $DurableTopic
)

$ErrorActionPreference = 'Stop'
$driver = @()
if ($DockerEndpoint) { $driver = @('--host', $DockerEndpoint) }
$directory = (Resolve-Path -LiteralPath $Evidence).Path
$executable = "$Lane-reset"
if (!$Jvm -and $DiscoveryMode -eq 'scan') { throw 'ClassGraph mode requires the JVM.' }
if ($SmtpTls -and $Lane -ne 'mail') { throw 'SMTP TLS requires the mail lane.' }
if ($DurableTopic -and $Lane -ne 'ibmmq') { throw 'Durable topics require the IBM MQ lane.' }
if ($Jvm) {
    $stage = (Resolve-Path -LiteralPath "$PSScriptRoot/$Lane/target").Path
    if (!(Test-Path -LiteralPath (Join-Path $stage "$executable.jar") -PathType Leaf)) {
        throw "Package $executable.jar before starting its broker fixture."
    }
} elseif (!(Test-Path -LiteralPath (Join-Path $directory $executable) -PathType Leaf)) {
    throw "Build $executable in the evidence directory before starting its broker fixture."
}

$run = "guiced-reset-$Lane-$([Guid]::NewGuid().ToString('N').Substring(0, 12))"
$label = "guicedee.lifecycle.fixture=$run"
$ubuntu = 'ubuntu:26.04@sha256:a8417def3fc37c2d8cf513fe69ef871d415a45a27847779fae461c5047710edd'
$java = 'eclipse-temurin@sha256:b8705e936964c228dfce359e63dbf08f6c69cb380ed1d576b1f6b1064f15567d'
$mailpit = 'axllent/mailpit:v1.33.1@sha256:aef2aacc11f075ec0fb6874275ee4a421e688e11a96ebb296134d1735c7761ce'
$kafka = 'apache/kafka:4.2.2@sha256:1213eb3943d551e5ed1fca7a4e109001cee35770b66a02a0c37a8964efe09b69'
$rabbit = 'rabbitmq:4-management@sha256:753099a19b577c322117f793f864b3129cbba96d40317221a69d73976e3c843c'
$ibmmq = 'icr.io/ibm-messaging/mq:9.4.0.25-r2@sha256:ed6bb76a02fa9b2d14c2a5425f6ac7a52eaeaba705c61feb55433f7e63cce0c9'
$fixturePassword = 'fixture-passw0rd'
$containers = [System.Collections.Generic.List[string]]::new()
$networkCreated = $false

function Invoke-BrokerDocker([string[]] $CommandArgs) {
    & docker @driver @CommandArgs
    if ($LASTEXITCODE -ne 0) { throw "Docker $($CommandArgs[0]) exited with code $LASTEXITCODE." }
}

function Wait-Broker([string] $Container, [string[]] $HealthCommand, [int] $TimeoutSeconds = 60) {
    $deadline = [DateTime]::UtcNow.AddSeconds($TimeoutSeconds)
    do {
        & docker @driver exec $Container @HealthCommand *> (Join-Path $directory "$Container-ready.log")
        if ($LASTEXITCODE -eq 0) { return }
        Start-Sleep -Seconds 1
    } while ([DateTime]::UtcNow -lt $deadline)
    throw "Disposable broker $Container did not become ready."
}

function Invoke-IBMProbe([string] $Container, [string[]] $DockerArgs, [string] $Log) {
    $dockerPath = (Get-Command docker -CommandType Application | Select-Object -First 1).Source
    $start = [System.Diagnostics.ProcessStartInfo]::new($dockerPath)
    $start.UseShellExecute = $false
    $start.RedirectStandardInput = $true
    $start.RedirectStandardOutput = $true
    $start.RedirectStandardError = $true
    foreach ($argument in ($driver + $DockerArgs)) { $start.ArgumentList.Add($argument) }

    $process = [System.Diagnostics.Process]::Start($start)
    $stderr = $process.StandardError.ReadToEndAsync()
    $writer = [System.IO.StreamWriter]::new($Log)
    $deadline = [DateTime]::UtcNow.AddSeconds(140)
    try {
        while ($true) {
            $remaining = $deadline - [DateTime]::UtcNow
            if ($remaining.TotalMilliseconds -le 0) { throw 'IBM MQ probe timed out.' }
            $line = $process.StandardOutput.ReadLineAsync().WaitAsync($remaining).GetAwaiter().GetResult()
            if ($null -eq $line) { break }
            $writer.WriteLine($line)
            if ($line -match '^IBM_MQ_HANDLES (DEV\.QUEUE\.[12]) ([01])$') {
                $queue = $Matches[1]
                $expected = $Matches[2]
                $status = "DISPLAY QSTATUS($queue) TYPE(QUEUE) IPPROCS OPPROCS CURDEPTH" |
                    & docker @driver exec -i $Container runmqsc QM1 2>&1
                $status | Add-Content -LiteralPath (Join-Path $directory 'queue-status.log')
                $statusText = $status -join [Environment]::NewLine
                if ($LASTEXITCODE -ne 0 -or !$statusText.Contains("IPPROCS($expected)") -or
                    ($expected -eq '0' -and (!$statusText.Contains('OPPROCS(0)') -or !$statusText.Contains('CURDEPTH(0)')))) {
                    throw "$line failed. See queue-status.log."
                }
                $process.StandardInput.WriteLine('OK')
                $process.StandardInput.Flush()
            }
        }
        if (!$process.WaitForExit(5000)) { throw 'IBM MQ probe did not exit.' }
        return $process.ExitCode
    } finally {
        if (!$process.HasExited) { $process.Kill(); $process.WaitForExit() }
        $writer.Write($stderr.GetAwaiter().GetResult())
        $writer.Dispose()
        $process.Dispose()
    }
}

try {
    Invoke-BrokerDocker @('network', 'create', '--internal', '--label', $label, $run) | Out-Null
    $networkCreated = $true
    if ($Lane -eq 'mail') {
        foreach ($alias in 'smtp-a', 'smtp-b') {
            $name = "$run-$alias"
            $containers.Add($name)
            $smtpSettings = @()
            if ($SmtpTls) {
                $side = $alias[-1]
                $tlsOption = if ($side -eq 'a') { 'MP_SMTP_REQUIRE_STARTTLS=true' } else { 'MP_SMTP_REQUIRE_TLS=true' }
                $smtpSettings = @('-e', "MP_SMTP_TLS_CERT=sans:$alias", '-e', "MP_SMTP_TLS_KEY=sans:$alias",
                    '-e', $tlsOption, '-e', "MP_SMTP_AUTH=fixture-${side}:reset-password-$side")
            }
            Invoke-BrokerDocker (@('run', '-d', '--name', $name, '--label', $label, '--network', $run,
                '--network-alias', $alias) + $smtpSettings + @($mailpit)) | Out-Null
            Wait-Broker $name @('/mailpit', 'readyz')
        }
        $probeArgs = @($DiscoveryMode, 'http://smtp-a:8025', 'http://smtp-b:8025', '1025')
        if ($SmtpTls) { $probeArgs += 'tls-auth' }
        $image = $mailpit
    } elseif ($Lane -eq 'rabbit') {
        $name = "$run-rabbit"
        $containers.Add($name)
        Invoke-BrokerDocker @('run', '-d', '--name', $name, '--label', $label, '--network', $run,
            '--network-alias', 'rabbit', '-e', 'RABBITMQ_DEFAULT_USER=fixture',
            '-e', "RABBITMQ_DEFAULT_PASS=$fixturePassword", $rabbit) | Out-Null
        Wait-Broker $name @('gosu', 'rabbitmq', 'rabbitmq-diagnostics', '-q', 'check_port_connectivity')
        $probeArgs = @($DiscoveryMode, 'rabbit', '5672', $fixturePassword)
        $image = $rabbit
    } elseif ($Lane -eq 'ibmmq') {
        $name = "$run-ibmmq"
        $containers.Add($name)
        Invoke-BrokerDocker @('run', '-d', '--name', $name, '--label', $label, '--network', $run,
            '--network-alias', 'ibmmq', '-e', 'LICENSE=accept', '-e', 'MQ_QMGR_NAME=QM1',
            '-e', "MQ_APP_PASSWORD=$fixturePassword", $ibmmq) | Out-Null
        Wait-Broker $name @('chkmqready') 150
        $probeArgs = @($DiscoveryMode, 'ibmmq', '1414', $fixturePassword)
        if ($DurableTopic) {
            @("DEFINE TOPIC(LIFECYCLE.RESET) TOPICSTR('dev/lifecycle/reset')",
              "SET AUTHREC PROFILE(LIFECYCLE.RESET) OBJTYPE(TOPIC) PRINCIPAL('app') AUTHADD(PUB,SUB,RESUME)") |
                & docker @driver exec -i $name runmqsc QM1 *> (Join-Path $directory 'topic-setup.log')
            if ($LASTEXITCODE -ne 0) { throw 'Could not configure the disposable durable topics.' }
            $probeArgs += 'durable-topic'
        }
        $image = $ibmmq
    } else {
        $name = "$run-kafka"
        $containers.Add($name)
        Invoke-BrokerDocker @('run', '-d', '--name', $name, '--label', $label, '--network', $run,
            '--network-alias', 'kafka',
            '-e', 'KAFKA_NODE_ID=1', '-e', 'KAFKA_PROCESS_ROLES=broker,controller',
            '-e', 'KAFKA_CONTROLLER_QUORUM_VOTERS=1@127.0.0.1:9093',
            '-e', 'KAFKA_CONTROLLER_LISTENER_NAMES=CONTROLLER',
            '-e', 'KAFKA_INTER_BROKER_LISTENER_NAME=PLAINTEXT',
            '-e', 'KAFKA_LISTENERS=PLAINTEXT://:9092,CONTROLLER://:9093',
            '-e', 'KAFKA_ADVERTISED_LISTENERS=PLAINTEXT://kafka:9092',
            '-e', 'KAFKA_LISTENER_SECURITY_PROTOCOL_MAP=PLAINTEXT:PLAINTEXT,CONTROLLER:PLAINTEXT',
            '-e', 'KAFKA_OFFSETS_TOPIC_REPLICATION_FACTOR=1', '-e', 'KAFKA_GROUP_INITIAL_REBALANCE_DELAY_MS=0',
            '-e', 'KAFKA_TRANSACTION_STATE_LOG_REPLICATION_FACTOR=1', '-e', 'KAFKA_TRANSACTION_STATE_LOG_MIN_ISR=1',
            '-e', 'KAFKA_HEAP_OPTS=-Xms128m -Xmx384m', $kafka) | Out-Null
        Wait-Broker $name @('/opt/kafka/bin/kafka-topics.sh', '--bootstrap-server', 'kafka:9092', '--list')
        $probeArgs = @($DiscoveryMode, 'kafka:9092')
        $image = $kafka
    }

    $probeName = "$run-probe"
    $stdin = @()
    if ($Lane -eq 'ibmmq' -and !$DurableTopic) { $stdin = @('-i') }
    $runtime = $ubuntu
    $mount = $directory
    $launch = @("/probe/$executable")
    if ($Jvm) {
        $runtime = $java
        $mount = $stage
        $entries = @{ kafka = 'Kafka'; rabbit = 'Rabbit'; mail = 'Mail'; ibmmq = 'IBMMQ' }
        $module = "com.guicedee.acceptance.$Lane"
        $launch = @('java', '--module-path', "/probe/${executable}.jar:/probe/modules",
            '--module', "$module/$module.$($entries[$Lane])ResetProbe")
    }
    $argsForDocker = @('run', '--rm') + $stdin + @('--name', $probeName, '--label', $label, '--network', $run,
        '--mount', "type=bind,src=$mount,dst=/probe,readonly", '--workdir', '/tmp',
        $runtime, 'timeout', '--kill-after=5', '120') + $launch + $probeArgs
    @{ broker = $image; runtime = $runtime; network = $run; command = $argsForDocker } |
        ConvertTo-Json -Depth 3 | Set-Content -LiteralPath (Join-Path $directory 'fixture.json')
    $runLog = Join-Path $directory 'run.log'
    if ($Lane -eq 'ibmmq' -and !$DurableTopic) {
        $exitCode = Invoke-IBMProbe $name $argsForDocker $runLog
    } else {
        & docker @driver @argsForDocker *> $runLog
        $exitCode = $LASTEXITCODE
    }
    if ($exitCode -ne 0) {
        Get-Content -LiteralPath $runLog -Tail 30
        throw "$Lane probe exited with code $exitCode."
    }
    $marker = Select-String -LiteralPath $runLog -Pattern "^$($Lane.ToUpperInvariant())_RESET_OK "
    if (!$marker) { throw "$Lane probe finished without its success marker." }
    $marker.Line
} finally {
    if ($probeName) {
        $liveProbe = & docker @driver ps -aq --filter "name=^/$probeName$" --filter "label=$label"
        if ($liveProbe) {
            & docker @driver rm --force $liveProbe *>> (Join-Path $directory 'fixture-cleanup.log')
        }
    }
    foreach ($name in $containers) {
        & docker @driver logs $name *> (Join-Path $directory "$name.log")
        & docker @driver rm --force --volumes $name *>> (Join-Path $directory 'fixture-cleanup.log')
    }
    if ($networkCreated) {
        & docker @driver network rm $run *>> (Join-Path $directory 'fixture-cleanup.log')
        if ($LASTEXITCODE -ne 0) { throw "Could not remove disposable network $run." }
    }
}
