# ADR-002 — Identidade Acclivitas sobre a instalação existente

Status: aceita. Data: 04/11/2026.

O design aprovado é um painel HTML com cenários ilustrativos. O aplicativo Pausa 0.3.0 já tem regras locais de estudo, acessibilidade e importação validadas. A nova versão precisa incorporar o desenho sem substituir dados reais por simulações nem interromper atualizações.

## Decisão

Implementar a interface em Compose, preservando pacote `br.com.pausa`, banco `pausa.db`, serviço e assinatura. Usar tema Material 3 próprio, fontes originais locais e vetores convertidos das poses aprovadas. A WebView fica limitada ao catálogo AnkiWeb existente. Não adicionar motor de animações, backend ou dependência de autenticação.

Room 4 acrescenta identidade local, objetivo, preferências de escuta/fala/movimento, conclusão do onboarding e explicações de bônus/retorno nas novas tentativas. A migração não altera respostas, orçamento, baralhos, variantes ou conteúdo congelado das sessões. Dados antigos sem motivo de bônus registrado mostram uma explicação genérica. Instalações anteriores consideram a apresentação já concluída.

Identidade e preferências são globais; aprendizagem, revisões, metas calculadas e orçamento usam o modo de tempo selecionado. O enum técnico `Profile` é mantido para compatibilidade; a interface chama Normal/Demonstração de modos de controle. Login/amigos/ranking ficam fora do APK.

Os gestos usam nove silhuetas distintas, sem faixa, e transformações curtas. Uma chave estável por evento evita reinício com recomposição ou atualização do relógio. A preferência local e a escala de animação do Android interrompem o movimento, conservando pose e informação textual. O mascote nunca decide nota, bônus ou autorização de retorno.

## Consequências

- A atualização pode preservar os dados sem desinstalação, desde que o certificado seja o mesmo. A chave privada permanece fora da distribuição.
- As fontes variáveis exigem eixos explícitos: os arquivos aprovados têm pesos padrão 200 (Source Sans 3) e 800 (Bricolage). Pesos 400–700 e 650/720 são selecionados em runtime, sem modificar o arquivo original com nome reservado.
- Revisitar uma lição conserva a primeira data de conclusão, para não converter repetição em novo avanço semanal.
- Mensagens de retorno indisponível ou negado ficam no resultado persistido, não somente em avisos temporários.
- Testes de navegador validam o painel; Robolectric valida a interface nativa. Monitor real, voz e particularidades de fabricante continuam exigindo aparelho.

Uma versão baseada em WebView reutilizaria mais HTML, mas criaria uma segunda interface para os recursos nativos e suas permissões. Um novo pacote/assinatura isolaria o protótipo, mas impediria atualizar a instalação existente. Ambas foram descartadas para esta entrega.
