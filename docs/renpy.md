# Ren'Py v0.2.2 — experimental, execução direta

O Forja abre a pasta local original, sem copiar o jogo. No Android 11+ é necessário autorizar acesso a todos os arquivos (MANAGE_EXTERNAL_STORAGE); em versões anteriores são pedidas permissões de armazenamento. O usuário pode revogar o acesso nas configurações do Android. O app não cria cópia automática se a origem não for acessível.

PC > Visual Novel > adicionar pasta raiz do jogo ou pasta game > Jogar. Apenas pastas locais oferecidas pelo provedor de armazenamento externo do Android são aceitas. O suporte a cartão SD depende da disponibilidade do caminho nativo e das permissões do aparelho. Pastas de nuvem, arquivos ZIP e diretórios protegidos não são suportados por esse método. Os arquivos originais podem ser alterados pelo Ren'Py (por exemplo, scripts compilados e cache). Use jogos confiáveis. Saves novos e diagnósticos são mantidos separados no armazenamento privado. Cópias antigas da v0.2/v0.2.1 não são apagadas automaticamente.

Configurações > Testar motor Ren'Py executa uma pequena VN interna. Diagnóstico Ren'Py mostra registros locais e permite copiá-los. Motor oficial 8.5.0 integrado experimentalmente no mesmo APK. Ren'Py 7 e RPG Maker continuam pendentes.

Licenças e fontes: https://www.renpy.org/doc/html/license.html ; https://www.renpy.org/dl/8.5.0/ ; https://github.com/renpy/renpy ; https://github.com/renpy/renpy-build . Antes de distribuição externa conferir obrigações de licenciamento dos componentes. Teste real em Android pendente.

## v0.2.3 — biblioteca local
Documents/.Forja é criado na memória interna após autorização, com .nomedia e pastas por sistema. O nome físico de cada console pode ser mais curto que o nome exibido na biblioteca. A busca inicial e a atualização manual são aditivas; não movem, copiam nem excluem jogos. Jogos de PC devem ficar em uma pasta própria diretamente dentro da categoria. PlayStation e Dreamcast podem ser reconhecidos como pastas com arquivos de disco. A pasta .Dados reserva Capas, Icones e Cache para uso futuro; saves e diagnósticos existentes continuam privados. A ocultação não é criptografia nem proteção contra outros apps com acesso amplo. Motores de console continuam pendentes.

## v0.2.4 — módulos comuns
O diagnóstico real mostrou `Module _errorhandling could not be loaded`. O build incorpora a árvore comum oficial do SDK 8.5.0 em um ZIP separado, verifica o módulo no APK e o motor extrai apenas seus próprios recursos uma vez, em pasta privada versionada. O carregador usa o diretório comum físico para a sessão Forja. Jogos continuam executados diretamente, sem cópia. Compatibilidade e execução precisam de teste em Android.

## v0.2.5 — controles e desempenho
Controles flutuantes em screen Ren'Py, minimizáveis, 5 slots por jogo na página `forja`, com ações nativas FileSave/FileLoad e Quit. Em telas que suprimem overlays, os controles podem ficar ocultos. Perfil leve opcional (30 FPS, menos transições, menor cache); equilibrado é padrão. O perfil é selecionado em Visual Novel > engrenagem. Configurações gerais não contêm opções de emuladores. A árvore common já extraída é reutilizada; instala-se somente o novo script. Registra duração da preparação common em startup.txt. Ícone adaptativo com desenho existente e fundo creme. Testes em dispositivo necessários; nenhuma melhora de FPS/tempo foi medida ainda.

## v0.2.6 — inicialização Forja
Substitui android-presplash e android-downloading pela tela Forja gerada a partir do ícone existente. Elimina a espera mínima de presplash somente nas sessões Forja; não ignora o carregamento real de scripts. Mede preparação privada do motor quando o ponto de instrumentação estiver disponível. Continua reutilizando common e executando jogos sem cópia. O tempo real no aparelho precisa ser medido.

## v0.2.7 — perfis por jogo e gamepad
Configuração geral do Ren'Py e cópias independentes por jogo, persistidas nas preferências locais, com retorno à configuração geral. FPS, cache, predição de scripts, economia de memória, transições e gamepad inicial são passados ao runtime. Gamepad em português via eventos internos Ren'Py; direcionais, OK, avançar, voltar, menu e ocultar. Não há emulação de teclas arbitrárias ou pressionamento contínuo nesta etapa. Overlays podem ser suprimidos por jogos. RPG Maker ainda não integrado. Limites de cache são metas do cache e não limites absolutos de RAM. Teste real pendente.

## v0.2.8 — dados e progresso
Todos os sistemas recebem `- Dados dos Jogos` e a busca ignora essa pasta. Para VN, dados por jogo em Confs/Slots/Saves, com nome legível e ID permanente, metadados de origem, associação automática por `config.save_directory` literal único em options.rpy e vinculação manual. Pastas de console mantêm os nomes existentes para não deslocar jogos. Migração aditiva dos saves privados conhecidos e configuração antiga, sem apagar a origem. Os demais motores ainda não usam os diretórios de dados. Progresso nativo: percentual da etapa quando Ren'Py fornece contagem, barra indeterminada nas demais, atualização limitada e tempo decorrido. Não promete redução de tempo de compilação de scripts. Compatibilidade de saves depende do jogo; testar em dispositivo antes de apagar dados antigos.
