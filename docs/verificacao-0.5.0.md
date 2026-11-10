# Verificação — Acclivitas 0.5.0

Data: 04/11/2026. Pacote `br.com.pausa`, versão `0.5.0`, código `5`, Room `5`.

## Resultado

**110 testes locais aprovados: 22 no core e 88 no aplicativo, sem falhas, erros ou ignorados.** A pasta de pacotes oficiais de referência do Anki foi fornecida, incluindo o teste opcional de compatibilidade. Lint release: **zero erros e 14 avisos**. APK release e APK de instrumentação compilados. [Log completo](evidencias-0.5.0/gradle-verificacao.txt), [testes por suíte](evidencias-0.5.0/testes.csv) e [lint](evidencias-0.5.0/lint-release.txt).

## Cobertura dos ajustes

| Área | Evidência automatizada |
|---|---|
| Bônus com saldo | Escolha explícita, cinco atividades e ≥4/5; sete sessões mantêm seis créditos; estudo livre não credita nem com saldo zero |
| Escolha antes de iniciar | Diálogo não cria tentativa antes da confirmação; escolha persistida em sessão; atalho legado também respeita a escolha e informa o motivo |
| Fala opcional | Sessão sem fala troca SPEAK por GAP; troca durante uma sessão conserva ID, respostas, progresso, cinco atividades e elegibilidade; nenhuma falha é nota |
| Botão e transcrição | Clique em Gravar frase aciona reconhecedor local simulado; idioma en-US; transcrição final aguarda Conferir resposta; permissão ausente e escolha de não falar trocam a tarefa |
| Reconhecimento local | Resultados parciais e callbacks antigos ignorados; indisponibilidade/modelo ausente não enviam resposta nem baixam modelo; sem reconhecedor remoto |
| Inglês flexível | I am / I'm / I’m; pontuação simples; alternativa explícita thanks; rejeição de negação e ambiguidade; pontuação numérica e variantes de outros idiomas preservadas |
| Sugestões | Apenas IDs reconhecidos presentes na lista instalada; exclusão de clones e aplicativos sem correspondência |
| Aparência e som | Tema/som persistem após troca de modo e reset da demonstração; tema escuro acessível pela engrenagem; sons desligados com silêncio/vibração, DND ou volume zero |
| Contraste | Pares de texto de ambos os temas ≥4,5:1: conteúdo, botão principal, texto azul sobre superfície/cartão, texto secundário e feedback de acerto/erro. Azul #2074BA sobre #F0F7FC ≈4,55:1; branco sobre azul ≈4,92:1 |
| Trilha | Unidades começam recolhidas, ampliam/recolhem por escolha e mantêm a próxima atividade; identificação da unidade atual |
| Resultado | Respostas/explicações ausentes no resumo; botão revela cinco respostas; última correção precede a conclusão |
| Atualização | Esquemas reais Room 1/2/3/4→5; v4 mantém nome/avatar/preferências e elegibilidade antiga sem bônus retroativo; seleção, saldos, foco, decks, variantes, snapshots e retorno preservados |
| Regressão | Curso, revisão espaçada, importação Anki/mídias, isolamento entre modos, foco, retorno único, acesso manual e texto 200% |

`VoiceUiTest` verifica a ligação da interface com a API por simulação Robolectric. Não é evidência de captação acústica real. Os efeitos são arquivos PCM locais autorais; os testes verificam a política de reprodução, não a audibilidade em um fabricante específico.

## Interface renderizada

[Galeria de telas nativas](evidencias-0.5.0/telas/index.html): painel claro/escuro, escolha de sessão, fala substituída, unidades recolhidas/ampliadas, questão/correções, resultado compacto/expandido, perfil, restrição, importação e texto ampliado. São desenhos reais da árvore de views Android em Compose/Robolectric, em 411×891 e 360×800; algumas telas mostram apenas a posição de rolagem. O diálogo é capturado pela sua própria janela. Não são capturas de um telefone.

As mãos internas continuam sem faixa. O azul institucional permanece no cartão de saldo; o escuro usa superfícies próprias e azul claro para ações. O catálogo AnkiWeb é conteúdo externo e pode manter as cores do site.

## APK e distribuição

- [APK release](../artifacts/acclivitas-0.5.0-release.apk): mínimo API 29, alvo API 36, nome Acclivitas e depuração desabilitada. [Metadados](evidencias-0.5.0/apk-metadata.txt), [manifesto](evidencias-0.5.0/manifest.xml).
- Assinatura v2 válida com um assinante. Certificado igual ao APK 0.4.0: `efe1e98aff120a3c31f8beab838534c7fb5520c4e479d9e5c1162471680c1516`. [Verificação](evidencias-0.5.0/assinatura-0.5.0.txt), [comparação anterior](evidencias-0.5.0/assinatura-0.4.0.txt).
- `zipalign -c -P 16 -v 4` aprovado; oito bibliotecas nativas com alinhamento LOAD ≥16 KiB. [ZIP](evidencias-0.5.0/alinhamento.txt), [ELF](evidencias-0.5.0/bibliotecas-nativas.txt). Isso é validação estrutural, não execução em aparelho 16 KiB.
- [Fontes](../artifacts/acclivitas-0.5.0-codigo-fonte.zip) com código, testes, esquemas, desenhos, sons/script e documentação. Sem chave, caches, dados locais, credenciais ou caminhos da SDK. [Checksums](../artifacts/SHA256SUMS-0.5.0).

## Proveniência das sugestões

Os IDs correspondem às páginas oficiais de distribuição: [Instagram](https://play.google.com/store/apps/details?id=com.instagram.android), [TikTok](https://play.google.com/store/apps/details?id=com.zhiliaoapp.musically), [Facebook](https://play.google.com/store/apps/details?id=com.facebook.katana), [X](https://play.google.com/store/apps/details?id=com.twitter.android), [YouTube](https://play.google.com/store/apps/details?id=com.google.android.youtube), [Snapchat](https://play.google.com/store/apps/details?id=com.snapchat.android), [Reddit](https://play.google.com/store/apps/details?id=com.reddit.frontpage) e [Pinterest](https://play.google.com/store/apps/details?id=com.pinterest). Nenhum logo foi copiado para os recursos do projeto: o ícone é lido do pacote instalado pelo PackageManager. Variantes de pacote, versões Lite e clones continuam na seleção manual quando disponíveis.

## Limites e próxima etapa

Não há aparelho ou emulador conectado. Permanecem pendentes atualização real, áudio/microfone/TTS, máscaras do launcher, TalkBack, comportamento do serviço e rede por fabricante. Use o [roteiro de testes no celular](atualizacao-0.5.0.md); nenhum desses itens foi marcado como homologado.

A LLM local está **planejada como prioridade P1**, sem runtime/modelo neste APK. Contrações e a alternativa informal deste exemplo já funcionam deterministicamente. Paráfrases e gírias contextuais exigem conjunto pedagógico, avaliação de falsos positivos e medições de dispositivo antes da implementação. [Prioridade e critérios](evolucoes.md), [decisão técnica](decisions/003-escolha-de-saldo-e-variantes.md).
