const test=require('node:test');
const assert=require('node:assert/strict');
const {chuanBi}=require('./helpers.cjs');

test('admin searches/pages staff, edits a name, locks and views the audit',async t=>{
  const app=await chuanBi(t),page=await app.trangMoi();
  page.setDefaultTimeout(5000);
  const staff=Array.from({length:21},(_,i)=>({id:i+10,name:'Nhân viên '+(i+1),email:`staff${i}@example.test`,role:'NHAN_VIEN',status:'HOAT_DONG'}));
  const journal=[];
  await page.route('**/api/admin/staff**',async route=>{
    const url=new URL(route.request().url());
    const match=url.pathname.match(/\/staff\/(\d+)\/(name|status|history)$/);
    if(match){
      const person=staff.find(s=>s.id===Number(match[1]));
      if(match[2]==='history')return route.fulfill({json:journal});
      const body=route.request().postDataJSON();
      const action=match[2]==='name'?'SUA_TEN':'KHOA';
      const value=match[2]==='name'?body.name:body.status;
      journal.unshift({id:journal.length+1,adminId:1,action,oldValue:person[match[2]],newValue:value,createdAt:'2026-12-11T10:00:00+07:00'});
      person[match[2]]=value;
      return route.fulfill({json:person});
    }
    const q=url.searchParams.get('q')||'',index=Number(url.searchParams.get('page')||0),size=Number(url.searchParams.get('size')||20);
    return route.fulfill({json:staff.filter(s=>s.name.includes(q)||s.email.includes(q)).slice(index*size,(index+1)*size)});
  });
  await app.dangNhap(page,'admin@example.test','admin.html');
  await page.locator('[data-muc="nhanvien"]').click();
  await page.locator('#nhanvien-list article').first().waitFor();
  assert.equal(await page.locator('#nhanvien-list article').count(),20);
  await page.locator('#nhanvien-next').click();
  await page.locator('#nhanvien-list').getByText('Nhân viên 21',{exact:true}).waitFor();
  assert.equal(await page.locator('#nhanvien-list article').count(),1);
  await page.locator('#nhanvien-q').fill('staff0@example.test');
  await page.locator('#nhanvien-search button[type=submit]').click();
  const row=page.locator('#nhanvien-list article').first();
  await row.getByText('Nhân viên 1',{exact:true}).waitFor();
  await row.getByRole('button',{name:'Sửa họ tên',exact:true}).click();
  await row.getByLabel('Họ tên mới').fill('Tên mới');
  await row.getByRole('button',{name:'Lưu họ tên'}).click();
  await row.getByText('Tên mới',{exact:true}).waitFor();
  page.once('dialog',dialog=>dialog.accept());
  await row.getByRole('button',{name:'Khóa tài khoản',exact:true}).click();
  await row.getByRole('button',{name:'Mở khóa',exact:true}).waitFor();
  await row.getByRole('button',{name:'Nhật ký',exact:true}).click();
  await row.getByText(/Khóa tài khoản.*Hoạt động.*Đã khóa/).waitFor();
  assert.equal(journal.length,2);
  for (const width of [1440,1024,390]) {
    await page.setViewportSize({width,height:900});
    assert.ok(await page.evaluate(()=>document.documentElement.scrollWidth<=window.innerWidth+1),`staff layout fits ${width}px`);
  }
  assert.deepEqual(app.loi,[]);
});
