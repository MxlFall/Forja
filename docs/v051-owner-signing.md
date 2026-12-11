# v0.5.1 — candidato de teste do titular
## Evidência
- SHA aprovado: 6f924addcccb5587be62c869eeb9d097b22e98e8.
- [Controles](https://github.com/MxlFall/Forja/actions/runs/48709609583) e [integrado](https://github.com/MxlFall/Forja/actions/runs/48709609657): sucesso.
- Pacote com.mxlfall.forja, versionCode 39, versionName 0.5.1, manifesto sem atividades de fixture exportadas e sem debuggable. Ren'Py 7/8 e RGSS empacotados, três ABIs verificadas.
- Cinco workflows antigos de assinatura consultados em 11/12: disabled_manually. A proteção efetiva do ambiente forja-signing ainda precisa passar pelo preflight.
- O ZIP de botões antigo foi omitido (1792631 bytes antes da compressão); o tamanho final assinado ainda não foi medido. Não confundir o tamanho de um componente isolado com o tamanho total.
## Assinatura
Novo fluxo forja-v051-owner-sign.yml, acionável por confirmação manual v0.5.1 ou solicitação explícita do titular registrada em commit dedicado, duas validações verdes do SHA fixado e ambiente protegido. A pedido do titular, foi registrada a solicitação de início do preflight; a aprovação do ambiente continua obrigatória. O fluxo manual isolado na branch não estava registrado no GitHub. Mantém identidade de pacote e comparação do certificado original. Registra tamanho assinado e cria apenas um rascunho exclusivo, sem sobrescrever releases. O fluxo da v0.5.0 e seus rascunhos permanecem intactos.
## Vistoria no aparelho antes de distribuição
- Instalação sobre versão anterior (backup de saves e configurações); biblioteca persistida, busca manual e identificação dos jogos.
- VN Ren'Py 7/8 e RPG Maker XP/VX/Ace/MV/MZ: abertura, vídeo quando aplicável, traduções, saves, slots, captura, saída.
- Editor: arrastar barra e joystick, mudar aparência branca/dourada, remover/restaurar opcionais, manter Forja acessível.
- Toque e controles BT/USB: pressionar e soltar, diagonais, combos suportados, desconectar, voltar do segundo plano; verificar dois controles sem confundir suporte a vários dispositivos com multiplayer efetivo.
- Perfis por jogo e sistema; universal ativo/inativo sem perder ajustes individuais; comandos incompatíveis preservados.
- Teclado pequeno/médio, acentos, modo automático/manual/Android, rotação e fechamento.
- Ocultar/mostrar controles e diálogos: toque, botão Forja e Voltar; jogos personalizados podem precisar de fallback.
- Moto E7: desempenho, memória, tempo de abertura e estabilidade após vídeo.
- Pendências de licenças, fonte correspondente e revisão de publicação conforme publication-readiness.md. APK pessoal de teste não equivale a versão pública aprovada.
