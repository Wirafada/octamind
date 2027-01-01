# Membaca model dasar MakeHuman (CC0) dan membentuk dua avatar dewasa: Melan (laki-laki) dan Octa (perempuan). Susunan titiknya sama.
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
    T(m+f'asian-{sx}-young',.62); T(m+f'caucasian-{sx}-young',.3); T(m+f'african-{sx}-young',.08)
    if jenis=='melan':
        T(m+'universal-male-young-maxmuscle-averageweight',.6); T(m+'universal-male-young-maxmuscle-minweight',.4); T(m+'proportions/male-young-maxmuscle-averageweight-idealproportions',.8)
        T('stomach/stomach-tone-incr',1); T('torso/torso-muscle-pectoral-incr',.55); T('torso/torso-muscle-dorsi-incr',.5); T('torso/torso-vshape-incr',.35); k=dict(shoulder=.6,upperarm=.5,lowerleg=.55,upperleg=.45,lowerarm=.5)
    else:
        T(m+'universal-female-young-maxmuscle-averageweight',.06); T(m+'universal-female-young-averagemuscle-averageweight',.45); T(m+'universal-female-young-averagemuscle-minweight',.49); T(m+'proportions/female-young-averagemuscle-averageweight-idealproportions',1)
        T('stomach/stomach-tone-incr',.35); T('torso/torso-scale-horiz-decr',.42); T('torso/torso-scale-depth-decr',.15); T('hip/hip-scale-horiz-incr',.34); T('buttocks/buttocks-volume-incr',.2); T('head/head-scale-vert-incr',.22); T('head/head-scale-depth-incr',.2); T('breast/female-young-averagemuscle-averageweight-maxcup-averagefirmness',.22); T('neck/neck-scale-horiz-decr',.45); T('neck/neck-scale-depth-decr',.3); k=dict(shoulder=-.75,upperarm=-.45,lowerleg=.04,upperleg=.06,lowerarm=-.3)
    for s in 'lr':
        T(f'armslegs/{s}-upperarm-shoulder-muscle-'+('incr' if k['shoulder']>0 else 'decr'),abs(k['shoulder']))
        for b in ('upperarm','lowerleg','upperleg','lowerarm'): T(f'armslegs/{s}-{b}-muscle-'+('incr' if k[b]>0 else 'decr'),abs(k[b]))
    if jenis=='octa':
        for s in 'lr': T(f'armslegs/{s}-upperarm-fat-decr',.45); T(f'armslegs/{s}-lowerarm-fat-decr',.25); T(f'armslegs/{s}-hand-scale-decr',.3); T(f'armslegs/{s}-foot-scale-decr',.2)
    # wajah: dibentuk sendiri dari pilihan bentuk umum, bukan dari foto siapa pun
    W=dict(octa={'head/head-oval':1,'head/head-fat-decr':.15,'head/head-scale-horiz-decr':.3,'cheek/*-cheek-volume-decr':.1,'chin/chin-width-decr':.3,'chin/chin-triangle':.12,'nose/nose-scale-depth-decr':.35,'mouth/mouth-trans-backward':.2,'chin/chin-height-decr':.1,'chin/chin-bones-decr':.35,'chin/chin-prominent-incr':.1,'nose/nose-scale-horiz-decr':.6,'nose/nose-volume-decr':.45,'nose/nose-width2-decr':.3,'nose/nose-point-width-decr':.6,'nose/nose-flaring-decr':.6,'nose/nose-hump-decr':.4,'nose/nose-point-up':.3,'nose/nose-scale-vert-decr':.1,'nose/nose-greek-incr':.15,'mouth/mouth-upperlip-volume-incr':.1,'mouth/mouth-lowerlip-volume-incr':.08,'mouth/mouth-scale-horiz-decr':.04,'mouth/mouth-scale-vert-decr':.25,'mouth/mouth-angles-up':.45,'mouth/mouth-cupidsbow-incr':.45,'mouth/mouth-philtrum-volume-incr':.15,'eyebrows/eyebrows-trans-up':.15,'eyebrows/eyebrows-angle-up':.35,'eyebrows/eyebrows-trans-backward':.5,'forehead/forehead-nubian-decr':.2,'eyes/*-eye-scale-incr':.6,'eyes/*-eye-height1-incr':.05,'eyes/*-eye-height2-incr':.05,'eyes/*-eye-height3-incr':.15,'eyes/*-eye-corner2-up':.8,'eyes/*-eye-corner1-down':.15,'eyes/*-eye-bag-decr':.8,'eyes/*-eye-eyefold-up':.3,'ears/*-ear-scale-decr':.5,'ears/*-ear-wing-decr':.6},
        melan={'head/head-oval':.45,'head/head-fat-decr':.5,'head/head-scale-horiz-decr':.18,'chin/chin-triangle':.2,'chin/chin-prominent-incr':.35,'chin/chin-bones-incr':.3,'chin/chin-height-incr':.12,'nose/nose-flaring-decr':.5,'nose/nose-width1-decr':.3,'nose/nose-width2-decr':.3,'nose/nose-volume-decr':.3,'nose/nose-point-width-decr':.45,'nose/nose-greek-incr':.3,'mouth/mouth-lowerlip-volume-incr':.2,'mouth/mouth-scale-horiz-decr':.1,'eyebrows/eyebrows-angle-up':.35,'eyebrows/eyebrows-trans-down':.15,'eyes/*-eye-scale-incr':.55,'eyes/*-eye-height2-incr':.25,'eyes/*-eye-bag-decr':.7,'eyes/*-eye-corner2-up':.45,'cheek/*-cheek-bones-incr':.5,'cheek/*-cheek-inner-decr':.35,'ears/*-ear-wing-decr':.6,'neck/neck-scale-horiz-incr':.12})[jenis]
    for p,b in W.items():
        for s in ('lr' if '*' in p else ' '): T(p.replace('*',s),b)
    return V
# ---- ekspresi: selisih letak titik. usaha: alis turun, mata menyipit, bibir menahan. kedip: kelopak menutup. Dihitung dari sisi kiri, lalu dicerminkan.
CERMIN=cKDTree(V0).query(V0*[-1,1,1])[1]
def ekspresi():
    def U(nm,k):
        d=np.zeros_like(V0)
        for r,b in (('asian',.65),('caucasian',.35)):
            for l in open(R0+f'targets/expression/units/{r}/{nm}.target'):
                s=l.split()
                if len(s)==4 and l[0]!='#': d[int(s[0])]+=k*b*np.array([float(x) for x in s[1:]])
        return d
    def simetri(d): kanan=V0[:,0]<-1e-4; d[kanan]=d[CERMIN[kanan]]*[-1,1,1]; return d
    usaha=U('eyebrows-left-down',.95)+U('eye-left-slit',.42)+U('nose-left-elevation',.45)+U('mouth-retraction',.3)+U('mouth-compression',.45)+U('mouth-depression',.3)
    hembus=U('mouth-open',.3)+U('mouth-pursing',.3)+U('mouth-protusion',.25)+U('eyebrows-left-inner-up',.35)+U('nose-left-dilatation',.5)
    senyum=U('mouth-corner-puller',.75)+U('mouth-elevation',.1)+U('eye-left-slit',.2)+U('eyebrows-left-up',.15)
    return simetri(usaha),simetri(U('eye-left-closure',1)),simetri(hembus),simetri(senyum)
def bibir_():   # titik bibir: yang bergerak saat bibir ditebalkan
    h=np.zeros(len(V0))
    for p in ('upperlip','lowerlip'):
        d=np.zeros(len(V0))
        for l in open(R0+f'targets/mouth/mouth-{p}-volume-incr.target'):
            s=l.split()
            if len(s)==4 and l[0]!='#': d[int(s[0])]=max(d[int(s[0])],np.linalg.norm([float(x) for x in s[1:]]))
        h=np.maximum(h,d/np.percentile(d[d>0],97))
    return np.minimum(h,1)
BIBIR=bibir_()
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
