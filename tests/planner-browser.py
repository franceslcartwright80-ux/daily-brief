"""Exercise the planner on a narrow phone screen, persistence, calendar and offline."""
import functools,http.server,pathlib,threading
from playwright.sync_api import sync_playwright
docs=pathlib.Path(__file__).resolve().parents[1]/'docs'
server=http.server.ThreadingHTTPServer(('127.0.0.1',0),functools.partial(http.server.SimpleHTTPRequestHandler,directory=str(docs)))
threading.Thread(target=server.serve_forever,daemon=True).start()
url=f'http://127.0.0.1:{server.server_port}/'
with sync_playwright() as p:
    browser=p.chromium.launch()
    context=browser.new_context(viewport={'width':360,'height':800},is_mobile=True,has_touch=True,accept_downloads=True)
    page=context.new_page(); errors=[]; requests=[]
    page.on('pageerror',lambda e:errors.append(str(e)))
    page.on('request',lambda r:requests.append(r.url))
    page.goto(url)
    day=page.evaluate("(() => {let d=new Date();d.setDate(d.getDate()+7);return d.getFullYear()+'-'+String(d.getMonth()+1).padStart(2,'0')+'-'+String(d.getDate()).padStart(2,'0')})()")
    for field,value in {'availableMoney':'1000','essentialMoney':'200','incomeDate':day}.items():page.locator('#'+field).fill(value)
    page.locator('#paydayForm button').click()
    assert page.locator('#paydayAmount').inner_text()=='$800.00 remaining'
    for field,value in {'billName':'Electric <script>','billAmount':'125.55','billDate':day}.items():page.locator('#'+field).fill(value)
    page.locator('#saveBill').click()
    assert page.locator('#paydayAmount').inner_text()=='$674.45 remaining'
    page.get_by_role('button',name='Mark today’s task done',exact=True).click()
    page.locator('#savingAmount').fill('8.25');page.locator('#savingForm button').click()
    assert page.locator('#weekSavings').inner_text()=='$8.25'
    page.locator('#helpZip').fill('49701');page.locator('#helpForm button').click()
    assert page.locator('#michiganHelp').is_visible()
    page.locator('[data-action=remind]').click();page.locator('#reminderDate').fill(day)
    with page.expect_download() as event:page.locator('#billReminderForm button[type="submit"], #billReminderForm button:not([type])').click()
    calendar=pathlib.Path(event.value.path()).read_text()
    assert 'BEGIN:VALARM' in calendar and 'Electric' not in calendar
    page.locator('#feedbackForm button').click()
    assert 'mailto:' in page.locator('#feedbackEmail').get_attribute('href')
    for width in (320,360,768,1280):
        page.set_viewport_size({'width':width,'height':900})
        assert page.evaluate('document.documentElement.scrollWidth<=innerWidth'),width
    page.evaluate('navigator.serviceWorker.ready');page.wait_for_function('!!navigator.serviceWorker.controller')
    context.set_offline(True);page.reload()
    assert page.locator('#paydayAmount').inner_text()=='$674.45 remaining'
    assert page.locator('#taskDone').get_attribute('aria-pressed')=='true'
    assert page.locator('#weekSavings').inner_text()=='$8.25'
    assert page.locator('#michiganHelp').is_visible()
    page.locator('summary').click();page.locator('#clearPlanner').click();page.locator('#cancelClearPlanner').click()
    assert page.locator('#paydayAmount').inner_text()=='$674.45 remaining'
    assert all(r.startswith(url) for r in requests),requests
    assert not errors,errors
    browser.close()
print('PASS planner Chromium: responsive layout, inputs, calculation, persistence, calendar, task, savings, ZIP resources, offline, no automatic external requests')
