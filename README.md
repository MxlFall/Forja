# FORJA
Biblioteca Android multissistemas v0.1. Interface nativa, categorias expansíveis, catálogo local, importação manual e busca recursiva de pastas autorizadas via SAF. Esta versão NÃO executa jogos. Ren'Py, RPG Maker e outros motores serão integrados posteriormente após revisão das licenças.

## Compilação
JDK 17, Gradle 8.9, Android Gradle Plugin 8.7.3, SDK 35. minSdk 23, targetSdk 34. Execute gradle :app:assembleRelease.

## Assinatura
Crie uma chave PKCS12 de alias forja e configure os secrets FORJA_KEYSTORE_B64 (arquivo em Base64) e FORJA_KEYSTORE_PASSWORD (senha da chave e do arquivo) em Settings > Secrets and variables > Actions. Guarde a chave com segurança: não a troque nas atualizações. O workflow valida a compilação sem secrets, mas só publica artefatos assinados quando ambos estiverem presentes. Não inclua chaves no repositório.

## Limites
A busca por extensão e estrutura de pastas é preliminar; imagens ISO/CHD/BIN e arquivos compactados precisam de importação manual. O Android limita as pastas acessíveis pelo seletor de documentos. Nenhum jogo ou BIOS é distribuído.
