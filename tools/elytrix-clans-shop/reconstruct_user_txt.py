#!/usr/bin/env python3
"""Reconstruct the user's pasted config over TEST1, preserving all listed items and kit semantics.
Only six new donation lot levels/prices are changed. Requires PyYAML.
"""
import json,pathlib,re,yaml
base=pathlib.Path('finalbuild/ClanShop-TEST1/clan-shop.yml')
d=yaml.safe_load(base.read_text(encoding='utf-8')); old=d['items']
keep=['arrow','cooked_beef','ender_pearl_2','iron_ingot_2','golden_apple','experience_bottle','golden_carrot','lapis','firework_rocket','gold_ingot_2','obsidian','diamond','book_unbreaking3','shulker_box','totem_of_undying','book_mending','potion_4','book_fortune3','totem_of_undying_2','netherite_scrap','player_head','netherite_ingot','netherite_pickaxe','potion','potion_2','potion_3']
items={k:old[k] for k in keep}
for key in ('potion','potion_2','potion_3'):
 items[key]['price']=100000.0;items[key]['level']=1;items[key]['item-snapshot']['components']['minecraft:max_stack_size']='64'
P='&x&F&8&B&E&F&B'
# Convert the pasted &-formatted text to a Minecraft text-component JSON string.
colors={'0':'black','1':'dark_blue','2':'dark_green','3':'dark_aqua','4':'dark_red','5':'dark_purple','6':'gold','7':'gray','8':'dark_gray','9':'blue','a':'green','b':'aqua','c':'red','d':'light_purple','e':'yellow','f':'white'}
def component(value):
 segments=[];style={'italic':False};buf=[]
 def flush():
  if buf:segments.append({'text':''.join(buf),**style});buf.clear()
 i=0
 while i<len(value):
  if value[i]=='&' and i+1<len(value):
   c=value[i+1].lower()
   if c=='x' and i+13<len(value) and all(value[i+2+j*2]=='&' and value[i+3+j*2] in '0123456789abcdefABCDEF' for j in range(6)):
    flush();style={'italic':False,'color':'#'+''.join(value[i+3+j*2] for j in range(6))};i+=14;continue
   if c in colors:flush();style={'italic':False,'color':colors[c]};i+=2;continue
   if c in 'lmnok':flush();style={**style,{'l':'bold','m':'strikethrough','n':'underlined','o':'italic','k':'obfuscated'}[c]:True};i+=2;continue
   if c=='r':flush();style={'italic':False};i+=2;continue
  buf.append(value[i]);i+=1
 flush();return json.dumps({'text':'','extra':segments},ensure_ascii=False,separators=(',',':'))
def add(key,mat,name,lore,ident,level,price,profile=None,glint=False):
 comp={'minecraft:custom_name':component(name),'minecraft:lore':'['+','.join(component(s) for s in lore)+']','minecraft:custom_data':'{PublicBukkitValues:{"elytrixitem:custom_item_id":"'+ident+'"'+(',"elytrixitem:rune_kills":0' if profile else '')+'}}'}
 if profile:comp['minecraft:profile']=profile;comp['minecraft:custom_model_data']='{floats:[3.0f]}'
 if glint:comp['minecraft:enchantment_glint_override']='1b'
 items[key]={'name':name,'material':mat,'amount':1,'price':float(price),'level':level,'editor':True,'lore':lore,'item-snapshot':{'==':'org.bukkit.inventory.ItemStack','DataVersion':4671,'id':'minecraft:'+mat.lower(),'count':1,'components':comp,'schema_version':1}}
add('fire_charge','FIRE_CHARGE','&7« &x&F&F&6&B&6&BВзрывная ловушка &7»',[
 P+'&l┃ &fТип: &x&F&F&6&B&6&BАртефакт',P+'&l┃ &fРадиус урона: &x&F&F&6&B&6&B3 блоков',P+'&l┃ &fДействует: &x&F&F&6&B&6&B20 секунд',P+'&l┃ ','&7● &fСоздаёт укреплённый метеоритный кратер','&7● &fНе позволяет выбраться из ловушки','&7● &fРезко выбрасывает игроков одним импульсом','&7● &fНажмите ПКМ для активации'],'explosive_trap',5,60000)
add('ender_eye','ENDER_EYE','&7« &x&8&C&5&1&9&6Анти-Пёрл &7»',[
 P+'&l┃ ',P+'&l┃ &fТип: &x&8&C&5&1&9&6Артефакт',P+'&l┃ &fРадиус: '+P+'15 блоков',P+'&l┃ &fДлительность: '+P+'30 секунд',P+'&l┃ &fПерезарядка: '+P+'60 секунд',P+'&l┃ ','&7● &fБлокирует эндер-жемчуг у чужих игроков','&7● &fНажмите ПКМ для активации'],'anti_pearl',6,90000)
profile1='{id:[I;-821077316,-1698221004,-2131607365,-621285806],name:"elytrix",properties:[{name:"textures",value:"eyJ0ZXh0dXJlcyI6eyJTS0lOIjp7InVybCI6Imh0dHBzOi8vdGV4dHVyZXMubWluZWNyYWZ0Lm5ldC90ZXh0dXJlLzE0NWZkMmMzNzM2YWY0YmQyODExMjk2NjYxZTBjYjQ5YmFiMmNmYTY1ZjVjOWU1OThhYTQzYmViZmExZWEzNjgifX19"}]}'
profile2='{id:[I;2108913084,947466616,-1954146913,-901255936],name:"elytrix",properties:[{name:"textures",value:"eyJ0ZXh0dXJlcyI6eyJTS0lOIjp7InVybCI6Imh0dHBzOi8vdGV4dHVyZXMubWluZWNyYWZ0Lm5ldC90ZXh0dXJlLzUxYjRiMjAxODlkOTAyYmM2YzNmYWJlMjNkOWY1Nzg2OTdmNTQ0Y2Y0MTUzMTc3ODczNzQxMTgzOTNkYTQifX19"}]}'
name1='&x&F&8&B&E&F&B«&x&F&5&B&E&F&B &x&F&2&B&E&F&BШ&x&E&E&B&F&F&Bа&x&E&B&B&F&F&Bр&x&E&8&B&F&F&B &x&E&5&B&F&F&BН&x&E&2&C&0&F&Bо&x&D&E&C&0&F&Bв&x&D&B&C&0&F&Bи&x&D&8&C&0&F&Bч&x&D&5&C&0&F&Bк&x&D&1&C&1&F&Bа&x&C&E&C&1&F&B &x&C&B&C&1&F&B»'
name2='&x&F&8&B&E&F&B«&x&F&4&B&E&F&B &x&F&0&B&F&F&BШ&x&E&C&B&F&F&Bа&x&E&8&B&F&F&Bр&x&E&4&B&F&F&B &x&D&F&C&0&F&BЗ&x&D&B&C&0&F&Bм&x&D&7&C&0&F&Bе&x&D&3&C&0&F&Bи&x&C&F&C&1&F&B &x&C&B&C&1&F&B»'
add('player_head_3','PLAYER_HEAD',name1,[P+'&l┃ ',P+'&l┃ &f+1 к урону',P+'&l┃ &f+2 к броне',P+'&l┃ ',P+'&l┃ &fПробуждение: '+P+'0/5 &fубийств',P+'&l┃ &fПосле: '+P+'Скорость I&7, '+P+'Огнестойкость I',P+'&l┃ ','&7● &fРаботает во второй руке'],'shar1',4,100000,profile1)
add('player_head_2','PLAYER_HEAD',name2,[P+'&l┃ ',P+'&l┃ &f+1 к урону',P+'&l┃ &f+1 к броне',P+'&l┃ &f+2 к здоровью',P+'&l┃ &cМинус: '+P+'5% шанс отравления после удара',P+'&l┃ ',P+'&l┃ &fПробуждение: '+P+'0/10 &fубийств',P+'&l┃ &fПосле: '+P+'Сила I&7, '+P+'Скорость I&7, '+P+'Огнестойкость I',P+'&l┃ ','&7● &fРаботает во второй руке'],'shar2',6,180000,profile2)
name3='&x&F&8&B&E&F&B«&x&F&5&B&E&F&B &x&F&2&B&E&F&BТ&x&F&0&B&F&F&Bо&x&E&D&B&F&F&Bт&x&E&A&B&F&F&Bе&x&E&7&B&F&F&Bм&x&E&4&B&F&F&B &x&E&2&C&0&F&Bд&x&D&F&C&0&F&Bо&x&D&C&C&0&F&Bк&x&D&9&C&0&F&Bт&x&D&6&C&0&F&Bо&x&D&3&C&0&F&Bр&x&D&1&C&1&F&Bа&x&C&E&C&1&F&B &x&C&B&C&1&F&B»'
name4='&x&F&8&B&E&F&B«&x&F&5&B&E&F&B &x&F&2&B&E&F&BТ&x&F&0&B&F&F&Bо&x&E&D&B&F&F&Bт&x&E&A&B&F&F&Bе&x&E&7&B&F&F&Bм&x&E&4&B&F&F&B &x&E&2&C&0&F&Bв&x&D&F&C&0&F&Bа&x&D&C&C&0&F&Bр&x&D&9&C&0&F&Bд&x&D&6&C&0&F&Bе&x&D&3&C&0&F&Bн&x&D&1&C&1&F&Bа&x&C&E&C&1&F&B &x&C&B&C&1&F&B»'
add('totem_of_undying_3','TOTEM_OF_UNDYING',name3,[P+'&l┃ ',P+'&l┃ &fУсловие: '+P+'В левой руке',P+'&l┃ &fБонус: '+P+'+4 к макс. здоровью',P+'&l┃ '],'totem2',7,115000,glint=True)
add('totem_of_undying_4','TOTEM_OF_UNDYING',name4,[P+'&l┃ ',P+'&l┃ &fУсловие: '+P+'В левой руке',P+'&l┃ &fБонус: '+P+'+3 к броне',P+'&l┃ &fБонус: '+P+'+2 к урону',P+'&l┃ '],'totem4',8,220000,glint=True)
# Preserve the order from the user's pasted config, including keys that no longer mean the same item.
order=keep+['fire_charge','ender_eye','player_head_3','totem_of_undying_3','totem_of_undying_4','player_head_2']
d['items']={k:items[k] for k in order}
out=pathlib.Path('finalbuild/ElytrixClans-shop-TEST2.txt')
out.write_text('# Ассортимент ElytrixClans: текущие предметы, уровни и цены.\n'+yaml.safe_dump(d,allow_unicode=True,sort_keys=False,width=180),encoding='utf-8')
assert len(d['items'])==32
for k in ('potion','potion_2','potion_3'):assert d['items'][k]['level']==1
for k,id in [('fire_charge','explosive_trap'),('ender_eye','anti_pearl'),('player_head_3','shar1'),('player_head_2','shar2'),('totem_of_undying_3','totem2'),('totem_of_undying_4','totem4')]:assert f'"elytrixitem:custom_item_id":"{id}"' in d['items'][k]['item-snapshot']['components']['minecraft:custom_data']
for x in d['items'].values():assert x['item-snapshot']['id']=='minecraft:'+x['material'].lower() and x['amount']==x['item-snapshot']['count']
assert yaml.safe_load(out.read_text(encoding='utf-8'))==d
print('OK: 32 items, 6 custom IDs, 4 kits, potion levels, YAML roundtrip.')
