"""Versioned review campaign for the four-language classification benchmark."""
from collections import Counter

from .domain import digest, dumps, now
from .multilingual import CAMPAIGN_ID as PREVIOUS, input_v2, language
from .training_store import TrainingStore

CAMPAIGN = 'classification-en-es-fr-it-v1'
LANGUAGES = ('en', 'es', 'fr', 'it')
CLASSES = ('equivalente', 'parcial', 'diferente')
QUOTAS = {'train': 110, 'calibration': 20, 'validation': 20, 'test': 60}
RUBRIC = dict(version=CAMPAIGN, equivalente='Preserva todo o conteúdo exigido.',
              parcial='Preserva parte do conteúdo exigido, com omissão e sem contradição.',
              diferente='Contradiz ou altera um fato exigido, ou responde a outra tarefa.',
              incerto='Falta contexto para decidir.')


class FourLanguages(TrainingStore):
    def __init__(self, store):
        super().__init__(store, PREVIOUS)
        self.campaign_id = CAMPAIGN

    def create_campaign(self):
        with self.store.db() as connection:
            connection.execute('BEGIN IMMEDIATE')
            if not connection.execute('SELECT 1 FROM training_campaigns WHERE id=?', (CAMPAIGN,)).fetchone():
                previous = TrainingStore(self.store, PREVIOUS)._campaign(connection)
                connection.execute('INSERT INTO training_campaigns VALUES (?,?)',
                                   (CAMPAIGN, dumps(dict(id=CAMPAIGN, created=now(), test_opened=False,
                                                         rubric=RUBRIC))))
                connection.execute(
                    "INSERT INTO training_members SELECT ?,case_id,role FROM training_members "
                    "WHERE campaign_id=? AND (role!='test' OR ?)",
                    (CAMPAIGN, PREVIOUS, not previous['test_opened']))
            return self._public_campaign(connection)

    def _public_campaign(self, connection):
        campaign = self._campaign(connection)
        rows, conflicts = self._inventory(connection)
        campaign['family_conflicts'] = conflicts
        counts = Counter((language(r['case']), r['role']) for r in rows if not r['case']['discarded'])
        reviews = Counter((language(r['case']), r['role']) for r in rows if usable(r))
        campaign['languages'] = {
            lang: {role: dict(candidates=counts[lang, role], reviewed=reviews[lang, role], goal=quota*3)
                   for role, quota in QUOTAS.items()} for lang in LANGUAGES
        }
        return campaign

    def add_batch(self, role, records):
        if role not in (*QUOTAS, 'ambiguity') or any(language(r) not in LANGUAGES for r in records):
            raise ValueError('Partição ou idioma inválido.')
        if not 1 <= len(records) <= 60:
            raise ValueError('Envie de 1 a 60 candidatos.')
        with self.store.db() as connection:
            connection.execute('BEGIN IMMEDIATE')
            if self._campaign(connection)['test_opened']:
                raise ValueError('Teste reservado já aberto.')
            self._insert_cases(connection, records, role)
            _, conflicts = self._inventory(connection)
            if conflicts:
                raise ValueError('Uma família cruza partições.')
        return self.campaign()

    def development(self, *, require_targets=False):
        with self.store.db() as connection:
            campaign = self._campaign(connection)
            if campaign['test_opened']:
                raise ValueError('Teste reservado já aberto. Use o retrato congelado da rodada.')
            rows, conflicts = self._inventory(connection)
        if conflicts:
            raise ValueError('Uma família cruza partições.')
        partitions = {role: [] for role in ('train', 'calibration', 'validation', 'ambiguity')}
        for lang in LANGUAGES:
            for role in partitions:
                pool = [r for r in rows if r['role'] == role and language(r['case']) == lang and usable(r)
                        and (not require_targets or role not in ('train', 'validation') or r['reason'] is None)]
                labels = ('incerto',) if role == 'ambiguity' else CLASSES
                for label in labels:
                    matching = [r for r in pool if r['review']['verdict'] == label]
                    if role != 'ambiguity' and len(matching) < QUOTAS[role]:
                        raise ValueError(f'{lang}/{role}/{label}: {len(matching)}/{QUOTAS[role]} pareceres elegíveis.')
                    for row in matching[:QUOTAS.get(role)]:
                        case, review = row['case'], row['review']
                        partitions[role].append(dict(input_v2(case), id=case['id'], version=case['version'],
                                                     family_id=row['family_id'], category=case['category'],
                                                     expected=label, review_revision=review['revision']))
                        if require_targets and role in ('train', 'validation'):
                            target = row['target']
                            partitions[role][-1]['target'] = dict(parecer=label, explicacao_pt=target['explicacao_pt'])
                            partitions[role][-1]['target_revision'] = target['revision']
        snapshot = dict(campaign=CAMPAIGN, rubric=RUBRIC, partitions=partitions)
        return dict(snapshot, sha256=digest(snapshot))


def usable(row):
    if row['role'] == 'ambiguity':
        return row['reason'] == 'unsupported_label' and row['review']['verdict'] == 'incerto'
    return row['reason'] in (None, 'target_missing', 'target_stale', 'target_unapproved')
