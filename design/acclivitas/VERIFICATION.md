# Verificação da entrega de design

Data: **3 de novembro de 2026**. Ambiente: Chromium headless via Playwright, Node.js 26.5.0. A instalação existente de Playwright no projeto Portfolio foi usada somente como ferramenta de teste, sem alterar suas dependências.

Revisão visual 1.2: nove poses e movimentos breves associados às ações. Acolhimento, próxima ação, estudo, escuta, fala, pausa e conclusão têm expressões próprias, além de acerto e erro. As faixas continuam restritas ao ícone e ao marketing.

## Resultados

| Verificação | Resultado |
|---|---|
| Testes de interação | **11 aprovados**, nenhum ignorado |
| Estados de tela/fluxo inspecionados | **91**, sem erro JavaScript ou transbordamento horizontal |
| Texto ampliado a 200% em viewport de 360 × 800 | **8 telas**, sem transbordamento da página ou do conteúdo do telefone |
| Contraste de texto inspecionado no telefone | **0 ocorrências abaixo do mínimo** nos estados percorridos |
| Reabertura com navegador offline | Painel, fontes e imagens locais carregados |
| Imagens locais ausentes | **0** |
| Links locais ausentes na apresentação | **0** |
| Oito PNGs prioritários | **412 × 915 px exatos**, cada um |
| SVGs e XMLs Android | Todos passaram no parser XML |

O relatório detalhado da auditoria está em `tests/audit-results.json`. A medição de contraste considera cores de texto e superfícies compostas; exige 4,5:1 para texto comum e 3:1 para texto grande, excluindo elementos desativados e decorativos. Não é uma certificação completa WCAG e não mede automaticamente o conteúdo dentro de capturas/imagens ou todas as relações de contraste gráfico.

### Fluxos cobertos pelos onze testes

1. Produto atual não apresenta Amigos; a versão futura tem marcação e pode retornar à versão atual.
2. O botão de próxima lição mantém alvo compacto, sem ampliação indevida pelo SVG da seta.
3. Última correção aparece antes de concluir; durante foco, o exemplo concede bônus elegível sem retornar à rede.
4. Fala exige transcrição revisável antes da confirmação; gravar novamente cancela a transcrição anterior; flashcard identifica declaração pessoal.
5. Acerto mostra joinha; erro mostra indicador; as mãos da interface não usam faixa; explicação permanece; redução de movimento remove a animação.
6. Importação Anki exige escolha explícita de modo e informa disponibilidade offline após concluir a simulação.
7. Escolher uma resposta por teclado preserva o foco no controle selecionado.
8. O estado de resposta digitada pronta confirma o conteúdo mostrado, sem divergir do valor interno da demonstração.
9. Oito telas podem ser percorridas offline, em tela estreita, com texto ampliado e preferência de redução de movimento.
10. O personagem troca de pose ao passar de dashboard para atividade, escuta, fala e conferência de transcrição. Os gestos executam uma única vez e são desativados tanto pelo controle do painel quanto pela preferência do sistema.
11. A galeria interativa troca o gesto selecionado e preserva sua identificação. As poses são compartilhadas com o personagem nas telas e continuam sem faixa.

### Inspeção visual

Conferidas a apresentação inicial, a prancha com oito telas, dashboard, login, escuta, comparação de correções e a nova prancha das nove poses. A anatomia da pose de escuta foi corrigida durante a inspeção para preservar quatro dedos e um polegar. Os PNGs são exportados do mesmo HTML/CSS do telefone, em viewport de captura de 412 × 915; o arredondamento fracionário do enquadramento do painel não altera a dimensão final. A galeria independente permite repetir os movimentos; o cabeçalho e os avatares permanecem identificadores estáveis.

Na galeria independente, a transformação do gesto de escuta foi conferida em dois instantes da animação: a matriz visual muda, confirmando movimento real. Redução manual, preferência do sistema e layout a 360 px também foram verificados nessa página.

As oito referências foram verificadas em fontes oficiais. Sete têm capturas locais. Busuu permaneceu documental porque a página impediu captura automática; o acompanhamento visual é uma síntese autoral identificada. Avisos de cookies foram fechados/restritos em sessões isoladas para enquadrar Headspace e Khan Academy. Não houve acesso a contas pessoais.

## Limites e trabalho posterior

- Esta entrega é o painel de design. **Nenhum arquivo do aplicativo Android, banco ou APK foi modificado.**
- Os XMLs Android são matrizes de integração; foram validados como XML, sem compilar ou instalar um novo APK.
- TalkBack, permissão real de acessibilidade, teclado Android, reconhecimento offline, retorno a redes e desempenho em aparelho real precisam de validação durante a implementação.
- A configuração de texto a 200% é uma simulação CSS da interface; não substitui fontScale e testes de acessibilidade no Android.
- Ranking, autenticação e sincronização são conceitos futuros. Não existe backend novo.
- Os resultados de exemplo não são calculados a partir de uma sessão pedagógica real. Testes com usuários e revisão pedagógica não foram realizados.
- O painel funciona sem rede. Links externos e páginas reais de referência necessitam conexão; downloads e logins no painel são somente simulações.

## Reproduzir

Com Playwright/Chromium disponíveis:

```bash
node --test tests/smoke.cjs
node tests/audit.cjs
node tests/export.cjs
```

Execute dentro desta pasta. Para uma instalação externa do Playwright, configure `NODE_PATH` conforme o README. O painel em si dispensa Node, Playwright e servidor.
