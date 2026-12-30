# Membuat web/tubuh.js. Pakai: NODE_PATH=/letak/node_modules MAKEHUMAN=/letak/makehuman python3 alat/tubuh/tulis.py
from avatar import *; import tempfile,sys
A=[pahat(avatar(j)) for j in ('melan','okta')]; M=A[0]; n=len(M['X']); r3=lambda v:[round(float(x),4) for x in v]
o=np.argsort(-M['W'],1)[:,:4]; w4=np.take_along_axis(M['W'],o,1); w4/=w4.sum(1)[:,None]; om=np.argsort(-M['OB'],1)[:,:3]; wm=np.take_along_axis(M['OB'],om,1); wm/=wm.sum(1)[:,None]
with tempfile.TemporaryDirectory() as k:
    f=lambda nm,a,t:np.ascontiguousarray(a).astype(t).tofile(f'{k}/{nm}')
    f('q',M['Q'],'<u4'); f('b',o,'u1'); f('w',w4,'<f4'); f('m',om,'u1'); f('mw',wm,'<f4'); f('gb',M['gb'],'u1'); f('gw',M['gw'],'<f4')
    for i,a in enumerate(A):
        for s in ('X','Y','NX','NY','cv','sd','ram','kode','cel'): f(s+str(i),a[s],'<f4')
    json.dump(dict(n=n,TL=TL,av=[dict(leher=r3(a['rk']['leher']),R={x:r3(v) for x,v in a['rk']['R'].items()},L={x:r3(v) for x,v in a['rk']['L'].items()},mata=r3(a['ey']),celana=[PINGGANG,KAKI]) for a in A]),open(k+'/info.json','w'))
    subprocess.run(['node',SINI+'/ringkas.js',k,os.environ.get('KELUAR',SINI+'/../../web/tubuh.js')],check=True)
