# v0.5.1 — consolidação após testes reais da v0.5.0
Requisitos do titular (10/12/2026). Não considerar a lista abaixo integralmente implementada.

## Biblioteca
- Eliminar varredura automática de .Forja ao abrir/reabrir o aplicativo ou voltar de permissões/instalação de arte. Preservar biblioteca persistida. Busca manual por pasta/sistema/todos, inclusive na primeira instalação.
- Medir custo residual da renderização e capas; não excluir jogos ou saves.

## Editor e controles (todos os motores)
- Barra de edição arrastável pelo título, com posição limitada à tela. Sliders e ações continuam independentes.
- Forja: único botão obrigatório. Função invariável de abrir/fechar menu, mas posição, tamanho, opacidade e aparência editáveis. Mapeamento físico para a função Forja, sem enviar comando de jogo simultaneamente; garantir recuperação do menu.
- Captura e demais controles opcionais: editar, remover/restaurar e mapear onde suportado, preservando funções e perfis existentes. Não esconder Forja por perfil; ocultar interface temporariamente é uma operação distinta.
- Revisar controles duplicados, sobreposições, combinações e estados presos; testes reais em Ren'Py 7/8 e RPG Maker XP/VX/Ace/MV/MZ.

## Catálogo de comandos por sistema — requisito obrigatório
- Separar identidade funcional (comando real do motor/console), mapeamento físico, botão virtual e imagem. O catálogo vem pronto no aplicativo; jamais exigir que o usuário descubra códigos ou invente comandos para jogar. Adicionar, duplicar, remapear e combinar somente comandos suportados pelo sistema, além das funções próprias da Forja. Alterar aparência não altera comando; alterar comando não altera imagem automaticamente sem escolha explícita.
- Entregar perfil de fábrica, atribuições físicas iniciais, controles virtuais disponíveis e layout de fábrica por sistema. Preservar a regra dos controles opcionais inicialmente ocultos, o acesso obrigatório ao menu Forja e as escolhas anteriores. Restaurar padrão por jogo/sistema sem apagar outros perfis. Importações entre sistemas devem validar comandos e avisar incompatibilidades, nunca reinterpretar um identificador arbitrariamente.
- VN/Ren'Py 7/8: respeitar escolha anterior do titular (direcional/joystick e OK à esquerda; Avançar, Voltar, Menu e Ocultar à direita; Captura e Forja no topo por padrão, editáveis). OK = confirmar escolha/continuar diálogo; Avançar = avanço rápido/skip; Voltar = rollback quando permitido; Menu = menu do jogo; direcionais = navegação; Ocultar = ocultação temporária da interface; Captura = cena sem overlay; Forja = menu lateral. O bridge existente usa eventos discretos, não simular suporte analógico ou combinações contínuas inexistentes. Verificar as limitações dos scripts do jogo.
- RPG Maker XP/VX/VX Ace e MV/MZ: manter artes e disposição já escolhidas, mas revisar os comandos independentemente da VN. Direcionais = movimento/navegação, OK = confirmação/interação, Voltar = cancelar/retornar, Menu = chamada de menu conforme motor/jogo; Avançar não deve ser apresentado como skip universal. O código atual envia Enter/Z e Esc/X (ou seus equivalentes SDL/JS); em engines padrão esses pares podem ser aliases de confirmação/cancelamento. Verificar tabela real de Input e distinguir aliases, corrida/Shift, PageUp/PageDown e demais entradas suportadas por geração. Incluir comandos adicionais somente com roteamento real e testes; não assumir que menu e cancelamento podem ser separados em todo jogo.
- Funções Forja (menu obrigatório, captura, ocultação temporária, teclado, slots/atalhos quando implementados) não são entradas do jogo. Mapear via caminho próprio, impedir vazamento simultâneo de eventos e manter acesso seguro ao menu.
- Primeiros consoles, catálogo preliminar a confirmar contra o motor antes da entrega: NES = direcional, A/B, Start/Select; SNES = direcional, A/B/X/Y, L/R, Start/Select; N64 = direcional, analógico, A/B, C-cima/baixo/esquerda/direita, L/R/Z, Start; PS1 = direcional, quadrado/triângulo/círculo/X, L1/L2/R1/R2, Start/Select, e L3/R3/dois analógicos quando o modelo DualShock for suportado; PSP = direcional, analógico, quadrado/triângulo/círculo/X, L/R, Start/Select. Para demais consoles, definir o catálogo real e variantes antes da integração. Não misturar botões de plataformas nem declarar compatibilidade antes da validação.
- Testes obrigatórios de cada motor: toque e controle físico (pressionar/soltar, diagonais, combinações quando suportadas, foco/perda de foco, restaurar padrão); verificar equivalência de cada ação, perfis antigos, dispositivos distintos, e preview com a arte correta. Catálogo acima é especificação, não comprovação de implementação.

## Identificação visual dos controles
- Exibir miniatura real do botão ou joystick ao lado do nome nas listas de modelos, aparência, visibilidade, adicionar/remover/duplicar, seleção do editor, mapeamento físico e virtual e combinações.
- Mostrar a aparência efetiva (modelo e cor branca/dourada escolhidos); usar as mesmas imagens do pacote atual, sem duplicar PNGs. Para combinações, mostrar os ícones dos comandos envolvidos e seus nomes; para controle físico, identificar também a tecla/eixo associado, sem inventar símbolos específicos de hardware desconhecido.
- Listas compactas, miniaturas proporcionais sem deformação, decodificação limitada e cache para evitar consumo excessivo de RAM. Texto acessível e fallback quando a imagem não estiver disponível; não substituir rótulos por ícones isolados.
- Aplicar a todos os motores integrados e aos futuros consoles, mantendo os controles funcionais e as preferências existentes.

## Cor dos controles — escolha do titular
- Somente Branco (padrão, preserva a aparência atual) e Dourado (opcional).
- Reutilizar todos os modelos e desenhos do pacote atual. Aplicar recoloração por código preservando máscara alfa, transparência, proporções e detalhes; sem fundo preto e sem duplicação de PNGs. Não criar modelos geométricos novos em substituição aos originais.
- Cor em Configurações > Controles > Aparência dos botões, persistida por perfil/jogo conforme regras existentes. Preservar tamanho, opacidade, posição, mapeamento e escolha de modelo.
- Sem outras cores, seletor personalizado ou alterações obrigatórias na aparência atual nesta etapa. Validar todos os tipos de controles nos motores integrados.

## Teclado integrado aos controles
- Localização: Configurações > Controles > Teclado, também na configuração individual e nos perfis de controle.
- Modos persistentes: Android (comportamento anterior, padrão para migração), Forja manual e Forja automático. Precedência geral/sistema/perfil/jogo conforme as regras dos controles, sem perder a escolha anterior ao desativar o perfil universal.
- Automático: abrir o teclado Forja ao detectar uma solicitação real de entrada de texto, impedir a abertura do IME Android nos campos interceptados, enviar caracteres (incluindo acentos), apagar, confirmar e cancelar ao campo correto. Não interferir em teclado físico, menus de seleção ou gestos comuns.
- Preservar tamanhos pequeno/médio, opção de memorizar posição e fechar ao confirmar. Não criar serviço IME global nem coletar conteúdo digitado.
- Implementar adaptadores distintos para Ren'Py 7/8, RPG Maker MV/MZ (WebView) e RGSS (XP/VX/VX Ace). Investigar sinais de foco/input de cada motor; jogos com entrada personalizada podem exigir fallback manual ou Android. Nunca bloquear a única forma funcional de digitação.
- Testar foco, troca de jogo, suspensão/retorno, campos de nome e texto, acentos PT-BR, confirmação, cancelamento, troca de modo e restauração de preferências. Não considerar o modo automático implementado antes dos testes de integração e em aparelho real.

## Pacote
- Inventariar ZIP antigo e imagens individuais, referências de paths e aliases em cada motor. Remover apenas duplicatas comprovadamente dispensáveis após migração e validação do novo pacote; conservar logos e recursos de fallback necessários. Não apagar dados importados pelo usuário, nem bibliotecas nativas necessárias.
- Comparar tamanho APK anterior (180751181 bytes) e novo, por categoria; não atribuir todo tamanho do APK a imagens.

## Menus
- Componente visual consistente, compacto, fundo escuro e dourado discreto; ícones equivalentes por ação; categorias, navegação clara, confirmação somente quando necessária. Sem inflar menus com funções de diagnóstico de desenvolvimento.
- Tradução > Exportar (tradução; correção do traduzido; copiar comando), Importar. Preservar tradução offline e fluxo de revisão. Mapear cada ação à implementação existente; nenhuma função fictícia.
- Configurações gerais e Criar/Abrir configuração do jogo: Controles (escolher na lista/perfis, editar layout, mapear controles, aparência e visibilidade), Vídeo, Desempenho (pré-definições Lite, Baixo, Médio, Padrão, Avançado; ajustes personalizados).
- Presets dependentes do motor; não prometer configurações inexistentes. Confirmar os valores de memória, FPS, resolução, efeitos por motor antes de aplicar.
- Agrupar saves, teclado, captura, saída, capas/propriedades, busca e importação de jogos sem perder ações existentes.
- Slots: manter requisito anterior de seis normais e rápido, atalhos opcionais e compatibilidade com saves.
- Implementação interna em etapas; uma entrega assinada após revisão completa. Não tocar no rascunho v0.5.0 ou assinatura permanente até aprovação dos novos testes.

## Consolidação visual e recursos (rodada de 11/12)
- Menus da biblioteca, configurações gerais e opções de jogo organizados por seções, com ícones e rótulos compactos; todos os handlers anteriores preservados. Traduções já tinham seções e ícones próprios. Miniaturas de controles sem fundo adicional.
- O build integrado deixa de incluir virtual-buttons.zip quando Forja_Botoes.zip verificado está presente; os aliases do importador mantêm os caminhos antigos e console-art.zip continua incluído. O arquivo original permanece no repositório, assim como a opção de fallback em builds sem pacote novo. A verificação do APK rejeita a duplicata. CI MV/MZ usa a mesma preferência. A redução final precisa ser medida no APK integrado; nenhuma pasta de dados ou arte importada foi removida. Revisão visual nos demais menus e testes reais ainda necessários.

## Vistoria de integração — 11/12
- CI de desenvolvimento aprovado até eae620d: compilação Java Android e módulos isolados; testes de input, perfis, slots e scripts de mídia. O teste Ruby de máscara de diálogo é sintético, não uma execução RGSS real.
- A máscara RGSS usa a sessão privada, identifica apenas janelas de mensagem conhecidas e restaura a visibilidade depois de Graphics.update. Jogos com renderização customizada, substituição integral de Graphics.update, diálogos desenhados em sprites e cenas não reconhecidas podem não ocultar o texto.
- A compilação integrada descartável passa a usar 0.5.1/versionCode 39 exclusivamente com FORJA_V051_VALIDATION=1; verifica pacote, ABI, manifesto e mede tamanho antes de descartar o APK. O fluxo de assinatura v0.5.0 e o rascunho anterior não foram modificados.
- Pendências para entrega: resultados da compilação integrada; testes em dispositivo (especialmente Moto E7, teclado, toque, gamepads, vídeo e diálogos de cada motor); revisão de publicação/licenças e fluxo de assinatura específico da v0.5.1 com certificado original. Sem declaração de suporte retro antes da integração dos respectivos motores.
