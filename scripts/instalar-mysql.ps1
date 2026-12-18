. "$PSScriptRoot\mysql-comun.ps1"
$zip = "$proyecto\.tools\mysql-8.4.13.1.zip"
if (!(Test-Path $servidor)) {
    New-Item -ItemType Directory -Force "$proyecto\.tools" | Out-Null
    if (!(Test-Path $zip)) {
        curl.exe -fLsS --retry 2 https://cdn.mysql.com/Downloads/MySQL-8.4/mysql-8.4.13.1-winx64.zip -o $zip
        if ($LASTEXITCODE) { throw 'No se pudo descargar MySQL.' }
    }
    if ((Get-FileHash $zip).Hash -ne 'B96B13299BD0E74DEAF543AE77D7AEA5DAC57BFAE24AE30902D8899912A43382') {
        throw 'SHA-256 incorrecto.'
    }
    Add-Type -AssemblyName System.IO.Compression.FileSystem
    [IO.Compression.ZipFile]::ExtractToDirectory($zip, "$proyecto\.tools")
}
$firma = Get-AuthenticodeSignature $servidor
if ($firma.Status -ne 'Valid' -or $firma.SignerCertificate.Subject -notmatch 'Oracle America') {
    throw 'No se pudo validar la firma de Oracle.'
}
if (Test-Path $local) { throw 'La instancia ya existe. No se sobrescribira.' }
New-Item -ItemType Directory $local | Out-Null
$usuario = [Security.Principal.WindowsIdentity]::GetCurrent().User
$acl = Get-Acl $local
$acl.SetAccessRuleProtection($true,$false)
$acl.AddAccessRule([Security.AccessControl.FileSystemAccessRule]::new($usuario,'FullControl','ContainerInherit,ObjectInherit','None','Allow'))
Set-Acl -LiteralPath $local -AclObject $acl
foreach ($cuenta in 'root','barriostock') {
    $bytes = New-Object byte[] 32
    $rng = [Security.Cryptography.RandomNumberGenerator]::Create()
    $rng.GetBytes($bytes)
    $rng.Dispose()
    $clave = [Convert]::ToBase64String($bytes)
    ConvertTo-SecureString $clave -AsPlainText -Force | ConvertFrom-SecureString | Set-Content "$local\$cuenta.dpapi" -Encoding ASCII
}
$ini = @"
[mysqld]
basedir="$($base.Replace('\','/'))"
datadir="$($local.Replace('\','/'))/data"
port=$puerto
bind-address=127.0.0.1
mysqlx=OFF
local-infile=OFF
secure-file-priv=NULL
skip-log-bin
require-secure-transport=ON
pid-file="$($local.Replace('\','/'))/mysql.pid"
log-error="$($local.Replace('\','/'))/mysql.err"
"@
[IO.File]::WriteAllText($config,$ini)
& $servidor "--defaults-file=$config" --initialize
if ($LASTEXITCODE) { throw 'Fallo la inicializacion. Consulte el registro privado.' }
$linea = (Select-String -Path "$local\mysql.err" -Pattern 'temporary password.*root@localhost: ' | Select-Object -Last 1).Line
if (!$linea) { throw 'No se encontro la clave temporal.' }
$temporal = ($linea -split 'root@localhost: ')[-1].Trim()
Start-BarrioServidor
Invoke-BarrioSql "ALTER USER 'root'@'localhost' IDENTIFIED BY '$(Read-BarrioClave root)';" -Clave $temporal -Temporal
Invoke-BarrioSql 'SOURCE database/crear.sql'
Invoke-BarrioSql @"
CREATE USER 'barriostock'@'127.0.0.1' IDENTIFIED BY '$(Read-BarrioClave barriostock)' REQUIRE SSL;
GRANT SELECT, INSERT ON barriostock_db.proveedor TO 'barriostock'@'127.0.0.1';
GRANT SELECT, INSERT, DELETE, UPDATE (nombre,precio_compra,stock,estado,proveedor_id,fecha_vencimiento,temperatura,tipo_envase,meses_conservacion) ON barriostock_db.producto TO 'barriostock'@'127.0.0.1';
"@
Invoke-BarrioSql 'SELECT CURRENT_USER(), VERSION(); SHOW TABLES FROM barriostock_db;' 'barriostock'
