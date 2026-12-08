const fs = require('fs');
const vm = require('vm');
const assert = require('assert');
const html = fs.readFileSync('app/src/main/assets/showroom.html','utf8');
const script = (html.match(/<script>([\s\S]*?)<\/script>/)||[])[1];
assert(script, 'Bloco JavaScript da interface não encontrado');
new vm.Script(script, {filename:'showroom.js'});
const elements={};
function elt(id) {
 if(!elements[id])elements[id]={id,innerHTML:'',value:'',style:{},scrollTop:0,classList:{add(){},remove(){},toggle(){}}};
 return elements[id];
}
const opened=[];
const saved={};
const ctx={
 document:{getElementById:elt,querySelectorAll(query){return query==='.revcheck:checked'?[{value:'Óleo do Motor e Filtro'}]:[]}},
 window:{},
 location:{search:'?page=home'},
 URLSearchParams,console,confirm(){return true},
 Sam:{
  load(key){return saved[key]||''},
  save(key,data){saved[key]=data},
  garage(){return JSON.stringify(['Honda • Bros 160 • 2020'])},
  logo(){return ''},
  ready(name){opened.push(name)},
  toast(){},
  whatsapp(msg){opened.push('whatsapp:'+msg)},
  original(name){opened.push('original:'+name)},
  addGarage(){return true}
 }
};
vm.createContext(ctx);
vm.runInContext(script,ctx,{timeout:1500});
const screens=['home','quote','revision','services','rescue','garage','parts','location','contact','notifications','settings','about'];
for(const page of screens){
 ctx.go(page);
 assert(elements.content.innerHTML.length>100,'Tela sem conteúdo: '+page);
 assert(opened.includes(page),'Tela não renderizada: '+page);
 assert(!elements.content.innerHTML.includes('undefined'),'Texto indefinido na tela: '+page);
 console.log('PASS',page,elements.content.innerHTML.length,'chars');
}
ctx.go('quote');
elt('qbike').value='Honda • Bros 160 • 2020';
elt('qcustomer').value='Cliente de Teste';
elt('qphone').value='44999999999';
elt('qnotes').value='Teste do formulário';
ctx.sendQuote();
assert(opened.some(x=>x.startsWith('whatsapp:')&&x.includes('Cliente de Teste')),'Orçamento não gerou mensagem');
ctx.go('rescue');
elt('pickup').value='Rua Universo, Maringá';
elt('rphone').value='44999999999';
ctx.requestManualRescue();
assert(opened.some(x=>x.startsWith('whatsapp:')&&x.includes('Rua Universo')),'Resgate não gerou mensagem');
ctx.go('revision');
ctx.revisionNext();
assert(saved.revision,'Checklist não persistido');
console.log('PASS orçamento, resgate e persistência de revisão');
