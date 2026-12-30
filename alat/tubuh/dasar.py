import numpy as np, json, os
R=os.environ.get('MAKEHUMAN','/tmp/mh/a')+'/makehuman/data/'
def obj():
    V=[];F={};g=None
    for l in open(R+'3dobjs/base.obj'):
        s=l.split()
        if not s: continue
        if s[0]=='v': V.append([float(x) for x in s[1:4]])
        elif s[0]=='g': g=s[1]; F.setdefault(g,[])
        elif s[0]=='f': F[g].append([int(x.split('/')[0])-1 for x in s[1:]])
    return np.array(V),F
V,F=obj()
def T(p,k):
    for l in open(R+'targets/'+p+'.target'):
        if l[0]=='#': continue
        s=l.split()
        if len(s)==4: V[int(s[0])]+=k*np.array([float(x) for x in s[1:]])
m='macrodetails/'
for e in ('african','asian','caucasian'): T(m+e+'-male-young',1/3)
OT=float(os.environ.get('OT','1'))
T(m+'universal-male-young-maxmuscle-averageweight',.7*OT); T(m+'universal-male-young-maxmuscle-minweight',.3*OT)
T(m+'proportions/male-young-maxmuscle-averageweight-idealproportions',.7)
T('stomach/stomach-tone-incr',1); T('torso/torso-muscle-pectoral-incr',.35); T('torso/torso-muscle-dorsi-incr',.3)
for s in 'lr':
    T(f'armslegs/{s}-upperarm-shoulder-muscle-incr',.35); T(f'armslegs/{s}-upperarm-muscle-incr',.25); T(f'armslegs/{s}-lowerleg-muscle-incr',.4); T(f'armslegs/{s}-upperleg-muscle-incr',.3); T(f'armslegs/{s}-lowerarm-muscle-incr',.3)
SK=json.load(open(R+'rigs/default.mhskel')); W=json.load(open(R+'rigs/default_weights.mhw'))['weights']
J={k:V[v].mean(0) for k,v in SK['joints'].items()}
