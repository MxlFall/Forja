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
