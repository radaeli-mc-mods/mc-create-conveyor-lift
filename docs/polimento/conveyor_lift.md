# Conveyor Lift · diagnóstico visual

**Veredito: remodelagem parcial e retextura completa.** A silhueta, as medidas e o circuito das bandejas funcionam e ficam. O que afasta o lift dos outros mods é o material, todo cinza, e a malha, feita de chapas mais finas que 1 px. Trocar só a textura não resolve o lift aberto.

Vale para `conveyor_lift` e `enclosed_conveyor_lift`, que dividem peças e atlas. Diagnóstico de 26/12/2026, sobre os modelos anteriores. Depois dele, o lift aberto passou para a [opção D](#no-mod) e o fechado ganhou [a mesma família](#lift-fechado--26122026). O diagnóstico abaixo descreve o visual antigo.

![Variantes atuais](img/conveyor_lift_variantes.png)

## Evidências e limites

[Estúdio interativo](../../runs/visual-review/diagnostico.html) · [Contexto com Create, FBI, Horns e RC](../../runs/visual-review/contexto.png) · [No jogo, aberto](../../runs/visual-review/jogo-aberto.png) · [No jogo, fechado](../../runs/visual-review/jogo-fechado.png) · [Ícones](../../runs/visual-review/icones.png). Os arquivos em `runs/` são locais, porque mostram assets do Create.

Réguas: guia visual v2.1 do Fly by Instruments, guia visual do Create: RC e a skill de polimento das Horns. No Create, a comparação é com Elevator Pulley, Gantry Carriage, Mechanical Press, Encased Chain Drive, Packager e Andesite Funnel.

| Medida | Lift | FBI | RC | Horns | Create | Meta proposta |
| --- | ---: | ---: | ---: | ---: | ---: | ---: |
| Texels quentes, sem casing | **0%** | 4 a 100% | 19 a 45% | 38 a 90% | 4 a 69% | 35 a 55% |
| Texels escuros visíveis | 7 a 29% | 1 a 33% | 7 a 8% | 1 a 6% | 2 a 14% | até 12% |
| Cubos por segmento ou bloco | 11 a 44 | 2 a 5 | 6 a 13 | 26 a 40 | 5 a 20 | até 18 na base e no topo, até 8 no meio |
| Cubos com coordenada fracionária | **68%** | 0 | 0 | 24 a 61% | 0 a 50% | 0, salvo peça móvel |
| Cubos com menos de 1 px de espessura | **28%** | 0 | 0 | 0 a 12% | 0 a 38% | 0 |
| Texels nas rampas do FBI e do RC | 81 a 87% | 97 a 100% | 98 a 100% | não se aplica | não se aplica | 90% ou mais |
| Densidade 1:1 | sim | sim | sim | sim | quase sempre | manter |

Como ler: quente, escuro e claro contam só o que se vê em quatro vistas oblíquas, sem sombra. O lift foi medido montado, com 4 blocos de altura e bandejas. As outras peças, sozinhas. O FBI usa 4% de tom quente em um bloco só, o Network Bridge. As Horns têm paleta própria e usam meia unidade em peças redondas.

As imagens são renders offline dos mesmos JSON e PNG que o jogo lê. As duas capturas do jogo vêm do teste de placement no Forge 1.20.1, sem shaders. Faltam: inventário no jogo, noite, shaders e o lift ao lado das peças de referência no mesmo mundo.

**Preservar:** as pistas com bandejas em balanço, a boca da altura de um túnel de belt, o duto traseiro com rasgo, a densidade de 1 texel por unidade, de 18 a 29 cores por segmento e o mesmo mapa de textura para os três casings.

## Estudo do lift aberto · quatro opções · 26/12/2026

![Opções](img/conveyor_lift_estudo.png)

[Estúdio interativo](../../runs/visual-review/estudo.html), arquivo local. As opções saíam de `blockbench/tools/open_lift_study.py`, removido depois da escolha e guardado no histórico do Git, que gravava em `build/lift-study/` com os nomes de arquivo do contrato. A coluna Atual é o lift antes da troca.

As quatro resolvem os pontos 3 e 4 do mesmo jeito: malha em unidades inteiras, nenhum sorteio de pixels, base com moldura de andesito e tábuas, mancal em volta do eixo. O que muda é onde ficam a madeira e o casing.

| | Atual | A · Trilho revestido | B · Painel central | C · Mastro e gabinetes | D · Painel e gabinetes |
| --- | ---: | ---: | ---: | ---: | ---: |
| Ideia | | Casing na face externa das pistas | Tábuas entre a subida e a volta, casing no painel e nas pistas | Mastros finos, base fechada e dossel no topo | Coluna da B entre dois gabinetes fechados, que escondem as viradas |
| Cubos: base, meio, topo | 33, 11, 38 | 14, 7, 17 | 14, 7, 18 | 10, 5, 14 | 16, 7, 21 |
| Cubos fixos, 4 blocos | 93 | 45 | 46 | **34** | 51 |
| Cubos por bandeja | 11 | 2 | 2 | 2 | 3 |
| Quente sem casing | 0% | 5% | 19% | 24% | **29%** |
| Quente com andesite | 5% | 11% | 21% | 24% | 31% |
| Quente com brass | 52% | 54% | 64% | 70% | 77% |
| Escuro, pior casing | 15% | 4% | 6% | 4% | 12% |
| Texels nas rampas | 81 a 87% | 100% | 100% | 100% | 99,7%, o resto é borracha |
| Folga da bandeja | 0,14 px | 0,50 px | 0,50 px | 0,50 px | 0,50 px |
| Virada visível na entrada | 38% | 48% | 50% | 29% | **0,1%** |
| Virada visível na saída | 59% | 61% | 64% | 69% | **0%** |
| Bandeja | Roletes de aço | Roletes, aro de andesito | Ripas, aro de andesito | Tábuas | Borracha sobre ferro industrial |
| A favor | | Silhueta atual, coluna vazada | A madeira acompanha a coluna, e o casing se lê de frente e de lado | Silhueta mais reconhecível de longe, menor malha | Virada da bandeja oculta, mais madeira, mesmos gabinetes nas duas portas |
| Contra | | Sem casing continua quase cinza | De frente, o painel esconde a volta das bandejas | Sem casing e andesite ficam iguais | Maior malha das quatro, e o painel esconde a volta de frente |

![Peças](img/conveyor_lift_estudo_pecas.png)

**Recomendação: D.** Pedida depois das três primeiras, junta o painel da B com um gabinete fechado em cada porta. É a que mais se aproxima da meta de cor, com 29% sem casing, e a única que esconde a virada.

### Como a D esconde a virada

![Viradas, B em cima e D embaixo](img/conveyor_lift_estudo_viradas.png)

- **Entrada.** O gabinete da base sobe até Y 20. O ponto mais alto da bandeja virando é 18,5.
- **Saída.** O gabinete do topo vai de Y 9 a 25. A bandeja só começa a dobrar em 12,5 e chega a 23,4.
- **Cortina.** As abas vão até o belt, com 10 px em vez de 8. Com 8 sobrava uma fresta de 2 px que mostrava a bandeja.
- **Medida.** Parte da bandeja em virada que continua à vista, em 6 instantes por porta. A tabela usa 16 vistas na altura dos olhos. De cima, a 35°, a D mostra 3% na entrada e nada na saída. De baixo, a 35°, nada na entrada e 9% na saída, pela passagem por onde a bandeja sobe.
- **Altura mínima.** Com 2 blocos, os gabinetes não se sobrepõem. Sobra um vão de 5 px entre eles.

A dobradiça da cortina não muda. Quando um item empurra a cortina, dá para ver a bandeja por um instante.

### Bandeja da D: borracha sobre ferro

![Bandeja antes e agora](img/conveyor_lift_estudo_bandeja.png)

- **Prateleira.** Chapa de 8 × 8 px e 1 px de espessura em ferro industrial. O aro aparece com 1 px em volta da borracha, e por baixo há uma nervura.
- **Borracha.** Manta de 6 × 6 px, 0,5 px acima do ferro. A pintura segue o Belt: miolo escuro, laterais marrons gastas e as marcas claras da emenda. É uma rampa nova de 8 tons tirada do Belt, com desenho próprio.
- **Por que 0,5 px.** Com 1 px inteiro de altura, a chapa encostava no painel central na descida. Assim a folga continua em 0,50 px.
- **Carga.** A altura de apoio não muda, então o código da carga fica igual.

**Meta.** Os 35% sem casing vieram do RCU, um bloco fechado. Para o lift, a proposta é 30%. A D tinha 32% com ripas e fica em 29% com a borracha, um ponto abaixo.

**Verificado.** Coplanares, passagem da carga e folga das bandejas pelas funções de `check_models.py`, sem erro: 2 blocos com a boca do topo a 0°, 90° e 180°, 3 blocos nas quatro direções e 4 blocos a 0°.

**Limites.** O estudo é offline. O que foi visto no jogo está em [No mod](#no-mod). As quatro usam a mesma boca. A pintura do estudo é por regra; na peça final, as faces grandes viram mapa de pixel. No painel da B e da D há um vão de 3 px por bloco, onde a bandeja vira junto da base.

- [x] Opção escolhida: D.

## No mod

[No jogo, casings](../../runs/visual-review/jogo-d-casings.jpg) · [Cortina e carga](../../runs/visual-review/jogo-d-cortina.jpg). Capturas locais.

| Parte | O que mudou |
| --- | --- |
| Lift aberto | Modelos e texturas da D, nos três casings. A fonte é `blockbench/tools/open_lift.py` |
| Bandeja e cortina | As novas valem para os dois lifts, porque o modelo é um só |
| Ícone do aberto | Refeito com os gabinetes, o painel e a bandeja novos |
| Seleção e colisão | Seguem os gabinetes: a base até Y 20, o topo de Y 9 a 25 |
| Cortina sobre a carga | O ângulo de descanso considera as abas de 10 px |
| Partículas ao quebrar | Sem casing, usam o Andesite Casing em vez do ferro |

Depois das capturas, a boca, o topo e as pistas da base ganharam faces que faltavam em quinas internas. `check_models.py` agora procura faces faltando nos dois lifts.

Nos 4 px da base que entram no bloco de cima, a mira ainda seleciona o segmento do meio, como já acontecia com a boca.

**Verificado em 26/12/2026.** `check_models.py` sem erro, 15 GameTests em cada loader e captura em cliente real no NeoForge, no Forge e no Fabric: três casings, alturas 2, 3 e 4, boca do topo virada, cortina com carga parada, saída bloqueada e fantasma do placement. Falta ver com shaders e à noite.

Isto cobre os pontos 1, 2, 3, 4, 6, 8 e 9 no lift aberto.

## Lift fechado · 26/12/2026

![Fechado](img/conveyor_lift_fechado.png)

[Estúdio interativo](../../runs/visual-review/fechado.html) · [No jogo](../../runs/visual-review/jogo-fechado-novo.jpg), arquivos locais. A fonte é `blockbench/tools/closed_lift.py`. Atual é o fechado antes da troca, e Proposta é o que está no mod.

É o lift aberto do mod com uma cabine em volta da coluna. Base, pistas, painel central, bandeja e boca são as mesmas peças.

| | Atual | Proposta |
| --- | --- | --- |
| Base | Chapa de ferro e soquete | O gabinete do aberto |
| Coluna com janela | Quatro vidros azulados por bloco, com moldura própria | Um vidro na frente e um em cada lado, só com um reflexo curto. A bandeja aparece |
| Coluna sem janela | Chapa com ruído | Chapa de ferro sem casing, tábuas com casing |
| Costas | Fenda de retorno | A mesma fenda, com moldura |
| Topo | X de aço | Gabinete de bloco inteiro: tábuas deitadas, travessa e tábuas em pé |
| Altura 2 | Cabeça própria | A cabeça do aberto, com o vão entre os gabinetes fechado |
| Cubos fixos, 4 blocos | 118 | **48** |
| Quente: sem casing, andesite, brass | 0%, 27%, 81% | 28%, 32%, 89% |
| Escuro, pior casing | 26% | 11% |
| Texels nas rampas | | 100% |
| Folga da bandeja | 0,25 px | 0,50 px |

![Peças](img/conveyor_lift_fechado_pecas.png)

![Casings](img/conveyor_lift_fechado_casings.png)

![Ícone](img/conveyor_lift_fechado_icone.png)

Conferido offline nas alturas 2, 3 e 4, com a boca do topo em direções diferentes: sem faces coincidentes, sem faces faltando e sem bandeja ou carga atravessando a cabine.

**A favor.** Resolve os pontos 1 a 5, 7 e 8 no fechado, e os dois lifts passam a ser uma família.

**Contra.** De longe, fechado e aberto ficam mais parecidos do que hoje. No ícone, a diferença é só o vidro da coluna. Com janela, sem casing e andesite também ficam quase iguais.

- [x] Proposta aprovada e levada ao mod.

| Parte | O que mudou no mod |
| --- | --- |
| Modelos e texturas | Os da proposta, em `textures/block/conveyor_lift/closed/`. As quatro texturas antigas saíram |
| Topo | O blockstate do fechado passou a usar também `open/top_track`, que segue a direção da base |
| Seleção e colisão | A base é a do aberto. A coluna tem 14 px de largura e o topo vai até Y 25 |
| Prévia de placement | Mostra só as duas pontas, porque a boca de baixo agora cabe inteira na base |
| Partículas ao quebrar | Sem casing, usam o Andesite Casing |

**Verificado em 26/12/2026.** `check_models.py` sem erro nos dois lifts, 15 GameTests em cada loader e captura em cliente real no NeoForge, no Forge e no Fabric: três casings, com e sem janela, alturas 2, 3 e 4, boca do topo virada, saída bloqueada, seleção e prévia de placement. Falta ver com shaders e à noite.

## Shading das texturas · 26/12/2026

![Antes e depois](img/conveyor_lift_sombra.png)

[Os três casings](../../runs/visual-review/sombra-brass.png) · [No jogo](../../runs/visual-review/jogo-sombra.jpg), arquivos locais. As texturas dos dois lifts estavam chapadas: uma cor por tábua, por moldura e por chapa. Repintadas com o tratamento dos casings do Create, com padrões próprios.

| Superfície | Antes | Agora |
| --- | --- | --- |
| Moldura | Dois tons claros | Contorno externo escuro e friso claro, que perde luz para a direita e para baixo |
| Tábuas | Três listras iguais | Sombra junto da moldura, luz no centro e tom que muda ao longo do veio |
| Ferro | Cinza único | Sombra na borda e faixas de brilho. Os trilhos ficaram arredondados |
| Cortina | Listras retas | Abas arredondadas, escuras sob a verga e com uma dobra clara perto da ponta |

As cores por textura passaram de 20 a 23 para 24 a 28, todas das mesmas rampas. A geometria não mudou. As regras estão em [visual-spec.md](../visual-spec.md#shading).

**Verificado em 26/12/2026.** `check_models.py` sem erro, 15 GameTests em cada loader e captura em cliente real nos três, ao lado do Andesite e do Brass Casing do Create. As imagens das seções anteriores mostram as texturas antes do shading.

## Copper Casing e Industrial Iron · 26/12/2026

![Cobre e ferro industrial nos dois lifts](img/conveyor_lift_casings_novos.png)

[Ao lado dos blocos do Create](../../runs/visual-review/casings-novos-pecas.png) · [No jogo](../../runs/visual-review/jogo-casings-novos.jpg), arquivos locais. O clique direito com Copper Casing ou com Industrial Iron Block reveste o segmento, como já acontecia com andesite e brass. Clicar de novo com o mesmo bloco remove e devolve. Trocar devolve o anterior.

| Casing | Moldura | Miolo |
| --- | --- | --- |
| Copper Casing | Cobre, com o friso claro no alto e à esquerda | Tábuas cinza escuras, como no bloco do Create |
| Industrial Iron Block | Ferro escuro, com um rebite claro em cada canto | Chapas de ferro fundido |

- O Create não tem um casing de ferro industrial. O material vem do Industrial Iron Block.
- A geometria e o mapa de textura são os mesmos dos outros casings. As texturas anteriores não mudaram.
- O som de aplicar segue o bloco usado. Antes era sempre o de madeira.
- Correção: um segmento removido sem jogador, por drill, explosão ou comando, perdia o próprio casing. Agora ele volta com os outros.

## Eixo recuado e coluna conectada · 26/12/2026

![Coluna conectada nos dois lifts](img/conveyor_lift_conectado.png)

[No jogo](../../runs/visual-review/jogo-conectado.jpg), arquivo local.

| Ponto | Antes | Agora |
| --- | --- | --- |
| Buraco do eixo | Quadrado de 4 px, do tamanho do eixo e no mesmo plano da face. Girando, o eixo cortava a borda e piscava | Octógono preto de 8 px em um painel recuado 0,95 px, a medida da Gearbox do Create. O eixo fica saliente |
| Trilhos e tábuas do aberto | Marca e vão a cada bloco | Correm sem emenda |
| Carcaça, vidro e rasgo do fechado | Moldura em cima e embaixo de cada bloco | Só os montantes verticais. O rasgo traseiro é contínuo |
| Encontro de casings, ou de vidro com parede | Igual aos outros | Uma régua de 2 px marca a troca |
| Wrench em segmento com casing | Girava a boca ou alternava a janela | Tira e devolve o casing. O clique seguinte age no lift |

O verificador de modelos também achou, com altura 2 e o topo virado, um plano dividido entre a aba do eixo e a boca de baixo. A aba foi estreitada antes de ir ao jogo.

**Verificado em 26/12/2026.** `check_models.py` sem erro, 16 GameTests em cada loader e captura em cliente real nos três, com os cinco visuais de casing somados às duas rodadas do dia, alturas 2, 4 e 5 e o eixo ao lado da Gearbox e do Encased Chain Drive. Falta ver com shaders e à noite.

## Topo sólido e trilho alinhado · 26/12/2026

| Ponto | Causa | Correção |
| --- | --- | --- |
| "Parede" com o fundo aberto na porta de cima | Lift salvo antes de o trilho ter direção própria. O jogo preencheu norte, e o trilho do topo ficou girado em relação à coluna | O lift confere os segmentos ao carregar e alinha o trilho. A peça volta a ser a coluna, sem fundo aberto |
| Lasca cinza junto da tábua | A bandeja atravessava a tábua desse trilho girado | Some com o alinhamento |
| Barra atrás do eixo, vista só de baixo | A borda inferior da parede do cabeçote cruzava o vão recuado | A borda existe só fora do vão |
| Clique direito inseria itens de qualquer lado | Qualquer ponto da base ou do topo aceitava o item | Só a cortina da boca insere ou retira. O resto coloca blocos |
| Bloco colocado por dentro do cabeçote | O cabeçote terminava no meio do bloco de cima, que estava vazio para o jogo | O cabeçote ocupa o bloco de cima inteiro. Um bloco sem item, `lift_head`, repassa casing, Wrench e quebra ao lift |
| Chute e Funnel não alimentavam o lift | Só a boca e a ponta da coluna aceitavam itens, e só no sentido da porta | Todo bloco do lift aceita e entrega itens por qualquer lado via Funnel e Chute. Belt direto só pela boca de entrada |

O bloco acima do topo agora precisa estar livre para colocar um lift. Com o topo na grade de 16 px, Chutes, Funnels e outros blocos encaixam direto nele. A moldura ganhou um travessão na altura da verga da boca, que dá a volta no cabeçote.

**Verificado em 26/12/2026.** `check_models.py` sem erro, 19 GameTests em cada loader, captura em cliente real nos três e o alinhamento conferido em uma cópia de um mundo antigo no NeoForge.

## Brackets, Weathered Iron e Train Casing · 26/12/2026

[No jogo](../../runs/visual-review/jogo-brackets.jpg), arquivo local.

| Novo | Desenho |
| --- | --- |
| Wooden e Metal Bracket | Uma placa de 10 × 10 px em cada lado do segmento, encostada no bloco vizinho. No aberto, duas garras saem dela e abraçam o trilho por fora, na frente e atrás |
| Weathered Iron Block | Ferro marrom com pontos de musgo e um rebite claro em cada canto |
| Train Casing | Moldura dourada clara e miolo escuro polido, com um reflexo inclinado |

- **Passagem das bandejas livre.** As garras terminam em x = 3 na frente. A bandeja começa em x = 4, e a maior carga, em x = 3,5. O `check_models.py` passa as bandejas e a carga por elas: folga de 0,50 e 1,07 px, as mesmas de antes.
- **Fechado.** A carcaça já cobre os trilhos, então o bracket é só a placa de cada lado.
- **Portas.** Não aceitam bracket.
- **Versão inicial**, para refinar. Pontos em aberto: o desenho da garra, a altura da placa e se o bracket deve ficar só do lado clicado.

**Verificado em 26/12/2026.** `check_models.py` sem erro, 20 GameTests em cada loader e captura em cliente real nos três. Sem teste com shaders nem em servidor dedicado.

Os GameTests do Forge rodavam em um mundo comum, com mar, e a água arrastava os itens largados. Agora usam um mundo plano novo a cada execução, como nos outros loaders.

## 1 · Dar um material quente ao lift padrão · alta

**Evidência.** Sem casing, 0% dos texels visíveis são quentes. Moldura de andesito, trilho de ferro, painel de ferro, bandeja de aço e cortina de borracha têm quase o mesmo cinza. No jogo, ao lado de tijolos de pedra, o lift se confunde com a parede. A chapa de ferro domina a base, embora ferro industrial seja, nos guias, material de peça pesada.

- [ ] Moldura de andesito de 2 px em volta de madeira média na base e no topo. Ferro industrial só nos trilhos, onde há movimento.
- **Aceite.** Ao lado de Mechanical Press e Encased Chain Drive, os três parecem do mesmo conjunto. Texels quentes entre 35% e 55% sem casing.

## 2 · Fazer o casing aparecer no lift aberto · alta

**Evidência.** No lift aberto, o casing de andesite muda os texels quentes de 0% para 5%. A coluna não tem painel, então só a cor do trilho muda, de um cinza para outro. No fechado o mesmo casing chega a 30%. O de latão funciona nos dois (52% e 84%), mas passa da meta de 12% de tons escuros: 15% no aberto e 29% no fechado.

- [ ] Dar à face externa da pista um painel que receba o casing, com moldura e miolo de madeira.
- [ ] Usar `create:block/andesite_casing` e `create:block/brass_casing` por referência onde a peça for literalmente o casing. Hoje só o toco do eixo reaproveita textura do Create.
- [ ] Clarear um tom a madeira escura do latão fechado.
- **Aceite.** A quatro blocos, as três versões do lift aberto se distinguem sem ler o tooltip. Texels escuros até 12% em todas.

## 3 · Refazer a malha em unidades inteiras · alta

**Evidência.** De 189 cubos nas nove peças-base, 129 têm coordenada fracionária e 53 têm menos de 1 px. São chapas de 0,4, 0,5 e 0,75 px. Uma face de 1,5 px mostra um texel e meio, e a grade de pixels de peças vizinhas não alinha. Em vermelho, menos de 1 px. Em laranja, o resto das frações.

![Coordenadas fracionárias](img/conveyor_lift_geometria.png)

- [ ] Fundir as chapas em paredes de 1 px e pintar moldura, mancal e rebites. Na base, pernas, painel, chapas, aro e mancal somam 13 cubos e cabem em três paredes.
- [ ] Levar as pistas para inteiros: placa em X 0 a 1, guias em 1 a 3, pino em 2 a 3, braço em 3 a 4. A fresta de 1 px entre as guias já é inteira. É uma proposta no papel: `check_models.py` precisa confirmar as folgas.
- [ ] Remover os pares coplanares: placa com aro na base (1,5 px² de cada lado) e trilho com cinta do duto no fechado (1 px² de cada lado). No topo fechado há oito faixas de 0,05 px². É risco de cintilação deduzido da malha, não visto no jogo.
- **Aceite.** Nenhuma coordenada fracionária em peça fixa, nenhum cubo com menos de 1 px, nenhum par coplanar. Um lift de 4 blocos cai de 93 (aberto) e 118 (fechado) cubos fixos para até 52.

## 4 · Trocar o ruído por pintura · alta

**Evidência.** 27 dos 33 pintores em `lift_kit.py` sorteiam pixels com `noise()`. FBI e RC proíbem ruído, e as Horns pedem para evitá-lo. O resultado são manchas soltas na chapa, sem veio, tábua ou brilho. Como cada segmento do meio usa o mesmo desenho, a mancha se repete a cada bloco.

![Pintura do lift ao lado de FBI e RC](img/conveyor_lift_pintura.png)

- [ ] Mapas de pixel escritos à mão, como nos sensores do FBI: moldura com bisel, tábuas de 3 px, um reflexo curto por superfície.
- [ ] Remover os parafusos brancos dos trilhos, que viram uma fileira de pontos, e as manchas da chapa.
- **Aceite.** Nenhuma chamada a `noise` ou `grain`. Pelo menos 90% dos texels nas rampas.

## 5 · Redesenhar o X do topo fechado · média

**Evidência.** O X cruza uma face que não é quadrada e quebra em cinco pedaços soltos. Na prancha, parece defeito. Frente e lado têm desenhos diferentes.

![Paredes e lateral do topo](img/conveyor_lift_paredes.png)

- [ ] Trocar o X por painel de tábuas com moldura, igual ao da base, ou por uma travessa reta. Diagonal só se fechar em 45° inteiros.
- **Aceite.** Topo e base parecem a mesma máquina. Nenhum pixel solto.

## 6 · Destacar a bandeja, a peça que se move · média

**Evidência.** Roletes e guias usam a mesma rampa de aço. A bandeja é a peça mais clara do conjunto, mas se perde nos trilhos claros logo atrás. Ela não muda com o casing.

- [ ] Escurecer as guias para ferro industrial e dar à bandeja moldura própria. No estudo, comparar roletes de aço com ripas de madeira.
- [ ] Rever os 11 cubos por bandeja: há duas por bloco de altura, sempre em movimento.
- **Aceite.** Em um quadro parado, a quatro blocos, as bandejas são o primeiro contraste da coluna.

## 7 · Acalmar o vidro · média

**Evidência.** A borda azul clara do vidro é a cor mais forte do lift sem casing. Nos guias do FBI e do RC, azul fica restrito a lente e gema.

- [ ] Borda no material da moldura e um único reflexo curto no vidro.
- **Aceite.** O olho vai para a bandeja atrás do vidro, não para a borda.

## 8 · Refazer os ícones · média, depois da malha

**Evidência.** Os dois itens são miniaturas à parte, com 20 e 24 cubos e proporções próprias. No tamanho do inventário são dois blocos cinza parecidos, enquanto as referências se reconhecem pela cor.

- [ ] Derivar o ícone das peças novas: pista e bandeja no aberto, cabine com vidro no fechado.
- **Aceite.** A silhueta separa os dois a 16 px, em tons de cinza.

## 9 · Rever a seleção · baixa, com a malha estável

**Evidência.** No segmento do meio do aberto, a seleção inclui uma caixa de 10 × 16 × 7 px à frente das pistas, mesmo sem bandeja ali. O fechado usa um bloco quase cheio. As Horns e o RC seguem a malha.

- [ ] Decidir se o vão das bandejas continua selecionável. Colisão fica como está.
- **Aceite.** O contorno acompanha a peça fixa em todas as orientações, nos três loaders.

## O que não pode mudar

| Contrato | Valor |
| --- | --- |
| Bandeja | Dobradiça em (8, 8, 10,5), frente em Z 10,5, volta em Z 13,5 |
| Carga | Superfície em Y 13 nas duas bocas, igual ao belt |
| Cortina | Quatro abas a cada 3 px, pivô em (8, 23, -0,75) |
| Eixo | Centro do bloco, dos dois lados de cada porta |
| Arquivos | Nomes e propriedades de [asset-contract.md](../asset-contract.md). O fantasma do placement lê os mesmos modelos e acompanha sozinho |
| Fonte | `blockbench/tools/build_conveyor_lift.py` gera tudo. Editar JSON ou `.bbmodel` à mão se perde |

## Decisões em aberto

| # | Decisão | Recomendação | Alternativa |
| --- | --- | --- | --- |
| 1 | Profundidade | Remodelagem parcial, com malha inteira e a mesma silhueta | Só retextura: corrige os pontos 4, 5 e 7. Os pontos 1 e 2 ficam pela metade no aberto e o 3 não é tocado |
| 2 | Material sem casing | Andesito com madeira média, ferro só nos trilhos | Ferro industrial com latão, como o Avionics Computer, mais frio e mais escuro |
| 3 | Formato da prévia | Pacote de recursos local com os mesmos nomes, comparado em capturas de câmera igual | Blocos `new_*`, como nas Horns e no RC: lado a lado no mesmo mundo, mas duplica dois blocos com renderizador em três loaders |

## Próximas etapas

1. **Estudo.** Feito, com quatro opções para o aberto. Escolhida a D.
2. **Lift aberto.** Feito, com bandeja, cortina e ícone.
3. **Lift fechado.** [Feito](#lift-fechado--26122026).
4. **Checagem.** Feita nos dois lifts, com `check_models.py`, GameTests e captura nos três loaders.
5. **Promoção** somente quando o usuário pedir.
