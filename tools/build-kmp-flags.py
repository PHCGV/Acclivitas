"""Convert the approved SVG flags to Compose-compatible vector resources without redrawing."""
from pathlib import Path
import sys
import xml.etree.ElementTree as ET

ROOT = Path(__file__).resolve().parents[1]
DESTINATION = ROOT / 'kmp/shared/src/commonMain/composeResources/drawable'
ANDROID = 'http://schemas.android.com/apk/res/android'
ET.register_namespace('android', ANDROID)


def convert(source):
    vector = ET.Element('vector', {f'{{{ANDROID}}}{k}': v for k, v in {
        'width': '27dp', 'height': '18dp', 'viewportWidth': '60', 'viewportHeight': '40'}.items()})

    def visit(element, parent, fill='#000000'):
        fill = element.get('fill', fill)
        transform = element.get('transform', '')
        if transform:
            if transform.startswith('rotate('):
                angle, x, y = transform[7:-1].replace(',', ' ').split()
                attributes = {'rotation': angle, 'pivotX': x, 'pivotY': y}
            elif transform.startswith('translate('):
                x, y = transform[10:-1].replace(',', ' ').split()
                attributes = {'translateX': x, 'translateY': y}
            else:
                raise ValueError(f'Unsupported transform: {transform}')
            parent = ET.SubElement(parent, 'group', {f'{{{ANDROID}}}{k}': v for k, v in attributes.items()})
        tag = element.tag.rsplit('}', 1)[-1]
        if tag == 'path':
            data = element.attrib['d']
        elif tag == 'circle':
            x, y, r = (float(element.attrib[k]) for k in ('cx', 'cy', 'r'))
            data = f'M{x-r},{y} a{r},{r} 0,1 0,{2*r},0 a{r},{r} 0,1 0,{-2*r},0'
        elif tag in ('svg', 'g'):
            for child in element:
                visit(child, parent, fill)
            return
        else:
            raise ValueError(f'Unsupported SVG element: {tag}')
        ET.SubElement(parent, 'path', {f'{{{ANDROID}}}fillColor': fill, f'{{{ANDROID}}}pathData': data})

    visit(ET.fromstring(source), vector)
    ET.indent(vector, space='    ')
    return ET.tostring(vector, encoding='unicode') + '\n'


for language in ('en', 'es', 'fr', 'it', 'de', 'ja', 'ko'):
    source = ROOT / f'design/acclivitas/previews/tres-direcoes/assets/flag-{language}.svg'
    target = DESTINATION / f'flag_{language}.xml'
    data = convert(source.read_text())
    if '--check' in sys.argv:
        assert target.read_text() == data, f'Regenerate {target}'
    else:
        target.write_text(data)
print('7 bandeiras convertidas diretamente dos SVGs aprovados.')
