Quero que você crie um aplicativo Android simples para eu registrar meus treinos de musculação na academia. Uso no celular, durante o treino, então tem que ser rápido e fácil de usar com uma mão. Interface em português do Brasil.

## Stack e requisitos técnicos
- Kotlin + Jetpack Compose + Material 3, banco local Room. Funciona 100% offline, sem login e sem internet.
- Tema escuro por padrão, botões grandes, campos numéricos com teclado numérico.
- Me entregue um APK de debug e me explique, passo a passo, como instalar no meu celular (sideload).
- Antes de programar, me mostre um plano curto (telas e modelo de dados) e espere eu aprovar.

## O que o app precisa fazer
1. Mostrar o treino do dia, escolhido automaticamente pelo dia da semana, mas eu posso trocar manualmente de treino a qualquer momento.
2. Eu posso juntar dois treinos na mesma sessão (por exemplo, quarta + sábado). Nesse caso, a lista mostra os exercícios dos dois, e o registro fica salvo na data de hoje.
3. Eu posso marcar um exercício como "pulado". Pulado não conta como falta nem atrapalha o histórico.
4. Para cada exercício, eu registro cada série: peso (kg, aceita decimal, ex.: 2,5) e repetições. O número de séries é o planejado, mas eu posso adicionar ou remover séries.
5. O campo do peso aceita texto livre curto além do número, porque às vezes uso "20+2,5" (pilha da máquina + pino de ajuste fino) ou "6 em cada mão".
6. Para exercícios unilaterais (ex.: tríceps francês unilateral, serrote), registro repetições do lado esquerdo e do direito separadamente.
7. Campo de observação opcional por exercício (ex.: "leve incômodo no pé").
8. Ao abrir um exercício, mostrar bem visível o que fiz na última vez (peso e repetições de cada série), para eu comparar.
9. Regra de progressão dupla: cada exercício tem uma faixa de repetições (ex.: 10–15). Se na última vez eu bati o topo da faixa em todas as séries, o app mostra uma sugestão "pode subir o peso". É só uma sugestão, eu decido.
10. Histórico por exercício, com lista por data e um gráfico simples de evolução do peso.
11. Eu posso editar o plano: adicionar, remover, renomear e reordenar exercícios, trocar a faixa de repetições e o número de séries, e mudar qual treino cai em cada dia da semana.
12. Exportar e importar backup (JSON ou CSV).

## Plano inicial (pré-cadastrar). Formato: exercício: séries x faixa de repetições
SEGUNDA – Peito e ombro
- Supino inclinado (halteres): 3 x 10–15
- Supino reto com halteres: 3 x 10–15
- Elevação lateral com halteres: 3 x 12–20

TERÇA – Costas e parte de trás do ombro
- Puxada alta: 3 x 10–15
- Remada sentada com apoio no peito (pegada neutra): 3 x 10–15
- Crucifixo invertido: 3 x 12–20

QUARTA – Quadríceps e panturrilha
- Agachamento: 3 x 8–12
- Leg press horizontal: 3 x 10–15
- Cadeira extensora: 3 x 10–15
- Panturrilha em pé: 3 x 12–20

QUINTA – Peito, tríceps e ombro
- Supino máquina: 3 x 10–15
- Voador: 3 x 10–15
- Tríceps na polia (corda): 3 x 12–20
- Tríceps francês unilateral com haltere (unilateral): 3 x 12–20
- Elevação lateral: 3 x 12–20

SEXTA – Costas e bíceps
- Puxada com triângulo: 3 x 10–15
- Serrote (unilateral): 3 x 8–12
- Rosca alternada: 3 x 12–20
- Rosca martelo: 3 x 12–20

SÁBADO – Posterior e panturrilha
- Cadeira flexora: 4 x 10–15
- Stiff com halteres: 3 x 8–12
- Panturrilha sentada: 3 x 12–20

Domingo é descanso.

Comece pelo plano e me pergunte o que for ambíguo antes de implementar.