from rangka import *; from scipy.spatial import cKDTree
def normal(P,Q):
    n=np.zeros_like(P)
    f=np.cross(P[Q[:,2]]-P[Q[:,0]],P[Q[:,3]]-P[Q[:,1]])
    for i in range(4): np.add.at(n,Q[:,i],f)
    return n/(np.linalg.norm(n,axis=1)[:,None]+1e-9)
R0=rk['R']; UT=nor(R0['l']-R0['p']); LT=np.linalg.norm(R0['l']-R0['p']); UB=nor(R0['m']-R0['l']); LB=np.linalg.norm(R0['m']-R0['l'])
ab=lambda P:np.stack([P[:,0],P[:,1],abs(P[:,2])],1)
PINGGANG,KAKI=3.2,.47
def celana(P,l=0):   # >0 di dalam celana
    A=ab(P); t=(A-R0['p'])@UT/LT
    return np.minimum(PINGGANG+l-(A[:,1]-A[:,0]*.10),(KAKI+l/LT-t)*LT)
# kain: haluskan lekuk badan di bawah celana
hand=WT[:,[bi[b+s] for b in ARM for s in 'RL']].sum(1)>.3
m=np.clip(celana(P)/3,0,1)*(~hand)
P0=P.copy()
for _ in range(22): P=P+(m*.6)[:,None]*(G@P-P)
P=P+normal(P,Q)*(m*.35)[:,None]; FI=FI+(P-P0)
# otot terdekat memakai daftar otot lama
import subprocess
SINI=os.path.dirname(os.path.abspath(__file__))
tb=json.loads(subprocess.run(['node','-p','JSON.stringify(require("'+SINI+'/otot.js"))'],capture_output=True,text=True).stdout)
def dekat(L,X):
    e=[]
    for q in L:
        a,b=np.array(q[:3],float),np.array(q[3:6],float); d=b-a; bb=d@d; t=np.clip(((X-a)@d)/bb,0,1) if bb else np.zeros(len(X))
        e.append(np.linalg.norm(X-a-d*t[:,None],axis=1)-(q[6]+(q[7]-q[6])*4*t*(1-t)))
    e=np.array(e); s=np.argsort(e,0)[:2]; id=np.array([tb['OT'].index(q[8]) for q in L]); g=np.take_along_axis(e,s,0)
    return id[s[0]],id[s[1]],np.clip(.5-(g[1]-g[0])*.35,0,.5)
M=np.zeros((N,3)); 
gr={'badan':['P','PC','C','NK','H'],'lenganA':['hS','S','A'],'lenganB':['hE','F','FT','hW'],'paha':['hH','D','L','hK'],'betis':['B','hA'],'T':['T'],'K':['K']}
skor={k:sum(WT[:,bi[b]] if b in bi else WT[:,bi[b+'R']]+WT[:,bi[b+'L']] for b in v) for k,v in gr.items()}; nm=list(skor); mn=np.argmax(np.array([skor[k] for k in nm]),0)
def lokal(P,s,a,c,f,LL):
    r=rk[s]; y=nor(r[c]-r[a]); f=nor(teg(np.array(f,float),y)); x=np.cross(y,f)*(1 if s=='R' else -1); L=np.linalg.norm(r[c]-r[a]); v=P-r[a]
    return np.stack([v@x,v@y/L*LL,v@f],1)
for s,sg in (('R',1),('L',-1)):
    for k,(a,c,LL) in {'lenganA':('b','e',25),'lenganB':('e','t',23),'paha':('p','l',35),'betis':('l','m',34)}.items():
        z=(mn==nm.index(k))&(P[:,2]*sg>0); X=lokal(P[z],s,a,c,rk[s]['f'] if 'lengan' in k else [1,0,0],LL)*[1.05,1,1.05]; M[z]=np.stack(dekat(tb['BAGIAN'][k],X),1)
z=mn==0; X=np.stack([abs(P[z,2]),P[z,1],P[z,0]-.6],1); M[z]=np.stack(dekat(tb['BADAN'],X),1)
for i,n in enumerate(tb['OT']): print(n,(M[:,0]==i).sum(),end=' | ')
# warna sendi, lembut
sd=np.zeros(N)
def bola(c,r,k=1,arah=None,lebar=None):
    global sd; v=P-c; d=np.linalg.norm(v,axis=1)
    if arah is not None: a=abs(v@arah); d=np.where(d<lebar,a,99)
    sd=np.maximum(sd,k*np.clip(1.5-1.5*d/r,0,1)**1.0)
for s in 'RL':
    r=rk[s]; sg=1 if s=='R' else -1
    bola(r['b']+[0,1.5,sg*1.5],8.5); bola(r['e'],5.6); bola(r['t'],3,1,nor(r['t']-r['e']),7); bola(r['l']+[1,0,0],7.6); bola(r['m'],3.4,1,nor(r['m']-r['l']),9)
    for f in range(2,6): bola(j(f'finger{f}-1.{s}'),1.5,.55)
bola(rk['leher']+[0,2.5,0],4.2,.8,np.array([0,1.,0]),10)
# satu kali Catmull-Clark; urutannya harus sama dengan di raga.js
def bagi(P,Q):
    d={}; ep=[]; qe=np.zeros_like(Q); ef=[]
    for i,q in enumerate(Q.tolist()):
        for a in range(4):
            x,y=q[a],q[(a+1)%4]; k=(min(x,y),max(x,y)); e=d.get(k)
            if e is None: e=d[k]=len(ep); ep.append(k); ef.append([])
            qe[i,a]=e; ef[e].append(i)
    ep=np.array(ep); n=len(P); fp=P[Q].mean(1); mid=P[ep].mean(1); bt=np.array([len(f)!=2 for f in ef])
    E=mid.copy(); 
    f2=np.array([f if len(f)==2 else [0,0] for f in ef]); E[~bt]=(mid[~bt]+fp[f2[~bt]].mean(1))/2
    val=np.zeros(n); Fs=np.zeros_like(P); Rs=np.zeros_like(P); ev=np.zeros(n)
    for a in range(4): np.add.at(Fs,Q[:,a],fp); np.add.at(val,Q[:,a],1)
    for a in range(2): np.add.at(Rs,ep[:,a],mid); np.add.at(ev,ep[:,a],1)
    tepi=np.zeros(n,bool); tepi[ep[bt].ravel()]=1
    V=(Fs/val[:,None]+2*Rs/ev[:,None]+(val-3)[:,None]*P)/val[:,None]; V[tepi]=P[tepi]
    m=len(ep); QQ=np.array([[q[a],n+qe[i,a],n+m+i,n+qe[i,(a+3)%4]] for i,q in enumerate(Q.tolist()) for a in range(4)])
    return np.vstack([V,E,fp]),QQ,ep
X,QX,ep=bagi(P,Q); NX=normal(X,QX); n1=len(X); print('\nhalus',n1); assert n1<65536
hx=np.concatenate([hand,hand[ep].any(1),hand[Q].any(1)])
A=ab(X); An=np.stack([NX[:,0],NX[:,1],NX[:,2]*np.sign(X[:,2]+1e-9)],1)
de=np.zeros(n1)
def garis(T,w,d,ok):
    global de; T=np.array(T,float); q=[]
    for _ in range(3): T[1:-1]=.5*T[1:-1]+.25*(T[:-2]+T[2:])
    for a,b in zip(T[:-1],T[1:]):
        c=max(2,int(np.linalg.norm(b-a)/.5)); q+= [a+(b-a)*t for t in np.linspace(0,1,c)]
    q=np.array(q); s=np.linspace(0,1,len(q)); r,i=cKDTree(q).query(A); lunak=np.clip(np.minimum(s[i],1-s[i])*7,.25,1)
    de=np.where(ok,np.minimum(de,-d*lunak*np.exp(-(r/w)**2)),de)
badan=~hx&(A[:,1]>-8)
def rapat(L,l):
    q=[]
    for a,b in zip(L[:-1],L[1:]):
        a,b=np.array(a,float),np.array(b,float); c=max(2,int(np.linalg.norm((b-a)*l)/1.0)); q+=[a+(b-a)*t for t in np.linspace(0,1,c,endpoint=False)]
    return q+[np.array(L[-1],float)]
def dada(L,w,d,muka=1):
    ok=badan&(An[:,0]*muka>-.15); I=np.where(badan&(An[:,0]*muka>.1))[0]; k=cKDTree(A[I][:,1:]); garis([A[I[k.query([y,z])[1]]] for y,z in rapat(L,1)],w,d,ok)
def anggota(a,c,f,L,w,d,sel):
    r=R0; y=nor(r[c]-r[a]); f=nor(teg(np.array(f,float),y)); x=np.cross(y,f); LL=np.linalg.norm(r[c]-r[a]); v=A-r[a]; I=np.where(sel)[0]; t=v[I]@y/LL; th=np.arctan2(v[I]@x,v[I]@f)
    T=[]
    for t0,g in rapat(L,np.array([LL,.1])):
        g=np.radians(g); dg=np.angle(np.exp(1j*(th-g))); T.append(A[I[np.argmin((t-t0)**2*LL**2+(dg*5)**2)]])
    garis(T,w,d,sel)
dada([(36,0),(25.5,0)],1.3,.45); dada([(23,0),(12,0),(3,0)],1.1,.55)
dada([(21.5,6.3),(16,6.9),(10,6.6),(4,5)],1.2,.55)
for y in (20.2,15.4,10.8): dada([(y,.5),(y+.4,3.4),(y+.9,6.2)],.95,.42)
dada([(24.6,1),(23.2,4.5),(23.4,8.5),(26,12.5),(30,15.2)],1.2,.7)
dada([(39,9.6),(35.5,12.8),(31.5,15.4)],1.1,.6); dada([(39.2,2),(39.2,7.5),(40,12.5)],1.1,.4)
for y in (24.5,21.7,18.9): dada([(y,13.6),(y-2.2,11.2),(y-2.4,9.6)],.85,.4)
dada([(7,11.6),(2.6,8.8)],1.2,.5); dada([(22.6,2.6),(20.5,6),(17,9)],1.1,.25)
dada([(37,0),(22,0),(6,0)],1.5,.75,-1); dada([(35,6.4),(30.5,7),(26.8,8)],1.3,.6,-1); dada([(26.8,8),(28.4,12),(30.5,15)],1.2,.5,-1)
dada([(35.5,11),(36.6,14.5)],1.1,.35,-1); dada([(22.5,11.5),(15,7.5),(9,3.4)],1.3,.45,-1); dada([(33,4.6),(24,1.6)],1.1,.35,-1); dada([(18,5.6),(8,5.4)],1.2,.35,-1)
def pilih(*b):
    w=sum(WT[:,bi[x+s]] for x in b for s in 'RL'); return np.concatenate([w,w[ep].mean(1),w[Q].mean(1)])>.5
la=pilih('hS','S','A','hE'); lb=pilih('hE','F','FT'); pa=pilih('hH','D','L','hK'); be=pilih('hK','B','hA'); f=R0['f']
anggota('b','e',f,[(.0,30),(.3,48),(.58,82)],1,.55,la); anggota('b','e',f,[(.0,165),(.3,140),(.58,98)],1,.5,la)
anggota('b','e',f,[(.55,88),(.95,75)],1,.5,la); anggota('b','e',f,[(.28,-88),(.95,-82)],1,.5,la); anggota('b','e',f,[(.42,148),(.7,158),(.86,178)],.9,.38,la); anggota('b','e',f,[(.42,-142),(.7,-155),(.86,-178)],.9,.38,la)
anggota('e','t',f,[(.08,40),(.45,28),(.8,15)],.85,.35,lb); anggota('e','t',f,[(.1,172),(.9,165)],.85,.32,lb); anggota('e','t',f,[(.12,105),(.7,112)],.85,.3,lb)
X0=[1,0,0]
anggota('p','l',X0,[(.2,30),(.5,30),(.84,20)],1.2,.5,pa); anggota('p','l',X0,[(.25,-30),(.6,-26),(.86,-14)],1.2,.5,pa); anggota('p','l',X0,[(.4,-62),(.7,-68),(.93,-62)],1.1,.35,pa)
anggota('p','l',X0,[(.2,108),(.95,102)],1.1,.45,pa); anggota('p','l',X0,[(.35,-110),(.95,-112)],1.1,.4,pa); anggota('p','l',X0,[(.4,180),(.92,180)],1.1,.4,pa)
lt=pa|be; anggota('p','l',X0,[(.93,0),(.95,28),(1.0,36),(1.05,24),(1.07,0),(1.05,-24),(1.0,-36),(.95,-28),(.93,0)],.75,.38,lt)
anggota('l','m',X0,[(.12,-22),(.45,-18),(.8,-12)],.95,.3,be); anggota('l','m',X0,[(.12,30),(.45,34),(.75,28)],.95,.3,be)
anggota('l','m',X0,[(.06,180),(.42,180)],1,.5,be); anggota('l','m',X0,[(.42,180),(.46,150),(.4,122),(.16,108)],1,.45,be); anggota('l','m',X0,[(.42,180),(.52,-148),(.45,-118),(.16,-105)],1,.5,be)
anggota('l','m',X0,[(.6,142),(.95,140)],1,.4,be); anggota('l','m',X0,[(.6,-142),(.95,-140)],1,.4,be)
EX=np.concatenate([QX[:,[a,(a+1)%4]] for a in range(4)]); AX=sp.coo_matrix((np.ones(len(EX)),(EX[:,0],EX[:,1])),(n1,n1)).tocsr(); AX=((AX+AX.T)>0).astype(float); GX=sp.diags(1/np.asarray(AX.sum(1)).ravel())@AX
for _ in range(2): de=.5*de+.5*(GX@de)
de*=1.25
c=np.where(hx,-9,celana(X)); de*=np.clip(-c/1.0,0,1); 
ka=np.clip((c+.45)/.7,0,1); de+=ka*.5
for t in (.0,1.1): de-= .16*np.exp(-((c-.8-t)/.28)**2)*(c>0)   # jahitan tepi
if __name__=='__main__':
    sk=400; nf=np.where(np.abs(FI-P).max(1)>1e-4)[0]
    b=lambda a,t:base64.b64encode(np.ascontiguousarray(a).astype(t).tobytes()).decode()
    r3=lambda v:[round(float(x),4) for x in v]
    d=dict(n=N,p=b(np.round(P*sk),'<i2'),q=b(Q,'<u2'),jf=b(nf,'<u2'),f=b(np.round(FI[nf]*sk),'<i2'),bi=b(o,'u1'),bw=b(np.round(w4*255),'u1'),m=b(np.round(M*[1,1,255]),'u1'),sd=b(np.round(sd*255),'u1'),d=b(np.clip(np.round(de*127),-127,127),'i1'),TL=TL,leher=r3(rk['leher']),R={k:r3(v) for k,v in rk['R'].items()},L={k:r3(v) for k,v in rk['L'].items()},celana=[PINGGANG,KAKI])
    s='// Tubuh manekin. Dibuat oleh alat/tubuh dari model dasar MakeHuman (lisensi CC0), lalu diolah untuk Octa. Jangan diubah langsung.\nconst TUBUH = '+json.dumps(d,separators=(',',':'))+';\nif (typeof module === \'object\') module.exports = TUBUH;\n'
    open(SINI+'/../../web/tubuh.js','w').write(s); print(len(s))
