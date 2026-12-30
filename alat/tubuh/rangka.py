from dasar import *; import re, sys, base64
S=8.2; hip=(J['upperleg01.L____head']+J['upperleg01.R____head'])/2
def D(a): a=(np.asarray(a)-hip)*S; return np.stack([a[...,2],a[...,1],-a[...,0]],-1)
j=lambda n,e='head':D(J[f'{n}____{e}'])
nor=lambda v:v/np.linalg.norm(v)
Q=F['body']+F['helper-l-eye']+F['helper-r-eye']
Q=np.array([q if len(q)==4 else q+[q[0]] for q in Q])
u,inv=np.unique(Q,return_inverse=True); Q=inv.reshape(Q.shape); P=D(V[u]); idx={v:i for i,v in enumerate(u)}
N=len(P); assert all(len(set(q))==4 for q in Q)
# tulang
TL=['P','PC','C','NK','H']; ARM=['hS','S','A','hE','F','FT','hW','T']; LEG=['hH','D','L','hK','B','hA','K']
for s in 'RL': TL+= [a+s for a in ARM+LEG]
bi={n:i for i,n in enumerate(TL)}
def peta(n):
    s=n[-1] if n[-2:] in('.L','.R') else ''; b=n[:-2] if s else n
    if b in('root','pelvis','spine05'): return 'P'
    if b=='spine04': return 'PC'
    if b in('spine03','spine02','spine01','breast','clavicle'): return 'C'
    if b in('neck01','neck02'): return 'NK'
    if b=='shoulder01': return 'hS'+s
    if b=='upperarm01': return 'S'+s
    if b=='upperarm02': return 'A'+s
    if b=='lowerarm01': return 'F'+s
    if b=='lowerarm02': return 'FT'+s
    if b=='wrist' or b.startswith(('metacarpal','finger')): return 'T'+s
    if b=='upperleg01': return 'D'+s
    if b=='upperleg02': return 'L'+s
    if b in('lowerleg01','lowerleg02'): return 'B'+s
    if b.startswith(('foot','toe')): return 'K'+s
    return 'H'
WT=np.zeros((N,len(TL))); jari={}
for n,L in W.items():
    for v,w in L:
        if v in idx:
            WT[idx[v],bi[peta(n)]]+=w
            if 'finger' in n: jari.setdefault(n,np.zeros(N))[idx[v]]+=w
kos=WT.sum(1)<1e-6; WT[kos,bi['H']]=1; print('tanpa bobot',kos.sum())
WT/=WT.sum(1)[:,None]
# haluskan bobot
import scipy.sparse as sp
E=np.concatenate([Q[:,[a,(a+1)%4]] for a in range(4)]); A=sp.coo_matrix((np.ones(len(E)),(E[:,0],E[:,1])),(N,N)).tocsr(); A=((A+A.T)>0).astype(float); G=sp.diags(1/np.asarray(A.sum(1)).ravel())@A
tg=WT[:,[bi['TR'],bi['TL'],bi['H']]].sum(1)
for _ in range(5): WT=np.where((tg>.5)[:,None],WT,.5*WT+.5*(G@WT))
for s in 'RL':
    for a,h,b in (('A','hE','F'),('FT','hW','T'),('P','hH','D'),('L','hK','B'),('B','hA','K')):
        a=a if a=='P' else a+s; w=np.minimum(WT[:,bi[a]],WT[:,bi[b+s]]); WT[:,bi[a]]-=w; WT[:,bi[b+s]]-=w; WT[:,bi[h+s]]+=2*w
o=np.argsort(-WT,1)[:,:4]; w4=np.take_along_axis(WT,o,1); w4/=w4.sum(1)[:,None]; print('sisa',(1-np.take_along_axis(WT,o,1).sum(1)).max())
# kerangka awal
rk={}
teg=lambda a,n:a-n*np.dot(a,n)
for s in 'RL':
    b,e,t=j('upperarm01.'+s),j('lowerarm01.'+s),j('wrist.'+s); y=nor(e-b); f=nor(teg(nor(t-e),y)); k=[j(f'finger{i}-1.{s}') for i in range(1,6)]
    hy=nor(k[2]-t); pn=nor(np.cross(k[1]-t,k[4]-t)); tip=j(f'finger3-3.{s}','tail'); pn=pn if np.dot(k[0]-t,pn)>0 else -pn; pn=nor(teg(pn,hy)); print(s,'telapak',pn.round(2),'siku',f.round(2),'jempol',nor(j(f'finger1-3.{s}','tail')-t).round(2), np.degrees(np.arccos(np.dot(nor(t-e),y))))
    p,l,m=j('upperleg01.'+s),j('lowerleg01.'+s),j('foot.'+s); tj=j(f'toe2-1.{s}')-m; tj[1]=0; tj=nor(tj)
    rk[s]=dict(b=b,e=e,t=t,f=f,hy=hy,pn=pn,p=p,l=l,m=m,tj=tj)
    # kepalan
rk['leher']=j('neck01'); print(rk['leher'],rk['R']['b'],rk['R']['p'],rk['R']['m'],'lantai',P[:,1].min(), [np.linalg.norm(rk['R'][a]-rk['R'][c]) for a,c in ('be','et','pl','lm')])
def rot(ax,a): 
    ax=nor(ax); K=np.array([[0,-ax[2],ax[1]],[ax[2],0,-ax[0]],[-ax[1],ax[0],0]]); return np.eye(3)+np.sin(a)*K+(1-np.cos(a))*K@K
SUDUT={1:((25,'y'),(35,'t'),(50,'t')),2:(70,88,48),3:(74,90,50),4:(77,90,50),5:(80,88,48)}
FI=P.copy()
for s in 'RL':
    r=rk[s]; acc=np.zeros_like(P); tot=np.zeros(N)
    for f in range(1,6):
        M=np.eye(4)
        for g in range(1,4):
            n=f'finger{f}-{g}.{s}'; h,t=j(n),j(n,'tail'); d=nor(t-h)
            if f>1: ax=np.cross(d,r['pn']); a=SUDUT[f][g-1]
            else:
                lit=nor(j(f'finger5-1.{s}')-j(f'finger2-1.{s}')); 
                tuju=[nor(lit*.3+r['pn']*.8+r['hy']*.9),nor(lit*.8+r['pn']*.35+r['hy']*.5),nor(lit*1+r['pn']*-.1+r['hy']*.2)][g-1]; ax=np.cross(d,tuju); a=np.degrees(np.arccos(np.clip(np.dot(d,tuju),-1,1)))
            if f>1:
                Rr=rot(ax,np.radians(a)); X=np.eye(4); X[:3,:3]=Rr; X[:3,3]=h-Rr@h; M=M@X; Mb=M
            else:
                # arah tujuan mutlak
                Rr=rot(ax,np.radians(a)); X=np.eye(4); X[:3,:3]=Rr; h2=(M@np.append(h,1))[:3]; X[:3,3]=h2-Rr@h; Mb=X; M=X
            w=jari.get(n,np.zeros(N)); acc+=w[:,None]*(P@Mb[:3,:3].T+Mb[:3,3]); tot+=w
    m=tot>0; FI[m]=(acc+(1-np.minimum(tot,1))[:,None]*P)[m]/np.maximum(tot,1)[m][:,None]
