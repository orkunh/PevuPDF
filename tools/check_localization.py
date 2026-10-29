"""Check translated resource completeness and Android format arguments."""
import re
from pathlib import Path
import xml.etree.ElementTree as ET

ROOT = Path(__file__).resolve().parents[1] / 'app/src/main/res'
def read(folder):
    result = {}
    for path in (ROOT / folder).glob('*.xml'):
        for node in ET.parse(path).getroot().findall('string'):
            name = node.attrib['name']
            assert name not in result, f'Duplicate key: {folder}/{name}'
            result[name] = ''.join(node.itertext())
    return result

base = read('values')
translated = read('values-tr')
assert base.keys() == translated.keys(), f'Missing keys: {base.keys() ^ translated.keys()}'
for name in base:
    placeholders = lambda value: sorted(re.findall(r'%(\d+)\$([dsf])', value))
    assert placeholders(base[name]) == placeholders(translated[name]), f'Format mismatch: {name}'
print(f'PASS: {len(base)} English and Turkish strings; all format arguments match.')
