# FORJA
Biblioteca Android multissistemas v0.2 experimental. Interface nativa, categorias expansíveis, catálogo local, importação manual e busca recursiva de pastas autorizadas via SAF. Esta versão tenta integrar o runtime oficial Ren'Py 8.5; consulte docs/renpy.md. RPG Maker e outros motores ainda não estão integrados.

## Compilação
A biblioteca isolada pode ser compilada com Gradle. O workflow completo usa o SDK e RAPT oficiais 8.5.0, JDK 21 e script tools/renpy_build.py. Não publique a biblioteca isolada como emulador funcional.

## Assinatura
Crie uma chave PKCS12 de alias forja e configure os secrets FORJA_KEYSTORE_B64 (arquivo em Base64) e FORJA_KEYSTORE_PASSWORD (senha da chave e do arquivo) em Settings > Secrets and variables > Actions. Guarde a chave com segurança: não a troque nas atualizações. O workflow valida a compilação sem secrets, mas só publica artefatos assinados quando ambos estiverem presentes. Não inclua chaves no repositório.

## Limites
A busca por extensão e estrutura de pastas é preliminar; imagens ISO/CHD/BIN e arquivos compactados precisam de importação manual. O Android limita as pastas acessíveis pelo seletor de documentos. Nenhum jogo ou BIOS é distribuído.
