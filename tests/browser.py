"""Run the web smoke test in Chromium using a loopback HTTP server only."""
import http.server, pathlib, sys, threading, functools
from playwright.sync_api import sync_playwright
docs = pathlib.Path(__file__).resolve().parents[1] / 'docs'
handler = functools.partial(http.server.SimpleHTTPRequestHandler, directory=str(docs))
sv=http.server.ThreadingHTTPServer(('127.0.0.1',0),handler)
threading.Thread(target=sv.serve_forever,daemon=True).start()
url=f'http://127.0.0.1:{sv.server_port}/'
with sync_playwright() as p:
    opts={'executable_path':sys.argv[1]} if len(sys.argv)>1 else {}
    b=p.chromium.launch(headless=True,args=['--no-sandbox'],**opts)
    c=b.new_context(viewport={'width':390,'height':844},is_mobile=True,has_touch=True,accept_downloads=True)
    page=c.new_page()
    errors=[]
    requests=[]
    page.on('pageerror',lambda e:errors.append(str(e)))
    page.on('request',lambda req:requests.append(req.url))
    page.goto(url)
    page.wait_for_function("document.querySelector('#pnote').textContent.includes('November 2026')")
    assert page.locator('#r_util').input_value()=='5.2'
    for sel,val in {'#s_food':'100','#s_housing':'300','#r_food':'2','#r_housing':'4','#zip':'48201'}.items():
        page.locator(sel).fill(val)
    page.locator('#go').click()
    assert page.locator('#rate').inner_text()=='3.5% a year'
    assert page.locator('#tips .tip').count()==7
    assert 'Michigan help' in page.locator('#tips').inner_text()
    assert page.evaluate('document.documentElement.scrollWidth <= window.innerWidth')
    with page.expect_download() as event: page.locator('#rem').click()
    assert 'RRULE:FREQ=DAILY' in pathlib.Path(event.value.path()).read_text()
    page.evaluate('navigator.serviceWorker.ready')
    page.wait_for_function('!!navigator.serviceWorker.controller')
    c.set_offline(True)
    page.reload()
    page.locator('#go').click()
    assert page.locator('#rate').inner_text()=='3.5% a year'
    assert all(x.startswith(url) for x in requests)
    assert not errors,errors
    print('PASS real Chromium: phone layout, calculation, saved entries, offline reload, reminder file, no third-party requests')
