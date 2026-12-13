# Origens Rúnicas

Mod independente no estilo Origins para **Minecraft Java Edition 1.21.1**, com doze origens, habilidades, equipamento, mobs e estruturas. O mesmo JAR funciona no cliente e no servidor Fabric.

## Instalação

1. Instale o perfil **Fabric Loader 0.16.14** para Minecraft **1.21.1** com **Java 21**.
2. Copie `rune-origins-1.0.0-visual-overhaul.jar`, **Fabric API 0.116.6+1.21.1** e **Pehkui 3.8.3** para `mods`. O Pehkui oficial já inclui Kanos Config. O ZIP de instalação reúne os três arquivos.
3. Em servidor dedicado, instale os três JARs no servidor e no cliente de cada jogador. Em singleplayer, o perfil do cliente é suficiente.

Use um mundo novo com a geração de estruturas habilitada para encontrá-las desde o início. Em um mundo existente, as estruturas do mod aparecem em terreno gerado depois da instalação.

## Prévia visual

Esta edição tem um novo catálogo de origens com ilustrações, símbolos e uma área rolável para as habilidades. As criaturas receberam silhuetas e movimentos próprios, e as habilidades agora mostram efeitos identificados pelas cores de cada origem.

O porto com velas turquesa e o iglu aurora podem aparecer durante a exploração. Em um mundo de teste com comandos habilitados, compare diretamente as versões usando `/place template runeorigins:pirate_port`, `/place template runeorigins:pirate_port_lateen`, `/place template runeorigins:glacial_igloo` ou `/place template runeorigins:glacial_igloo_aurora`.

## Controles

- **O** ou `/origem` abre a seleção e mostra as habilidades de cada origem. A escolha persiste entre sessões e mortes.
- `/runa` abre a seleção de Runas ou mostra a runa equipada. A tela abre automaticamente após escolher uma origem, inclusive ao entrar com uma origem antiga que ainda não tem runa.
- **G**, **H**, **J** e **K** ativam as habilidades 1 a 4. Altere as teclas em **Opções → Controles → Origens Rúnicas**.
- `/origem info` mostra o estado e os tempos de recarga. Operadores podem usar `/origem definir <id>` para reinicializar a origem de um jogador. Para aplicar a um jogador a partir do console, use `execute as <nome> run origem definir <id>`.

## Runas

Qualquer origem pode equipar uma runa. A escolha é feita uma vez por jogador e persiste após morrer, reconectar ou trocar de origem. As recargas também persistem. O HUD mostra a runa equipada e `/runa` permite consultar todas as opções.

| Runa | Funcionamento |
| --- | --- |
| Eletrocutar | Três projéteis distintos contra o mesmo inimigo em até 10 s causam 5 corações de dano adicional. Recarga de 40 s. |
| Ritmo Fatal | O primeiro acerto corpo a corpo inicia a sequência. Cada acerto subsequente concede 10% de velocidade de ataque, até 50%, e renova a janela de 5 s. |
| Aperto dos Mortos-Vivos | Acerte o mesmo inimigo entre 4 e 8 s após o primeiro acerto para causar 1 coração adicional e ganhar meio coração de vida máxima. Cada bônus dura 20 s. |
| Guardião | Após sofrer dois danos em menos de 3 s, recebe 5 corações de absorção. Recarga de 40 s. |
| Agilidade nos Pés | Um acerto corpo a corpo cura 2 corações e concede Velocidade I por 3 s. Recarga de 60 s. |
| Aery | Um ataque causa meio coração adicional. Uma poção arremessável positiva protege os aliados atingidos com 1 coração de absorção. Ataque e suporte têm recargas independentes de 20 s. |

Guardião e Aery concedem absorção por até 2 minutos. Para Aery, contam como aliados os colegas de equipe, os jogadores da mesma origem e as criaturas aliadas que o mod reconhece. Os ícones das runas usam itens do jogo até que exista uma textura de 16 × 16 pixels em `assets/runeorigins/textures/gui/runes/<id>.png`.

O servidor ou anfitrião pode ajustar o bônus por nível de Ritmo Fatal em `config/runeorigins-runes.properties`, na propriedade `lethalTempo.attackSpeedPerStackPercent`. O valor padrão é `10.0`. Reinicie o jogo ou servidor após editar. A tela mostra o valor do servidor.

## Caminhos de progressão

| Origem | Como começar |
| --- | --- |
| Darkin (`darkin`) | Interaja com o altar do santuário. A forma desperta causa dano em área e atravessa blocos por três segundos. Abates recuperam seis pontos de vida. A travessia tem proteção contra recargas consecutivas em combate. |
| Pirata (`pirate`) | Procure o porto ou um naufrágio. O mercante vende o saco de cinco espaços e o certificado. Leve o saco no inventário para recuperá-lo após morrer. O certificado vale dez minutos. |
| Morto-vivo (`undead`) | Acumule almas em combate. Os benefícios se acumulam aos 1, 11, 21, 31 e 41 pontos. O renascimento consome o saldo e bloqueia a coleta por dois minutos. Relíquias podem aparecer em dungeons e são mais comuns no mausoléu. |
| Vazio (`void`) | Use um Cristal do Vazio após cinco abates. A segunda evolução exige 15 abates e duas pérolas, com o cristal usado no End. A terceira exige 30 abates e vencer Jax. Cada evolução consome um cristal. |
| Ninja (`ninja`) | Use o salto junto de paredes e recarregue shurikens segurando o botão de uso. Procure uma árvore espiritual para encontrar pétalas e o guardião. Depois de vencê-lo, ofereça um frasco de mel ou dê o golpe final para recolher o loot. |
| Hexcientista (`hex`) | Carregue redstone e procure o manual nas oficinas. Energize dois portais diferentes, A e B, e interaja com um deles. Para montar uma torreta, deixe dois blocos livres atrás do lado escolhido. Agache e use uma carga de fogo em um ejetor energizado para criar o robô de escavação. |
| Zaunita (`zaun`) | Use a bancada química da fábrica e mantenha a barra com poções que tenham efeito. Com uma poção estranha, Cristal do Vazio dá levitação, gema hextec dá pressa e pétala espiritual dá absorção. O Transportador vende o passe de dez minutos para negociar em Piltover. |
| Robô (`robot`) | Use minérios ou lingotes com o botão direito para comer. Acerte membros caídos para recolhê-los e use-os para se reparar. Use redstone para domesticar um drone e gema hextec para aprimorá-lo. No drone aprimorado, agache com um item para excluí-lo e agache com a gema em um baú para vincular uma entrega. |
| Noxiano (`noxus`) | Comece em uma vila, lute com machados e use a bandeira para receber força e resistência. Sua terceira habilidade concede Mau Presságio. Derrote o Sentinela Demaciano na arena para obter equipamento. |
| Glacinata (`ice`) | Comece perto de um iglu. Segure a esfera glacial em uma das mãos. Use-a com gelo no inventário para carregar 60 segundos. Alimente dois poros com biscoitos ou bagas doces para eles se fundirem. |
| Yordle (`yordle`) | Use K para acessar a mochila. Interaja com um jogador Robô para montar. Use sementes ou bagas doces no esquilo. Para reparar equipamento, coloque o kit em uma mão e o item danificado na outra. |
| Vastaya (`vastaya`) | Procure selvas, cace bruxas e use a invisibilidade antes de um ataque. Vilas concedem benefícios de Herói da Vila. Comida animal crua tem o valor da forma cozida. |

Para montar o golem hextec, coloque um bloco de ferro sob um bloco de diamante, com ouro e redstone nos lados. De frente para o diamante, deixe o ouro à sua direita e a redstone à esquerda. Agache e interaja com o diamante usando uma abóbora esculpida ou um bloco de ferro na mão.

Para lançar os mísseis, equipe o peitoral lançador, agache e use uma carga de fogo.

## Estruturas

Os IDs abaixo funcionam com `/locate structure runeorigins:<id>`.

| Estrutura | ID |
| --- | --- |
| Santuário Darkin | `darkin_altar` |
| Porto pirata | `pirate_port` |
| Mausoléu das almas | `soul_mausoleum` |
| Fenda do Vazio | `void_rift` |
| Árvore espiritual | `spirit_tree` |
| Fábrica química | `chemical_plant` |
| Oficina | `robot_workshop` |
| Arena noxiana | `noxian_arena` |
| Vila de cogumelos | `mushroom_village` |
| Iglu glacial | `glacial_igloo` |

## Compilação

Com o JDK 21, execute `gradlew.bat build installationZip` no Windows ou `./gradlew build installationZip` no Linux. O JAR fica em `build/libs/`. O ZIP com as dependências fica em `build/distributions/`.

Os geradores em `tools/` usam a biblioteca padrão do Python. As texturas e estruturas geradas já estão nos recursos do projeto, portanto o Gradle pode compilar sem Python.
