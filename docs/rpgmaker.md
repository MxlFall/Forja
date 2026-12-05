# RPG Maker — fase v0.3.0-alpha1

## Candidato RGSS
Fonte analisada: https://github.com/BookerRues9/mkxp-z-android-reworked/tree/88d16d3fbce67e74a0d219e2ab9e81588184b1a2 .
O port documenta XP/VX/VX Ace, usa SDL2, Ruby 3.1 modificado, OpenAL e NDK r25c. O LICENSE é GPLv3. O workflow rpgm-lab compila a revisão fixada em ARMv7 e ARM64, seguindo get_deps.sh, Makefile, Android.mk e Application.mk do upstream. Apenas relatórios são publicados, não bibliotecas ou APK do candidato. A revisão é fixada; dependências referenciadas por tags/branches do upstream ainda precisam ser fixadas por hash antes de distribuição.

## Integração planejada
- Auditar dependências e classes SDL/JNI; Ren'Py usa nomes SDL iguais, portanto não simplesmente copiar classes ou bibliotecas.
- Separar processo, atividade e assets Ruby, sem carregar os motores Ren'Py no processo RGSS.
- Passar diretório local validado do jogo, sem executar Game.exe.
- Testar primeiro RGSS1 com jogo sintético próprio, depois RGSS2/3.
- Definir redirecionamento dos saves e testar arquivos de jogos reais sem sobrescrever seus dados.
- Adaptar controles PNG Forja, menu, captura e configurações.
- Resolver licenças e fornecer código-fonte correspondente de acordo com GPL e licenças das dependências antes de distribuir motor integrado. Nenhuma decisão de licenciamento do Forja foi tomada nesta fase.

## APK principal
v0.3.0-alpha1 mantém os dois motores VN e acrescenta identificação detalhada de RPG Maker na biblioteca (tipo e família). Não executa RPG Maker ainda. Não incorpora binários do JoiPlay ou do candidato GPL. Testes no Moto E7 continuam necessários.

## v0.3.0-alpha2
A execução 47456070110 compilou Ruby/dependências em ambas as ABIs, mas o ndk-build falhou ao resolver OpenAL em jni/openal/jni/build-ABI/lib. O patch do laboratório fixa raiz absoluta para makefiles customizados, valida as bibliotecas no prefixo antes do ndk-build e registra hashes. Gera três fixtures próprias de scripts compactados RGSS1/2/3 em Ruby para futura execução; só testa serialização nesta fase. O APK principal amplia a busca local de capas aos RPG Maker (nomes convencionais e ícones MV/MZ), cria Confs/Saves/Slots sob demanda e permite vincular dados existentes. Não move nem redireciona saves do RPG Maker ainda. A compilação e execução do mkxp-z continuam pendentes; nenhum binário GPL é distribuído. A decisão de licenciamento continua aberta.

## v0.3.0-alpha3 — contrato de execução e teste Android
O laboratório 47460679958 aprovou ambas as ABIs ARM (incluindo bibliotecas e dependências ELF). O novo workflow rpgm-smoke compila o candidato x86_64 com namespace SDL Java/JNI com.forja.rgss.sdl, verifica símbolos exportados e tenta executar três fixtures originais em Android virtual API 30. A atividade de teste aceita somente a geração 1–3, copia fixtures para armazenamento privado e usa os extras do motor upstream; não entra no APK Forja. O teste exige marcadores de inicialização gráfica e entrada de tecla e publica somente relatórios/logs e capturas sintéticas, não o binário GPL. A versão principal adiciona a preparação explícita de Confs/rgss-launch.json usando parâmetros reais do Config::read do candidato, sem alterar Game.ini, scripts ou saves originais. Não há ainda execução de RGSS no APK Forja; namespace em ARM, conflito de bibliotecas e redirecionamento de saves ainda precisam de teste. GPLv3 e código-fonte correspondente deverão ser tratados antes da distribuição de um APK integrado; nenhum relicenciamento foi realizado.

## v0.3.0-alpha4 — salvamentos padrão fora da pasta do jogo
Adiciona contrato separado Confs/rgss-paths.json com diretórios de jogo, Saves e Slots. O módulo Ruby experimental forja_rpg_saves redireciona somente nomes Save<n>.rxdata/rvdata/rvdata2 no nível raiz do jogo. Trata operações File, FileTest, Dir.glob padrão e save_data/load_data. Não importa saves antigos automaticamente, não modifica Game.ini e não copia arquivos do jogo. Sistemas personalizados, arquivos temporários, outros nomes, diretórios, saves de plugins e slots do Forja ainda não estão cobertos; é compatibilidade parcial, não isolamento de segurança. O teste host simula as APIs RGSS; o smoke Android injeta o módulo nos jogos sintéticos e verifica marcador, arquivo no destino separado e ausência no jogo. Somente relatórios são publicados. O APK principal prepara caminhos, mas não executa RPG Maker. A licença GPL e a integração com Ren'Py ainda precisam de validação. A execução Android anterior 47464228319 estava em andamento na hora desta mudança.

## v0.3.0-alpha5
A execução 47464228319 falhou antes de instalar o APK: o emulador exigia 7372,80 MB e o runner tinha 7044,04 MB livres. O laboratório remove apenas a cópia de trabalho descartável do upstream depois de copiar o APK e configura partição de 2 GiB. O teste host da alpha4 falhou ao apagar a árvore temporária com roteamento ativo (ENOTEMPTY); desativa o roteamento em ensure antes da limpeza. Adiciona protótipo Java de controles RGSS para fixtures: direcional, OK/Enter, Voltar/Escape, menu Forja com ocultar/mostrar e sair. Usa comandos SDL com press/release e textos provisórios, não os PNGs finais. O APK principal ainda não executa RPG Maker. O teste de tecla existente não comprova toque no controle; isso e capturas, layout editável, slots e licenciamento continuam pendentes. Sem alteração dos jogos originais ou dos recursos VN.

## Alpha6 — ramificação de integração
A alpha5 pública permanece intacta. A ramificação rpgm-alpha6-lab prepara um APK descartável com os dois Ren'Py e um payload RGSS x86_64, mantendo os nomes JNI distintos e rejeitando colisões de bibliotecas/classes/assets. A ponte mínima só aceita fixtures sintéticas; não implementa extensões Android de jogos reais e não expõe caminho arbitrário. O APK tem identidade com.mxlfall.forja.lab, não usa chave permanente, e não é publicado, apenas relatórios. Verificar empacotamento não equivale a verificar execução; testes RGSS Android, ambas ABIs ARM e licença GPLv3/código-fonte correspondente continuam requisitos da alpha6 pública. Não alteramos a organização original dos jogos.
