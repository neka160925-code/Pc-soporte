const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const TECH_UID = "tech_uid_100";
const CLIENT_UID = "client_uid_200";
const OTHER_UID = "intruder_uid_300";

const [emulatorHost, emulatorPortStr] = (process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085").split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

before(async () => {
  const rules = fs.readFileSync("./firestore.rules", "utf8");
  testEnv = await initializeTestEnvironment({
    projectId: PROJECT_ID,
    firestore: {
      rules,
      host: emulatorHost,
      port: emulatorPort,
    },
  });
});

after(async () => {
  if (testEnv) {
    await testEnv.cleanup();
  }
});

beforeEach(async () => {
  if (testEnv) {
    await testEnv.clearFirestore();
  }
});

test("Unauthenticated users cannot read or write technicians, orders, or messages", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauthDb.collection("orders").get());
  await assertFails(unauthDb.collection("orders").doc("ORD-101").get());
  await assertFails(
    unauthDb.collection("technicians").doc(TECH_UID).set({
      userId: TECH_UID,
      displayName: "Carlos",
      verifiedCode: "SoporteGL",
      createdAt: new Date(Date.now() - 1000),
    })
  );
});

test("Technician verification requires exact SoporteGL code and owner UID", async () => {
  const techDb = testEnv.authenticatedContext(TECH_UID).firestore();
  const now = new Date(Date.now() - 1000);

  // Wrong code fails
  await assertFails(
    techDb.collection("technicians").doc(TECH_UID).set({
      userId: TECH_UID,
      displayName: "Carlos",
      verifiedCode: "WRONG-CODE",
      createdAt: now,
    })
  );

  // Impersonating another UID fails
  await assertFails(
    techDb.collection("technicians").doc(OTHER_UID).set({
      userId: TECH_UID,
      displayName: "Carlos",
      verifiedCode: "SoporteGL",
      createdAt: now,
    })
  );

  // Valid technician registration succeeds
  await assertSucceeds(
    techDb.collection("technicians").doc(TECH_UID).set({
      userId: TECH_UID,
      displayName: "Carlos Técnico",
      verifiedCode: "SoporteGL",
      createdAt: now,
    })
  );
});

test("Technician creates order, client claims order, and status updates are technician-only", async () => {
  const techDb = testEnv.authenticatedContext(TECH_UID).firestore();
  const clientDb = testEnv.authenticatedContext(CLIENT_UID).firestore();
  const otherDb = testEnv.authenticatedContext(OTHER_UID).firestore();
  const created = new Date(Date.now() - 10000);

  // Register tech
  await assertSucceeds(
    techDb.collection("technicians").doc(TECH_UID).set({
      userId: TECH_UID,
      displayName: "Carlos Técnico",
      verifiedCode: "SoporteGL",
      createdAt: created,
    })
  );

  // Non-technician cannot create an order
  await assertFails(
    clientDb.collection("orders").doc("ORD-101").set({
      orderCode: "ORD-101",
      technicianId: CLIENT_UID,
      clientName: "Ana",
      deviceModel: "Dell XPS 15",
      serviceStatus: "EN_DIAGNOSTICO",
      lastMessage: "Orden creada",
      lastMessageSenderRole: "TECH",
      unreadByTech: 0,
      unreadByClient: 1,
      createdAt: created,
      updatedAt: created,
    })
  );

  // Technician creates valid order with reception checklist & signature (NO @DocumentId `id` field)
  await assertSucceeds(
    techDb.collection("orders").doc("ORD-101").set({
      orderCode: "ORD-101",
      technicianId: TECH_UID,
      clientName: "Ana García",
      deviceModel: "MacBook Air M2",
      issueDescription: "No enciende tras descarga",
      hasCharger: true,
      powersOn: false,
      screenIntact: true,
      casingComplete: true,
      physicalNotes: "Ligero rayón en tapa superior",
      clientSignatureData: "iVBORw0KGgoAAAANSUhEUgAAAAEAAAABCAYAAAAfFcSJAAAADUlEQVR42mNk+M9QDwADhgGAWjR9awAAAABJRU5ErkJggg==",
      serviceStatus: "EN_DIAGNOSTICO",
      lastMessage: "Orden registrada. En revisión.",
      lastMessageSenderRole: "TECH",
      unreadByTech: 0,
      unreadByClient: 0,
      createdAt: created,
      updatedAt: created,
    })
  );

  // Technician filtered list query succeeds; unfiltered list query for non-shop-admin fails
  await assertSucceeds(techDb.collection("orders").where("technicianId", "==", TECH_UID).get());
  await assertFails(techDb.collection("orders").get());

  // Client claims unclaimed order by setting clientUid
  await assertSucceeds(
    clientDb.collection("orders").doc("ORD-101").update({
      clientUid: CLIENT_UID,
      updatedAt: new Date(Date.now() - 5000),
    })
  );

  // Third party (OTHER_UID) cannot read or hijack claimed order
  await assertFails(otherDb.collection("orders").doc("ORD-101").get());
  await assertFails(
    otherDb.collection("orders").doc("ORD-101").update({
      clientUid: OTHER_UID,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Client CANNOT change serviceStatus
  await assertFails(
    clientDb.collection("orders").doc("ORD-101").update({
      serviceStatus: "LISTO_PARA_ENTREGA",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Technician CAN change serviceStatus, finalPrice, and service notes
  await assertSucceeds(
    techDb.collection("orders").doc("ORD-101").update({
      serviceStatus: "EN_REPARACION",
      finalPrice: 950.0,
      issueDescription: "Mantenimiento preventivo y cambio de pasta térmica",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Client CANNOT change finalPrice
  await assertFails(
    clientDb.collection("orders").doc("ORD-101").update({
      finalPrice: 10.0,
      updatedAt: new Date(Date.now() - 500),
    })
  );
});

test("Real-time chat messages: text, quotes, images, and quote approval parity", async () => {
  const techDb = testEnv.authenticatedContext(TECH_UID).firestore();
  const clientDb = testEnv.authenticatedContext(CLIENT_UID).firestore();
  const otherDb = testEnv.authenticatedContext(OTHER_UID).firestore();
  const created = new Date(Date.now() - 10000);

  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    const db = ctx.firestore();
    await db.collection("technicians").doc(TECH_UID).set({
      userId: TECH_UID,
      displayName: "Carlos Técnico",
      verifiedCode: "SoporteGL",
      createdAt: created,
    });
    await db.collection("orders").doc("ORD-101").set({
      orderCode: "ORD-101",
      technicianId: TECH_UID,
      clientUid: CLIENT_UID,
      clientName: "Ana García",
      deviceModel: "MacBook Air M2",
      serviceStatus: "EN_DIAGNOSTICO",
      lastMessage: "Orden creada",
      lastMessageSenderRole: "TECH",
      unreadByTech: 0,
      unreadByClient: 0,
      createdAt: created,
      updatedAt: created,
    });
  });

  // Technician sends a highlighted quote
  await assertSucceeds(
    techDb.collection("orders").doc("ORD-101").collection("messages").doc("msg_1").set({
      orderId: "ORD-101",
      senderUid: TECH_UID,
      senderRole: "TECH",
      senderName: "Carlos Técnico",
      type: "QUOTE",
      text: "Cambio de módulo de carga USB-C y limpieza interna",
      technicianId: TECH_UID,
      clientUid: CLIENT_UID,
      quoteAmount: 1850.0,
      quoteItems: "Módulo USB-C original + mano de obra",
      quoteStatus: "PENDIENTE",
      createdAt: new Date(Date.now() - 5000),
    })
  );

  // Client reads all messages in the order subcollection without where/orderBy filters and approves the quote
  await assertSucceeds(
    clientDb.collection("orders").doc("ORD-101").collection("messages").get()
  );
  await assertSucceeds(
    clientDb.collection("orders").doc("ORD-101").collection("messages").doc("msg_1").update({
      quoteStatus: "APROBADA",
    })
  );

  // Client sends text reply and updates order chat metadata
  await assertSucceeds(
    clientDb.collection("orders").doc("ORD-101").collection("messages").doc("msg_2").set({
      orderId: "ORD-101",
      senderUid: CLIENT_UID,
      senderRole: "CLIENT",
      senderName: "Ana García",
      type: "TEXT",
      text: "Perfecto, adelante con la reparación.",
      technicianId: TECH_UID,
      clientUid: CLIENT_UID,
      createdAt: new Date(Date.now() - 2000),
    })
  );
  await assertSucceeds(
    clientDb.collection("orders").doc("ORD-101").update({
      lastMessage: "Perfecto, adelante con la reparación.",
      lastMessageSenderRole: "CLIENT",
      unreadByTech: 1,
      unreadByClient: 0,
      updatedAt: new Date(Date.now() - 2000),
    })
  );

  // Client and technician can exchange short videoBase64 clips and Jitsi video call rooms
  await assertSucceeds(
    clientDb.collection("orders").doc("ORD-101").collection("messages").doc("msg_video").set({
      orderId: "ORD-101",
      senderUid: CLIENT_UID,
      senderRole: "CLIENT",
      senderName: "Ana García",
      type: "VIDEO",
      text: "Clip de falla al encender",
      technicianId: TECH_UID,
      clientUid: CLIENT_UID,
      videoBase64: "AAAAIGZ0eXBpc29tAAACAGlzb21pc28yYXZjMW1wNDE=",
      createdAt: new Date(Date.now() - 1500),
    })
  );

  await assertFails(
    clientDb.collection("orders").doc("ORD-101").collection("messages").doc("msg_video_big").set({
      orderId: "ORD-101",
      senderUid: CLIENT_UID,
      senderRole: "CLIENT",
      senderName: "Ana García",
      type: "VIDEO",
      text: "Clip gigante",
      technicianId: TECH_UID,
      clientUid: CLIENT_UID,
      videoBase64: "A".repeat(1040001),
      createdAt: new Date(Date.now() - 1400),
    })
  );

  await assertSucceeds(
    techDb.collection("orders").doc("ORD-101").collection("messages").doc("msg_vcall").set({
      orderId: "ORD-101",
      senderUid: TECH_UID,
      senderRole: "TECH",
      senderName: "Carlos Técnico",
      type: "VIDEO_CALL",
      text: "Videollamada de diagnóstico en vivo — Sala ORD-101",
      technicianId: TECH_UID,
      clientUid: CLIENT_UID,
      videoCallUrl: "https://jit.si/ORD-101",
      createdAt: new Date(Date.now() - 1200),
    })
  );

  await assertFails(
    techDb.collection("orders").doc("ORD-101").collection("messages").doc("msg_vcall_bad").set({
      orderId: "ORD-101",
      senderUid: TECH_UID,
      senderRole: "TECH",
      senderName: "Carlos Técnico",
      type: "VIDEO_CALL",
      text: "Sala externa inválida",
      technicianId: TECH_UID,
      clientUid: CLIENT_UID,
      videoCallUrl: "https://evil.example.com/phishing",
      createdAt: new Date(Date.now() - 1100),
    })
  );

  // Intruder cannot list messages or inject messages
  await assertFails(otherDb.collection("orders").doc("ORD-101").collection("messages").get());
  await assertFails(
    otherDb.collection("orders").doc("ORD-101").collection("messages").doc("msg_3").set({
      orderId: "ORD-101",
      senderUid: OTHER_UID,
      senderRole: "CLIENT",
      senderName: "Hacker",
      type: "TEXT",
      text: "Intrusión",
      technicianId: TECH_UID,
      clientUid: OTHER_UID,
      createdAt: new Date(Date.now() - 1000),
    })
  );
});

test("Service catalog: authenticated users can read, only technicians can create/update/delete", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  const techDb = testEnv.authenticatedContext(TECH_UID).firestore();
  const clientDb = testEnv.authenticatedContext(CLIENT_UID).firestore();
  const now = new Date(Date.now() - 1000);

  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    await ctx.firestore().collection("technicians").doc(TECH_UID).set({
      userId: TECH_UID,
      displayName: "Carlos Técnico",
      verifiedCode: "SoporteGL",
      createdAt: now,
    });
  });

  // Unauthenticated read fails
  await assertFails(unauthDb.collection("services").get());

  // Client cannot create service catalog item
  await assertFails(
    clientDb.collection("services").doc("svc_mantenimiento").set({
      title: "Mantenimiento Preventivo",
      description: "Limpieza interna completa",
      priceMxn: 550.0,
      priceLabel: "$550 MXN",
      category: "Mantenimiento",
      estimatedTime: "1 - 2 hrs",
      active: true,
      sortOrder: 0,
      updatedAt: now,
    })
  );

  // Technician creates and updates service catalog item
  await assertSucceeds(
    techDb.collection("services").doc("svc_mantenimiento").set({
      title: "Mantenimiento Preventivo",
      description: "Limpieza interna completa",
      priceMxn: 550.0,
      priceLabel: "$550 MXN",
      category: "Mantenimiento",
      estimatedTime: "1 - 2 hrs",
      active: true,
      sortOrder: 0,
      updatedAt: now,
    })
  );

  // Signed-in client can read catalog
  await assertSucceeds(clientDb.collection("services").get());
});

test("Payment info settings: only technicians can write valid 18-digit CLABE, signed-in clients can read, PAYMENT chat cards are tech-only", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  const techDb = testEnv.authenticatedContext(TECH_UID).firestore();
  const clientDb = testEnv.authenticatedContext(CLIENT_UID).firestore();
  const now = new Date(Date.now() - 1000);

  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    const db = ctx.firestore();
    await db.collection("technicians").doc(TECH_UID).set({
      userId: TECH_UID,
      displayName: "Carlos Técnico",
      verifiedCode: "SoporteGL",
      createdAt: now,
    });
    await db.collection("orders").doc("ORD-101").set({
      orderCode: "ORD-101",
      technicianId: TECH_UID,
      clientUid: CLIENT_UID,
      clientName: "Ana García",
      deviceModel: "MacBook Air M2",
      serviceStatus: "LISTO_PARA_ENTREGA",
      lastMessage: "Equipo listo",
      lastMessageSenderRole: "TECH",
      unreadByTech: 0,
      unreadByClient: 0,
      createdAt: now,
      updatedAt: now,
    });
  });

  // Unauthenticated read fails
  await assertFails(unauthDb.collection("settings").doc("payment_info").get());

  // Client cannot write payment_info
  await assertFails(
    clientDb.collection("settings").doc("payment_info").set({
      bankName: "BBVA",
      beneficiaryName: "Ana",
      clabe: "012180001234567890",
      cardNumber: "4152313456789012",
      updatedBy: CLIENT_UID,
      updatedAt: now,
    })
  );

  // Invalid CLABE (not 18 digits) fails even for technician
  await assertFails(
    techDb.collection("settings").doc("payment_info").set({
      bankName: "BBVA",
      beneficiaryName: "TechSoporte Lab",
      clabe: "12345",
      cardNumber: "4152313456789012",
      updatedBy: TECH_UID,
      updatedAt: now,
    })
  );

  // Technician writes valid settings/payment_info
  await assertSucceeds(
    techDb.collection("settings").doc("payment_info").set({
      bankName: "BBVA",
      beneficiaryName: "TechSoporte Lab SA",
      clabe: "012180001234567890",
      cardNumber: "4152313456789012",
      updatedBy: TECH_UID,
      updatedAt: now,
    })
  );

  // Signed-in client can get settings/payment_info (but not list settings)
  await assertSucceeds(clientDb.collection("settings").doc("payment_info").get());
  await assertFails(clientDb.collection("settings").get());

  // Technician can send PAYMENT chat card; client cannot spoof PAYMENT chat card
  await assertSucceeds(
    techDb.collection("orders").doc("ORD-101").collection("messages").doc("msg_pay").set({
      orderId: "ORD-101",
      senderUid: TECH_UID,
      senderRole: "TECH",
      senderName: "Carlos Técnico",
      type: "PAYMENT",
      text: "Datos para transferencia bancaria (BBVA)",
      technicianId: TECH_UID,
      clientUid: CLIENT_UID,
      paymentBank: "BBVA",
      paymentBeneficiary: "TechSoporte Lab SA",
      paymentClabe: "012180001234567890",
      paymentCard: "4152313456789012",
      createdAt: now,
    })
  );

  await assertFails(
    clientDb.collection("orders").doc("ORD-101").collection("messages").doc("msg_pay_bad").set({
      orderId: "ORD-101",
      senderUid: CLIENT_UID,
      senderRole: "CLIENT",
      senderName: "Ana",
      type: "PAYMENT",
      text: "Fake payment info",
      technicianId: TECH_UID,
      clientUid: CLIENT_UID,
      paymentBank: "Fake",
      paymentBeneficiary: "Fake",
      paymentClabe: "012180001234567890",
      paymentCard: "4152313456789012",
      createdAt: now,
    })
  );
});

test("Remote client signature: claimed client can sign unsigned order once, cannot overwrite or mutate price/checklist", async () => {
  const clientDb = testEnv.authenticatedContext(CLIENT_UID).firestore();
  const otherDb = testEnv.authenticatedContext(OTHER_UID).firestore();
  const created = new Date(Date.now() - 10000);
  const signedNow = new Date(Date.now() - 1000);
  const validSig = "iVBORw0KGgoAAAANSUhEUgAAAAEAAAABCAYAAAAfFcSJAAAADUlEQVR42mNk+M9QDwADhgGAWjR9awAAAABJRU5ErkJggg==";

  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    await ctx.firestore().collection("orders").doc("ORD-SIG-1").set({
      orderCode: "ORD-SIG-1",
      technicianId: TECH_UID,
      clientUid: CLIENT_UID,
      clientName: "Carlos Méndez",
      deviceModel: "HP Pavilion 15",
      finalPrice: 1200.0,
      hasCharger: true,
      powersOn: true,
      screenIntact: true,
      casingComplete: false,
      serviceStatus: "EN_DIAGNOSTICO",
      lastMessage: "Orden registrada",
      lastMessageSenderRole: "TECH",
      unreadByTech: 0,
      unreadByClient: 1,
      createdAt: created,
      updatedAt: created,
    });
  });

  // Third party cannot sign another client's order
  await assertFails(
    otherDb.collection("orders").doc("ORD-SIG-1").update({
      clientSignatureData: validSig,
      signedAt: signedNow,
      lastMessage: "✅ Orden firmada digitalmente por el cliente",
      lastMessageSenderRole: "CLIENT",
      unreadByTech: 1,
      unreadByClient: 0,
      updatedAt: signedNow,
    })
  );

  // Client cannot modify finalPrice or checklist while signing
  await assertFails(
    clientDb.collection("orders").doc("ORD-SIG-1").update({
      clientSignatureData: validSig,
      signedAt: signedNow,
      finalPrice: 1.0,
      lastMessage: "✅ Orden firmada digitalmente por el cliente",
      lastMessageSenderRole: "CLIENT",
      unreadByTech: 1,
      unreadByClient: 0,
      updatedAt: signedNow,
    })
  );

  // Claimed client successfully signs unsigned order remotely
  await assertSucceeds(
    clientDb.collection("orders").doc("ORD-SIG-1").update({
      clientSignatureData: validSig,
      signedAt: signedNow,
      lastMessage: "✅ Orden firmada digitalmente por el cliente",
      lastMessageSenderRole: "CLIENT",
      unreadByTech: 1,
      unreadByClient: 0,
      updatedAt: signedNow,
    })
  );

  // Client cannot overwrite signature once already signed
  await assertFails(
    clientDb.collection("orders").doc("ORD-SIG-1").update({
      clientSignatureData: validSig + "EXTRA",
      signedAt: new Date(Date.now() - 500),
      lastMessage: "Intento de cambio",
      lastMessageSenderRole: "CLIENT",
      unreadByTech: 2,
      unreadByClient: 0,
      updatedAt: new Date(Date.now() - 500),
    })
  );
});

test("Prospect inquiry chat: client creates CONS-XXXX with isInquiry=true, technician reads/replies, outsider denied", async () => {
  const techDb = testEnv.authenticatedContext(TECH_UID).firestore();
  const clientDb = testEnv.authenticatedContext(CLIENT_UID).firestore();
  const otherDb = testEnv.authenticatedContext(OTHER_UID).firestore();
  const now = new Date(Date.now() - 1000);

  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    await ctx.firestore().collection("technicians").doc(TECH_UID).set({
      userId: TECH_UID,
      displayName: "Carlos Técnico",
      verifiedCode: "SoporteGL",
      createdAt: now,
    });
  });

  // Client cannot create a normal ORD-XXXX order
  await assertFails(
    clientDb.collection("orders").doc("ORD-8888").set({
      orderCode: "ORD-8888",
      technicianId: "WORKSHOP",
      clientUid: CLIENT_UID,
      clientName: "Luis Prospecto",
      deviceModel: "HP Envy",
      issueDescription: "Cotizar mantenimiento",
      isInquiry: true,
      serviceStatus: "EN_DIAGNOSTICO",
      lastMessage: "Cotizar mantenimiento",
      lastMessageSenderRole: "CLIENT",
      unreadByTech: 1,
      unreadByClient: 0,
      createdAt: now,
      updatedAt: now,
    })
  );

  // Client creates valid CONS-XXXX inquiry
  await assertSucceeds(
    clientDb.collection("orders").doc("CONS-A1B2").set({
      orderCode: "CONS-A1B2",
      technicianId: "WORKSHOP",
      clientUid: CLIENT_UID,
      clientName: "Luis Prospecto",
      deviceModel: "HP Envy no enciende",
      issueDescription: "HP Envy no enciende, quiero cotización",
      isInquiry: true,
      serviceStatus: "EN_DIAGNOSTICO",
      lastMessage: "HP Envy no enciende, quiero cotización",
      lastMessageSenderRole: "CLIENT",
      unreadByTech: 1,
      unreadByClient: 0,
      createdAt: now,
      updatedAt: now,
    })
  );

  // Client writes initial message on CONS-A1B2
  await assertSucceeds(
    clientDb.collection("orders").doc("CONS-A1B2").collection("messages").doc("msg_init").set({
      orderId: "CONS-A1B2",
      senderUid: CLIENT_UID,
      senderRole: "CLIENT",
      senderName: "Luis Prospecto",
      type: "TEXT",
      text: "Hola, consulta / cotización: HP Envy no enciende",
      technicianId: "WORKSHOP",
      clientUid: CLIENT_UID,
      createdAt: now,
    })
  );

  // Technician queries inquiry orders and reads/replies to CONS-A1B2
  await assertSucceeds(techDb.collection("orders").where("isInquiry", "==", true).get());
  await assertSucceeds(
    techDb.collection("orders").doc("CONS-A1B2").collection("messages").doc("msg_tech").set({
      orderId: "CONS-A1B2",
      senderUid: TECH_UID,
      senderRole: "TECH",
      senderName: "Carlos Técnico",
      type: "TEXT",
      text: "Con gusto revisamos tu HP Envy, el diagnóstico cuesta $250 MXN.",
      technicianId: "WORKSHOP",
      clientUid: CLIENT_UID,
      createdAt: new Date(Date.now() - 500),
    })
  );

  // Third party cannot read CONS-A1B2 or its messages
  await assertFails(otherDb.collection("orders").doc("CONS-A1B2").get());
  await assertFails(otherDb.collection("orders").doc("CONS-A1B2").collection("messages").get());

  // Client can list their own saved orders and inquiries filtered by clientUid
  await assertSucceeds(clientDb.collection("orders").where("clientUid", "==", CLIENT_UID).get());

  // Third party cannot query another user's saved chats by clientUid
  await assertFails(otherDb.collection("orders").where("clientUid", "==", CLIENT_UID).get());

  // Client CANNOT self-convert inquiry to formal order
  const convertTs = new Date(Date.now() - 200);
  await assertFails(
    clientDb.collection("orders").doc("CONS-A1B2").update({
      orderCode: "ORD-5510",
      isInquiry: false,
      serviceStatus: "EN_DIAGNOSTICO",
      finalPrice: 650.0,
      updatedAt: convertTs,
    })
  );

  // Technician converts CONS-A1B2 to formal order ORD-5510, preserves messages, and client can sign immediately
  await assertSucceeds(
    techDb.collection("orders").doc("CONS-A1B2").update({
      orderCode: "ORD-5510",
      technicianId: TECH_UID,
      isInquiry: false,
      clientName: "Luis Prospecto",
      deviceModel: "HP Envy 15",
      issueDescription: "Cambio de cargador interno y diagnóstico",
      finalPrice: 950.0,
      hasCharger: true,
      powersOn: false,
      screenIntact: true,
      casingComplete: true,
      serviceStatus: "EN_DIAGNOSTICO",
      lastMessage: "Orden formal ORD-5510 registrada · $950.00 MXN",
      lastMessageSenderRole: "TECH",
      unreadByTech: 0,
      unreadByClient: 1,
      updatedAt: convertTs,
    })
  );

  await assertSucceeds(
    techDb.collection("orders").doc("CONS-A1B2").collection("messages").doc("msg_conv").set({
      orderId: "CONS-A1B2",
      senderUid: TECH_UID,
      senderRole: "TECH",
      senderName: "Carlos Técnico",
      type: "TEXT",
      text: "Consulta convertida a Orden Formal ORD-5510 · Precio: $950.00 MXN",
      technicianId: TECH_UID,
      clientUid: CLIENT_UID,
      createdAt: new Date(Date.now() - 100),
    })
  );

  // Client can immediately sign the newly converted order and still read all prior + new messages
  await assertSucceeds(
    clientDb.collection("orders").doc("CONS-A1B2").collection("messages").get()
  );
  await assertSucceeds(
    clientDb.collection("orders").where("clientUid", "==", CLIENT_UID).where("orderCode", "==", "ORD-5510").get()
  );
  await assertSucceeds(
    clientDb.collection("orders").doc("CONS-A1B2").update({
      clientSignatureData: "iVBORw0KGgoAAAANSUhEUgAAAAEAAAABCAYAAAAfFcSJAAAADUlEQVR42mNk+M9QDwADhgGAWjR9awAAAABJRU5ErkJggg==",
      signedAt: new Date(Date.now() - 50),
      lastMessage: "✅ Orden firmada digitalmente por el cliente",
      lastMessageSenderRole: "CLIENT",
      unreadByTech: 1,
      unreadByClient: 0,
      updatedAt: new Date(Date.now() - 50),
    })
  );

  // Clients cannot delete messages or orders
  await assertFails(clientDb.collection("orders").doc("CONS-A1B2").collection("messages").doc("msg_init").delete());
  await assertFails(clientDb.collection("orders").doc("CONS-A1B2").delete());

  // Technician deletes all subcollection messages and then deletes the order document
  await assertSucceeds(techDb.collection("orders").doc("CONS-A1B2").collection("messages").doc("msg_init").delete());
  await assertSucceeds(techDb.collection("orders").doc("CONS-A1B2").collection("messages").doc("msg_tech").delete());
  await assertSucceeds(techDb.collection("orders").doc("CONS-A1B2").collection("messages").doc("msg_conv").delete());
  await assertSucceeds(techDb.collection("orders").doc("CONS-A1B2").delete());
});



