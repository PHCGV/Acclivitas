# Acclivitas · mapa de design e arquitetura

Desde 03/12/2026, a implementação ativa está em [`kmp/`](kmp/README.md), com módulos próprios de domínio, interface compartilhada e entradas Android/Apple. Os apps anteriores estão em [`legacy/`](legacy/README.md). As demais fontes de autoria e documentos conservam seus locais; referências históricas a `android/` e `ios/` antecedem essa movimentação.

Referência de entrada para desenvolvimento conjunto, atualizada em 26/11/2026. As regras de colaboração estão em [AGENTS.md](AGENTS.md). O contrato de aparência e experiência está em [design/acclivitas/DESIGN.md](design/acclivitas/DESIGN.md).

## Produto e separação de responsabilidades

O Acclivitas combina estudo de idiomas e controle voluntário de tempo em redes sociais. Estudo, progresso e saldo são conceitos separados. O estudo básico é local e acessível sem conta e sem ativar o monitor. Normal e Demonstração são modos de controle de tempo, separados da identidade pessoal e das preferências de aprendizagem.

| Frente | Implementação e limite |
| --- | --- |
| `legacy/android/core/` | Modelo e regras de estudo/saldo em Kotlin JVM; `StudyRules.kt` é reutilizado pelo comparador JVM da bancada. |
| `legacy/android/app/` | Compose, Room, repositório de estudo, importação Anki, permissões, monitor e integração de correção complementar. |
| `design/acclivitas/previews/tres-direcoes/` | Protótipo web principal em HTML/CSS/JavaScript, com interface Intermediária e Liva 2D/3D. Permissões e aplicativos instalados são demonstrativos. O nome da pasta preserva links anteriores. |
| `design/acclivitas/content/` | Fontes de conteúdo e autoria consumidas por prévias e ferramentas de geração. Confira o gerador de cada curso antes de editar uma saída Android. |
| `design/acclivitas/motion/` | Catálogo compartilhado, fontes vetoriais, receitas 2D/3D e documentação da personagem. |
| `bench/` | Aplicação local Python/FastAPI, revisão humana, experimentos, comparador JVM e relatórios. Banco e ambientes separados do Android. |
| `legacy/ios/` | Projeto Swift/SwiftUI próprio. Use seu README para compilação, Tempo de Uso e validação em iPhone. |
| `docs/`, `tasks/`, `output/` | Decisões e evidências, planos com estado de execução, e artefatos gerados. Um plano ou arquivo de saída isolado não comprova integração ou aprovação. |

O protótipo reúne sete idiomas, incluindo fundamentos de japonês e coreano. Os apps têm seus próprios catálogos e fluxos; confirme conteúdo elegível em cada plataforma antes de anunciar paridade. Mudanças no site de pré-registro, situado fora deste repositório, são uma frente separada.

## Contratos de integração

### Estudo, progresso e tempo

No Android, o fluxo passa por `legacy/android/app/src/main/java/br/com/pausa/data/StudyRepository.kt`, usando regras do módulo `core`. A interface envia intenção/resposta e apresenta o estado retornado. Preserve a revalidação transacional de tentativa, item e sessão, a exclusão de submissões concorrentes e a concessão única do bônus.

Uma lição elegível contém cinco atividades e exige pelo menos quatro resultados positivos. A escolha entre contar para o saldo e só estudar é feita antes da sessão; saldo ainda disponível não impede ganhar um bônus elegível. Foco e teto continuam sendo aplicados. Durações e condições efetivas devem ser conferidas em `StudyRules.kt`, nas configurações e nos testes; a proposta de minutos configuráveis em [tempo por lição](tasks/tempo-por-licao.md) não deve ser apresentada como entregue sem implementação.

Fundamentos guiados de escrita e produções autoavaliadas têm contratos próprios. Preservar essa separação impede que uma prática sem nota altere o saldo ou a aprovação de uma lição.

### Interpretação e feedback

As decisões apresentadas ao aluno são **Correto**, **Equivalente** e **Incorreto**. Omissão relevante pode ser motivo interno de incorreção. Abstenção, timeout e indisponibilidade são estados técnicos da avaliação complementar; não constituem novas classes de erro do aluno. Contratos históricos da bancada com `parcial`, `diferente` e `incerto` precisam continuar legíveis e identificados por versão.

`StudyRules` é aplicado primeiro. Uma avaliação complementar só pode mudar a decisão nas atividades elegíveis, nos idiomas e nos pacotes aprovados. A cascata candidata usa verificações de alto impacto, variantes autorizadas e E5; o feedback gerado por Gemma é condicionado à decisão e não pode conceder acerto ou bônus. Falha do gerador preserva decisão e feedback padrão.

Consulte [o plano e as evidências Android](tasks/llm-cascata-android.md) e [a avaliação por idioma](tasks/llm-quatro-idiomas.md) antes de mudar esse contrato. Na revisão documental de 26/11/2026, `legacy/android/app/src/main/assets/cascade/manifest.json` tinha `approved_languages` vazio e `legacy/android/app/src/main/assets/llm/approved.json` não listava modelos aprovados. Verifique os arquivos atuais: presença de código, pacote embutido ou prévia de diagnóstico não autoriza pontuação em produção.

### Conteúdo e experimentos

Referência, resposta, objetivo, idioma, forma/registro obrigatório e variantes compõem a entrada pedagógica. Uma contração, saudação adicional ou paráfrase deve ser julgada pelo conteúdo exigido e pelo contexto, mantendo proteção contra mudanças de pessoa, negação, quantidade/unidade, tempo e modalidade.

Na bancada, revisões humanas e inferências pertencem a versões congeladas. Conserve relações de família entre traduções/adaptações, proveniência e licenças. Reutilize o executor JVM de `StudyRules`; uma cópia independente em Python poderia divergir do aplicativo. Consulte [bench/README.md](bench/README.md) para contratos, armazenamento, critérios e preparação do ambiente.

### Interface e recursos gerados

O [contrato visual](design/acclivitas/DESIGN.md) define a hierarquia e a identidade. O [catálogo da Liva](design/acclivitas/motion/catalog.json) define identificadores, duração e repetição dos estados. O [guia 2D/3D](design/acclivitas/motion/LIVA-2D-3D.md) define fontes e exportação. Altere a fonte pertinente e regenere seus derivados; edição exclusiva de uma imagem exportada se perderia na próxima geração.

Atalhos de navegação e operações de limpeza têm contratos diferentes. A implementação visual de Revisar e sua referência do Dribbble estão no contrato visual; a revisão abre o fluxo existente, sem reinicializar os dados. Preserve essa distinção ao portar o componente para os apps.

Reserve um integrador para catálogo, manifestos, fontes de curso e arquivos centrais do protótipo. Um repasse entre agentes deve identificar entradas, saída esperada e testes de paridade. A aprovação de uma tela web não implica portabilidade automática de estado, animação, permissões ou persistência para Compose/SwiftUI.

## Evidência necessária para entregar

| Entrega | Evidência pertinente |
| --- | --- |
| Documento | Links e comandos locais conferidos; decisões atuais separadas do histórico. |
| Interface web | Fluxo real no navegador, testes afetados e inspeção visual; modo offline e acessibilidade conforme o escopo. |
| APK ou iOS | Build identificado e testes da plataforma; registro explícito do que foi ou não executado em aparelho. |
| Modelo ou classificador | Artefatos e hashes, dados/partições, versões, métricas com denominadores e aprovação por idioma; não somente JSON válido. |
| Pacote de design | Fontes e derivados coerentes, manifesto atualizado, integridade e abertura offline quando entregue como portátil. |

Preserve os critérios de qualidade e de desempenho do experimento solicitado. Benchmarks deste computador, testes simulados e aprovação visual não substituem avaliação humana independente nem desempenho no aparelho.
