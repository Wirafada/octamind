#!/usr/bin/env python3
"""Menggambar atau mengukur manekin Olahraga. Perlu: pip install playwright, dan Chromium.
  python3 uji/manekin/lihat.py gambar.png "n=4&g=jab:1,squat:1:samping"
  python3 uji/manekin/lihat.py --ukur kombo4
CHROME=/letak/chrome kalau Chromium tidak di tempat bawaan. Tanpa kartu grafis angkanya jauh lebih rendah daripada perangkat asli; pakai untuk membandingkan sebelum dan sesudah."""
import functools, http.server, json, os, sys, threading
from playwright.sync_api import sync_playwright
AKAR = os.path.join(os.path.dirname(os.path.abspath(__file__)), '..', '..')
class Diam(http.server.SimpleHTTPRequestHandler):
    def log_message(self, *a): pass
srv = http.server.ThreadingHTTPServer(('127.0.0.1', 0), functools.partial(Diam, directory=AKAR)); threading.Thread(target=srv.serve_forever, daemon=True).start()
ukur = sys.argv[1] == '--ukur'; tanya = 'ukur=' + sys.argv[2] if ukur else (sys.argv[2] if len(sys.argv) > 2 else '')
with sync_playwright() as p:
    b = p.chromium.launch(executable_path=os.environ.get('CHROME') or None, args=['--use-gl=angle', '--use-angle=swiftshader', '--enable-unsafe-swiftshader'])
    g = b.new_page(viewport={'width': 780, 'height': 640} if ukur else {'width': 1500, 'height': 900}); g.on('pageerror', lambda e: print('GALAT', e)); g.on('console', lambda m: print('CATATAN', m.text) if m.type in ('error', 'warning') and 'ReadPixels' not in m.text and '404' not in m.text else None)
    g.goto(f'http://127.0.0.1:{srv.server_port}/uji/manekin/lihat.html?{tanya}'); g.wait_for_function('window.OK', timeout=120000); print(json.dumps(g.evaluate('HASIL')))
    if not ukur: g.wait_for_timeout(600); g.screenshot(path=sys.argv[1], full_page=True)
    b.close()
