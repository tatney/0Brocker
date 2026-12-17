import {test,expect} from '@playwright/test';
test('area editor keeps new areas private and supports boundary editing on desktop and mobile',async({page})=>{
 // Do not download map tiles during automated UI testing.
 await page.route('https://tile.openstreetmap.org/**',r=>r.fulfill({status:200,contentType:'image/svg+xml',body:'<svg xmlns="http://www.w3.org/2000/svg" width="256" height="256"><rect width="256" height="256" fill="#e6eae4"/></svg>'}));
 await page.goto('/#/launch-areas');
 await expect(page.getByRole('heading',{name:'Launch areas',exact:true})).toBeVisible();
 await expect(page.getByText('No launch areas yet.',{exact:false})).toBeVisible();
 await page.getByLabel('Area name',{exact:true}).fill('Synthetic QA area');
 await expect(page.getByLabel('Area stage')).toHaveValue('DRAFT');
 await page.getByText('Import or edit boundary coordinates',{exact:true}).click();
 await page.getByLabel('Boundary coordinates').fill('{"type":"Polygon","coordinates":[[[32,0],[32.01,0],[32.01,0.01],[32,0.01],[32,0]]]}');
 await page.getByRole('button',{name:'Apply coordinates'}).click();
 await expect(page.getByText('4 boundary points',{exact:false})).toBeVisible();
 await page.getByRole('button',{name:'Undo point'}).click();
 await expect(page.getByText('3 boundary points',{exact:false})).toBeVisible();
 await expect(page.getByRole('button',{name:'Save area',exact:true})).toBeDisabled();
 await page.screenshot({path:'../.scratch/launch-areas-desktop.png',fullPage:true});
 await page.setViewportSize({width:390,height:844});
 await expect(page.getByLabel('Area name',{exact:true})).toBeVisible();
 expect(await page.evaluate(()=>document.documentElement.scrollWidth<=window.innerWidth)).toBe(true);
 await page.screenshot({path:'../.scratch/launch-areas-mobile.png',fullPage:true});
});
