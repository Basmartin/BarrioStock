$bin = Join-Path $PSScriptRoot '.tools\apache-maven-3.9.11\bin'
if (!(Test-Path "$bin\mvn.cmd")) {
    $zip = Join-Path $PSScriptRoot '.tools\maven.zip'
    New-Item -ItemType Directory -Force (Split-Path $zip) | Out-Null
    Invoke-WebRequest 'https://repo.maven.apache.org/maven2/org/apache/maven/apache-maven/3.9.11/apache-maven-3.9.11-bin.zip' -OutFile $zip -ErrorAction Stop
    if ((Get-FileHash $zip).Hash -ne '0D7125E8C91097B36EDB990EA5934E6C68B4440EEF4EA96510A0F6815E7EEADB') {
        throw 'No coincide SHA-256 de Maven.'
    }
    Expand-Archive $zip (Split-Path $zip) -ErrorAction Stop
}
if (($env:Path -split ';')[0] -ne $bin) { $env:Path = "$bin;$env:Path" }
