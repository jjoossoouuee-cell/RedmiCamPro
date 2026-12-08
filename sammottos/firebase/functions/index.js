"use strict";
const {onCall, HttpsError} = require("firebase-functions/v2/https");
const admin = require("firebase-admin");
admin.initializeApp();
const db = admin.firestore();
const allowed = new Set(["pending","reviewing","approved","rejected","scheduled","completed","cancelled"]);
const next = {pending:["reviewing","cancelled"],reviewing:["approved","rejected","cancelled"],approved:["scheduled","cancelled"],scheduled:["completed","cancelled"],completed:[],rejected:[],cancelled:[]};
exports.updateOrderStatus = onCall({region:"southamerica-east1",enforceAppCheck:true},async(request)=>{
 if(!request.auth || request.auth.token.admin !== true) throw new HttpsError("permission-denied","Acesso administrativo necessário");
 const {orderId,status} = request.data || {};
 if(typeof orderId!=="string" || !/^[a-zA-Z0-9_-]{10,128}$/.test(orderId) || !allowed.has(status)) throw new HttpsError("invalid-argument","Pedido ou status inválido");
 const ref=db.collection("orders").doc(orderId);
 await db.runTransaction(async tx=>{
  const doc=await tx.get(ref);
  if(!doc.exists) throw new HttpsError("not-found","Pedido não encontrado");
  const before=doc.data().status;
  if(!(next[before]||[]).includes(status)) throw new HttpsError("failed-precondition","Transição não permitida");
  tx.update(ref,{status,updatedAt:admin.firestore.FieldValue.serverTimestamp(),reviewedBy:request.auth.uid});
  tx.create(ref.collection("history").doc(),{from:before,to:status,actor:request.auth.uid,at:admin.firestore.FieldValue.serverTimestamp()});
 });
 return {ok:true,status};
});

const requireOwner = request => {
 if(!request.auth || request.auth.token.admin !== true) throw new HttpsError("permission-denied","Acesso exclusivo do proprietário");
};
const cents = n => Number.isSafeInteger(n) && n>=0 && n<=100000000;
exports.setOrderEstimate = onCall({region:"southamerica-east1",enforceAppCheck:true},async request=>{
 requireOwner(request);
 const {orderId,items,laborCents=0,notes=""} = request.data||{};
 if(typeof orderId!=="string" || !/^[a-zA-Z0-9_-]{10,128}$/.test(orderId)) throw new HttpsError("invalid-argument","Pedido inválido");
 if(!Array.isArray(items)||items.length>60||!cents(laborCents)||typeof notes!=="string"||notes.length>2000) throw new HttpsError("invalid-argument","Valores inválidos");
 const clean=items.map(i=>{
  if(!i||typeof i.name!=="string"||!i.name.trim()||i.name.length>120||!cents(i.unitPriceCents)||!Number.isSafeInteger(i.quantity)||i.quantity<1||i.quantity>1000||!["part","service"].includes(i.type)) throw new HttpsError("invalid-argument","Item inválido");
  return {name:i.name.trim(),type:i.type,quantity:i.quantity,unitPriceCents:i.unitPriceCents};
 });
 const total=clean.reduce((sum,i)=>sum+i.quantity*i.unitPriceCents,laborCents);
 if(!Number.isSafeInteger(total)||total>100000000) throw new HttpsError("invalid-argument","Total acima do limite");
 const ref=db.collection("orders").doc(orderId);
 await db.runTransaction(async tx=>{
  const snap=await tx.get(ref);
  if(!snap.exists) throw new HttpsError("not-found","Pedido não encontrado");
  if(!["pending","reviewing"].includes(snap.data().status)) throw new HttpsError("failed-precondition","Orçamento não pode ser alterado neste estado");
  tx.update(ref,{items:clean,laborCents,totalCents:total,estimateNotes:notes,status:"reviewing",updatedAt:admin.firestore.FieldValue.serverTimestamp(),reviewedBy:request.auth.uid});
  tx.create(ref.collection("history").doc(),{action:"estimate_updated",actor:request.auth.uid,at:admin.firestore.FieldValue.serverTimestamp(),totalCents:total});
 });
 return {ok:true,totalCents:total};
});
