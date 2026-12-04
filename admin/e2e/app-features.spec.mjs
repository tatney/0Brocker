import { test, expect } from '@playwright/test';

test('current app features have navigable admin pages and return to overview',async({page})=>{
  const errors=[];page.on('pageerror',e=>{errors.push(e.message);console.log('Admin page error:',e.message);});
  await page.goto('/');
  for(const [nav,title] of [['Enquiries','Property enquiries'],['Leads & activity','Leads & workspace activity'],['Plan interest','Plan interest'],['Map coverage','Map coverage']]) {
    await page.getByRole('navigation',{name:'Admin sections'}).getByRole('button',{name:nav,exact:true}).click();
    await expect(page.getByRole('heading',{level:1})).toHaveText(title);
    await page.reload();
    await expect(page.getByRole('heading',{level:1})).toHaveText(title);
    if(nav==='Map coverage') {
      await expect(page.locator('iframe.provider-map')).toHaveAttribute('src',/^https:\/\/www\.openstreetmap\.org\/export\/embed/);
      await page.getByRole('button',{name:'Show on map',exact:true}).nth(1).click();
      await page.screenshot({path:'test-results/map-coverage-desktop.png',fullPage:true});
    }
    await page.setViewportSize({width:375,height:812});
    expect(await page.evaluate(()=>document.documentElement.scrollWidth<=window.innerWidth)).toBe(true);
    if(nav==='Map coverage') await page.screenshot({path:'test-results/map-coverage-mobile.png',fullPage:true});
    await page.setViewportSize({width:1280,height:720});
    await page.getByRole('button',{name:'0Brocker Admin',exact:true}).click();
    await expect(page.getByRole('heading',{level:1})).toHaveText('Overview');
  }
  expect(errors).toEqual([]);
});
