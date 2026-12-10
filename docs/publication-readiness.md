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
