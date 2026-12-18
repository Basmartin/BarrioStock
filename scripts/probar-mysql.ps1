param([ValidateSet('ejemplos','flujo','restricciones','reapertura','verificar')][string]$Caso = 'verificar')
. "$PSScriptRoot\mysql-comun.ps1"
Set-Location $proyecto
& "$PSScriptRoot\iniciar-mysql.ps1"
& "$proyecto\entorno.ps1"
Set-BarrioEntorno
try {
    $pruebas = if ($Caso -eq 'verificar') { 'flujo+restricciones+reapertura' } else { $Caso }
    & mvn.cmd -ntp "-Dtest=MySqlIT#$pruebas" "-Dcapturas=true" test
    if ($LASTEXITCODE) { throw 'Verifique el informe de pruebas en target\surefire-reports.' }
} finally { Remove-Item Env:BARRIO_DB_PASSWORD -ErrorAction SilentlyContinue }
