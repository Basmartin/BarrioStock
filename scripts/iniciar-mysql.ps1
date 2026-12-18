. "$PSScriptRoot\mysql-comun.ps1"
Start-BarrioServidor
Invoke-BarrioSql 'SELECT CURRENT_USER(), VERSION();' 'barriostock'
