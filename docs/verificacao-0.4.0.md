# Verificação — Acclivitas 0.4.0

Data: 04/11/2026. Pacote `br.com.pausa`, versão `0.4.0`, código `4`, Room `4`. Implementação nativa da direção aprovada, sobre o Pausa 0.3.0.

## Resultado

**91 testes locais aprovados; zero falhas, erros ou ignorados.** São 20 testes no módulo core e 71 no aplicativo. O lint release terminou com **zero erros e 14 avisos**. APK release e APK de instrumentação compilados. [Log completo](evidencias-0.4.0/gradle-verificacao.txt), [contagem por suíte](evidencias-0.4.0/testes.csv) e [lint](evidencias-0.4.0/lint-release.txt).

```bash
PAUSA_ANKI_FIXTURES=/tmp/acclivitas-anki-fixtures \
./gradlew :core:test :app:testDebugUnitTest :app:lintRelease :app:assembleRelease :app:assembleDebugAndroidTest
```

Execução com JDK 17, Gradle 8.13, SDK 36 e Build Tools 36.0.0. O build conserva as versões existentes de Compose, Room e demais dependências. A pasta opcional de fixtures foi fornecida; os três pacotes oficiais de referência do Anki foram novamente lidos e não são redistribuídos nas fontes: [media.apkg](https://github.com/ankitects/anki/blob/main/pylib/tests/support/media.apkg), [diffmodeltemplates-1.apkg](https://github.com/ankitects/anki/blob/main/pylib/tests/support/diffmodeltemplates-1.apkg) e [update1.apkg](https://github.com/ankitects/anki/blob/main/pylib/tests/support/update1.apkg).

## Cobertura desta versão

| Área | Evidência |
|---|---|
| Atualização Room 1/2/3→4 | Migrações reais preservam saldo, seleção, foco, nível, conclusões, baralhos, variantes, progresso, declarações, snapshots e retorno já tratado |
| Identidade e preferências | Nome/avatar/metas/escuta/fala/movimento persistem, independem do modo e sobrevivem ao reset Demo; exclusão local remove a personalização |
| Navegação | Onboarding sem monitor, quatro destinos, controle separado, perfil recriado e preferências salvas |
| Curso e revisão | Gates, checkpoints, aprovação, repetição sem alterar primeira conclusão, revisões e isolamento entre modos |
| Exercícios | Correção, explicação final, resultado, autoavaliação declarada e preservação de regras de bônus |
| Liva | Nove desenhos diferentes, nenhuma faixa vermelha/verde, gesto único por evento e estado estático com redução de movimento |
| Fonte ampliada | Fluxo real a 200% em 360 dp: início, painel, perfil, baralhos, trilha e questão; cabeçalho/seletor se reorganizam |
| Restrição e retorno | Última explicação antes de concluir, retorno único, recriação sem novo retorno e origem indisponível com mensagem persistente |
| Voz local | Transcrição final, ignorar callbacks antigos, erros/modelo ausente e ausência de reconhecedor remoto |
| Anki | Três contêineres, básico/invertido/lacuna, mídia local, prévia com PNG real, caminhos isolados, cancelamento, variantes e reimportação |

As capturas são renderizações da interface Android com Compose/Robolectric em 411×891 e 360×800, não mockups HTML nem capturas de um celular físico. Algumas mostram uma posição de rolagem. [Galeria de telas e expressões](evidencias-0.4.0/telas/index.html).

A revisão visual corrigiu pesos padrão inadequados das fontes variáveis, quebra de palavra no controle com texto ampliado, avisos sobrepostos à próxima tela, prévia carregando antes de confirmar e resolução segura da mídia ainda temporária. Os arquivos originais de fonte e suas licenças estão no aplicativo. O HTML aprovado permanece como referência de design.

## APK e compatibilidade

- [APK release](../artifacts/acclivitas-0.4.0-release.apk) com nome **Acclivitas**, código 4, mínimo API 29 e alvo API 36. [Metadados](evidencias-0.4.0/apk-metadata.txt) e [manifesto extraído](evidencias-0.4.0/manifest.xml).
- Assinatura APK v2 válida, um assinante. O SHA-256 do certificado foi comparado com o APK 0.3.0 e é idêntico: `efe1e98aff120a3c31f8beab838534c7fb5520c4e479d9e5c1162471680c1516`. [Verificação](evidencias-0.4.0/assinatura-0.4.0.txt).
- Release sem depuração, backup desativado e Activity de restrição não exportada. Não foi feita migração destrutiva.
- `zipalign -c -P 16 -v 4` aprovado. As oito bibliotecas nativas dos quatro ABIs têm segmentos LOAD com alinhamento `0x4000`. Isso é verificação estrutural de 16 KiB, não execução em dispositivo. [ZIP](evidencias-0.4.0/alinhamento.txt), [ELF](evidencias-0.4.0/bibliotecas-nativas.txt).
- A chave de teste anterior foi preservada e fica fora das fontes. Não desinstalar para atualizar; outra chave impediria essa atualização.

Os avisos do lint referem-se a versões mais novas de dependências (8), espaço de armazenamento (3), uma palavra portuguesa reconhecida incorretamente como erro (1), JavaScript do catálogo WebView existente (1) e leitura do ícone base sem considerar sua variante monocromática API 33 (1). A WebView continua isolada, sem ponte JavaScript ao banco/monitor e sem renderizar os cards. Os recursos monocromáticos estão na variante API 33. Nenhum aviso foi ocultado por baseline.

## Limites de validação

**Nenhum teste físico foi executado nesta entrega.** O ADB iniciou e não encontrou aparelhos conectados; não há emulador instalado. O APK de instrumentação foi compilado, mas não executado. Sua execução limpa dados e deve usar somente uma instalação descartável de teste.

Continuam pendentes em celular: atualização real preservando dados, configuração de acessibilidade por fabricante, dez ciclos de monitor/retorno, reconhecimento e TTS locais, teclado/orientação reais, TalkBack, máscaras do launcher e catálogo/download em rede real. Há cobertura local para as regras e renderização, sem alegação de validação desses serviços no aparelho. Use o [roteiro de atualização e testes](atualizacao-0.4.0.md).

Não há login, amigos, ranking, tema escuro completo ou publicação em loja. O estudo funciona sem conta e sem monitor. Animações não determinam nota, avanço, bônus nem liberação de rede.
