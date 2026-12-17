const test=require('node:test');
const assert=require('node:assert/strict');
const vm=require('node:vm');
const fs=require('node:fs');
const path=require('node:path');
for(const accepted of [false,true,'HUY','DA_THANH_TOAN']) test(`server price change requires confirmation before QR: ${accepted}`,async()=>{
  const nodes=new Map(),storage=new Map(),prompts=[],qr=[];
  const node=()=>({value:'',textContent:'',addEventListener(name,fn){this[name]=fn;},setAttribute(){},removeAttribute(){}});
  const get=id=>{if(!nodes.has(id))nodes.set(id,node());return nodes.get(id);};
  const state={tongXemTruoc:100000};
  const form=node(),email=node(),button=node(),error=node();email.value='test@example.test';
  let posts=0;
  const context=vm.createContext({console,confirm:message=>{prompts.push(message);return accepted;},
    sessionStorage:{getItem:k=>storage.get(k)||null,setItem:(k,v)=>storage.set(k,v),removeItem:k=>storage.delete(k)},
    document:{querySelector:get},history:{replaceState(){}},location:{},
    CineSnack:{gioHopLe:()=>true,taoYeuCau:()=>({email:email.value}),dinhDangTien:String},
    CineSnackApi:{goi:async()=>{posts++;return {code:'DHONE',total:110000,discount:0,
      status:typeof accepted==='string'?accepted:'CHO_THANH_TOAN'};}},
  });context.window=context;
  vm.runInContext(fs.readFileSync(path.join(__dirname,'../../../src/main/resources/UI/assets/js/checkout/checkout-payment.js'),'utf8'),context);
  context.CineSnackCheckout.taoThanhToan({state,g:{},loi:error,form,nut:button,email,
    voucher:node(),codeInput:node(),status:node(),openQr:node(),watchDeadline(){},hienQr:async code=>qr.push(code)}).ganSuKien();
  await form.submit({preventDefault(){}});
  if(typeof accepted==='string') {
    assert.deepEqual(qr,[]);
    assert.equal(prompts.length,0);
    assert.match(context.location.href,/DHONE/);
    assert.equal(posts,1);
    return;
  }
  assert.equal(prompts.length,1);
  assert.match(prompts[0],/100000.*110000/);
  assert.equal(state.maDaTao,'DHONE');
  assert.deepEqual(qr,accepted?['DHONE']:[]);
  if(!accepted){
    assert.match(error.textContent,/DHONE/);
    assert.ok(storage.get('cinesnack-checkout-request'));
    await form.submit({preventDefault(){}});
    assert.match(context.location.href,/DHONE/);
  }
  assert.equal(posts,1);
});
