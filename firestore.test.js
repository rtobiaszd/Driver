const { test, before, after, beforeEach } = require('node:test');
const assert = require('node:assert/strict');
const fs = require('node:fs');
const {
  initializeTestEnvironment,
  assertSucceeds,
  assertFails,
} = require('@firebase/rules-unit-testing');
const {
  doc,
  getDoc,
  setDoc,
  updateDoc,
  deleteDoc,
  collection,
  query,
  where,
  getDocs,
  serverTimestamp,
} = require('firebase/firestore');

const PROJECT_ID = 'ubertinho-rules-test';
const DATABASE_ID = 'ai-studio-android-uber-7243e7a9-6dce-416a-9297-a2cd37f4bae3';
const ADMIN_UID = 'admin1';
const ADMIN_EMAIL = 'sb4fun88@gmail.com';

let testEnv;

before(async () => {
  const rules = fs.readFileSync('firestore.rules', 'utf8');
  testEnv = await initializeTestEnvironment({
    projectId: PROJECT_ID,
    firestore: {
      host: '127.0.0.1',
      port: 8085,
      rules,
    },
  });
});

beforeEach(async () => {
  await testEnv.clearFirestore();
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
  await setDoc(doc(adminDb, 'authorized_drivers', email.toLowerCase()), {
    email: email.toLowerCase(),
    phone,
    addedByEmail: ADMIN_EMAIL,
    isActive: true,
    createdAt: serverTimestamp(),
    updatedAt: serverTimestamp(),
  });
}

async function seedDriver(driverUid = 'driver1', inviteCode = 'SAB123', email = 'driver1@gmail.com') {
  await authorizeDriverEmail(email, '5541999990001');
  const db = dbFor(driverUid, email);
  await setDoc(doc(db, 'drivers', driverUid), {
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
    createdAt: serverTimestamp(),
    updatedAt: serverTimestamp(),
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
    createdAt: serverTimestamp(),
    updatedAt: serverTimestamp(),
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
    createdAt: serverTimestamp(),
    updatedAt: serverTimestamp(),
  };
}

test('Only sb4fun88@gmail.com can authorize drivers and only authorized emails can create driver profiles', async () => {
  const randomDb = dbFor('random1', 'intruso@gmail.com');
  const driverDb = dbFor('driver1', 'motorista@gmail.com');

  // Non-admin cannot add authorized drivers
  await assertFails(
    setDoc(doc(randomDb, 'authorized_drivers', 'motorista@gmail.com'), {
      email: 'motorista@gmail.com',
      phone: '5541999991234',
      addedByEmail: ADMIN_EMAIL,
      isActive: true,
      createdAt: serverTimestamp(),
      updatedAt: serverTimestamp(),
    })
  );

  // Unauthorized user cannot self-register in /drivers
  await assertFails(
    setDoc(doc(randomDb, 'drivers', 'random1'), {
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
      createdAt: serverTimestamp(),
      updatedAt: serverTimestamp(),
    })
  );

  // Super admin authorizes motorista@gmail.com
  await assertSucceeds(authorizeDriverEmail('motorista@gmail.com', '5541999991234'));

  // Authorized driver can check own status and create /drivers/{uid}, while random cannot list authorized_drivers
  await assertSucceeds(getDoc(doc(driverDb, 'authorized_drivers', 'motorista@gmail.com')));
  await assertFails(getDocs(collection(driverDb, 'authorized_drivers')));
  await assertSucceeds(
    setDoc(doc(driverDb, 'drivers', 'driver1'), {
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
      createdAt: serverTimestamp(),
      updatedAt: serverTimestamp(),
    })
  );
});

test('Users can only read/write their own /users/{uid} profile', async () => {
  const rider1Db = dbFor('rider1', 'maria@gmail.com');
  const rider2Db = dbFor('rider2', 'bob@gmail.com');

  await assertSucceeds(
    setDoc(doc(rider1Db, 'users', 'rider1'), {
      userId: 'rider1',
      displayName: 'Maria',
      phone: '41999991111',
      role: 'passenger',
      linkedDriverId: 'driver1',
      createdAt: serverTimestamp(),
      updatedAt: serverTimestamp(),
    })
  );

  await assertFails(getDoc(doc(rider2Db, 'users', 'rider1')));
});

test('Client must request friendship via QR/code/nearby and driver must accept before client can request a ride', async () => {
  await seedDriver('driver1', 'DRV111', 'driver1@gmail.com');
  const rider1Db = dbFor('rider1', 'maria@gmail.com');
  const driver1Db = dbFor('driver1', 'driver1@gmail.com');
  const intruderDb = dbFor('intruder', 'intruder@gmail.com');

  // Cannot create ride before friendship exists
  await assertFails(setDoc(doc(rider1Db, 'rides', 'ride_no_friend'), validRidePayload('rider1', 'driver1')));

  // Client cannot spoof pre-accepted friendship
  await assertFails(
    setDoc(doc(rider1Db, 'friendships', 'driver1_rider1'), {
      ...validFriendshipPayload('rider1', 'driver1', 'qrcode'),
      status: 'accepted',
    })
  );

  // Client creates pending friendship request via QR code
  await assertSucceeds(
    setDoc(doc(rider1Db, 'friendships', 'driver1_rider1'), validFriendshipPayload('rider1', 'driver1', 'qrcode'))
  );

  // Driver rejects first, passenger re-requests, then driver accepts
  await assertSucceeds(
    updateDoc(doc(driver1Db, 'friendships', 'driver1_rider1'), {
      status: 'rejected',
      updatedAt: serverTimestamp(),
    })
  );
  await assertSucceeds(
    updateDoc(doc(rider1Db, 'friendships', 'driver1_rider1'), {
      status: 'pending',
      updatedAt: serverTimestamp(),
    })
  );

  // Still cannot call ride while friendship is pending
  await assertFails(setDoc(doc(rider1Db, 'rides', 'ride_pending_friend'), validRidePayload('rider1', 'driver1')));

  // Passenger cannot self-accept the friendship
  await assertFails(
    updateDoc(doc(rider1Db, 'friendships', 'driver1_rider1'), {
      status: 'accepted',
      updatedAt: serverTimestamp(),
    })
  );

  // Driver accepts the friendship request
  await assertSucceeds(
    updateDoc(doc(driver1Db, 'friendships', 'driver1_rider1'), {
      status: 'accepted',
      updatedAt: serverTimestamp(),
    })
  );

  // Driver sets custom pricePerKm and apkDownloadUrl
  await assertSucceeds(
    updateDoc(doc(driver1Db, 'drivers', 'driver1'), {
      pricePerKm: 4.5,
      apkDownloadUrl: 'https://example.com/ubertinho.apk',
      updatedAt: serverTimestamp(),
    })
  );

  // Now passenger can create ride for accepted driver friend
  await assertSucceeds(setDoc(doc(rider1Db, 'rides', 'ride1'), validRidePayload('rider1', 'driver1')));

  // Intruder cannot read/update ride1
  await assertFails(getDoc(doc(intruderDb, 'rides', 'ride1')));

  // Driver advances ride lifecycle -> arrived -> in_progress -> completed, passenger rates once
  await assertSucceeds(updateDoc(doc(driver1Db, 'rides', 'ride1'), { status: 'accepted', updatedAt: serverTimestamp() }));
  await assertSucceeds(updateDoc(doc(driver1Db, 'rides', 'ride1'), { status: 'arrived', updatedAt: serverTimestamp() }));
  await assertSucceeds(updateDoc(doc(driver1Db, 'rides', 'ride1'), { status: 'in_progress', updatedAt: serverTimestamp() }));
  await assertSucceeds(updateDoc(doc(driver1Db, 'rides', 'ride1'), { status: 'completed', updatedAt: serverTimestamp() }));
  await assertSucceeds(
    updateDoc(doc(rider1Db, 'rides', 'ride1'), { rating: 5, tipBrl: 3.0, updatedAt: serverTimestamp() })
  );

  // Passenger and driver can cancel active rides
  await assertSucceeds(setDoc(doc(rider1Db, 'rides', 'ride_cancel_rider'), validRidePayload('rider1', 'driver1')));
  await assertSucceeds(updateDoc(doc(rider1Db, 'rides', 'ride_cancel_rider'), { status: 'cancelled', updatedAt: serverTimestamp() }));
  await assertSucceeds(setDoc(doc(rider1Db, 'rides', 'ride_cancel_driver'), validRidePayload('rider1', 'driver1')));
  await assertSucceeds(updateDoc(doc(driver1Db, 'rides', 'ride_cancel_driver'), { status: 'cancelled', updatedAt: serverTimestamp() }));

  await assertFails(deleteDoc(doc(driver1Db, 'rides', 'ride1')));
});

test('Only super-admin can publish /app_config/latest while authenticated users can read it', async () => {
  const adminDb = dbFor(ADMIN_UID, ADMIN_EMAIL);
  const riderDb = dbFor('rider1', 'maria@gmail.com');
  const anonDb = dbFor(null);

  await assertFails(
    setDoc(doc(riderDb, 'app_config', 'latest'), {
      versionCode: 2,
      versionName: '1.1',
      apkUrl: 'https://example.com/app.apk',
      gitRepo: 'sb4fun88/ubertinho',
      autoUpdateEnabled: true,
      updatedByEmail: 'maria@gmail.com',
      updatedAt: serverTimestamp(),
    })
  );

  await assertSucceeds(
    setDoc(doc(adminDb, 'app_config', 'latest'), {
      versionCode: 2,
      versionName: '1.1',
      apkUrl: 'https://example.com/app.apk',
      gitRepo: 'sb4fun88/ubertinho',
      autoUpdateEnabled: true,
      updatedByEmail: ADMIN_EMAIL,
      updatedAt: serverTimestamp(),
    })
  );

  await assertSucceeds(getDoc(doc(riderDb, 'app_config', 'latest')));
  await assertFails(getDoc(doc(anonDb, 'app_config', 'latest')));
});

test('Unknown top-level collection denied', async () => {
  const rider1Db = dbFor('rider1', 'maria@gmail.com');
  await assertFails(getDoc(doc(rider1Db, 'secrets', 'doc1')));
});
