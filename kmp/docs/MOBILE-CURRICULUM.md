# Experiência mobile nos sete cursos · 03/12/2026

Entrega KMP0.0.5-ui/código6: apresentação comum EN/ES/FR/IT/DE/JA/KO e níveis A1/A2/B1/B2. O catálogo estável conserva504 unidades,2.520 lições (504 checkpoints) e12.600 atividades.

Trilha por idioma/nível, fundamentos antes das unidades, entrada compacta, preparação guiada com cartões autorais, feedback neutro, revisão persistida dos erros e resultado com tempo confirmado. A seleção do idioma atual preserva o nível. Alternativas escritas só aparecem quando o item é conversível.

O repositório mantém preparação/fundamentos A1 e pré-requisitos. Metadados e progresso aditivos não duplicam gabaritos nem substituem respostas iniciais. Confirmação do feedback e cursor são atômicos; retomada valida identidade/hash/fila. Campos parciais são recusados. Revisão não muda nota nem concede outro bônus. Snapshots antigos e mobile v1 permanecem suportados.

Consulta usa ocorrências autorais e registra auxílio antes de revelar; passagem repetida conserva o offset real. O sublinhado discreto aprovado foi mantido. Cartão, fonte CJK, romanização e relógio usam a mesma apresentação compartilhada. Abrir opções encerra o balão; abrir respostas consome o relógio antes de trocar de tela.

Em dois recortes JA/KO, pergunta, gabarito e pista recebem prioridade: おはようございます e 반가워요, glosas e leituras já existentes no vocabulário. Doze guardas por snapshot evitam reutilizar uma justificativa incompatível. Diálogo/notas completos permanecem em detalhes; a alternativa inicial errada é identificada separadamente.

## Evidências

372 testes finais no computador:54 core JVM +54 core Android host +161 shared JVM +103 Android Robolectric/Compose, zero falhas/erros/ignorados. Incluem28 jornadas idioma×nível, rollback SQLite, fronteiras entre questão/feedback, retomada, revisão LISTEN escrita, preservação da nota/concessão,18 casos da expansão UI e oito v1. Dois testes editoriais conferem fonte das glosas/leituras e24 mutações de guardas. Mais7 testes Node e verificação dos512 recursos curriculares/candidatos.

Capturas do host exercitaram claro/escuro,320dp e fonte200%, inclusive acerto/erro/revisão JA/KO. A pista coreana na revisão ampliada foi inspecionada e exigida visível pelo teste. UX, Motion, Features e Design Critic participaram com candidatos e revisões delimitados; o coordenador integrou e executou a suíte final.

```sh
node tools/build-kmp-curriculum.cjs --check
node tools/build-kmp-competency-candidates.cjs --check
node --test kmp/tests/*.cjs
./kmp/gradlew -p kmp :core:jvmTest :core:testAndroidHostTest :shared:jvmTest :androidApp:testDebugUnitTest :androidApp:assembleDebug :androidApp:assembleNativeDebug --console=plain
```

Usar JDK17 e configurar ANDROID_HOME/GRADLE_USER_HOME conforme o ambiente. As duas variantes Android foram compiladas; identidades, assinaturas e533 recursos/fontes por APK foram conferidos. O APK preservado é o debug, com a mesma identidade/certificado da versão KMP anterior. [Instaladores e hashes](../../artifacts/README.md).

## Limites

Apresentação comum não significa autoria bilíngue integral. Apenas sete lições têm vocabulário guiado e52 atividades têm dicas lexicais (44EN/8IT). Contexto de exemplo não foi transformado em tradução; sem conteúdo autoral a interface conserva a explicação original. O catálogo mantém revisão humana de idioma pendente.

Computador/build não comprovam eficácia pedagógica, fluidez, voz, gestos ou leitor de tela no aparelho. Apple não foi compilado nesta rodada. Apps em legacy/, laboratório de competências, bases reais e outras alterações locais não integram esta entrega.
