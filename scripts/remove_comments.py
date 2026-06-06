import os

ROOT = 'src/main/java'


def strip_comments(text):
    out = []
    i = 0
    n = len(text)
    state = 'NORMAL'
    while i < n:
        c = text[i]
        if state == 'NORMAL':
            if c == '"':
                out.append(c)
                i += 1
                state = 'DOUBLE'
            elif c == "'":
                out.append(c)
                i += 1
                state = 'SINGLE'
            elif c == '/' and i+1 < n and text[i+1] == '/':
                i += 2
                state = 'LINE_COMMENT'
            elif c == '/' and i+1 < n and text[i+1] == '*':
                i += 2
                state = 'BLOCK_COMMENT'
            else:
                out.append(c)
                i += 1
        elif state == 'DOUBLE':
            out.append(c)
            if c == '\\' and i+1 < n:
                out.append(text[i+1]); i += 2
                continue
            if c == '"':
                state = 'NORMAL'
            i += 1
        elif state == 'SINGLE':
            out.append(c)
            if c == '\\' and i+1 < n:
                out.append(text[i+1]); i += 2
                continue
            if c == "'":
                state = 'NORMAL'
            i += 1
        elif state == 'LINE_COMMENT':
            if c == '\n':
                out.append(c)
                state = 'NORMAL'
            i += 1
        elif state == 'BLOCK_COMMENT':
            if c == '*' and i+1 < n and text[i+1] == '/':
                i += 2
                state = 'NORMAL'
            else:
                i += 1
    return ''.join(out)


modified = []
for dirpath, dirnames, filenames in os.walk(ROOT):
    for fname in filenames:
        if fname.endswith('.java'):
            path = os.path.join(dirpath, fname)
            with open(path, 'r', encoding='utf-8') as f:
                src = f.read()
            new = strip_comments(src)
            if new != src:
                with open(path, 'w', encoding='utf-8') as f:
                    f.write(new)
                modified.append(path)

print('Modified files:')
for p in modified:
    print(p)
