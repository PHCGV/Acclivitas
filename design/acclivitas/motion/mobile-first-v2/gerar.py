"""Autoria procedural de dois recursos Lottie; escreve só nesta pasta."""
from pathlib import Path
from hashlib import sha256
import json
import math
from PIL import Image, ImageDraw

OUT = Path(__file__).resolve().parent
BLUE = '#17649F'
DARK_BLUE = '#82BEFF'
RGB = [round(int(BLUE[i:i+2], 16) / 255, 8) for i in (1, 3, 5)] + [1]

def fixed(value):
    return {'a': 0, 'k': value}

def animated(points):
    keys = []
    for n, (frame, value) in enumerate(points):
        value = value if isinstance(value, list) else [value]
        key = {'t': frame, 's': value}
        if n < len(points) - 1:
            end = points[n + 1][1]
            key.update({'e': end if isinstance(end, list) else [end],
                        'o': {'x': [0.33], 'y': [0]},
                        'i': {'x': [0.67], 'y': [1]}})
        keys.append(key)
    return {'a': 1, 'k': keys}

def stroke(width, name='AccentStroke'):
    return {'ty': 'st', 'nm': name, 'c': fixed(RGB), 'o': fixed(100),
            'w': fixed(width), 'lc': 2, 'lj': 2, 'ml': 4}

def ellipse(size):
    return {'ty': 'el', 'nm': 'Circle', 'p': fixed([0, 0]),
            's': fixed([size, size]), 'd': 1}

def path(points, name='Line'):
    return {'ty': 'sh', 'nm': name, 'ks': fixed({'i': [[0, 0] for _ in points],
            'o': [[0, 0] for _ in points], 'v': points, 'c': False})}

def group_transform():
    return {'ty': 'tr', 'p': fixed([0, 0]), 'a': fixed([0, 0]),
            's': fixed([100, 100]), 'r': fixed(0), 'o': fixed(100),
            'sk': fixed(0), 'sa': fixed(0)}

def layer(index, name, shapes, duration, pos, rotation=None, opacity=None, scale=None):
    return {'ddd': 0, 'ind': index, 'ty': 4, 'nm': name, 'sr': 1,
            'ks': {'o': opacity or fixed(100), 'r': rotation or fixed(0),
                   'p': fixed(pos + [0]), 'a': fixed([0, 0, 0]),
                   's': scale or fixed([100, 100, 100])},
            'shapes': [{'ty': 'gr', 'nm': name + 'Group',
                        'it': shapes + [group_transform()]}],
            'ip': 0, 'op': duration, 'st': 0, 'bm': 0}

def composition(name, w, h, fps, end, layers):
    return {'v': '5.7.4', 'ver': 10000, 'nm': name, 'ddd': 0,
            'w': w, 'h': h, 'fr': fps, 'ip': 0, 'op': end,
            'assets': [], 'layers': layers, 'markers': []}

def save_json(name, value):
    (OUT / name).write_text(json.dumps(value, ensure_ascii=False,
                                     separators=(',', ':')) + '\n')

clock = composition('Acclivitas reward clock v1', 96, 96, 30, 30, [
    layer(1, 'ClockHub', [ellipse(7), {'ty': 'fl', 'nm': 'AccentFill',
          'c': fixed(RGB), 'o': fixed(100), 'r': 1}], 30, [48, 48]),
    layer(2, 'ClockMinute', [path([[0, 0], [0, -23]]), stroke(5.5)],
          30, [48, 48], rotation=animated([(0, -55), (21, 60), (30, 60)])),
    layer(3, 'ClockHour', [path([[0, 0], [0, -16]]), stroke(6.5)],
          30, [48, 48], rotation=fixed(-60)),
    layer(4, 'ClockRing', [ellipse(66), stroke(5.5)], 30, [48, 48],
          scale=animated([(0, [100, 100, 100]), (12, [103, 103, 100]),
                          (24, [100, 100, 100]), (30, [100, 100, 100])])),
])
card = composition('Acclivitas card turn overlay v1', 340, 260, 60, 30, [
    layer(1, 'TurnLeftGlint', [path([[-166, -64], [-166, 64]]), stroke(3)],
          30, [170, 130], opacity=animated([(0, 0), (6, 40), (14, 0), (30, 0)])),
    layer(2, 'TurnRightGlint', [path([[166, -64], [166, 64]]), stroke(3)],
          30, [170, 130], opacity=animated([(0, 0), (16, 0), (23, 40), (29, 0), (30, 0)])),
    layer(3, 'TurnOutline', [
        {'ty': 'rc', 'nm': 'Outline', 'd': 1, 'p': fixed([0, 0]),
         's': fixed([332, 252]), 'r': fixed(24)}, stroke(2)],
        30, [170, 130], opacity=animated([(0, 0), (6, 18), (14, 0),
                                        (16, 0), (23, 18), (29, 0), (30, 0)])),
])
save_json('reward-clock.json', clock)
save_json('card-turn.json', card)

# SVG estático coincide com a geometria final do relógio, sem texto/recursos externos.
def endpoint(length, degrees):
    radians = math.radians(degrees)
    return 48 + math.sin(radians) * length, 48 - math.cos(radians) * length

def clock_svg(color):
    hx, hy = endpoint(16, -60)
    mx, my = endpoint(23, 60)
    return (f'<svg xmlns="http://www.w3.org/2000/svg" width="96" height="96" viewBox="0 0 96 96">'
            f'<g fill="none" stroke="{color}" stroke-linecap="round" stroke-linejoin="round">'
            '<circle cx="48" cy="48" r="33" stroke-width="5.5"/>'
            f'<path d="M48 48 L{hx:.6f} {hy:.6f}" stroke-width="6.5"/>'
            f'<path d="M48 48 L{mx:.6f} {my:.6f}" stroke-width="5.5"/>'
            f'</g><circle cx="48" cy="48" r="3.5" fill="{color}"/></svg>\n')

for suffix, color in [('', BLUE), ('-dark', DARK_BLUE)]:
    (OUT / f'reward-clock-still{suffix}.svg').write_text(clock_svg(color))

# Provas geométricas de autoria com Pillow: não são quadros de player Lottie.
def draw_clock(size, color, minute=60, ring_scale=1):
    ss = 4
    scale = size * ss / 96
    image = Image.new('RGBA', (size*ss, size*ss), (0, 0, 0, 0))
    d = ImageDraw.Draw(image)
    radius = 33 * ring_scale + 2.75
    box = tuple(v * scale for v in [48-radius, 48-radius, 48+radius, 48+radius])
    d.ellipse(box, outline=color, width=round(5.5*scale))
    for length, angle, width in [(16, -60, 6.5), (23, minute, 5.5)]:
        ex, ey = endpoint(length, angle)
        a = (48*scale, 48*scale); b = (ex*scale, ey*scale)
        d.line((a, b), fill=color, width=round(width*scale))
        r = width*scale/2
        for x, y in [a, b]: d.ellipse((x-r, y-r, x+r, y+r), fill=color)
    r = 3.5*scale; c = 48*scale
    d.ellipse((c-r, c-r, c+r, c+r), fill=color)
    return image.resize((size, size), Image.Resampling.LANCZOS)

for suffix, color in [('', BLUE), ('-dark', DARK_BLUE)]:
    draw_clock(192, color).save(OUT / f'reward-clock-still{suffix}.png')

sheet = Image.new('RGB', (900, 270), '#F4F8FC')
d = ImageDraw.Draw(sheet)
d.text((18, 12), 'PROVA GEOMETRICA — nao e render do player Lottie', fill='#182B3A')
for column, (label, angle, pulse) in enumerate([('inicio', -55, 1), ('movimento', 0, 1.03), ('repouso final', 60, 1)]):
    x = 40 + column*285
    sheet.paste(draw_clock(112, BLUE, angle, pulse), (x, 52), draw_clock(112, BLUE, angle, pulse))
    d.text((x, 188), label, fill='#182B3A')
for x, size in [(450, 32), (535, 36), (620, 40)]:
    d.rectangle((x-8, 213, x+size+8, 266), fill='#202632')
    icon = draw_clock(size, DARK_BLUE)
    sheet.paste(icon, (x, 218), icon)
d.text((20, 229), 'estatico 32 / 36 / 40 px, tema escuro:', fill='#182B3A')
sheet.save(OUT / 'prova-geometrica-clock.png')

# Só o contorno; não contém nem simula as faces ou o texto do card Compose.
sheet = Image.new('RGB', (1050, 330), '#F4F8FC')
d = ImageDraw.Draw(sheet)
d.text((14, 10), 'PROVA GEOMETRICA DO OVERLAY — sem superficie/texto; nao e player', fill='#182B3A')
for i, label in enumerate(['glint frontal (p=0.2)', 'borda da virada (p=0.5): transparente', 'glint verso (p~0.77)']):
    x = i*350 + 5
    d.text((x, 305), label, fill='#182B3A')
    d.rectangle((x, 38, x+339, 297), fill='white')
    if i != 1:
        alpha = .18
        col = tuple(round(255*(1-alpha)+c*alpha) for c in (23, 100, 159))
        d.rounded_rectangle((x+4, 42, x+336, 294), radius=24, outline=col, width=2)
        edge_x = x+4 if i == 0 else x+336
        col = tuple(round(255*.6+c*.4) for c in (23, 100, 159))
        d.line((edge_x, 102, edge_x, 230), fill=col, width=3)
sheet.save(OUT / 'prova-geometrica-card.png')

common = [
 ('Hello', 'Olá.', 'Olá.', 'Cumprimento comum; não indica sozinho formalidade ou horário.'),
 ('Hi', 'Oi.', 'Oi.', 'Cumprimento informal.'),
 ('My', 'Meu/minha.', 'Meu/minha.', 'Concordância em português depende do nome seguinte; My name usa meu.'),
 ('name', 'Nome.', 'Nome.', 'Aqui é substantivo; não aplicar automaticamente ao verbo to name.'),
 ('is', 'É.', 'É/está.', 'My name is usa é; outros contextos podem pedir está.'),
 ('I', 'Eu.', 'Eu.', 'Pronome da pessoa que fala; preservar maiúscula no texto inglês.'),
 ('am', 'Sou.', 'Sou/estou.', 'I am Leo usa sou; não equivale sempre a sou em outros contextos.'),
 ("I'm", 'Eu sou; forma curta de I am.', 'Eu sou/eu estou.', 'Uma unidade. Não separar apóstrofo; em apresentações usa sou.'),
 ('your', 'Seu/sua.', 'Seu/sua; de vocês.', 'Em your classmate refere-se à pessoa com quem se fala.'),
 ('classmate', 'Colega de turma.', 'Colega de turma.', 'Não reduzir a amigo; não determina gênero por si só.'),
 ('Good', 'Bom/boa.', 'Bom/boa.', 'Good morning é uma expressão traduzida como Bom dia; não Bom manhã.'),
 ('morning', 'Manhã.', 'Manhã.', 'A palavra isolada é manhã; a saudação completa é tratada como expressão.'),
 ('the', 'O/a.', 'O/a/os/as.', 'Artigo definido; não informa gênero sozinho. The new assistant usa a na cena de Priya.'),
 ('new', 'Novo/nova.', 'Novo/nova.', 'Na cena qualifica assistant; não determina gênero.'),
 ('assistant', 'Assistente.', 'Assistente.', 'Pessoa que auxilia; a cena de Priya usa a nova assistente.'),
 ('Nice', 'Agradável.', 'Agradável; bom/boa.', 'Nice to meet you é expressão de apresentação; não concatenar agradavel + palavras isoladas.'),
 ('to', 'Liga a expressão ao verbo.', 'Para; a.', 'Em nice to meet you marca o infinitivo meet; para é sentido comum, não substituição literal aqui.'),
 ('meet', 'Conhecer.', 'Conhecer; encontrar.', 'Em nice to meet you refere-se a conhecer uma pessoa pela primeira vez.'),
 ('you', 'Você.', 'Você/vocês.', 'Na primeira lição a apresentação dirige-se a uma pessoa.'),
]
entries = []
for i, (surface, meaning, general, note) in enumerate(common, 1):
    aliases = [surface]
    if surface == "I'm": aliases.append('I’m')
    entries.append({'id': f'mobile-en-first:lex:{i:02}', 'surface': surface,
                    'aliases': aliases, 'kind': 'contraction' if surface == "I'm" else 'word',
                    'meaningPt': meaning, 'commonMeaningsPt': general,
                    'editorialNotePt': note,
                    'status': 'CANDIDATE_AGENT_EDITORIAL_NOT_HUMAN_APPROVED'})
for i, name in enumerate(['Maya', 'Leo', 'Priya', 'Mina', 'Sam'], 20):
    entries.append({'id': f'mobile-en-first:lex:{i:02}', 'surface': name,
                    'aliases': [name], 'kind': 'properName',
                    'meaningPt': 'Nome próprio; mantém esta forma.',
                    'commonMeaningsPt': None,
                    'editorialNotePt': 'Identifica uma pessoa. Não traduzir nem associar ao gabarito ou à posição da opção.',
                    'status': 'CANDIDATE_AGENT_EDITORIAL_NOT_HUMAN_APPROVED'})
save_json('sentidos-en-primeira-licao.json', {
    'schemaVersion': 1, 'language': 'en', 'meaningLanguage': 'pt-BR',
    'scope': 'Candidate senses for authored visible fields of the complete first mobile lesson, including questions.',
    'dictionaryCoverageClaim': False, 'humanReviewed': False,
    'binding': 'Bind by visible occurrence, exact substring and authored sense; do not apply globally or read hidden answers.',
    'entries': entries})

print(json.dumps({'generated': ['reward-clock.json', 'card-turn.json'],
                  'lexicalEntries': len(entries), 'writeRoot': str(OUT)}, ensure_ascii=False))
