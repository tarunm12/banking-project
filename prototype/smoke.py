import os
from playwright.sync_api import sync_playwright, expect
def exercise(password,restarted,work):
    with sync_playwright() as play:
        browser=play.chromium.launch(executable_path=os.getenv('CHROMIUM_PATH') or None)
        page=browser.new_page(viewport={'width':1350,'height':950})
        page.set_default_timeout(15000)
        q=page.locator
        def submit(field):
            field.locator('xpath=ancestor::form').locator('button[type=submit]').click()
        def balance(value):
            expect(q('.balance-value')).to_have_text('$'+value,timeout=15000)
        try:
            page.goto('http://127.0.0.1:4200/')
            if not restarted: q('.text-button').click()
            q('[formControlName=username]').fill('demobank')
            pw=q('[formControlName=password]')
            pw.fill(password)
            submit(pw)
            expect(q('#overview')).to_contain_text('demobank',timeout=15000)
            if not restarted:
                owner=q('#owner-name')
                owner.fill('Checking')
                submit(owner)
                expect(q("#balance-amount")).to_be_visible()
                amount=q('#balance-amount')
                q('#balance-operation').select_option('deposits')
                amount.fill('100.25')
                submit(amount)
                balance('100.25')
                q('#balance-operation').select_option('withdrawals')
                amount.fill('20.10')
                submit(amount)
                balance('80.15')
                expect(q('.transaction-row')).to_have_count(2)
                page.screenshot(path=work/'before.png',full_page=True)
                from negative import check_rejections
                check_rejections(page, browser)
            else:
                balance('80.15')
                expect(q('.transaction-row')).to_have_count(2)
                for value in ['100.25','20.10']:
                    expect(q('.transaction-list')).to_contain_text(value)
                page.set_viewport_size({'width':390,'height':844})
                balance('80.15')
                page.screenshot(path=work/'after.png',full_page=True)
        except Exception:
            page.screenshot(path=work/'failure.png',full_page=True)
            raise
        finally: browser.close()
