#!/usr/bin/env python3
"""Fill translations for all supported languages from the English strings.xml using the public
Google Translate web endpoint. Existing manual translations are kept; missing keys are translated.
Only strings (no secrets) are sent. Re-runnable."""
import json, os, re, sys, time, urllib.parse, urllib.request, html

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
RES = os.path.join(ROOT, 'app/src/main/res')
LANGS = ["ar","tr","ru","de","fr","es","pt","it","zh","ja","ko","hi","ur","id","ms","nl","pl","uk","sv","ro","el","he","th","vi","az","tg","ps","ku","bn","ta","sw"]

def parse(path):
    out = {}
    s = open(path, encoding='utf-8').read()
    for m in re.finditer(r'<string name="([^"]+)">(.*?)</string>', s, re.S):
        name, body = m.group(1), m.group(2)
        body = body.replace('&lt;', '<').replace('&gt;', '>').replace('&amp;', '&').replace('&quot;', '"').replace('&#39;', "'")
        body = body.replace("\\'", "'").replace('\\"', '"').replace('\\n', '\n').replace('\\\\', '\\')
        out[name] = html.unescape(body).strip()
    return out

def android_escape(v):
    v = v.replace('\\', '\\\\').replace("'", "\\'").replace('"', '\\"').replace('\n', '\\n')
    v = v.replace('&', '&amp;').replace('<', '&lt;').replace('>', '&gt;')
    if v.startswith('@') or v.startswith('?'):
        v = '\\' + v
    return v

def placeholders(v):
    return sorted(re.findall(r'%(?:\d+\$)?[sdifx]', v))

def _request(text, lang):
    # clients5 endpoint has separate quota and returns a JSON list of segments.
    url = ('https://clients5.google.com/translate_a/t?client=dict-chrome-ex&sl=en&tl=' +
           urllib.parse.quote(lang) + '&q=' + urllib.parse.quote(text))
    req = urllib.request.Request(url, headers={'User-Agent': 'Mozilla/5.0'})
    raw = urllib.request.urlopen(req, timeout=60).read().decode('utf-8')
    data = json.loads(raw)
    if isinstance(data, list):
        parts = []
        for x in data:
            if isinstance(x, str):
                parts.append(x)
            elif isinstance(x, list) and x and isinstance(x[0], str):
                parts.append(x[0])
        return ''.join(parts)
    return ''

def translate_batch(strings, lang, depth=0):
    text = '\n'.join('ZXQJ%dQXZ %s' % (i, s) for i, s in enumerate(strings))
    for attempt in range(3):
        try:
            out = _request(text, lang)
            segs = re.split(r'ZXQJ(\d+)QXZ', out)
            res = {}
            for i in range(1, len(segs) - 1, 2):
                res[int(segs[i])] = segs[i + 1].strip()
            if len(res) == len(strings):
                return [res[i] for i in range(len(strings))]
            break
        except Exception:
            time.sleep(1.5 * (attempt + 1))
    if len(strings) > 1 and depth < 3:
        mid = len(strings) // 2
        a = translate_batch(strings[:mid], lang, depth + 1)
        b = translate_batch(strings[mid:], lang, depth + 1)
        if a is not None and b is not None:
            return a + b
    return None

def main():
    en = parse(os.path.join(RES, 'values/strings.xml'))
    keys = list(en.keys())
    for lang in LANGS:
        path = os.path.join(RES, f'values-{lang}/strings.xml')
        existing = parse(path) if os.path.exists(path) else {}
        manual = dict(existing)
        result = {}
        missing = []
        for k in keys:
            if k in manual:
                result[k] = manual[k]
            else:
                missing.append(k)
        if missing:
            got = {}
            chunks = []
            cur = []
            cur_len = 0
            for k in missing:
                L = len(en[k]) + 12
                if cur and cur_len + L > 2800:
                    chunks.append(cur)
                    cur = []
                    cur_len = 0
                cur.append(k)
                cur_len += L
            if cur:
                chunks.append(cur)
            for chunk in chunks:
                srcs = [en[k] for k in chunk]
                tr = translate_batch(srcs, lang)
                if tr is None:
                    tr = []
                    for s in srcs:
                        t = translate_batch([s], lang)
                        tr.append(t[0] if t else s)
                        time.sleep(0.4)
                for k, s, t in zip(chunk, srcs, tr):
                    if placeholders(s) != placeholders(t) or not t.strip():
                        t = s
                    got[k] = t
                time.sleep(0.6)
            for k in missing:
                result[k] = got.get(k, en[k])
        os.makedirs(os.path.dirname(path), exist_ok=True)
        lines = ['<resources>']
        for k in keys:
            lines.append(f'    <string name="{k}">{android_escape(result[k])}</string>')
        lines.append('</resources>')
        open(path, 'w', encoding='utf-8').write('\n'.join(lines) + '\n')
        print(f'{lang}: {len(result)} strings ({len(missing)} translated)', flush=True)

if __name__ == '__main__':
    main()
