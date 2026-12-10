# Metadata Editor Android

Aplicativo Android nativo, em português, para inspeção de ficheiros `global-metadata.dat` Unity IL2CPP.

## Estado atual — Alpha 1

- Abre um ficheiro pelo seletor de documentos Android.
- Valida a assinatura IL2CPP e aceita Metadata versão 27.
- Lê e pesquisa textos UTF-8 da região de strings.
- Permite substituir um texto quando o novo conteúdo tem exatamente o mesmo comprimento em bytes UTF-8.
- Exporta uma cópia modificada; não sobrescreve o original.
- Mostra os tamanhos das regiões declaradas no cabeçalho.

## Compilar APK

O GitHub Actions compila automaticamente um APK de depuração a cada push na branch `main`, e também pode ser executado manualmente em Actions.

Para compilar localmente: JDK 17, Android SDK 35 e Gradle 8.9; executar `gradle assembleDebug`.

## Limitações importantes

Esta é uma versão inicial de inspeção, não um editor semântico completo. A lista de textos não representa automaticamente nomes de jogadores ou registos estruturados. Ainda não edita classes, métodos, campos ou índices. A edição de texto é restrita ao mesmo número de bytes para preservar os offsets existentes. Faça sempre cópia de segurança do ficheiro original.

## Próximas etapas

1. Implementar descodificação tipada e validada das tabelas da versão Metadata suportada.
2. Apresentar classes, campos, métodos e imagens como registos navegáveis.
3. Adicionar validação das alterações e exportação segura.
4. Expandir suporte a outras versões de Metadata.
