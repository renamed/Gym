# Treino

App Android para registrar treinos de musculação na academia. Funciona 100% offline, sem login, em português.

- **Hoje**: mostra o treino do dia da semana. Você pode trocar de treino, juntar outro treino escolhendo só os exercícios que vai fazer (ex.: quarta + sábado), adicionar um exercício só para hoje ou tirar um da lista. Nada disso muda o plano.
  - **Treinos passados**: as setas ‹ › ao lado da data mudam o dia, e tocar na data abre um calendário. Num dia sem registro, toque em "Registrar …" ou "Escolher outro treino" e preencha as séries como se fosse hoje.
  - **Treinos futuros**: a seta › e o calendário também vão para amanhã ou qualquer dia à frente. Dia futuro é só para ver: mostra o treino que o plano põe naquele dia, com os exercícios e séries × faixa. Nada é registrado.
  - Em qualquer dia que não seja hoje, **Voltar para hoje**, logo abaixo da data, volta direto para o dia atual.
- **Registro**: para cada série, peso + repetições. Ao terminar, toque em **Concluir**: as séries com repetições viram feitas e as que ficaram vazias saem. O ✓ de cada série também marca uma série sozinha.
  - O peso é só número, com vírgula ou ponto decimal (`22,5`). Espaço, letras e `+` são ignorados ao digitar: `22, 5` vira `22,5`.
  - **O peso é obrigatório**: informe o peso ou marque **sem peso**. Sem isso, o ✓ da série não marca (o campo kg fica vermelho com "Informe o peso ou marque sem peso") e o **Concluir** não conclui, dizendo quais séries estão sem peso.
  - Pesos antigos para corrigir: ao abrir o app, os que só tinham espaço são consertados sozinhos (`22, 5` → `22,5`). O app pergunta um por um os outros pesos em texto (`20+2,5`, `6 em cada mão`) e as séries feitas com o peso vazio, com **Salvar** (o peso em kg), **Sem peso** e **Depois** (pergunta de novo na próxima vez que abrir o app). Até serem corrigidos, ficam fora do gráfico. Backup antigo importado entra na correção na próxima vez que abrir o app.
  - **Seta E ↔ D** (unilaterais): entre os campos E e D aparece uma seta quando só um dos dois está preenchido. **→** copia as repetições de E para D, e **←** copia de D para E. Com os dois preenchidos ou os dois vazios, não aparece seta.
  - Exercícios unilaterais têm repetições **E** e **D**.
  - **⏬ Copiar para baixo**: embaixo do número de cada série (menos a última) há um ⏬. Ele copia o peso, o "sem peso" e as repetições (E e D nos unilaterais) daquela série para todas as séries de baixo. As de cima não mudam, e o ✓ não é copiado. Se alguma série de baixo já tem outro valor digitado, o app pergunta antes.
  - Ao abrir um treino, as séries vêm vazias: peso, repetições e "sem peso" não vêm da última vez. O que você fez da última vez aparece no card **Última vez**, acima das séries.
  - Cada exercício tem uma observação opcional e o botão **Pular**. Pulado não conta como falta e não entra na progressão.
  - **sem peso**: opção em cada série para quando você não põe carga (ex.: agachamento só com a barra). A série registra só repetições ("15 reps"). Peso vazio sem essa opção significa "não anotado".
- **Timer de descanso**: o ✓ de uma série começa um timer de 2 minutos, menos no ✓ que fecha o exercício. Ele aparece numa barra em todas as telas, com **Parar**, **−30s**, **+30s** e **+1min** (os de somar também funcionam depois de zerar; o −30s não passa de 0:00). Quando zera, o celular vibra de forma curta 3 vezes (sem som) e o timer fica em 0:00. Vibra também com o celular bloqueado, no silencioso ou com o app em segundo plano. Para descansar sem marcar série (ex.: trocando de aparelho), toque no ⏱ no topo da tela e use +1min/+30s.
- **Confirmação**: tudo que apaga algo pergunta antes: "− série", "Concluir" (quando vai apagar séries sem repetições), "⏬" (quando vai substituir valores já digitados), "Tirar deste dia", "Trocar treino" (quando algum exercício vai sair do dia), apagar treino, remover exercício do plano, importar backup e parar o timer.
- **Última vez**: um card em destaque mostra o que você fez da última vez naquele exercício, feito em qualquer dia ou treino.
- **Subir o peso**: quem decide é você. No exercício, ligue **"Na próxima vez, subir o peso"**. Na próxima vez que fizer esse exercício, aparece o aviso **"↑ Subir o peso"**, e o card do dia mostra o selo. O app não decide isso sozinho.
- **Histórico**: a aba mostra os dias treinados, do mais recente para o mais antigo. Tocar num dia abre esse dia para ver ou corrigir.
- **Evolução do exercício**: abra um exercício (na aba Hoje ou num dia do Histórico) e toque em **📈 Ver evolução**, logo abaixo do card "Última vez". Aparecem o gráfico e a lista por data. A conta do gráfico:
  - se o exercício tem peso: peso × nº de repetições × nº de séries;
  - se o exercício não tem peso: nº de repetições × nº de séries;
  - se tem séries com e sem peso: cada série é calculada conforme os pontos acima.
  - Os botões **Dia | Semana** trocam o agrupamento. Por semana (domingo a sábado), cada ponto é a soma da semana, na data do domingo. A tela abre sempre em Dia.
- **Plano**: crie, renomeie e apague treinos e exercícios, reordene, mude séries, faixa de repetições e unilateral, e escolha qual treino cai em cada dia. As mudanças valem dali para frente, e o histórico não muda.
- **Tela ligada**: com o app aberto e o timer de descanso contando, a tela do celular não apaga sozinha. Sem timer, ou com ele em 0:00, a tela apaga normalmente. Ao sair do app (ou bloquear pelo botão), também.
- **Ajustes**: tema (escuro por padrão, claro ou seguir o sistema) e backup JSON (exportar / importar).

## Como gerar o APK

Requisito: **Docker Desktop** rodando. Não precisa instalar Android SDK nem Java.

No PowerShell, na pasta do projeto:

```powershell
./build.ps1
```

O script:
1. cria a imagem `treino-android-builder` na primeira vez (JDK 17 + Android SDK 35 + Gradle);
2. roda os testes unitários;
3. gera **`dist/treino.apk`**.

Se algum teste falhar, o build para e nenhum APK novo é gerado. Use `./build.ps1 -Rebuild` para recriar a imagem.

O APK é assinado com uma chave fixa, `docker/debug.keystore`, criada no primeiro build. **Não apague esse arquivo.** É ele que permite instalar versões novas por cima da antiga sem perder os dados. Ele fica fora do git (`.gitignore`), então guarde uma cópia em outro lugar.

## CI e versões (GitHub Actions)

A cada push na `main`, o workflow [.github/workflows/ci.yml](.github/workflows/ci.yml) roda os testes unitários na mesma imagem Docker do `build.ps1`. Se passarem, ele cria uma tag semver nova (`vMAJOR.MINOR.PATCH`). Não gera release nem APK.

A parte da versão que sobe vem das mensagens dos commits desde a última tag ([Conventional Commits](https://www.conventionalcommits.org/pt-br/)):

| Commit | Exemplo | Versão |
|---|---|---|
| `tipo!:` ou `BREAKING CHANGE:` no corpo | `feat!: novo formato de backup` | 1.12.0 → 2.0.0 |
| `feat:` | `feat(timer): vibrar ao zerar` | 1.12.0 → 1.13.0 |
| qualquer outro | `fix: ...`, `chore: ...`, `docs: ...` | 1.12.0 → 1.12.1 |

A primeira tag sai do `versionName` de `app/build.gradle.kts` (`1.12` → `v1.12.0`). O `versionName` do app não muda sozinho.

## Como instalar no celular (sideload)

### Opção A — por Bluetooth (do Windows para o celular)
1. Ligue o Bluetooth no celular e no computador e pareie os dois uma vez: *Windows: Configurações → Bluetooth e dispositivos → Adicionar dispositivo*.
2. No Windows, abra *Configurações → Bluetooth e dispositivos → Dispositivos → Enviar ou receber arquivos via Bluetooth → Enviar arquivos*. Escolha o celular e o arquivo `dist/treino.apk`.
3. No celular, aceite o arquivo recebido. Ele vai para a pasta *Download* (ou *Bluetooth*, dependendo do aparelho).
4. Abra o arquivo pela notificação ou pelo app **Arquivos** e siga os passos 3 a 5 da Opção B.

Alguns celulares recusam receber `.apk` por Bluetooth. Nesse caso, use a Opção B.

### Opção B — sem cabo, por Drive/e-mail/WhatsApp
1. Copie `dist/treino.apk` para o celular. Pode mandar para você mesmo pelo Google Drive, por e-mail ou pelo WhatsApp, ou copiar pelo cabo USB para a pasta *Download*.
2. No celular, abra o arquivo pelo app **Arquivos** (ou pela notificação de download).
3. Na primeira vez o Android avisa que a instalação de apps dessa fonte está bloqueada. Toque em **Configurações**, ative **Permitir desta fonte** e volte.
4. Toque em **Instalar**. Se o Play Protect avisar que o app é desconhecido, toque em **Mais detalhes → Instalar assim mesmo**. O aviso aparece porque o app não veio da Play Store.
5. Abra o **Treino**.

### Opção C — com cabo, via `adb`
1. No celular, ative as **Opções do desenvolvedor**: *Configurações → Sobre o telefone →* toque 7 vezes em **Número da versão**. Depois ative a **Depuração USB**.
2. Conecte o cabo e aceite o pedido de autorização no celular.
3. No computador, com o [platform-tools](https://developer.android.com/tools/releases/platform-tools) instalado:
   ```powershell
   adb install -r dist/treino.apk
   ```

### Atualizar para uma versão nova
Repita a instalação com o APK novo. Os dados continuam, porque a chave é a mesma. Por precaução, faça um backup em *Ajustes → Exportar backup* antes de atualizar.

> Se aparecer "app não instalado" ou "conflito de pacote", a versão no celular foi assinada com outra chave. Exporte o backup, desinstale o app, instale o novo e importe o backup.

## Backup
*Ajustes → Exportar backup* grava um arquivo `.json` com tudo: plano, semana e histórico. Guarde-o fora do celular.
*Importar backup* mostra o que tem no arquivo e, depois de você confirmar, **substitui todos os dados atuais**. Se o arquivo for inválido, nada é alterado.

## Roteiro de teste manual
1. Abra o app: o treino do dia da semana aparece. No domingo aparece "Descanso".
2. Abra um exercício. Digite peso e reps nas 3 séries e toque em ✓ em cada uma. Volte: o card fica "✓ Feito". Num dia seguinte com o mesmo exercício, as séries vêm vazias e o card "Última vez" mostra o que você fez.
3. Num exercício, digite `22, 5` no peso: o campo fica `22,5`. Letras e `+` não entram. Numa série com o peso vazio, toque em ✓: não marca, e o campo kg fica vermelho. Marque "sem peso": o ✓ passa a marcar. Com reps e sem peso numa série, toque em Concluir: aparece "Falta o peso".
4. Abra um exercício unilateral (ex.: Serrote) e confira os campos E e D. Digite 12 em E: aparece → entre os campos, e tocar nela põe 12 em D. Apague E: aparece ←.
5. Pule um exercício: o card mostra "Pulado".
6. Escreva uma observação. Feche e reabra o app: tudo continua lá.
7. **Juntar**: em *Hoje → + Juntar treino*, escolha "Posterior e panturrilha", desmarque "Panturrilha sentada" e junte. Só os exercícios marcados entram.
8. Em *Plano*, confira que os treinos de quarta e de sábado continuam iguais.
9. Abra um exercício feito e toque em "📈 Ver evolução": aparecem o gráfico de evolução e a lista por data. Marque uma série como "sem peso" e confira que ela conta só as repetições.
10. Na aba *Hoje*, toque em ‹ para voltar alguns dias e registre um treino passado. Na aba *Histórico*, o dia aparece na lista. Toque nele para abrir e corrigir.
11. Em *Plano*, abra um treino. Mude a faixa de um exercício e reordene com ↑/↓. O histórico mostra a meta antiga nos dias anteriores.
12. Em *Ajustes*, exporte o backup, importe o mesmo arquivo e confira que os dados são os mesmos.
13. Em *Ajustes*, troque o tema para Claro e depois volte para Escuro.
14. **Timer**: num exercício de 3 séries, toque no ✓ da série 1: a barra aparece com 2:00. Volte para *Hoje*: a barra continua contando. Toque em +30s e +1min. Espere zerar: o celular vibra curto 3 vezes e fica em 0:00. +30s volta a contar. Repita com o celular bloqueado: ao zerar, vibra do mesmo jeito. Marque as séries 2 e 3: o ✓ da 3 (que fecha o exercício) não recomeça o timer. Toque em "Parar": a barra some. Toque no ⏱ do topo: a barra aparece em 0:00.
15. **Dia futuro**: na aba *Hoje*, toque em ›: aparece o treino de amanhã pelo plano, sem botões de registrar e sem abrir exercício. Toque na data e escolha um dia do mês que vem. Toque em "Voltar para hoje": volta para o dia atual.
16. **Tela ligada**: com o "tempo limite da tela" do celular em 30 s, toque no ✓ de uma série e não toque mais em nada: a tela fica ligada até o timer zerar e depois apaga. Sem timer (ou depois de "Parar"), deixe o app aberto sem tocar: a tela apaga no tempo normal.
17. **⏬ Copiar para baixo**: num exercício de 4 séries, digite peso e reps na série 1 e toque no ⏬ embaixo do "1": as séries 2, 3 e 4 ficam iguais, sem ✓. Mude a série 3 e toque no ⏬ da série 2: o app pergunta, dizendo que a série 3 será substituída. A série 1 não muda, e a série 4 não tem ⏬.

## Estrutura
```
build.ps1                 build no Windows (Docker)
.github/workflows/ci.yml  testes + tag semver a cada push na main
docker/                   Dockerfile, script de build, chave de debug
app/src/main/java/br/treino/app/
  data/                   Room: entidades, DAO, repositório, plano inicial (Seed)
  domain/                 regras puras: peso em texto, última vez, gráfico de evolução
  backup/                 formato JSON do backup + validação
  ui/                     telas Compose: today, exercise, history, plan, settings
app/src/test/             testes unitários (JVM)
BACKLOG.md                estórias e bugs
REQUISITOS.md             requisitos originais (somente leitura)
```

Tecnologias: Kotlin 2.0, Jetpack Compose + Material 3, Room, Navigation Compose e kotlinx-serialization. O minSdk é 26 (Android 8.0 ou mais novo).
