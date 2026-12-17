import {test,expect} from '@playwright/test';

test('custom PNG icons persist, are reused across services and can be reset independently',async({page})=>{
 await page.goto('/#/services');
 const bytes=await page.evaluate(()=>{const c=document.createElement('canvas');c.width=24;c.height=12;const x=c.getContext('2d');x.fillStyle='#2563eb';x.fillRect(0,0,24,12);return c.toDataURL('image/png').split(',')[1];});
 await page.getByLabel('Icon name',{exact:true}).fill('Custom water team');
 await page.getByLabel('Icon image',{exact:true}).setInputFiles({name:'water.png',mimeType:'image/png',buffer:Buffer.from(bytes,'base64')});
 await expect(page.getByRole('img',{name:'Upload preview',exact:true})).toBeVisible();
 await page.getByRole('button',{name:'Upload icon',exact:true}).click();
 await expect(page.getByText('Icon added to the library and selected. Save the service to apply it.')).toBeVisible();
 const picker=page.getByLabel('Service icon',{exact:true}),selection=await picker.inputValue();
 expect(selection).toMatch(/^custom:/);
 await page.getByLabel('Service name',{exact:true}).fill('Drain specialist');
 await page.getByLabel('Search keywords (comma separated)').fill('blocked drain');
 await page.getByRole('button',{name:'Create service',exact:true}).click();
 await expect(page.getByRole('img',{name:'Drain specialist icon',exact:true})).toBeVisible();
 await page.reload();await page.getByRole('button',{name:'Edit Drain specialist',exact:true}).click();
 await expect(picker).toHaveValue(selection);
 expect(await page.getByRole('img',{name:'Service icon preview',exact:true}).evaluate(i=>[i.naturalWidth,i.naturalHeight])).toEqual([128,128]);
 await page.getByRole('button',{name:'Cancel edit',exact:true}).click();
 await page.getByLabel('Service name',{exact:true}).fill('Pipe specialist');
 await page.getByLabel('Search keywords (comma separated)').fill('pipe repair');await picker.selectOption(selection);
 await page.getByRole('button',{name:'Create service',exact:true}).click();
 expect(await page.getByRole('img',{name:'Pipe specialist icon',exact:true}).getAttribute('src')).toEqual(await page.getByRole('img',{name:'Drain specialist icon',exact:true}).getAttribute('src'));
 await page.getByRole('button',{name:'Edit Drain specialist',exact:true}).click();await picker.selectOption('');
 await page.getByRole('button',{name:'Save service',exact:true}).click();await page.reload();
 await page.getByRole('button',{name:'Edit Pipe specialist',exact:true}).click();await expect(picker).toHaveValue(selection);
});

test('WebP input is normalized and non-image or oversized uploads are rejected',async({page})=>{
 await page.goto('/#/services');
 const base64=await page.evaluate(()=>{const c=document.createElement('canvas');c.width=10;c.height=10;c.getContext('2d').fillRect(0,0,10,10);return c.toDataURL('image/webp').split(',')[1];});
 await page.getByLabel('Icon name',{exact:true}).fill('WebP test');
 await page.getByLabel('Icon image',{exact:true}).setInputFiles({name:'icon.webp',mimeType:'image/webp',buffer:Buffer.from(base64,'base64')});
 await expect(page.getByRole('img',{name:'Upload preview',exact:true})).toHaveAttribute('src',/^data:image\/png;base64,/);
 await page.getByLabel('Icon image',{exact:true}).setInputFiles({name:'fake.png',mimeType:'image/png',buffer:Buffer.from('<svg onload="alert(1)"/>')});
 await expect(page.getByText('The selected file is not a PNG or WebP image.')).toBeVisible();
 await expect(page.getByRole('button',{name:'Upload icon',exact:true})).toBeDisabled();
 await page.getByLabel('Icon image',{exact:true}).setInputFiles({name:'large.png',mimeType:'image/png',buffer:Buffer.alloc(2*1024*1024+1)});
 await expect(page.getByText('Choose a PNG or WebP image up to 2 MB.')).toBeVisible();
});
