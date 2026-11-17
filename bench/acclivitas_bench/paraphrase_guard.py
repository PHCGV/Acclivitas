"""Conservative checks for explicit, objective-critical changes."""
import re

from .supervised_features import text

CUES = {
    'pessoa': r'pessoa|sujeito|agente|papéis|objeto da ação|quem .+ e quem ',
    'negacao': r'negação|polaridade',
    'quantidade': r'quantidade|unidade|número',
    'tempo': r'tempo|horário|momento|ontem|amanhã|passado|futuro',
    'modalidade': r'modalidade|obrigação|possibilidade|intenção',
}

# A veto needs an otherwise identical sentence and an explicit objective cue.
VALUES = {
    'en': ('i you he she we they him her them', 'not never', 'yesterday today tomorrow', 'must may can should'),
    'es': ('yo tú él ella nosotros ellos ellas', 'no nunca', 'ayer hoy mañana', 'debe puede debería'),
    'fr': ('je tu il elle nous vous ils elles', 'pas jamais', 'hier aujourd’hui demain', 'doit peut devrait'),
    'it': ('io tu lui lei noi voi loro', 'non mai', 'ieri oggi domani', 'deve può dovrebbe'),
}
NUMBERS = {
    'en': 'one two three four five six seven eight nine ten',
    'es': 'uno dos tres cuatro cinco seis siete ocho nueve diez',
    'fr': 'un deux trois quatre cinq six sept huit neuf dix',
    'it': 'uno due tre quattro cinque sei sette otto nove dieci',
}
UNITS = {'kg': 'kg', 'g': 'g', 'km': 'km', 'm': 'm', 'cm': 'cm', 'ml': 'ml', 'l': 'l'}


def words(value):
    return re.findall(r"\d+(?:[.,]\d+)?|[^\W\d_]+(?:'[^\W\d_]+)?", text(value))


def difference(reference, answer, language, objective):
    if language not in VALUES:
        return None
    source, target = words(reference), words(answer)
    pronouns, negatives, times, modalities = map(str.split, VALUES[language])
    if re.search(CUES['negacao'], objective):
        if [w for w in source if w not in negatives] == [w for w in target if w not in negatives]:
            if any(w in negatives for w in source) != any(w in negatives for w in target):
                return 'negacao'
    if len(source) != len(target):
        return None
    changes = [(a,b) for a,b in zip(source,target) if a != b]
    if re.search(CUES['pessoa'], objective) and len(changes) == 2:
        (a,b),(c,d) = changes
        names = {text(word) for word in re.findall(r"[^\W\d_]+", reference)
                 if word.istitle() and source.count(text(word)) == 1}
        if a == d and b == c and ({a,b} <= set(pronouns) or {a,b} <= names):
            return 'pessoa'
    if len(changes) != 1:
        return None
    a,b = changes[0]
    for reason, vocabulary in [('pessoa',pronouns),('tempo',times),('modalidade',modalities)]:
        if (re.search(CUES[reason], objective) and a in vocabulary and b in vocabulary
                and (reason != 'modalidade' or {a,b} & {'must','debe','doit','deve'})):
            return reason
    if re.search(CUES['quantidade'], objective):
        numerals = {word: str(index) for index,word in enumerate(NUMBERS[language].split(),1)}
        a,b = numerals.get(a,a), numerals.get(b,b)
        if (a.isdigit() and b.isdigit() and int(a)!=int(b)) or (a in UNITS and b in UNITS):
            return 'quantidade'
    return None


def guard(row):
    objective = text(row['objective'])
    # Any permitted wording without a proven conflict leaves the case to the cascade.
    reasons = [difference(value,row['answer'],row['language'],objective)
               for value in dict.fromkeys([row['reference'],*row['accepted']])]
    return reasons[0] if reasons[0] and all(reason == reasons[0] for reason in reasons) else None


def rejection_reason(row, veto):
    if veto:
        return 'alteracao'
    reference, answer = words(row['reference']), words(row['answer'])
    if (answer and len(answer) < len(reference) and set(answer) < set(reference)
            and re.search(r'(?:todos os detalhes|toda a informação|sentido integral)', text(row['objective']))):
        return 'omissao'
    return 'generico'


def feedback_text(decision, reason, generated=None, *, elapsed_s=None):
    """A generated explanation never changes the correction."""
    if (generated and elapsed_s is not None and 0 <= elapsed_s <= 10
            and generated.get('parecer') == decision and generated.get('explicacao_pt', '').strip()):
        return generated['explicacao_pt'].strip()
    if decision in ('correto', 'equivalente'):
        return 'A resposta atende ao objetivo da atividade.'
    if reason == 'omissao':
        return 'Confira se a resposta inclui toda a informação pedida.'
    return 'Compare sua resposta com a referência e confira o objetivo da atividade.'
