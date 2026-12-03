# Instaladores preservados

Esta árvore mantém somente uma entrega KMP e o último release Android nativo disponível localmente antes da refatoração. Seleção de 03/12/2026, por pedido do usuário; não constitui publicação ou teste novo em aparelho.

| Implementação | Arquivo | Pacote Android | Versão / código |
| --- | --- | --- | --- |
| KMP, experiência mobile nos sete cursos | [acclivitas-kmp-0.0.5-ui.apk](acclivitas-kmp-0.0.5-ui.apk) | `br.com.acclivitas.prototype` | `0.0.5-ui` / `6` |
| Android nativo, release anterior ao KMP | [acclivitas-nativo-0.0.01-code10-release.apk](acclivitas-nativo-0.0.01-code10-release.apk) | `br.com.pausa` | `0.0.01` / `10` |

O APK KMP é o instalador entregue na expansão mobile dos sete cursos, com372 testes host aprovados. [Escopo e limites](../kmp/docs/MOBILE-CURRICULUM.md). O nativo foi copiado de `legacy/android/app/build/outputs/apk/release/app-release.apk`. Ambos foram preservados byte a byte, com identidade lida do manifesto e assinatura verificada. Nesta seleção, o KMP foi copiado do APK conferido da entrega0.0.5-ui; o nativo permanece inalterado. O número `0.0.01` é o nome apresentado pelo release nativo; seu código Android `10` é posterior ao código `8` do antigo `0.8.0`.

Os pacotes têm identidades diferentes: o KMP não é uma atualização instalável sobre o app nativo. A leitura de versão e a verificação de assinatura não comprovam funcionamento em aparelho nem migração de dados entre os dois apps.

- [Manifesto dos dois APKs](APKS.json)
- [SHA-256 dos dois APKs](APKS-SHA256SUMS.txt)

## Git LFS

Os dois APKs são armazenados por Git LFS para permitir o envio ao GitHub, cujo limite normal por arquivo é 100 MiB. O release nativo preservado tem 175,93 MiB. Os ponteiros versionados identificam os mesmos bytes por SHA-256; o manifesto acima descreve os APKs completos, não os pequenos ponteiros internos do Git.

Para obter os instaladores completos num clone, instale [Git LFS](https://git-lfs.com/) e execute:

```sh
git lfs install --local
git lfs pull
```

As regras estão em `../.gitattributes` e abrangem somente estes dois arquivos. A seleção atual substitui somente o instalador KMP anterior; o release nativo e o histórico de fontes/instaladores permanecem preservados. [Limites de arquivos do GitHub](https://docs.github.com/en/repositories/working-with-files/managing-large-files/about-large-files-on-github).

Os APKs antigos e os ZIPs duplicados de distribuição de código-fonte do app foram retirados do versionamento desta árvore. Arquivos locais existentes foram conservados. Os fontes completos continuam em `../kmp/` e `../legacy/`; os pacotes antigos seguem no histórico Git. Esta seleção não reescreve o histórico anterior nem reduz automaticamente o tamanho dos objetos antigos do repositório.

Os demais arquivos `SHA256SUMS*` e `verification/` são registros históricos das entregas anteriores, não a lista ativa de instaladores. Os documentos históricos que citam os pacotes antigos mantêm o contexto da época. Arquivos ZIP de design em outras pastas não são instaladores de app e permanecem preservados.

Novos APKs, AABs, IPAs e ZIPs de distribuição em `artifacts/` ficam ignorados, com exceções explícitas para os dois arquivos acima. Para trocar a versão preservada, atualize as exceções, este mapa e os hashes em conjunto.
