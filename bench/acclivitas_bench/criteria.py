"""Editorial checks are tied to an existing review, never supplied to inference."""
from .prompts import RUBRIC

CHECKS = {
    'AC-049': 'O objetivo permite conversa informal. Confira se gonna preserva o plano de aprender e salve novo parecer.',
    'AC-002': 'Conferir sentido versus preferência de registro: contrações e formas curtas são aceitas quando o objetivo permite.',
    'AC-005': 'Conferir se a forma completa é uma exigência do exercício ou apenas uma sugestão de escrita.',
    'AC-012': 'O objetivo pede forma por extenso; o parecer aceita a contração. Confirme o objetivo ou a revisão.',
    'AC-016': 'Conferir o contexto da contração e a expansão exigida antes de usar este parecer como referência.',
}


def check_for(case):
    review = case.get('review')
    if case['id'] not in CHECKS or case.get('version') != 1 or not review or review['revision'] > 1:
        return None
    return dict(status='pending', note=CHECKS[case['id']], rubric_version=RUBRIC['version'],
                action='Confira o critério e salve uma nova revisão para registrar sua decisão. O histórico será preservado.')
