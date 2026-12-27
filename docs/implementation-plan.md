# Plano de Implementação — Create: Conveyor Lift

## 1. Visão Geral e Identidade

O **Create: Conveyor Lift** traz o conceito do Conveyor Lift do *Satisfactory* para dentro do ecossistema do **Create**, respeitando integralmente a linguagem visual, a lógica cinética e a interoperabilidade logística nativa do Create.

- **Nome**: `Create: Conveyor Lift`
- **Mod ID**: `create_conveyor_lift`
- **Pacote base**: `com.radaeli.createconveyorlift`
- **Versão inicial**: `0.1.0`
- **Alvos multiloader**:
  - **NeoForge 1.21.1** — Create `6.0.10-280`, Ponder `1.0.82`, Flywheel `1.0.6`, Registrate `MC1.21-1.3.0+67` (Java 21)
  - **Forge 1.20.1** — Create `6.0.8-289`, Ponder `1.0.91`, Flywheel `1.0.5`, Registrate `MC1.20-1.3.3` (Java 17)
  - **Fabric 1.20.1** — Create Fabric `6.0.8.1+build.1744-mc1.20.1` via `NestedFabricMods` transform (Java 17)

> **Nota de plataforma:** o Create oficial para Minecraft 1.21.1 existe apenas no NeoForge; o Create Fabric oficial encerra na 1.20.1.

---

## 2. Decisões de Produto Fechadas

### 2.1 Colocação em 2 cliques e custo
- **Item/bloco único**: `create_conveyor_lift:conveyor_lift`.
- **Colocação em 2 cliques** (estilo *Mechanical Belt* / *Chain Conveyor*):
  - **1º clique**: ancora a ponta inicial e a direção da boca (com snap automático ao clicar encostado em Belts, Funnels, Depots, Chutes ou inventários).
  - **Preview fantasma**: ao mirar na vertical (para cima ou para baixo), renderiza as duas pontas translúcidas, com os modelos reais, e as partículas do Belt do Create entre elas (verdes se o elevador cabe, vermelhas se não).
  - **Scroll**: gira a ponta em posicionamento em 90°. Antes de mirar a segunda ponta, gira a primeira enquanto o jogador olha para ela.
  - **2º clique**: constrói o multibloco vertical completo; `Shift + clique` no ar cancela a âncora.
- **Altura**: mínima de `2` blocos e máxima padrão de `32` blocos (configurável).
- **Custo em Survival**: **idêntico ao Mechanical Belt original — 1 item de Conveyor Lift por elevador inteiro**, independentemente da altura. Quebrar ou desmontar devolve 1 item de Conveyor Lift, todos os casings aplicados e todos os itens que estavam sendo transportados.
- **Inserir e retirar à mão**: clique direito só na cortina da boca. Nas laterais, atrás e abaixo da boca, o clique coloca blocos normalmente.
- **Espaço acima**: o cabeçote ocupa também o bloco acima do topo, que precisa estar livre.
- **Funnels e Chutes**: todo bloco do lift aceita e entrega itens por qualquer lado através deles, em qualquer sentido e também parado. A entrada direta (Belt, Depot, outro lift) só acontece pela boca da porta de entrada; laterais, traseira e segmentos do meio recusam, e itens que caem no topo ficam em cima dele.

### 2.2 Rotação independente das bocas e Wrench
- As extremidades `BOTTOM` e `TOP` armazenam `FACING` horizontal de forma independente (`0°`, `90°`, `180°`, `270°`).
- **Wrench na base ou no topo**: rotaciona apenas aquela boca em `90°`, atualizando conexões logísticas e a rede cinética.
- **Wrench em qualquer segmento do meio (`MIDDLE`)**: alterna o estado visual entre **exposto (janela de vidro)** e **fechado (carcaça sólida)**, seguindo exatamente a experiência do `ChuteBlock` do Create.
- **Estado inicial padrão ao colocar**: **exposto (`WINDOW = true`)**, destacando as prateleiras articuladas em movimento desde o primeiro instante.
- **Shift + Wrench**: desmonta o elevador inteiro seguindo o padrão `IWrenchable`.

### 2.3 Tier único e Casings
- **Tier único**: exatamente como o *Mechanical Belt*, não há múltiplos tiers de velocidade — a vazão escala unicamente com RPM.
- **Casings cosméticos**: clique direito com **Andesite Casing**, **Brass Casing**, **Copper Casing**, **Train Casing**, **Industrial Iron Block** ou **Weathered Iron Block** reveste o segmento/coluna mantendo tanto o modo exposto quanto o fechado; clicar novamente com o mesmo casing retorna ao visual padrão. A **Wrench** também remove: em um segmento com casing, o primeiro clique tira e devolve o casing; só o seguinte gira a boca ou alterna a janela.
- **Brackets**: clique direito com **Wooden Bracket** ou **Metal Bracket** prende uma garra em cada lado de um segmento do meio. As portas não aceitam. A Wrench tira o bracket antes do casing.

### 2.4 Cinética (RPM / SU) e sentido
- **Eixos (Shafts)**: disponíveis nas duas laterais horizontais perpendiculares à boca tanto na base (`BOTTOM`) quanto no topo (`TOP`), idêntico às polias do Mechanical Belt.
- **Propagação interna**: os segmentos `BOTTOM ↔ MIDDLE ↔ TOP` propagam rotação por conexão cinética customizada (`addPropagationLocations`, `isCustomConnection`, `propagateRotationTo`). Alimentar qualquer ponta gira a coluna inteira na mesma RPM. Bocas em lados opostos giram no mesmo sentido, como as duas polias de um Belt, e bocas do mesmo lado giram em sentidos contrários. Assim, com o topo em qualquer rotação, o Belt movido pelo eixo da saída leva a carga para longe do lift.
- **Velocidade e direção**: mesma fórmula linear do `BeltInventory` (`|RPM| / 480` blocos por tick). Inverter a rotação inverte automaticamente **subir ↔ descer**. Em `0 RPM`, as prateleiras param no lugar e preservam os itens.
- **Stress Impact**: `0 SU` (idêntico ao Mechanical Belt; configurável).

### 2.5 Logística 100% compatível com Belt (incluindo Packages)
- Inventário centralizado no controlador (`BOTTOM`) armazenando `TransportedItemStack` do próprio Create.
- **Bocas dinâmicas**: entrada e saída se invertem automaticamente conforme o sentido da rotação.
- **Compatibilidade completa em ambas as bocas**:
  - `DirectBeltInputBehaviour` — conexão direta com **Mechanical Belts**, **Funnels**, **Chutes**, **Depots**, **Weighted Ejectors** e outros **Conveyor Lifts**, com backpressure real (sem dropar ou duplicar quando a saída está cheia/bloqueada).
  - `TransportedItemStackHandlerBehaviour` — suporte a **Chutes**, **Funnels** e **Mechanical Arms**.
  - `IItemHandler` (NeoForge/Forge) e `ItemStorage.SIDED` (Fabric) — suporte a Hoppers, Packagers e mods de tubos/logística.
  - **Packages (Create 6.0)**: transporte em pé apoiado sobre as prateleiras, preservando endereço, metadados de pedido e conteúdo; ao sair para o ar livre, spawna `PackageEntity` exatamente como no Mechanical Belt.
  - Interação manual com clique direito para inserir/retirar item na boca.

### 2.6 Direção visual e animação das prateleiras
- **Lift aberto**: coluna com painel de madeira entre dois gabinetes fechados de andesito e madeira, que escondem a virada das bandejas. As bandejas, comuns aos dois lifts, são de Industrial Iron com uma manta de borracha nos tons do Belt. Medidas em [visual-spec.md](visual-spec.md).
- **Lift fechado**: o lift aberto com uma cabine em volta da coluna. O topo é um gabinete de bloco inteiro, e cada segmento do meio alterna entre vidro e parede.
- **Identidade Create**: estrutura em **Industrial Iron + Andesite** com bordas chanfradas, bocais no estilo Tunnel/Funnel (borda escura emborrachada onde o Belt encaixa visualmente), molduras de madeira/Brass nos casings e vidro no estilo do Chute na janela exposta.
- **Prateleiras articuladas (paternoster)**:
  - Partial model `shelf`: chapa de Industrial Iron com manta de borracha e um pino correndo no trilho interno.
  - Animação contínua sincronizada 1:1 com cada item/package: abre (`-90° → 0°`) na boca de entrada, desloca-se na horizontal pelo poço e recolhe (`0° → +90°`) na boca de saída.
- **Renderização**: instanciada via **Flywheel 1.0** com fallback completo em `BlockEntityRenderer`.

---

## 3. Arquitetura Multiloader

```text
create-conveyor-lift/
├── common/
│   ├── src/main/java/com/radaeli/createconveyorlift/
│   │   ├── CreateConveyorLiftCommon.java
│   │   └── ... (LiftPart, LiftCasing, ConveyorLiftMath, curvas de animação, constantes)
│   └── src/main/resources/
│       └── assets/create_conveyor_lift/ (models, textures, blockstates, lang en_us/pt_br)
├── neoforge/       # Implementação principal 1.21.1 (Capabilities, DataComponents, Flywheel 1.0, BER, Outliner, config)
├── shared1201/     # Lógica compartilhada Forge/Fabric 1.20.1 (src/main e src/client)
├── forge1201/      # Adaptadores finos Forge 1.20.1 (registro, Forge Capabilities, cliente)
└── fabric1201/     # Adaptadores finos Fabric 1.20.1 (registro, ItemStorage.SIDED, cliente split source sets)
```

> Diferenças de estrutura de data packs entre 1.20.1 (`recipes/`, `loot_tables/`) e 1.21.1 (`recipe/`, `loot_table/`) ficam isoladas nos respectivos módulos.

---

## 4. Fases de Execução e Critérios de Aceite

### Fase 0 — Scaffolding Multiloader *(Concluída)*
- [x] Estrutura Gradle `8.11.1` com `forge1201`, `fabric1201` e `neoforge`.
- [x] Dependências Create/Ponder/Flywheel/Registrate resolvidas e `buildAll` validado nos 3 alvos.
- [x] Tarefas padrão do VS Code em `.vscode/tasks.json` e tasks `verify*` / `run*Server` no `build.gradle` raiz.
- [x] Plano salvo em `docs/implementation-plan.md` e commit inicial no Git.

### Fase 1 — Direção de Arte, Modelos 3D, Texturas e Model Preview Studio
- Extrair referências de proporção e paleta do Create `6.0.10` (`Chute`, `Tunnel`, `Funnel`, `Belt`, `Andesite/Brass Casing`, `Industrial Iron`).
- Modelar `bottom`, `middle_window`, `middle_closed`, `top`, `conveyor_lift_shelf` e modelo de item (+ variantes Andesite/Brass).
- Criar texturas originais seguindo a escala de 1 texel por unidade de bloco e rampas de materiais do Create.
- Gerar studio HTML interativo standalone via `mc-model-preview` para revisão visual antes da implementação pesada.
- **Critério de aceite**: todos os ângulos, encaixes, folgas de eixo e estados (exposto/fechado/casings) aprovados no preview studio.

### Fase 2 — Implementação Core no NeoForge 1.21.1
- Registro do bloco, block entity, item de colocação em 2 cliques (com `DataComponents` e ghost preview via `GhostBlocks`), creative tab, receita, loot table, tags e traduções (`en_us` / `pt_br`).
- Propagação cinética interna com inversão subir/descer, rotação independente das bocas, toggle de janela via Wrench e aplicação/remoção de Casings.
- Inventário com `TransportedItemStack`, backpressure, `DirectBeltInputBehaviour`, `TransportedItemStackHandlerBehaviour`, `IItemHandler` e suporte completo a `PackageItem` / `PackageEntity`.
- Renderização das prateleiras articuladas, itens e packages via Flywheel 1.0 + fallback `BlockEntityRenderer`.
- **Critério de aceite**: build limpo, verificação in-game (ou GameTests) cobrindo Belts, Funnels, Chutes, Depots, Packages, rotação das bocas, inversão de sentido, Wrench (janela/desmontar) e Casings.

### Fase 3 — Paridade Multiloader (Forge 1.20.1 & Fabric 1.20.1)
- Extrair e portar a implementação de gameplay para `shared1201/` com adaptadores específicos em `forge1201/` e `fabric1201/` (`IItemHandler` vs `ItemStorage.SIDED`, NBT de item vs `DataComponents`, data packs 1.20.1).
- Validar `buildAll`, `verifyAll` e checar os 3 JARs de produção.
- **Critério de aceite**: paridade funcional e visual comprovada nos três loaders.

### Fase 4 — Polimento, Ponder e Documentação
- Capturas e polimento visual in-game comparando com blocos nativos do Create.
- Cena Ponder demonstrando colocação, rotação independente, janela com Wrench e transporte de itens/packages (opcional).
- README, documentação sincronizada com `mod-docs` e preparação de release.
