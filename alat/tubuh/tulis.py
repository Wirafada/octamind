# Membuat web/tubuh.js. Pakai: NODE_PATH=/letak/node_modules MAKEHUMAN=/letak/makehuman python3 alat/tubuh/tulis.py
from avatar import *; import tempfile,sys
A=[pahat(avatar(j)) for j in ('melan','octa')]; M=A[0]; n=len(M['X']); r3=lambda v:[round(float(x),4) for x in v]
# Paling banyak empat tulang per titik. Bobot tulang yang tidak kebagian tempat pindah ke kerabat terdekatnya, supaya pergantian tulang tidak membuat kulit dan tepi kain patah.
KERABAT=dict(NK='C H',PC='C P',Kl='hS C S',hS='S Kl',S='hS A',A='S hE',hE='A F',F='hE FT',FT='F hW',hH='P D',D='hH L',L='D hK',hK='L B',B='hK hA')
def empat(W):
    W=W.copy(); ki={}; c=lambda b:np.clip(W[:,bi[b]]/.05,0,1); sb=[(W>1e-3).sum(1)>4]
    # Di bahu ada lebih dari empat tulang yang berebut. Yang lemah dilebur sedikit demi sedikit ke tetangganya, jadi batasnya tidak terlihat.
    for s in 'RL':
        for syarat,dari,ke in (('NK','S'+s,'hS'+s),('A'+s,'Kl'+s,'hS'+s),('PC','Kl'+s,'C'),('PC','hS'+s,'S'+s),('A'+s,'PC','C'),('H','C','NK'),('H','Kl'+s,'NK')):
            r=c(syarat); W[:,bi[ke]]+=W[:,bi[dari]]*r; W[:,bi[dari]]*=1-r
    # Ketiak: kulit di sisi rusuk lebih ikut dada, jadi tidak tertarik seperti sayap saat lengan diangkat.
    r0=M['rk']['R']; X0=np.stack([M['X'][:,0],M['X'][:,1],abs(M['X'][:,2])],1)-r0['b']; ya=nor(r0['e']-r0['b']); sj=X0@ya; bw=np.clip(-(X0-ya*sj[:,None])[:,1]/4,0,1)
    for s in 'RL':
        la=sum(W[:,bi[b+s]] for b in ('S','A','hE','F','FT','hW','T')); t=np.clip((la-.12)/.8,0,1); f=np.where(la>1e-6,(1-bw)+bw*t*t*(3-2*t)/np.maximum(la,1e-6),1)
        for b in ('S','A'): W[:,bi['C']]+=W[:,bi[b+s]]*(1-f); W[:,bi[b+s]]*=f
    o=np.argsort(-W,1); L=W[np.arange(len(W)),o[:,4]]; print('titik berebut lebih dari 4 tulang:',int(sb[0].sum()),'->',int((L>1e-3).sum()),'bobot kelima terbesar',round(float(L.max()),3),[TL[j] for j in o[L.argmax(),:6]])
    for j,nm in enumerate(TL):
        d,s=(nm,'') if nm in KERABAT else (nm[:-1],nm[-1]); ki[j]=[bi[x] if x in bi else bi[x+s] for x in KERABAT.get(d,'').split() if x in bi or x+s in bi]
    for i in np.nonzero(W[np.arange(len(W)),o[:,4]]>1e-4)[0]:
        ada=set(o[i,:4])
        for j in o[i,4:]:
            if W[i,j]<=1e-4: break
            t=next((k for k in ki[j] if k in ada),None)
            if t is not None: W[i,t]+=W[i,j]
    o=o[:,:4]; return np.take_along_axis(W,o,1),o
w4,o=empat(M['W']); w4/=w4.sum(1)[:,None]; om=np.argsort(-M['OB'],1)[:,:3]; wm=np.take_along_axis(M['OB'],om,1); wm/=wm.sum(1)[:,None]
# Titik sentuh: 110 titik kulit badan, kepala, dan pangkal paha, dipakai raga.js untuk menempelkan badan tepat di lantai.
def kontak(a):
    X=a['X']; W=a['W']; g=lambda *b:sum(W[:,bi[x]] for x in b); O=[]; kp=g('H')>.9
    for nm,c,ys,na in ((0,[0,0],np.arange(-11,45,4.),12),(1,[a['rk']['leher'][0]+1.5,0],np.arange(a['ey'][0]-2,a['ey'][0]+9,3.5),8)):
        s=(g('P','PC','C','NK','hSR','hSL','KlR','KlL','hHR','hHL','DR','DL')>.75) if nm==0 else kp
        for y in ys:
            I=np.where(s&(abs(X[:,1]-y)<1.6))[0]
            if not len(I): continue
            for t in np.arange(na)*2*np.pi/na+.2: d=np.array([np.cos(t),np.sin(t)]); O.append(I[np.argmax((X[I][:,[0,2]]-c)@d)])
    r=[]
    for i in dict.fromkeys(O): o=np.argsort(-W[i])[:3]; w=W[i,o]/W[i,o].sum(); p=X[i]*1. if not kp[i] else X[i]+a['NX'][i]*(.5 if X[i,0]<2 else .1); r.append([*r3(p),*[int(v) for v in o],*[round(float(v),3) for v in w]])
    return r
with tempfile.TemporaryDirectory() as k:
    f=lambda nm,a,t:np.ascontiguousarray(a).astype(t).tofile(f'{k}/{nm}')
    f('q',M['Q'],'<u4'); f('b',o,'u1'); f('w',w4,'<f4'); f('m',om,'u1'); f('mw',wm,'<f4'); f('gb',M['gb'],'u1'); f('gw',M['gw'],'<f4')
    for i,a in enumerate(A):
        f('E'+str(i),np.concatenate(a['EX'],1),'<f4')
        for s in ('X','Y','NX','NY','cv','sd','ram','kode','cel'): f(s+str(i),a[s],'<f4')
    json.dump(dict(n=n,TL=TL,av=[dict(leher=r3(a['rk']['leher']),R={x:r3(v) for x,v in a['rk']['R'].items()},L={x:r3(v) for x,v in a['rk']['L'].items()},mata=r3(a['ey']),alis=[[r3(v) for v in p] for p in a['alis']],bulu={k:[[r3(v) for v in p] for p in L] for k,L in a['bulu'].items()},celana=[PINGGANG,KAKI],kontak=kontak(a)) for a in A]),open(k+'/info.json','w'))
    subprocess.run(['node',SINI+'/ringkas.js',k,os.environ.get('KELUAR',SINI+'/../../web/tubuh.js')],check=True)
