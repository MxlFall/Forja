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
