# Gerenciador de jogos compactados — etapa futura

Solicitação aprovada: reconhecer jogos dentro de ZIP e RAR durante a importação e busca da biblioteca. Proposta adicional: 7z, conforme disponibilidade de biblioteca Android compatível e licenciada. Não iniciar durante v0.5.0; integrar gradualmente com os motores e consolidar depois da primeira fase de emulação (NES, SNES, N64, PS1, PSP).

## Reconhecimento
- Indexar entradas sem extração integral; identificar ROMs por extensão e assinatura quando possível. Agrupar cada VN/RPG Maker por raiz válida e reutilizar regras de detecção dos motores.
- Uma entrada por jogo, inclusive arquivos com vários jogos; agrupamento correto de CUE/BIN e outros conjuntos multifile. Não interpretar RPA/RGSSAD como ZIP genérico.
- Identidade estável por origem e caminho interno; evitar duplicatas entre compactado e extração associada.
- Mostrar formato, tamanho compactado e estimativa extraída. Não prometer suporte a todos os métodos RAR/7z, volumes ou criptografia até teste.

## Execução e extração
- ROMs pequenas: leitura direta quando o motor suportar, ou extração seletiva em cache limitado; nunca carregar arquivo grande integralmente na RAM.
- PS1/PSP: materializar conjuntos completos ou formatos de disco necessários; oferecer destino persistente e gestão de cache.
- Ren'Py/RPG Maker: extração persistente por raiz, preservando estrutura para scripts, traduções, mídia e plugins; vincular dados e saves ao jogo, não ao cache.
- Escolher pasta interna/SD autorizada, verificar espaço, progresso/cancelamento, conflitos sem sobrescrever automaticamente, original preservado por padrão.
- Validar caminhos canônicos, rejeitar traversal, links simbólicos, entradas duplicadas perigosas e bombas de descompressão; limites de arquivos, bytes, profundidade, razão de compressão; escrita temporária e limpeza de extração parcial. Não executar automaticamente conteúdo de compactados.
- Avaliar bibliotecas e licenças, RAM/CPU e compatibilidade Android 10 (Moto E7). Separar erros de formato, senha, corrupção e espaço insuficiente.
- Testar ZIP primeiro, RAR e 7z depois; teste de arquivos grandes, cancelamento, arquivos corrompidos e saves preservados.

Estado: planejamento, sem implementação e sem alteração do APK estável.
