# Forja v0.4.0 — primeira integração MV/MZ
Base: v0.3.0 candidata assinada, commit 695f22cb15ff94bc5071dacee88dac2433731347, execução 47609724995. A branch modern-v040 preserva a versão anterior e não publica APK.
 
## Execução
- Reconhecimento original MV (pasta direta ou www) e MZ; biblioteca seleciona o motor conforme os arquivos existentes.
- WebView Android em processo :modern, origem HTTPS sintética por identidade dos dados do jogo. Não usa servidor externo, acesso file:// ou cópia do jogo. O handler lê somente arquivos canônicos dentro da pasta de conteúdo, sem symlinks; bloqueia outras origens, navegação externa, acesso a arquivos/content, downloads e permissões da página. Suporta MIME e intervalos simples para áudio/vídeo.
- O arquivo original js/rpg_managers.js ou js/rmmz_managers.js recebe uma ponte JS em memória durante a leitura. Não altera arquivos originais. MV encaminha métodos explícitos de localStorage, inclusive backups padrão; MZ substitui os métodos padrão forage do StorageManager preservando compressão e chaves. Saves são strings em Saves/MV ou Saves/MZ na pasta de dados do jogo, com chaves codificadas, gravação por arquivo temporário e limites de tamanho/quantidade.
- Controles originais de direção, OK e Voltar por eventos de teclado; menu Forja permite ocultar/mostrar controles e sair. Captura sem controles, configurações completas e slots modernos são próximos itens.
- Fixtures sintéticas sem assets comerciais testam recursos locais, bloqueio de rede e salvamento após recarregar a página em WebView real. Testes Java e Node cobrem isolamento, travessia de pasta, symlinks, intervalos, chaves de saves e as chamadas padrão de armazenamento.
 
## Limites
Esta implementação ainda precisa passar no CI e não comprova execução de jogos MV/MZ reais, gráficos Pixi/WebGL, áudio, plugins ou performance em ARM. Plugins específicos do NW.js/Node/Electron, acesso direto a propriedades de localStorage, IndexedDB/localforage personalizado, conteúdo remoto ou outros formatos de saves podem não funcionar ou não usar a ponte. Não é sandbox para rodar código não confiável: o jogo pode usar os saves da própria sessão; use somente jogos de origem confiável. A versão de teste isolada não contém Ren'Py ou RGSS nativos e não deve ser instalada sobre o Forja assinado; o build completo será feito depois de validar o motor moderno. Não se altera a licença nem a release privada anterior.

## Primeira execução Android
Run 47668987087: testes Java e Node e assembleDebug aprovados. O AVD google_apis API30 não iniciou por falta de espaço: 5668,42 MB disponíveis, 7372,80 MB exigidos. Não houve execução dos fixtures MV/MZ. A correção reaproveita a estratégia aprovada na v0.3.0: pré-instala a imagem exata, mede espaço real, remove apenas caches de compilação e toolchains NDK/CMake dispensáveis do runner descartável, preserva o APK e exige 9 GiB antes de iniciar o AVD. Não altera o motor, a release v0.3.0 nem a cota de artefatos. Resultado ainda pendente.
