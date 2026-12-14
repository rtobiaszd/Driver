const { test, before, after, beforeEach } = require('node:test');
const fs = require('node:fs');
const {
  initializeTestEnvironment,
  assertSucceeds,
  assertFails,
} = require('@firebase/rules-unit-testing');

const PROJECT_ID = process.env.GCP_PROJECT || 'ubertinho-rules-test';
const DATABASE_ID = 'ai-studio-android-uber-7243e7a9-6dce-416a-9297-a2cd37f4bae3';
const ADMIN_UID = 'admin1';
const ADMIN_EMAIL = 'sb4fun88@gmail.com';

const [emulatorHost, emulatorPortStr] = (process.env.FIRESTORE_EMULATOR_HOST || '127.0.0.1:8085').split(':');
const emulatorPort = parseInt(emulatorPortStr, 10);

let testEnv;

function tsNow() {
  return new Date(Date.now() - 1000);
}

before(async () => {
  const rules = fs.readFileSync('firestore.rules', 'utf8');
  testEnv = await initializeTestEnvironment({
    projectId: PROJECT_ID,
    firestore: {
      host: emulatorHost,
      port: emulatorPort,
      rules,
    },
  });
});

beforeEach(async () => {
  if (testEnv) {
    await testEnv.clearFirestore();
  }
});

after(async () => {
  if (testEnv) await testEnv.cleanup();
});

function dbFor(uid, email = null) {
  if (!uid) return testEnv.unauthenticatedContext().firestore(DATABASE_ID);
  const claims = email ? { email, email_verified: true } : {};
  return testEnv.authenticatedContext(uid, claims).firestore(DATABASE_ID);
}

async function authorizeDriverEmail(email = 'driver1@gmail.com', phone = '5541999990001') {
  const adminDb = dbFor(ADMIN_UID, ADMIN_EMAIL);
  await adminDb.collection('authorized_drivers').doc(email.toLowerCase()).set({
    email: email.toLowerCase(),
    phone,
    addedByEmail: ADMIN_EMAIL,
    isActive: true,
    createdAt: tsNow(),
    updatedAt: tsNow(),
  });
}

async function authorizeCommerceEmail(email = 'lanchonete@matinhos.com', phone = '5541999998888') {
  const adminDb = dbFor(ADMIN_UID, ADMIN_EMAIL);
  await adminDb.collection('authorized_commerces').doc(email.toLowerCase()).set({
    email: email.toLowerCase(),
    phone,
    addedByEmail: ADMIN_EMAIL,
    isActive: true,
    createdAt: tsNow(),
    updatedAt: tsNow(),
  });
}

async function seedDriver(driverUid = 'driver1', inviteCode = 'SAB123', email = 'driver1@gmail.com') {
  await authorizeDriverEmail(email, '5541999990001');
  const db = dbFor(driverUid, email);
  await db.collection('drivers').doc(driverUid).set({
    driverId: driverUid,
    email,
    name: 'João Motorista',
    phone: '5541999990001',
    vehicleModel: 'Renault Kwid',
    vehicleColor: 'Branco',
    plate: 'ABC1D23',
    inviteCode,
    isActive: true,
    rating: 5.0,
    lat: -25.8285,
    lon: -48.5283,
    createdAt: tsNow(),
    updatedAt: tsNow(),
  });
}

function validFriendshipPayload(passengerUid = 'rider1', driverUid = 'driver1', via = 'qrcode') {
  return {
    friendshipId: `${driverUid}_${passengerUid}`,
    driverId: driverUid,
    driverName: 'João Motorista',
    driverPhone: '5541999990001',
    driverVehicle: 'Renault Kwid · ABC1D23',
    driverInviteCode: 'DRV111',
    passengerId: passengerUid,
    passengerName: 'Maria Cliente',
    passengerEmail: 'maria@gmail.com',
    addedVia: via,
    status: 'pending',
    createdAt: tsNow(),
    updatedAt: tsNow(),
  };
}

function validRidePayload(passengerUid = 'rider1', driverUid = 'driver1') {
  return {
    passengerId: passengerUid,
    passengerName: 'Maria Cliente',
    passengerPhone: '41999991111',
    driverId: driverUid,
    driverName: 'João Motorista',
    vehicleLabel: 'Renault Kwid · ABC1D23',
    originName: 'Av. Atlântica, 1000',
    originLat: -25.8285,
    originLon: -48.5283,
    destinationName: 'Centro de Matinhos',
    destinationAddress: 'Rua da Matriz, Matinhos',
    destLat: -25.8175,
    destLon: -48.5428,
    priceBrl: 15.0,
    paymentMethod: 'Pix / Dinheiro',
    seatOption: '2 lugares · Banco traseiro',
    status: 'pending',
    rating: 0,
    tipBrl: 0,
    createdAt: tsNow(),
    updatedAt: tsNow(),
  };
}

test('Only sb4fun88@gmail.com can authorize drivers and only authorized emails can create driver profiles', async () => {
  const randomDb = dbFor('random1', 'intruso@gmail.com');
  const driverDb = dbFor('driver1', 'motorista@gmail.com');

  await assertFails(
    randomDb.collection('authorized_drivers').doc('motorista@gmail.com').set({
      email: 'motorista@gmail.com',
      phone: '5541999991234',
      addedByEmail: ADMIN_EMAIL,
      isActive: true,
      createdAt: tsNow(),
      updatedAt: tsNow(),
    })
  );

  await assertFails(
    randomDb.collection('drivers').doc('random1').set({
      driverId: 'random1',
      email: 'intruso@gmail.com',
      name: 'Intruso',
      phone: '5541999999999',
      vehicleModel: 'Gol',
      vehicleColor: 'Prata',
      plate: 'AAA1111',
      inviteCode: 'BAD999',
      isActive: true,
      rating: 5.0,
      createdAt: tsNow(),
      updatedAt: tsNow(),
    })
  );

  await assertSucceeds(authorizeDriverEmail('motorista@gmail.com', '5541999991234'));
  await assertSucceeds(driverDb.collection('authorized_drivers').doc('motorista@gmail.com').get());
  await assertFails(driverDb.collection('authorized_drivers').get());
  await assertSucceeds(
    driverDb.collection('drivers').doc('driver1').set({
      driverId: 'driver1',
      email: 'motorista@gmail.com',
      name: 'Carlos Motorista',
      phone: '5541999991234',
      vehicleModel: 'Renault Kwid',
      vehicleColor: 'Branco',
      plate: 'MOT1D23',
      inviteCode: 'MOT123',
      isActive: true,
      rating: 5.0,
      lat: -25.8285,
      lon: -48.5283,
      createdAt: tsNow(),
      updatedAt: tsNow(),
    })
  );
});

test('Users can only read/write their own /users/{uid} profile', async () => {
  const rider1Db = dbFor('rider1', 'maria@gmail.com');
  const rider2Db = dbFor('rider2', 'bob@gmail.com');

  await assertSucceeds(
    rider1Db.collection('users').doc('rider1').set({
      userId: 'rider1',
      displayName: 'Maria',
      phone: '41999991111',
      role: 'passenger',
      linkedDriverId: 'driver1',
      createdAt: tsNow(),
      updatedAt: tsNow(),
    })
  );

  await assertFails(rider2Db.collection('users').doc('rider1').get());
});

test('Client must request friendship via QR/code/nearby and driver must accept before client can request a ride', async () => {
  await seedDriver('driver1', 'DRV111', 'driver1@gmail.com');
  const rider1Db = dbFor('rider1', 'maria@gmail.com');
  const driver1Db = dbFor('driver1', 'driver1@gmail.com');
  const intruderDb = dbFor('intruder', 'intruder@gmail.com');

  await assertFails(rider1Db.collection('rides').doc('ride_no_friend').set(validRidePayload('rider1', 'driver1')));
  await assertFails(
    rider1Db.collection('friendships').doc('driver1_rider1').set({
      ...validFriendshipPayload('rider1', 'driver1', 'qrcode'),
      status: 'accepted',
    })
  );

  await assertSucceeds(
    rider1Db.collection('friendships').doc('driver1_rider1').set(validFriendshipPayload('rider1', 'driver1', 'qrcode'))
  );

  await assertSucceeds(
    driver1Db.collection('friendships').doc('driver1_rider1').update({
      status: 'rejected',
      updatedAt: tsNow(),
    })
  );
  await assertSucceeds(
    rider1Db.collection('friendships').doc('driver1_rider1').update({
      status: 'pending',
      updatedAt: tsNow(),
    })
  );

  await assertFails(rider1Db.collection('rides').doc('ride_pending_friend').set(validRidePayload('rider1', 'driver1')));
  await assertFails(
    rider1Db.collection('friendships').doc('driver1_rider1').update({
      status: 'accepted',
      updatedAt: tsNow(),
    })
  );

  await assertSucceeds(
    driver1Db.collection('friendships').doc('driver1_rider1').update({
      status: 'accepted',
      updatedAt: tsNow(),
    })
  );

  await assertSucceeds(
    driver1Db.collection('drivers').doc('driver1').update({
      pricePerKm: 4.5,
      apkDownloadUrl: 'https://example.com/ubertinho.apk',
      updatedAt: tsNow(),
    })
  );

  await assertSucceeds(rider1Db.collection('rides').doc('ride1').set(validRidePayload('rider1', 'driver1')));
  await assertFails(intruderDb.collection('rides').doc('ride1').get());

  await assertSucceeds(driver1Db.collection('rides').doc('ride1').update({ status: 'accepted', updatedAt: tsNow() }));
  await assertSucceeds(driver1Db.collection('rides').doc('ride1').update({ status: 'arrived', updatedAt: tsNow() }));
  await assertSucceeds(driver1Db.collection('rides').doc('ride1').update({ status: 'in_progress', updatedAt: tsNow() }));
  await assertSucceeds(driver1Db.collection('rides').doc('ride1').update({ status: 'completed', updatedAt: tsNow() }));
  await assertSucceeds(rider1Db.collection('rides').doc('ride1').update({ rating: 5, tipBrl: 3.0, updatedAt: tsNow() }));

  await assertSucceeds(rider1Db.collection('rides').doc('ride_cancel_rider').set(validRidePayload('rider1', 'driver1')));
  await assertSucceeds(rider1Db.collection('rides').doc('ride_cancel_rider').update({ status: 'cancelled', updatedAt: tsNow() }));
  await assertSucceeds(rider1Db.collection('rides').doc('ride_cancel_driver').set(validRidePayload('rider1', 'driver1')));
  await assertSucceeds(driver1Db.collection('rides').doc('ride_cancel_driver').update({ status: 'cancelled', updatedAt: tsNow() }));

  await assertFails(driver1Db.collection('rides').doc('ride1').delete());
});

test('Only super-admin can publish /app_config/latest while authenticated users can read it', async () => {
  const adminDb = dbFor(ADMIN_UID, ADMIN_EMAIL);
  const riderDb = dbFor('rider1', 'maria@gmail.com');
  const anonDb = dbFor(null);

  await assertFails(
    riderDb.collection('app_config').doc('latest').set({
      versionCode: 2,
      versionName: '1.1',
      apkUrl: 'https://example.com/app.apk',
      gitRepo: 'rtobiaszd/Driver',
      autoUpdateEnabled: false,
      updatedByEmail: 'maria@gmail.com',
      updatedAt: tsNow(),
    })
  );

  await assertSucceeds(
    adminDb.collection('app_config').doc('latest').set({
      versionCode: 2,
      versionName: '1.1',
      apkUrl: 'https://example.com/app.apk',
      gitRepo: 'rtobiaszd/Driver',
      autoUpdateEnabled: false,
      updatedByEmail: ADMIN_EMAIL,
      updatedAt: tsNow(),
    })
  );

  await assertSucceeds(riderDb.collection('app_config').doc('latest').get());
  await assertFails(anonDb.collection('app_config').doc('latest').get());
});

test('Commerce owners require /authorized_commerces PIX approval to manage /commerces and /commerce_items including food, drinks, stores, and hotels', async () => {
  const merchantDb = dbFor('shop1', 'lanchonete@matinhos.com');
  const drinksDb = dbFor('shop_drinks', 'bebidas@matinhos.com');
  const customerDb = dbFor('rider1', 'maria@gmail.com');
  const intruderDb = dbFor('intruder', 'intruso@gmail.com');
  const anonDb = dbFor(null);

  await assertFails(anonDb.collection('commerces').get());

  // Non-admin cannot authorize commerces
  await assertFails(
    intruderDb.collection('authorized_commerces').doc('intruso@gmail.com').set({
      email: 'intruso@gmail.com',
      phone: '5541999999999',
      addedByEmail: ADMIN_EMAIL,
      isActive: true,
      createdAt: tsNow(),
      updatedAt: tsNow(),
    })
  );

  // Unauthorized user cannot create a commerce profile or item
  await assertFails(
    merchantDb.collection('commerces').doc('shop1').set({
      commerceId: 'shop1',
      ownerEmail: 'lanchonete@matinhos.com',
      name: 'Sem Plano PIX',
      category: 'food',
      isActive: true,
      createdAt: tsNow(),
      updatedAt: tsNow(),
    })
  );

  // Super Admin confirms R$ 50 PIX and authorizes merchant & drinks shop
  await assertSucceeds(authorizeCommerceEmail('lanchonete@matinhos.com', '5541999998888'));
  await assertSucceeds(authorizeCommerceEmail('bebidas@matinhos.com', '5541999997777'));
  await assertSucceeds(merchantDb.collection('authorized_commerces').doc('lanchonete@matinhos.com').get());
  await assertFails(merchantDb.collection('authorized_commerces').get());

  await assertFails(
    intruderDb.collection('commerces').doc('shop1').set({
      commerceId: 'shop1',
      ownerEmail: 'intruso@gmail.com',
      name: 'Fake Shop',
      category: 'food',
      isActive: true,
      createdAt: tsNow(),
      updatedAt: tsNow(),
    })
  );

  await assertFails(
    merchantDb.collection('commerces').doc('shop1').set({
      commerceId: 'shop1',
      ownerEmail: 'lanchonete@matinhos.com',
      name: 'Lanchonete Caiobá',
      category: 'invalid_cat',
      isActive: true,
      createdAt: tsNow(),
      updatedAt: tsNow(),
    })
  );

  await assertFails(
    merchantDb.collection('commerces').doc('shop1').set({
      commerceId: 'shop1',
      ownerEmail: 'lanchonete@matinhos.com',
      name: 'Lanchonete Caiobá',
      category: 'food',
      isActive: true,
      createdAt: new Date(Date.now() + 60000),
      updatedAt: new Date(Date.now() + 60000),
    })
  );

  await assertSucceeds(
    merchantDb.collection('commerces').doc('shop1').set({
      commerceId: 'shop1',
      ownerEmail: 'lanchonete@matinhos.com',
      name: 'Lanchonete Caiobá',
      category: 'food',
      neighborhood: 'Caiobá',
      phone: '41999998888',
      isActive: true,
      createdAt: tsNow(),
      updatedAt: tsNow(),
    })
  );

  // Drinks & store categories work for authorized merchants
  await assertSucceeds(
    drinksDb.collection('commerces').doc('shop_drinks').set({
      commerceId: 'shop_drinks',
      ownerEmail: 'bebidas@matinhos.com',
      name: 'Adega Caiobá',
      category: 'drinks',
      neighborhood: 'Caiobá',
      phone: '41999997777',
      isActive: true,
      createdAt: tsNow(),
      updatedAt: tsNow(),
    })
  );
  await assertSucceeds(
    drinksDb.collection('commerce_items').doc('drink1').set({
      commerceId: 'shop_drinks',
      commerceName: 'Adega Caiobá',
      itemType: 'drink',
      name: 'Água de Coco Gelada',
      priceBrl: 12.0,
      isAvailable: true,
      createdAt: tsNow(),
      updatedAt: tsNow(),
    })
  );

  await assertFails(
    intruderDb.collection('commerce_items').doc('item_bad').set({
      commerceId: 'shop1',
      commerceName: 'Lanchonete Caiobá',
      itemType: 'menu',
      name: 'Item Falso',
      priceBrl: 10.0,
      isAvailable: true,
      createdAt: tsNow(),
      updatedAt: tsNow(),
    })
  );

  await assertSucceeds(
    merchantDb.collection('commerce_items').doc('item1').set({
      commerceId: 'shop1',
      commerceName: 'Lanchonete Caiobá',
      itemType: 'menu',
      name: 'X-Salada Matinhos',
      priceBrl: 25.0,
      isAvailable: true,
      createdAt: tsNow(),
      updatedAt: tsNow(),
    })
  );

  await assertSucceeds(
    merchantDb.collection('commerce_items').doc('item1').update({
      isAvailable: false,
      updatedAt: tsNow(),
    })
  );

  await assertFails(
    customerDb.collection('commerce_orders').doc('ord_no_shop').set({
      customerId: 'rider1',
      customerName: 'Maria',
      commerceId: 'missing_shop',
      commerceName: 'Nada',
      orderType: 'delivery',
      itemsSummary: '1x Lanche',
      totalBrl: 25.0,
      status: 'pending',
      createdAt: tsNow(),
      updatedAt: tsNow(),
    })
  );

  await assertFails(
    customerDb.collection('commerce_orders').doc('ord_spoof').set({
      customerId: 'rider1',
      customerName: 'Maria',
      commerceId: 'shop1',
      commerceName: 'Lanchonete Caiobá',
      orderType: 'delivery',
      itemsSummary: '1x X-Salada',
      totalBrl: 25.0,
      status: 'confirmed',
      createdAt: tsNow(),
      updatedAt: tsNow(),
    })
  );

  await assertSucceeds(
    customerDb.collection('commerce_orders').doc('ord1').set({
      customerId: 'rider1',
      customerName: 'Maria',
      commerceId: 'shop1',
      commerceName: 'Lanchonete Caiobá',
      orderType: 'delivery',
      itemsSummary: '1x X-Salada Matinhos',
      totalBrl: 30.0,
      deliveryAddress: 'Av. Atlântica, 400',
      paymentMethod: 'Pix Direto',
      status: 'pending',
      createdAt: tsNow(),
      updatedAt: tsNow(),
    })
  );

  await assertFails(intruderDb.collection('commerce_orders').doc('ord1').get());
  await assertFails(
    intruderDb.collection('commerce_orders').doc('ord1').update({
      status: 'cancelled',
      updatedAt: tsNow(),
    })
  );

  await assertSucceeds(
    merchantDb.collection('commerce_orders').doc('ord1').update({
      status: 'confirmed',
      updatedAt: tsNow(),
    })
  );
  await assertSucceeds(
    merchantDb.collection('commerce_orders').doc('ord1').update({
      status: 'completed',
      updatedAt: tsNow(),
    })
  );
  await assertFails(merchantDb.collection('commerce_orders').doc('ord1').delete());
});

test('Users can submit pending /pix_requests while only super-admin can list all and approve or reject them', async () => {
  const rider1Db = dbFor('rider1', 'maria@gmail.com');
  const intruderDb = dbFor('intruder', 'intruso@gmail.com');
  const adminDb = dbFor(ADMIN_UID, ADMIN_EMAIL);

  // User cannot create an already-approved PIX request
  await assertFails(
    rider1Db.collection('pix_requests').doc('commerce_rider1').set({
      userId: 'rider1',
      email: 'maria@gmail.com',
      userName: 'Maria Loja',
      phone: '41999990000',
      requestType: 'commerce',
      storeName: 'Sorveteria Praia',
      storeCategory: 'food',
      amountBrl: 50.0,
      pixKey: 'r.tobias@hotmail.com.br',
      status: 'approved',
      createdAt: tsNow(),
      updatedAt: tsNow(),
    })
  );

  // User creates own pending PIX request
  await assertSucceeds(
    rider1Db.collection('pix_requests').doc('commerce_rider1').set({
      userId: 'rider1',
      email: 'maria@gmail.com',
      userName: 'Maria Loja',
      phone: '41999990000',
      requestType: 'commerce',
      storeName: 'Sorveteria Praia',
      storeCategory: 'food',
      amountBrl: 50.0,
      pixKey: 'r.tobias@hotmail.com.br',
      status: 'pending',
      createdAt: tsNow(),
      updatedAt: tsNow(),
    })
  );

  // Non-admin cannot read another user's PIX request or approve their own
  await assertFails(intruderDb.collection('pix_requests').doc('commerce_rider1').get());
  await assertFails(
    rider1Db.collection('pix_requests').doc('commerce_rider1').update({
      status: 'approved',
      updatedAt: tsNow(),
    })
  );

  // Super admin can list all and approve
  await assertSucceeds(adminDb.collection('pix_requests').get());
  await assertSucceeds(
    adminDb.collection('pix_requests').doc('commerce_rider1').update({
      status: 'approved',
      updatedAt: tsNow(),
    })
  );
});

test('Super-admin can pre-publish a store for an authorized ownerEmail and merchant can manage it and its items/orders', async () => {
  const adminDb = dbFor(ADMIN_UID, ADMIN_EMAIL);
  const hotelOwnerDb = dbFor('hotel_uid_99', 'hotel@matinhos.com');
  const customerDb = dbFor('rider1', 'maria@gmail.com');
  const intruderDb = dbFor('intruder', 'intruso@gmail.com');

  await assertSucceeds(authorizeCommerceEmail('hotel@matinhos.com', '41988887777'));
  const docId = 'store_hotel_at_matinhos_com';

  // Super admin creates store on behalf of ownerEmail
  await assertSucceeds(
    adminDb.collection('commerces').doc(docId).set({
      commerceId: docId,
      ownerEmail: 'hotel@matinhos.com',
      name: 'Pousada Brisa do Mar',
      category: 'hotel',
      neighborhood: 'Caiobá',
      phone: '41988887777',
      isActive: true,
      createdAt: tsNow(),
      updatedAt: tsNow(),
    })
  );

  // Merchant whose UID differs from docId can still manage the admin-seeded store via ownerEmail
  await assertSucceeds(
    hotelOwnerDb.collection('commerces').doc(docId).update({
      isActive: true,
      updatedAt: tsNow(),
    })
  );
  await assertSucceeds(
    hotelOwnerDb.collection('commerce_items').doc('room1').set({
      commerceId: docId,
      commerceName: 'Pousada Brisa do Mar',
      itemType: 'room',
      name: 'Suíte Casal',
      priceBrl: 250.0,
      isAvailable: true,
      createdAt: tsNow(),
      updatedAt: tsNow(),
    })
  );

  // Customer places reservation and merchant confirms
  await assertSucceeds(
    customerDb.collection('commerce_orders').doc('res1').set({
      customerId: 'rider1',
      customerName: 'Maria',
      commerceId: docId,
      commerceName: 'Pousada Brisa do Mar',
      orderType: 'reservation',
      itemsSummary: 'Suíte Casal (2 diárias)',
      totalBrl: 500.0,
      status: 'pending',
      createdAt: tsNow(),
      updatedAt: tsNow(),
    })
  );
  await assertSucceeds(
    hotelOwnerDb.collection('commerce_orders').doc('res1').update({
      status: 'confirmed',
      updatedAt: tsNow(),
    })
  );
  await assertFails(intruderDb.collection('commerce_orders').doc('res1').get());
});

test('Unknown top-level collection denied', async () => {
  const rider1Db = dbFor('rider1', 'maria@gmail.com');
  await assertFails(rider1Db.collection('secrets').doc('doc1').get());
});
