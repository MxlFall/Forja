# Preparação para publicação da Forja

Estado: **privado — publicação ainda não liberada**. Este documento registra decisões do titular e controles técnicos; não constitui parecer jurídico ou declaração de conformidade.

## Política do projeto
- Distribuição oficial gratuita, por diversão e para a comunidade: sem publicidade, assinaturas, compras internas ou comercialização da versão oficial.
- Não prometer uma restrição comercial sobre código GPL: a GPLv3 permite redistribuição comercial sob suas condições. A marca e os recursos visuais devem ser analisados separadamente.
- Nenhuma ROM, jogo comercial, BIOS proprietária, APK de referência ou componente proprietário sem autorização será distribuído.
- Manter o identificador com.mxlfall.forja e o certificado original. Nunca publicar a chave privada ou a senha. Não relicenciar código de terceiros.

## Inventário e bloqueios
- mkxp-z Android reworked, revisão 88d16d3fbce67e74a0d219e2ab9e81588184b1a2: GPLv3 conforme documentação técnica existente. As 13 dependências Git e libiconv estão registradas em tools/rpgm-source-lock.json. Revisar avisos e licenças nas revisões exatas, patches, scripts e fonte correspondente do binário específico, incluindo dependências.
- Ren'Py 8.5.0 e 7.8.7: consultar avisos do SDK e RAPT, fontes e bibliotecas vinculadas. A documentação aponta https://www.renpy.org/doc/html/license.html e os repositórios renpy/renpy e renpy/renpy-build. Ainda não se declarou fonte correspondente completa.
- PPSSPP, ClassicBoy, JoiPlay e plugins: referências funcionais. Não incluir APKs, código proprietário ou recursos extraídos sem autorização; verificar a procedência antes de integrar motores futuros.
- Forja_Botoes.zip: pacote local de referência contém 455 PNG, 16 JPG, 5 JSON e 1 TXT. Forja consoles.zip: 16 PNG, inclusive logos de fabricantes e controles. O titular aprova disponibilizar seus próprios recursos; isso não concede direitos sobre marcas ou recursos de terceiros. Verificar origem e permissões individualmente, substituir recursos duvidosos por desenhos próprios ou alternativas neutras.
- Inventário anterior: oito branches, nenhum arquivo de chave/ APK identificado pelos nomes atuais, 11 releases em rascunho e 45 artefatos. Isso não equivale a auditoria integral do conteúdo ou do histórico. Verificar todos os refs, tags, diffs antigos, arquivos compactados, logs, artefatos, releases, dados pessoais, credenciais e licenças. Preservar backups privados dos APKs e fontes; não tornar rascunhos públicos nem apagar automaticamente.
- Não há licença geral definitiva escolhida: resolver compatibilidade da obra combinada e obter autorização expressa do titular para o texto final antes de declarar uma licença.

## Controles de publicação
- Na branch controls-v050, todos os workflows legados ficam condicionados ao evento indicar repositório privado, inclusive os candidatos assinados e os laboratórios que enviam artefatos. O workflow controls-check continua independente, somente validação e sem secrets de produção ou upload.
- As condições novas não se propagam às branches históricas nem a execuções anteriores. Antes de alterar a visibilidade, desabilitar no nível do repositório os workflows legados e impedir execução/reexecução de versões antigas com secrets. Revisar as permissões de Actions, ambientes protegidos, tokens e referências de ações. Não habilitar publicação automática de releases nem permitir PRs não confiáveis acessarem secrets.
- Manter os testes sem distribuição de binários até a revisão de licenças. Assinatura oficial deve ocorrer apenas em fluxo controlado, com chave em secret/ambiente aprovado, depois de validação e liberação expressa. Não transferir chaves para o código, logs ou artefatos.
- Alternativa: criar uma cópia pública limpa somente com conteúdo auditado e workflows sem assinatura, deixando histórico, assets não liberados, rascunhos e assinatura no repositório privado. Nenhuma cópia pública criada ainda.
- Mudança de visibilidade exige ação do titular nas configurações e só depois de resolver os bloqueios. Não alterar outros projetos.

## Critérios de saída
- [ ] Histórico e todos os artefatos revisados, sem dados ou arquivos que não podem ser publicados.
- [ ] Licenças exatas e créditos de todos os componentes revisados; fonte correspondente e instruções de reconstrução preparadas para distribuição.
- [ ] Recursos gráficos revisados e substituídos quando necessário.
- [ ] Termos da licença da obra combinada aceitos pelo titular.
- [ ] Proteções de workflows aplicadas no nível do repositório e verificadas em todas as branches relevantes.
- [ ] Compilação sem segredos de produção validada; builds oficiais e rascunhos privados protegidos.
- [ ] Mudança de visibilidade realizada pelo titular.

## Auditoria histórica preliminar — 10/12/2026
- Enumeração paginada de todos os commits alcançáveis pelas oito branches existentes no momento da consulta: 153 commits distintos. As oito listagens chegaram ao fim; não equivale a enumeração de refs de PR, objetos órfãos ou tags inacessíveis.
- Sete commits foram sinalizados pelo assunto por menções a assinatura, chaves ou credenciais. Seus diffs textuais disponíveis foram verificados por padrões de credenciais usuais (PEM, tokens GitHub, chaves Google/AWS e atribuições longas de senha/chave/token). Nenhuma correspondência nesses sete diffs. A análise não cobre todos os demais diffs, arquivos binários, segredos de formatos diferentes, conteúdo omitido ou logs; não autoriza publicar o histórico.
- Alteração de proteção registrada em 2323470cc974fe510f78cc4f47dc56da9a55bee5 na branch controls-v050. Não houve execução CI disparada pelo commit, devido ao filtro de caminhos da validação de controles. Compilação anterior 48217596020 permanece falha; causa de cobrança não confirmada.
- Repositório ainda privado. Não houve exclusão de arquivos, publicação de releases, alteração de secrets ou modificação das branches estáveis. A inspeção de licenças externas e as configurações administrativas não estão concluídas.

## Verificação de licenças na origem — 10/12/2026
Consulta realizada diretamente nos arquivos GitHub das revisões identificadas; não é certificação de conformidade nem substitui inventário do APK final.

| Componente | Evidência | Resultado |
|---|---|---|
| Port mkxp-z Android | [LICENSE](https://github.com/BookerRues9/mkxp-z-android-reworked/blob/88d16d3fbce67e74a0d219e2ab9e81588184b1a2/LICENSE) | GPLv3 confirmada (blob f288702d2fa16d3cdf0035b15a9fcbc552cd88e7). |
| Núcleo mkxp-z | [COPYING](https://github.com/BookerRues9/mkxp-z-android-reworked/blob/88d16d3fbce67e74a0d219e2ab9e81588184b1a2/app/jni/mkxp-z/COPYING) | Texto GPLv2; cabeçalhos de src/main.cpp e src/display/graphics.cpp permitem GPLv2 ou posterior. Verificar demais arquivos antes de concluir compatibilidade. |
| TheoraPlay | [LICENSE.txt](https://github.com/BookerRues9/mkxp-z-android-reworked/blob/88d16d3fbce67e74a0d219e2ab9e81588184b1a2/app/jni/mkxp-z/src/theoraplay/LICENSE.txt) | Licença permissiva estilo zlib; preservar aviso, origem e identificação das alterações. |
| Ren'Py 7.8.7 | [license.rst](https://github.com/renpy/renpy/blob/7.8.7.25031702/sphinx/source/license.rst) | MIT para a maior parte do motor, LGPL para partes e outras licenças para dependências. Documento inclui LGPL 2.1; não assumir que todos os componentes usam uma só licença. Blob 21cf7701adf7370f7177979d9626b191a6be3c07. |
| Ren'Py 8.5.0 | SDK oficial identificado em tools/renpy_build.py | Tag correspondente e avisos do SDK/RAPT ainda não confirmados nesta revisão. |

Recomendação técnica preliminar: considerar GPLv3 para o código próprio que integre a obra combinada, apenas após confirmar compatibilidade de todas as dependências e aprovação expressa da licença final pelo titular. Não aplicar proibição comercial às partes GPL; preservar licenças, avisos e créditos originais. A distribuição oficial pode permanecer sem cobrança. Não adicionar LICENSE geral ainda.

Pacotes gráficos anexados ao projeto: Forja consoles.zip possui 16 imagens e dois diretórios, sem documentação de licença; Forja_Botoes.zip possui 505 entradas incluindo diretórios e LEIA-ME.txt. Nenhum dos dois contém arquivos com extensões APK, EXE, JKS, KEY, PEM ou KEYSTORE. Isso não prova a origem de cada imagem. Logos de Nintendo, Sony PlayStation, Atari, Sega, Xbox e desenhos de controles precisam de revisão separada. Não confundir aprovação do titular com autorização dos titulares de marcas. A análise não verificou o conteúdo do ZIP antigo Forja-recursos.zip no GitHub byte a byte.

A branch controls-v050 permanece sem nova execução CI; as proteções ainda não foram testadas no runner. As demais licenças, dependências, histórico completo e artefatos continuam pendentes. Não há autorização técnica final para tornar público.

## Consolidação dos avisos — 10/12/2026
- Ren'Py 8.5.0: release/tag oficial 8.5.0.25111603 confirmada. O arquivo sphinx/source/license.rst confirma MIT predominante e LGPL, além de outras licenças; blob 5c4f9a3777db920853d3bc11abeb04de9e284a63. As versões 7 e 8 não são componentes uniformemente MIT.
- Cinco textos upstream foram copiados sem alteração para third-party-notices/ com referência à revisão original; ainda não incorporados ao APK. Conferir todos os componentes efetivamente empacotados e fonte correspondente/reconstrução.
- Inventário local dos ZIPs anexados confirmado: consoles 16 PNG sem licença; botões 477 arquivos (455 PNG, 16 JPG, 5 JSON, 1 TXT). O LEIA-ME informa reaproveitamento de recursos e renderização geométrica; não contém concessão geral de direitos sobre marcas ou ativos anteriores.
- Nova enumeração: 155 commits alcançáveis nas oito branches, antes deste commit. A tentativa de revisar todos os diffs excedeu o limite de chamadas da ferramenta; não se considera concluída a auditoria de segredos. A disponibilidade de binários históricos e os dados de todos os logs não puderam ser verificados.
- Não é possível alterar visibilidade, proteções administrativas, secrets ou desabilitar workflows no nível do repositório pelas ferramentas atuais. Não remover a única cópia da chave de assinatura. Não mudar a visibilidade do repositório original antes de confirmar histórico, artefatos, licenças e controles administrativos. Se a urgência impedir completar a revisão, considerar repositório separado com snapshot de código revisado, sem histórico antigo, sem recursos não autorizados e sem assinatura de produção/artefatos; isso não resolve por si só licenças de distribuição do APK e não foi criado nesta revisão.
