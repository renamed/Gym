#!/usr/bin/env bash
# Roda dentro do container. /project = pasta do projeto montada do Windows.
set -euo pipefail

# Chave de debug fixa: gerada uma unica vez e guardada no projeto,
# para que cada APK novo instale por cima do anterior sem perder dados.
if [ ! -f /project/docker/debug.keystore ]; then
  echo ">> Gerando docker/debug.keystore (uma vez so)"
  keytool -genkeypair -keystore /project/docker/debug.keystore \
    -storepass android -keypass android -alias androiddebugkey \
    -keyalg RSA -keysize 2048 -validity 10000 \
    -dname "CN=Android Debug,O=Android,C=US" > /dev/null 2>&1
fi

# Compila numa copia dentro do container (bind mount do Windows e lento).
rm -rf /work && mkdir -p /work
tar -C /project --exclude=./app/build --exclude=./build --exclude=./.gradle \
    --exclude=./dist --exclude=./.claude -cf - . | tar -C /work -xf -
cd /work

gradle --no-daemon --console=plain testDebugUnitTest assembleDebug

total=$(cat app/build/test-results/testDebugUnitTest/*.xml | grep -o '<testsuite [^>]*tests="[0-9]*"' | grep -o 'tests="[0-9]*"' | grep -o '[0-9]*' | awk '{s+=$1} END {print s}')
echo ">> Testes unitarios: ${total} passaram"

mkdir -p /project/dist
cp app/build/outputs/apk/debug/app-debug.apk /project/dist/treino.apk
echo ">> APK pronto: dist/treino.apk"
