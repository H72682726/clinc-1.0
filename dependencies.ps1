$ErrorActionPreference = 'Stop'
Set-Location -LiteralPath $PSScriptRoot
New-Item -ItemType Directory -Force -Path lib | Out-Null
function Install-Library($artifact, $sha256) {
    $file = Join-Path 'lib' (Split-Path $artifact -Leaf)
    if (!(Test-Path -LiteralPath $file)) {
        Invoke-WebRequest -UseBasicParsing -Uri "https://repo.maven.apache.org/maven2/$artifact" -OutFile $file
    }
    if ((Get-FileHash -LiteralPath $file -Algorithm SHA256).Hash -ne $sha256) {
        throw "Checksum mismatch for $file. Remove the damaged download and retry."
    }
}
Install-Library 'com/formdev/flatlaf/3.5.4/flatlaf-3.5.4.jar' '3c34b6aeb2f170a954c4358647eb43b68b447a2c351ff311072f7157a5d4e2fe'
Install-Library 'com/mysql/mysql-connector-j/8.4.0/mysql-connector-j-8.4.0.jar' 'd77962877d010777cff997015da90ee689f0f4bb76848340e1488f2b83332af5'
