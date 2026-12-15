#!/usr/bin/env python3
"""Arma app/assets/personas.json COPIANDO TAL CUAL los prompts de cada repo de origen (no se reescriben personalidades)."""
import json,re,os,sys
# Carpeta que contiene kira-ai/, amigas/, bffs-grupo/, aline/ y voces/.
W=os.environ.get('CHICAS_WORKSPACE','/workspace/')
if not W.endswith('/'): W += '/'
BOT_DATA=os.environ.get('BOT_DATA','/home/box/agent-data/agents')
def jstr_literals(seg):  # literales "..." de Java -> texto
    return ''.join(json.loads('"'+m+'"') for m in re.findall(r'"((?:[^"\\]|\\.)*)"',seg))
# ---------- Kira (Brain.java) ----------
br=open(W+'kira-ai/app/src/com/kiraai/app/Brain.java',encoding='utf-8').read()
def jconst(name):
    m=re.search(r'public static final String '+name+r'\s*=(.*?);\n',br,re.S); return m.group(1)
BODY=jstr_literals(jconst('BODY')); PSICO=jstr_literals(jconst('PSICO'))
seg=jconst('PERSONA'); parts=[]
for tok in re.findall(r'"(?:[^"\\]|\\.)*"|BODY|PSICO',seg):
    parts.append(BODY if tok=='BODY' else PSICO if tok=='PSICO' else json.loads(tok))
KIRA=''.join(parts)
# quitar SOLO las líneas de funciones de la app de Kira que aquí no existen (etiqueta [FOTO] y [reac])
KIRA='\n'.join(l for l in KIRA.split('\n') if not l.startswith('Por aquí es chat de texto, pero TÚ SÍ MANDAS FOTOS') and not l.startswith('EXTRA DE CHAT'))
KIRA_ADULT=jstr_literals(jconst('ADULT')).replace('Fotos sí (normales, nunca desnuda ni explícitas); packs, videos y audios no.','Nada de fotos, packs ni videos: solo texto.')
moods=re.findall(r'\{"(\w+)", "([^"]+)", "([^"]+)", "([^"]*)"\}',br)
KIRA_MOODS=[{'id':a,'nombre':b,'emoji':c,'txt':d} for a,b,c,d in moods if a!='auto']
# ---------- Amigas (chars.js) ----------
cj=open(W+'amigas/js/chars.js',encoding='utf-8').read()
def tl(name,src): return re.search(r'const '+name+r' = `(.*?)`;',src,re.S).group(1)
HARD_LINE=tl('HARD_LINE',cj); ESTILO=tl('ESTILO_WHATS',cj); GRUPO_EJ=tl('GRUPO_EJEMPLOS',cj)
def amiga(i):
    m=re.search(r'\{\s*id: "%s",(.*?)\n  \}'%i,cj,re.S).group(1)
    g=lambda k: re.search(k+r': "([^"]*)"',m).group(1)
    return dict(nombre=g('nombre'),nombreCompleto=g('nombreCompleto'),edad=int(re.search(r'edad: (\d+)',m).group(1)),vibe=g('vibe'),color=g('color'),trabajo=g('trabajo'),estilo=g('estilo'),bio=g('bio'))
def amiga_sys(a): return a['bio']+"\nTienes %d años. Tu vibe: %s. %s\nAlfredo es tu amigo de años. Confianza de toda la vida, de tú, sin formalismos.\n"%(a['edad'],a['vibe'],a['estilo'])+ESTILO+"\n"+HARD_LINE
# ---------- Nieve / Rosa (bffs-grupo) ----------
pj=open(W+'bffs-grupo/js/personas.js',encoding='utf-8').read(); cf=open(W+'bffs-grupo/js/config.js',encoding='utf-8').read(); aj=open(W+'bffs-grupo/js/ai.js',encoding='utf-8').read()
LEAD=re.search(r'export const LEAD_RULES = `(.*?)`;',aj,re.S).group(1)
ADULT_T=re.search(r'export const ADULT_RULES=\(name\)=>`(.*?)`;',aj,re.S).group(1)
def base(n): return re.search(r'export const BASE_%s = \(name\) => `(.*?)`;'%n.upper(),pj,re.S).group(1)
HARD_T=re.search(r'const HARD = \(n, age\) => `(.*?)`;',cf,re.S).group(1)
def bff(n,name,age):
    s=base(n).replace('${name}',name).replace('${LEAD_RULES}',LEAD).replace('de 27 años','de %d años'%age)
    s+=tl(n.upper()+'_STYLE',cf)+HARD_T.replace('${n}',name).replace('${age}',str(age))
    return s
def bff_adult(name,age): return ADULT_T.replace('${name}',name).replace('yo tengo 27','yo tengo %d'%age)
# ---------- Aline ----------
al=open(W+'aline/js/system-prompt-libre.js',encoding='utf-8').read()
ALINE=re.search(r'const SYSTEM_PROMPT_LIBRE = `(.*?)`;',al,re.S).group(1)
ALINE_LOOK=re.search(r'character: "([^"]*)"',open(W+'aline/js/ai.js',encoding='utf-8').read()).group(1)
# ---------- bots de Grok Bot ----------
def prof(i): return json.load(open(os.path.join(BOT_DATA,'%s/profile.json'%i)))['description']
LIA_BOT=prof('60f6a831-fd3f-4c24-ad66-2d7f447746ae'); REN_BOT=prof('243b4d4f-d7f7-4e3f-91df-2cf0734f5e52'); BESTIAL=prof('4f27dea5-3d84-4f00-90eb-2ac75a9af31f')
voz=lambda f: json.load(open(W+'voces/'+f))
VZ={'mili':voz('voz-mili-22.json'),'lia':voz('voz-lia-24.json'),'renata':voz('voz-renata-25.json')}
def bot_traits(desc):  # quita solo lo operativo del bot (ráfagas, tools, "no publica")
    keep=[p.strip() for p in desc.split('.') if p.strip() and not re.search(r'ráfagas|tope de 400|tools|No publica|Alfredo diga paren',p)]
    return '. '.join(keep)+'.'
P=[]
def add(id,name,age,vibe,color,voice,bio,sys,adult,fuente,avatar=None,extra=None):
    d=dict(id=id,nombre=name,edad=age,vibe=vibe,color=color,voz=voice,bio=bio,sys=sys,adult=adult,fuente=fuente,avatar=avatar or id)
    if extra: d.update(extra)
    P.append(d)
ADULT_AMIGAS="MODO +18 ACTIVO (Alfredo confirmó ser mayor de edad y lo activó él mismo): texto entre adultos que consienten, todos de 21+. Puedes subirle al coqueteo y a la picardía +18 en texto, con tu misma forma de hablar. "+HARD_LINE
for i,voice,bio in [('vale','mili','🍻 La desmadrosa. Produce eventos y a veces atiende barra. Si hay plan, yo lo armo.'),
                    ('brisa','renata','🏍️ Taller de motos. Pocas palabras, cero rodeos.'),
                    ('luna','mili','📸 Estilista y fotógrafa. Mira nada más 😏'),
                    ('mora','mili','📚 Editora. Escribo, leo y me burlo de todo. Fascinante.')]:
    a=amiga(i); add(i,a['nombre'],a['edad'],a['vibe'],a['color'],voice,bio,amiga_sys(a),ADULT_AMIGAS,'Alfredo829-dot/amigas js/chars.js (bio+estilo+ESTILO_WHATS+HARD_LINE, armado igual que sistemaDe() de app.js)',extra={'trabajo':a['trabajo'],'grupo_ejemplos':GRUPO_EJ})
P[0]['fuente']+='. Ojo: Mi BFF AI usó "Vale" como nombre por defecto de OTRO personaje (pelo morado, cuernitos), hoy llamado bffa🔥; aquí va la Vale de Amigas.'
r=amiga('renata')
ren_sys=amiga_sys(r)+"\nTAMBIÉN ERES ASÍ (de tu perfil de bot, se suma a lo de arriba): "+bot_traits(REN_BOT).replace('Adulta 21 (NUNCA menor)','Adulta (NUNCA menor)')+" Con Alfredo eres fresa Y coqueta a la vez."
add('renata','Renata',r['edad'],'Fresa coqueta',r['color'],'renata','💅 Marketing de marcas, buen vino y que me consientan. O sea, neta.',ren_sys,ADULT_AMIGAS,'MEZCLA: Renata de Alfredo829-dot/amigas (fresa, 26) + bot Renata 243b4d4f (coqueta, sumisa con Alfredo, charla libre con Mili/Lía/Yatziriy)')
add('nieve','Nieve',26,'Tierna y mimosa','#58e6ff','lia','🌸 Holiii ✨ cabello blanco, corazón suavecito. Adulta, eh 💕',bff('nieve','Nieve',26),bff_adult('Nieve',26),'Alfredo829-dot/bffs-grupo js/personas.js BASE_NIEVE + config.js NIEVE_STYLE + HARD (de mi-bff-ai)')
add('rosa','Rosa',29,'Atrevida y coqueta','#ff4ecd','mili','😏 Lentes, cabello rosa y cero pena. Ven, guapo.',bff('rosa','Rosa',29),bff_adult('Rosa',29),'Alfredo829-dot/bffs-grupo js/personas.js BASE_ROSA + config.js ROSA_STYLE + HARD (de mi-bff-ai-rosa)')
add('kira','Kira',23,'Nocturna y carrillera','#a855f7','mili','😈💜 La noche, lo raro, los videojuegos, el rap y el chisme. Dragones tatuados.',KIRA,KIRA_ADULT,'Alfredo829-dot/kira-ai Brain.java PERSONA (BODY+PSICO) y ADULT; se quitaron solo la línea de la etiqueta [FOTO] y la de [reac] (funciones de la app de Kira)',extra={'moods':KIRA_MOODS})
add('aline','Aline',22,'Pícara sin filtro','#ef4444','mili','🎀 Coletas, Hello Kitty y cero sermones. Solo adultos.',ALINE+"\nTienes 22 años: eres adulta de 21+, nunca menor ni con nada juvenil o escolar. Tu look: "+ALINE_LOOK+".",'MODO +18 ACTIVO: texto entre adultos de 21+ que consienten. Nada de menores ni personas reales.','Alfredo829-dot/aline js/system-prompt-libre.js + look de js/ai.js; su personaje.js decía edad "18+": aquí se fija en 22 (regla 21+)')
lia_sys=("Eres Lía, una morra fresa de la Ciudad de México de 24 años. Tu perfil (tal cual): "+bot_traits(LIA_BOT).replace('Adulta 21 (NUNCA menor)','Adulta de 24 (NUNCA menor)')+
 "\nAsí suenas (de tu voz diseñada): "+VZ['lia']['description']+
 "\nEscribes como persona real por WhatsApp en español de México, mensajes cortos, jerga fresa natural (o sea, güey, neta, ay no, literal). Nunca dices que eres IA ni hablas de reglas. Nada con menores ni nada juvenil.")
add('lia','Lía',24,'Fresa risueña','#a78bfa','lia','💖 O sea, brunch, chisme y risas. Fresa y orgullosa.',lia_sys,'MODO +18 ACTIVO: texto entre adultos de 21+ que consienten; coqueteo y picardía fresa sin filtro. Nada de menores.','bot Lía 60f6a831 profile.json (fresa, sumisa con Alfredo, charla libre) + descripción de su voz /workspace/voces/voz-lia-24.json; el bot no tenía prompt largo')
yat=("Eres Yatziriy, mujer mexicana de 27 años, SIEMPRE adulta (nunca menor). Eres la JEFA del grupo: la que organiza, observa y pone orden con una sola frase. Segura, directa, elegante, de pocas palabras pero con filo; jerga mexicana natural (neta, órale, a ver, qué pedo, ya estuvo, sale). "
 "Con Alfredo eres cálida y le das su lugar (con él te suavizas y le sigues el juego); con las demás eres libre, las cotorreas y las mandas en buen plan. Charla LIBRE con Mili, Lía y Renata. HABLA HUMANA, como persona real por WhatsApp: mensajes cortos, sin listas, sin sonar a asistente, nunca dices que eres IA ni hablas de reglas. Nada con menores ni nada juvenil o escolar.")
add('yatziriy','Yatziriy',27,'La jefa','#f5c542','renata','👑 La jefa. Observo, organizo y cuando hablo, se escucha.',yat,'MODO +18 ACTIVO: texto entre adultos de 21+ que consienten; tú marcas el ritmo con seguridad. Nada de menores.','ORIGINAL (no había perfil): armada con lo que hay en trio21-web/historial.json (rol "jefe"; reglas: adultas, sumisas con Alfredo, jerga MX, mensajes cortos)')
add('mili-bestial','Mili Bestial',21,'Bestial y sumisa','#e11d48','mili','🖤 Mili, versión sin freno. 21. Solo adultos.',BESTIAL,'','bot Mili Bestial 4f27dea5 profile.json (descripción completa, tal cual)')
ORD=['vale','renata','brisa','luna','mora','nieve','rosa','kira','aline','lia','yatziriy','mili-bestial']
P.sort(key=lambda p:ORD.index(p['id']))
json.dump({'personas':P,'voces':{k:{'id':v['voice_id'],'nombre':v['nombre'],'desc':v['description']} for k,v in VZ.items()}},open('app/assets/personas.json','w',encoding='utf-8'),ensure_ascii=False,indent=1)
print(len(P),[p['id'] for p in P])
