const {test}=require('node:test'),assert=require('node:assert/strict'),vm=require('node:vm'),fs=require('node:fs');
function setup(native=true){
 const messages=[],listeners={},nodes={};const window={open:()=> 'browser',...(native?{AloRHNative:{postMessage:value=>messages.push(JSON.parse(value))}}:{})};
 class FileReader { readAsDataURL(blob){blob.arrayBuffer().then(buffer=>{this.result='data:application/pdf;base64,'+Buffer.from(buffer).toString('base64');this.onload();});} }
 const ctx={window,FileReader,document:{addEventListener:(name,fn)=>listeners[name]=fn,getElementById:id=>nodes[id],querySelector:()=>null,querySelectorAll:()=>[]},location:{href:'https://appassets.androidplatform.net/assets/index.html'},URL,Map,JSON,setTimeout,clearTimeout,alert(){},getComputedStyle:()=>({display:'none'})};
 vm.runInNewContext(fs.readFileSync('js/android.js','utf8'),ctx);return{window,messages,listeners,nodes};
}
test('browser printing remains unchanged when native bridge is absent',()=>{const c=setup(false);assert.equal(c.window.open(),'browser');assert.equal(c.window.RHAndroid,undefined);});
test('native PDF share sends exact bytes and waits for the chooser acknowledgement',async()=>{const c=setup(),job=c.window.RHAndroid.sharePdf(new Blob(['%PDF-1.7\nexample']),'recibo.pdf');await new Promise(resolve=>setImmediate(resolve));const message=c.messages[0];assert.equal(message.action,'share-pdf');assert.equal(Buffer.from(message.base64,'base64').toString(),'%PDF-1.7\nexample');assert.equal(message.name,'recibo.pdf');c.window.AloRHNative.onmessage({data:JSON.stringify({id:message.id,ok:true})});await job;});
test('native PDF errors reach the caller and text share uses the native chooser',async()=>{const c=setup(),job=c.window.RHAndroid.sharePdf(new Blob(['%PDF-1.7\nexample']),'recibo.pdf');await new Promise(resolve=>setImmediate(resolve));c.window.AloRHNative.onmessage({data:JSON.stringify({id:c.messages[0].id,ok:false,error:'Sem destino disponível'})});await assert.rejects(job,/Sem destino/);c.window.RHAndroid.shareText('Resumo: R$ 2.000,00');assert.deepEqual(c.messages[1],{action:'share-text',text:'Resumo: R$ 2.000,00'});assert.throws(()=>c.window.RHAndroid.shareText(''),/Resumo vazio/);});
test('WhatsApp opens externally; browser data stays in the packaged UI',()=>{const c=setup();assert.equal(c.window.open('https://wa.me/5583000000000','_blank'),null);assert.deepEqual(c.messages,[{action:'external',url:'https://wa.me/5583000000000'}]);});
test('direct native WhatsApp receives the exact recipient and summary, and waits for Android',async()=>{
 const c=setup(),text='Olá, João!\nR$ 2.000,00 & bônus + vale #1',task=c.window.RHAndroid.openWhatsApp('5583999999999',text);
 const message=c.messages[0];assert.equal(message.action,'open-whatsapp');assert.equal(message.phone,'5583999999999');assert.equal(message.text,text);assert(message.id);
 let opened=false;task.then(()=>opened=true);await Promise.resolve();assert.equal(opened,false);
 c.window.AloRHNative.onmessage({data:JSON.stringify({id:message.id,ok:true})});await task;assert.equal(opened,true);
});
test('missing WhatsApp is reported without sending to a contact chooser or browser',async()=>{
 const c=setup(),task=c.window.RHAndroid.openWhatsApp('5583999999999','Resumo');
 c.window.AloRHNative.onmessage({data:JSON.stringify({id:c.messages[0].id,ok:false,error:'Instale ou ative o WhatsApp'})});
 await assert.rejects(task,/Instale ou ative/);assert.equal(c.messages.length,1);
});
test('direct WhatsApp rejects malformed recipients and excessive or empty messages',async()=>{
 const c=setup();for(const phone of ['', '08399999999', '5583999999999&phone=1','1'.repeat(16)])await assert.rejects(c.window.RHAndroid.openWhatsApp(phone,'Resumo'),/WhatsApp válido/);
 for(const text of ['', '  ', 'x'.repeat(32769)])await assert.rejects(c.window.RHAndroid.openWhatsApp('5583999999999',text),/Resumo vazio/);
 assert.equal(c.messages.length,0);
});
test('Android back closes category and shortcut popovers before leaving',()=>{const c=setup();let closed=0;c.window.RHCabecalho={close:()=>closed++};c.nodes.popoverCategorias={hidden:false};assert.equal(c.window.RHAndroid.back(),true);assert.equal(closed,1);c.nodes.popoverCategorias.hidden=true;c.nodes.menuHeaderMais={hidden:false};assert.equal(c.window.RHAndroid.back(),true);assert.equal(closed,2);});
test('large exports are rejected before allocating a native payload',async()=>{const c=setup();await assert.rejects(c.window.RHAndroid.saveFile({size:8*1024*1024+1},'backup.json'),/8 MB/);assert.equal(c.messages.length,0);});
