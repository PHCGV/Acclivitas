# Currículo compartilhado e preparação

Implementação local da continuidade aprovada em 28/11/2026. [Plano e aceites](../../tasks/kmp-proximas-etapas-gpt.md). O avanço de conteúdo no host foi explicitamente autorizado antes do aceite físico E3.

## Dados e execução

`node tools/build-kmp-curriculum.cjs` exporta os cinco cursos Android completos e JA/KO das fontes da prévia. Nos IDs também existentes no HTML, prevalecem as revisões atuais de enunciados, equivalências e preparação da prévia. Os originais não são escritos pelo exportador. `--check` confronta os recursos publicados com uma nova geração.

O pacote contém 7 cursos, 504 unidades e 12.600 atividades. Isso descreve cobertura estrutural; não certifica cada tradução, nível ou atividade. A autoria, referências, licenças e estados editoriais são preservados; ausência de declaração editorial recebe `NOT_DECLARED_REQUIRES_REVIEW`, nunca aprovação presumida.

O manifesto permite navegar sem decodificar cursos inteiros. `PackagedCurriculumCatalog` mantém no máximo duas unidades em cache. O aplicativo executa Kotlin e lê JSON; JavaScript é ferramenta de autoria/exportação, sem WebView ou interpretação de código no runtime de conteúdo.

Versões de curso incorporam o hash das unidades exportadas. Cada preparação tem ainda um hash próprio, incluindo perguntas, opções e exemplos. Conteúdo novo não reaproveita recibos antigos sem compatibilidade demonstrada. A amostra E2 continua resolvível por seus IDs históricos, sem ser o caminho principal do aplicativo.

## Preparação e persistência

`GuidedLearningRepository` usa perfil, curso, versão, idioma, nível, plano e versão do plano na chave de progresso. Resposta errada não avança; comando repetido não avança duas vezes. Produções são autoavaliadas e não concedem pontos ou minutos. O repositório de estudo verifica a conclusão da preparação e o pré-requisito da lição na transação que cria a tentativa.

Room v4 acrescenta progresso/reflexões guiados, conclusões de currículo por versão, seleção de idioma/nível e snapshot da preparação na sessão. Migrações 1→2→3→4 são aditivas. Sessões anteriores continuam legíveis; a explicação nova não substitui o snapshot de uma sessão já criada.

Isso **não implementa a conversão E8 dos bancos históricos dos apps originais**. Os bancos do protótipo permanecem isolados dos dados instalados.

## Modalidades e revisão

As sessões do currículo usam inicialmente alternativas escritas explícitas. O snapshot retém `originalKind`; a resposta não é convertida em fala fictícia. Escuta com opções vira compreensão de leitura; fala usa a alternativa escrita do domínio existente. Atividade sem alternativa válida é recusada. Isso não comprova paridade oral nem valida pronúncia.

`Correto`, `Equivalente` e `Incorreto` derivam das referências/variantes autorizadas. Não há aprovação semântica por modelo. O apresentador separa instrução, passagem, pergunta e banco de palavras conforme o contrato HTML, preservando o item original.

A revisão usa conteúdo do nível/idioma selecionados e snapshots conhecidos compatíveis com a versão, com prioridade para vencidos e cinco IDs distintos. A seleção fica congelada na sessão retomada. O calendário exibido vem do relógio injetado, separado do período de orçamento Demo, que não é renovado por esse cálculo.

## Recursos e verificação

As sete bandeiras são vetores derivados diretamente dos SVGs aprovados por `python3 tools/build-kmp-flags.py`; `--check` confere os derivados. Os subconjuntos Noto JP/KR incluem os caracteres dos cursos e fundamentos completos, com OFL e hashes. `tools/build-kmp-cjk-fonts.py --font-source CAMINHO_TTC` permite regenerá-los com HarfBuzz; não é requisito para executar um checkout com os recursos já publicados.

Testes: `node kmp/tests/curriculum-export.cjs`, `:core:jvmTest`, `:shared:jvmTest` e `:androidApp:testDebugUnitTest`. `CurriculumJourneyUiTest` executa recursos reais empacotados, seleção JA/KO e a lição EN completa, incluindo preparação sem bônus, última correção e concessão única. Capturas são renderização Android no host, sem equivalência a validação física ou Apple.

Evidências desta continuidade ficam em `../../output/kmp-gpt-implementation-2026-11-28/`. Contagens finais devem ser lidas do relatório da última execução, não inferidas de registros históricos.

## Fechamento técnico C1–C8 · 01/12/2026

Loader verifica SHA-256 de unidade e fundamentos antes da decodificação/cache. Exportação mantém identidades/versões do curso e altera hashes dos planos JA/KO quando acrescenta auxílio de leitura já curado na fonte. `CurriculumApplication` e referências preservam metadados; `UnitApplicationRepository` salva texto/rubrica na tabela de reflexões existente, isolados de nota/saldo e versionados por hash/perfil. UI dispõe de erro recuperável e produção após lições/checkpoint. Aplicações de unidade existem na fonte apenas em EN/ES; produções guiadas B1/B2 existem nos sete idiomas.

Auditoria e revisão humana preparada: `tools/audit-kmp-catalog.cjs`, evidências em `output/kmp-catalogo-c1-c8-2026-12-01/`. 243 execuções finais por alvo, Node 4/4, APKs debug/nativeDebug; jornadas 7×4 e UI dos sete idiomas, com 56/33 práticas JA/KO. C7/C9 pendentes; ver TEST_REPORT, matriz C1 e checklist kmp-catalogo-todo. Não há aprovação humana por existir JSON, fonte bibliográfica ou teste automatizado.
