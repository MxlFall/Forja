# Melhorias planejadas: biblioteca, leitura e slots

Registro de requisitos do titular em 10/12/2026. Apenas planejamento; não é declaração de recursos implementados. A documentação não inclui capturas pessoais, nomes de jogos instalados nem caminhos particulares.

## v0.5.x — controles e salvamentos
- Seis slots normais (01–06) e um slot rápido independente por jogo.
- Dois controles opcionais, salvar rápido e carregar rápido, habilitáveis separadamente pelo usuário no layout; por padrão não acrescentar botões à tela sem escolha do usuário.
- Slot rápido sem renomeação. Sobrescrever o slot rápido sem confirmação; manter opções de apagar e carregar, com confirmações de proteção para essas ações (especialmente carregamento que perde progresso). Slots normais mantêm nomes, miniaturas, data/hora e confirmações existentes.
- Preservar integralmente os cinco slots existentes, compatibilidade de saves, backups e identidade do jogo; não reutilizar o slot 06 como rápido.
- Implementar e validar a persistência separada e a interface em Ren'Py 7/8 e RPG Maker XP/VX/VX Ace/MV/MZ antes de ativar os dois atalhos. Para futuros consoles, respeitar o tipo de save suportado pelo motor.
- Testar jogo com slot vazio, sobrescrita, falha durante gravação, restauração, exclusão, troca de jogo e conflito com estado salvo pelo próprio jogo. Não prometer que slots contornam todo erro interno do jogo.
- Relação com a etapa atual de controles: reservar esta melhoria para uma alteração coordenada de backend, menus e atalhos; não criar controles sem função e não modificar dados existentes em uma revisão de documentação.

## Biblioteca — otimização prioritária
- Ao abrir a Forja, mostrar imediatamente a biblioteca persistida, sem nova varredura integral da pasta .Forja a cada abertura.
- Varredura manual pelo comando existente; primeira execução/pasta nova deve permitir indexação inicial. Se houver varredura, executar fora da UI e permitir continuar usando a biblioteca; evitar varreduras concorrentes e manter o índice anterior em caso de erro/cancelamento.
- Preservar acesso aos jogos previamente reconhecidos e permitir atualização explícita de novos jogos, remoções e alterações. Não fazer cálculos recursivos de tamanho durante abertura.

## Biblioteca — metadados
- Exibir nome e versão internos do jogo, não o nome arbitrário da pasta/arquivo, sempre que houver metadados confiáveis e suportados pelo motor.
- Fallback para nome de pasta/arquivo quando título indisponível; versão desconhecida em vez de inventar versão. Extrair em modo somente leitura sem executar scripts de jogo; armazenar em cache. Identidade de saves/perfis independente do título exibido.
- Aplicar aos formatos que efetivamente oferecem metadados; não assumir que toda ROM contém versão textual.

## Acessibilidade e tipografia de jogos
- Opção por jogo, inicialmente para Visual Novel/Ren'Py, para escolher cerca de 10 fontes internas e pelo menos 5 cores; manter tamanho, alinhamento e demais configurações tipográficas originais quando possível.
- Oferecer padrão original/restaurar e prévia; fontes com direitos de redistribuição verificados e cobertura de acentos PT-BR. Não alterar arquivos originais.
- Separar estilos da interface Forja dos estilos definidos pelo jogo, inclusive mensagens de captura, para evitar herdar fontes não desejadas.
- Substituição universal de fontes/cores depende da engine, estilos personalizados, imagens e suporte de glifos; não prometer 100% de compatibilidade. Avaliar extensão para RPG Maker após Ren'Py.

## Interface de fabricantes e consoles
- Após incluir os logos autorizados, não repetir os nomes visíveis embaixo dos logos dos fabricantes e consoles.
- Manter descrição de acessibilidade, identificação na busca e texto de fallback quando imagem ausente. Encaixar na reformulação visual e inclusão progressiva de sistemas.

## Propriedades dos jogos
- Organizar campos nome, versão, sistema/motor, localização legível, tamanho e, quando o jogo for uma pasta ou conjunto de arquivos, quantidade de arquivos e subpastas.
- Converter URI SAF de exibição em caminho compreensível quando possível; manter URI original para operações e permissões. Não mostrar caminho físico fictício para provedores remotos.
- Calcular tamanho e contagem em segundo plano somente quando solicitado, cache com atualização explícita, indicar cálculo em andamento ou indisponível. Não seguir ciclos de links ou fazer varredura pesada a cada abertura.
- Manter ações de remover da biblioteca e fechar; remoção da biblioteca não deve apagar arquivos sem autorização.
- Aplicável a VN, RPG Maker, PS1 e outros jogos com múltiplos arquivos; para arquivo simples, apresentar tamanho sem contagem fictícia de subpastas.

## Priorização
- v0.5.x: slots e seus atalhos, com preservação dos saves.
- Próxima fase de otimização da biblioteca: varredura manual/cache, metadados e propriedades. Priorizar a inicialização por impacto em dispositivos modestos.
- Fase de acessibilidade/interface: fontes e cores por jogo, logos sem texto redundante.
- Datas e números específicos além da família v0.5.x não foram fixados; não antecipar uma mudança que comprometa os motores já funcionando.
