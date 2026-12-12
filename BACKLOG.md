********************
🟩 Build no Docker gera o APK de debug
********************
Como usuário, quero gerar o APK com um único comando no Windows usando Docker, sem instalar o Android SDK, e poder instalar versões novas por cima da antiga sem perder dados.
____________________
1. `./build.ps1` constrói a imagem (se preciso), roda os testes unitários e gera `dist/treino.apk`.
2. O APK é assinado sempre com a mesma chave de debug (`docker/debug.keystore`), então uma versão nova instala por cima da anterior mantendo os dados.
3. O cache do Gradle fica num volume Docker para builds seguintes mais rápidos.
4. Se algum teste falhar, o build falha e nenhum APK novo é copiado.
--------------------
********************
🟩 Plano inicial pré-cadastrado
********************
Na primeira abertura, o app já vem com o plano de segunda a sábado descrito no REQUISITOS, e domingo é descanso.
____________________
1. Os 6 treinos existem com os exercícios, séries e faixas de repetição do REQUISITOS, na mesma ordem.
2. Cada dia da semana (seg–sáb) aponta para o seu treino; domingo não tem treino (descanso).
3. "Elevação lateral com halteres" é um único exercício usado na segunda e na quinta, com histórico compartilhado.
4. Tríceps francês unilateral e serrote vêm marcados como unilaterais.
5. O pré-cadastro só acontece uma vez (ao criar o banco); não duplica ao reabrir o app.
--------------------
********************
🟩 Treino do dia automático e troca manual
********************
Ao abrir o app, quero ver o treino do dia da semana, e poder trocar por outro treino a qualquer momento.
____________________
1. A tela Hoje mostra a data e o treino que cai no dia da semana atual.
2. Domingo (ou dia sem treino) mostra "Descanso" com um botão para escolher um treino mesmo assim.
3. "Trocar treino" lista todos os treinos; ao escolher, os exercícios ainda sem registro são substituídos pelos do novo treino.
4. Exercícios que já têm série marcada como feita (ou foram pulados) continuam na lista após a troca.
5. A troca vale só para hoje; o plano da semana não muda.
--------------------
********************
🟩 Juntar treinos na mesma sessão
********************
Quero juntar outro treino ao de hoje (ex.: quarta + sábado = perna completa), escolhendo quais exercícios dele vou fazer. O registro fica na data de hoje e o plano não muda.
____________________
1. "+ Juntar treino" lista os outros treinos; ao escolher um, aparece uma lista com caixas de seleção de seus exercícios, todas marcadas.
2. Só os exercícios marcados são adicionados à sessão de hoje.
3. Exercício que já está na sessão não aparece duplicado.
4. O cabeçalho mostra os nomes dos treinos juntados.
5. Na próxima ocorrência de cada dia, o treino aparece normal, como no plano.
--------------------
********************
🟩 Ajustar só a sessão de hoje
********************
Quero adicionar ou tirar exercícios do treino de hoje sem mexer no plano.
____________________
1. "+ Exercício" permite escolher qualquer exercício cadastrado ou criar um novo, adicionando-o só à sessão de hoje.
2. "Tirar de hoje" remove o exercício da sessão, sempre com confirmação.
3. Tirar de hoje é diferente de pular: não fica registro nenhum.
4. O plano (aba Plano) continua igual depois desses ajustes.
--------------------
********************
🟩 Registrar séries
********************
Para cada exercício, quero registrar cada série com peso e repetições, de forma rápida e com uma mão.
____________________
1. A tela do exercício mostra uma linha por série planejada, com campo de peso, campo de repetições e um botão grande "✓".
2. O peso é só número, com vírgula ou ponto decimal (ex.: 2,5), no teclado numérico. Desde a v1.13.1 não aceita texto (ver bug "Peso com texto deixava o gráfico errado").
3. Repetições usam teclado numérico.
4. Só séries feitas contam (histórico, gráfico, progressão). Uma série fica feita pelo ✓ dela ou pelo botão "Concluir" do exercício: "Concluir" marca como feitas as séries com repetições preenchidas e remove as que ficaram sem repetições. Ao atualizar para a v1.3, o app aplica o "Concluir" uma única vez em todos os exercícios já cadastrados (não pulados).
5. "+ série" e "− série" adicionam/removem séries só na sessão de hoje.
6. Tudo é salvo automaticamente, sem botão salvar; fechar o app não perde nada.
7. Para gráfico e progressão, vale o número digitado; peso vazio fica fora do gráfico.
--------------------
********************
🟩 Exercícios unilaterais
********************
Em exercícios unilaterais (ex.: tríceps francês unilateral, serrote), quero registrar as repetições do lado esquerdo e do direito separadamente.
____________________
1. Exercício unilateral mostra os campos "E" e "D" no lugar de um único campo de repetições.
2. O histórico e a "última vez" mostram E e D separados.
--------------------
********************
🟩 Pular exercício
********************
Quero marcar um exercício como pulado, sem que isso conte como falta nem atrapalhe o histórico.
____________________
1. Botão "Pular exercício" na tela do exercício alterna o estado pulado; o card na tela Hoje mostra "pulado".
2. Pulado aparece no histórico em cinza, mas não entra no gráfico, na "última vez" nem na regra de progressão.
3. Exercício que ficou pendente (nem feito nem pulado) não aparece no histórico.
--------------------
********************
🟩 Observação por exercício
********************
Quero escrever uma observação opcional em cada exercício do dia (ex.: "leve incômodo no pé").
____________________
1. Campo de texto opcional na tela do exercício, salvo automaticamente.
2. A observação aparece no histórico na data correspondente e no card "Última vez".
--------------------
********************
🟩 Última vez em destaque, campos vazios
********************
Ao abrir um exercício, quero ver bem visível o que fiz na última vez. Quando abrir um treino, tire o peso e as repetições da última vez, mas mantenha no label acima quanto fiz.
____________________
1. Card no topo "Última vez — dd/mm" com peso e repetições de cada série feita.
2. A última vez é a sessão mais recente anterior a hoje em que aquele exercício teve série feita, em qualquer treino ou dia.
3. Ao abrir um treino, as séries vêm vazias: peso, repetições e "sem peso" não vêm da última vez. Vale também para juntar treino, trocar treino e adicionar exercício ao dia.
4. Sem histórico, o card diz "Primeira vez".
5. Dias que já estavam abertos antes da v1.9 continuam com os valores que já tinham.
--------------------
********************
🟩 Subir o peso: quem decide é o usuário
********************
Quem escolhe subir o peso sou eu: fazer 3×20 não quer dizer que foi fácil. O app não decide pela quantidade de repetições; ele só me lembra do que eu marquei.
____________________
1. Na tela do exercício há a opção "Na próxima vez, subir o peso" (desligada por padrão).
2. Na próxima vez que o exercício for feito (em qualquer dia ou treino), aparece o aviso "↑ Subir o peso — você marcou isso na última vez (data)" e o selo no card do dia.
3. Não há mais sugestão automática pela faixa de repetições.
4. É só um aviso: não altera nenhum valor.
--------------------
********************
🟩 Histórico por exercício
********************
Quero ver o histórico de cada exercício, com uma lista por data e um gráfico que mostre a evolução de peso, séries e repetições.
____________________
1. Na tela do exercício, o botão "📈 Ver evolução (gráfico)", logo abaixo do card "Última vez", abre o histórico daquele exercício (também pelo ícone no canto superior direito).
2. Gráfico de evolução por dia, com esta conta:
   - se o exercício tem peso: peso × nº de repetições × nº de séries;
   - se o exercício não tem peso: nº de repetições × nº de séries;
   - se o exercício tem séries com e sem peso: cada série é calculada conforme os pontos acima.
3. O label de cada ponto mostra apenas o valor do dia (ex.: "212"); a data fica no eixo dos dias.
4. Séries com peso não anotado (vazio, sem marcar "sem peso") ficam fora da conta.
5. Lista por data (mais recente primeiro) com cada série, observação e selo "pulado".
6. Botões "Dia | Semana" acima do gráfico; a tela abre sempre em Dia.
7. Por semana (domingo a sábado), cada ponto é a soma da semana: a mesma conta com todas as séries da semana. O ponto fica na data do domingo. Útil quando o exercício é feito em 2 dias diferentes e numa semana falto algum dia.
8. Semana sem o exercício não tem ponto.
--------------------
********************
🟩 Editar o plano
********************
Quero alterar o plano de forma definitiva sem alterar o histórico já salvo.
____________________
1. Na aba Plano posso criar, renomear e remover treinos.
2. Em cada treino posso adicionar exercício (novo ou existente), renomear, remover, reordenar (↑/↓), mudar número de séries, faixa de repetições e a opção unilateral.
3. Mudanças valem para as próximas sessões; sessões passadas mantêm séries e faixa daquele dia.
4. Remover um exercício do plano não apaga seu histórico.
5. Renomear um exercício mantém o histórico ligado a ele.
--------------------
********************
🟩 Editar a semana
********************
Quero escolher qual treino cai em cada dia da semana.
____________________
1. A aba Plano tem a seção "Semana" com os 7 dias, cada um com um treino ou "Descanso".
2. A mudança vale a partir da próxima vez que o app criar a sessão do dia.
--------------------
********************
🟩 Tema escuro por padrão
********************
O app abre em tema escuro, mas posso trocar.
____________________
1. Na primeira abertura o tema é escuro.
2. Em Ajustes posso escolher Escuro, Claro ou Seguir o sistema; a escolha fica salva.
3. Botões e campos são grandes, fáceis de tocar com uma mão.
--------------------
********************
🟩 Backup: exportar e importar JSON
********************
Quero exportar todos os dados para um arquivo JSON e importar de volta.
____________________
1. "Exportar" abre o seletor de arquivos do Android e grava um JSON com plano, semana e todo o histórico.
2. "Importar" abre o seletor, valida o arquivo e pede confirmação antes de substituir todos os dados atuais.
3. Arquivo inválido mostra uma mensagem de erro e não altera nada.
4. Exportar e importar em seguida resulta nos mesmos dados.
--------------------
********************
🟩 README: compilação e instalação
********************
Quero instruções claras de como gerar o APK e instalar no celular.
____________________
1. README explica o app, como compilar com Docker e onde fica o APK.
2. Passo a passo de sideload no celular (copiar o APK, permitir fontes desconhecidas, instalar) e alternativa via `adb`.
3. Roteiro de teste manual das funções principais.
--------------------
********************
🟩 Série "sem peso"
********************
Quero marcar que fiz uma série sem peso (ex.: agachamento só com a barra, que não anoto), e isso deve ser diferente de peso não anotado. "Sem peso" é por série, não pelo exercício todo.
____________________
1. Cada série tem a opção "sem peso"; marcada, o campo de kg dessa série mostra "sem peso".
2. Série "sem peso" registra só repetições: aparece como "12 reps" no histórico e na "Última vez".
3. No gráfico de evolução, série sem peso conta nº de repetições × nº de séries (ver estória do histórico).
4. Peso vazio sem marcar "sem peso" continua significando "não anotado" e fica fora do gráfico.
5. "+ série" copia a opção da série anterior. O próximo treino não copia (as séries vêm vazias; ver estória da última vez).
6. Atualizar o app da versão 1.0 mantém todos os dados (migração do banco), e backups da 1.0 continuam importando.
--------------------
********************
🟩 Gráfico de repetições por dia
********************
Além do gráfico de evolução, quero um gráfico só de repetições por dia para cada exercício. Detalhes a definir antes de implementar.
____________________
1. (a definir com o usuário)
--------------------
********************
🟩 Registrar e editar treinos passados
********************
Quero colocar os valores de treinos de dias passados, e corrigir dias já registrados.
____________________
1. Na aba Hoje, as setas ‹ › mudam o dia e tocar na data abre um calendário. Dias futuros só para ver (ver estória "Ver treinos futuros").
2. Dia passado sem registro mostra "Registrar <treino daquele dia da semana>" e "Escolher outro treino". Só cria o registro quando um dos dois é tocado.
3. Num dia passado funciona tudo igual a hoje: trocar, juntar, adicionar/tirar exercício, séries, "sem peso", pular, observação.
4. A "última vez" e o aviso de subir o peso usam os treinos anteriores à data escolhida.
5. "Voltar para hoje" volta ao dia atual.
--------------------
********************
🟩 Histórico como lista de dias
********************
A aba Histórico deve mostrar os dias treinados, não uma lista de exercícios.
____________________
1. A aba Histórico lista os dias com algo feito ou pulado, do mais recente para o mais antigo.
2. Cada dia mostra a data, o(s) treino(s), os exercícios feitos e os pulados.
3. Tocar num dia abre esse dia para ver e editar (mesma tela da aba Hoje).
4. O gráfico de evolução de cada exercício fica no botão "📈 Ver evolução" da tela do exercício.
--------------------
********************
🟩 Visual moderno
********************
As cores antigas (verde forte) pareciam de site antigo. O visual deve ser limpo e atual.
____________________
1. Paleta neutra (grafite no escuro, cinza-claro no claro) com um único destaque azul; âmbar só para o aviso de subir o peso.
2. Cantos arredondados nos cartões e botões; botões secundários preenchidos em tom neutro, sem contorno.
3. Tema escuro continua o padrão; claro e "seguir o sistema" usam a mesma linguagem.
--------------------
********************
🟩 Marca de exercício feito na lista do dia
********************
Na lista do dia, quero ver de relance quais exercícios já fiz.
____________________
1. Exercício com todas as séries marcadas com ✓ mostra um ✅ verde ao lado do nome.
2. Exercício pendente, pela metade ou pulado mostra um círculo vazio no mesmo lugar (mais apagado quando pulado).
--------------------
********************
🟩 Mudar a ordem dos exercícios num dia
********************
Quero mudar a ordem dos exercícios de um dia, sem mudar o plano.
____________________
1. Com 2 ou mais exercícios no dia, aparece "Mudar ordem" acima da lista.
2. Ligado, cada card mostra ↑ ↓ no lugar do menu; "Pronto" volta ao normal.
3. A nova ordem fica salva naquele dia (hoje ou passado) e não muda a ordem do plano.
--------------------
********************
🟩 Timer de descanso
********************
Quero um timer de 2 minutos sempre que eu terminar uma série, e poder iniciar um timer quando troco de aparelho e quero descansar 2 ou 3 min.
____________________
1. O ✓ de uma série começa um timer de 2 min (recomeça se já estava contando). O ✓ que fecha o exercício (todas as séries marcadas) não começa timer, e "Concluir" também não.
2. O timer aparece numa barra em todas as telas, com os botões "Parar", "−30s", "+30s" e "+1min".
3. "+30s" e "+1min" adicionam tempo tanto quando ele está contando quanto quando já terminou.
4. "−30s" diminui o tempo, caso eu aperte demais os outros; se passar de zero, fica em 0:00.
5. Quando zera, o celular vibra de forma curta 3x, sem som, e o timer fica em 0:00. "Parar" pede confirmação e esconde a barra.
6. Com a barra escondida, o ícone ⏱ no topo das telas abre a barra em 0:00 para iniciar um timer com +30s/+1min.
7. O timer continua certo se o app for para segundo plano ou for fechado pelo Android.
8. A vibração do item 5 acontece também com o celular bloqueado, no silencioso ou com o app em segundo plano. Se o timer for somado depois de zerar (+30s/+1min), vibra de novo quando zerar outra vez. "Parar" cancela a vibração.
9. Se o próprio −30s levar o timer a 0:00, não vibra.
--------------------
********************
🟩 Confirmação antes de apagar
********************
Apaguei uma série sem querer e só percebi pelo gráfico. Deve haver uma confirmação antes de deletar qualquer coisa: série, exercício, treino, dia etc. Antes de parar o timer também.
____________________
1. "− série" sempre pergunta antes de remover a última série, feita ou não.
2. "Concluir" pergunta antes se for apagar séries sem repetições, dizendo quais. Se não for apagar nada, conclui direto.
3. "Tirar deste dia" sempre pergunta, mesmo se o exercício não tem série feita.
4. "Trocar treino" pergunta antes, listando os exercícios que vão sair do dia. Se nenhum vai sair, troca direto.
5. "Parar" no timer pergunta antes.
6. Apagar treino, remover exercício do plano e importar backup continuam perguntando.
--------------------
********************
🟩 Ver treinos futuros
********************
Gostaria de também poder ver os treinos de amanhã. Hoje é travado até o dia de hoje.
____________________
1. A seta › e o calendário da aba Hoje vão para qualquer dia futuro.
2. Dia futuro é só para ver: mostra o nome do treino que o plano põe naquele dia da semana e seus exercícios (séries × faixa, E/D). Dia sem treino no plano mostra "Descanso".
3. Dia futuro não cria registro e não tem trocar, juntar, adicionar exercício nem séries. Se o plano mudar antes do dia, a tela já mostra o plano novo.
4. Em qualquer dia que não seja hoje, o botão "Voltar para hoje" volta rapidamente para o dia atual.
--------------------
********************
🟩 Tela não apaga com o timer contando
********************
Quero deixar o app travado, sem desligar a tela do celular quando ele estiver aberto. Depois: talvez seja melhor o celular só não desligar quando o timer estiver sendo executado. Se ele não estiver sendo executado, pode desligar.
____________________
1. Com o app aberto na frente e o timer de descanso contando, a tela não apaga sozinha, em qualquer tela do app.
2. Sem timer, ou com o timer em 0:00, a tela apaga no tempo normal do celular.
3. Ao sair do app (tela inicial, outro app), o celular volta a apagar a tela no tempo normal.
4. O botão de bloquear do celular continua funcionando.
--------------------
********************
🟩 Copiar peso e repetições para as séries de baixo
********************
Na tela onde coloco os pesos e as repetições, quero um botão embaixo do número da série que copie o peso e as repetições para as séries abaixo. Eu coloco os valores na primeira série e tenho que copiar pras de baixo. Se o botão estiver na série 1, copia pra todas de baixo; se for na série 2, pra de baixo mas não pra 1, etc. A última série não tem botão. Copia os valores pra baixo apenas.
____________________
1. Embaixo do número de cada série há um botão ⏬, menos na última série.
2. O ⏬ copia o peso, o "sem peso" e as repetições (E e D nos unilaterais) daquela série para todas as séries de baixo. As séries de cima não mudam.
3. O ✓ não é copiado: cada série de baixo continua feita ou não, como estava.
4. Se alguma série de baixo já tem outro valor digitado, o app pergunta antes, dizendo quais séries serão substituídas. Se as de baixo estão vazias ou já iguais, copia direto.
--------------------
********************
🔴 Bug: peso com texto deixava o gráfico errado
********************
O valor do peso não pode ser texto. Eu sem querer escrevi "22, 5" (com espaço), ele aceitou e o gráfico ficou errado (somou 22 + 5 = 27). Corrigido na v1.13.1.
____________________
1. O campo de peso aceita só dígitos e uma vírgula ou ponto; espaço, letras e "+" são ignorados ao digitar ("22, 5" vira "22,5"). O botão "teclado abc" saiu.
2. Pesos antigos gravados como texto: ao abrir o app (e ao importar backup), o que é simples (espaço) é consertado sozinho ("22, 5" → "22,5") e o gráfico é recalculado.
3. O que não dá para consertar sozinho ("20+2,5", "6 em cada mão") fica fora do gráfico, e o app pergunta um por um: mostra o texto antigo, o exercício, a data e a série, com "Salvar" (peso em kg), "Sem peso" e "Depois" (pergunta de novo na próxima vez que abrir o app).
--------------------
********************
🔴 Bug: série aceita sem peso informado
********************
Não podemos aceitar que o usuário não informe um peso no exercício. Ele precisa informar ou apertar "sem peso". Corrigido na v1.14.0.
____________________
1. O ✓ de uma série com o kg vazio (e sem "sem peso") não marca: o campo kg fica vermelho com "Informe o peso ou marque sem peso".
2. O "Concluir" não conclui se alguma série que ficaria feita (já feita ou com repetições) está sem peso, e diz quais séries são.
3. Séries antigas já feitas com o peso vazio entram na correção um por um (Salvar / Sem peso / Depois). As vazias são um problema; as "sem peso" são sem peso e ficam como estão.
--------------------
********************
🟩 Copiar repetições para o lado (unilateral)
********************
Assim como temos o botão de copiar pra baixo, poderíamos ter um de copiar pro lado em séries unilaterais: um botão seta pra esquerda e um pra direita, que só aparece se um dos 2 for preenchido, de acordo com o preenchimento.
____________________
1. Entre os campos E e D aparece uma seta só quando um dos dois está preenchido.
2. E preenchido e D vazio: → copia as repetições de E para D. D preenchido e E vazio: ← copia de D para E.
3. Os dois preenchidos ou os dois vazios: sem seta. O espaço da seta fica reservado, para os campos não mudarem de tamanho.
--------------------
********************
🔴 Débito: sem testes instrumentados (banco e telas)
********************
Os testes automáticos cobrem só as regras puras (peso em texto, última vez, gráfico de evolução, plano inicial e backup). As consultas do Room e as telas são verificadas só manualmente, pelo roteiro do README, porque um emulador dentro do Docker no Windows não é confiável.
____________________
1. Testes do Room (consultas e transações de sessão, juntar e trocar treino) rodando no build.
2. Ao menos um teste de tela do fluxo "registrar série".
--------------------
