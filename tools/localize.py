"""Generate Android resources and migrate the original Turkish string literals."""
import hashlib
import json
from pathlib import Path
from xml.sax.saxutils import escape

ROOT = Path(__file__).resolve().parents[1]
rows = [line.split('\t', 1) for line in (ROOT / 'tools/translations.tsv').read_text(encoding='utf-8').splitlines() if line]
key = lambda text: 'ui_' + hashlib.sha256(text.encode()).hexdigest()[:10]

dynamic = [
    ('"$count belge"', 'documents_count', '%1$d belge', '%1$d documents', 'count'),
    ('"${selected.size} sayfa seçili"', 'selected_pages', '%1$d sayfa seçili', '%1$d pages selected', 'selected.size'),
    ('"${order.size} sayfa"', 'pages_count', '%1$d sayfa', '%1$d pages', 'order.size'),
    ('"Sayfa ${index + 1}"', 'page_number', 'Sayfa %1$d', 'Page %1$d', 'index + 1'),
    ('"Sayfa ${hit.page + 1}"', 'page_number', 'Sayfa %1$d', 'Page %1$d', 'hit.page + 1'),
    ('"Sayfa ${page + 1}"', 'page_number', 'Sayfa %1$d', 'Page %1$d', 'page + 1'),
    ('"${current + 1}. sayfa silinsin mi?"', 'delete_page_question', '%1$d. sayfa silinsin mi?', 'Delete page %1$d?', 'current + 1'),
    ('"${selected.size} sayfa silinsin mi?"', 'delete_pages_question', '%1$d sayfa silinsin mi?', 'Delete %1$d pages?', 'selected.size'),
    ('"Yeni konum: 1–${order.size}"', 'new_position', 'Yeni konum: 1–%1$d', 'New position: 1–%1$d', 'order.size'),
    ('"${hits.sumOf { it.count }} eşleşme · ${hits.size} sayfa"', 'search_matches', '%1$d eşleşme · %2$d sayfa', '%1$d matches · %2$d pages', 'hits.sumOf { it.count }, hits.size'),
    ('"${page + 1}. sayfa → PNG"', 'page_png', '%1$d. sayfa → PNG', 'Page %1$d → PNG', 'page + 1'),
    ('"${page + 1}. sayfadaki yazıları cihazınızda tanıyıp kopyalayın veya metin dosyasına kaydedin. Sonucu kullanmadan önce kontrol edin."', 'ocr_page_help', '%1$d. sayfadaki yazıları cihazınızda tanıyıp kopyalayın veya metin dosyasına kaydedin. Sonucu kullanmadan önce kontrol edin.', 'Recognize text on page %1$d on your device, then copy or save it. Check the result before using it.', 'page + 1'),
    ('"${images.size} görsel · aşağıdaki sıra PDF sayfa sırasıdır"', 'image_order', '%1$d görsel · aşağıdaki sıra PDF sayfa sırasıdır', '%1$d images · the order below is the PDF page order', 'images.size'),
    ('"${index + 1}. görsel"', 'image_number', '%1$d. görsel', 'Image %1$d', 'index + 1'),
    ('"Görsel kalitesi: %${(quality * 100).toInt()}"', 'image_quality', 'Görsel kalitesi: %1$d%%', 'Image quality: %1$d%%', '(quality * 100).toInt()'),
    ('"Dosya boyutu %${difference * 100 / result.before} azaltıldı"', 'size_reduced', 'Dosya boyutu %1$d%% azaltıldı', 'File size reduced by %1$d%%', 'difference * 100 / result.before'),
    ('"Sayfa ${page + 1} · OCR"', 'ocr_page_title', 'Sayfa %1$d · OCR', 'Page %1$d · OCR', 'page + 1'),
    ('"${recovery.name}\\nSon açık sayfa: ${recovery.page + 1}"', 'recovery_description', '%1$s\\nSon açık sayfa: %2$d', '%1$s\\nLast open page: %2$d', 'recovery.name, recovery.page + 1'),
    ('"Seçili-sayfalar-${d.name}"', 'extracted_filename', 'Seçili-sayfalar-%1$s', 'Extracted-pages-%1$s', 'd.name'),
    ('"Düzenlenmiş-$n"', 'edited_filename', 'Düzenlenmiş-%1$s', 'Edited-%1$s', 'n'),
    ('"Parolalı-${doc.name}"', 'protected_filename', 'Parolalı-%1$s', 'Protected-%1$s', 'doc.name'),
    ('"Sayfa-${page + 1}-${d.name}"', 'page_filename', 'Sayfa-%1$d-%2$s', 'Page-%1$d-%2$s', 'page + 1, d.name'),
]

for path in (ROOT / 'app/src/main/java').rglob('*.kt'):
    text = path.read_text(encoding='utf-8')
    original = text
    for literal, name, tr, en, args in dynamic:
        text = text.replace(literal, f't(R.string.{name}, {args})')
    for tr, en in sorted(rows, key=lambda row: -len(row[0])):
        # TSV preserves Kotlin escapes such as \n; JSON supplies quote escaping.
        literal = '"' + tr.replace('"', '\\"') + '"'
        text = text.replace(literal, f't(R.string.{key(tr)})')
    if text != original:
        imports = '\n' if 'import com.pevuPDF.t\n' in text else '\nimport com.pevuPDF.t\n'
        if 'import com.pevuPDF.R\n' not in text:
            imports += 'import com.pevuPDF.R\n'
        head, rest = text.split('\n', 1)
        path.write_text(head + '\n' + imports + rest, encoding='utf-8')

for folder, language in [('values', 1), ('values-tr', 0)]:
    target = ROOT / 'app/src/main/res' / folder
    target.mkdir(exist_ok=True)
    strings = {'app_name': 'Pevu PDF', 'app_version': 'Pevu PDF %1$s'}
    strings.update({key(tr): (tr, en)[language] for tr, en in rows})
    for literal, name, tr, en, args in dynamic:
        strings[name] = (tr, en)[language]
    content = ['<?xml version="1.0" encoding="utf-8"?>', '<resources>']
    for name, value in strings.items():
        value = escape(value).replace("'", "\\'")
        content.append(f'    <string name="{name}">{value}</string>')
    content.append('</resources>\n')
    (target / 'strings.xml').write_text('\n'.join(content), encoding='utf-8')
print(f'Generated {len(strings)} complete English and Turkish strings.')
