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

function dbFor(uid) {
  const ctx = uid ? testEnv.authenticatedContext(uid) : testEnv.unauthenticatedContext();
  return ctx.firestore(DATABASE_ID);
}

async function seedDriver(driverUid = 'driver1', inviteCode = 'SAB123') {
  const db = dbFor(driverUid);
  await setDoc(doc(db, 'drivers', driverUid), {
    driverId: driverUid,
    name: 'João Motorista',
    phone: '5541999990001',
    vehicleModel: 'Renault Kwid',
    vehicleColor: 'Branco',
    plate: 'ABC1D23',
    inviteCode,
    isActive: true,
    rating: 5.0,
    createdAt: serverTimestamp(),
    updatedAt: serverTimestamp(),
  });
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
    status: 'pending',
    rating: 0,
    tipBrl: 0,
    createdAt: serverTimestamp(),
    updatedAt: serverTimestamp(),
  };
}

test('Unauthenticated users cannot read or write users, drivers, or rides', async () => {
  await seedDriver('driver1', 'CODE01');
  const anonDb = dbFor(null);

  await assertFails(getDoc(doc(anonDb, 'drivers', 'driver1')));
  await assertFails(getDocs(collection(anonDb, 'drivers')));
  await assertFails(setDoc(doc(anonDb, 'users', 'u1'), { userId: 'u1' }));
  await assertFails(getDocs(collection(anonDb, 'rides')));
  await assertFails(setDoc(doc(anonDb, 'rides', 'r1'), validRidePayload('u1', 'driver1')));
});

test('Users can only read/write their own /users/{uid} profile', async () => {
  const rider1Db = dbFor('rider1');
  const rider2Db = dbFor('rider2');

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

  // Cross-user read/write rejected
  await assertFails(getDoc(doc(rider2Db, 'users', 'rider1')));
  await assertFails(
    setDoc(doc(rider2Db, 'users', 'rider1'), {
      userId: 'rider1',
      displayName: 'Hacker',
      phone: '',
      role: 'passenger',
      createdAt: serverTimestamp(),
      updatedAt: serverTimestamp(),
    })
  );

  // Unknown field rejected
  await assertFails(
    setDoc(doc(rider2Db, 'users', 'rider2'), {
      userId: 'rider2',
      displayName: 'Bob',
      phone: '',
      role: 'passenger',
      extraAdminFlag: true,
      createdAt: serverTimestamp(),
      updatedAt: serverTimestamp(),
    })
  );
});

test('Drivers manage own profile and passengers can query driver by inviteCode', async () => {
  await assertSucceeds(seedDriver('driver1', 'MAT777'));

  const rider1Db = dbFor('rider1');
  const riderQuery = query(
    collection(rider1Db, 'drivers'),
    where('inviteCode', '==', 'MAT777'),
    where('isActive', '==', true)
  );
  const snap = await assertSucceeds(getDocs(riderQuery));
  assert.equal(snap.size, 1);

  // Another user cannot overwrite driver1's profile
  await assertFails(
    updateDoc(doc(rider1Db, 'drivers', 'driver1'), {
      phone: '00000000',
      updatedAt: serverTimestamp(),
    })
  );
});

test('Passenger creates ride for existing driver, driver advances lifecycle, unfiltered list rejected', async () => {
  await seedDriver('driver1', 'DRV111');
  const rider1Db = dbFor('rider1');
  const driver1Db = dbFor('driver1');
  const intruderDb = dbFor('intruder');

  // Cannot create ride targeting non-existent driver
  await assertFails(setDoc(doc(rider1Db, 'rides', 'bad_ride'), validRidePayload('rider1', 'nonexistent')));

  // Cannot spoof status != pending on create
  await assertFails(
    setDoc(doc(rider1Db, 'rides', 'spoof_ride'), {
      ...validRidePayload('rider1', 'driver1'),
      status: 'completed',
    })
  );

  // Valid ride creation
  await assertSucceeds(setDoc(doc(rider1Db, 'rides', 'ride1'), validRidePayload('rider1', 'driver1')));

  // Filtered queries succeed for passenger and assigned driver
  await assertSucceeds(getDocs(query(collection(rider1Db, 'rides'), where('passengerId', '==', 'rider1'))));
  await assertSucceeds(getDocs(query(collection(driver1Db, 'rides'), where('driverId', '==', 'driver1'))));

  // Unfiltered collection read fails
  await assertFails(getDocs(collection(rider1Db, 'rides')));
  await assertFails(getDocs(collection(intruderDb, 'rides')));

  // Intruder cannot read or update ride1
  await assertFails(getDoc(doc(intruderDb, 'rides', 'ride1')));
  await assertFails(updateDoc(doc(intruderDb, 'rides', 'ride1'), { status: 'cancelled', updatedAt: serverTimestamp() }));

  // Driver advances status -> accepted -> arriving -> in_progress -> completed
  await assertSucceeds(updateDoc(doc(driver1Db, 'rides', 'ride1'), { status: 'accepted', updatedAt: serverTimestamp() }));
  await assertSucceeds(updateDoc(doc(driver1Db, 'rides', 'ride1'), { status: 'arriving', updatedAt: serverTimestamp() }));
  await assertSucceeds(updateDoc(doc(driver1Db, 'rides', 'ride1'), { status: 'in_progress', updatedAt: serverTimestamp() }));
  await assertSucceeds(updateDoc(doc(driver1Db, 'rides', 'ride1'), { status: 'completed', updatedAt: serverTimestamp() }));

  // Terminal state lock: cannot revert completed ride to pending
  await assertFails(updateDoc(doc(driver1Db, 'rides', 'ride1'), { status: 'pending', updatedAt: serverTimestamp() }));

  // Passenger submits one-time rating and tip
  await assertSucceeds(
    updateDoc(doc(rider1Db, 'rides', 'ride1'), {
      rating: 5,
      tipBrl: 3.0,
      updatedAt: serverTimestamp(),
    })
  );

  // Second rating rejected
  await assertFails(
    updateDoc(doc(rider1Db, 'rides', 'ride1'), {
      rating: 1,
      tipBrl: 0,
      updatedAt: serverTimestamp(),
    })
  );

  // Delete always denied
  await assertFails(deleteDoc(doc(driver1Db, 'rides', 'ride1')));
});

test('Unknown top-level collection denied', async () => {
  const rider1Db = dbFor('rider1');
  await assertFails(getDoc(doc(rider1Db, 'secrets', 'doc1')));
  await assertFails(setDoc(doc(rider1Db, 'secrets', 'doc1'), { foo: 'bar' }));
});
