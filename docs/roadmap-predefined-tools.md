# Funções predefinidas dos controles Forja

Requisito da v0.5.1: mostrar somente funções realmente implementadas pelo adaptador. O PNG é aparência, não a implementação do comando. A arte pode ser trocada sem mudar a ação; atalhos novos são desativados por padrão. Forja é o único botão obrigatório. A escolha de um comando conhecido já vincula a ação, e o mapeamento físico é opcional.

## Catálogo e condições

| Função | Arte original | Comportamento |
|---|---|---|
| Salvar rápido | 03_comandos/salvar.png ou salvamento_rapido.png | Slot rápido independente; sem confirmação de sobrescrita |
| Carregar rápido | 03_comandos/carregar.png ou carregamento_rapido.png | Confirmar antes de perder progresso |
| Configurações | 14_forja/configuracoes.png | Abrir a seção de configurações |
| Mostrar controles | 14_forja/ativar_controle.png | Exibir controles virtuais, sem alterar diálogo |
| Ocultar controles | 14_forja/desativar_controle.png | Ocultar controles virtuais, mantendo uma forma de reexibir |
| Slots | 13_vn_rpgm/salvar_slot.png | Abrir painel de slots |
| Teclado | 13_vn_rpgm/teclado.png | Abrir teclado interno onde suportado |
| Sair | 14_forja/sair.png | Confirmação de saída |
| Menu | 03_comandos/menu.png | Menu nativo do jogo, não painel Forja |
| Opções | 14_forja/opcoes.png | Painel Forja; arte alternativa ao botão Forja, sem criar obrigação adicional |
| Captura | 14_forja/captura_de_tela.png | Capturar cena |
| Ocultar diálogo | 13_vn_rpgm/ocultar_dialogo.png | Somente quando o motor consegue ocultar e restaurar a interface |
| Abrir/criar configuração | 14_forja/abrir_configuracao_jogo.png / criar_configuracao_jogo.png | Somente quando há configuração específica suportada |
| Turbo, câmera lenta, rebobinar, pausa, reiniciar, troca de disco, telas, microfone, vibração, mouse virtual, áudio | Artes existentes em 03_comandos | Planejados por capacidade real do motor; não cadastrar ações fictícias |

Implementação inicial: registro de funções opcionais no mapeamento físico comum e atalhos Ren'Py (configurações, mostrar/ocultar controles, slots, teclado, saída). RPG Maker deve registrar apenas as ações reais equivalentes. Não alterar as funções dos botões já existentes em perfis antigos. RGSS rápido continua cópia de saves convencionais, não estado instantâneo. Testar visibilidade independente, confirmação, restauração, perfis e conflitos de entrada. Os demais itens da tabela são requisitos de integração, não declaração de implementação.

## Integração RGSS
Os atalhos comuns usam o painel e o teclado existentes. Copiar saves para slot rápido executa a cópia verificada dos arquivos já gravados, sem confirmação de sobrescrita; recuperar cópia rápida exige confirmação e cria recuperação separada. Não altera saves ativos nem afirma carregar o estado da VM em execução. O usuário deverá continuar a recuperação pela biblioteca. Artes ausentes não são registradas. Validação automatizada e teste real ainda necessários.

## Compatibilidade entre motores
Combinações de jogo são aplicadas integralmente ou ficam temporariamente desativadas. Não executar apenas a parte reconhecida de uma combinação. Funções internas mapeadas fisicamente devem existir no motor atual e ser acionadas isoladamente. O perfil salvo não é regravado ao alternar o motor; a ausência de mapeamento usa o padrão, enquanto um mapeamento incompatível explícito não aciona nenhum comando. Ren'Py e RGSS ainda não executam combos de toque arbitrários importados do MV/MZ; esses botões ficam desativados até existir implementação compatível ou o usuário redefinir a função.

## Combinações virtuais RGSS
O editor passa a oferecer mapeamento dos botões virtuais existentes para uma ou mais teclas reais simultaneamente, com liberação por fonte, preservando comandos de ferramentas separadamente. Ren'Py ainda usa eventos discretos e não deve anunciar combinações simultâneas até que a ponte suporte essa semântica. Botões extras personalizados importados ainda exigem integração específica. Validar em jogo real antes do lançamento.

### Botões extras RGSS
IDs extra_ compatíveis com o MV/MZ, até 12 ativos, com combinações reais, aparência própria, posição, escala, opacidade e persistência por perfil. Definições incompatíveis ou removidas permanecem armazenadas, não são executadas. Limite aplicado de forma determinística. Teste real pendente.

### Prévia visual de combinações
Exibir todos os comandos com seus ícones e sinais + e =, seguidos pela aparência do botão virtual escolhido ou pelo nome do botão físico capturado. Atualizar a prévia ao selecionar/desmarcar comandos, mostrar os combos nas listas de mapeamentos salvos e preservar a escolha de aparência separada da função. Rolagem horizontal para combos longos. Não anunciar botões PlayStation antes de integrar o motor correspondente.

## Combos simultâneos, sequenciais e mistos (requisito v0.5.1 / base dos consoles)
- Simultâneo: dois ou mais comandos mantidos juntos; pelo menos seis comandos distintos quando o catálogo do motor permitir. O formato legado permanece intacto.
- Sequencial: passos em ordem explícita, inclusive repetição de uma mesma tecla em passos diferentes.
- Misto: cada passo pode conter um grupo de comandos simultâneos; os passos são executados na ordem escolhida. Prévia visual usa + dentro de um grupo e seta entre passos, seguidos por = e ícone do botão de disparo.
- Modelo inicial: até 16 passos e 32 ocorrências de comandos; duração pressionada de 16 a 2000 ms e intervalo de 0 a 2000 ms por passo. Valores iniciais sugeridos 80 ms pressionado e 40 ms de intervalo, ajustáveis no futuro editor; para consoles sincronizar com frames de emulação quando disponível, sem garantir reconhecimento pelo jogo. Direções de joystick analógico exigem suporte real a eixos no motor; direções digitais não são equivalentes a todos os movimentos analógicos.
- Ativação única por pressão, sem repetição automática por padrão. Cancelar e liberar somente as entradas pertencentes ao combo ao pausar/sair/trocar perfil/desconectar dispositivo ou abrir configurações; não liberar teclas mantidas por outras fontes. Preservar o perfil original e rejeitar integralmente combos incompatíveis. Não misturar ferramentas Forja, saves ou saída em macros de jogo.
- Implementado neste commit: formato seq.v1 validado, preservação da ordem, repetição, limites, duração e grupos, com testes puros. PENDENTE: executor temporizado, cancelamento, editor visual, persistência e integração de disparo físico/virtual por motor, sincronização e testes reais. Não oferecer seq.v1 como opção funcional enquanto não integrado. Ren'Py ainda usa eventos discretos. Combos de luta exemplificados com teclas PlayStation serão disponíveis somente após integração do console correspondente.

### Executor temporizado compartilhado
Implementado em ForjaInputState.TimedCombos com scheduler injetável, grupos de teclas, retenção e intervalo por etapa, até 16 etapas/32 ocorrências, uma execução ativa por disparador e até oito execuções simultâneas. Cancelamento por origem e geral, cópia defensiva dos passos, preservação de teclas mantidas por outras fontes. Testes com relógio simulado cobrem seis etapas, repetição, simultaneidade, cancelamento e sobreposição. Ainda não conectado aos adaptadores ou ao editor; cada motor deve fornecer scheduler e cancelar no ciclo de vida. Não confundir temporização de milissegundos com sincronização por frame.

### Integração inicial do executor com controles físicos
O adaptador de gamepad agora reconhece definições seq.v1, valida todos os comandos e resolve os códigos do motor antes de disparar. RGSS e MV/MZ usam o scheduler da thread principal Android, uma execução por pressão; Ren'Py não executa combos temporizados. Cancelamento no clear/stop e na desconexão/mudança do controle, com identidade independente para cada executor. O formato original é preservado no snapshot, inclusive quando incompatível. Editor para criar esses mapeamentos, apresentação das sequências, disparo virtual e testes reais ainda pendentes. Sem garantia de precisão por quadro.

### Disparo virtual inicial RGSS
O overlay RGSS agora aceita definições temporizadas válidas nos botões de jogo, inclusive extras, inicia a execução uma vez por toque e cancela em perda de foco, pausa, edição, troca de perfil, ocultação ou remoção. A prévia compartilhada diferencia grupos simultâneos e passos com setas e tempos. Definições existentes não são convertidas pelo editor de comandos simultâneos. Editor de sequências e disparo virtual MV/MZ permanecem pendentes; sem afirmação de teste em dispositivo.

### Disparo virtual MV/MZ
O adaptador WebView aceita seq.v1 nos botões de jogo existentes e extras, usando o mesmo executor temporizado e validação integral. O toque inicia uma sequência única por botão; ocultação, cancelamento de toque, remoção, perda de foco, pausa, perfil, editor e operações de slots cancelam a execução. A seleção de comandos simultâneos não substitui silenciosamente sequências salvas. A temporização Android/JavaScript não garante precisão por frame. Editor visual de sequências e testes de jogo real pendentes.

### Editor visual de sequências
Editor compartilhado para RGSS/MV/MZ, botões virtuais e mapeamento físico. Escolha simultâneo ou sequência/mista; adicionar, editar, repetir, remover e reordenar grupos; retenção e intervalo em ms; prévia visual e contagem; validação integral antes de salvar. Cancelar não grava o rascunho. Ren'Py não oferece sequências temporizadas. A edição direta de uma sequência física já salva ainda deve ser acrescentada, bem como nomes personalizados, revisão visual e testes em dispositivo.

### Edição e identificação de combos salvos
Mapeamentos físicos existentes podem ser alterados sem capturar novamente o botão, inclusive sequências, desativação e restauração da herança. Nomes opcionais (até 64 caracteres) separados da função e guardados no perfil; opções de nome e aparência acessíveis no menu dos botões virtuais RGSS/MV/MZ. Combinações numéricas antigas inválidas são preservadas como incompatíveis, sem exportar uma parte como se fosse funcional. Teste de desenvolvimento e verificação visual em dispositivo necessários.

### Visual Novel: mapeamento discreto real
Ren'Py 7/8 processa o arquivo .cmd mais antigo a cada timer de 0,20 s, com QueueEvent/Skip; não oferece garantia de teclas mantidas simultâneas. A configuração passa a permitir um comando real por botão virtual (inclusive extras) ou físico, com nomes, aparência e perfis. Combos de outros motores ficam incompatíveis e não são executados parcialmente nem convertidos em ações padrão. Preservar a semântica de clique original e o botão independente de ocultar interface. Não disponibilizar sequências temporizadas Ren'Py sem um protocolo próprio e teste real. A estrutura dos slots foi conferida: state.json mantém IDs 1..7 em ordem; o rápido é id 7, índice 6. Teste de compilação e em aparelho necessários.

### Revisão de perfis e mapeamentos
Capturar/atualizar perfis MV/MZ preserva comandos solicitados, mesmo quando o motor os desativa na projeção, e nomes de extras ocultos. RGSS/Ren'Py preservam também nomes dos extras inativos. A biblioteca compara a versão lida das configurações com o conteúdo atual dentro do bloqueio de escrita antes de atualizar padrões ou perfis; alterações concorrentes são rejeitadas sem sobrescrita, e campos não representados pelo motor permanecem. A troca de perfil no overlay libera entradas anteriores antes da aplicação. A interface identifica o perfil selecionado ou universal ativo. Teste de compilação e dispositivo pendentes.
