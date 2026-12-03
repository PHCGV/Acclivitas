# Planejamento KMP · E3 — controle real e E4 — conteúdo e pedagogia

Data: **28/11/2026** · branch de referência: `refactor/kmp`.

> Atualização de execução: [plano E3–E10 com agente GPT único](kmp-proximas-etapas-gpt.md). Por decisão atual do usuário, E4 pode avançar no host antes do gate físico E3; implementação/testes/autorrevisão pelo GPT substituem o fluxo Antigravity deste documento. Aceite físico continua obrigatório para concluir E3 e a migração.

**Estado: planejamento para implementação; nenhuma tarefa nova deste documento foi executada.** Este plano detalha E3/E4 do [plano de migração](kmp-migration.md), preservando seus gates. O [checklist geral](kmp-todo.md) continua sendo o índice das demais etapas.

## 1. Objetivo e ponto de partida

E3 deve transformar o controle simulado em integração nativa verificável, mantendo estudo, concessão de bônus e consumo sob autoridade do domínio/repositório. E4 deve transportar o conteúdo e a pedagogia existentes para uma jornada compartilhada, com identidade visual fiel ao HTML e progresso persistente.

| Superfície | Presente no código consultado | Falta implementar ou comprovar |
| --- | --- | --- |
| Domínio | Regras de estudo/saldo/foco; `core/monitor` com intervalos, cursor e rastreador monotônico. | Integração durável do consumo e representação dos eventos próprios da Apple. |
| Persistência | Room KMP v2, sessão com snapshot dos itens, rascunhos, conclusão e bônus únicos. | Política real isolada, epoch/cursor duráveis, permissões de retorno e reconciliação nativa. |
| Autorização | Porta `ScreenTimeGateway`, distinguindo `Simulated` e `Native`. | Adapters nativos e apresentação de capacidade real observada. |
| Interface | Principais telas Compose alinhadas ao HTML; preferências de tema e Liva 2D/3D. | Estados reais de autorização/consumo e currículo além da amostra. |
| Conteúdo | Uma amostra sintética EN A1 e revisão dos mesmos cinco itens. | Catálogo completo, preparação por conceito, trilhas, escrita JA/KO e revisão do catálogo real. |
| Apple | Entrypoint Compose e grafo de processo em fonte. | Build, testes Kotlin/Native, extensões, assinatura e prova em iPhone. |

A última evidência da fatia visual registra **147 execuções aprovadas no host**, sem validação física: [relatório](../kmp/docs/TEST_REPORT.md). Esse número é histórico de referência, não uma execução realizada ao escrever este plano. Existem duas pendências conhecidas: contador de revisões Demo baseado na data fixa do ciclo e um timeout isolado no teste de recuperação de rascunho, com causa não confirmada.

O usuário informou que possui iPhone, mas **não dispõe de Mac**. Não se presume acesso a uma máquina remota. A implementação/testagem local Android e os contratos Apple podem avançar; build e aceite físico iOS permanecem dependências externas.

## 2. Escopo, fontes e limites

- **E3:** autorização, seleção nativa, consumo persistente, foco, restrição, retorno autorizado e comportamento com a interface encerrada.
- **E4:** inglês, espanhol, francês, italiano e alemão A1–B2; japonês/coreano conforme o repertório realmente existente; preparação, fundamentos, trilha, lições, checkpoints, produção autoavaliada e revisão.
- **Dependências posteriores:** 17 animações completas da Liva e qualificação integral de acessibilidade pertencem a E5; Anki e serviços de voz/mídia pertencem a E6; avaliação complementar a E7; importação dos bancos dos apps antigos a E8; publicação a E10.
- Preservar os apps e fontes originais. Correções necessárias em autores/geradores precisam de lote próprio e regeneração dos derivados; não corrigir apenas JSON gerado ou um gabarito isolado para ocultar problema de interpretação.

Referências locais de implementação:

| Frente | Referência |
| --- | --- |
| Contratos E3 | [E3-CONTROL.md](../kmp/docs/E3-CONTROL.md), [porta atual](../kmp/shared/src/commonMain/kotlin/br/com/acclivitas/prototype/shared/monitor/ScreenTimeGateway.kt), [regras observadas](../kmp/core/src/commonMain/kotlin/br/com/pausa/core/monitor/ObservedUsageRules.kt). |
| Persistência e domínio | [StudyRepository](../kmp/shared/src/commonMain/kotlin/br/com/acclivitas/prototype/shared/data/StudyRepository.kt), [modelos](../kmp/shared/src/commonMain/kotlin/br/com/acclivitas/prototype/shared/data/StudyModels.kt), [Room v2](../kmp/shared/src/commonMain/kotlin/br/com/acclivitas/prototype/shared/data/db/AcclivitasDatabase.kt), [StudyRules](../kmp/core/src/commonMain/kotlin/br/com/pausa/core/StudyRules.kt). |
| Referência Android | [serviço existente](../legacy/android/app/src/main/java/br/com/pausa/monitor/PausaAccessibilityService.kt), `android/app/`. Usar como referência de comportamento, sem copiar automaticamente suas decisões históricas divergentes do contrato KMP. |
| Referência iOS | [guia](../legacy/ios/README.md), [runtime](../legacy/ios/ScreenTime/ScreenTimeRuntime.swift), [extensão atual](../legacy/ios/Extensions/Monitor/ActivityMonitor.swift). A extensão antiga abre `StudyStore`; isso diverge da arquitetura KMP de extensão pequena e **não deve ser transportado literalmente**. |
| Interface e ensino | [contrato visual](../design/acclivitas/DESIGN.md), [pedagogia](../design/acclivitas/PEDAGOGIA.md), [escrita JA/KO](../design/acclivitas/ESCRITA-JAPONES-COREANO.md), [paridade Compose](../kmp/docs/UI-HTML-PARITY.md). |
| Conteúdo e geração | `design/acclivitas/content/`, [gerador FR/IT/DE](../tools/build-android-courses.cjs), [exportador de prévia](../tools/build-preview-course.cjs), `tools/generate-english-course.py`, `tools/generate-spanish-course.py`, `android/app/src/main/assets/course/`. |

## 3. Ordem e gates

```text
P0 — baseline e pendências de diagnóstico
  └─ E3-01 — contratos por plataforma e provas de viabilidade
      ├─ E3-02..06 — composição, persistência e jornada Android
      └─ E3-07..09 — host Apple, tokens, transporte e extensões [requer Mac]
          └─ E3-10 — aceite físico Android + iPhone
              └─ GATE E3 APROVADO
                  └─ E4-02..11 — catálogo executável, pedagogia e expansão
                      └─ E4-12 — aceite do conteúdo integrado

E4-01 — inventário, contratos e fixtures de referência pode avançar antes do gate.
```

**Não expandir o catálogo integral no aplicativo antes do aceite físico E3 nas duas plataformas.** Sem Mac ou aparelho Android de teste, registrar o recorte realmente aprovado e manter E3 global pendente. Inventário, especificação, análise de fontes e fixtures isoladas de E4 podem ser preparados enquanto isso; não equivalem a ativar os cursos.

As dependências internas de E3 são conferidas por plataforma: contratos comuns e prova Android aprovados permitem avançar a integração Android enquanto a prova Apple aguarda Mac. Isso não aprova a parte Apple de E3-01 nem libera o gate global de E4.

Se uma limitação nativa tornar inviável um comportamento exigido, o resultado da prova deve registrar a divergência e uma alternativa concreta. Mudança de regra de produto deve voltar ao usuário com evidência; não declarar paridade por meio de simulação.

## 4. Contratos técnicos propostos para E3

Os nomes de novos tipos, tabelas e arquivos abaixo são propostas. A primeira fatia deve estabilizar suas interfaces antes de implementar consumidores.

### 4.1 Backend, modo e autorização

- Separar **backend** (simulado, Android nativo, Apple nativo) de **modo de orçamento** (Normal/Demonstração). Selecionar Normal ou salvar intenção de ativar não concede permissão do sistema.
- Usar composição real explícita, com banco e identificadores de teste próprios. Preservar o banco simulado e os apps originais; não copiar seus saldos, seleções ou autorizações para o backend real.
- Evoluir o read model de capacidade sem tratar `CONNECTED` como uma permissão de retorno. Os estados atuais dependem de conexão de serviço no Android; no Apple é necessário representar autorização e capacidade de agenda/restrição sem inventar uma conexão de serviço equivalente.
- Não mostrar medição exata quando só houver estado agregado ou incompleto. O estudo continua acessível quando o monitor estiver indisponível, pausado ou revogado.

### 4.2 Consumo Android e transação

- Usar relógio monotônico e fonte confiável de foreground, com tela interativa/desbloqueada e política atual. `elapsedRealtime()` inclui suspensão: verificar a tela separadamente, conforme [SystemClock](https://developer.android.com/reference/android/os/SystemClock).
- Persistir epoch crescente, revisão de política, perfil, geração, sequência e watermark. Desconto e avanço do cursor devem ocorrer **na mesma transação Room**; falha mantém ambos anteriores.
- Manter as regras existentes de duplicata, sobreposição, sequência contígua e contexto. Gap desconhecido, reinício, revogação ou reconexão descartam a referência; não converter silêncio em uso cobrado. Definir recuperação após rejeição e overflow sem reutilizar epoch.
- Uma fila serial organiza a observação; a transação protege também múltiplas instâncias/conexões. Nenhuma dependência de uma Activity para persistir consumo.
- Serviço e Activity reutilizam o grafo do processo. Quando houver outra instância de repositório, publicar/reconciliar snapshots explicitamente; não depender de invalidação automática entre instâncias para a correção do orçamento.
- Um heartbeat não pode transformar um pacote antigo em observação atual sem evidência confiável. A prova deve cobrir uso estático do app, alternância de janelas, bloqueio e perda de eventos, coletando apenas os metadados necessários.

### 4.3 Apple: eventos próprios e extensões pequenas

A seleção Apple contém **tokens opacos**, invalidados pela revogação. Não os converter em nomes de pacote Android: [FamilyActivitySelection](https://developer.apple.com/documentation/familycontrols/familyactivityselection). O monitor usa eventos de atividade/limiares, com tratamento próprio de histórico: [DeviceActivityEvent](https://developer.apple.com/documentation/deviceactivity/deviceactivityevent).

Proposta de arquitetura:

1. O app principal mantém o repositório de estudo e é a única autoridade de bônus. Ele publica uma política mínima versionada no App Group: revisão, identidade de monitor, perfil/geração/período, limites autorizados, foco, validade e referência à seleção nativa.
2. Extensões Swift pequenas aplicam restrições dessa política e publicam eventos identificáveis. Não vinculam Compose nem o banco Room completo, não corrigem respostas e não concedem minutos.
3. Transporte por snapshots e eventos com escrita atômica, coordenação entre processos, limites de tamanho e recuperação após interrupção. O consumo dos eventos pelo app deve ser idempotente e confirmado após commit; crash entre commit e confirmação não duplica desconto.
4. Definir uma observação Apple própria, por exemplo limiar cumulativo identificado por monitor/período/revisão. Não fabricar intervalos `ObservedUsageInterval` a partir do horário de chegada de callbacks nem atribuir callbacks antigos ao dia atual.
5. Reconciliar eventos pendentes antes de conceder/liberar acesso e publicar a nova política. A extensão deve conseguir restringir com o app principal encerrado usando somente estado previamente autorizado. Duplicatas, ordem de callbacks, troca de fuso/dia, bônus e rearme de agendas precisam de prova física.

A prova E3-01 também precisa resolver a virada de dia com o app encerrado: política recorrente ou por períodos previamente autorizados, identificadores que desambiguem callbacks e reconciliação da fronteira de calendário antes de novos comandos no Room. A extensão não inventa bônus nem abre o banco para renovar orçamento. Simplesmente expirar o snapshot e deixar de restringir no dia seguinte não atende ao gate; se não houver solução comprovada, a integração Apple permanece pendente.

A escolha de armazenamento/locking e a tradução de limiares para o orçamento são decisões da prova inicial, com testes de concorrência. Precisão temporal, tratamento de atividade anterior e disponibilidade dos símbolos devem ser medidos no SDK/OS de destino. Não presumir que a demonstração de 60 s/+30 s funciona nativamente na Apple; se não for suportada, mantê-la explicitamente simulada e validar o modo Normal.

### 4.4 Restrição e retorno

- Separar concessão de bônus, autorização de retorno e efeito externo. O `ReturnOutcome` atual é simulado; não transformá-lo em autorização real trocando um booleano.
- Criar permissão de retorno própria, vinculada a sessão, backend, origem nativa, geração/revisão, validade e identificador de uso único. Revalidar saldo, seleção, foco e autorização imediatamente antes do efeito nativo.
- Adotar tentativa de lançamento **no máximo uma vez** por permissão: consumir a reivindicação antes do efeito externo e registrar resultado/falha. Crash ou abertura negada não permite reconceder bônus nem repetir automaticamente o lançamento; não há transação única entre Room e o sistema operacional.
- Na Apple, liberar uma restrição não comprova abertura do app selecionado. Validar a capacidade de abrir o app principal via shield e oferecer orientação manual quando necessário; conferir disponibilidade de [ShieldActionResponse](https://developer.apple.com/documentation/managedsettings/shieldactionresponse).
- No Android, validar a restrição e o lançamento sob as [regras de início de Activity em segundo plano](https://developer.android.com/guide/components/activities/secure-bal). Registrar indisponibilidade e alternativa explícita; não prometer bloqueio inviolável ou contornar revogação voluntária.

## 5. Backlog E3

Tamanhos indicativos: **P** pequeno, **M** médio. Cada lote de implementação deve ser reduzido se ultrapassar aproximadamente cinco arquivos ou misturar subsistemas independentes. Caminhos novos devem ser criados somente na fatia correspondente. Checkboxes representam trabalho futuro.

### P0 — Baseline reproduzível e triagem (P)

- **Dependências/caminhos:** nenhuma; `tasks/`, `kmp/docs/`, testes afetados de `kmp/androidApp/`.
- [ ] Capturar status, HEAD, hashes e bases de teste isoladas; reexecutar a baseline KMP e registrar o ambiente efetivamente disponível.
- [ ] Manter diagnóstico do timeout de rascunho; investigar com sincronização/eventos controlados, sem aumentar timeout ou retirar asserções para obter aprovação. Se não reproduzido, registrar risco e parecer sem afirmar correção.
- **Verificação/saída:** baseline aprovada ou falhas classificadas com reprodução e bloqueadores explícitos. Contagem histórica não substitui essa execução.

### E3-01 — Contratos e viabilidade nativa (M por plataforma)

- **Dependência/caminhos:** P0; `kmp/core/.../monitor/`, `kmp/shared/.../monitor/`, `kmp/docs/`; prova Apple no host `kmp/iosApp/` quando houver Mac.
- [ ] Definir backend, capacidades, seleção nativa, observação Android/Apple e permissão de retorno com fixtures de autorização/erro.
- [ ] Provar fontes de foreground Android e viabilidade Apple: seleção, agenda, limiar, shield, efeito de bônus/rearme e app principal encerrado; registrar precisão e limites reais. Sem Mac, a prova Apple permanece bloqueada.
- **Verificação/saída:** contratos revisados e evidência por plataforma. Falhas de capacidade impedem fechar E3; não reescrever o núcleo para simular êxito.

### E3-02 — Composição real isolada (M)

- **Dependência/caminhos:** E3-01; `PrototypeGraph`, factories de banco e entrypoints Android/iOS em `kmp/`.
- [ ] Criar composição de teste nativa com banco próprio, backend explícito e recuperação de inicialização; definir identidades sem substituir apps instalados.
- [ ] Comprovar que alternar artefatos/backends não transfere saldo, política ou autorização da simulação; sessões continuam vinculadas à sua composição.
- **Verificação/saída:** testes de factories/isolamento e build do alvo disponível; APK real não apresenta estado simulado como autorização.

### E3-03 — Gateway e seleção Android (M; dividir gateway e picker)

- **Dependência/caminhos:** E3-01/02; `shared/src/androidMain/`, `androidApp/src/main/`, UI de Redes.
- [ ] Implementar autorização observada e distinguir desativado, habilitado sem conexão, conectado e indisponível. Abrir configurações pode falhar e não ativa o controle.
- [ ] Listar apps selecionáveis conforme visibilidade permitida pelo Android, com nome/ícone e exclusão do protótipo e componentes essenciais. Não usar pacotes fictícios nem solicitar visibilidade ampla por padrão sem necessidade demonstrada.
- **Verificação/saída:** fixtures/Robolectric para estados, seleção persistida e falha de abertura; autorização e conexão reais verificadas em aparelho na E3-10. Referência: [AccessibilityService](https://developer.android.com/reference/android/accessibilityservice/AccessibilityService).

### E3-04 — Ledger de consumo durável (M por migração/comando)

- **Dependência/caminhos:** E3-01/02; `shared/.../data/db/`, repositório de consumo, testes JVM.
- [ ] Adicionar migração aditiva a partir de v2 para política/epochs/cursor; reservar a próxima versão livre na implementação, preservando toda a cadeia v1→v2→nova e os dados históricos.
- [ ] Aplicar consumo e cursor atomicamente; persistir recuperação de reconexão, revisão/geração e rejeições sem avanço indevido. Nenhum fallback destrutivo.
- **Verificação/saída:** SQLite real temporário, duas instâncias concorrentes, duplicatas, rollback, reabertura, evento atrasado, mudança de período e overflow; orçamento e cursor permanecem consistentes.

### E3-05 — Serviço Android sem Activity (M)

- **Dependência/caminhos:** E3-03/04; adapter Android, serviço/manifesto e testes de integração.
- [ ] Conectar observações reais ao rastreador e ao comando transacional; atualizar contexto quando seleção, foco, modo, geração ou autorização mudarem.
- [ ] Tratar tela apagada/bloqueada, reconnect, reinício e ausência de foreground confiável; não capturar texto de telas ou conteúdo de notificações.
- **Verificação/saída:** testes de eventos/relógio e ciclo de vida, seguidos de prova física de consumo sem a tela do Acclivitas aberta; consumo desconhecido não é cobrado.

### E3-06 — Restrição e retorno Android (M por restrição/retorno)

- **Dependência/caminhos:** E3-04/05; domínio/repositório de retorno, `androidApp/` e UI de estudo/Redes.
- [ ] Implementar bloqueio por saldo/foco, estados de autorização perdida e recuperação quando a Activity de restrição não puder abrir.
- [ ] Conectar sessão elegível à permissão de retorno única; validar origem e política no efeito final, sem lançar por simples renderização de tela.
- **Verificação/saída:** 3/5 sem bônus, 4/5 com bônus único, foco prevalecendo, duplo toque/callback, crash antes/depois da reivindicação, revogação entre claim e efeito, falha de lançamento sem reconcessão.

### E3-07 — Host Apple compilado e autorização (M por lote; requer Mac)

- **Dependência/caminhos:** E3-01/02; `kmp/iosApp/`, `shared/src/iosMain/`.
- [ ] Compilar framework/host, verificar símbolos Swift exportados, recursos Compose e testes nativos de calendário/Unicode; depois configurar capacidades e seleção individual voluntária.
- [ ] Usar identificadores e App Group exclusivos do protótipo. Configuração local de equipe/assinatura fica fora das fontes; distinguir desenvolvimento de autorização para distribuição.
- **Verificação/saída:** build/typecheck no Xcode, seleção por tokens e revogação em iPhone. Para distribuir, o titular solicita Family Controls para o app e cada extensão: [procedimento Apple](https://developer.apple.com/documentation/familycontrols/requesting-the-family-controls-entitlement).

### E3-08 — Transporte Apple e reconciliação (M por protocolo/consumidor)

- **Dependência/caminhos:** contratos E3-01, persistência E3-04 e host E3-07; bridge Swift, App Group e consumidor `shared`.
- [ ] Implementar política mínima e fila de eventos com schema/revisão/monitor/período, validação de origem e escrita atômica. Tokens continuam sob responsabilidade nativa.
- [ ] Consumir limiares idempotentes em transação, rejeitando eventos de geração/revisão/período antigo. Definir leitura pendente antes de grant/retorno, confirmação, limpeza e falha por armazenamento cheio sem perder eventos silenciosamente.
- **Verificação/saída:** testes Swift de transporte e JVM/Kotlin da reconciliação, concorrência de produtores/consumidor, crash commit→ack e callbacks fora de ordem. Apenas parse Swift no Linux não aprova esta fatia.

### E3-09 — Extensões Apple e política efetiva (três lotes M)

- **Dependência/caminhos:** E3-07/08; novos targets Swift no projeto `kmp/iosApp/`, um lote por Monitor, Shield Configuration e Shield Action; integrador único do projeto Xcode.
- [ ] Monitor aplica restrições derivadas da política válida e publica limiares; Configuration apresenta o estado; Action solicita abertura/continuação suportada pelo OS. Nenhuma extensão abre Room/Compose ou concede bônus.
- [ ] Validar limites de memória, agenda, horário noturno, mudança de dia/fuso, tokens revogados e fallback quando não for possível abrir o app principal/origem.
- **Verificação/saída:** todos os targets compilados/assinados e jornada física registrada. Não criar extensões vazias e marcá-las como integração entregue enquanto o Mac estiver indisponível.

### E3-10 — Aceite físico e liberação do gate (M por plataforma)

- **Dependência/caminhos:** E3-06 e E3-09; testes instrumentados/roteiros e `output/` por build/plataforma.
- [ ] Executar a matriz abaixo em apps/bases de teste autorizados e isolados, comprovando restrição→estudo→bônus→acesso→novo esgotamento, com foco e revogação.
- [ ] Registrar versão/assinatura/build, aparelho/OS, evidências, defeitos e diferenças aprovadas; revisão independente e aprovação final do Codex para o recorte.
- **Verificação/saída:** E3 só é concluída com Android **e** iPhone aprovados. A instrumentação Android antiga pode apagar dados: não executá-la contra instalação ou base pessoal. Este plano não autoriza instalação/publicação agora.

### Matriz mínima de E3

| Cenário | Resultado exigido | Nível de prova |
| --- | --- | --- |
| Permissão negada, habilitada sem capacidade efetiva, revogada | Estado observado correto; estudo acessível; sem autoridade nativa inferida. | Host + cada aparelho. |
| Dois apps selecionados e um não selecionado | Só a seleção participa do orçamento/restrição; política agregada comprovada. | Cada aparelho. |
| Tela bloqueada, foco, pausa, ausência de observação confiável | Sem débito indevido; foco não é liberado por bônus. | Regras + aparelho. |
| 3/5, 4/5, 5/5, só estudar, autoavaliação e teto | Concessão conforme contrato compartilhado; uma vez; sem exigir monitor ativo para estudar/ganhar bônus elegível. | JVM/Android host + jornada física. |
| Interface encerrada, desconexão e reinício | Política mantida/recuperada conforme capacidade real, sem cobrar lacunas. Diferenciar encerramento da UI de force-stop do OS; documentar recuperação necessária. | Cada aparelho. |
| Duplicatas, eventos antigos, concorrência e crash | Sem consumo duplicado, cursor incoerente, saldo negativo ou retorno repetido. | SQLite/transportes + aparelho. |
| Meia-noite, relógio retrocedido, fuso e foco atravessando dia | Só avançar período válido; rejeitar callbacks de período antigo; Demo não ganha renovação diária implícita. | Calendário/fixtures + aparelho. |
| Restrição ou abertura negada pelo OS | Resultado explícito e alternativa utilizável; nenhuma reconcessão/abertura automática repetida. | Cada aparelho/versão suportada. |

## 6. Arquitetura e critérios pedagógicos de E4

### Catálogo e versões

- Transportar dados para um formato compartilhado versionado, sem executar JavaScript/WebView no app. Usar manifestos e arquivos imutáveis carregados por unidade, evitando decodificar todos os cursos na abertura.
- Preservar IDs de curso, nível, unidade, etapa, questão, fontes, autoria, licença e estado de revisão. O gerador de FR/IT/DE não é o mesmo fluxo de EN/ES; JA/KO e preparação têm fontes próprias. Auditar a cadeia antes de escolher entrada canônica.
- Ampliar o catálogo atual (`findEntry`) para leitura de idiomas/níveis/trilhas e busca compatível por versão. `StudyLanguage`/`StudyCourse` hoje não incluem JA/KO; eliminar fallback silencioso para inglês em códigos não suportados. Preservar leitura do curso inglês legado sem promovê-lo à trilha principal.
- Manter snapshots e sessões antigas da amostra. Atualização de conteúdo não troca perguntas de uma sessão ativa, perde rascunho, refaz conclusão nem reconcede bônus. Campos novos serializados precisam de defaults/leitor compatível e teste de reabertura.
- Persistir preparação separada de respostas avaliadas, com chaves de perfil, idioma, nível, currículo/versão e etapa. Migrações E4 seguem a versão realmente entregue em E3; não reservar v3 simultaneamente em dois lotes.
- Conferir pré-requisitos no domínio/repositório ao iniciar a etapa e persistir avanço conforme a conclusão exigida pela fonte, inclusive checkpoint de unidade. Um botão habilitado ou uma animação não desbloqueia curso nem concede progresso.

### Ensinar, praticar e avaliar

- Ensinar significado, uso e restrições reais da tarefa, conforme [Pedagogia](../design/acclivitas/PEDAGOGIA.md). Preparação por conceito precede a avaliação; modelo e prática aparecem em telas separadas, com consulta pelo menu sem perder a resposta.
- Fundamentos/práticas guiadas têm estado próprio: erro permite nova tentativa e não cria resposta avaliada, nota, conclusão de lição ou bônus. Não chamar `submitAnswer` para registrar exploração de escrita. Compatibilizar a preparação das sessões E2 já existentes sem reabrir ou recontar suas tentativas.
- Lições/checkpoints conservam cinco itens únicos, critérios de aprovação/elegibilidade e último feedback confirmado antes do resultado. Checkpoints retomam conteúdos seguros de etapas anteriores, sem revelar o próprio gabarito como preparação.
- Produções abertas e flashcards autoavaliados ficam separados de progresso verificado e não concedem bônus. Não ativar avaliador semântico experimental como solução de E4.
- Preservar instrução/contexto, referência, variantes autorizadas, forma/registro e modo de resposta. Mudança de pessoa, negação, quantidade ou sentido não é equivalência livre. Correções gerais pertencem ao pipeline comum e às fixtures multilíngues.

### Voz, mídia e dependência de E6

E4 não entrega ASR/TTS nativo por si só. Inventariar `LISTEN`/`SPEAK` e aplicar somente alternativas escritas previstas e editorialmente válidas, identificando leitura/escrita sem alegar áudio ou pronúncia avaliados. Não fabricar transcrição `Spoken` nem conservar uma modalidade oral fictícia.

Se uma atividade obrigatória não tiver alternativa válida e impedir concluir a unidade, seu aceite funcional permanece pendente até a fatia necessária de E6. Não pular perguntas, exibir o gabarito no enunciado ou declarar paridade dos cinco formatos para fechar E4. Manifestos e relatório devem distinguir conteúdo transportado, modalidade disponível e atividade validada.

## 7. Backlog E4

### E4-01 — Inventário e mapa de proveniência (M; preparação permitida antes do gate)

- **Dependência/caminhos:** P0 e referências pedagógicas; `design/acclivitas/content/`, geradores `tools/`, catálogos originais somente leitura; saída em `output/` e documentação.
- [ ] Mapear sete idiomas, níveis realmente disponíveis, unidades, tipos, preparação, escrita e mídia; registrar fonte editável→gerador→derivado, IDs, hashes, licença e revisão por lote.
- [ ] Gerar fixtures pequenas autorizadas e matriz de lacunas/diferenças HTML/Android/iOS. Recontar o corpus atual: números de relatórios antigos não são inventário desta etapa.
- **Verificação/saída:** manifesto auditável sem alterar/ativar cursos no app; inconsistências e modalidades dependentes de E6 identificadas antes do porte.

### E4-02 — Formato e pacote compartilhado (M)

- **Dependências/caminhos:** gate E3 + E4-01; catálogo/loader `shared`, schemas/fixtures e recursos comuns.
- [ ] Definir manifesto versionado e DTOs de currículo, preparação, atividade e proveniência; exportação determinística sem execução de scripts no aplicativo.
- [ ] Empacotar uma unidade piloto real de inglês A1 com todos os metadados, usando arquivos por unidade e índice leve; conferir recursos no APK e bundle Apple.
- **Verificação/saída:** integridade, limites de leitura, IDs duplicados, recurso ausente, checksum divergente, schema inválido e consulta offline; sem substituir silenciosamente o catálogo anterior em caso de falha.

### E4-03 — Catálogo navegável e identificação de idiomas (M)

- **Dependência/caminhos:** E4-02; modelos `core`, catálogo `shared` e testes comuns.
- [ ] Acrescentar JA/KO e contratos de curso/nível/unidade/etapa oriundos do inventário; resolver versão e erro de idioma desconhecido explicitamente.
- [ ] Preservar identificadores antigos e evitar fallback para inglês ou associação de progresso de outro curso/idioma.
- **Verificação/saída:** fixtures de busca/listagem e serialização histórica; curso legado legível sem aparecer como substituto da trilha aprovada.

### E4-04 — Progresso e retomada de aprendizagem (M por esquema/fluxo)

- **Dependência/caminhos:** E4-02/03; Room, repositório de aprendizagem e testes JVM.
- [ ] Persistir seleção, etapa de preparação e pré-requisitos por perfil/idioma/nível/versão; manter conclusão, histórico, rascunhos e snapshots anteriores.
- [ ] Separar progresso guiado, declarado e verificado; atualização de pacote não altera tentativas em andamento nem fabrica conclusão ou bônus.
- [ ] Revalidar pré-requisitos e versão no comando de início; conclusão de unidade depende da etapa/checkpoint definido no currículo, não de inferência visual.
- **Verificação/saída:** migração da cadeia completa, crash/reabertura, duas instâncias, atualização de versão durante sessão e isolamento entre idiomas/perfis.

### E4-05 — Unidade vertical de inglês A1 (M por preparação/avaliação)

- **Dependência/caminhos:** E4-03/04; apresentação pedagógica, repositórios e telas compartilhadas.
- [ ] Entregar aprender→prática guiada→recuperação→cinco atividades→último feedback→resultado na unidade piloto, incluindo revisão da explicação pelo menu.
- [ ] Erro/repetição/consulta de preparação não contam como resposta ou conclusão; saída e retomada preservam etapa e rascunho. Sessão avaliada mantém elegibilidade congelada e revalidação transacional.
- **Verificação/saída:** jornada offline aprovada no host e nos alvos disponíveis; teste de tentativa reprovada, aprovação, só estudar e bônus único com monitor ativo/inativo.

### E4-06 — Tipos de resposta e correção compartilhada (M por família)

- **Dependência/caminhos:** E4-05 e matriz E4-01; projeção de atividade, regras comuns e fixtures de referência.
- [ ] Preservar cópia/repetição, lacuna e resposta curta; contexto e restrições visíveis; referência e variantes aprovadas conservadas. Revisar os adapters existentes de ausência de fala/escuta antes de aplicá-los ao catálogo completo.
- [ ] Cobrir Unicode/NFKC, acentos, números/unidades, partículas, espaços coreanos e marcas japonesas sem flexibilização genérica indevida; tornar modalidades indisponíveis explícitas.
- **Verificação/saída:** fixtures comparativas JS/Kotlin/Swift de casos autorizados, com divergências classificadas. Fonte lida ou saída estrutural válida não equivale a validação linguística.

### E4-07 — Trilhas e seleção de currículo no Compose (M por destino)

- **Dependência/caminhos:** E4-04/05; UI de Idiomas/Hoje/Perfil e read models.
- [ ] Renderizar trilha/unidades/etapas a partir do catálogo real, com andamento, pré-requisitos e consulta de concluídas; guarda também no handler, não apenas no estado visual do botão.
- [ ] Substituir dependências rígidas da amostra na jornada normal; manter leitura/restauração das sessões antigas e meta baseada em conclusão real. Navegar ou trocar tema/Liva não cria tentativa nem muda saldo.
- **Verificação/saída:** comparações com HTML nas duas variantes, claro/escuro, larguras pequenas, texto 200%, foco/semântica e fluxo com teclado; usar rótulos reais sem preencher cursos ausentes ficticiamente.

### E4-08 — Expansão EN/ES e FR/IT/DE (M por idioma/nível)

- **Dependências/caminhos:** E4-05/06/07; exportadores KMP propostos, recursos de conteúdo e fixtures por lote.
- [ ] Expandir primeiro EN/ES e depois FR/IT/DE, um lote verificável por idioma/nível, preservando versões/IDs e revisão editorial; não editar saídas Android à mão.
- [ ] Cobrir preparação própria, quatro lições e checkpoint onde essa estrutura estiver definida na fonte, pré-requisitos, produções e retorno à trilha. Confirmar contagens no manifesto de cada lote.
- **Verificação/saída:** schema/IDs/mídia e jornada por família de tarefa; amostra linguística humana registrada por idioma. Não apresentar revisão por amostra como certificação de todo o corpus ou proficiência A1–B2.

### E4-09 — Fundamentos de escrita japoneses e coreanos (M por grupo)

- **Dependência/caminhos:** E4-04/06/07; currículo guiado, progresso, fontes locais e componentes de escrita.
- [ ] Portar exploração→modelo→prática→recuperação, grupos de kana, jamo/blocos e palavras com significado, mantendo sequências e pré-requisitos da fonte. Leituras são curadas; romanização é apoio, não gabarito fonético.
- [ ] Preservar as versões `:writing-v1`/registros compatíveis e o progresso de cada grupo; mapear apenas práticas semanticamente equivalentes. Não importar `localStorage` automaticamente; não incluir reconhecimento de traços.
- **Verificação/saída:** erros sem nota/saldo, exploração sem resposta implícita, reabertura por grupo e isolamento JA/KO; cobertura de glifos/diacríticos e licenças Noto JP/KR no pacote das duas plataformas.

### E4-10 — Lições JA/KO e retirada de apoio (M por idioma/nível)

- **Dependência/caminhos:** E4-06/09; dados e fluxos compartilhados de currículo/produção.
- [ ] Integrar fundamentos às lições e checkpoints existentes; leitura/furigana somente quando presentes e validadas; respeitar retirada de apoio por nível.
- [ ] Portar produção aberta autoavaliada com releitura, sem nota automática nem bônus; não inventar níveis, kanji, pronúncia ou equivalências ausentes.
- **Verificação/saída:** jornada real nos dois idiomas, Unicode/fonte em Apple e Android, revisão linguística das fixtures e estado explícito de modalidades dependentes de E6.

### E4-11 — Revisões e progresso global reais (M)

- **Dependência/caminhos:** E4-04/06 e catálogo integrado; seleção de revisão, calendário/read model e UI.
- [ ] Substituir revisão fixa dos cinco itens da amostra por seleção versionada do catálogo/progresso, preservando regras existentes. Congelar seleção/ordem na sessão e revalidar contexto ao iniciar; retomada não sorteia perguntas novas.
- [ ] Usar a data local atual para pendências, sem renovar o orçamento Demo; tratar menos de cinco itens únicos e ausência de pendências sem duplicar itens para tornar sessão elegível. Revisão não conclui lição e produção declarada não vira progresso verificado.
- **Verificação/saída:** casos vencidos/inéditos, mudança de dia/fuso, Demo preservado, perfis isolados, retomada e concessão única; resolver/documentar UI-R3 com evidência nova.

### E4-12 — Aceite do currículo integrado (M por plataforma/idioma)

- **Dependência/caminhos:** E4-08/10/11 e modalidades necessárias de E6; testes/relatórios por build, idioma e nível.
- [ ] Validar catálogo empacotado offline, preparação antes da avaliação, checkpoint, produção, revisão e restauração; comparar com o comportamento HTML aprovado sem portar números simulados.
- [ ] Registrar cobertura estrutural, linguística e física separadamente; atividades sem modalidade válida ou defeitos de progressão bloqueiam o aceite funcional da trilha correspondente.
- **Verificação/saída:** manifesto por idioma, testes/capturas conferidos, revisão independente, aprovação final e matriz de paridade atualizada. Não concluir E4 por mera existência de JSONs.

## 8. Verificações e evidências previstas

Os comandos abaixo são roteiro de execução futura. Esta entrega documental não os executa. Usar JDK/SDK/cache configurados conforme [README KMP](../kmp/README.md); não fixar caminhos pessoais nas fontes.

### Linux/JVM/Android host

```bash
./kmp/gradlew -p kmp :core:jvmTest :core:testAndroidHostTest \
  :shared:jvmTest :shared:testAndroidHostTest \
  :androidApp:testDebugUnitTest :androidApp:assembleDebug
```

Acrescentar testes reais das novas migrações, comandos e adapters. `NO-SOURCE` não conta como teste. Executar instrumentação apenas depois de configurar alvo/base de teste isolados; definir a tarefa Gradle exata quando o target instrumentado existir. Nenhum comando que apague dados deve ser reaproveitado automaticamente dos apps originais.

### macOS/Xcode

```bash
./kmp/gradlew -p kmp :core:iosSimulatorArm64Test :shared:iosSimulatorArm64Test
xcodebuild -list -project kmp/iosApp/iosApp.xcodeproj
xcodebuild -project kmp/iosApp/iosApp.xcodeproj -scheme iosApp \
  -destination "platform=iOS Simulator,id=$IOS_SIMULATOR_UDID" \
  CODE_SIGNING_ALLOWED=NO build
```

`IOS_SIMULATOR_UDID` deve apontar a um simulador instalado. Esses comandos não aprovam o controle Screen Time em iPhone. Targets de teste/extensões e comandos de assinatura/aparelho serão definidos na fatia Apple com os recursos disponíveis; parse Swift no Linux não é substituto.

### Fontes de conteúdo

Se os respectivos autores/geradores forem alterados em lote próprio, conferir suas saídas com os checks existentes:

```bash
node tools/build-android-courses.cjs --check
node tools/build-preview-course.cjs --check
node --test design/acclivitas/tests/writing-learning.cjs
```

Os dois primeiros checks têm escopos específicos de exportação, não aprovam o catálogo KMP inteiro. Criar verificador KMP separado, com schema, IDs, referências, mídia, versões e proveniência. Antes de citar outras suítes antigas, confirmar que os arquivos ainda existem; testes de navegador exigem Playwright/Chromium preparados conforme o guia da frente. Não instalar ferramentas pesadas como efeito colateral de escrever este plano.

### Registro por fatia

Salvar em pasta própria de `output/`: baseline incluindo não rastreados, diff contra esse baseline, hashes de fontes/artefatos, comandos/exit codes, XMLs, capturas e roteiro físico. Associar observações a plataforma/OS/build. Registrar separadamente escrita de código, simulação, teste host, execução física e validação editorial.

## 9. Execução, revisão e checkpoints

- Codex coordena plano, contratos e revisão final; Antigravity é o escritor de código e faz a primeira revisão em conversa separada e somente leitura, conforme [guia operacional](colaboracao-antigravity.md). Este documento não dispara implementação, agentes paralelos, instalação ou publicação.
- Reservar integrador único para `StudyRules`, repositório, esquemas/manifestos, projeto Xcode e catálogo. Quando houver trabalho paralelo autorizado, dividir por módulos independentes; escritas em arquivos compartilhados e exportações ficam sequenciais.
- Após cada fatia: verificar, corrigir achados pelo mesmo ID de implementação e retestar o estado congelado. Alteração posterior em arquivo revisado exige nova conferência dos hashes afetados.
- **Checkpoint A:** contratos e isolamento aprovados (E3-01/02); risco Apple registrado antes de investir na integração completa.
- **Checkpoint B:** consumo/restrição Android aprovados no host (E3-03..06); não confundir com aceite físico.
- **Checkpoint C:** Apple e jornadas físicas aprovados (E3-07..10); liberar E4 executável somente aqui.
- **Checkpoint D:** unidade vertical real, versões e progresso aprovados (E4-02..07); depois expandir por idioma/nível.
- **Checkpoint E:** sete idiomas e modalidades efetivamente suportadas conferidos (E4-08..12), com pendências E5/E6+ explicitadas.

## 10. Dependências externas e decisões a registrar

| Dependência/risco | Encaminhamento concreto |
| --- | --- |
| Mac/Xcode indisponíveis | Manter Apple pendente; preparar contratos/fixtures e avançar Android. Não atribuir prazo de calendário ao gate antes de existir ambiente Apple acessível. |
| Aparelho Android de teste ainda não validado nesta etapa | Preparar build/base isolados; executar aceite somente quando houver aparelho autorizado. Emulador/host não substituem os cenários físicos. |
| Conta/capacidades Apple e distribuição | Conferir equipe, App Group, entitlement e provisionamento na E3-07; disponibilização por TestFlight exige preparação e aprovação próprias, sem publicação automática. |
| Diferenças de observação/retorno entre OS | Resolver na prova E3-01, com capacidade observada e comportamento de fallback; documentar mudanças de contrato necessárias antes de implementar a alternativa. |
| Migrações concorrentes E3/E4 | Sequenciar esquema e manter cadeia de migrações; testar interrupção, reabertura e dados anteriores. Nenhum número de versão é reservado por antecipação neste plano. |
| Corpus/fontes/geradores com versões diferentes | Inventário E4-01 e manifests por lote; não substituir conteúdo por aproximação nem copiar contagens históricas como cobertura atual. |
| Atividade oral sem alternativa válida | Associar à fatia necessária de E6 e manter aceite funcional da unidade pendente; não fabricar reconhecimento/pronúncia. |
| Revisão linguística incompleta | Preservar estado editorial e plano de revisão humana por idioma. Testes estruturais não certificam correção linguística ou aprendizagem. |
| Timeout anterior no teste de rascunho | Preservar evidência e diagnóstico no P0; não declarar correção sem reprodução/explicação e reteste apropriado. |

## 11. Checklist de fechamento

- [ ] **E3:** backend real isolado, autorização observada, consumo/limiar durável, foco, restrição e retorno único comprovados.
- [ ] **E3:** fluxo físico Android e iPhone aprovado, inclusive interface encerrada, revogação, reinício e troca de período; bloqueios de ambiente encerrados ou etapa explicitamente pendente.
- [ ] **E4:** inventário e pacotes rastreáveis; sessões/IDs históricos preservados; currículo e preparação persistentes por perfil/idioma/versão.
- [ ] **E4:** fundamentos e autoavaliação sem concessão, avaliação centralizada, revisão sem conclusão indevida e progressão testada.
- [ ] **E4:** línguas/níveis/modalidades discriminados, recursos offline e fontes conferidos, revisão humana e limites registrados.
- [ ] Revisão independente e Codex aprovam hashes/evidências; `kmp/docs/PARITY.md`, `TEST_REPORT.md`, `KNOWN_LIMITATIONS.md` e checklist geral atualizados com resultados reais.

**Primeiro lote de implementação sugerido:** P0 e contratos E3-01, seguidos da composição isolada E3-02. E4-01 pode ser preparado sem ativar novos cursos. Nenhuma dessas caixas é marcada como concluída por esta entrega de planejamento.
