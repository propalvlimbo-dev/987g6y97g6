import importlib.util,pathlib
p=pathlib.Path('finalbuild/ClanShop-donate-update/apply_donate_levels.py')
spec=importlib.util.spec_from_file_location('shop_update',p);m=importlib.util.module_from_spec(spec);spec.loader.exec_module(m)
header='# сохранённый комментарий\nitems:\n'
blocks=[]
for key,(ident,level,price) in m.CHANGES.items():
 blocks.append(f'''  {key}:
    name: 'Исходный предмет'
    price: 100000.0 # цена
    level: 1
    item-snapshot:
      components:
        minecraft:custom_data: '{{PublicBukkitValues:{{"elytrixitem:custom_item_id":"{ident}"}}}}'
''')
source=header+''.join(blocks)+'''  potion:
    price: 100000.0
    level: 1
kits:
  kit1:
    price: 200000
'''
out,changes=m.updated(source)
assert len(changes)==6 and out.endswith('  potion:\n    price: 100000.0\n    level: 1\nkits:\n  kit1:\n    price: 200000\n')
expected=source
for key,(_,level,price) in m.CHANGES.items():
 old=next(x for x in blocks if x.startswith('  '+key+':'))
 new=old.replace('price: 100000.0 # цена',f'price: {price}.0 # цена').replace('level: 1',f'level: {level}')
 expected=expected.replace(old,new)
assert out==expected
assert m.updated(out)[0]==out
try:m.updated(source.replace('"shar2"','"shar4"'))
except ValueError:pass
else:raise AssertionError('Wrong identity accepted')
try:m.updated(source.replace('  fire_charge:', '  other:'))
except ValueError:pass
else:raise AssertionError('Missing item accepted')
crlf=source.replace('\n','\r\n');assert m.updated(crlf)[0].count('\r\n')==crlf.count('\r\n')
print('Verified 6 identities and values; other items, potion, snapshots, kits and line endings unchanged; mismatch fails closed.')
