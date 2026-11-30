#!/usr/bin/env python3
"""Update only six identified items in the user's current ElytrixClans YAML.
Usage: python3 apply_donate_levels.py /path/to/your-shop.yml [--dry-run]
No third-party modules needed; formatting, item snapshots and kits are left intact.
"""
import argparse
import os
import re
import shutil
import sys
import tempfile
from pathlib import Path

# Key: expected real custom-item ID, level, total lot price.
CHANGES = {
    'fire_charge': ('explosive_trap', 5, 60000),
    'ender_eye': ('anti_pearl', 6, 90000),
    'player_head_3': ('shar1', 4, 100000),
    'totem_of_undying_3': ('totem2', 7, 115000),
    'totem_of_undying_4': ('totem4', 8, 220000),
    'player_head_2': ('shar2', 6, 180000),
}

def updated(text):
    eol = '\r\n' if '\r\n' in text else '\n'
    lines = text.splitlines(keepends=True)
    top = [i for i, line in enumerate(lines) if re.fullmatch(r'items:\s*(?:#.*)?\r?\n?', line)]
    if len(top) != 1:
        raise ValueError('Expected exactly one top-level items: section')
    start = top[0] + 1
    end = next((i for i in range(start, len(lines)) if re.match(r'^[^\s#][^\r\n]*:', lines[i])), len(lines))
    matches = {}
    for i in range(start, end):
        m = re.match(r'^  ([A-Za-z0-9_-]+):\s*(?:#.*)?\r?\n?$', lines[i])
        if m:
            if m.group(1) in matches:
                raise ValueError('Duplicate item key: ' + m.group(1))
            matches[m.group(1)] = i
    bounds = sorted(matches.values()) + [end]
    changes = []
    for key, (item_id, level, price) in CHANGES.items():
        if key not in matches:
            raise ValueError('Missing item: ' + key)
        a = matches[key]
        b = next(i for i in bounds if i > a)
        block = ''.join(lines[a:b])
        if not re.search(r'elytrixitem:custom_item_id["\']?\s*:\s*["\']' + re.escape(item_id) + r'["\']', block):
            raise ValueError(f'{key}: expected ElytrixItem ID {item_id}, refusing to modify another item')
        for field, value in (('level', str(level)), ('price', str(price) + '.0')):
            candidates = [i for i in range(a + 1, b) if re.match(r'^    ' + field + r':\s*[^\s#]+\s*(?:#.*)?\r?\n?$', lines[i])]
            if len(candidates) != 1:
                raise ValueError(f'{key}: expected exactly one {field} field')
            i = candidates[0]
            old = lines[i].rstrip('\r\n')
            match = re.fullmatch(r'(    '+field+r':\s*)[^\s#]+(\s*(?:#.*)?)', old)
            lines[i] = match.group(1) + value + match.group(2) + (eol if lines[i].endswith(('\r','\n')) else '')
        changes.append((key, item_id, level, price))
    return ''.join(lines), changes

def main():
    ap=argparse.ArgumentParser(description='Изменить уровни и цены шести донатных предметов, не затрагивая остальные данные.')
    ap.add_argument('file',type=Path,help='ваш существующий YAML-файл магазина')
    ap.add_argument('--dry-run',action='store_true',help='только проверить, без изменения файла')
    args=ap.parse_args()
    try:
        with args.file.open('r',encoding='utf-8',newline='') as f: original=f.read()
        result, changes=updated(original)
        for key,ident,level,price in changes: print(f'{key} ({ident}): уровень {level}, цена {price:,}'.replace(',',' '))
        if args.dry_run:
            print('Проверка успешна; файл не изменён.');return
        backup=args.file.with_name(args.file.name+'.before-donate-update.bak')
        if backup.exists():raise ValueError(f'Backup already exists: {backup}; move it aside first')
        shutil.copy2(args.file,backup)
        fd,tmp=tempfile.mkstemp(prefix='.'+args.file.name+'.',dir=str(args.file.parent))
        try:
            with os.fdopen(fd,'w',encoding='utf-8',newline='') as f:f.write(result)
            os.chmod(tmp,args.file.stat().st_mode & 0o777)
            os.replace(tmp,args.file)
        finally:
            if os.path.exists(tmp):os.unlink(tmp)
        print('Готово. Резервная копия:',backup)
    except (OSError,ValueError) as exc:
        print('Ошибка, конфиг не изменён:',exc,file=sys.stderr);sys.exit(1)
if __name__=='__main__':main()
