from pathlib import Path
import json

# Source menu ID and commands are kept compatible with the uploaded BMenu archive.
P = [
 ('Первые шаги', [
 ('start','compass','Добро пожаловать', ['&fElytriX — сервер с выживанием и PvP.','&fЭтот раздел поможет освоиться по шагам.','&fЛистай страницы стрелками внизу.']),
 ('menu','nether_star','Главное меню',['&fЗдесь собраны основные разделы сервера.','&fКоманда: &#F8BEFB/menu'], '[open] elytrix:menu'),
 ('rtp','ender_pearl','Найди место для базы',['&fОткрой меню случайной телепортации.','&fОбычный вариант доступен всем.','&fПосле перемещения осмотрись: рядом','&fмогут оказаться другие игроки.','&fКоманда: &#F8BEFB/rtp'],'[open] elytrix:rtp'),
 ('resources','wooden_pickaxe','Добудь первые ресурсы',['&fСобери дерево, сделай верстак и инструменты.','&fНайди еду, уголь и железо.','&fНе носи все ценности с собой.']),
 ('shelter','oak_door','Построй убежище',['&fНайди подходящее место для своей базы.','&fПоставь сундуки и кровать, освещай вход.','&fПостройка сама по себе не защищена:','&fузнай о привате на следующей странице.']),
 ('home','red_bed','Сохрани точку дома',['&fВ безопасном месте введи &#F8BEFB/sethome [название]','&fВернуться: &#F8BEFB/home [название]','&fБез названия &#F8BEFB/home &fоткрывает меню.','&7Лимит точек зависит от привилегии.']),
 ('kit','chest','Стартовый набор',['&fПосмотри доступные наборы через &#F8BEFB/kit','&fПроверяй содержимое и условия получения','&fв меню перед использованием.'],'[player] kit'),
 ('spawn','lodestone','Возвращение на спавн',['&fКоманда &#F8BEFB/spawn &fпоможет вернуться.','&fПеред телепортацией убедись, что находишься','&fв безопасности; сохрани точку дома.']),
 ]),
 ('Приват и дом', [
 ('protect','wooden_axe','Зачем нужен приват',['&fЗащити свою территорию от чужих действий.','&fВыдели область и создай регион до того,','&fкак начнёшь хранить ценности в доме.']),
 ('wand','wooden_shovel','Выделение территории',['&fПолучи топор: &#F8BEFB//wand','&fЛКМ по блоку — первая точка.','&fПКМ по противоположному — вторая.','&fМежду точками образуется объём.']),
 ('height','scaffolding','Высота региона',['&fНе забудь про пространство над и под базой.','&fРасширить вверх: &#F8BEFB//expand <число> up','&fРасширить вниз: &#F8BEFB//expand <число> down','&7Пример: //expand 50 up'],),
 ('claim','golden_shovel','Создание привата',['&fПосле выделения введи:','&#F8BEFB/region claim <название>','&fПрочитай ответ сервера: он сообщит,','&fесли область нельзя занять.']),
 ('members','player_head','Друзья в регионе',['&fДобавить участника:','&#F8BEFB/region addmember <регион> <ник>','&fВыдавай доступ только тем, кому доверяешь.','&fУчастник может получить доступ к базе.']),
 ('home','red_bed','Управление домами',['&fСоздать: &#F8BEFB/sethome [название]','&fПереместиться: &#F8BEFB/home [название]','&fУдалить: &#F8BEFB/delhome <название>','&fПереименовать: &#F8BEFB/renamehome <старое> <новое>','&fПригласить: &#F8BEFB/invitehome <игрок> <название>']),
 ('check','spyglass','Проверь защиту',['&fПроверь, что стены и сундуки внутри региона.','&fНе забывай про крышу и подземные этажи.','&fУчитывай ограничения и сообщения сервера.']),
 ('storage','barrel','Безопасное хранение',['&fХрани ресурсы внутри защищённой территории.','&fНе сообщай координаты базы незнакомцам.','&fНе добавляй случайных игроков в регион.']),
 ]),
 ('Команды и общение', [
 ('chat','paper','Чаты сервера',['&fЛокальный чат: просто напиши сообщение.','&fГлобальный чат: &#F8BEFB!сообщение','&fУчитывай правила сервера при общении.']),
 ('private','writable_book','Личные сообщения',['&fНаписать: &#F8BEFB/msg <ник> <текст>','&fОтветить: &#F8BEFB/r <текст>','&fИгнорировать: &#F8BEFB/ignore <ник>']),
 ('teleport','ender_eye','Телепорт к игроку',['&fЗапрос: &#F8BEFB/tpa <ник>','&fОтправляй запрос только знакомым игрокам.','&fНезнакомый телепорт может быть ловушкой.']),
 ('menu','nether_star','Меню сервера',['&fВсе основные разделы рядом.','&fКоманда: &#F8BEFB/menu'],'[open] elytrix:menu'),
 ('help','knowledge_book','Помощь',['&fОткрой &#F8BEFB/help&f, чтобы вернуться к разделам.','&fТам есть справка по заработку и ивентам.'],'[open] elytrix:help'),
 ('rtp','ender_pearl','Случайный телепорт',['&fВыбери направление в меню &#F8BEFB/rtp&f.','&fВ исходном меню указаны дополнительные','&fварианты для определённых привилегий.'],'[open] elytrix:rtp'),
 ('community','map','Сообщества',['&fСайт: &#F8BEFBelytrix.pw','&fTelegram: &#F8BEFBt.me/elytrix_ru','&fDiscord: &#F8BEFBdsc.gg/elytrix']),
 ('safety','shield','Будь осторожен',['&fНикому не сообщай пароль от аккаунта.','&fНе переходи по подозрительным ссылкам.','&fПроверяй предложения и просьбы игроков.']),
 ]),
 ('Развитие и события', [
 ('earn','gold_ingot','Как заработать',['&fРесурсы можно продавать скупщику','&fили другим игрокам на аукционе.','&fДругие способы — в разделе заработка.'],'[open] elytrix:help_earnings'),
 ('seller','emerald','Скупщик ресурсов',['&fПродай подходящие ресурсы через &#F8BEFB/seller','&fЦены и доступные товары смотри в меню.'],'[player] seller'),
 ('auction','gold_nugget','Аукцион игроков',['&fОткрыть площадку: &#F8BEFB/ah','&fВыставить предмет в руке: &#F8BEFB/ah sell <цена>','&fПеред покупкой проверяй цену и предмет.'],'[player] ah'),
 ('shop','chest','Магазин предметов',['&fОткрой &#F8BEFB/shop &fи изучи ассортимент.','&fПроверяй цену и описание перед покупкой.'],'[player] shop'),
 ('events','nether_star','Ивенты сервера',['&fОткрой список событий через &#F8BEFB/event','&fВ нём можно узнать об активностях,','&fторговце и наградах.'],'[open] elytrix:events'),
 ('airdrop','ender_chest','Подготовка к аирдропу',['&fВозьми еду и подходящее снаряжение.','&fНа событии могут встретиться другие игроки.','&fЗаранее прочитай описание его механики.']),
 ('pvp','iron_sword','Безопасность в PvP',['&fСледи за здоровьем, едой и прочностью вещей.','&fНе рискуй ценностями, которые не готов потерять.','&fПеред выходом осмотрись и подготовься.']),
 ('free','honeycomb','Бесплатные бонусы',['&fУзнай о доступных бонусах через &#F8BEFB/free','&fПроверяй условия получения в меню.'],'[player] free'),
 ])
]

def q(s):return json.dumps(s,ensure_ascii=False)
def emit(page_index):
 title,cards=P[page_index]; ident='elytrix:help_basics'+('' if page_index==0 else '_'+str(page_index+1))
 lines=['# ElytriX: основы игры, страница '+str(page_index+1),f'id: {ident}','provider: default','type: chest','size: 54',f'title: {q("&#F8BEFB&lОсновы игры &8• &f"+str(page_index+1)+"/4")}','items:']
 def item(key,material,name,lore,action=None):
  lines.extend([f'  {key}:',f'    material: {material}',f'    name: {q(name)}'])
  if lore:
   lines.append('    lore:')
   for x in lore:lines.append('      - '+q(x))
  if action:
   lines.extend(['    on_click:',f'      - {q(action)}'])
   if action.startswith('[player] '):lines.append('      - "[close]"')
 for key,mat,name,desc,*action in cards:
  lore=['&8'+title,'']+['&7● '+x for x in desc]+(['','&8[&#F8BEFBЛКМ&8] &fОткрыть'] if action else [])
  item(key,mat,'&7« &#F8BEFB'+name+' &7»',lore,action[0] if action else None)
 item('back','black_dye','&7« &#F8BEFBМеню помощи &7»',['&fВернуться к разделам &#F8BEFB/help'], '[open] elytrix:help')
 if page_index>0:item('previous','arrow','&7« &#F8BEFBПредыдущая страница &7»',['&fВернуться: &#F8BEFB'+P[page_index-1][0]],'[open] elytrix:help_basics'+('' if page_index==1 else '_'+str(page_index)))
 if page_index<3:item('next','arrow','&7« &#F8BEFBСледующая страница &7»',['&fДалее: &#F8BEFB'+P[page_index+1][0]],'[open] elytrix:help_basics_'+str(page_index+2))
 item('page','book','&#F8BEFBСтраница &f'+str(page_index+1)+' &7/ &f4',['&fРаздел: &#F8BEFB'+title,'&7Используй стрелки для перехода.'])
 item('purple','purple_stained_glass_pane','&r',[]);item('black','black_stained_glass_pane','&r',[])
 lines += ['animation:','  - tick: 0','    opcodes:','      - st: black 0,1,2,3,4,5,6,7,8,9,17,18,26,27,35,36,44','      - st: purple 37,38,39,40,41,42,43,46,47,48,50,51,52','      - st: back 45','      - st: page 49']
 if page_index>0:lines.append('      - st: previous 46')
 if page_index<3:lines.append('      - st: next 53')
 for card,slot in zip(cards,[11,13,15,20,22,24,30,32]):lines.append(f'      - st: {card[0]} {slot}')
 return '\n'.join(lines)+'\n'
out=Path('finalbuild/Elytrix-help-basics/BMenu/menu/elytrix/help');out.mkdir(parents=True,exist_ok=True)
for i in range(4):
 path=out/('help_basics'+('' if not i else '_'+str(i+1))+'.yml');path.write_text(emit(i),encoding='utf8')
