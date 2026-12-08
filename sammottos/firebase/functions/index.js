"use strict";
const {onCall, HttpsError} = require("firebase-functions/v2/https");
const admin = require("firebase-admin");
admin.initializeApp();
const db = admin.firestore();
const allowed = new Set(["pending","reviewing","approved","scheduled","completed","cancelled"]);
const next = {pending:["reviewing","cancelled"],reviewing:["approved","cancelled"],approved:["scheduled","cancelled"],scheduled:["completed","cancelled"],completed:[],cancelled:[]};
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
