$ErrorActionPreference = 'Stop'
$proyecto = Split-Path $PSScriptRoot -Parent
$base = Join-Path $proyecto '.tools\mysql-8.4.13.1-winx64'
$local = Join-Path $proyecto '.tools\instancia'
$servidor = Join-Path $base 'bin\mysqld.exe'
$config = Join-Path $local 'my.ini'
$puerto = 3307

function Read-BarrioClave([string]$Cuenta) {
    $segura = Get-Content -LiteralPath "$local\$Cuenta.dpapi" | ConvertTo-SecureString
    return [Net.NetworkCredential]::new('', $segura).Password
}

function Invoke-BarrioSql([string]$Sql, [string]$Cuenta = 'root', [string]$Clave = '', [switch]$Temporal) {
    if (!$Clave) { $Clave = Read-BarrioClave $Cuenta }
    $inicio = New-Object System.Diagnostics.ProcessStartInfo
    $inicio.FileName = "$base\bin\mysql.exe"
    $inicio.WorkingDirectory = $proyecto
    $inicio.Arguments = "--no-defaults --no-login-paths --protocol=TCP --host=127.0.0.1 --port=$puerto --ssl-mode=REQUIRED --connect-timeout=3 --default-character-set=utf8mb4 --batch --skip-column-names --user=$Cuenta"
    if ($Temporal) { $inicio.Arguments += ' --connect-expired-password' }
    $inicio.UseShellExecute = $false
    $inicio.CreateNoWindow = $true
    $inicio.EnvironmentVariables['MYSQL_PWD'] = $Clave
    $inicio.RedirectStandardInput = $true
    $inicio.RedirectStandardOutput = $true
    $inicio.RedirectStandardError = $true
    $inicio.StandardOutputEncoding = [Text.Encoding]::UTF8
    $proc = [Diagnostics.Process]::Start($inicio)
    try {
        $bytes = [Text.Encoding]::UTF8.GetBytes($Sql + [Environment]::NewLine)
        $proc.StandardInput.BaseStream.Write($bytes,0,$bytes.Length)
        $proc.StandardInput.Close()
        $fallo = $proc.StandardError.ReadToEndAsync()
        $resultado = $proc.StandardOutput.ReadToEnd()
        $proc.WaitForExit()
        if ($proc.ExitCode -ne 0) {
            $detalle = $fallo.Result
            if ($Sql -match 'IDENTIFIED BY') { $detalle = 'Error al configurar la cuenta.' }
            throw "MySQL: $detalle"
        }
        $resultado.Trim()
    } finally { $proc.Dispose() }
}

function Get-BarrioProceso {
    if (Test-Path "$local\mysql.pid") {
        $numero = [int](Get-Content "$local\mysql.pid" -First 1)
        $proceso = Get-Process -Id $numero -ErrorAction SilentlyContinue
        if ($proceso -and $proceso.Path -eq $servidor) { return $proceso }
    }
}

function Start-BarrioServidor {
    if (!(Test-Path $config)) { throw 'Ejecute primero scripts\instalar-mysql.ps1' }
    $proceso = Get-BarrioProceso
    if (!$proceso) {
        $activos = [Net.NetworkInformation.IPGlobalProperties]::GetIPGlobalProperties().GetActiveTcpListeners()
        if ($activos.Port -contains $puerto) { throw "Puerto $puerto ocupado por otra instancia." }
        $proceso = Start-Process -FilePath $servidor -ArgumentList ('--defaults-file="' + $config + '"') -WindowStyle Hidden -PassThru -WorkingDirectory $local
    }
    for ($i=0; $i -lt 120; $i++) {
        if ($proceso.HasExited) { throw "MySQL no inicio. Consulte $local\mysql.err" }
        if ((Get-BarrioProceso) -and ([Net.NetworkInformation.IPGlobalProperties]::GetIPGlobalProperties().GetActiveTcpListeners().Port -contains $puerto)) { return }
        Start-Sleep -Milliseconds 500
    }
    throw 'Se agoto la espera al iniciar MySQL.'
}

function Set-BarrioEntorno {
    $env:BARRIO_DB_URL = "jdbc:mysql://127.0.0.1:$puerto/barriostock_db?sslMode=REQUIRED&connectTimeout=4000&socketTimeout=8000"
    $env:BARRIO_DB_USER = 'barriostock'
    $env:BARRIO_DB_PASSWORD = Read-BarrioClave 'barriostock'
}
