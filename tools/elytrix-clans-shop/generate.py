#!/usr/bin/env python3
"""Standalone assortment proposal from the pasted ElytrixClans configuration.
Run with PyYAML. Reconstructed custom snapshots must be tested on a matching server.
"""
import json, pathlib, yaml
PINK='&x&F&8&B&E&F&B'
# category is documentation only; fields written match the supplied schema.
rows=[
# level, category, id, Russian name, material, amount, total price
(1,'pvp','arrow','Стрелы','ARROW',64,4000),
(1,'pve','cooked_beef','Стейк','COOKED_BEEF',32,8000),
(1,'pvp','ender_pearl_2','Жемчуг Края','ENDER_PEARL',8,10000),
(1,'pve','iron_ingot_2','Железные слитки','IRON_INGOT',16,12000),
(2,'pvp','golden_apple','Золотые яблоки','GOLDEN_APPLE',8,24000),
(2,'pve','experience_bottle','Пузырьки опыта','EXPERIENCE_BOTTLE',16,4000),
(2,'pvp','cobweb','Паутина','COBWEB',8,12000),
(2,'pve','golden_carrot','Золотая морковь','GOLDEN_CARROT',16,14000),
(3,'pvp','potion','Зелье скорости II','POTION',1,6000),
(3,'pve','lapis','Лазурит','LAPIS_LAZULI',32,8000),
(3,'pvp','potion_2','Зелье силы II','POTION',1,8000),
(3,'pve','firework_rocket','Фейерверки','FIREWORK_ROCKET',16,8000),
(4,'pvp','potion_3','Зелье огнестойкости','POTION',1,7000),
(4,'pve','gold_ingot_2','Золотые слитки','GOLD_INGOT',8,12000),
(4,'pvp','obsidian','Обсидиан','OBSIDIAN',16,16000),
(4,'pve','diamond','Алмазы','DIAMOND',8,28000),
(5,'pvp','splash_healing','Взрывное зелье лечения II','SPLASH_POTION',1,9000),
(5,'pve','book_unbreaking3','Книга «Прочность III»','ENCHANTED_BOOK',1,75000),
(5,'pvp','end_crystal_2','Кристаллы Края','END_CRYSTAL',4,22000),
(5,'pve','shulker_box','Шалкер','SHULKER_BOX',1,65000),
(6,'pvp','totem_of_undying','Тотем бессмертия','TOTEM_OF_UNDYING',1,35000),
(6,'pve','book_mending','Книга «Починка»','ENCHANTED_BOOK',1,125000),
(7,'pvp','potion_4','« Зелье Войны »','POTION',1,40000),
(7,'pve','book_fortune3','Книга «Удача III»','ENCHANTED_BOOK',1,140000),
(7,'pvp','totem_of_undying_2','« Тотем доктора »','TOTEM_OF_UNDYING',1,115000),
(7,'pve','netherite_scrap','Обломки незерита','NETHERITE_SCRAP',2,110000),
(8,'pvp','enchanted_golden_apple','Зачарованное золотое яблоко','ENCHANTED_GOLDEN_APPLE',1,75000),
(8,'pve','elytra_2','Элитры','ELYTRA',1,230000),
(9,'pvp','player_head','« Шар Солнца »','PLAYER_HEAD',1,400000),
(9,'pve','netherite_ingot','Незеритовый слиток','NETHERITE_INGOT',1,260000),
(10,'pvp','player_head_2','« Шар Шалкера »','PLAYER_HEAD',1,480000),
(10,'pve','netherite_pickaxe','Незеритовая кирка','NETHERITE_PICKAXE',1,350000),
]
def text_component(s,color='#F8BEFB'):
 return json.dumps({'text':'','extra':[{'bold':False,'color':color,'italic':False,'obfuscated':False,'strikethrough':False,'text':s,'underlined':False}]},ensure_ascii=False,separators=(',',':'))
def snap(material,amount,name=None,components=None):
 comp=dict(components or {})
 if name is not None:comp['minecraft:custom_name']=text_component(name)
 s={'==':'org.bukkit.inventory.ItemStack','DataVersion':4671,'id':'minecraft:'+material.lower(),'count':amount}
 if comp:s['components']=comp
 s['schema_version']=1
 return s
books={'book_unbreaking3':'unbreaking:3','book_mending':'mending:1','book_fortune3':'fortune:3'}
potions={'potion':('SWIFTNESS','strong_swiftness',False,True),'potion_2':('STRENGTH','strong_strength',False,True),'potion_3':('FIRE_RESISTANCE','long_fire_resistance',True,False),'splash_healing':('HEALING','strong_healing',False,True)}
profiles={
'player_head':'{id:[I;-2098473934,472789801,-1214757364,-1409783097],name:"elytrix",properties:[{name:"textures",value:"eyJ0ZXh0dXJlcyI6eyJTS0lOIjp7InVybCI6Imh0dHBzOi8vdGV4dHVyZXMubWluZWNyYWZ0Lm5ldC90ZXh0dXJlL2I4OTA0MjA4MmJiN2E3NjE4Yjc4NGVlNzYwNWExMzRjNTg4MzRlMjFlMzc0Yzg4ODkzNzE2MTA1N2Y2YzcifX19"}]}',
'player_head_2':'{id:[I;1788948088,1414872084,-1180109754,750353639],name:"elytrix",properties:[{name:"textures",value:"eyJ0ZXh0dXJlcyI6eyJTS0lOIjp7InVybCI6Imh0dHBzOi8vdGV4dHVyZXMubWluZWNyYWZ0Lm5ldC90ZXh0dXJlLzI1YzRkMjRhZmZkZDQ4MTAyNjIwMzYxNTI3ZDIxNTZlMThjMjIzYmFlNTE4OWFjNDM5ODE1NjQzZjNjZmY5ZCJ9fX0="}]}'}
lores={
'player_head':['┃','┃ +4 к урону','┃ -2 к броне','┃ Минус: 10% шанс загореться после удара (сквозь огнестойкость)','┃','┃ Пробуждение: 0/15 убийств','┃ После: Сила I, Скорость II, Огнестойкость I','┃','● Работает во второй руке'],
'player_head_2':['┃','┃ +2 к урону','┃ +3 к броне','┃ +2 к здоровью','┃ -30% скорости','┃','┃ Пробуждение: 0/20 убийств','┃ После: Сила II, Скорость II, Огнестойкость I','┃','● Работает во второй руке'],
'totem_of_undying_2':['┃','┃ Условие: В левой руке','┃ Бонус: +4 к макс. здоровью','┃']}
def lore_components(lines):return '['+','.join(text_component(s) for s in lines)+']'
items={}
for level,category,key,name,material,count,price in rows:
 entry={'name':PINK+name,'material':material,'amount':count,'price':float(price),'level':level,'editor':True};comp={}
 if key in books:
  k,n=books[key].split(':');entry['stored-enchant']=[books[key]];comp['minecraft:stored_enchantments']=json.dumps({'minecraft:'+k:int(n)},separators=(',',':'))
 if key in potions:
  p,pid,extended,upgraded=potions[key];entry.update({'potion-type':p,'potion-extended':extended,'potion-upgraded':upgraded});comp['minecraft:potion_contents']='{potion:"minecraft:'+pid+'"}'
 if key=='potion_4':
  entry.update({'potion-effects':['INCREASE_DAMAGE:1:1800','SPEED:1:1800','FIRE_RESISTANCE:0:9600'],'effect':'INCREASE_DAMAGE','amplifier':2,'duration':9,'potion-color':'199,242,0'})
  comp.update({'minecraft:max_stack_size':'64','minecraft:potion_contents':'{custom_color:13103616,custom_effects:[{amplifier:1b,duration:1800,id:"minecraft:strength",show_icon:1b},{amplifier:1b,duration:1800,id:"minecraft:speed",show_icon:1b},{duration:9600,id:"minecraft:fire_resistance",show_icon:1b}],potion:"minecraft:water"}','minecraft:custom_data':'{PublicBukkitValues:{"executableitems:ei-id":"potion_voina","score:usage":1}}'})
 if key=='totem_of_undying_2':
  entry.update({'lore':[PINK+s for s in lores[key]],'enchant':['feather_falling:6'],'flags':['HIDE_ENCHANTS','HIDE_ATTRIBUTES']})
  comp.update({'minecraft:attribute_modifiers':'[{amount:4.0d,id:"minecraft:29f6243e-09ad-4a4b-b98e-fd0a3118a624",operation:"add_value",slot:"offhand",type:"minecraft:max_health"}]','minecraft:lore':lore_components(lores[key]),'minecraft:tooltip_display':'{hidden_components:["minecraft:enchantments","minecraft:attribute_modifiers"]}','minecraft:enchantments':'{"minecraft:feather_falling":6}','minecraft:custom_data':'{PublicBukkitValues:{"executableitems:ei-id":"totem2","score:usage":1}}'})
 if key in profiles:
  entry['lore']=[PINK+s for s in lores[key]]; cid='shar3' if key=='player_head' else 'shar4'
  comp.update({'minecraft:profile':profiles[key],'minecraft:lore':lore_components(lores[key]),'minecraft:custom_model_data':'{floats:[3.0f]}','minecraft:custom_data':'{PublicBukkitValues:{"elytrixitem:custom_item_id":"'+cid+'","elytrixitem:rune_kills":0}}'})
 entry['item-snapshot']=snap(material,count,name,comp);items[key]=entry

def kit_item(mat,amount=1,ench=(),potion=None):
 d={'material':mat,'amount':amount};comp={}
 if ench:
  d['enchant']=list(ench);comp['minecraft:enchantments']=json.dumps({'minecraft:'+x.split(':')[0]:int(x.split(':')[1]) for x in ench},separators=(',',':'))
 if potion:
  kind,pid,extended,upgraded=potion;d.update({'potion-type':kind,'potion-extended':extended,'potion-upgraded':upgraded});comp['minecraft:potion_contents']='{potion:"minecraft:'+pid+'"}'
 d['item-snapshot']=snap(mat,amount,None,comp);return d
P=[('STRENGTH','strong_strength',False,True),('SPEED','strong_swiftness',False,True),('FIRE_RESISTANCE','long_fire_resistance',True,False)]
def armor(prefix,ench,boots):
 return [kit_item(prefix+'_HELMET',ench=ench),kit_item(prefix+'_CHESTPLATE',ench=ench),kit_item(prefix+'_LEGGINGS',ench=ench),kit_item(prefix+'_BOOTS',ench=boots)]
kit1=armor('DIAMOND',['protection:3','unbreaking:3'],['feather_falling:3','protection:3','unbreaking:3'])+[kit_item('DIAMOND_SWORD',ench=['sharpness:3','unbreaking:3']),kit_item('BOW',ench=['power:3','unbreaking:3']),kit_item('ARROW',64),kit_item('GOLDEN_APPLE',8),kit_item('COOKED_BEEF',64)]
kit4=armor('DIAMOND',['protection:4','unbreaking:3'],['feather_falling:4','protection:4','unbreaking:3'])+[kit_item('DIAMOND_SWORD',ench=['fire_aspect:2','sharpness:4','unbreaking:3']),kit_item('BOW',ench=['power:4','punch:1','unbreaking:3']),kit_item('ARROW',64),kit_item('GOLDEN_APPLE',16),kit_item('ENDER_PEARL',8),kit_item('EXPERIENCE_BOTTLE',32)]
kit7=armor('DIAMOND',['mending:1','protection:4','unbreaking:3'],['feather_falling:4','mending:1','protection:4','unbreaking:3'])+[kit_item('DIAMOND_SWORD',ench=['fire_aspect:2','mending:1','sharpness:5','unbreaking:3']),kit_item('DIAMOND_PICKAXE',ench=['efficiency:5','mending:1','unbreaking:3']),kit_item('TOTEM_OF_UNDYING',2),kit_item('END_CRYSTAL',8),kit_item('OBSIDIAN',16),kit_item('GOLDEN_APPLE',32)]
kit10=[kit_item('NETHERITE_HELMET',ench=['mending:1','protection:4','respiration:3','unbreaking:3']),kit_item('NETHERITE_CHESTPLATE',ench=['mending:1','protection:4','unbreaking:3']),kit_item('NETHERITE_LEGGINGS',ench=['blast_protection:4','mending:1','protection:4','unbreaking:3']),kit_item('NETHERITE_BOOTS',ench=['feather_falling:4','mending:1','protection:4','unbreaking:3']),kit_item('NETHERITE_SWORD',ench=['fire_aspect:2','looting:3','mending:1','sharpness:5','unbreaking:3']),kit_item('NETHERITE_AXE',ench=['efficiency:5','mending:1','sharpness:5','unbreaking:3']),kit_item('ELYTRA',ench=['mending:1','unbreaking:3']),kit_item('FIREWORK_ROCKET',32),kit_item('TOTEM_OF_UNDYING',4),kit_item('END_CRYSTAL',16),kit_item('GOLDEN_APPLE',64)]
kits={}
for level,material,price,cooldown,contents in [(1,'WHITE_SHULKER_BOX',200000,900,kit1),(4,'LIGHT_BLUE_SHULKER_BOX',550000,1800,kit4),(7,'PURPLE_SHULKER_BOX',1100000,2700,kit7),(10,'BLACK_SHULKER_BOX',2400000,3600,kit10)]:
 kits['kit'+str(level)]={'name':'&#F8BEFBНабор '+str(level)+' Уровня','material':material,'price':price,'level':level,'cooldown':cooldown,'items':contents+[kit_item('POTION',potion=p) for p in P]}
out=pathlib.Path('finalbuild/ClanShop-TEST1/clan-shop.yml');out.parent.mkdir(parents=True,exist_ok=True)
out.write_text('# Предложение ассортимента ElytrixClans. Сохраните резервную копию перед заменой.\n# PvP и PvE позиции чередуются внутри уровней; цена указана за весь лот.\n'+yaml.safe_dump({'items':items,'kits':kits},allow_unicode=True,sort_keys=False,width=180),encoding='utf-8')
print('Wrote',out,'items:',len(items),'pvp:',sum(r[1]=='pvp' for r in rows),'pve:',sum(r[1]=='pve' for r in rows))
