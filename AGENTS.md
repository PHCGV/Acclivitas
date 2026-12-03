# Acclivitas · orientações para agentes

Estas orientações abrangem o repositório. Leia o pedido atual e este arquivo antes de editar. Use [DESIGN.md](DESIGN.md) para localizar contratos e documentação da frente em que vai trabalhar.

## Começar e delimitar a tarefa

1. Confira `git status --short` e `git branch --show-current`. Preserve alterações, exclusões e arquivos não rastreados que já estavam presentes. A branch encontrada não implica autorização para mudar de branch ou publicar.
2. Identifique a superfície solicitada: protótipo web, Android, iOS, conteúdo, bancada ou documentação. Leia as referências dessa frente na tabela abaixo.
3. Informe os arquivos ou diretórios que pretende alterar e a verificação pertinente. Confirme o comportamento no código antes de tratar um relato histórico como estado atual.
   Ao alterar um controle com ícone ambíguo, confira seu handler e o efeito no estado. O contrato dos atalhos da tela inicial está em `design/acclivitas/DESIGN.md`.
4. Implemente e verifique por partes. Ao concluir, relate mudanças, testes executados, artefatos e pendências reais, distinguindo simulação, execução local e validação em aparelho.

Pedidos e decisões explícitas mais recentes do usuário orientam o trabalho. Documentos históricos explicam decisões anteriores. Se o código divergir da decisão atual, registre a divergência e resolva o escopo solicitado; não apresente a intenção documentada como funcionalidade já entregue.

## Onde buscar contexto

Para KMP, leia [kmp/README.md](kmp/README.md) e os contratos em `kmp/docs/`. Os apps originais estão em [legacy/](legacy/README.md); `kmp/androidApp/` e `kmp/iosApp/` pertencem ao KMP ativo. Documentos históricos usam os caminhos anteriores à movimentação de 03/12/2026.

| Ao trabalhar com | Leia primeiro |
| --- | --- |
| Interface, componentes, textos ou identidade | [Contrato visual atual](design/acclivitas/DESIGN.md); [direção Intermediária e inspirações](design/acclivitas/DIRECAO-INTERMEDIARIA.md) |
| Liva, avatar, poses, animação ou exportação | [Liva 2D/3D](design/acclivitas/motion/LIVA-2D-3D.md); `design/acclivitas/motion/catalog.json` |
| Fundamentos, exercícios ou novos idiomas | [Pedagogia](design/acclivitas/PEDAGOGIA.md); [escrita japonesa/coreana](design/acclivitas/ESCRITA-JAPONES-COREANO.md) |
| App Android, banco, saldo ou monitor | [README](README.md); `legacy/android/core/`; `legacy/android/app/`; [decisões técnicas](docs/decisions/) |
| Avaliação semântica ou modelos | [Bancada](bench/README.md); [cascata Android](tasks/llm-cascata-android.md); [avaliação por idioma](tasks/llm-quatro-idiomas.md) |
| App iOS | [Guia iOS](legacy/ios/README.md); `legacy/ios/Package.swift`; `legacy/ios/Acclivitas.xcodeproj/` |

## Trabalhar em conjunto

- Quando houver trabalho paralelo autorizado, divida por arquivos ou módulos independentes. Cada agente deve informar objetivo, caminhos sob sua responsabilidade, contratos afetados e critérios de conclusão antes de editar.
- Concentre mudanças em arquivos compartilhados num integrador: `StudyRules.kt`, `StudyRepository.kt`, `previews/tres-direcoes/app.js`, `styles.css`, catálogo da Liva, manifestos e fontes de conteúdo. Os demais agentes propõem o contrato e aguardam a integração desse arquivo.
- Leituras e testes independentes podem ocorrer em paralelo. Escritas no mesmo arquivo, exportações que atualizam o mesmo manifesto, geração de capturas na mesma pasta e empacotamento devem ocorrer em sequência.
- Releia o arquivo antes de aplicar uma edição depois de um repasse. Preserve alterações concorrentes; coordene sobreposições em vez de substituir o arquivo por uma cópia antiga.
- Entregue ao integrador: arquivos alterados, comportamento final, comandos e resultados, incompatibilidades e próximos passos. Use a tarefa existente em `tasks/` para registrar um repasse persistente, quando pertinente; não transforme planos pendentes em itens concluídos.
- Commits e publicações devem respeitar a autorização da tarefa. Inclua somente as alterações pertinentes; evite operações de limpeza ou restauração que apaguem trabalho de outras frentes.

### Colaboração Codex + Antigravity

- Para coordenação entre Codex e Antigravity, siga o [guia operacional de colaboração](tasks/colaboracao-antigravity.md).
- **Codex** responde por planejamento, arquitetura, contratos e revisão final; **Antigravity** responde por implementação, testes, correções e pela primeira revisão/auditoria Claude-Red em conversa separada e somente leitura.
- Mantém-se a regra de integrador único dos arquivos compartilhados: nas tarefas de código, **Antigravity** é o escritor designado. Instruções explícitas atuais do usuário prevalecem; em revisões somente leitura sem permissão de comandos, use apenas leitura de arquivos e evidências pré-capturadas pelo coordenador.

## Contratos que atravessam as frentes

- **Superfícies distintas:** validar o protótipo no navegador não valida o APK, o iOS, permissões reais ou desempenho físico. Alterar a prévia não sincroniza os apps automaticamente.
- **Domínio:** mantenha aprovação, elegibilidade, saldo, foco e concessão única de bônus no domínio/repositório. Componentes e animações apresentam o resultado; não decidem nem concedem minutos.
- **Interpretação:** correções gerais de equivalência pertencem ao modelo/pipeline compartilhado. Acrescentar uma resposta aceita a uma questão isolada não resolve uma falha de interpretação multilíngue.
- **Experimentos:** preserve IDs, versões, revisões humanas, proveniência, famílias e retratos. Treine e calibre somente nas partições autorizadas. Mantenha testes reservados fechados até os critérios do experimento permitirem abri-los.
- **Aprovação:** consulte os manifestos e as evidências por idioma antes de ativar pontuação complementar. Embutir um modelo no APK ou obter um diagnóstico positivo na bancada não equivale a aprovação para o aluno.
- **Dados:** mantenha migrações e leitura histórica compatíveis. Use bases isoladas nos testes. A instrumentação Android existente pode apagar dados no aparelho; confira o cenário e use uma instalação de teste autorizada.
- **Recursos locais:** mantenha pesos, bancos de trabalho, credenciais e chaves fora das fontes e dos pacotes públicos. `.tooling/` contém ambientes e artefatos locais; sua presença não é requisito universal de outra máquina.

## Verificar o que mudou

Execute a verificação correspondente ao escopo, a partir da raiz. Confira dependências e opções nos guias da frente antes de instalar ou executar ferramentas pesadas.

| Escopo | Comando ou referência |
| --- | --- |
| Protótipo principal | `node --test design/acclivitas/tests/tres-direcoes.cjs` |
| Liva | `node --test design/acclivitas/tests/liva-assets.cjs design/acclivitas/tests/liva-catalog.cjs design/acclivitas/tests/liva-motion.cjs design/acclivitas/tests/liva-variants.cjs` |
| Escrita e conteúdo asiático | `node --test design/acclivitas/tests/writing-learning.cjs design/acclivitas/tests/tres-direcoes-asian-data.cjs` |
| Conteúdo gerado de francês, italiano e alemão | `node tools/build-android-courses.cjs --check` |
| Regras e app Android | `./legacy/android/gradlew -p legacy/android :core:test :app:testDebugUnitTest` |
| Bancada | `PYTHONPATH=bench .tooling/bench-venv/bin/python -m pytest bench/tests -q` após preparar o ambiente de `bench/README.md` |
| iOS | Comandos e requisitos de plataforma em `legacy/ios/README.md` |
| Apenas documentação | Confira caminhos, links locais, comandos citados e `git diff --check` nos arquivos alterados |

Os testes de navegador exigem Playwright resolvível pelo Node e Chromium instalado. `ACCLIVITAS_TEST_BROWSER` permite indicar o executável; `NODE_PATH` pode apontar para uma instalação existente. Evite gravar caminhos pessoais nas fontes. Para uma mudança visual, confira também a tela real nos dois estilos, tema escuro, texto ampliado e redução de movimento, conforme o componente afetado.

Relatórios em `output/` e `bench/evidence/` valem para os artefatos e recortes registrados. Novas alterações precisam das verificações pertinentes; contagens antigas de testes não são evidência de uma nova execução. Documente bloqueios de ambiente e verificações não realizadas sem inventar resultados.
