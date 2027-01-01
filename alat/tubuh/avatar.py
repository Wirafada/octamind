# Memahat satu avatar: rangka, kepalan, otot, dan rambut, di jaring yang dibagi halus dua kali.
from sumber import *; import subprocess
tb=json.loads(subprocess.run(['node','-p','JSON.stringify(require("'+SINI+'/otot.js"))'],capture_output=True,text=True).stdout)
SUDUT={1:((25,'y'),(35,'t'),(50,'t')),2:(66,86,46),3:(70,88,48),4:(73,88,48),5:(76,86,46)}
PINGGANG,KAKI=8.8,.52
BULU=dict(atas=[14897,14894,14898,14899,14900,14919,14920,14916,14915,14914,14913,14911],atasU=[14933,14932,14931,14934,14941,14942,14940,14939,14938,14937,14936,14935],bawah=[14895,14901,14892,14902,14903,14904,14905,14906,14907,14908,14893,14909],bawahU=[14957,14958,14955,14959,14960,14961,14962,14963,14964,14965,14956,14966])
def avatar(jenis):
    LK=jenis=='melan'; V=bentuk(jenis); J={k:V[v].mean(0) for k,v in SK['joints'].items()}; hip=(J['upperleg01.L____head']+J['upperleg01.R____head'])/2; kaki=np.linalg.norm(J['foot.R____head']-J['upperleg01.R____head']); S=71.6/kaki
    D=lambda a:np.stack([(np.asarray(a)-hip)[...,2],(np.asarray(a)-hip)[...,1],-(np.asarray(a)-hip)[...,0]],-1)*S; j=lambda n,e='head':D(J[f'{n}____{e}']); P=D(V[u]); P[:,2]=np.where(abs(P[:,2])<.004,0,P[:,2])
    rk={}
    for s in 'RL':
        b,e,t=j('upperarm01.'+s),j('lowerarm01.'+s),j('wrist.'+s); y=nor(e-b); f=nor(teg(nor(t-e),y)); k=[j(f'finger{i}-1.{s}') for i in range(1,6)]; hy=nor(k[2]-t); pn=nor(np.cross(k[1]-t,k[4]-t)); pn=pn if np.dot(k[0]-t,pn)>0 else -pn; pn=nor(teg(pn,hy))
        p,l,m=j('upperleg01.'+s),j('lowerleg01.'+s),j('foot.'+s); tj=j(f'toe2-1.{s}')-m; tj[1]=0; rk[s]=dict(b=b,e=e,t=t,f=f,hy=hy,pn=pn,p=p,l=l,m=m,tj=nor(tj),sc=j('clavicle.'+s))
    rk['leher']=j('neck01')
    # kepalan, dan lubang genggamannya: pusat g dan sumbu gx (dari telunjuk ke kelingking)
    FI=P.copy()
    for s in 'RL':
        r=rk[s]; acc=np.zeros_like(P); tot=np.zeros(N); ruas=[]
        for f in range(1,6):
            M=np.eye(4)
            for g in range(1,4):
                n=f'finger{f}-{g}.{s}'; h,t=j(n),j(n,'tail'); d=nor(t-h); X=np.eye(4)
                if f>1: Rr=rot(np.cross(d,r['pn']),np.radians(SUDUT[f][g-1])); X[:3,:3]=Rr; X[:3,3]=h-Rr@h; M=M@X; Mb=M; ruas+= [(Mb@np.append(h,1))[:3],(Mb@np.append(t,1))[:3]]
                else:
                    lit=nor(j(f'finger5-1.{s}')-j(f'finger2-1.{s}')); tuju=[nor(lit*.3+r['pn']*.8+r['hy']*.9),nor(lit*.8+r['pn']*.45+r['hy']*.5),nor(lit*1+r['pn']*.05+r['hy']*.2)][g-1]; ax=np.cross(d,tuju); Rr=rot(ax,np.arccos(np.clip(np.dot(d,tuju),-1,1))); X[:3,:3]=Rr; h2=(M@np.append(h,1))[:3]; X[:3,3]=h2-Rr@h; Mb=X; M=X
                w=jari.get(n,np.zeros(N)); acc+=w[:,None]*(P@Mb[:3,:3].T+Mb[:3,3]); tot+=w
        m=tot>0; FI[m]=(acc+(1-np.minimum(tot,1))[:,None]*P)[m]/np.maximum(tot,1)[m][:,None]; r['g']=np.mean(ruas,0); r['gx']=nor(j(f'finger5-1.{s}')-j(f'finger2-1.{s}'))
    if LK:   # pinggang tidak ikut terangkat saat paha ditekuk, jadi pinggang celana tidak terlipat
        k=np.clip((P[:,1]+P[:,0]*.16+2)/6,0,1); k=k*k*(3-2*k)
        for b in ('hH','D','L'):
            for s in 'RL': WT[:,bi['P']]+=WT[:,bi[b+s]]*k; WT[:,bi[b+s]]*=1-k
    # kain: pinggul (dan dada Octa) dihaluskan seperti tertutup pakaian
    c0=rk['R']; UT=nor(c0['l']-c0['p']); LT=np.linalg.norm(c0['l']-c0['p']); ab=lambda P:np.stack([P[:,0],P[:,1],abs(P[:,2])],1)
    def celana(P): A=ab(P); return np.minimum(PINGGANG+(0 if LK else 3.6)-A[:,1]-A[:,0]*.16,(KAKI-(A-c0['p'])@UT/LT)*LT)
    tangan0=WT[:,[bi[b+s] for b in ('hE','F','FT','hW','T') for s in 'RL']].sum(1)>.3; A=ab(P); mm=np.clip(celana(P)/8,0,1)**1.5*(~tangan0)*(.7+.3*np.clip(1-np.hypot((A[:,1]+7)/11,A[:,2]/8),0,1)**.5)
    if not LK: A=ab(P); mm=np.maximum(mm,(np.clip((A[:,1]-17)/4,0,1)*np.clip((39-A[:,1])/4,0,1)*np.clip((P[:,0]+1)/3,0,1)*np.clip((15.5-A[:,2])/2,0,1))*(~tangan0))
    P1=P.copy()
    for i in range(40 if LK else 32): P1=P1+(mm*(.6 if i%2==0 else -.56))[:,None]*(G@P1-P1)   # bergantian ke dalam dan ke luar, supaya paha dan pinggul tidak menyusut
    if not LK:   # di bawah atasan olahraga, bentuk dada dibuat rata seperti tertekan kain
        z=np.where((P[:,2]>3)&(P[:,2]<13)&(abs(P[:,1]-29)<8)&(~tangan0))[0]; pk=P[z[np.argmax(P[z,0])]]; rr=np.linalg.norm(ab(P)-ab(pk[None]),axis=1); mb=np.clip((11-rr)/4,0,1)*(~tangan0)
        for _ in range(9): P1=P1+(mb*.6)[:,None]*(G@P1-P1)
        # Bagian depannya diganti kubah: lengkung kuadrat yang dicocokkan ke permukaan di sekelilingnya, jadi membulat tanpa ujung, seperti di balik kain
        Pa=ab(P1); pa=np.array([pk[0],pk[1],abs(pk[2])]); nn=nor(np.array([1,-.05,.28])); e1=nor(np.cross([0,1.,0],nn)); e2=np.cross(nn,e1); d=Pa-pa; x,y,h=d@e1,d@e2,d@nn; r2=np.hypot(x,y); ok=(~tangan0)&(h>-9)
        F=lambda x,y:np.stack([np.ones_like(x),x,y,x*x,y*y,x*y],1); z=ok&(r2>3.6)&(r2<7.6); co=np.linalg.lstsq(F(x[z],y[z]),h[z],rcond=None)[0]; print('kubah',co.round(3),h[ok&(r2<1)].max().round(2)); t=np.clip((8-r2)/3.6,0,1); t=t*t*(3-2*t)*ok
        dh=(F(x,y)@co-h)*t; P1=P1+(nn*np.array([1,1,1]))[None]*dh[:,None]*np.stack([np.ones(len(P1)),np.ones(len(P1)),np.where(P1[:,2]<0,-1,1)],1)
    if not LK:   # pinggang melengkung halus dari rusuk ke pinggul, tanpa undakan di atas celana
        A=ab(P1); bdn=WT[:,[bi[b+s] for b in ('hS','S','A','hE','F','FT','hW','T') for s in 'RL']].sum(1)<.25; ys=np.array([2,5,8,11,14,17,20,23,26.]); mau=np.array([14.6,13.8,12.9,11.9,11,10.4,10.1,10.2,10.7]); ada=np.array([A[bdn&(abs(A[:,1]-y)<1.4),2].max() for y in ys]); print('pinggang',ada.round(1)); f=np.interp(A[:,1],ys,mau/ada); k=np.clip((A[:,1]-0)/3,0,1)*np.clip((28-A[:,1])/4,0,1); P1[:,2]*=np.where(bdn,1+(f-1)*k,1)
    P1+=normal(P1,Q)*(mm*(.3 if LK else .3))[:,None]; FI+=P1-P; P=P1
    # bagian otot tiap titik
    M=np.zeros((N,3)); gr={'badan':['P','PC','C','NK','H','Kl'],'lenganA':['hS','S','A'],'lenganB':['hE','F','FT','hW'],'paha':['hH','D','L','hK'],'betis':['B','hA'],'T':['T'],'K':['K']}
    skor=np.array([sum(WT[:,bi[b]] if b in bi else WT[:,bi[b+'R']]+WT[:,bi[b+'L']] for b in v) for v in gr.values()]); mn=np.argmax(skor,0); nm=list(gr)
    EK=[np.stack([d[:,2],d[:,1],-d[:,0]],1)*S for d in ekspresi()]; VD=D(V)   # ekspresi dan bulu mata, dalam satuan avatar
    bulu={n:[[VD[i].tolist()]+[e[i].tolist() for e in EK] for i in L] for n,L in BULU.items()}
    return dict(EK=[e[u] for e in EK],bulu=bulu,pk=None if LK else pk,P=P,FI=FI,rk=rk,mn=mn,nm=nm,celana=celana,S=S,LK=LK,UT=UT,LT=LT)
def dekat(L,X):   # jarak ke dua otot terdekat, dan letak di sepanjang otot
    e=[];tt=[]
    for q in L:
        a,b=np.array(q[:3],float),np.array(q[3:6],float); d=b-a; bb=d@d; t=np.clip(((X-a)@d)/bb,0,1) if bb else np.zeros(len(X)); e.append(np.linalg.norm(X-a-d*t[:,None],axis=1)-(q[6]+(q[7]-q[6])*4*t*(1-t))); tt.append(t)
    e=np.array(e); s=np.argsort(e,0)[:2]; g=np.take_along_axis(e,s,0); id=np.array([tb['OT'].index(q[8]) for q in L]); return id[s[0]],id[s[1]],g[1]-g[0],np.take_along_axis(np.array(tt),s[:1],0)[0],s[0],g[0]
def pahat(B):
    (X1,Y1),Q1,L1=bagi([B['P'],B['FI']],Q); (X,Y),Q2,L2=bagi([X1,Y1],Q1); L=L2@L1; W=L@WT; n=len(X); rk=B['rk']; r=rk['R']; LK=B['LK']; NX=normal(X,Q2); A=np.stack([X[:,0],X[:,1],abs(X[:,2])],1); An=np.stack([NX[:,0],NX[:,1],NX[:,2]*np.where(X[:,2]<0,-1,1)],1); GX=tetangga(Q2,n)
    w=lambda *b:sum(W[:,bi[x+s]] for x in b for s in 'RL'); la,lb,pa,be=w('hS','S','A','hE')>.5,w('hE','F','FT')>.5,w('hH','D','L','hK')>.5,w('hK','B','hA')>.5; tg,kp,ks=w('T','hW')>.5,W[:,bi['H']]>.5,w('K')>.5; badan=~(tg|kp|ks)&(A[:,1]>-8)
    de=np.zeros(n); ri=np.zeros(n); KD=.82 if LK else .22
    def garis(T,wd,d,ok):
        nonlocal de,ri; T=np.array(T,float); q=[]
        for _ in range(3): T[1:-1]=.5*T[1:-1]+.25*(T[:-2]+T[2:])
        for a,b in zip(T[:-1],T[1:]): c=max(2,int(np.linalg.norm(b-a)/.35)); q+=[a+(b-a)*t for t in np.linspace(0,1,c)]
        q=np.array(q); s=np.linspace(0,1,len(q)); I=np.where(ok)[0]; rr,i=cKDTree(q).query(A[I],distance_upper_bound=6); z=np.isfinite(rr); I=I[z]; rr=rr[z]; i=i[z]; lunak=np.clip(np.minimum(s[i],1-s[i])*7,.15,1); wd=wd*.7
        de[I]=np.minimum(de[I],-d*KD*lunak*np.exp(-(rr/wd)**2)); ri[I]=np.maximum(ri[I],d*KD*.5*lunak*np.exp(-((rr-2.8*wd)/(1.9*wd))**2))
    def rapat(T,l):
        q=[]
        for a,b in zip(T[:-1],T[1:]): a,b=np.array(a,float),np.array(b,float); c=max(2,int(np.linalg.norm((b-a)*l)/.8)); q+=[a+(b-a)*t for t in np.linspace(0,1,c,endpoint=False)]
        return q+[np.array(T[-1],float)]
    # garis di badan ditulis untuk Melan, lalu disesuaikan dengan tinggi leher dan lebar bahu avatar
    sy=rk['leher'][1]/43.4; sz=r['b'][2]/16.5
    def dada(T,wd,d,muka=1): ok=badan&~la&(An[:,0]*muka>-.15); I=np.where(badan&(An[:,0]*muka>.1))[0]; k=cKDTree(A[I][:,1:]); garis([A[I[k.query([y*sy,z*sz])[1]]] for y,z in rapat(T,1)],wd,d,ok|(badan&(An[:,0]*muka>-.15)))
    def anggota(a,c,f,T,wd,d,sel):
        y=nor(r[c]-r[a]); f=nor(teg(np.array(f,float),y)); x=np.cross(y,f); LL=np.linalg.norm(r[c]-r[a]); I=np.where(sel)[0]; v=A[I]-r[a]; t=v@y/LL; th=np.arctan2(v@x,v@f); O=[]
        for t0,g in rapat(T,np.array([LL,.1])): g=np.radians(g); dg=np.angle(np.exp(1j*(th-g))); O.append(A[I[np.argmin((t-t0)**2*LL**2+(dg*5)**2)]])
        garis(O,wd,d,sel)
    PB=1 if LK else .25   # garis dada Octa tertutup atasan
    dada([(37,0),(25.5,0)],1.3,.5*PB); dada([(23,0),(12,0),(3,0)],1.1,.6); dada([(21.5,6.3),(16,6.9),(10,6.6),(4,5)],1.2,.62)
    for y in (20.2,15.4,10.8): dada([(y,.4),(y+.4,3.4),(y+.9,6.2)],.95,.5)
    dada([(24.6,1),(23.2,4.5),(23.4,8.5),(26,12.5),(30,15.2)],1.2,.8*PB); dada([(39,9.6),(35.5,12.8),(31.5,15.4)],1.1,.7); dada([(39.2,2),(39.2,7.5),(40,12.5)],1,.45)
    for y in (24.5,21.7,18.9,16.2): dada([(y,13.6),(y-2.2,11.2),(y-2.4,9.6)],.85,.3)
    dada([(8,12.2),(3.6,9),(-1,5.4)],1.15,.6); dada([(17,10.4),(12,8.6),(8,8.2)],1,.35)
    dada([(38,0),(22,0),(5,0)],1.4,.8,-1); dada([(36,6.4),(30.5,7),(26.8,8)],1.2,.65,-1); dada([(26.8,8),(28.4,12),(30.5,15)],1.15,.6,-1); dada([(35.5,9),(36.6,14.5)],1.1,.4,-1)
    dada([(25,12.8),(17,9),(9,4.2)],1.25,.55,-1); dada([(6,3.4),(3.4,1)],1,.4,-1)
    f=r['f']
    anggota('b','e',f,[(.0,30),(.3,50),(.56,84)],1,.65,la); anggota('b','e',f,[(.0,165),(.3,140),(.56,100)],1,.6,la); anggota('b','e',f,[(.06,95),(.3,92),(.5,90)],.8,.22,la)
    anggota('b','e',f,[(.52,88),(.95,72)],.95,.62,la); anggota('b','e',f,[(.28,-88),(.95,-80)],.95,.62,la); anggota('b','e',f,[(.42,148),(.7,158),(.88,178)],.85,.48,la); anggota('b','e',f,[(.42,-142),(.7,-155),(.88,-178)],.85,.48,la)
    anggota('e','t',f,[(.03,42),(.4,30),(.82,15)],.8,.45,lb); anggota('e','t',f,[(.08,172),(.9,165)],.8,.42,lb); anggota('e','t',f,[(.1,105),(.72,112)],.8,.4,lb); anggota('e','t',f,[(.1,-60),(.6,-40)],.8,.32,lb)
    X0=[1,0,0]
    anggota('p','l',X0,[(.12,34),(.5,30),(.86,18)],1.1,.6,pa); anggota('p','l',X0,[(.2,-30),(.6,-26),(.88,-12)],1.1,.6,pa); anggota('p','l',X0,[(.1,-10),(.4,-62),(.7,-72),(.95,-66)],1,.42,pa); anggota('p','l',X0,[(.62,-40),(.8,-52),(.95,-40)],.9,.32,pa)
    anggota('p','l',X0,[(.12,108),(.95,102)],1.05,.55,pa); anggota('p','l',X0,[(.3,-112),(.95,-114)],1.05,.48,pa); anggota('p','l',X0,[(.32,180),(.94,180)],1.05,.5,pa)
    lt=pa|be; anggota('p','l',X0,[(.93,0),(.95,28),(1.0,36),(1.05,24),(1.07,0),(1.05,-24),(1.0,-36),(.95,-28),(.93,0)],.75,.42,lt)
    anggota('l','m',X0,[(.1,-22),(.45,-18),(.85,-10)],.9,.4,be); anggota('l','m',X0,[(.1,30),(.45,34),(.78,28)],.9,.4,be); anggota('l','m',X0,[(.06,180),(.44,180)],1,.62,be); anggota('l','m',X0,[(.44,180),(.48,150),(.42,122),(.14,106)],.95,.55,be); anggota('l','m',X0,[(.44,180),(.55,-148),(.48,-118),(.14,-104)],.95,.6,be); anggota('l','m',X0,[(.6,142),(.97,140)],.9,.45,be); anggota('l','m',X0,[(.6,-142),(.97,-140)],.9,.45,be)
    # otot sebagai gumpalan: alur di antara dua otot yang bersebelahan, dan perut otot yang menonjol
    OB=np.zeros((n,16)); gb=np.zeros(n); bagb=np.zeros(n); mn=np.argmax(np.stack([w('Kl')+sum(W[:,bi[b]] for b in ('P','PC','C','NK','H')),w('hS','S','A'),w('hE','F','FT','hW'),w('hH','D','L','hK'),w('B','hA'),w('T'),w('K')]),0); GRP={'bisep':0,'trisep':1,'lengan':2,'bahu':3,'dada':4,'punggung':5,'perut':6,'bokong':7,'paha depan':8,'paha dalam':8,'hamstring':9,'betis':10,'pinggang':6,'pinggul':8}; al=np.zeros(n)
    def isi(z,Lm,X):
        a,b,gap,t,i,d0=dekat(Lm,X); ww=np.clip(.5-gap*.55,0,.5); OB[np.where(z)[0],a]+=1-ww; OB[np.where(z)[0],b]+=ww; al[z]=np.where(a!=b,1,.75)*np.exp(-(gap/.42)**2)*(d0<3.2); nama=[q[8] for q in Lm]; gp=np.array([GRP.get(x,11) for x in nama]); gb[z]=gp[i]; bagb[z]=np.where(gp[i]<11,(4*t*(1-t))**1.3*np.clip(1.25-np.abs(d0)*.18,0,1)*np.clip(gap*.9+.25,0,1),0)
    for s,sg in (('R',1),('L',-1)):
        for k,(kk,(a,c,LL)) in enumerate({'lenganA':('b','e',25),'lenganB':('e','t',23),'paha':('p','l',35),'betis':('l','m',34)}.items(),1):
            z=(mn==k)&(X[:,2]*sg>0); rr=rk[s]; y=nor(rr[c]-rr[a]); ff=nor(teg(rr['f'] if k<3 else np.array([1.,0,0]),y)); xx=np.cross(y,ff)*sg; v=X[z]-rr[a]; q=1.05 if LK else 1.2; isi(z,tb['BAGIAN'][kk],np.stack([v@xx*q,v@y/np.linalg.norm(rr[c]-rr[a])*LL,v@ff*q],1))
    z=mn==0; isi(z,tb['BADAN'],np.stack([A[z,2]/sz,A[z,1]/sy,A[z,0]-.6],1)); OB[mn>4,0]=1
    for _ in range(12): OB=.5*OB+.5*(GX@OB); gbw=bagb
    for _ in range(16): bagb=.5*bagb+.5*(GX@bagb)
    de=np.minimum(de,-al*(.2 if LK else .09)*(badan|la|lb|pa|be)); de=de+ri*(de>-.12)
    for _ in range(2): de=.55*de+.45*(GX@de)
    muka=np.clip((A[:,1]-(rk['leher'][1]+6))/3,0,1); de*=1-muka
    X=X+NX*de[:,None]; Y=Y+normal(Y,Q2)*de[:,None]
    if not LK: rr=np.linalg.norm(A-np.array([B['pk'][0],B['pk'][1],abs(B['pk'][2])]),axis=1); bagb[rr<10]=0
    # Dua titik tengah dan cermin dijaga tepat
    NX,NY=normal(X,Q2),normal(Y,Q2)
    def lekuk(P,Nm,k):
        q=P.copy()
        for _ in range(k): q=.4*q+.6*(GX@q)
        return ((q-P)*Nm).sum(1)
    cv=np.clip(lekuk(X,NX,6)*1.25,-.25,.4)+np.clip(lekuk(X,NX,60)*.34,-.3,.5)
    for _ in range(2): cv=.5*cv+.5*(GX@cv)
    # warna sendi, rambut, alis, mata, bibir
    sd=np.zeros(n)
    def bola(c,rr,k=1,arah=None,lebar=None):
        nonlocal sd; v=X-c; d=np.linalg.norm(v,axis=1)
        if arah is not None: a=abs(v@arah); d=np.where(d<lebar,a,99)
        sd=np.maximum(sd,k*np.clip(1.5-1.5*d/rr,0,1))
    # rona kulit: bibir penuh, pipi dan ujung hidung tipis, siku, lutut, dan buku jari sangat tipis
    for s in 'RL':
        q=rk[s]; bola(q['e'],6,.16); bola(q['l']+[2,0,0],7,.16); bola(q['g'],7,.14); bola(q['m']+[2,-3,0],6,.12)
    kpl=W[:,bi['H']]>.6; at=X[kpl,1].max(); ey=np.array([X[(L@MATA)>.99][:,1].mean(),abs(X[(L@MATA)>.99][:,2]).mean(),X[(L@MATA)>.99][:,0].max()]); mt=(L@MATA)>.5
    H=X-np.array([0,ey[0],0]); az=np.degrees(np.arctan2(A[:,2],X[:,0]-1.5)); garisR=np.interp(az,[0,35,62,80,100,140,180],[6.6,6.2,4.4,.6,-1.2,-5.4,-6.4] if LK else [6.4,5.9,3.6,-.6,-2,-5.6,-6.6]); ram=np.clip((H[:,1]-garisR)/1.1,0,1)*kpl*(~mt); tl=(H[:,1]>-6.5)&(H[:,1]<(1.4 if LK else 1.1))&(az>74)&(az<126)&(A[:,2]>(6.35 if LK else 6.3)); ram[tl]=0
    for _ in range(2): ram=.5*ram+.5*(GX@ram)
    for sg in (1,-1): bola(np.array([X[kpl,0].max()-4.2,ey[0]-3.6,sg*4.2]),3.4,.3 if LK else .42)
    bola(np.array([X[kpl,0].max()-.6,ey[0]-4,0]),2,.2); bb=np.clip((L@BIBIR[u])*1.9-.2,0,1)
    for _ in range(2): bb=.6*bb+.4*(GX@bb)
    sd=np.maximum(sd,bb)
    kode=np.zeros(n); iris=np.hypot(A[:,2]-ey[1],H[:,1]); kode[mt]=np.clip(1-iris[mt]/1.5,0,1)*.5+.5   # di atas .5: mata
    dm,_=cKDTree(X[mt&(X[:,0]>ey[2]-2.2)]).query(X,distance_upper_bound=1.2); bulu=np.where(np.isfinite(dm),np.exp(-(dm/(.2 if LK else .3))**2),0)*np.clip((H[:,1]+.35)/.5,.25 if LK else .35,1)*kpl*(~mt)*(.7 if LK else 1); kode=np.where(mt,kode,bulu*.11)
    # alis: jalur di permukaan dahi, digambar sebagai helai rambut di busana.js
    EX=[L@e for e in B['EK']]; muka=np.where((X[:,0]>3)&kpl&(~mt)&(NX[:,0]>.15)&(A[:,2]*np.sign(1)>0)&(X[:,2]>0))[0]; pm=cKDTree(X[muka][:,1:]); alis=[]
    bd=np.where(bb>.5)[0]; ym=X[bd,1].mean(); dl,_=cKDTree(X[bd]).query(X,distance_upper_bound=.9); sela=np.isfinite(dl)&(NX[:,0]<.3)&(abs(X[:,1]-ym)<1)&(A[:,2]<abs(X[bd,2]).max()*1.12)&kpl; kode=np.where(sela,.16,kode); dekatb=np.isfinite(dl)&(abs(X[:,1]-ym)<.6)&(A[:,2]<abs(X[bd,2]).max()*1.1)&(NX[:,0]<.62)&kpl; db2=dekatb*.85; db2=np.maximum(db2,.5*db2+.5*(GX@db2)); sd=np.maximum(sd,db2); cv=np.where(dekatb&(NX[:,1]>.35)&(NX[:,0]<.8),np.maximum(cv,.3),cv)   # sela bibir gelap, bagian dalam bibir ikut berwarna bibir
    for t in np.linspace(0,1,10):
        z=ey[1]+(-1.6 if LK else -1.45)+(3.9 if LK else 3.75)*t; y=ey[0]+np.interp(t,[0,.62,1],[1.75,2.35,1.75] if LK else [1.95,2.65,2.1]); dd,ii=pm.query([y,z],k=6); w_=1/(dd+.05); w_/=w_.sum(); ii=muka[ii]; alis.append([[float((X[ii,0]*w_).sum()),float(y),float(z)],nor((NX[ii]*w_[:,None]).sum(0)).tolist(),*[(e[ii]*w_[:,None]).sum(0).tolist() for e in EX]])
    C=np.array([p[0] for p in alis]); C=np.concatenate([C[:-1]+(C[1:]-C[:-1])*t for t in np.linspace(0,1,6)]); db,_=cKDTree(C).query(A); kode=np.maximum(kode,np.where(mt|~kpl,0,np.exp(-(db/(.3 if LK else .2))**2)*.07))
    print(B['LK'],'titik',n,'mata',ey.round(2),'puncak',round(at,2),'alur',de.min().round(2),de.max().round(2),'bahu',r['b'].round(2),'leher',rk['leher'].round(2),'genggam',r['g'].round(2),'pergelangan',r['t'].round(2))
    return dict(X=X,Y=Y,NX=NX,NY=NY,cv=cv,sd=sd,ram=ram,kode=kode,W=W,OB=OB,gb=gb,gw=bagb,EX=EX,alis=alis,bulu=B['bulu'],Q=Q2,cel=B['celana'](X),rk=rk,ey=ey)
