const thu=require("node:test"),kt=require("node:assert/strict"),vm=require("node:vm"),fs=require("node:fs"),path=require("node:path");
function chuanBi(fetch){
 let henGio,daXoa=false;
 const nguCanh=vm.createContext({window:{},fetch,AbortController,FormData,URLSearchParams,setTimeout:goiLai=>{henGio=goiLai;return 1;},clearTimeout:()=>{daXoa=true;}});
 vm.runInContext(fs.readFileSync(path.resolve(__dirname,"../../../src/main/resources/UI/assets/js/api.js"),"utf8"),nguCanh);
 return{api:nguCanh.window.CineSnackApi,layHenGio:()=>henGio,daXoa:()=>daXoa};
}
thu("Lấy CSRF cũng có timeout khi kết nối không phản hồi",async()=>{
 const moi=chuanBi((url,tuyChon)=>new Promise((xong,loi)=>tuyChon.signal?.addEventListener("abort",()=>loi(Object.assign(new Error(),{name:"AbortError"})))));
 const yeuCau=moi.api.layPhamViThanhToan();
 const ketQua=kt.rejects(yeuCau,/quá thời gian chờ/);
 kt.equal(typeof moi.layHenGio(),"function");moi.layHenGio()();await ketQua;
});
thu("Timeout giữ hiệu lực cho tới khi đọc xong body JSON",async()=>{
 let tinHieu;
 const moi=chuanBi(async(url,tuyChon)=>{tinHieu=tuyChon.signal;return{ok:true,status:200,json:()=>new Promise((xong,loi)=>tinHieu.addEventListener("abort",()=>loi(Object.assign(new Error(),{name:"AbortError"}))))};});
 const yeuCau=moi.api.goi("/api/movies");const ketQua=kt.rejects(yeuCau,/quá thời gian chờ/);
 await Promise.resolve();await Promise.resolve();
 kt.equal(moi.daXoa(),false);moi.layHenGio()();await ketQua;kt.equal(moi.daXoa(),true);
});
