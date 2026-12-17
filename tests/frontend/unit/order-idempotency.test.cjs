const test = require('node:test');
const assert = require('node:assert/strict');
const vm = require('node:vm');
const fs = require('node:fs');
const path = require('node:path');

test('reload after lost response keeps checkout request id; changed pending cart requires confirmation', async () => {
  const storage = new Map(), requests = [];
  const source = fs.readFileSync(path.join(__dirname,'../../../src/main/resources/UI/assets/js/checkout/checkout-payment.js'),'utf8');
  async function submit(quantity, approve = true) {
    const form = { addEventListener(name, callback) { this[name] = callback; } };
    const node = () => ({value:'', setAttribute(){},removeAttribute(){}});
    const email = node(); email.value='guest@example.test';
    const context = vm.createContext({console, confirm:()=>approve,
      sessionStorage: {getItem:k=>storage.get(k)||null,setItem:(k,v)=>storage.set(k,v),removeItem:k=>storage.delete(k)},
      CineSnack:{gioHopLe:()=>true,taoYeuCau:()=>({email:email.value,seatIds:[],snacks:[{productId:1,quantity}],combos:[]})},
      CineSnackApi:{goi:async (url,options)=>{requests.push(options.body);throw new Error('Lost response');}},
    });
    context.window=context;
    vm.runInContext(source,context);
    context.CineSnackCheckout.taoThanhToan({state:{},g:{},loi:node(),form,nut:node(),email,
      voucher:node(),codeInput:node(),status:node(),openQr:node()}).ganSuKien();
    await form.submit({preventDefault(){}});
  }
  await submit(1);
  await submit(1);
  assert.ok(requests[0].requestId);
  assert.equal(requests[0].requestId,requests[1].requestId);
  await submit(2,false);
  assert.equal(requests.length,2);
  await submit(2,true);
  assert.equal(requests.length,3);
  assert.notEqual(requests[2].requestId,requests[0].requestId);
});
