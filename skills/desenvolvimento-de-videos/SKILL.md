---
name: desenvolvimento-de-videos
description: Produz ou revisa vídeos explicativos com gráficos animados, narração sincronizada e legendas, do roteiro ao arquivo renderizado. Use para explicar um processo ou demonstrar uma transformação em vídeo.
---

# Desenvolvimento de vídeos

1. **Escolha o fio narrativo.** Registre público, pergunta de abertura, fonte, demonstração, formato e encerramento. Abra com a pergunta ou a transformação já no primeiro quadro. Estruture cenas que sigam um objeto ou dado: estado inicial → operação → resultado. Dê uma função a cada cena. Se uma conta ajuda, mostre-a junto do gráfico e derive os números dos dados; rotule exemplos sintéticos ou estimativas.
2. **Monte uma linha do tempo editável.** Faça um storyboard curto. Grave ou gere a narração autorizada em blocos e alinhe cenas e legendas pelos tempos reais das falas. Preserve a voz aprovada nos trechos cujo texto não mudou. Use uma fonte de tempos para o player, as legendas e o render. Em composição programática, faça cada quadro depender do tempo informado; testar um salto fora de ordem deve produzir o mesmo quadro da reprodução contínua.
3. **Faça o visual explicar.** Mantenha cores com significado constante, transições legíveis e espaço para rótulos e legendas. Confira as quebras de linha, as margens e a cobertura das fontes em cada idioma. Mostre comparações com a mesma escala ou o mesmo excerto. Reserve um fechamento estável para que a última ideia possa ser lida.
4. **Mixe e confira uma prévia.** Mantenha pistas separadas para voz, música e demonstração. Se houver trilha, abaixe-a sob a voz sem apagá-la e deixe comparações sonoras livres de música quando ela atrapalhar a escuta. Ouça as falas e transições em volume normal; verifique inteligibilidade, estalos e clipping. Mantenha amostras pessoais de voz locais e fora dos arquivos de entrega.
5. **Renderize e valide.** Antes do render inteiro, inspecione quadros da abertura, de transições, da cena mais densa e do fim. Rode render pesado em série e com prioridade baixa quando disponível. Se mudou apenas a mixagem, reaproveite o vídeo. No arquivo final, confira resolução, taxa de quadros, duração, decodificação e sincronização; revise imagem, falas e legendas juntas. Use as ferramentas disponíveis: FFmpeg/ffprobe são opções, não dependências da skill.
6. **Entregue o material pedido.** Entregue o vídeo e, se fizerem parte do escopo, fonte editável, legendas separadas, capa, storyboard ou prévia independente. Registre as verificações realizadas. Use 1080 × 1920 a 30 fps como ponto de partida para vídeo vertical social quando não houver especificação; duração, idiomas, voz e formato seguem o pedido.

**Exemplo de decisão:** num vídeo sobre filtragem, anime o sinal antes e depois na mesma escala. Sincronize a legenda ao trecho falado, não à estimativa do storyboard. Se o sinal for didático, rotule-o na cena em que aparece.
