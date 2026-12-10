# Forja 0.5.0 — assinatura para teste do titular

Código aprovado para compilação: `1423f6e20c203bf9aacdb81adfda5bdcebbb3943`. Execuções [integrada](https://github.com/MxlFall/Forja/actions/runs/48480518748) e [controles](https://github.com/MxlFall/Forja/actions/runs/48480518698) concluídas com sucesso. APK descartável sem assinatura permanente; testes em aparelho real pendentes. O repositório é público.

O workflow forja-v050-owner-sign.yml é preparado mas não foi disparado. A assinatura não pode iniciar sem as proteções abaixo. Não copie chaves para o código, chat, logs ou releases. Não gere outra chave nem apague a chave original.

1. Desative manualmente em Actions os fluxos legados android.yml, renpy-dual.yml, rpgm-private-candidate.yml, forja-v040-private.yml e forja-v040-integration.yml. Todos estavam ativos na consulta de 10/12/2026. As proteções da branch atual não protegem refs antigos.
2. Settings > Environments: crie forja-signing; configure MxlFall como único revisor obrigatório; desabilite bypass por administradores; permita somente a branch controls-v050 (não tags). Se houver apenas um titular, a aprovação deve ser possível pelo titular. Nenhum secret novo é exigido pelo workflow; os existentes precisam permanecer protegidos. Idealmente migrar a chave para secrets do ambiente quando houver backup verificado.
3. O titular confirma a configuração. Uma solicitação explícita aciona o preflight, que exige os cinco fluxos desativados, a proteção do ambiente e as duas execuções verdes para o SHA exato. Se qualquer consulta falhar, a assinatura não inicia.
4. Aprovar a execução na interface do GitHub. O build recompila o SHA aprovado, testa o certificado SHA-256 original e cria somente um rascunho, sem publicar ou substituir releases anteriores.
5. Testar no dispositivo, preservar v0.4.1 e backups. Rascunho não é distribuição pública. As pendências de licenças e origem de recursos permanecem; não publicar até resolvê-las.

As ferramentas disponíveis não permitem administrar esses controles, nem confirmar que todos os workflows históricos foram desabilitados. A preparação não altera secrets, versão estável, visibilidade ou releases. O novo workflow também precisa ser validado; não representa APK assinado pronto.
