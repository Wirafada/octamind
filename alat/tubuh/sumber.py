# Membaca model dasar MakeHuman (CC0) dan membentuk dua avatar dewasa: Melan (laki-laki) dan Okta (perempuan). Susunan titiknya sama.
import numpy as np, json, os, base64, scipy.sparse as sp
from scipy.spatial import cKDTree
R0=os.environ.get('MAKEHUMAN','/tmp/mh')+'/makehuman/data/'
SINI=os.path.dirname(os.path.abspath(__file__))
nor=lambda v:v/(np.linalg.norm(v,axis=-1,keepdims=True)+1e-12)
teg=lambda a,n:a-n*np.dot(a,n)
def _obj():
    V=[];F={};g=None
    for l in open(R0+'3dobjs/base.obj'):
        s=l.split()
        if not s: continue
        if s[0]=='v': V.append([float(x) for x in s[1:4]])
        elif s[0]=='g': g=s[1]; F.setdefault(g,[])
        elif s[0]=='f': F[g].append([int(x.split('/')[0])-1 for x in s[1:]])
    return np.array(V),F
V0,F=_obj(); SK=json.load(open(R0+'rigs/default.mhskel')); W0=json.load(open(R0+'rigs/default_weights.mhw'))['weights']
def bentuk(jenis):
    V=V0.copy()
    def T(p,k):
        for l in open(R0+'targets/'+p+'.target'):
            s=l.split()
            if len(s)==4 and l[0]!='#': V[int(s[0])]+=k*np.array([float(x) for x in s[1:]])
    m='macrodetails/'; sx='male' if jenis=='melan' else 'female'
    for e in ('african','asian','caucasian'): T(m+e+f'-{sx}-young',1/3)
    if jenis=='melan':
        T(m+'universal-male-young-maxmuscle-averageweight',.6); T(m+'universal-male-young-maxmuscle-minweight',.4); T(m+'proportions/male-young-maxmuscle-averageweight-idealproportions',.8)
        T('stomach/stomach-tone-incr',1); T('torso/torso-muscle-pectoral-incr',.55); T('torso/torso-muscle-dorsi-incr',.5); T('torso/torso-vshape-incr',.35); k=dict(shoulder=.6,upperarm=.5,lowerleg=.55,upperleg=.45,lowerarm=.5)
    else:
        T(m+'universal-female-young-maxmuscle-averageweight',.45); T(m+'universal-female-young-averagemuscle-averageweight',.35); T(m+'universal-female-young-averagemuscle-minweight',.2); T(m+'proportions/female-young-averagemuscle-averageweight-idealproportions',.75)
        T('stomach/stomach-tone-incr',.7); T('torso/torso-muscle-dorsi-incr',.2); k=dict(shoulder=.3,upperarm=.2,lowerleg=.3,upperleg=.35,lowerarm=.15)
    for s in 'lr':
        T(f'armslegs/{s}-upperarm-shoulder-muscle-incr',k['shoulder'])
        for b in ('upperarm','lowerleg','upperleg','lowerarm'): T(f'armslegs/{s}-{b}-muscle-incr',k[b])
    return V
# ---- topologi dan tulang, sama untuk kedua avatar
Q=F['body']+F['helper-l-eye']+F['helper-r-eye']; Q=np.array([q if len(q)==4 else q+[q[0]] for q in Q]); u,inv=np.unique(Q,return_inverse=True); Q=inv.reshape(Q.shape); N=len(u); idx={v:i for i,v in enumerate(u)}
MATA=np.zeros(N,bool); MATA[[idx[v] for g in ('helper-l-eye','helper-r-eye') for q in F[g] for v in q]]=1
ARM=['Kl','hS','S','A','hE','F','FT','hW','T']; LEG=['hH','D','L','hK','B','hA','K']; TL=['P','PC','C','NK','H']
for s in 'RL': TL+=[a+s for a in ARM+LEG]
bi={n:i for i,n in enumerate(TL)}
def peta(n):
    s=n[-1] if n[-2:] in('.L','.R') else ''; b=n[:-2] if s else n
    for k,t in (('PC',('spine04',)),('P',('root','pelvis','spine05')),('C',('spine03','spine02','spine01','breast')),('NK',('neck01','neck02'))):
        if b in t: return k
    t={'clavicle':'Kl','shoulder01':'hS','upperarm01':'S','upperarm02':'A','lowerarm01':'F','lowerarm02':'FT','wrist':'T','upperleg01':'D','upperleg02':'L','lowerleg01':'B','lowerleg02':'B'}
    if b in t: return t[b]+s
    if b.startswith(('metacarpal','finger')): return 'T'+s
    if b.startswith(('foot','toe')): return 'K'+s
    return 'H'
WT=np.zeros((N,len(TL))); jari={}
for n,L in W0.items():
    for v,w in L:
        if v in idx:
            WT[idx[v],bi[peta(n)]]+=w
            if 'finger' in n: jari.setdefault(n,np.zeros(N))[idx[v]]+=w
WT[WT.sum(1)<1e-6,bi['H']]=1; WT/=WT.sum(1)[:,None]
def tetangga(Q,n): E=np.concatenate([Q[:,[a,(a+1)%4]] for a in range(4)]); A=sp.coo_matrix((np.ones(len(E)),(E[:,0],E[:,1])),(n,n)).tocsr(); A=((A+A.T)>0).astype(float); return sp.diags(1/np.asarray(A.sum(1)).ravel())@A
G=tetangga(Q,N); kaku=WT[:,[bi['TR'],bi['TL'],bi['H']]].sum(1)
for _ in range(6): WT=np.where((kaku>.5)[:,None],WT,.5*WT+.5*(G@WT))
for s in 'RL':
    for a,h,b in (('A','hE','F'),('FT','hW','T'),('P','hH','D'),('L','hK','B'),('B','hA','K')):
        a=a if a=='P' else a+s; w=np.minimum(WT[:,bi[a]],WT[:,bi[b+s]]); WT[:,bi[a]]-=w; WT[:,bi[b+s]]-=w; WT[:,bi[h+s]]+=2*w
# ---- pembagian Catmull-Clark
def bagi(P,Q):
    n=len(P[0]); E=np.stack([Q,np.roll(Q,-1,1)],2).reshape(-1,2); E=np.sort(E,1); ep,qe=np.unique(E,axis=0,return_inverse=True); qe=qe.reshape(Q.shape); m=len(ep); nq=len(Q)
    cnt=np.bincount(qe.ravel(),minlength=m); bt=cnt!=2; val=np.bincount(Q.ravel(),minlength=n); ev=np.bincount(ep.ravel(),minlength=n); tepi=np.zeros(n,bool); tepi[ep[bt].ravel()]=1; O=[]
    for A in P:
        fp=A[Q].mean(1); mid=A[ep].mean(1); fs=np.zeros((m,3)); np.add.at(fs,qe.ravel(),np.repeat(fp,4,0)); Ed=np.where(bt[:,None],mid,(mid+fs/2)/2); Fs=np.zeros((n,3)); np.add.at(Fs,Q.ravel(),np.repeat(fp,4,0)); Rs=np.zeros((n,3)); np.add.at(Rs,ep[:,0],mid); np.add.at(Rs,ep[:,1],mid)
        Vv=(Fs/val[:,None]+2*Rs/ev[:,None]+(val-3)[:,None]*A)/val[:,None]; Vv[tepi]=A[tepi]; O.append(np.vstack([Vv,Ed,fp]))
    QQ=np.stack([np.stack([Q[:,a],n+qe[:,a],n+m+np.arange(nq),n+qe[:,(a+3)%4]],1) for a in range(4)],1).reshape(-1,4)
    L=sp.vstack([sp.identity(n),sp.coo_matrix((np.full(2*m,.5),(np.repeat(np.arange(m),2),ep.ravel())),(m,n)),sp.coo_matrix((np.full(4*nq,.25),(np.repeat(np.arange(nq),4),Q.ravel())),(nq,n))]).tocsr()
    return O,QQ,L
def normal(P,Q):
    n=np.zeros_like(P); f=np.cross(P[Q[:,2]]-P[Q[:,0]],P[Q[:,3]]-P[Q[:,1]])
    for i in range(4): np.add.at(n,Q[:,i],f)
    return nor(n)
def rot(ax,a): ax=nor(ax); K=np.array([[0,-ax[2],ax[1]],[ax[2],0,-ax[0]],[-ax[1],ax[0],0]]); return np.eye(3)+np.sin(a)*K+(1-np.cos(a))*K@K
