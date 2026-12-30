"""Menguji aplikasi di emulator: halaman, penahan, alarm, catatan melayang, dan musik."""
import json, re, subprocess, sys, time, urllib.request, websocket

P = 'id.octagon.octamind'
HASIL = open('hasil/emulator.txt', 'w')
jumlah = [0, 0]


def catat(*a):
    t = ' '.join(map(str, a))
    print(t)
    HASIL.write(t + '\n')
    HASIL.flush()


def sh(*a, biner=False):
    r = subprocess.run(['adb', *a], capture_output=True, timeout=120)
    return r.stdout if biner else (r.stdout + r.stderr).decode(errors='replace').strip()


def adb(t):
    return sh('shell', t)


def cek(n, v):
    jumlah[0 if v else 1] += 1
    catat('ok   ' if v else 'GAGAL', n)


def gambar(n):
    open(f'hasil/hp-{n}.png', 'wb').write(sh('exec-out', 'screencap', '-p', biner=True))


def tunggu(f, detik=20):
    a = time.time() + detik
    while time.time() < a:
        try:
            v = f()
            if v:
                return v
        except Exception as e:
            catat('  coba lagi:', type(e).__name__, str(e)[:120])
        time.sleep(1)
    return None


def js(t):
    pid = adb(f'pidof {P}')
    sh('forward', 'tcp:9222', f'localabstract:webview_devtools_remote_{pid}')
    L = json.load(urllib.request.urlopen('http://127.0.0.1:9222/json', timeout=40))
    u = next(x for x in L if x['url'].startswith('https://octa.lokal'))['webSocketDebuggerUrl']
    w = websocket.create_connection(u, timeout=20, suppress_origin=True)
    w.send(json.dumps({'id': 1, 'method': 'Runtime.evaluate', 'params': {'expression': t, 'returnByValue': True, 'awaitPromise': True}}))
    while True:
        r = json.loads(w.recv())
        if r.get('id') == 1:
            break
    w.close()
    r = r['result']
    if 'exceptionDetails' in r:
        catat('  JS:', json.dumps(r['exceptionDetails'])[:300])
    return r['result'].get('value')


def halaman():
    js('1')
    return len([x for x in json.load(urllib.request.urlopen('http://127.0.0.1:9222/json', timeout=40)) if x['url'].startswith('https://octa.lokal/hp')])


def ketuk(t):
    adb('uiautomator dump /sdcard/u.xml')
    m = re.search(r'text="' + t + r'"[^>]*bounds="\[(\d+),(\d+)\]\[(\d+),(\d+)\]"', adb('cat /sdcard/u.xml'))
    if m:
        a, b, c, d = map(int, m.groups())
        adb(f'input tap {(a + c) // 2} {(b + d) // 2}')


def depan():
    m = re.search(r'(?:mResumedActivity|topResumedActivity)=?:? ?ActivityRecord\{\S+ \S+ (\S+)', adb('dumpsys activity activities'))
    return m.group(1) if m else ''


def bingkai(judul):
    """Letak jendela melayang menurut Android. Formatnya berbeda antar versi, jadi dicari di dalam bagiannya sendiri."""
    for x in re.split(r'\n\s*(?=Window #\d+ Window\{)', adb('dumpsys window windows')):
        if judul in x.split('\n')[0]:
            m = re.search(r'(?<![a-zA-Z])m?[fF]rame=\[(-?\d+),(-?\d+)\]\[(-?\d+),(-?\d+)\]', x)
            if m:
                return tuple(map(int, m.groups()))
            catat('  jendela:', x[:1500])
    return (0, 0, 0, 0)


def usap(a, b, c, d):
    adb(f'input swipe {a} {b} {c} {d} 700')
    time.sleep(1)


def buka(p='.Utama'):
    adb(f'am start -n {P}/{p}')
    time.sleep(2)


def utama():
    # Layanan Google di emulator sering memulai ulang di tengah uji, dan Android ikut menutup aplikasi yang sedang memakai fontnya.
    adb('pm disable-user --user 0 com.google.android.gms')
    adb('settings put global window_animation_scale 0')
    catat(sh('install', '-r', '-g', 'android/app/build/outputs/apk/debug/app-debug.apk'))
    adb('logcat -c')
    buka()
    cek('halaman terbuka', tunggu(lambda: js("halKini==='layar'&&!!INANG.izinHp.versi"), 60))
    time.sleep(2)
    gambar('1-hari-ini')
    cek('izin terbaca', js('INANG.izinHp.penjaga===false&&INANG.izinHp.kabar===true'))
    js("location.hash='penahan'")
    cek('daftar aplikasi', tunggu(lambda: js("document.querySelectorAll('.apl button').length>3")))
    app = js('JSON.stringify(appHp)')
    catat('aplikasi:', app[:900])
    L = [x['p'] for x in json.loads(app)]
    sasaran = next(x for x in ('com.google.android.youtube', 'com.google.android.deskclock', 'com.google.android.calendar', 'com.android.camera2', L[0]) if x in L)
    catat('sasaran:', sasaran)
    js(f"if(!s.tahanHp.app.includes('{sasaran}'))s.tahanHp.app.push('{sasaran}');simpan()")
    time.sleep(1)
    gambar('2-penahan')
    # keuangan: dikunci PIN, isinya terenkripsi di HP
    js("location.hash='uang'")
    time.sleep(1)
    js("uangPesan('mulai',{pin:'2468'}).then(()=>uangPesan('tambah',{t:{id:'e1',t:'2026-12-26',j:'keluar',rp:25000,kat:'Makan',dom:'tunai',ke:'',cat:'UJIUANG'}}))")
    cek('keuangan terbuka', tunggu(lambda: js("!!(dana.u&&dana.u.trx.length===1)")))
    gambar('2b-keuangan')
    js("uangPesan('kunci')")
    cek('keuangan terkunci', tunggu(lambda: js("!dana.u&&dana.keadaan==='kunci'")))
    cek('isi keuangan terenkripsi', 'UJIUANG' not in adb(f'run-as {P} cat files/uang.dat') and 'uang.dat' in adb(f'run-as {P} ls files'))
    js("location.hash='layar'")
    # penahan
    adb(f'settings put secure enabled_accessibility_services {P}/{P}.Penjaga')
    adb('settings put secure accessibility_enabled 1')
    cek('penahan menyala', tunggu(lambda: js('INANG.izinHp.penjaga===true')))
    # catur: hitung mundur melayang, lalu tombol buka
    adb("sh -c 'echo \"chrome --disable-fre --no-default-browser-check --no-first-run\" > /data/local/tmp/chrome-command-line'")
    adb('am set-debug-app --persistent com.android.chrome')
    js("s.syarat={aktif:false,untuk:['YouTube']};simpan()")
    time.sleep(1)
    cek('catur tidak bisa dimatikan langsung', json.loads(adb(f'run-as {P} cat files/data.json')).get('syarat', {}).get('aktif', True))
    adb(f'am force-stop {P}')
    d = json.loads(adb(f'run-as {P} cat files/data.json'))
    d['syarat'] = {'aktif': True, 'tunda': 1, 'untuk': ['YouTube'], 'gratis': 60, 'belajar': {'aktif': False}}
    open('hasil/data-uji.json', 'w').write(json.dumps(d))
    sh('push', 'hasil/data-uji.json', '/data/local/tmp/data-uji.json')
    adb('chmod 644 /data/local/tmp/data-uji.json')
    adb(f'run-as {P} cp /data/local/tmp/data-uji.json files/data.json')
    # 14 menit catur sudah dimainkan, jadi tinggal 1 menit lagi sebelum 15 menit hiburan terbuka
    m = json.loads(adb(f'run-as {P} cat files/milik.json') or '{}')
    m['catur'] = {**(m.get('catur') or {}), 'ct': adb('date +%Y-%m-%d').strip(), 'cn': 14}
    open('hasil/milik-uji.json', 'w').write(json.dumps(m))
    sh('push', 'hasil/milik-uji.json', '/data/local/tmp/milik-uji.json')
    adb('chmod 644 /data/local/tmp/milik-uji.json')
    adb(f'run-as {P} cp /data/local/tmp/milik-uji.json files/milik.json')
    buka()
    # Android menghapus izin ini beberapa saat setelah aplikasi dipaksa berhenti, jadi dipasang sampai layanannya benar-benar tersambung.
    time.sleep(4)

    def sambung():
        if 'label=Penahan' in adb('dumpsys accessibility'):
            return js('INANG.izinHp.penjaga===true&&s.syarat.tunda===1')
        adb('settings put secure enabled_accessibility_services null')
        time.sleep(1)
        adb(f'settings put secure enabled_accessibility_services {P}/{P}.Penjaga')
        adb('settings put secure accessibility_enabled 1')
        time.sleep(3)
    # harus tetap tersambung 15 detik berturut-turut, karena pencabutannya bisa datang terlambat
    def stabil():
        for _ in range(5):
            if not sambung():
                return False
            time.sleep(3)
        return True
    cek('penahan menyala lagi', tunggu(stabil, 120))
    # aplikasi tadi dipaksa berhenti: keuangan harus terkunci dan isinya awet
    js("location.hash='uang'")
    time.sleep(1)
    js("uangPesan('buka',{pin:'1111'})")
    time.sleep(1)
    cek('PIN salah ditolak', js("!dana.u&&/salah/.test(dana.galat||'')"))
    js("uangPesan('buka',{pin:'2468'})")
    cek('keuangan awet', tunggu(lambda: js("!!(dana.u&&dana.u.trx.length===1)")))
    js("location.hash='layar'")
    lapis = lambda: 'OCTAMind catur' in adb('dumpsys window windows')
    milik = lambda k: json.loads(adb(f'run-as {P} cat files/milik.json')).get(k) or {}
    js("kirim('catur',{a:'buka'})")
    cek('pilihan menit tampil', tunggu(lambda: 'LayarTahan' in depan(), 15))
    time.sleep(1)
    gambar('6d2-pilih-menit')
    ketuk('60')
    time.sleep(1)
    gambar('6d3-enam-puluh')
    ketuk('Buka YouTube')
    time.sleep(6)
    gambar('6e-youtube')
    cek('youtube terbuka', 'youtube' in depan().lower() or 'permission' in depan().lower())
    adb(f'pm grant {sasaran} android.permission.POST_NOTIFICATIONS')
    adb(f'monkey -p {sasaran} -c android.intent.category.LAUNCHER 1')
    bar = lambda: json.loads(adb(f'run-as {P} cat files/milik.json')).get('nonton') or []
    cek('waktu hiburan berjalan', len(bar()) == 1)
    cek('bar waktu tampil', tunggu(lapis, 15))
    gambar('6e2-bar')
    buka()
    js("bukaDariHp('fokus')")
    cek('hitung mundur di halaman fokus', tunggu(lambda: js("!!document.querySelector('.ntw')")))
    gambar('6e3-fokus')
    js("kirim('nonton',{a:'selesai',apa:'YouTube'})")
    time.sleep(1)
    cek('menit yang dipakai tercatat', len(bar()) == 0 and 1 <= milik('catur').get('gn', 0) <= 5)
    js("s.syarat={...s.syarat,gratis:0};simpan()")
    time.sleep(1)
    js("kirim('nonton',{a:'pilih',apa:'YouTube'})")
    cek('batas 20 persen menahan', tunggu(lambda: 'LayarTahan' in depan(), 15))
    time.sleep(1)
    gambar('6e5-batas')
    adb('am start -a android.intent.action.VIEW -d https://lichess.org com.android.chrome')
    time.sleep(8)
    ketuk('No thanks')
    cek('kapsul catur tampil', tunggu(lapis, 30))
    time.sleep(2)
    gambar('6b-catur')
    a = bingkai('OCTAMind catur')
    usap((a[0] + a[2]) // 2, (a[1] + a[3]) // 2, 300, 1100)
    b = bingkai('OCTAMind catur')
    time.sleep(3)
    c = bingkai('OCTAMind catur')
    cek(f'kapsul bisa digeser {a} {b}', a[3] > a[1] and abs((b[1] + b[3]) // 2 - 1100) < 80 and b[0] >= 0 and b[0] < a[0])
    cek(f'kapsul tetap tampil {c}', c[3] > 0 and abs(c[1] - b[1]) < 10)
    gambar('6b2-digeser')
    catat(adb('logcat -d -s octa-jaga')[-900:])
    usap((c[0] + c[2]) // 2, (c[1] + c[3]) // 2, (a[0] + a[2]) // 2, (a[1] + a[3]) // 2)
    catat('  pelayanan:', adb('dumpsys accessibility | grep -i "bound services" -A2')[:300])
    buka()
    cek('halaman hitung mundur', tunggu(lambda: js("bukaDariHp('fokus');caturKini.aktif&&!!document.getElementById('cw')")))
    time.sleep(1)
    gambar('6c-catur-fokus')
    adb('am start -n com.android.chrome/com.google.android.apps.chrome.Main')
    cek('catur selesai', tunggu(lambda: milik('catur').get('cn', 0) >= 15, 150))
    time.sleep(2)
    gambar('6d-buka')
    cek('tombol buka tampil', lapis())
    buka()
    js("bukaDariHp('prodigi')")
    time.sleep(1)
    cek('rekap catur', js("(Object.values(s.caturHari||{})[0]||[0,0])[1]>=30"))
    gambar('6e4-prodigi')
    buka()
    lepas = "kirim('lepas',{a:'mulai',syarat:{...s.syarat,aktif:false}})"
    js(lepas)
    time.sleep(3)
    gambar('6g-jeda')
    cek('jeda tampil', js("!!$('jeda')"))
    adb('input keyevent 3')
    time.sleep(2)
    buka()
    cek('jeda batal saat ditinggal', js("!$('jeda')&&s.syarat.aktif===true"))
    js(lepas)
    cek('jeda selesai kalau ditunggu', tunggu(lambda: js("!$('jeda')&&s.syarat.aktif===false"), 80))
    js("s.syarat={...s.syarat,aktif:true};simpan()")
    time.sleep(1)
    # misi harian: tanpa menit gratis dan belum belajar, YouTube tetap tertutup walaupun belum selesai
    js("s.syarat={...s.syarat,gratis:0,belajar:{aktif:true,menit:30,nama:'Jepang'}};simpan()")
    time.sleep(1)
    js("kirim('catur',{a:'buka'})")
    cek('catur membuka 15 menit', tunggu(lambda: 'LayarTahan' in depan(), 15))
    time.sleep(1)
    gambar('6d4-dari-catur')
    ketuk('Buka YouTube')
    time.sleep(5)
    cek('15 menit terpakai semua', len(bar()) == 1 and bar()[0].get('menit') == 15 and bar()[0].get('gratis') == 0)
    buka()
    js("kirim('nonton',{a:'pilih',apa:'Instagram'})")
    cek('layar belajar tampil', tunggu(lambda: 'LayarTahan' in depan(), 15))
    time.sleep(1)
    gambar('6h-belajar')
    ketuk('Mulai belajar')
    time.sleep(2)
    buka()
    js("location.hash='fokus'")
    cek('fokus belajar berjalan', tunggu(lambda: js("!!(kerja&&/Jepang/.test(kerja.nama))")))
    time.sleep(1)
    gambar('3-fokus')
    js("kirim('akhiri',{alasan:''})")
    cek('belajar bahasa berhenti langsung', tunggu(lambda: js('!kerja'), 10))
    js('mulaiFokus()')
    cek('fokus lain langsung mulai', tunggu(lambda: js('!!kerja&&!kerja.luwes')))
    js("kirim('untuk',{bidang:'kerja',nama:'Gambar uji',kartu:'gu1'})")
    cek('fokus diberi keterangan', tunggu(lambda: js("kerja&&kerja.nama==='Gambar uji'&&kerja.kartu==='gu1'&&kerja.bidang==='kerja'")))
    js("kirim('jeda')")
    cek('fokus dijeda', tunggu(lambda: js('!!(kerja&&kerja.jeda)')))
    x1 = js('waktuFokus()'); time.sleep(3)
    cek('waktu berhenti saat jeda', x1 == js('waktuFokus()'))
    gambar('3a-jeda')
    js("kirim('lanjut')")
    cek('fokus dilanjutkan', tunggu(lambda: js('!!kerja&&!kerja.jeda&&kerja.dj>2000')))
    # referensi kerja: diajukan, menunggu 1 menit, lalu terbuka walaupun sedang fokus
    js("bukaDariHp('rujuk:Instagram')")
    cek('lembar pengajuan tampil', tunggu(lambda: js("!$('lh').hidden&&/Instagram/.test($('lh').innerText)"), 10))
    gambar('3b-ajukan')
    js("$('lh').hidden=true;kirim('rujuk',{a:'minta',apa:'Instagram',alasan:'cari referensi poster',menit:15})")
    rj = lambda: (milik('rujuk') or [{}])[-1]
    cek('pengajuan menunggu', tunggu(lambda: rj().get('siap', 0) - rj().get('minta', 0) == 60000, 10))
    adb('am start -a android.intent.action.VIEW -d https://www.instagram.com com.android.chrome')
    cek('belum disetujui, tetap ditahan', tunggu(lambda: 'LayarTahan' in depan(), 30))
    time.sleep(1)
    gambar('3c-menunggu')
    cek('disetujui setelah menunggu', tunggu(lambda: rj().get('kabar') is True, 90))
    adb('am start -a android.intent.action.VIEW -d https://www.instagram.com com.android.chrome')
    cek('terbuka untuk kerja saat fokus', tunggu(lambda: rj().get('mulai', 0) > 0, 20) and 'LayarTahan' not in depan())
    cek('bar kerja tampil', tunggu(lapis, 15))
    gambar('3d-kerja')
    adb(f'pm grant {sasaran} android.permission.POST_NOTIFICATIONS')
    adb(f'monkey -p {sasaran} -c android.intent.category.LAUNCHER 1')
    cek('aplikasi ditahan', tunggu(lambda: 'LayarTahan' in depan(), 25))
    time.sleep(1)
    gambar('4-tahan')
    catat('depan:', depan())
    # aplikasi lain tidak ikut tertahan
    adb('am start -a android.settings.SETTINGS')
    time.sleep(5)
    cek('setelan tidak tertahan', 'LayarTahan' not in depan())
    # Health Connect: lari contoh dimasukkan versi uji, lalu dibaca dan dicatat aplikasi
    adb(f'am start -n {P}/.UjiSehat')
    time.sleep(5)
    buka()
    catat('  sehat:', adb('logcat -d -s octa-uji octa-sehat')[-500:])
    js("bukaDariHp('olah');bacaSehat(true)")
    cek('lari dari Health Connect masuk', tunggu(lambda: js("olahL().some(x=>x.n==='Lari uji'&&x.menit===31&&Math.abs(x.km-5.02)<0.02)&&s.waktu.some(x=>x.t==='Olahraga: Lari uji')"), 40))
    js("minta('sehat').then(h=>window.HS2=h)")
    tunggu(lambda: js('!!window.HS2'), 30)
    catat('  sehat:', js('JSON.stringify(window.HS2||null)'))
    gambar('4b-olahraga')
    js("s.platform=[{id:'pf1',n:'Contoh',a:'https://example.com',kata:'Contoh',k:[],u:Date.now()}];simpan()")
    time.sleep(1)
    # situs di browser
    if 'com.android.chrome' in L:
        adb("sh -c 'echo \"chrome --disable-fre --no-default-browser-check --no-first-run\" > /data/local/tmp/chrome-command-line'")
        adb('am set-debug-app --persistent com.android.chrome')
        adb('am start -a android.intent.action.VIEW -d https://example.com com.android.chrome')
        time.sleep(12)
        ketuk('No thanks')
        time.sleep(2)
        gambar('5-situs-biasa')
        cek('situs biasa terbuka', 'LayarTahan' not in depan())
        cek('waktu platform tercatat', tunggu(lambda: any(v.get('app:pf1', 0) > 0 for v in (json.loads(adb(f'run-as {P} cat files/milik.json')).get('pakai') or {}).values()), 80))
        buka()
        js("gantiBahasa('en')")
        time.sleep(1)
        cek('halaman berbahasa Inggris', js("document.documentElement.lang==='en'&&!!document.querySelector('nav')&&/Today/.test(document.querySelector('nav').innerText)"))
        gambar('5b-inggris')
        adb('am start -a android.intent.action.VIEW -d https://m.youtube.com com.android.chrome')
        cek('situs youtube ditahan', tunggu(lambda: 'LayarTahan' in depan(), 30))
        adb('uiautomator dump /sdcard/u.xml')
        x = adb('cat /sdcard/u.xml')
        cek('layar tahan berbahasa Inggris', 'Back to focus' in x and 'Kembali fokus' not in x)
        gambar('6-situs-tahan')
        buka()
        js("gantiBahasa('id')")
        time.sleep(1)
        cek('kembali ke bahasa Indonesia', js("/Hari ini/.test(document.querySelector('nav').innerText)"))
    # sesi selesai
    buka()
    js("kirim('akhiri',{alasan:'uji emulator'})")
    time.sleep(2)
    cek('jeda akhiri', js('s.akhiri>Date.now()'))
    js("bukaDariHp('sinkron')")
    time.sleep(1)
    cek('halaman sinkron', js("halKini==='sinkron'&&!!document.querySelector('#hal .skb')"))
    gambar('6h-sinkron')
    # playlist YouTube, dicatat saja karena YouTube bisa menolak emulator
    buka()
    js("setM().tab='yt';s.putar=[{id:'u1',n:'Uji',l:'PLC77007E23FF423C6',v:'',u:Date.now()}];bukaDariHp('musik');simpan()")
    time.sleep(1)
    js('mulaiPutar(s.putar[0])')
    time.sleep(15)
    catat('pemutar:', js('JSON.stringify({siap:PU.siap,main:PU.main,t:PU.t,judul:PU.judul,n:jumlahPutar(),pesan:PU.pesan})'))
    gambar('6f-putar')
    js("hentiPutar();setM().tab='lagu';simpan()")
    # alarm
    js("location.hash='pengingat';kirim('alarm',{L:[{t:Date.now()+15000,judul:'Uji alarm',isi:'Dari emulator',cara:'penuh',hal:'pengingat'}]})")
    time.sleep(1)
    cek('alarm terpasang', P in adb('dumpsys alarm'))
    adb('input keyevent 223')
    cek('alarm muncul', tunggu(lambda: 'LayarAlarm' in depan(), 40))
    time.sleep(2)
    gambar('7-alarm')
    adb('input keyevent 224')
    adb('wm dismiss-keyguard')
    adb('input keyevent 4')
    # catatan melayang
    adb(f'appops set {P} SYSTEM_ALERT_WINDOW allow')
    buka()
    js("s.sticky.push({id:'uji1',isi:['Catatan dari emulator'],u:Date.now()});simpan()")
    time.sleep(1)
    js("kirim('melayang',{apa:'*'})")
    time.sleep(2)
    adb('input keyevent 3')
    time.sleep(5)
    gambar('8-melayang')
    cek('layanan melayang', 'Tempelan' in adb(f'dumpsys activity services {P}'))
    # digeser dari judul, dari isi, dan dari tombol; tidak pernah tersangkut di tepi
    C = 'OCTAMind catatan'
    a = bingkai(C)
    usap(a[0] + 90, a[1] + 60, a[0] + 90, a[1] + 760)
    b = bingkai(C)
    cek(f'catatan digeser dari judul {a} {b}', abs(b[1] - a[1] - 700) < 60 and abs(b[0] - a[0]) < 60)
    usap(b[0] + 200, b[1] + 300, b[0] + 200, b[1] - 100)
    c = bingkai(C)
    cek(f'catatan digeser dari isi {c}', abs(b[1] - c[1] - 400) < 60)
    usap(c[2] - 50, c[1] + 60, 1075, c[1] + 60)
    usap(c[2] - 50, c[1] + 60, 1075, c[1] + 60)
    d = bingkai(C)
    cek(f'catatan tetap di dalam layar {d}', d[0] >= 0 and d[2] <= 1080 and d[0] > c[0])
    usap(d[0] + 90, d[1] + 60, d[0] - 110, d[1] + 60)
    f = bingkai(C)
    cek(f'langsung bergerak dari tepi {f}', abs(d[0] - f[0] - 200) < 60)
    gambar('8b-digeser')
    adb(f'input tap {f[0] + 200} {f[1] + 300}')
    time.sleep(3)
    cek('ketuk isi untuk menulis', C in ' '.join(q for q in adb('dumpsys window').split('\n') if 'mCurrentFocus' in q))
    adb('input keyevent 4')
    time.sleep(1)
    f = bingkai(C)
    adb(f'input tap {f[2] - 50} {f[1] + 60}')
    time.sleep(1)
    cek('catatan ditutup', bingkai(C) == (0, 0, 0, 0))
    buka()
    # tampilan halaman depan dan layar utama HP
    js("s.skinHp={gaya:'octa',tanggal:'serif',foto:0};simpanKini();location.hash='layar';gambarHal(true)")
    time.sleep(4)
    cek('tampilan Octa', js("!!document.querySelector('.okx .ogr path')"))
    cek('gambar aplikasi terbaca', js("[...document.querySelectorAll('#hal .dok img')].every(i=>i.naturalWidth>0)&&!!document.querySelector('#hal .dok img')"))
    gambar('10-octa')
    js("(()=>{const c=document.createElement('canvas');c.width=900;c.height=1600;const g=c.getContext('2d'),l=g.createLinearGradient(0,0,900,1600);l.addColorStop(0,'#356');l.addColorStop(1,'#c85');g.fillStyle=l;g.fillRect(0,0,900,1600);minta('latar',{a:'simpan',data:c.toDataURL('image/jpeg',.9)}).then(h=>{window.LT=h.ok;s.skinHp={gaya:'foto',tanggal:'serif',foto:1};simpanKini();gambarHal(true)})})()")
    cek('foto latar disimpan', tunggu(lambda: js('window.LT===true')))
    time.sleep(2)
    gambar('10b-foto')
    js("location.hash='aplikasi'")
    time.sleep(3)
    gambar('10c-aplikasi')
    js("location.hash='atur'")
    time.sleep(1)
    gambar('10d-atur')
    awal = adb('cmd role get-role-holders android.app.role.HOME').strip()
    js("kirimHp({k:'beranda',on:true})")
    time.sleep(4)
    gambar('10e-minta')
    catat('  layar utama awal:', awal, 'depan:', depan())
    ketuk('OCTAMind')
    time.sleep(1)
    ketuk('Set as default')
    time.sleep(2)
    catat('  peran:', adb('cmd role get-role-holders android.app.role.HOME'))
    time.sleep(2)
    adb('am start -a android.settings.SETTINGS')
    time.sleep(3)
    adb('input keyevent 3')
    cek('tombol Home membuka OCTAMind', tunggu(lambda: P in depan(), 15))
    cek('Home membuka halaman depan', tunggu(lambda: js("halKini==='layar'&&INANG.izinHp.beranda===true"), 10))
    adb('input keyevent 4')
    time.sleep(2)
    cek('Kembali tidak menutup layar utama', P in depan())
    cek(f'hanya satu halaman yang hidup {halaman()}', halaman() == 1)
    adb('am start -a android.settings.SETTINGS')
    time.sleep(2)
    buka()
    time.sleep(3)
    cek(f'dibuka dari ikon, tetap satu {halaman()}', halaman() == 1 and P in depan() and js("halKini==='layar'"))
    gambar('10f-ikon')
    js("kirimHp({k:'luncur',p:'com.android.settings'})")
    cek('aplikasi dibuka dari halaman', tunggu(lambda: 'settings' in depan(), 15))
    buka()
    js("kirimHp({k:'beranda',on:false})")
    time.sleep(3)
    adb('input keyevent 3')
    cek('layar bawaan kembali', tunggu(lambda: depan() and P not in depan(), 15))
    buka()
    js("s.skinHp={gaya:'daftar',tanggal:'serif',foto:0};simpanKini();location.hash='layar'")
    # musik
    import math, struct, wave
    with wave.open('hasil/Nada Uji.wav', 'wb') as f:
        f.setparams((1, 2, 8000, 0, 'NONE', ''))
        f.writeframes(b''.join(struct.pack('<h', int(6000 * math.sin(x * 0.26))) for x in range(8000 * 60)))
    for nama, lama in (('Lagu A', 14), ('Lagu B', 14), ('Lagu C', 200)):
        with wave.open(f'hasil/{nama}.wav', 'wb') as f:
            f.setparams((1, 2, 8000, 0, 'NONE', ''))
            f.writeframes(b''.join(struct.pack('<h', int(6000 * math.sin(x * 0.26))) for x in range(8000 * lama)))
        sh('push', f'hasil/{nama}.wav', f'/sdcard/Music/{nama}.wav')
    sh('push', 'hasil/Nada Uji.wav', '/sdcard/Music/Nada Uji.wav')
    adb('content call --method scan_volume --uri content://media --arg external_primary')
    time.sleep(3)
    buka()
    js("location.hash='musik'")
    cek('lagu terbaca', tunggu(lambda: js("if(MU.L&&!MU.L.length)muatMusik(true);!!(MU.L&&MU.L.length)"), 25))
    js("(()=>{const L=MU.L.filter((x)=>/Nada Uji/.test(x));putarLagu(L[0],L)})()")
    cek('lagu berjalan', tunggu(lambda: js('PUTAR.pos>1&&!PUTAR.paused')))
    adb('input keyevent 3')
    time.sleep(4)
    cek('tetap berbunyi di belakang', 'state=PLAYING' in adb('dumpsys media_session') or 'state=3' in adb('dumpsys media_session'))
    buka()
    gambar('9-musik')
    # layar mati: lagu berikutnya jalan sendiri, juga setelah halamannya ditutup
    def sesi():
        x = adb('dumpsys media_session')
        return x[x.find('octa'):][:3000]
    js("(()=>{const L=MU.L.filter((x)=>/Lagu [ABC]/.test(x));putarLagu(L[0],L)})()")
    cek('lagu A berjalan', tunggu(lambda: js('PUTAR.pos>1&&!PUTAR.paused')))
    adb('input keyevent 223')
    if not tunggu(lambda: 'mWakefulness=Awake' not in adb('dumpsys power'), 30):
        adb('input keyevent 223')
    cek('layar mati', tunggu(lambda: 'mWakefulness=Awake' not in adb('dumpsys power'), 60))
    # layar dijaga tetap mati: kalau dinyalakan pemberitahuan lain, dimatikan lagi dan tidak dihitung
    def mati():
        return 'mWakefulness=Awake' not in adb('dumpsys power')
    def posisi():
        m = re.search(r'state=(?:PLAYING\(3\)|3), position=(\d+).*?updated=(\d+)', sesi())
        return int(m.group(1)) if m else -1
    bukti, akhir = [], time.time() + 90
    while time.time() < akhir and len(bukti) < 3:
        if not mati():
            adb('input keyevent 223')
            time.sleep(1)
            bukti = []
            continue
        x, y = sesi(), posisi()
        if re.search(r'Lagu [BC]', x) and y >= 0 and mati() and (not bukti or y != bukti[-1]):
            bukti.append(y)
        time.sleep(2)
    catat('  posisi selama layar mati:', bukti)
    cek('lagu berikutnya jalan saat layar mati', len(bukti) == 3)
    adb('input keyevent 224')
    adb('wm dismiss-keyguard')
    buka()
    cek('halaman menyusul lagunya', tunggu(lambda: js("/Lagu [BC]/.test(lagu())&&!PUTAR.paused")))
    gambar('9b-layar-mati')
    # Spotify tidak ada di emulator. Di versi uji, sesi lagu OCTAMind sendiri menjadi penggantinya.
    js("setM().tab='spot';gambarHal(true)")
    cek('Spotify minta izin dulu', tunggu(lambda: js('SP.h&&SP.h.izin===false&&!SP.h.judul')))
    gambar('9c-spotify-izin')
    adb(f'cmd notification allow_listener {P}/{P}.Spotify')
    cek('lagu terbaca lewat sesi', tunggu(lambda: js("SP.h.izin&&/Lagu [BC]/.test(SP.h.judul)&&SP.h.main===true")))
    js("spKirim('jeda')")
    cek('jeda dari tab Spotify', tunggu(lambda: js('SP.h.main===false&&PUTAR.paused')))
    js("spKirim('putar')")
    cek('putar dari tab Spotify', tunggu(lambda: js('SP.h.main===true&&!PUTAR.paused')))
    gambar('9d-spotify')
    js("setM().tab='lagu';simpan();gambarHal(true)")
    adb('input keyevent 3')
    time.sleep(7)
    lama = adb(f'pidof {P}')
    adb(f'run-as {P} kill -9 {lama}')
    cek('musik lanjut setelah aplikasi ditutup Android', tunggu(lambda: adb(f'pidof {P}') not in ('', lama) and ('state=PLAYING' in sesi() or 'state=3' in sesi()) and 'Lagu C' in sesi() or None, 40))
    buka()
    cek('halaman tahu lagunya', tunggu(lambda: js("/Lagu C/.test(lagu()||'')&&!PUTAR.paused"), 25))
    catat(adb('uptime') + adb('top -b -n 1 -m 9 | tail -10'))
    a = time.time()
    cek('halaman tidak macet', js('1+1') == 2)
    catat('  jawaban halaman', round(time.time() - a, 1), 'detik')
    js("setM().layarMati=false;simpan();titipAntre()")
    time.sleep(1)
    adb('input keyevent 223')
    time.sleep(3)
    cek('dijeda kalau dimatikan', 'state=PLAYING' not in sesi() and 'state=3' not in sesi())
    adb('input keyevent 224')
    adb('wm dismiss-keyguard')
    buka()
    js("setM().layarMati=true;simpan();jeda()")
    # dibuka dan ditutup berkali-kali
    for _ in range(10):
        adb(f'am force-stop {P}')
        adb(f'am start -W -n {P}/.Utama')
        time.sleep(2)
    rusak = [x for x in adb('logcat -d -b crash').split('\n') if P in x]
    cek('dibuka 10 kali tanpa berhenti', not rusak)
    if rusak:
        catat('\n'.join(adb('logcat -d -b crash').split('\n')[:60]))
    # data awet
    adb(f'am force-stop {P}')
    buka()
    cek('data awet', tunggu(lambda: js("s.sticky.some(x=>x.id==='uji1')"), 30))
    log = adb('logcat -d')
    galat = [x for x in log.split('\n') if 'FATAL EXCEPTION' in x or 'octa-hal' in x or 'E AndroidRuntime' in x or ' W octa ' in x or 'W octa  ' in x]
    catat('\n'.join(galat[:60]))
    cek('tidak ada galat', not [x for x in galat if P in x or 'octa-hal' in x])


try:
    utama()
except Exception as e:
    import traceback
    catat(traceback.format_exc())
    gambar('galat')
    catat('\n'.join(adb('logcat -d -b crash').split('\n')[:60]))
    catat('\n'.join(x for x in adb('logcat -d').split('\n') if 'AndroidRuntime' in x or 'octa' in x.lower())[-6000:])
    jumlah[1] += 1
catat('alasan berhenti:\n' + '\n'.join(x.strip()[:220] for x in adb(f'dumpsys activity exit-info {P}').split('\n') if 'reason=' in x or 'description=' in x or 'timestamp=' in x)[:4000])
catat('lulus', jumlah[0], 'gagal', jumlah[1])
sys.exit(1 if jumlah[1] else 0)
