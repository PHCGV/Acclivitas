"""Convert the approved, path-only Liva SVGs to native Android vectors."""
from pathlib import Path
import xml.etree.ElementTree as ET
import shutil

NS='http://schemas.android.com/apk/res/android'
ET.register_namespace('android', NS)
def attr(k): return '{'+NS+'}'+k
src=Path('design/acclivitas/assets')
out=Path('legacy/android/app/src/main/res/drawable'); out.mkdir(exist_ok=True)
def convert(path, target):
    svg=ET.parse(path).getroot()
    _,_,w,h=svg.attrib['viewBox'].split()
    root=ET.Element('vector', {attr('width'):str(float(w)/2)+'dp',attr('height'):str(float(h)/2)+'dp',attr('viewportWidth'):w,attr('viewportHeight'):h})
    def walk(node, inherited):
        props={**inherited,**node.attrib}
        tag=node.tag.split('}')[-1]
        d=None
        if tag=='path': d=props['d']
        if tag=='rect':
            x,y=float(props.get('x',0)),float(props.get('y',0)); a,b=float(props['width']),float(props['height']); r=float(props.get('rx',0))
            d=f'M{x+r},{y}h{a-2*r}q{r},0 {r},{r}v{b-2*r}q0,{r} {-r},{r}h{-a+2*r}q{-r},0 {-r},{-r}v{-b+2*r}q0,{-r} {r},{-r}Z'
        if tag=='ellipse':
            x,y,rx,ry=[float(props[k]) for k in ['cx','cy','rx','ry']]
            d=f'M{x-rx},{y}a{rx},{ry} 0 1,0 {2*rx},0a{rx},{ry} 0 1,0 {-2*rx},0Z'
        if d:
            p={attr('pathData'):d,attr('fillColor'):'#00000000' if props.get('fill','black')=='none' else props.get('fill','#000000')}
            for k,v in [('stroke','strokeColor'),('stroke-width','strokeWidth'),('stroke-linecap','strokeLineCap'),('stroke-linejoin','strokeLineJoin')]:
                if k in props and props[k]!='none': p[attr(v)]=props[k]
            ET.SubElement(root,'path',p)
        for child in node: walk(child,props)
    walk(svg,{})
    ET.ElementTree(root).write(target, encoding='utf-8',xml_declaration=True)
for svg in src.glob('liva*-small.svg'):
    convert(svg,out/(svg.stem.replace('-small','').replace('-','_')+'.xml'))
for p in (src/'android').glob('acclivitas_*.xml'): shutil.copy(p,out/p.name)
for version in ['mipmap-anydpi','mipmap-anydpi-v33']:
    folder=out.parent/version; folder.mkdir(exist_ok=True)
    tree=ET.parse(src/'android/ic_launcher.xml')
    if version=='mipmap-anydpi':
        for mono in tree.getroot().findall('monochrome'): tree.getroot().remove(mono)
    tree.write(folder/'ic_launcher.xml',encoding='utf-8',xml_declaration=True)
