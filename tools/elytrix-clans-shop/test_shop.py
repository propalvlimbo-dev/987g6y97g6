import json, pathlib, yaml
p=pathlib.Path('finalbuild/ClanShop-TEST1/clan-shop.yml')
d=yaml.safe_load(p.read_text(encoding='utf-8')); items=d['items'];kits=d['kits']
assert len(items)==32 and list(kits)==['kit1','kit4','kit7','kit10']
levels=[]
for k,v in items.items():
 assert isinstance(v['price'],(int,float)) and v['price']>0 and 1<=v['level']<=10
 levels.append(v['level']);s=v['item-snapshot'];assert s['==']=='org.bukkit.inventory.ItemStack' and s['id']=='minecraft:'+v['material'].lower() and s['count']==v['amount'] and 1<=v['amount']<=64
 json.loads(s['components']['minecraft:custom_name'])
 if 'stored-enchant' in v:
  assert len(v['stored-enchant'])==1
  name,num=v['stored-enchant'][0].split(':');assert json.loads(s['components']['minecraft:stored_enchantments'])['minecraft:'+name]==int(num)
assert levels==sorted(levels)
for key,marker in [('potion_4','"executableitems:ei-id":"potion_voina"'),('totem_of_undying_2','"executableitems:ei-id":"totem2"'),('player_head','"elytrixitem:custom_item_id":"shar3"'),('player_head_2','"elytrixitem:custom_item_id":"shar4"')]:assert marker in items[key]['item-snapshot']['components']['minecraft:custom_data']
for key in ('player_head','player_head_2'):assert 'minecraft:profile' in items[key]['item-snapshot']['components'] and 'minecraft:custom_model_data' in items[key]['item-snapshot']['components']
assert 'minecraft:attribute_modifiers' in items['totem_of_undying_2']['item-snapshot']['components']
assert len(kits['kit1']['items'])==12 and len(kits['kit4']['items'])==13 and len(kits['kit7']['items'])==13 and len(kits['kit10']['items'])==14
for k,v in kits.items():
 for i in v['items']:
  s=i['item-snapshot'];assert s['id']=='minecraft:'+i['material'].lower() and s['count']==i['amount']
  if 'enchant' in i:
   ench=json.loads(s['components']['minecraft:enchantments'])
   for e in i['enchant']:
    name,num=e.split(':');assert ench['minecraft:'+name]==int(num)
assert items['netherite_ingot']['price'] >= items['netherite_scrap']['price']*2
assert items['netherite_pickaxe']['price']>items['netherite_ingot']['price']
assert 'potion:"minecraft:strong_swiftness"' in items['potion']['item-snapshot']['components']['minecraft:potion_contents']
print('YAML, 32 lots, prices, levels, snapshot IDs, custom metadata and 4 reconstructed kits: OK')
