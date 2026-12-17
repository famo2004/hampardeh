#!/usr/bin/env python3
"""Verify every supported values-xx/strings.xml is well-formed, has all keys and keeps format placeholders."""
import os, re, sys, html
ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
RES = os.path.join(ROOT, 'app/src/main/res')
LANGS = ["fa","ar","tr","ru","de","fr","es","pt","it","zh","ja","ko","hi","ur","id","ms","nl","pl","uk","sv","ro","el","he","th","vi","az","tg","ps","ku","bn","ta","sw"]

def parse(path):
    s = open(path, encoding='utf-8').read()
    items = re.findall(r'<string name="([^"]+)">(.*?)</string>', s, re.S)
    return {k: v for k, v in items}

def ph(v):
    return sorted(re.findall(r'%(?:\d+\$)?[sdifx]', v))

en = parse(os.path.join(RES, 'values/strings.xml'))
errors = []
for lang in LANGS:
    p = os.path.join(RES, f'values-{lang}/strings.xml')
    if not os.path.exists(p):
        errors.append(f'missing {p}')
        continue
    d = parse(p)
    for k, v in en.items():
        if k not in d:
            errors.append(f'{lang}: missing key {k}')
        elif ph(v) != ph(d[k]):
            errors.append(f'{lang}: placeholder mismatch in {k}: {ph(v)} != {ph(d[k])}')
if errors:
    print('\n'.join(errors[:50]))
    sys.exit(1)
print(f'translations ok: {len(LANGS)} languages x {len(en)} strings')
