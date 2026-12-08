# Forja v0.5.0 — Perfis de controles

Escopo aprovado pelo titular: perfis de controle reutilizáveis, separados por sistema, mais perfis universais opt-in. Não alterar saves, traduções nem a branch estável 0.4.1. A infraestrutura pertence à v0.5.0; integração e testes específicos de consoles pertencem também às entregas de seus motores.

## Resolução da configuração

Sem universal: padrões de fábrica → preferências gerais → preferências do sistema → perfil selecionado para o jogo (mesmo sistema) → ajustes individuais do jogo.
Com universal: padrões seguros do motor → perfil universal ativo, projetado para os comandos que aquele motor suporta. Não mesclar personalizações inferiores enquanto ativo; nunca sobrescrever, limpar ou migrar destrutivamente os perfis inferiores. A seleção universal é um estado independente (id e ativado/desativado). Desativar restaura exatamente a configuração anterior, incluindo a seleção de perfil e os ajustes do jogo. A seleção global pode ser trocada sem editar os perfis originais.

Perfis universais podem guardar posições normalizadas, modelo gráfico, dimensões, opacidade, mapeamentos físicos e combinações sem vincular a uma lista de teclas Android ou códigos de um único motor. A projeção deve usar ações semânticas estáveis e tabelas de capacidades/adaptação de cada motor, sem inventar suporte a botões inexistentes. Quando uma ação não puder ser projetada, informar incompatibilidade e usar padrão seguro do motor para funções essenciais. Não apagar a definição universal ao abrir outro sistema. Preservar o acesso ao painel Forja. Não alterar identidade/conexão dos dispositivos nem limites de jogadores por causa da ativação universal.

## Biblioteca de perfis

- Criar a partir do layout/configuração atual ou do padrão; escolher nome.
- Renomear sem mudar o id; editar; duplicar como perfil independente; excluir com confirmação e aviso de vínculos afetados.
- Vínculos por id, nunca pelo nome; seleção filtrada por sistema. Perfil Nintendo 64 (Mario, Zelda) pode ser escolhido no GoldenEye 007, não em PS1.
- Perfis universais aparecem em todos os sistemas e têm uma ativação explícita; apenas um universal global ativo de cada vez.
- A edição de perfil deve indicar que jogos vinculados receberão suas mudanças; duplicar oferece edição independente. Ajuste individual do jogo não modifica o perfil compartilhado.
- Guardar as preferências gerais, específicas, perfis e vínculos separadamente, sem apagar os arquivos legados de 0.4.1. Validar versões, ids, limites e persistência; migração não destrutiva.

## Multiplayer local

Atribuição de dispositivos a jogadores por identidade de conexão; perfil de mapeamento independente de cada jogador; suporte à reconexão, troca de ordem e entrada virtual + física. Nunca fundir comandos de jogadores diferentes; liberar entradas ao desconectar, trocar perfil, perder foco ou pausar. O limite e suporte multiplayer são os do motor; MV/MZ e Ren'Py não ganham multiplayer automaticamente. Os perfis universais devem ser aplicados aos mapeamentos, não reatribuir jogadores.

## Aceitação

1. Criar dois perfis N64, aplicar o primeiro em dois jogos, renomear sem perder vínculos, duplicar e editar sem alterar o original. Impedir uso no PS1.
2. Selecionar perfil PS1 e ajustar um jogo. Ativar universal, verificar prioridade exclusiva em ambos os sistemas; desligar e verificar restauração exata. Testar reinício, troca do universal e ações não suportadas.
3. Diferenciar perfil compartilhado de configuração local; confirmar que editar perfil não apaga ajustes individuais.
4. Testar dois controles com o mesmo modelo, comandos simultâneos e desconexão de um sem afetar o outro; testar jogadores conforme o motor.
5. Validar em Android e em aparelhos reais; não lançar APK até conclusão da integração e testes de regressão.

Estado: especificação aprovada; implementação do repositório, interface, adaptação semântica e testes ainda necessários. O Java de MV/MZ atualmente usa preferências por jogo e códigos de teclado; não deve anunciar compatibilidade universal antes da integração.
