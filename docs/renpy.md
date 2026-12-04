# Ren'Py v0.2 — experimental
A atualização usa o SDK oficial 8.5.0, não o APK do plugin. O fork do JoiPlay inspecionado publicamente contém configuração 7.4.9.06, portanto seus fontes não foram misturados com o APK 8.5.0 fornecido. O runtime Android é integrado à mesma aplicação e a atividade SDL roda em processo separado (:renpy), com o mesmo UID. Isso não é isolamento de segurança. Execute apenas jogos confiáveis.

## Uso previsto
PC > Visual Novel > + > selecionar pasta raiz do jogo ou sua pasta game. Toque no item > Jogar. A primeira execução copia a pasta game para files/forja-games/<hash>/game. Saves novos ficam em files/forja-games/<hash>/saves. Não modifica a origem, não importa saves antigos automaticamente e não atualiza cópias existentes automaticamente. Jogos com arquivos necessários fora da pasta game ou dependências exclusivas de PC podem falhar.

## Build
O workflow usa os arquivos oficiais SDK e RAPT do Ren'Py 8.5.0. A alteração da inicialização aponta para a pasta selecionada. O APK gerado por RAPT é intermediário: recebe a assinatura permanente do Forja antes de publicação. A compilação deve falhar se não contiver librenpython ARM64 e assets/private.mp3. Testes de inicialização em Android e compatibilidade real são pendentes. Ren'Py 7, RPG Maker e consoles ainda não estão integrados.

## Licenciamento
Ren'Py e suas bibliotecas têm licenças distintas. Fontes e avisos oficiais: https://www.renpy.org/dl/8.5.0/ , https://www.renpy.org/doc/html/license.html , https://github.com/renpy/renpy e https://github.com/renpy/renpy-build . O script de integração e as alterações estão neste repositório. Antes de distribuir externamente, conferir os avisos e obrigações de fonte/relink das bibliotecas do runtime, inclusive componentes LGPL.
