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
