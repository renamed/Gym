# Gera dist/treino.apk usando Docker (nao precisa de Android SDK no Windows).
# Uso:  ./build.ps1            (compila)
#       ./build.ps1 -Rebuild   (recria a imagem de build)
param([switch]$Rebuild)
# 'Continue': no Windows PowerShell 5.1, mensagens em stderr do docker/gradle virariam erro fatal.
# O sucesso é checado pelo código de saída ($LASTEXITCODE).
$ErrorActionPreference = 'Continue'
$image = 'treino-android-builder'

$exists = docker images -q $image
if ($Rebuild -or -not $exists) {
    docker build -t $image -f "$PSScriptRoot/docker/Dockerfile" "$PSScriptRoot/docker"
    if ($LASTEXITCODE -ne 0) { throw 'Falha ao construir a imagem Docker.' }
}

docker run --rm `
    -v "${PSScriptRoot}:/project" `
    -v treino-gradle-cache:/root/.gradle `
    $image bash -c 'sed "s/\r$//" /project/docker/build.sh > /tmp/build.sh && bash /tmp/build.sh'
if ($LASTEXITCODE -ne 0) { throw 'Build falhou (veja as mensagens acima).' }
Write-Host "APK: $PSScriptRoot\dist\treino.apk"
