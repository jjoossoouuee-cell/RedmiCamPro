"use strict";
// Execute somente em ambiente confiável, com credenciais do projeto sam-motos.
// Nunca inclua uma chave de serviço no APK ou no repositório.
const admin = require("firebase-admin");
const UID = "coJoVH5TZPOrAZWIvMFYInF5ov83";
const PROJECT_ID = "sam-motos";
admin.initializeApp({projectId: PROJECT_ID});
(async () => {
 const user = await admin.auth().getUser(UID);
 const existing = user.customClaims || {};
 await admin.auth().setCustomUserClaims(UID, {...existing, admin: true});
 console.log("Permissão de proprietário atribuída ao UID:", UID);
 console.log("Faça logout e login novamente no aplicativo para renovar o token.");
})().catch(error => { console.error(error.message); process.exitCode = 1; });
