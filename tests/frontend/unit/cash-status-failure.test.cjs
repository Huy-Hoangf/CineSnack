const test=require('node:test');
const assert=require('node:assert/strict');
const vm=require('node:vm');
const fs=require('node:fs');
const path=require('node:path');

test('successful cash collection keeps paid status and change when detail reload fails',async()=>{
  const taoPhanTu=(tag,text,cls)=>({tag,textContent:text,className:cls,children:[],
    append(...items){this.children.push(...items);},prepend(item){this.children.unshift(item);},
    addEventListener(event,callback){this[event]=callback;},setAttribute(){},removeAttribute(){},focus(){}});
  const goc=taoPhanTu('div'),khung=taoPhanTu('div'),status=taoPhanTu('dd','Chờ thanh toán');
  goc.querySelector=()=>status;
  const donHang={code:'DH1',status:'CHO_THANH_TOAN',total:80000};
  const context=vm.createContext({window:{},CineSnack:{dinhDangTien:String},
    CineSnackApi:{goi:async()=>({change:20000})}});
  context.window=context;
  vm.runInContext(fs.readFileSync(path.join(__dirname,'../../../src/main/resources/UI/assets/js/orders/order-actions.js'),'utf8'),context);
  const actions=context.CineSnackOrderModules.actions({box:khung,code:'DH1',user:{role:'NHAN_VIEN'},
    thayDoi:async()=>{},hopLe:()=>true,donHang,root:goc,prefix:'/api/orders',taoPhanTu,
    nhan:{DA_THANH_TOAN:'Đã thanh toán'},lanMoi(){},hienChiTiet:async()=>{throw new Error('Không tải được chi tiết');},
    getPaymentQr:()=>null});
  const form=goc.children.find(child=>child.id==='cash-form');
  form.children.find(child=>child.id==='tien-khach-dua').value='100000';
  form.submit({preventDefault(){}});
  await new Promise(resolve=>setImmediate(resolve));
  assert.equal(donHang.status,'DA_THANH_TOAN');
  assert.equal(status.textContent,'Đã thanh toán');
  assert.equal(form.hidden,true);
  assert.equal(actions.cancel.disabled,true);
  assert.match(khung.children[0].textContent,/20000/);
  assert.match(actions.message.textContent,/Không tải được chi tiết/);
});
