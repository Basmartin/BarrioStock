. "$PSScriptRoot\mysql-comun.ps1"
Set-Location $proyecto
& "$PSScriptRoot\iniciar-mysql.ps1"
& "$proyecto\entorno.ps1"
Set-BarrioEntorno
try {
    & mvn.cmd -ntp javafx:run
    if ($LASTEXITCODE) { throw 'Fallo el inicio de BarrioStock.' }
} finally { Remove-Item Env:BARRIO_DB_PASSWORD -ErrorAction SilentlyContinue }
