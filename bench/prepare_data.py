"""Prepare draft candidates; never creates human reviews or model measurements."""
import json
import zipfile
import xml.etree.ElementTree as E
from pathlib import Path
from acclivitas_bench.domain import Case, dumps, digest

ROOT = Path(__file__).resolve().parents[1]
DATA = ROOT/"bench/data"
WORKBOOK = ROOT/"outputs/01a1a268-c475-7991-b98e-60f0f8b05891/avaliacao-comparativa.xlsx"


def existing():
    ns = {"s": "http://schemas.openxmlformats.org/spreadsheetml/2006/main"}
    with zipfile.ZipFile(WORKBOOK) as z:
        shared = E.fromstring(z.read("xl/sharedStrings.xml"))
        strings = ["".join(si.itertext()) for si in shared]
        sheet = E.fromstring(z.read("xl/worksheets/sheet2.xml"))
        result = []
        for row in sheet.findall("s:sheetData/s:row", ns):
            r = int(row.attrib["r"])
            if not 6 <= r <= 25:
                continue
            values = {}
            for cell in row.findall("s:c", ns):
                v = cell.find("s:v", ns)
                if v is not None:
                    values[cell.attrib["r"].rstrip("0123456789")] = strings[int(v.text)] if cell.attrib.get("t") == "s" else v.text
            result.append(dict(id=values["A"], group=values["B"], category=values["B"], objective=values["C"],
                reference=values["D"], accepted=[values["D"]], answer=values["E"], proposed_verdict=values["F"], proposed_reason=values["G"],
                provenance=dict(type="existing", status="verified", author="Acclivitas", license="Conteúdo autoral do projeto",
                                source="Planilha inicial · Casos · linha "+str(r), previously_exposed=True)))
        return result


# One valid formulation and one controlled error per teaching target; all are proposals.
AUTHORED = [
 ("a1-01", "Hi, my name is Ana.", "Hello, my name is Bia.", "registro", "Preservar o nome; aceitar saudação informal.", "O nome informado mudou."),
 ("a1-02", "I've got two brothers.", "I have three brothers.", "quantidade", "Preservar quantidade e relação familiar; aceitar have got.", "A quantidade mudou."),
 ("a1-03", "This is my mom.", "This is my father.", "sinonimo", "Preservar parentesco; aceitar variante informal.", "Troca mãe por pai."),
 ("a1-04", "This pen is blue.", "This is a red pen.", "descricao", "Preservar objeto e cor; aceitar ordem diferente.", "A cor mudou."),
 ("a1-05", "There's a park near my house.", "There is no park near my house.", "negacao", "Preservar existência e localização.", "A negação inverte a existência."),
 ("a1-06", "I get up early.", "I wake up late.", "rotina", "Expressar rotina de levantar cedo, sem exigir o instante de despertar.", "Troca cedo por tarde."),
 ("a1-07", "I enjoy fresh fruit.", "I don't like fresh fruit.", "negacao", "Preservar preferência; aceitar paráfrase.", "A negação inverte a preferência."),
 ("a1-08", "What's the price of this shirt?", "How much is this skirt?", "sinonimo", "Perguntar o preço desta camisa.", "Troca camisa por saia."),
 ("a1-09", "I'm a nurse.", "I'm a doctor.", "contracao", "Preservar profissão; permitir contração.", "A profissão mudou."),
 ("a1-10", "Where's the bus stop?", "Where is the train station?", "contracao", "Perguntar a localização do ponto de ônibus.", "Troca ponto de ônibus por estação de trem."),
 ("a1-11", "I like playing football.", "I hate playing football.", "preferencia", "Expressar gosto pela atividade, sem exigir intensidade.", "Troca prazer por aversão."),
 ("a1-12", "Could you help me, please?", "Can I help you, please?", "pessoa", "Pedir ajuda de forma educada.", "Inverte quem oferece e quem recebe ajuda."),
 ("a2-01", "Yesterday, I visited my aunt.", "I will visit my aunt tomorrow.", "tempo", "Preservar visita, pessoa e momento passado.", "Muda passado/ontem para futuro/amanhã."),
 ("a2-02", "When you called, I was cooking.", "I am cooking now.", "tempo", "Preservar ação em andamento no passado e o telefonema.", "Altera o tempo e omite o telefonema."),
 ("a2-03", "I'm gonna learn to drive.", "I am not going to learn to drive.", "informalidade", "Preservar plano de aprender; permitir conversa informal.", "A negação inverte o plano."),
 ("a2-04", "I think it's going to rain tomorrow.", "I think it will snow tomorrow.", "previsao", "Expressar previsão de chuva amanhã, sem exigir will.", "Troca chuva por neve."),
 ("a2-05", "I've visited London.", "I have never visited London.", "negacao", "Preservar experiência de visita; permitir contração.", "Nunca ter visitado não equivale a ter visitado."),
 ("a2-06", "That bag is more expensive than this one.", "This bag is more expensive than that one.", "comparacao", "Preservar relação de preço entre estas duas bolsas.", "Inverte a comparação."),
 ("a2-07", "My head hurts.", "My stomach hurts.", "sinonimo", "Expressar dor de cabeça.", "Muda a região da dor."),
 ("a2-08", "I've booked a room for two nights.", "I have a reservation for three nights.", "quantidade", "Informar reserva de hospedagem por duas noites.", "Muda a duração da reserva."),
]


def prepare():
    course = json.loads((ROOT/"legacy/android/app/src/main/assets/course/english_a1_a2.json").read_text())
    units = {u["id"]: u for u in course["units"]}
    informal = {p["en"]: p.get("informalEn", []) for u in course["units"] for p in u["pairs"]}
    cases = existing()
    for unit_id, valid, invalid, category, objective, reason in AUTHORED:
        pair = units[unit_id]["pairs"][0]
        for answer, verdict, explanation in [(valid, "equivalente", "Formulação proposta para o objetivo; confirmar na revisão humana."), (invalid, "diferente", reason)]:
            cases.append(dict(id=f"AC-{len(cases)+1:03}", group="course-"+unit_id, category=category,
                objective=objective, reference=pair["en"], accepted=[pair["en"]], answer=answer,
                proposed_verdict=verdict, proposed_reason=explanation,
                provenance=dict(type="authorial", status="verified", author="Acclivitas", license="Conteúdo autoral do projeto",
                    source="Curso próprio · "+unit_id, level=units[unit_id]["level"], modifications="Novas respostas pedagógicas propostas; texto-base do curso.")))
    sources = json.loads((DATA/"tatoeba_sources.json").read_text())
    assert len(sources) == 20 and len({s["source"]["id"] for s in sources}) == 20
    for source in sources:
        assert source["reference"] == source["source"]["rawEvidence"]["data"]["text"]
        for kind, verdict, reason_key in [("valid", "equivalente", "validReason"), ("invalid", "diferente", "invalidReason")]:
            cases.append(dict(id=f"AC-{len(cases)+1:03}", group=source["group"], category=source["category"],
                objective=source["objectivePt"], reference=source["reference"], accepted=[source["reference"]],
                answer=source[kind+"Answer"], proposed_verdict=verdict, proposed_reason=source[reason_key],
                provenance=dict(type="tatoeba", status=source["status"]["provenance"], **source["source"],
                    modifications=source["modifications"][kind+"Answer"], level=source["level"])))
    for case in cases:
        case["accepted"] += [v for v in informal.get(case["reference"], []) if v not in case["accepted"]]
        Case.model_validate(case)
    assert len(cases) == 100 and len({v["id"] for v in cases}) == 100
    (DATA/"cases.json").write_text(json.dumps(cases, ensure_ascii=False, indent=2)+"\n")
    print("100 candidatos preparados, sem revisão humana:", digest(cases))


if __name__ == "__main__":
    prepare()
