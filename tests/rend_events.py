"""Convert local NIC diagnostic CSVs to replay inputs without using tracker verdicts as signals."""
import csv, re, collections, sys
from pathlib import Path
out=Path(sys.argv[1])
out.mkdir(exist_ok=True,parents=True)
files=sorted(Path(sys.argv[2]).glob("rend-*.csv"))
if not files: raise SystemExit("No recordings")
# Exclude all chat and previous verdicts before parsing event data.
allowed = {"REND_INPUT","EQUIP_PACKET","P4_START","BOSS_FOUND","HELD","SWING_PACKET","SWING","PUNCH_SENT","ATTACK_SENT",
           "SOUND_PACKET","REND_SOUND","BOSS_DATA_PACKET","HEALTH","HEALTH_PULL_SIZED"}
def signals(path):
 with path.open(encoding="utf-8-sig",newline="") as stream:
  return [row for row in csv.reader(stream) if len(row)==11 and row[3] in allowed]
runs=map(signals,files)
events=[]
for i,rs in enumerate(runs,1):
 exact=[r[10] for r in rs if r[3]=='REND_INPUT' and r[2]=='client']
 if exact:
  events.append(f"{i}\t0\texact")
  events.extend(f"{i}\t{detail}" for detail in exact)
  continue
 sounds=iter([r for r in rs if r[3]=='SOUND_PACKET' and 'break_wooden_door volume=0.75 pitch=1.19' in r[10]])
 swings=collections.defaultdict(list);hp=[]
 for r in rs:
  t=float(r[0]);k=r[3];name=r[5];it=re.findall(r'\[([A-Z_0-9]+)\]',r[6]);item=it[-1] if it else '-'
  if k=='SWING_PACKET':swings[r[4]].append(t)
  if k=='BOSS_DATA_PACKET' and (v:=re.search(r'\b9=([\d.]+)',r[10])):hp.append((t,float(v[1])))
  def add(action,*a):events.append('\t'.join(map(str,[i,t,action,*a])))
  if k=='P4_START':add('start',int(re.search(r'swing_window=(\d+)',r[10])[1]))
  if k=='BOSS_FOUND':add('reset')
  if k=='EQUIP_PACKET' and name:add('equip',name,item)
  if k=='HELD':add('hold',name,item)
  if k in ['PUNCH_SENT','ATTACK_SENT']:add('swing',name,item,'rend=' in r[6],True)
  if k=='SWING' and 'packet' in r[10]:
   if swings[r[4]]:t=swings[r[4]].pop(0)
   if 'OFF_HAND' not in r[10]:add('swing',name,item,'rend=' in r[6],False)
  if k=='SOUND_PACKET' and 'entity.generic.hurt volume=0.60 pitch=0.75 at=' in r[10]:
   add('hurt',*r[10].split(' at=')[1].split('/'))
  if k=='REND_SOUND':
   packet=next(sounds)
   t=float(packet[0])
   if float(r[10].split('=')[-1])<=2.5:add('sound',*packet[10].split(' at=')[1].split('/'))
  if k.startswith('HEALTH'):
   v=float(r[7]);matches=[p for p in hp if abs(p[1]-v)<.01]
   if matches:t,v=matches[-1]
   add('health',v,float(r[10].split('=')[1].split()[0])<=30)
 if next(sounds,None)!=None:raise ValueError()
(out/'events.tsv').write_text('\n'.join(events),encoding='utf8')
print(len(files),"recordings,",len(events),"events")
