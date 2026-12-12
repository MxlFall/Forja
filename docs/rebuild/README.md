# Reconstrução nativa — referência V29

## Decisão do titular em 11/12/2026
- O aplicativo Android terá a organização do Hatchable V29. Os motores e serviços comprovados do Android anterior são a base técnica; as telas antigas não são referência.
- Base selecionada: `controls-v050` no commit `17c89b1b3f8e48eafd600d5348544665abe639bd` (posterior ao commit de assinatura de teste v0.5.1). Não usar `main`, que ainda representa a linha 0.3. A ramificação original permanece intocada como ponto de retorno.
- Não é necessário migrar biblioteca, saves, slots, capas, traduções ou preferências dos jogos usados nos testes anteriores. Isso não autoriza apagar jogos do dispositivo automaticamente. Manter a funcionalidade real de saves, slots e traduções na nova arquitetura.
- Sem capas/ilustrações de consoles ou logos de fabricantes na reconstrução até cada console estar completo e validado. Preservar logo do aplicativo, bigorna Forja, botões e ícones funcionais. Não apresentar plataformas sem motor como suportadas.
- Manter `com.mxlfall.forja` e a chave original da assinatura; versionCode final superior ao 39 da v0.5.1 assinada. Nenhum anúncio, compra, VIP ou assinatura.

## Inventário inicial (código existente, não certificação de funcionamento)
- Ren'Py: `RenPyGames`, `RenPyConfig`, `RenPyEngineChoice`, `runtime/forja_controls.rpy`, `runtime/android/ForjaEdgeControls.java`; geração dos runtimes oficiais 7.8.7 e 8.5.0 nos scripts `tools/renpy_build.py` e `tools/renpy7_candidate.py`.
- RPG Maker: RGSS com `RpgLabLaunch`, `RpgClassicSlots`, `RpgSaveCopies`, scripts Ruby e runtime integrado; MV/MZ com `RpgModernActivity`, `RpgWebFiles`, `RpgWebSaves`, `RpgModernTranslations` e assets JS de mídia, desempenho, saves e compatibilidade.
- Tradução: `ForjaTranslations`, `ForjaTranslationCenter`, `ForjaTranslationStudio`, `ForjaOfflineModels`, ML Kit e adaptadores específicos dos motores.
- Controles: `ForjaControlLayout`, `ForjaGamepad`, `ForjaInputState`, `ForjaPlayerInput`, `ForjaProfileRules`, `ForjaProfileStore`, `ForjaCompactKeyboard`, `ForjaEngineOverlay`. Separar regras/armazenamento de telas antigas, sem duplicar serviços.
- Armazenamento: `ForjaFolders`, `GameData`, `GameScanner`, `PcGameValidator`; revisar nomes de pastas e varredura explícita conforme V29.
- Arte: manter pacote atual `app/src/main/assets/forja-art/Forja_Botoes.zip`; incorporar pacote atualizado de 494 PNGs em etapa posterior com hash verificado e testes de caminhos. Remover o arquivo de recursos legado da árvore nova, e impedir empacotamento de console-art.zip/virtual-buttons.zip.

## Etapas de entrega
1. Ponto de retorno e limpeza inicial, sem mexer nos motores/assinatura. Commit inicial desta branch remove arte antiga e ajusta a base visual; não é uma versão nova pronta.
2. Extrair navegação e componentes nativos reutilizáveis: cinco abas, barra contextual, rodapé, pesquisa e opções únicas. Configurações/perfis/arquivos em telas próprias. Sem WebView encapsulando Hatchable.
3. Adaptadores de execução e serviços unificados; conectar VN/RPGM, tradução, saves e controles à UI. Nada de copiar menus antigos integralmente.
4. Importação inteligente, índice persistido, ZIP/RAR/7Z, organização e metadados; testes de segurança e integridade.
5. Validar em Android 10 e recente, inclusive vídeo, entradas, slots e tradução. Compilar e assinar somente após validação; manter certificado original.
6. Depois, NES → SNES → N64 → PS1 → PSP → demais motores; adicionar artes de cada console somente após conclusão e aceite.

O guia integral V29 em `FORJA_V29_REFERENCIA.md` descreve a interface. A decisão do titular acima prevalece sobre exigências anteriores de migração de dados de teste e de artes de fabricantes/consoles. A referência não prova suporte a motores nem impõe copiar a arquitetura web.

## Rodada 2 — navegação principal
- `ForjaLibraryChrome.java`: componente Android nativo independente dos motores, cabeçalho FORJA, cinco abas, barra contextual e três atalhos inferiores. Sem logotipos de fabricantes ou ilustrações de consoles.
- `Game.java`: favoritos e instante da última solicitação de execução aceita pelo Android; não certifica que o motor terminou de carregar. Histórico ordenado pelo instante mais recente. A biblioteca nova usa `games_rebuild_v1` sem migrar ou apagar o índice antigo.
- Varredura somente por ação explícita; busca de capas locais ao importar/atualizar, não ao renderizar a biblioteca. Capas de jogos continuam permitidas.
- Configurações, Perfis e Arquivos já têm pontos de acesso. Nesta etapa, Configurações e Arquivos ainda usam os fluxos existentes e Perfis é um inventário de leitura do armazenamento nativo. A reformulação integral dessas telas, visualização/ordenação/filtros, importação inteligente e testes de integração continuam pendentes. Não gerar APK intermediário. Não declarar validação Android antes de compilar e testar.

## Rodada 3 — biblioteca e telas auxiliares
- Seis modos de lista/grade com preferência por seção, ordenação de jogos por nome, console, data de adição e última execução; filtro persistido de plataformas sem apagar registros. Sem ordenar por tamanho/versão até existirem metadados reais.
- Configurações nativas compactas com escopos Geral, Console e Jogo, acesso aos serviços existentes de desempenho/compatibilidade; Central de Tradução permanece no menu do jogo. Perfis: inventário, seleção/ativação universal, renomeação, duplicação e exclusão confirmada pelo armazenamento nativo. Criação/edição de layouts e mapeamentos continua na etapa de controles.
- Arquivos: navegação local na raiz .Forja com listagem não recursiva, bloqueio de atalhos que escapem da raiz, propriedades/cópia de caminho; operações de mover/copiar/extrair ainda pendentes. Nenhum arquivo de jogo removido. Validação de compilação e dispositivo pendente.

- Ajuste de navegação: retorno de telas internas usa pilha de seções, inclusive Perfis a partir de Configurações do console; gerenciador de arquivos mantém retorno por pasta e limita a renderização a 120 entradas por página para reduzir a carga em dispositivos antigos.

## Rodada 4 — importação nativa inicial
- O botão + abre seletor de arquivo/ZIP ou pasta; identificação por cabeçalhos NES, N64 (três ordens de bytes), GB/GBC e GBA, extensão para outros formatos; metadados limitados NDS, Ren'Py options.rpy e RPG Maker System.json/Game.ini/package.json. Não executa scripts para identificar.
- ZIP extraído em área temporária dentro de - Dados/Cache, limite de 30 mil entradas, 2 GiB por arquivo e 8 GiB no total, validação de caminhos, duplicatas e CRC via ZipInputStream. Exige um candidato reconhecido, confirma destino, cria pasta sem sobrescrever, mantém original. Arquivos individuais podem ser mantidos no local ou copiados. Nenhuma exclusão automática de origem.
- Pendentes: RAR/7Z, múltiplos jogos no ZIP, metadados PSP/SNES/JAR completos, movimentação de originais, importação de pastas multi-ROM, cancelamento/progresso fino, metadados na varredura manual e testes Android. Formatos ambíguos requerem contexto. Nenhum motor retro novo foi integrado.

- Complemento: identificação também durante varreduras manuais, criação das pastas compartilhadas Perfis/BIOS, conferência de cabeçalho da cópia, checagem de espaço em intervalos, limpeza de área temporária fora da thread de interface. Adicionado teste Java isolado `tests/ForjaImportTest.java` para N64 e extração ZIP/travessia de diretório. Teste ainda não executado nesta rodada.

## Rodada 5 — artes e editor
- Pacote original Android de 455 PNGs e respectivos aliases preservado. As 39 artes complementares do pacote V29 são incluídas como WebP otimizado no JSON `Forja_Botoes_Extras.json` (278686 bytes, SHA-256 8585a288e14559df6a0aa797a81f2c73a45d3fb669d61c335efa420d40dc33ff), convertidas em PNG durante instalação nativa validada, sem duplicar os 455 PNGs. Catálogo aceita categoria 17. Build integrado exige ambos os recursos e confere conteúdo do APK. Não substitui o ZIP original pelo ZIP web sem metadados.
- Editores Java de RPG Maker e overlay compartilhado começam centralizados, tamanho 40–200% e opacidade 10–100%, mantendo proteção visual do botão Forja. Edição Ren'Py e testes em dispositivo ainda pendentes. As artes complementares são opções visuais, não prova de integração dos respectivos motores.

- Proteção explícita contra duplicação/remoção do botão Forja no layout compartilhado. O editor do Ren'Py também usa `ForjaEngineOverlay` (confirmado pelo `ForjaEdgeControls`); portanto recebe os mesmos ajustes de centralização e faixas, ainda sem teste em execução real. O carregamento de arte resolve os aliases do ZIP atual, sem tentar abrir o antigo virtual-buttons.zip no MV/MZ. Pacote complementar recuperado do JSON aprovado e verificado no repositório: 29 artes de plataformas, 10 comandos. A conversão no Android e os testes dos perfis/combos continuam por validar.

## Rodada 6 — perfis independentes
- Criação de perfis universais e específicos dos seis adaptadores VN/RPG Maker sem iniciar jogo; edição de cor (branco/dourado), teclado Android/Forja automático/manual e tamanho pequeno/médio, com rascunho e cancelamento. Opções de herança removem apenas as chaves editadas; mapeamentos, combos e layouts existentes são mantidos. Preferências gerais e por motor usam o mesmo armazenamento transacional. Escrita verifica o estado esperado para evitar sobrescrita de edições concorrentes dos motores.
- Motor RPG Maker já aceita sequências de até 16 etapas e 32 ações nas regras existentes; Ren'Py usa eventos discretos e não suporta as mesmas combinações temporizadas. Não foi estendido nesta rodada. Editor completo independente de layout e mapeamento, vinculação de perfis aos jogos fora da execução, integração dos menus e testes continuam pendentes.

## Rodada 7 — painel de slots
- Ren'Py, MV/MZ e RGSS exibem slot rápido e slots 1–6, com duas ações simultâneas lado a lado, sem alternar aba de modo; miniaturas, nomes, datas, opções e confirmações foram mantidos. RGSS continua explicitamente a recuperar cópias de saves (não carrega estado da VM em execução); nenhuma mudança no formato ou no mecanismo de armazenamento. Testes Android pendentes.

- Configurações individuais agora permitem selecionar/remover vínculo de perfil compatível sem executar jogo, usando o mesmo identificador dos adaptadores VN, RGSS e MV/MZ; o universal ativo mantém prioridade. Incluída `forja-rebuild` na validação de desenvolvimento existente, com teste de importação e integridade dos complementos. Workflow não gera APK assinado. Resultado da compilação ainda não confirmado.

## Rodada 7 — menus de execução e tradução
- Menu principal dos três adaptadores: Continuar, Ocultar interface, Salvar/carregar, Configurações do jogo, Configurações do console, Teclado, ações específicas disponíveis e Sair. Removida a ação Fechar redundante. Os mecanismos de ocultação já existentes são reaproveitados; não altera o motor. MV/MZ: títulos compactos e retorno por subpágina; Voltar não inicia saída enquanto um painel está aberto. RGSS: retorno de controles para configuração, de configuração para menu, e fechamento no nível principal. Ren'Py: organização dos títulos e reset de rolagem ao navegar, sem reiniciar a rolagem durante atualizações dos slots. Central de tradução: nomenclatura padronizada e cabeçalho menor; exportação, importação e comando originais preservados para manter compatibilidade com o formato nativo. Abertura da central completa durante a execução de todos os motores continua pendente.
- A validação anterior (run 48895498693, commit f7026de7) passou, incluindo testes Java isolados de ZIP/ROM, regras de entrada, regressões e compilação Java Android. Não equivale a APK integrado assinado nem a testes reais em jogos. Este novo commit precisa de sua própria validação.

## Rodada 8 — tradução e cópia integral de jogos
- Cópia opcional de pastas VN/RPG Maker para a pasta de console: staging separado, limites de entradas/tamanho/profundidade, rejeição de atalhos e destinos sobrepostos, verificação SHA-256 dos bytes gravados, nova identificação antes de cadastrar, nomes sem substituição. A origem não é apagada. Progresso em bytes copiados; testes Java adicionais incluem cópia, destino existente, sobreposição e symlink. Não afirma snapshot atômico de uma pasta em modificação simultânea. Movimentação da origem e RAR/7Z ainda pendentes.
- Central de tradução: ação independente para preparar/reutilizar catálogo sem exportar ou abrir o editor, com estado preservado no retorno da extração; opção explícita de manter jogo já em português sem alterar textos. Formato ZIP e mecanismos nativos preservados. Não reextrai por cima de catálogos existentes. Abertura da central durante a execução permanece pendente.
- Validação anterior de menus concluída com sucesso (run 48897373306). Este commit necessita de validação própria.

## Rodada 9 — leitor 7Z
- Fluxo de reconhecimento ZIP/7Z compartilhado. 7Z usa Apache Commons Compress 1.27.1 e XZ 1.10 no projeto Android e na montagem integrada Ren'Py. Entrada materializada em pasta temporária separada, leitura com limite de memória de 64 MiB configurado no decodificador, limites de tamanho e entradas, validação de caminhos e CRC, verificação de espaço e limpeza das áreas temporárias. Não instala links nem instruções de remoção; não apaga a origem. Arquivos protegidos por senha e métodos incompatíveis não são suportados. A memória total do processo não é limitada pelo limite do decodificador.
- Testes de extração e travessia 7Z incluídos no CI com dependências reais. A resolução das novas dependências, compilação e funcionamento no aparelho ainda precisam de validação; RAR/RAR5 continua pendente. Nenhuma alteração na assinatura ou na versão distribuída.
- A validação da cópia de pastas e do catálogo (run 48902008821) passou.

- CI 48902758080: falha de compilação isolada em `setMaxMemoryLimitKiB`, método indisponível na versão fixada de Commons Compress. Usado construtor com SevenZFileOptions e `withMaxMemoryLimitInKb` mantendo o limite de 64 MiB. Nova validação necessária.

## Gate de integração real dos motores
- CI 48904122065 verde após a correção 7Z, incluindo teste de extração com dependência real. Até aqui o CI validava componentes e compilação Java, não a montagem nativa completa da reconstrução. Os adaptadores VN/RPGM estão conectados à biblioteca (Ren'Py 7/8 por activities distintas, XP/VX/Ace por RGSS, MV/MZ por activity WebView), mas o funcionamento no novo APK ainda não foi comprovado.
- Priorizar montagem integrada antes de ampliar recursos periféricos. Novo workflow `forja-rebuild-integrated.yml`, derivado do fluxo de integração anterior, restrito a forja-rebuild, compila RGSS nas três ABIs, integra Ren'Py 7/8, MV/MZ e confere manifesto/recursos/binários. Apenas validação interna, sem secrets, assinatura permanente, publicação ou upload de APK; descarta o binário no runner. Identidade v0.5.1 usada exclusivamente para a validação descartável; versão final deverá ter versionCode superior a 39 e manter certificado original, com autorização protegida. A execução ainda deve confirmar resultado; testes reais no aparelho seguem necessários.

- Integração nativa 48905024698: interrompida na preparação RGSS arm64 após a compilação das dependências, por referência obsoleta a Forja-recursos.zip. Auditoria identificou a mesma referência em renpy7_candidate.py. Corrigidos ambos para usar o pacote original de 455 PNGs verificado por SHA-256 e os aliases migracao_v4.json. Novo preflight testa todas as imagens exigidas pelos dois adaptadores antes de compilar as dependências nativas. Mantidos o oval oficial, as 39 artes extras e a remoção das capas antigas. A montagem precisa ser executada novamente; nenhum APK foi publicado.

## Rodada 10 — editor visual independente de perfis
- Compilação integrada 48905930677 concluída com sucesso (a08c529f). Todos os motores foram empacotados e o binário descartado; ainda não há teste em aparelho nem APK distribuído.
- A edição de perfis salvos, novos e padrões gerais/de console agora oferece prévia em paisagem sem abrir jogo. Reusa ForjaControlLayout e IDs reais de VN/RPGM; arrasto, seletor de controle (inclusive quando sobreposto), tamanho 40–200%, opacidade 10–100%, restauração de posições. Imagens do pacote atual; seletor de modelo de prévia quando escopo universal/geral. Apenas chaves de layout alteradas entram no rascunho; cancelar o diálogo principal não grava nada. Nenhuma execução de motor, preferências individuais ou saves alterados. O desenho é uma prévia escalada, não uma reprodução pixel a pixel de todos os motores; valores locais do jogo continuam tendo precedência conforme regras existentes. Mapeamentos, combos, visibilidade e novos botões independentes ainda precisam ser trabalhados. Novo commit precisa de validação Java e teste visual.

## Rodada 11 — mapeamentos virtuais e combos independentes
- Editor visual anterior passou no CI 48908628889 (sem teste de toque em aparelho). Perfis novos/salvos e padrões gerais/console agora oferecem mapeamento virtual com as imagens reais e IDs semânticos dos motores. Permite criar botão extra, editar comando, renomear, desativar, herdar e remover definição personalizada; preserva chaves que não foram editadas. Forja obrigatório não entra no menu de remoção. Rascunhos só persistem ao salvar perfil principal.
- Combos simultâneos ou sequenciais/mistos reutilizam os componentes já existentes dos motores RGSS e MV/MZ (até 16 etapas e 32 comandos, duração e intervalo editáveis); VN mantém comando único por limitação do adaptador atual. Escopo geral/universal usa motor de referência e pode conter combinações incompatíveis com outros motores, que não devem ser executadas parcialmente. Corrigida leitura dos botões extras no preview independente (prefixo button.v1.); adicionados Shift/Q/W de RGSS na prévia. Teste puro Java cobre projeção de extras com prefixos. Captura e edição de gamepads físicos fora do jogo, aparência independente e teste real de interação ainda pendentes. Não foi gerado APK intermediário; esta rodada precisa de CI próprio.
