from pathlib import Path
from zipfile import ZipFile
import re, sys, yaml
root=Path('finalbuild/Elytrix-help-basics/BMenu/menu/elytrix/help')
files=sorted(root.glob('help_basics*.yml')); assert len(files)==4
menus=[yaml.safe_load(p.read_text()) for p in files]
ids={m['id'] for m in menus};assert ids=={'elytrix:help_basics','elytrix:help_basics_2','elytrix:help_basics_3','elytrix:help_basics_4'}
with ZipFile(sys.argv[1]) as z:
 other={yaml.safe_load(z.read(n)).get('id') for n in z.namelist() if n.startswith('BMenu/menu/elytrix/') and n.endswith('.yml')}
 for m in menus:
  assert m['size']==54 and len(m['items'])>=12
  slots={}
  for opcode in m['animation'][0]['opcodes']:
   if 'st' not in opcode:continue
   key,indices=opcode['st'].split(' ',1);assert key in m['items']
   for index in map(int,indices.split(',')):
    assert 0<=index<54
    # Border may be intentionally replaced by page navigation.
    if index in slots:assert key in ('previous','next') and slots[index]=='purple'
    slots[index]=key
  for item in m['items'].values():
   for action in item.get('on_click',[]):
    if action.startswith('[open] '):assert action[7:] in (ids|other), action
  idx=['elytrix:help_basics','elytrix:help_basics_2','elytrix:help_basics_3','elytrix:help_basics_4'].index(m['id'])
  if idx:assert 'previous' in m['items']
  if idx<3:assert 'next' in m['items']
  assert 'back' in m['items'] and 'page' in m['items']
 print('YAML, IDs, slots, page links and external menu targets validated')
