. "$PSScriptRoot\mysql-comun.ps1"
$proceso = Get-BarrioProceso
if (!$proceso) { Write-Host 'MySQL de BarrioStock ya esta detenido.'; return }
Invoke-BarrioSql 'SHUTDOWN;'
if (!$proceso.WaitForExit(30000)) { throw 'El apagado sigue en curso. No fuerce el cierre.' }
Write-Host 'MySQL de BarrioStock detenido.'
