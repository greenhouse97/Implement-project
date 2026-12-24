const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE_UID = "alice_seller_123";
const BOB_UID = "bob_buyer_456";
const CAROL_UID = "carol_outsider_789";

const [emulatorHost, emulatorPortStr] = (
  process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085"
).split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

function pastDate(msAgo = 5000) {
  return new Date(Date.now() - msAgo);
}

function validListingPayload(sellerId = ALICE_UID, overrides = {}) {
  const ts = pastDate(5000);
  return {
    sellerId,
    sellerName: "Alice M.",
    title: "2023 Hyundai Ioniq 5 SEL AWD",
    make: "Hyundai",
    model: "Ioniq 5",
    year: 2023,
    price: 32900,
    mileage: 14200,
    bodyType: "SUV",
    fuelType: "Electric",
    transmission: "Automatic",
    drivetrain: "AWD",
    mpgCombined: 110,
    condition: "Excellent",
    color: "Blue",
    city: "San Francisco, CA",
    latitude: 37.7749,
    longitude: -122.4194,
    description: "Single owner, garage kept, clean title, fast charging cable included.",
    imageKey: "suv",
    vin: "KM8KRDAF5PU123456",
    acceptedPaymentMethods: ["Cash", "Cashier's Check", "Checking / ACH (At Bank)", "Bank Wire"],
    installmentCadences: ["Weekly", "Every 2 Weeks", "Monthly"],
    allowZeroDepositPlan: true,
    status: "active",
    createdAt: ts,
    updatedAt: ts,
    ...overrides,
  };
}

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

test("Unauthenticated users are denied across all collections", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauthDb.collection("listings").where("status", "==", "active").get());
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).get());
  await assertFails(unauthDb.collection("conversations").where("participantIds", "array-contains", ALICE_UID).get());
  await assertFails(
    unauthDb.collection("listings").doc("car_1").set(validListingPayload())
  );
});

test("User profile enforces PII isolation, valid schema, and immutable fields", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const ts = pastDate(10000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      displayName: "Alice Mercer",
      email: "alice@example.com",
      city: "San Francisco, CA",
      bio: "EV enthusiast & commuter",
      preferredRadiusMiles: 25,
      notifyMessages: true,
      notifySavedSearches: true,
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Partial update allowed
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      city: "Oakland, CA",
      preferredRadiusMiles: 50,
      updatedAt: pastDate(1000),
    })
  );

  // Reject ghost field / immutable createdAt change
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      isAdmin: true,
      updatedAt: pastDate(500),
    })
  );
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      createdAt: pastDate(500),
      updatedAt: pastDate(500),
    })
  );

  // Bob cannot read or write Alice's private profile
  await assertFails(bobDb.collection("users").doc(ALICE_UID).get());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).update({ city: "Hijacked" }));
});

test("Favorites, browsing history, and saved searches enforce owner-only isolation", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const ts = pastDate(8000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("favorites").doc("car_1").set({
      listingId: "car_1",
      title: "2023 Hyundai Ioniq 5",
      price: 32900,
      year: 2023,
      mileage: 14200,
      city: "San Francisco, CA",
      latitude: 37.7749,
      longitude: -122.4194,
      imageKey: "suv",
      sellerId: BOB_UID,
      sellerName: "Bob S.",
      createdAt: ts,
      updatedAt: ts,
    })
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("favorites").get()
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("history").doc("car_1").set({
      listingId: "car_1",
      title: "2023 Hyundai Ioniq 5",
      price: 32900,
      year: 2023,
      mileage: 14200,
      city: "San Francisco, CA",
      imageKey: "suv",
      sellerId: BOB_UID,
      sellerName: "Bob S.",
      viewedAt: ts,
      createdAt: ts,
    })
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("history").doc("car_1").update({
      viewedAt: pastDate(1000),
    })
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("savedSearches").doc("search_1").set({
      userId: ALICE_UID,
      label: "EV SUVs under $35k (25 mi)",
      locationLabel: "San Francisco, CA",
      make: "Hyundai",
      model: "Ioniq 5",
      keyword: "Ioniq",
      bodyType: "SUV",
      minPrice: 10000,
      maxPrice: 35000,
      maxMileage: 60000,
      transmission: "Automatic",
      fuelType: "Electric",
      drivetrain: "AWD",
      minMpg: 90,
      radiusMiles: 25,
      centerLat: 37.7749,
      centerLng: -122.4194,
      alertsEnabled: true,
      createdAt: ts,
      updatedAt: ts,
    })
  );
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("savedSearches").doc("search_bad_drivetrain").set({
      userId: ALICE_UID,
      label: "Bad drivetrain",
      keyword: "",
      bodyType: "All",
      maxPrice: 35000,
      drivetrain: "6WD",
      radiusMiles: 25,
      centerLat: 37.7749,
      centerLng: -122.4194,
      alertsEnabled: true,
      createdAt: ts,
      updatedAt: ts,
    })
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("recentSearches").doc("civic").set({
      userId: ALICE_UID,
      query: "Civic",
      createdAt: ts,
      updatedAt: ts,
    })
  );
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("recentSearches").doc("civic").update({
      query: "Civic",
      updatedAt: pastDate(1000),
    })
  );
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("recentSearches").get()
  );
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("recentSearches").doc("empty_q").set({
      userId: ALICE_UID,
      query: "",
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Bob cannot access Alice's favorites, history, saved searches, or recent searches
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("favorites").get());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("history").get());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("savedSearches").get());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("recentSearches").get());
});

test("Car listings validate seller ownership, queries, partial updates, and sold lock", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();

  // Valid create
  await assertSucceeds(
    aliceDb.collection("listings").doc("car_101").set(validListingPayload(ALICE_UID))
  );

  // Reject spoofed sellerId, extra id key, or future timestamp
  await assertFails(
    bobDb.collection("listings").doc("car_spoof").set(validListingPayload(ALICE_UID))
  );
  await assertFails(
    aliceDb.collection("listings").doc("car_extra").set(validListingPayload(ALICE_UID, { id: "car_extra" }))
  );
  await assertFails(
    aliceDb.collection("listings").doc("car_future").set(
      validListingPayload(ALICE_UID, { createdAt: new Date(Date.now() + 60000) })
    )
  );
  await assertFails(
    aliceDb.collection("listings").doc("car_bad_pay").set(
      validListingPayload(ALICE_UID, { acceptedPaymentMethods: ["Crypto"] })
    )
  );
  await assertFails(
    aliceDb.collection("listings").doc("car_empty_pay").set(
      validListingPayload(ALICE_UID, { acceptedPaymentMethods: [] })
    )
  );
  await assertFails(
    aliceDb.collection("listings").doc("car_bad_cadence").set(
      validListingPayload(ALICE_UID, { installmentCadences: ["Hourly"] })
    )
  );
  await assertFails(
    aliceDb.collection("listings").doc("car_bad_zero_dep").set(
      validListingPayload(ALICE_UID, { allowZeroDepositPlan: "yes" })
    )
  );
  await assertFails(
    aliceDb.collection("listings").doc("car_bad_color").set(
      validListingPayload(ALICE_UID, { color: "NeonPlaid" })
    )
  );
  await assertFails(
    aliceDb.collection("listings").doc("car_bad_vin").set(
      validListingPayload(ALICE_UID, { vin: "SHORTVIN" })
    )
  );
  await assertFails(
    aliceDb.collection("listings").doc("car_vin_letter_o").set(
      validListingPayload(ALICE_UID, { vin: "1HGCM82633A00435O" })
    )
  );
  await assertFails(
    aliceDb.collection("listings").doc("car_bad_drivetrain").set(
      validListingPayload(ALICE_UID, { drivetrain: "TrackDrive" })
    )
  );
  await assertFails(
    aliceDb.collection("listings").doc("car_bad_mpg").set(
      validListingPayload(ALICE_UID, { mpgCombined: 999 })
    )
  );

  // Aligned queries succeed; unfiltered list fails
  await assertSucceeds(bobDb.collection("listings").where("status", "==", "active").get());
  await assertSucceeds(aliceDb.collection("listings").where("sellerId", "==", ALICE_UID).get());
  await assertFails(bobDb.collection("listings").get());

  // Non-owner cannot edit or delete
  await assertFails(bobDb.collection("listings").doc("car_101").update({ price: 100, updatedAt: pastDate(500) }));
  await assertFails(bobDb.collection("listings").doc("car_101").delete());

  // Seller edits price while active, then marks sold (terminal state)
  await assertSucceeds(
    aliceDb.collection("listings").doc("car_101").update({
      price: 31500,
      updatedAt: pastDate(1000),
    })
  );
  await assertSucceeds(
    aliceDb.collection("listings").doc("car_101").update({
      status: "sold",
      updatedAt: pastDate(500),
    })
  );

  // Once sold, subsequent updates are rejected
  await assertFails(
    aliceDb.collection("listings").doc("car_101").update({
      price: 29900,
      updatedAt: pastDate(100),
    })
  );
});

test("Direct seller conversations and messages enforce participant-only access", async () => {
  await testEnv.withSecurityRulesDisabled(async (context) => {
    await context.firestore().collection("listings").doc("car_202").set(validListingPayload(ALICE_UID));
  });

  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const carolDb = testEnv.authenticatedContext(CAROL_UID).firestore();
  const ts = pastDate(5000);
  const convId = "car_202_bob_buyer_456";

  // Bob starts conversation as buyer
  await assertSucceeds(
    bobDb.collection("conversations").doc(convId).set({
      listingId: "car_202",
      listingTitle: "2023 Hyundai Ioniq 5 SEL AWD",
      listingPrice: 32900,
      listingImageKey: "suv",
      buyerId: BOB_UID,
      buyerName: "Bob B.",
      sellerId: ALICE_UID,
      sellerName: "Alice M.",
      participantIds: [BOB_UID, ALICE_UID],
      lastMessage: "Hi, is this still available?",
      lastSenderId: BOB_UID,
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Bob sends message
  await assertSucceeds(
    bobDb.collection("conversations").doc(convId).collection("messages").doc("msg_1").set({
      senderId: BOB_UID,
      senderName: "Bob B.",
      text: "Hi, is this still available?",
      participantIds: [BOB_UID, ALICE_UID],
      createdAt: ts,
    })
  );

  // Alice replies and updates conversation preview
  await assertSucceeds(
    aliceDb.collection("conversations").doc(convId).collection("messages").doc("msg_2").set({
      senderId: ALICE_UID,
      senderName: "Alice M.",
      text: "Yes! Happy to meet for a test drive.",
      participantIds: [BOB_UID, ALICE_UID],
      createdAt: pastDate(2000),
    })
  );
  await assertSucceeds(
    aliceDb.collection("conversations").doc(convId).update({
      lastMessage: "Yes! Happy to meet for a test drive.",
      lastSenderId: ALICE_UID,
      updatedAt: pastDate(2000),
    })
  );

  // Participant queries succeed; outsider or unfiltered fail
  await assertSucceeds(
    aliceDb.collection("conversations").where("participantIds", "array-contains", ALICE_UID).get()
  );
  await assertSucceeds(
    bobDb.collection("conversations").doc(convId).collection("messages")
      .where("participantIds", "array-contains", BOB_UID).get()
  );
  await assertFails(carolDb.collection("conversations").doc(convId).get());
  await assertFails(carolDb.collection("conversations").get());
  await assertFails(
    carolDb.collection("conversations").doc(convId).collection("messages")
      .where("participantIds", "array-contains", ALICE_UID).get()
  );
});

test("Messaging inquiries enforce pending start, seller-only accept/decline, phone privacy, and declined lock", async () => {
  await testEnv.withSecurityRulesDisabled(async (context) => {
    await context.firestore().collection("listings").doc("car_203").set(validListingPayload(ALICE_UID));
  });

  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const ts = pastDate(6000);
  const convId = "car_203_bob_buyer_456";
  const convDeclineId = "car_204_bob_buyer_456";

  await testEnv.withSecurityRulesDisabled(async (context) => {
    await context.firestore().collection("listings").doc("car_204").set(validListingPayload(ALICE_UID));
  });

  const validInquiryCreate = {
    listingId: "car_203",
    listingTitle: "2023 Hyundai Ioniq 5 SEL AWD",
    listingPrice: 32900,
    listingImageKey: "suv",
    buyerId: BOB_UID,
    buyerName: "Bob B.",
    sellerId: ALICE_UID,
    sellerName: "Alice M.",
    participantIds: [BOB_UID, ALICE_UID],
    lastMessage: "Is this available?",
    lastSenderId: BOB_UID,
    inquiryStatus: "pending",
    sellerPhoneShared: false,
    createdAt: ts,
    updatedAt: ts,
  };

  // Buyer cannot spoof pre-accepted inquiry or reveal seller phone on create
  await assertFails(
    bobDb.collection("conversations").doc(convId).set({
      ...validInquiryCreate,
      inquiryStatus: "accepted",
    })
  );
  await assertFails(
    bobDb.collection("conversations").doc(convId).set({
      ...validInquiryCreate,
      sellerPhoneShared: true,
      sellerSharedPhone: "555-019-9999",
    })
  );

  // Valid pending inquiry create succeeds
  await assertSucceeds(bobDb.collection("conversations").doc(convId).set(validInquiryCreate));

  // Buyer cannot self-accept; Seller cannot share phone while still pending
  await assertFails(
    bobDb.collection("conversations").doc(convId).update({
      inquiryStatus: "accepted",
      inquiryRespondedAt: pastDate(3000),
      lastMessage: "Self accepted",
      lastSenderId: BOB_UID,
      updatedAt: pastDate(3000),
    })
  );
  await assertFails(
    aliceDb.collection("conversations").doc(convId).update({
      sellerPhoneShared: true,
      sellerSharedPhone: "555-234-5678",
      lastMessage: "Call me",
      lastSenderId: ALICE_UID,
      updatedAt: pastDate(3000),
    })
  );

  // Seller accepts inquiry (phone remains private initially)
  await assertSucceeds(
    aliceDb.collection("conversations").doc(convId).update({
      inquiryStatus: "accepted",
      declineReason: null,
      inquiryRespondedAt: pastDate(2500),
      lastMessage: "Accepted inquiry — private chat open.",
      lastSenderId: ALICE_UID,
      updatedAt: pastDate(2500),
    })
  );

  // After accepting, seller may optionally share a contact number
  await assertSucceeds(
    aliceDb.collection("conversations").doc(convId).update({
      sellerPhoneShared: true,
      sellerSharedPhone: "555-234-5678",
      lastMessage: "Shared phone number for meetup.",
      lastSenderId: ALICE_UID,
      updatedAt: pastDate(2000),
    })
  );

  // Second thread: Seller declines inquiry -> new messages are blocked
  await assertSucceeds(
    bobDb.collection("conversations").doc(convDeclineId).set({
      ...validInquiryCreate,
      listingId: "car_204",
    })
  );
  await assertSucceeds(
    aliceDb.collection("conversations").doc(convDeclineId).update({
      inquiryStatus: "declined",
      declineReason: "Pending sale with another local buyer",
      inquiryRespondedAt: pastDate(1500),
      lastMessage: "Declined inquiry: Pending sale with another local buyer",
      lastSenderId: ALICE_UID,
      updatedAt: pastDate(1500),
    })
  );
  await assertFails(
    bobDb.collection("conversations").doc(convDeclineId).collection("messages").doc("msg_after_decline").set({
      senderId: BOB_UID,
      senderName: "Bob B.",
      text: "Hello?",
      participantIds: [BOB_UID, ALICE_UID],
      createdAt: pastDate(500),
    })
  );
});

test("Seller reviews enforce 1-5 stars, no self-review, listing verification, and author-only edits", async () => {
  await testEnv.withSecurityRulesDisabled(async (context) => {
    await context.firestore().collection("listings").doc("car_303").set(validListingPayload(ALICE_UID));
  });

  const unauthDb = testEnv.unauthenticatedContext().firestore();
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const carolDb = testEnv.authenticatedContext(CAROL_UID).firestore();
  const ts = pastDate(5000);
  const reviewId = `car_303_${BOB_UID}`;

  // Bob creates a valid 5-star review for Alice's car listing
  await assertSucceeds(
    bobDb.collection("sellerReviews").doc(reviewId).set({
      sellerId: ALICE_UID,
      listingId: "car_303",
      listingTitle: "2023 Hyundai Ioniq 5 SEL AWD",
      reviewerId: BOB_UID,
      reviewerName: "Bob B.",
      rating: 5,
      comment: "Smooth test drive, exact car condition as described, transparent title handover.",
      transactionOutcome: "Purchased",
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Signed-in users can read scoped/bounded seller reviews; unbounded full-collection scraping & unauth are denied
  await assertSucceeds(carolDb.collection("sellerReviews").where("sellerId", "==", ALICE_UID).limit(10).get());
  await assertSucceeds(aliceDb.collection("sellerReviews").where("sellerId", "==", ALICE_UID).get());
  await assertFails(carolDb.collection("sellerReviews").get());
  await assertFails(unauthDb.collection("sellerReviews").get());

  // Bob can update his own review
  await assertSucceeds(
    bobDb.collection("sellerReviews").doc(reviewId).update({
      rating: 4,
      comment: "Great vehicle overall, minor delay at bank branch.",
      updatedAt: pastDate(1000),
    })
  );

  // Carol cannot update or delete Bob's review
  await assertFails(
    carolDb.collection("sellerReviews").doc(reviewId).update({
      rating: 1,
      updatedAt: pastDate(500),
    })
  );
  await assertFails(carolDb.collection("sellerReviews").doc(reviewId).delete());

  // Seller Alice cannot review herself
  await assertFails(
    aliceDb.collection("sellerReviews").doc(`car_303_${ALICE_UID}`).set({
      sellerId: ALICE_UID,
      listingId: "car_303",
      listingTitle: "2023 Hyundai Ioniq 5 SEL AWD",
      reviewerId: ALICE_UID,
      reviewerName: "Alice M.",
      rating: 5,
      comment: "Best seller ever!",
      transactionOutcome: "Purchased",
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Out-of-range rating (0 or 6) fails
  await assertFails(
    carolDb.collection("sellerReviews").doc(`car_303_${CAROL_UID}`).set({
      sellerId: ALICE_UID,
      listingId: "car_303",
      listingTitle: "2023 Hyundai Ioniq 5 SEL AWD",
      reviewerId: CAROL_UID,
      reviewerName: "Carol C.",
      rating: 6,
      comment: "Invalid rating count.",
      transactionOutcome: "Test Drive",
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Wrong doc ID or spoofed sellerId fails
  await assertFails(
    carolDb.collection("sellerReviews").doc("arbitrary_id").set({
      sellerId: ALICE_UID,
      listingId: "car_303",
      listingTitle: "2023 Hyundai Ioniq 5 SEL AWD",
      reviewerId: CAROL_UID,
      reviewerName: "Carol C.",
      rating: 5,
      comment: "Nice seller.",
      transactionOutcome: "Test Drive",
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Author can delete own review
  await assertSucceeds(bobDb.collection("sellerReviews").doc(reviewId).delete());
});

test("Live support messages enforce owner isolation, valid roles, and immutability", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const ts = pastDate(4000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("supportMessages").doc("sup_1").set({
      userId: ALICE_UID,
      role: "user",
      text: "How do I verify a 17-character VIN when listing my car?",
      topic: "VIN Lookup",
      createdAt: ts,
    })
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("supportMessages").doc("sup_2").set({
      userId: ALICE_UID,
      role: "support",
      text: "Enter the 17-character VIN in Sell Car and tap Lookup to auto-fill Year, Make, and Model.",
      createdAt: pastDate(2000),
    })
  );

  // Reject invalid role or empty text
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("supportMessages").doc("sup_bad_role").set({
      userId: ALICE_UID,
      role: "admin",
      text: "Invalid role",
      createdAt: ts,
    })
  );
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("supportMessages").doc("sup_empty").set({
      userId: ALICE_UID,
      role: "user",
      text: "",
      createdAt: ts,
    })
  );

  // Owner can list and delete; updates are forbidden
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("supportMessages").get()
  );
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("supportMessages").doc("sup_1").update({
      text: "Edited",
    })
  );

  // Other users cannot read, write, or delete Alice's support messages
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("supportMessages").get()
  );
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("supportMessages").doc("sup_3").set({
      userId: ALICE_UID,
      role: "user",
      text: "Spoofed message",
      createdAt: ts,
    })
  );
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("supportMessages").doc("sup_1").delete()
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("supportMessages").doc("sup_1").delete()
  );
});

test("Verified seller badges allow owner updates and public read for verified flags while rejecting unverified spoofing or PII fields", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const ts = pastDate(3000);

  // Alice can mark her own profile and active listing as verified
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      displayName: "Alice M.",
      city: "San Francisco, CA",
      preferredRadiusMiles: 25,
      notifyMessages: true,
      notifySavedSearches: true,
      verifiedSeller: true,
      verifiedAt: ts,
      createdAt: ts,
      updatedAt: ts,
    })
  );

  await assertSucceeds(
    aliceDb.collection("listings").doc("car_verified_1").set(
      validListingPayload(ALICE_UID, { sellerVerified: true })
    )
  );

  // Alice writes public VerifiedSellerStatus doc
  await assertSucceeds(
    aliceDb.collection("verifiedSellers").doc(ALICE_UID).set({
      sellerId: ALICE_UID,
      verified: true,
      verifiedAt: ts,
      updatedAt: ts,
    })
  );

  // Bob can query verifiedSellers where verified == true, and get Alice's status
  await assertSucceeds(
    bobDb.collection("verifiedSellers").where("verified", "==", true).get()
  );
  await assertSucceeds(
    bobDb.collection("verifiedSellers").doc(ALICE_UID).get()
  );

  // Unauthenticated reads fail; Bob cannot write Alice's badge or store DL photo PII
  await assertFails(
    unauthDb.collection("verifiedSellers").where("verified", "==", true).get()
  );
  await assertFails(
    bobDb.collection("verifiedSellers").doc(ALICE_UID).set({
      sellerId: ALICE_UID,
      verified: true,
      verifiedAt: ts,
      updatedAt: ts,
    })
  );
  await assertFails(
    bobDb.collection("verifiedSellers").doc(BOB_UID).set({
      sellerId: BOB_UID,
      verified: true,
      licensePhotoBase64: "forbidden_pii",
      verifiedAt: ts,
      updatedAt: ts,
    })
  );
});

test("Transit insurance passes enforce participant isolation, dual confirmation, and atomic listing sold transition", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const carolDb = testEnv.authenticatedContext(CAROL_UID).firestore();
  const ts = pastDate(5000);
  const futureExpiry = new Date(Date.now() + 72 * 3600 * 1000);
  const passId = `car_transit_1_${BOB_UID}`;

  await assertSucceeds(
    aliceDb.collection("listings").doc("car_transit_1").set(validListingPayload(ALICE_UID))
  );

  const validPassCreate = {
    listingId: "car_transit_1",
    listingTitle: "2023 Hyundai Ioniq 5 SEL AWD",
    listingPrice: 32900,
    listingYear: 2023,
    listingVin: "KM8KRDAF5PU123456",
    buyerId: BOB_UID,
    buyerName: "Bob Buyer",
    sellerId: ALICE_UID,
    sellerName: "Alice M.",
    participantIds: [BOB_UID, ALICE_UID],
    durationKey: "3D",
    coverageTier: "FULL",
    estimatedPremiumUsd: 129,
    deductibleUsd: 500,
    liabilityLimitLabel: "$100k / $300k + Collision & Comp",
    deliveryMethod: "IN_PERSON",
    handoffCity: "San Francisco, CA",
    handoffNotes: "Meet at Chase Bank parking lot at 2 PM",
    status: "pending_seller",
    buyerConfirmed: true,
    sellerConfirmed: false,
    createdAt: ts,
    updatedAt: ts,
  };

  // Buyer cannot skip directly to issued status on create
  await assertFails(
    bobDb.collection("transitPasses").doc(passId).set({
      ...validPassCreate,
      status: "issued",
      sellerConfirmed: true,
      certificateCode: "LLC-FAKE-12345",
      issuedAt: ts,
      expiresAt: futureExpiry,
    })
  );

  // Outsider or unauthenticated user cannot read or create pass
  await assertFails(unauthDb.collection("transitPasses").doc(passId).set(validPassCreate));
  await assertFails(carolDb.collection("transitPasses").doc(passId).set(validPassCreate));

  // Buyer creates pending_seller proposal
  await assertSucceeds(
    bobDb.collection("transitPasses").doc(passId).set(validPassCreate)
  );

  // Carol cannot read or list Alice/Bob's transit pass
  await assertFails(carolDb.collection("transitPasses").doc(passId).get());
  await assertFails(carolDb.collection("transitPasses").get());

  // Both participants can list with participantIds array-contains
  await assertSucceeds(
    aliceDb.collection("transitPasses").where("participantIds", "array-contains", ALICE_UID).get()
  );
  await assertSucceeds(
    bobDb.collection("transitPasses").where("participantIds", "array-contains", BOB_UID).get()
  );

  // Seller cannot mark issued without also marking the listing sold in the same batch
  await assertFails(
    aliceDb.collection("transitPasses").doc(passId).update({
      status: "issued",
      buyerConfirmed: true,
      sellerConfirmed: true,
      certificateCode: "LLC-CAR1-BOB-12345",
      issuedAt: pastDate(1000),
      expiresAt: futureExpiry,
      updatedAt: pastDate(1000),
    })
  );

  // Seller finalizes via atomic batch: issues certificate + marks listing sold
  const finalizeBatch = aliceDb.batch();
  finalizeBatch.update(aliceDb.collection("transitPasses").doc(passId), {
    status: "issued",
    buyerConfirmed: true,
    sellerConfirmed: true,
    certificateCode: "LLC-CAR1-BOB-12345",
    issuedAt: pastDate(1000),
    expiresAt: futureExpiry,
    updatedAt: pastDate(1000),
  });
  finalizeBatch.update(aliceDb.collection("listings").doc("car_transit_1"), {
    status: "sold",
    updatedAt: pastDate(1000),
  });
  await assertSucceeds(finalizeBatch.commit());

  // Once issued, terminal lock prevents further edits to the transit pass
  await assertFails(
    aliceDb.collection("transitPasses").doc(passId).update({
      status: "cancelled",
      buyerConfirmed: false,
      sellerConfirmed: false,
      updatedAt: pastDate(500),
    })
  );

  // Test seller-proposes -> buyer-confirms atomic batch path as well
  const car2Id = "car_transit_2";
  const pass2Id = `${car2Id}_${BOB_UID}`;
  await assertSucceeds(
    aliceDb.collection("listings").doc(car2Id).set(validListingPayload(ALICE_UID))
  );
  await assertSucceeds(
    aliceDb.collection("transitPasses").doc(pass2Id).set({
      ...validPassCreate,
      listingId: car2Id,
      status: "pending_buyer",
      buyerConfirmed: false,
      sellerConfirmed: true,
    })
  );
  const buyerFinalizeBatch = bobDb.batch();
  buyerFinalizeBatch.update(bobDb.collection("transitPasses").doc(pass2Id), {
    status: "issued",
    buyerConfirmed: true,
    sellerConfirmed: true,
    certificateCode: "LLC-CAR2-BOB-99999",
    issuedAt: pastDate(500),
    expiresAt: futureExpiry,
    updatedAt: pastDate(500),
  });
  buyerFinalizeBatch.update(bobDb.collection("listings").doc(car2Id), {
    status: "sold",
    updatedAt: pastDate(500),
  });
  await assertSucceeds(buyerFinalizeBatch.commit());
});

test("Dual-party sale confirmations enforce participant isolation, single-party create, atomic sold batch, cancellation, and terminal lock", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const carolDb = testEnv.authenticatedContext(CAROL_UID).firestore();
  const ts = pastDate(5000);
  const sale1Id = `car_sale_1_${BOB_UID}`;

  await assertSucceeds(
    aliceDb.collection("listings").doc("car_sale_1").set(validListingPayload(ALICE_UID))
  );

  const validBuyerConfirmCreate = {
    listingId: "car_sale_1",
    listingTitle: "2023 Hyundai Ioniq 5 SEL AWD",
    listingMake: "Hyundai",
    listingModel: "Ioniq 5",
    listingYear: 2023,
    listingMileage: 18400,
    listingVin: "KM8KRDAF5PU123456",
    agreedPriceUsd: 32500,
    paymentMethod: "Cashier's Check",
    buyerId: BOB_UID,
    buyerName: "Bob Buyer",
    sellerId: ALICE_UID,
    sellerName: "Alice M.",
    participantIds: [BOB_UID, ALICE_UID],
    status: "pending_seller",
    buyerConfirmed: true,
    sellerConfirmed: false,
    buyerConfirmedAt: ts,
    createdAt: ts,
    updatedAt: ts,
  };

  // Buyer cannot skip directly to completed on create
  await assertFails(
    bobDb.collection("saleConfirmations").doc(sale1Id).set({
      ...validBuyerConfirmCreate,
      status: "completed",
      sellerConfirmed: true,
      sellerConfirmedAt: ts,
      finalizedAt: ts,
      certificateCode: "LLC-SALE-FAKE-12345",
    })
  );

  // Unauthenticated or non-participant outsider cannot read or create
  await assertFails(unauthDb.collection("saleConfirmations").doc(sale1Id).set(validBuyerConfirmCreate));
  await assertFails(carolDb.collection("saleConfirmations").doc(sale1Id).set(validBuyerConfirmCreate));

  // Buyer initiates sale confirmation (pending_seller)
  await assertSucceeds(
    bobDb.collection("saleConfirmations").doc(sale1Id).set(validBuyerConfirmCreate)
  );

  // Outsider Carol cannot read or list
  await assertFails(carolDb.collection("saleConfirmations").doc(sale1Id).get());
  await assertFails(carolDb.collection("saleConfirmations").get());

  // Buyer and seller can list their own confirmations with array-contains
  await assertSucceeds(
    aliceDb.collection("saleConfirmations").where("participantIds", "array-contains", ALICE_UID).get()
  );
  await assertSucceeds(
    bobDb.collection("saleConfirmations").where("participantIds", "array-contains", BOB_UID).get()
  );

  // Seller cannot complete without atomically marking listing sold in the same batch
  await assertFails(
    aliceDb.collection("saleConfirmations").doc(sale1Id).update({
      status: "completed",
      buyerConfirmed: true,
      sellerConfirmed: true,
      certificateCode: "LLC-SALE-CAR1-BOB-12345",
      sellerConfirmedAt: pastDate(1000),
      finalizedAt: pastDate(1000),
      updatedAt: pastDate(1000),
    })
  );

  // Buyer cannot self-complete a pending_seller confirmation
  const badSelfBatch = bobDb.batch();
  badSelfBatch.update(bobDb.collection("saleConfirmations").doc(sale1Id), {
    status: "completed",
    buyerConfirmed: true,
    sellerConfirmed: true,
    certificateCode: "LLC-SALE-CAR1-BOB-12345",
    sellerConfirmedAt: pastDate(1000),
    finalizedAt: pastDate(1000),
    updatedAt: pastDate(1000),
  });
  badSelfBatch.update(bobDb.collection("listings").doc("car_sale_1"), {
    status: "sold",
    updatedAt: pastDate(1000),
  });
  await assertFails(badSelfBatch.commit());

  // Seller confirms via atomic batch: issues Digital Sale Certificate + marks listing sold
  const sellerFinalizeBatch = aliceDb.batch();
  sellerFinalizeBatch.update(aliceDb.collection("saleConfirmations").doc(sale1Id), {
    status: "completed",
    buyerConfirmed: true,
    sellerConfirmed: true,
    certificateCode: "LLC-SALE-CAR1-BOB-12345",
    sellerConfirmedAt: pastDate(1000),
    finalizedAt: pastDate(1000),
    updatedAt: pastDate(1000),
  });
  sellerFinalizeBatch.update(aliceDb.collection("listings").doc("car_sale_1"), {
    status: "sold",
    updatedAt: pastDate(1000),
  });
  await assertSucceeds(sellerFinalizeBatch.commit());

  // Terminal lock prevents modifying or cancelling once completed
  await assertFails(
    aliceDb.collection("saleConfirmations").doc(sale1Id).update({
      status: "cancelled",
      buyerConfirmed: false,
      sellerConfirmed: false,
      buyerConfirmedAt: null,
      sellerConfirmedAt: null,
      finalizedAt: null,
      certificateCode: null,
      updatedAt: pastDate(500),
    })
  );

  // Seller-initiates -> cancel -> re-confirm -> buyer-confirms atomic batch path
  const car2Id = "car_sale_2";
  const sale2Id = `${car2Id}_${BOB_UID}`;
  await assertSucceeds(
    aliceDb.collection("listings").doc(car2Id).set(validListingPayload(ALICE_UID))
  );
  await assertSucceeds(
    aliceDb.collection("saleConfirmations").doc(sale2Id).set({
      ...validBuyerConfirmCreate,
      listingId: car2Id,
      status: "pending_buyer",
      buyerConfirmed: false,
      sellerConfirmed: true,
      buyerConfirmedAt: null,
      sellerConfirmedAt: ts,
    })
  );

  // Seller withdraws pending confirmation
  await assertSucceeds(
    aliceDb.collection("saleConfirmations").doc(sale2Id).update({
      status: "cancelled",
      buyerConfirmed: false,
      sellerConfirmed: false,
      buyerConfirmedAt: null,
      sellerConfirmedAt: null,
      finalizedAt: null,
      certificateCode: null,
      updatedAt: pastDate(2000),
    })
  );

  // Seller re-confirms from cancelled with updated agreed price
  await assertSucceeds(
    aliceDb.collection("saleConfirmations").doc(sale2Id).update({
      agreedPriceUsd: 31900,
      paymentMethod: "Cash",
      status: "pending_buyer",
      buyerConfirmed: false,
      sellerConfirmed: true,
      sellerConfirmedAt: pastDate(1500),
      buyerConfirmedAt: null,
      finalizedAt: null,
      certificateCode: null,
      updatedAt: pastDate(1500),
    })
  );

  // Buyer confirms via atomic batch -> generates certificate + marks car2 sold
  const buyerFinalizeBatch = bobDb.batch();
  buyerFinalizeBatch.update(bobDb.collection("saleConfirmations").doc(sale2Id), {
    status: "completed",
    buyerConfirmed: true,
    sellerConfirmed: true,
    certificateCode: "LLC-SALE-CAR2-BOB-54321",
    buyerConfirmedAt: pastDate(500),
    finalizedAt: pastDate(500),
    updatedAt: pastDate(500),
  });
  buyerFinalizeBatch.update(bobDb.collection("listings").doc(car2Id), {
    status: "sold",
    updatedAt: pastDate(500),
  });
  await assertSucceeds(buyerFinalizeBatch.commit());

  // Buyer Bob (participant in saleConfirmation) can still get the sold listing detail; outsider Carol cannot
  await assertSucceeds(bobDb.collection("listings").doc("car_sale_1").get());
  await assertSucceeds(bobDb.collection("listings").doc(car2Id).get());
  await assertFails(carolDb.collection("listings").doc("car_sale_1").get());
  await assertFails(carolDb.collection("listings").doc(car2Id).get());
});

test("Sold listings remain readable via get only by seller or participating buyers, never unrelated users", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const carolDb = testEnv.authenticatedContext(CAROL_UID).firestore();
  const ts = pastDate(5000);
  const carId = "car_sold_get_1";
  const convId = `${carId}_${BOB_UID}`;

  await assertSucceeds(
    aliceDb.collection("listings").doc(carId).set(validListingPayload(ALICE_UID))
  );
  await assertSucceeds(
    bobDb.collection("conversations").doc(convId).set({
      listingId: carId,
      listingTitle: "2023 Hyundai Ioniq 5 SEL AWD",
      listingPrice: 32900,
      listingImageKey: "suv",
      buyerId: BOB_UID,
      buyerName: "Bob B.",
      sellerId: ALICE_UID,
      sellerName: "Alice M.",
      participantIds: [BOB_UID, ALICE_UID],
      lastMessage: "Interested in seeing this vehicle",
      lastSenderId: BOB_UID,
      createdAt: ts,
      updatedAt: ts,
    })
  );
  await assertSucceeds(
    aliceDb.collection("listings").doc(carId).update({
      status: "sold",
      updatedAt: pastDate(1000),
    })
  );

  // Seller Alice and participating buyer Bob can get sold listing
  await assertSucceeds(aliceDb.collection("listings").doc(carId).get());
  await assertSucceeds(bobDb.collection("listings").doc(carId).get());

  // Unrelated outsider Carol cannot get the sold listing
  await assertFails(carolDb.collection("listings").doc(carId).get());
});

test("Digital Insurance Certificate chat messages match codec bounds and respect declined lock", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const carolDb = testEnv.authenticatedContext(CAROL_UID).firestore();
  const ts = pastDate(5000);
  const carId = "car_cert_1";
  const convId = `${carId}_${BOB_UID}`;

  await assertSucceeds(
    aliceDb.collection("listings").doc(carId).set(validListingPayload(ALICE_UID))
  );
  await assertSucceeds(
    bobDb.collection("conversations").doc(convId).set({
      listingId: carId,
      listingTitle: "2023 Hyundai Ioniq 5 SEL AWD",
      listingPrice: 32900,
      listingImageKey: "suv",
      buyerId: BOB_UID,
      buyerName: "Bob B.",
      sellerId: ALICE_UID,
      sellerName: "Alice M.",
      participantIds: [BOB_UID, ALICE_UID],
      lastMessage: "Confirmed vehicle sale",
      lastSenderId: BOB_UID,
      createdAt: ts,
      updatedAt: ts,
    })
  );

  const certMessage = [
    "Digital Insurance Certificate · LLC-SALE-CARC-BOB-12345",
    "Vehicle: 2023 Hyundai Ioniq 5 SEL AWD",
    "VIN: KM8KRDAF5PU123456",
    "Coverage: 3 Days | Full Protection | $129 | Deductible $500",
    "Limits: $100k / $300k + Collision & Comp",
    "Parties: Buyer Bob Buyer | Seller Alice M.",
    "Delivery: In-Person Drive-Home Handoff | San Francisco, CA",
    "Term: Dec 14, 2026 2:00 PM | Dec 17, 2026 2:00 PM",
    "Status: Dual-Party Confirmed",
  ].join("\n");

  // Posting InsuranceSummaryDocumentCodec formatted message + updating conversation lastMessage succeeds
  const certBatch = bobDb.batch();
  certBatch.set(bobDb.collection("conversations").doc(convId).collection("messages").doc("msg_cert_1"), {
    senderId: BOB_UID,
    senderName: "Bob Buyer",
    text: certMessage,
    participantIds: [BOB_UID, ALICE_UID],
    createdAt: pastDate(1000),
  });
  certBatch.update(bobDb.collection("conversations").doc(convId), {
    lastMessage: certMessage.slice(0, 500),
    lastSenderId: BOB_UID,
    updatedAt: pastDate(1000),
  });
  await assertSucceeds(certBatch.commit());

  // Exceeding 1000-char limit or spoofing senderId fails
  await assertFails(
    bobDb.collection("conversations").doc(convId).collection("messages").doc("msg_too_long").set({
      senderId: BOB_UID,
      senderName: "Bob Buyer",
      text: "x".repeat(1001),
      participantIds: [BOB_UID, ALICE_UID],
      createdAt: pastDate(500),
    })
  );
  await assertFails(
    bobDb.collection("conversations").doc(convId).collection("messages").doc("msg_spoof").set({
      senderId: ALICE_UID,
      senderName: "Alice M.",
      text: certMessage,
      participantIds: [BOB_UID, ALICE_UID],
      createdAt: pastDate(500),
    })
  );
  await assertFails(
    carolDb.collection("conversations").doc(convId).collection("messages").doc("msg_outsider").set({
      senderId: CAROL_UID,
      senderName: "Carol C.",
      text: certMessage,
      participantIds: [BOB_UID, ALICE_UID],
      createdAt: pastDate(500),
    })
  );
});

test("WebRTC videoCalls and ICE candidates enforce participant isolation, role locks, and terminal state", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const carolDb = testEnv.authenticatedContext(CAROL_UID).firestore();
  const ts = pastDate(5000);
  const carId = "car_call_1";
  const callId = `${carId}_${BOB_UID}_1700000000`;

  await assertSucceeds(
    aliceDb.collection("listings").doc(carId).set(validListingPayload(ALICE_UID))
  );

  const validCallPayload = {
    listingId: carId,
    listingTitle: "2023 Hyundai Ioniq 5 SEL AWD",
    listingPrice: 32900,
    callerId: BOB_UID,
    callerName: "Bob Buyer",
    calleeId: ALICE_UID,
    calleeName: "Alice M.",
    participantIds: [BOB_UID, ALICE_UID],
    status: "ringing",
    createdAt: ts,
    updatedAt: ts,
  };

  // Unauthenticated, outsider, or callerId mismatch create fails
  await assertFails(unauthDb.collection("videoCalls").doc(callId).set(validCallPayload));
  await assertFails(carolDb.collection("videoCalls").doc(callId).set(validCallPayload));
  await assertFails(
    bobDb.collection("videoCalls").doc(callId).set({
      ...validCallPayload,
      status: "connected",
    })
  );

  // Bob initiates ringing call to seller Alice
  await assertSucceeds(bobDb.collection("videoCalls").doc(callId).set(validCallPayload));

  // Participant-filtered list succeeds; unfiltered list and outsider reads fail
  await assertSucceeds(
    aliceDb.collection("videoCalls").where("participantIds", "array-contains", ALICE_UID).get()
  );
  await assertSucceeds(bobDb.collection("videoCalls").doc(callId).get());
  await assertFails(carolDb.collection("videoCalls").doc(callId).get());
  await assertFails(aliceDb.collection("videoCalls").get());

  // Only caller (Bob) can publish offerSdp; callee (Alice) cannot overwrite offerSdp
  await assertFails(
    aliceDb.collection("videoCalls").doc(callId).update({
      offerSdp: "v=0\r\no=- 1 2 IN IP4 127.0.0.1\r\n",
      offerType: "offer",
      updatedAt: pastDate(3000),
    })
  );
  await assertSucceeds(
    bobDb.collection("videoCalls").doc(callId).update({
      offerSdp: "v=0\r\no=- 1 2 IN IP4 127.0.0.1\r\n",
      offerType: "offer",
      updatedAt: pastDate(3000),
    })
  );

  // Only callee (Alice) can publish answerSdp + transition to connected
  await assertFails(
    bobDb.collection("videoCalls").doc(callId).update({
      answerSdp: "v=0\r\no=- 9 2 IN IP4 127.0.0.1\r\n",
      answerType: "answer",
      status: "connected",
      updatedAt: pastDate(2500),
    })
  );
  await assertSucceeds(
    aliceDb.collection("videoCalls").doc(callId).update({
      answerSdp: "v=0\r\no=- 9 2 IN IP4 127.0.0.1\r\n",
      answerType: "answer",
      status: "connected",
      updatedAt: pastDate(2500),
    })
  );

  // Cannot revert connected call back to ringing
  await assertFails(
    bobDb.collection("videoCalls").doc(callId).update({
      status: "ringing",
      updatedAt: pastDate(2000),
    })
  );

  // Caller and callee ICE candidate subcollections enforce participantIds query & sender identity
  await assertSucceeds(
    bobDb.collection("videoCalls").doc(callId).collection("callerCandidates").doc("cand_caller_1").set({
      senderId: BOB_UID,
      sdpMid: "0",
      sdpMLineIndex: 0,
      candidate: "candidate:1 1 UDP 2122252543 192.168.1.2 50000 typ host",
      participantIds: [BOB_UID, ALICE_UID],
      createdAt: pastDate(2000),
    })
  );
  await assertSucceeds(
    aliceDb.collection("videoCalls").doc(callId).collection("calleeCandidates").doc("cand_callee_1").set({
      senderId: ALICE_UID,
      sdpMid: "0",
      sdpMLineIndex: 0,
      candidate: "candidate:2 1 UDP 2122252543 192.168.1.3 50001 typ host",
      participantIds: [BOB_UID, ALICE_UID],
      createdAt: pastDate(1800),
    })
  );

  // Filtered candidate queries succeed; unfiltered queries and outsider access fail
  await assertSucceeds(
    aliceDb.collection("videoCalls").doc(callId).collection("callerCandidates")
      .where("participantIds", "array-contains", ALICE_UID).get()
  );
  await assertSucceeds(
    bobDb.collection("videoCalls").doc(callId).collection("calleeCandidates")
      .where("participantIds", "array-contains", BOB_UID).get()
  );
  await assertFails(
    aliceDb.collection("videoCalls").doc(callId).collection("callerCandidates").get()
  );
  await assertFails(
    carolDb.collection("videoCalls").doc(callId).collection("callerCandidates").doc("cand_caller_1").get()
  );
  await assertFails(
    carolDb.collection("videoCalls").doc(callId).collection("callerCandidates")
      .where("participantIds", "array-contains", ALICE_UID).get()
  );
  await assertFails(
    carolDb.collection("videoCalls").doc(callId).collection("calleeCandidates").add({
      senderId: CAROL_UID,
      sdpMid: "0",
      sdpMLineIndex: 0,
      candidate: "candidate:3 1 UDP 2122252543 10.0.0.1 50002 typ host",
      participantIds: [BOB_UID, ALICE_UID],
      createdAt: pastDate(1500),
    })
  );

  // Participant ends call -> terminal lock prevents further updates
  await assertSucceeds(
    bobDb.collection("videoCalls").doc(callId).update({
      status: "ended",
      updatedAt: pastDate(1000),
    })
  );
  await assertFails(
    aliceDb.collection("videoCalls").doc(callId).update({
      status: "connected",
      updatedAt: pastDate(500),
    })
  );
});

test("Transit pass cancel-and-revise and listing sellerVerified batch backfill succeed", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const ts = pastDate(5000);
  const carId = "car_revise_1";
  const passId = `${carId}_${BOB_UID}`;

  await assertSucceeds(
    aliceDb.collection("listings").doc(carId).set(validListingPayload(ALICE_UID))
  );

  // Alice backfills sellerVerified onto active listing
  await assertSucceeds(
    aliceDb.collection("listings").doc(carId).update({
      sellerVerified: true,
      updatedAt: pastDate(4000),
    })
  );

  // Bob proposes transit pass -> cancels -> revises terms
  await assertSucceeds(
    bobDb.collection("transitPasses").doc(passId).set({
      listingId: carId,
      listingTitle: "2023 Hyundai Ioniq 5 SEL AWD",
      listingPrice: 32900,
      listingYear: 2023,
      buyerId: BOB_UID,
      buyerName: "Bob Buyer",
      sellerId: ALICE_UID,
      sellerName: "Alice M.",
      participantIds: [BOB_UID, ALICE_UID],
      durationKey: "24H",
      coverageTier: "BASIC",
      estimatedPremiumUsd: 34,
      deductibleUsd: 0,
      liabilityLimitLabel: "$30k / $60k / $25k Liability + 50-mi Tow",
      deliveryMethod: "IN_PERSON",
      handoffCity: "Oakland, CA",
      status: "pending_seller",
      buyerConfirmed: true,
      sellerConfirmed: false,
      createdAt: ts,
      updatedAt: ts,
    })
  );

  await assertSucceeds(
    bobDb.collection("transitPasses").doc(passId).update({
      status: "cancelled",
      buyerConfirmed: false,
      sellerConfirmed: false,
      updatedAt: pastDate(2000),
    })
  );

  await assertSucceeds(
    aliceDb.collection("transitPasses").doc(passId).update({
      durationKey: "7D",
      coverageTier: "FULL",
      estimatedPremiumUsd: 215,
      deductibleUsd: 500,
      liabilityLimitLabel: "$100k / $300k + Collision & Comp",
      deliveryMethod: "CARRIER_TRANSPORT",
      handoffCity: "San Jose, CA",
      handoffNotes: "Insured enclosed carrier pickup",
      status: "pending_buyer",
      buyerConfirmed: false,
      sellerConfirmed: true,
      updatedAt: pastDate(1000),
    })
  );
});

test("Listing service records allow seller writes, shopper reads, and confirmed buyer post-sale reads", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const carolDb = testEnv.authenticatedContext(CAROL_UID).firestore();
  const ts = pastDate(8000);
  const carId = "car_maint_1";
  const recId = "rec_oil_1";

  await assertSucceeds(
    aliceDb.collection("listings").doc(carId).set(
      validListingPayload(ALICE_UID, {
        gigWorkEligible: true,
        gigPlatforms: ["Rideshare", "Food Delivery"],
        allowRentToOwnZeroDown: true,
      })
    )
  );

  const validServicePayload = {
    listingId: carId,
    sellerId: ALICE_UID,
    category: "Oil & Filter",
    title: "Full Synthetic 0W-20 Oil & Filter",
    serviceDateEpochMs: Date.now() - 86400000 * 30,
    mileageAtService: 13800,
    providerName: "Bay Area Auto Care",
    costUsd: 89,
    notes: "Replaced cabin filter and topped off washer fluid.",
    receiptPhotoBase64: "dGVzdF9yZWNlaXB0X2Jhc2U2NA==",
    createdAt: ts,
    updatedAt: ts,
  };

  // Unauthenticated & non-seller cannot create service records
  await assertFails(
    unauthDb.collection("listings").doc(carId).collection("serviceRecords").doc(recId).set(validServicePayload)
  );
  await assertFails(
    bobDb.collection("listings").doc(carId).collection("serviceRecords").doc(recId).set({
      ...validServicePayload,
      sellerId: BOB_UID,
    })
  );

  // Seller creates valid service record
  await assertSucceeds(
    aliceDb.collection("listings").doc(carId).collection("serviceRecords").doc(recId).set(validServicePayload)
  );

  // Shoppers can read active listing service records
  await assertSucceeds(
    bobDb.collection("listings").doc(carId).collection("serviceRecords").get()
  );

  // Bob cannot update or delete Alice's service record
  await assertFails(
    bobDb.collection("listings").doc(carId).collection("serviceRecords").doc(recId).update({
      title: "Tampered",
      updatedAt: pastDate(1000),
    })
  );
  await assertFails(
    bobDb.collection("listings").doc(carId).collection("serviceRecords").doc(recId).delete()
  );

  // Seller can update mutable service fields
  await assertSucceeds(
    aliceDb.collection("listings").doc(carId).collection("serviceRecords").doc(recId).update({
      mileageAtService: 13900,
      costUsd: 95,
      updatedAt: pastDate(2000),
    })
  );

  // Once Bob completes sale confirmation and listing becomes sold:
  const saleId = `${carId}_${BOB_UID}`;
  const saleTs = pastDate(3000);
  await assertSucceeds(
    bobDb.collection("saleConfirmations").doc(saleId).set({
      listingId: carId,
      listingTitle: "2023 Hyundai Ioniq 5 SEL AWD",
      listingMake: "Hyundai",
      listingModel: "Ioniq 5",
      listingYear: 2023,
      listingMileage: 14200,
      agreedPriceUsd: 32500,
      paymentMethod: "Cashier's Check",
      buyerId: BOB_UID,
      buyerName: "Bob Buyer",
      sellerId: ALICE_UID,
      sellerName: "Alice M.",
      participantIds: [BOB_UID, ALICE_UID],
      status: "pending_seller",
      buyerConfirmed: true,
      sellerConfirmed: false,
      buyerConfirmedAt: saleTs,
      createdAt: saleTs,
      updatedAt: saleTs,
    })
  );
  await assertSucceeds(
    aliceDb.collection("listings").doc(carId).update({
      status: "sold",
      updatedAt: pastDate(1500),
    })
  );

  // Confirmed buyer Bob can still read service records; unrelated outsider Carol cannot
  await assertSucceeds(
    bobDb.collection("listings").doc(carId).collection("serviceRecords").get()
  );
  await assertFails(
    carolDb.collection("listings").doc(carId).collection("serviceRecords").get()
  );
});

test("Buyer My Garage vehicles, maintenance milestones, and completion logs enforce strict owner isolation", async () => {
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const ts = pastDate(5000);
  const carId = "car_garage_1";
  const milestoneId = "ms_tires_1";
  const logId = "log_tires_1";

  const garagePayload = {
    userId: BOB_UID,
    listingId: carId,
    vehicleTitle: "2023 Hyundai Ioniq 5 SEL AWD",
    make: "Hyundai",
    model: "Ioniq 5",
    year: 2023,
    fuelType: "Electric",
    vin: "KM8KRDAF5PU123456",
    purchasePriceUsd: 32500,
    purchaseMileage: 14200,
    currentMileage: 14200,
    lastOdometerUpdateEpochMs: Date.now() - 10000,
    imageKey: "suv",
    createdAt: ts,
    updatedAt: ts,
  };

  await assertSucceeds(
    bobDb.collection("users").doc(BOB_UID).collection("garageVehicles").doc(carId).set(garagePayload)
  );
  await assertFails(
    aliceDb.collection("users").doc(BOB_UID).collection("garageVehicles").doc(carId).get()
  );
  await assertFails(
    aliceDb.collection("users").doc(BOB_UID).collection("garageVehicles").doc(carId).update({
      currentMileage: 99999,
      updatedAt: pastDate(1000),
    })
  );

  // Bob updates odometer
  await assertSucceeds(
    bobDb.collection("users").doc(BOB_UID).collection("garageVehicles").doc(carId).update({
      currentMileage: 15800,
      lastOdometerUpdateEpochMs: Date.now() - 1000,
      updatedAt: pastDate(1000),
    })
  );

  // Milestone create & update (including optional nextDueMileage)
  const milestonePayload = {
    userId: BOB_UID,
    listingId: carId,
    category: "Tires & Alignment",
    title: "Tire Rotation & Tread Check",
    intervalMiles: 7500,
    intervalMonths: 6,
    lastServiceMileage: 10000,
    nextDueMileage: 17500,
    lastServiceEpochMs: Date.now() - 86400000 * 60,
    nextDueEpochMs: Date.now() + 86400000 * 120,
    customReminder: false,
    completedCount: 0,
    notes: "Rotate front to back",
    createdAt: ts,
    updatedAt: ts,
  };

  await assertSucceeds(
    bobDb.collection("users").doc(BOB_UID).collection("maintenanceMilestones").doc(milestoneId).set(milestonePayload)
  );
  await assertFails(
    aliceDb.collection("users").doc(BOB_UID).collection("maintenanceMilestones").get()
  );

  // Reject invalid milestone with both intervals == 0
  await assertFails(
    bobDb.collection("users").doc(BOB_UID).collection("maintenanceMilestones").doc("ms_invalid").set({
      ...milestonePayload,
      intervalMiles: 0,
      intervalMonths: 0,
    })
  );

  // Complete milestone + append maintenance log
  await assertSucceeds(
    bobDb.collection("users").doc(BOB_UID).collection("maintenanceMilestones").doc(milestoneId).update({
      lastServiceMileage: 15800,
      nextDueMileage: 23300,
      lastServiceEpochMs: Date.now() - 2000,
      nextDueEpochMs: Date.now() + 86400000 * 180,
      completedCount: 1,
      updatedAt: pastDate(500),
    })
  );

  await assertSucceeds(
    bobDb.collection("users").doc(BOB_UID).collection("maintenanceLogs").doc(logId).set({
      userId: BOB_UID,
      listingId: carId,
      milestoneId,
      category: "Tires & Alignment",
      title: "Tire Rotation & Tread Check",
      mileageAtService: 15800,
      serviceDateEpochMs: Date.now() - 2000,
      providerName: "Discount Tire",
      costUsd: 45,
      notes: "All 4 tires rotated & balanced.",
      createdAt: pastDate(500),
    })
  );
  await assertFails(
    aliceDb.collection("users").doc(BOB_UID).collection("maintenanceLogs").get()
  );
});

test("Seller first-time MSO title preps and listing readiness badge enforce strict ownership & schema validation", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const ts = pastDate(5000);
  const prepId = "prep_mso_1";
  const carId = "car_mso_1";

  const prepPayload = {
    prepId,
    sellerId: ALICE_UID,
    vehicleTitle: "2025 Rivian R2 Launch Edition",
    vin: "7PDSGABA8SN123456",
    msoNumberHint: "992140",
    stateCode: "CA",
    countyName: "San Francisco County",
    cityName: "San Francisco",
    completedItemIds: ["mso_original_chain", "vin_fmvss_safety_label"],
    itemNotes: {
      mso_original_chain: "Factory MSO signed and notarized",
      vin_fmvss_safety_label: "CHP VIN inspection REG 31 scheduled",
    },
    readinessStatus: "IN_PROGRESS",
    verifiedCount: 2,
    totalCount: 7,
    createdAt: ts,
    updatedAt: ts,
  };

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("sellerTitlePreps").doc(prepId).set(prepPayload)
  );

  // Cross-user read/write denied
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("sellerTitlePreps").doc(prepId).get()
  );
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("sellerTitlePreps").doc(prepId).update({
      readinessStatus: "VERIFIED_READY",
      updatedAt: pastDate(1000),
    })
  );

  // Reject mismatched prepId, invalid stateCode, or verifiedCount > totalCount
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("sellerTitlePreps").doc("prep_mismatch").set({
      ...prepPayload,
      prepId: "wrong_id",
    })
  );
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("sellerTitlePreps").doc("prep_bad_state").set({
      ...prepPayload,
      prepId: "prep_bad_state",
      stateCode: "ZZ",
    })
  );
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("sellerTitlePreps").doc("prep_bad_count").set({
      ...prepPayload,
      prepId: "prep_bad_count",
      verifiedCount: 9,
      totalCount: 7,
    })
  );

  // Valid non-pilot states (FL, IL, PA) succeed
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("sellerTitlePreps").doc("prep_fl").set({
      ...prepPayload,
      prepId: "prep_fl",
      stateCode: "FL",
      countyName: "Miami-Dade County",
      cityName: "Miami",
    })
  );
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("sellerTitlePreps").doc("prep_pa").set({
      ...prepPayload,
      prepId: "prep_pa",
      stateCode: "PA",
      countyName: "Allegheny County",
      cityName: "Pittsburgh",
    })
  );

  // Publish MSO listing with readiness badge fields
  await assertSucceeds(
    aliceDb.collection("listings").doc(carId).set(
      validListingPayload(ALICE_UID, {
        firstTimeMsoTitle: true,
        titlePrepStatus: "IN_PROGRESS",
        titlePrepVerifiedCount: 2,
        titlePrepTotalCount: 7,
        titlePrepJurisdiction: "San Francisco · San Francisco County · CA",
      })
    )
  );

  // Seller updates prep to VERIFIED_READY and links listingId + syncs listing badge
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("sellerTitlePreps").doc(prepId).update({
      listingId: carId,
      completedItemIds: [
        "mso_original_chain",
        "vin_fmvss_safety_label",
        "federal_odometer_bill_of_sale",
        "state_initial_title_filing",
        "state_insurance_binder",
        "county_inspection_and_tax",
        "city_municipal_guidelines",
      ],
      readinessStatus: "VERIFIED_READY",
      verifiedCount: 7,
      updatedAt: pastDate(1000),
    })
  );
  await assertSucceeds(
    aliceDb.collection("listings").doc(carId).update({
      firstTimeMsoTitle: true,
      titlePrepStatus: "VERIFIED_READY",
      titlePrepVerifiedCount: 7,
      titlePrepTotalCount: 7,
      titlePrepJurisdiction: "San Francisco · San Francisco County · CA",
      updatedAt: pastDate(1000),
    })
  );

  // Non-owner cannot tamper with listing readiness badge
  await assertFails(
    bobDb.collection("listings").doc(carId).update({
      titlePrepStatus: "DRAFT",
      updatedAt: pastDate(500),
    })
  );
});

test("Out-of-state and imported vehicle transfer preps enforce strict ownership and schema validation", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const ts = pastDate(4000);
  const prepId = "prep_outstate_1";

  const validPrepPayload = {
    userId: ALICE_UID,
    vehicleTitle: "2022 BMW M3 (TX Out-of-State)",
    vin: "1HGCR2F83HA012345",
    transferType: "OUT_OF_STATE",
    sourceStateOrCountry: "TX",
    stateCode: "CA",
    countyName: "San Francisco County",
    cityName: "San Francisco",
    completedItemIds: ["outstate_title_surrender", "vin_verification_sal"],
    verificationNote: "Out of state title and smog check ready",
    vinInspected: true,
    emissionsOrEpaCleared: true,
    readinessStatus: "IN_PROGRESS",
    verifiedCount: 2,
    totalCount: 5,
    createdAt: ts,
    updatedAt: ts,
  };

  // Bob cannot create or read Alice's out-of-state prep
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("outStateImportPreps").doc(prepId).set(validPrepPayload));
  
  // Alice successfully creates her out-of-state prep
  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).collection("outStateImportPreps").doc(prepId).set(validPrepPayload));
  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).collection("outStateImportPreps").doc(prepId).get());

  // Imported vehicle prep validation
  const importPrepId = "prep_import_1";
  const validImportPayload = {
    userId: ALICE_UID,
    vehicleTitle: "1999 Nissan Skyline GT-R (JDM Import)",
    vin: "1J4G258W7XY123456",
    transferType: "IMPORTED",
    sourceStateOrCountry: "Japan (JDM)",
    stateCode: "CA",
    countyName: "Los Angeles County",
    cityName: "Los Angeles",
    completedItemIds: ["epa_3520_1", "dot_hs_7", "customs_release_7501"],
    verificationNote: "EPA & DOT customs clearance documents submitted",
    vinInspected: true,
    emissionsOrEpaCleared: true,
    readinessStatus: "VERIFIED_READY",
    verifiedCount: 5,
    totalCount: 5,
    createdAt: ts,
    updatedAt: ts,
  };

  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).collection("outStateImportPreps").doc(importPrepId).set(validImportPayload));

  // Immutable createdAt must be preserved on update
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("outStateImportPreps").doc(prepId).update({
      createdAt: pastDate(1000),
      updatedAt: pastDate(500),
    })
  );
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("outStateImportPreps").doc(prepId).update({
      readinessStatus: "VERIFIED_READY",
      verifiedCount: 5,
      updatedAt: pastDate(500),
    })
  );
});

test("Firestore optimizations: deterministic missing-doc get, bounded ordered queries, and atomic seller rating batches", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const carolDb = testEnv.authenticatedContext(CAROL_UID).firestore();
  const ts = pastDate(8000);
  const carId = "car_opt_1";

  // 1. Setup active listing
  await assertSucceeds(
    aliceDb.collection("listings").doc(carId).set(validListingPayload(ALICE_UID))
  );

  // 2. Deterministic missing-doc get works for participant buyerId suffix, denied for outsider
  await assertSucceeds(bobDb.collection("conversations").doc(`${carId}_${BOB_UID}`).get());
  await assertSucceeds(bobDb.collection("transitPasses").doc(`${carId}_${BOB_UID}`).get());
  await assertSucceeds(bobDb.collection("saleConfirmations").doc(`${carId}_${BOB_UID}`).get());
  await assertFails(carolDb.collection("conversations").doc(`${carId}_${BOB_UID}`).get());
  await assertFails(carolDb.collection("transitPasses").doc(`${carId}_${BOB_UID}`).get());
  await assertFails(carolDb.collection("saleConfirmations").doc(`${carId}_${BOB_UID}`).get());

  // 3. Paginated ordered queries execute cleanly under hardened rules
  await assertSucceeds(
    bobDb.collection("listings").where("status", "==", "active").orderBy("createdAt", "desc").limit(20).get()
  );
  await assertSucceeds(
    aliceDb.collection("listings").where("sellerId", "==", ALICE_UID).orderBy("createdAt", "desc").limit(20).get()
  );
  await assertSucceeds(
    bobDb.collection("conversations").where("participantIds", "array-contains", BOB_UID).orderBy("updatedAt", "desc").limit(25).get()
  );
  await assertSucceeds(
    bobDb.collection("videoCalls")
      .where("calleeId", "==", BOB_UID)
      .where("status", "==", "ringing")
      .orderBy("createdAt", "desc")
      .limit(5)
      .get()
  );

  // 4. Atomic batch: Bob creates review + updates denormalized listing rating summary
  const reviewId = `${carId}_${BOB_UID}`;
  const batchCreate = bobDb.batch();
  batchCreate.set(bobDb.collection("sellerReviews").doc(reviewId), {
    sellerId: ALICE_UID,
    listingId: carId,
    listingTitle: "2023 Hyundai Ioniq 5 SEL AWD",
    reviewerId: BOB_UID,
    reviewerName: "Bob B.",
    rating: 5,
    comment: "Honest seller and smooth handover.",
    transactionOutcome: "Purchased",
    createdAt: ts,
    updatedAt: ts,
  });
  batchCreate.update(bobDb.collection("listings").doc(carId), {
    sellerRatingAvg: 5.0,
    sellerRatingCount: 1,
    updatedAt: ts,
  });
  await assertSucceeds(batchCreate.commit());

  // 5. Outsider Carol cannot spoof rating summary on Alice's listing without her own review
  await assertFails(
    carolDb.collection("listings").doc(carId).update({
      sellerRatingAvg: 1.0,
      sellerRatingCount: 999,
      updatedAt: pastDate(1000),
    })
  );

  // 6. Atomic batch delete review + reset listing rating summary succeeds for Bob
  const batchDelete = bobDb.batch();
  batchDelete.delete(bobDb.collection("sellerReviews").doc(reviewId));
  batchDelete.update(bobDb.collection("listings").doc(carId), {
    sellerRatingAvg: null,
    sellerRatingCount: 0,
    updatedAt: pastDate(500),
  });
  await assertSucceeds(batchDelete.commit());

  // 7. Atomic batch creates new conversation + initial opening message in one round trip
  const convId = `${carId}_${BOB_UID}`;
  const batchInquiry = bobDb.batch();
  batchInquiry.set(bobDb.collection("conversations").doc(convId), {
    listingId: carId,
    listingTitle: "2023 Hyundai Ioniq 5 SEL AWD",
    listingPrice: 32900,
    listingImageKey: "suv",
    buyerId: BOB_UID,
    buyerName: "Bob B.",
    sellerId: ALICE_UID,
    sellerName: "Alice M.",
    participantIds: [BOB_UID, ALICE_UID],
    lastMessage: "Hi Alice, is the Ioniq 5 still available?",
    lastSenderId: BOB_UID,
    createdAt: ts,
    updatedAt: ts,
  });
  batchInquiry.set(bobDb.collection("conversations").doc(convId).collection("messages").doc("msg_open_1"), {
    senderId: BOB_UID,
    senderName: "Bob B.",
    text: "Hi Alice, is the Ioniq 5 still available?",
    participantIds: [BOB_UID, ALICE_UID],
    createdAt: ts,
  });
  await assertSucceeds(batchInquiry.commit());
});

test("Closing rooms enforce creator/participant isolation, schema validation, counterparty sync, and delete lock", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const carolDb = testEnv.authenticatedContext(CAROL_UID).firestore();
  const ts = pastDate(5000);
  const roomId = "room_ca_ky_101";

  const validRoomPayload = {
    roomId,
    roomCode: "CR-CAKY-1010",
    creatorId: ALICE_UID,
    buyerId: BOB_UID,
    sellerId: ALICE_UID,
    participantIds: [ALICE_UID, BOB_UID],
    listingId: "car_opt_1",
    originStateCode: "CA",
    destinationStateCode: "KY",
    vehicleTitle: "2022 Dodge Challenger R/T",
    vin: "2C3CDZBT5NH123456",
    odometerMiles: 24500,
    odometerBrand: "ACTUAL",
    salePriceUsd: 31500,
    buyerName: "Bob Buyer",
    sellerName: "Alice Mercer",
    hasLienholder: false,
    lienPayoffUsd: 0,
    paymentMethodName: "CASHIERS_CHECK",
    completedPaymentIds: ["pay_deposit"],
    paymentTimestamps: { pay_deposit: "Dec 20, 2026 · 2:10 PM" },
    completedSignatureIds: ["sig_seller_title"],
    signatureTimestamps: { sig_seller_title: "Dec 20, 2026 · 2:12 PM" },
    coSignerRequired: false,
    coSignerRoleName: "CO_BUYER",
    coSignerName: "",
    coSignerContact: "",
    coSignerStatusName: "NOT_REQUIRED",
    coSignerTypedSig: "",
    coSignerApprovalCode: null,
    coSignerApprovedAt: null,
    notaryModeName: "MANDATORY_NOTARY",
    notaryName: "",
    commissionExpiry: "",
    witness1Name: "",
    witness2Name: "",
    confirmedNotPreSigned: true,
    completedChecklistIds: ["chk_title_in_hand"],
    quizAnswers: { q1: 1, q2: 0 },
    attachedDocSummaries: ["BUYER:GOVT_ID:verified"],
    completionPercent: 45,
    remainingSignatures: 3,
    estimatedMinutesRemaining: 14,
    billOfSaleGeneratedAt: null,
    roomStatus: "ACTIVE",
    createdAt: ts,
    updatedAt: ts,
  };

  // Unauthenticated or outsider Carol cannot create
  await assertFails(unauthDb.collection("closingRooms").doc(roomId).set(validRoomPayload));
  await assertFails(carolDb.collection("closingRooms").doc(roomId).set(validRoomPayload));

  // Invalid state code or negative odometer rejected
  await assertFails(
    aliceDb.collection("closingRooms").doc("room_bad_state").set({
      ...validRoomPayload,
      roomId: "room_bad_state",
      destinationStateCode: "ZZ",
    })
  );
  await assertFails(
    aliceDb.collection("closingRooms").doc("room_bad_odo").set({
      ...validRoomPayload,
      roomId: "room_bad_odo",
      odometerMiles: -10,
    })
  );

  // Seller Alice creates dual-party closing room with buyer Bob
  await assertSucceeds(aliceDb.collection("closingRooms").doc(roomId).set(validRoomPayload));

  // Outsider Carol cannot get or list; participants Alice and Bob can query their rooms
  await assertFails(carolDb.collection("closingRooms").doc(roomId).get());
  await assertFails(carolDb.collection("closingRooms").get());
  await assertSucceeds(
    bobDb.collection("closingRooms").where("participantIds", "array-contains", BOB_UID).get()
  );
  await assertSucceeds(
    aliceDb.collection("closingRooms").where("participantIds", "array-contains", ALICE_UID).get()
  );

  // Buyer Bob signs & updates quiz/progress + records Bill of Sale generation
  await assertSucceeds(
    bobDb.collection("closingRooms").doc(roomId).update({
      completedSignatureIds: ["sig_seller_title", "sig_buyer_odometer"],
      signatureTimestamps: {
        sig_seller_title: "Dec 20, 2026 · 2:12 PM",
        sig_buyer_odometer: "Dec 20, 2026 · 2:20 PM",
      },
      completionPercent: 85,
      remainingSignatures: 1,
      estimatedMinutesRemaining: 4,
      billOfSaleGeneratedAt: "Dec 20, 2026 · 2:21 PM",
      roomStatus: "READY_TO_CLOSE",
      updatedAt: pastDate(1000),
    })
  );

  // Full wizard sync update (35+ mutable keys at once, matching ClosingRoomRepository.saveClosingRoom)
  await assertSucceeds(
    bobDb.collection("closingRooms").doc(roomId).update({
      listingId: "car_opt_1",
      originStateCode: "CA",
      destinationStateCode: "KY",
      vehicleTitle: "2022 Dodge Challenger R/T Scat Pack",
      vin: "2C3CDZBT5NH123456",
      odometerMiles: 24610,
      odometerBrand: "ACTUAL",
      salePriceUsd: 31900,
      buyerName: "Bob Buyer",
      sellerName: "Alice Mercer",
      hasLienholder: true,
      lienPayoffUsd: 4200,
      paymentMethodName: "ESCROW",
      completedPaymentIds: ["pay_deposit", "pay_balance"],
      paymentTimestamps: { pay_deposit: "2:10 PM", pay_balance: "2:30 PM" },
      completedSignatureIds: ["sig_seller_title", "sig_buyer_odometer"],
      signatureTimestamps: { sig_seller_title: "2:12 PM", sig_buyer_odometer: "2:20 PM" },
      coSignerRequired: true,
      coSignerRoleName: "GUARANTOR",
      coSignerName: "Taylor Co",
      coSignerContact: "555-0199",
      coSignerStatusName: "SIGNED_APPROVED",
      coSignerTypedSig: "/s/ Taylor Co",
      coSignerApprovalCode: "ESIGN-8821",
      coSignerApprovedAt: "Dec 20, 2026 · 2:25 PM",
      notaryModeName: "MANDATORY_NOTARY",
      notaryName: "Jane Notary",
      commissionExpiry: "2028-09-30",
      witness1Name: "",
      witness2Name: "",
      confirmedNotPreSigned: true,
      completedChecklistIds: ["chk_title_in_hand", "chk_odometer"],
      quizAnswers: { q1: 1, q2: 0, q3: 2 },
      attachedDocSummaries: ["BUYER:GOVT_ID:verified", "COSIGNER:GOVT_ID:verified"],
      completionPercent: 95,
      remainingSignatures: 0,
      estimatedMinutesRemaining: 1,
      billOfSaleGeneratedAt: "Dec 20, 2026 · 2:31 PM",
      roomStatus: "READY_TO_CLOSE",
      updatedAt: pastDate(800),
    })
  );

  // Counterparty Bob cannot tamper with participantIds or immutable roomCode/creatorId
  await assertFails(
    bobDb.collection("closingRooms").doc(roomId).update({
      participantIds: [BOB_UID, CAROL_UID],
      updatedAt: pastDate(500),
    })
  );
  await assertFails(
    bobDb.collection("closingRooms").doc(roomId).update({
      creatorId: BOB_UID,
      updatedAt: pastDate(500),
    })
  );

  // Non-creator Bob cannot delete; creator Alice can delete
  await assertFails(bobDb.collection("closingRooms").doc(roomId).delete());
  await assertSucceeds(aliceDb.collection("closingRooms").doc(roomId).delete());
});

test("Auctions enforce seller host lock, non-seller increment bidding, RSVP, and accept-to-closing handoff", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const carolDb = testEnv.authenticatedContext(CAROL_UID).firestore();
  const ts = pastDate(5000);
  const auctionId = "auction_civic_si_101";
  const nowMs = Date.now();

  const validAuctionPayload = {
    auctionId,
    listingId: "car_civic_1",
    sellerId: ALICE_UID,
    sellerName: "Alice Mercer",
    sellerVerified: true,
    vehicleTitle: "2023 Honda Civic Si",
    vehicleYear: 2023,
    vehicleImageKey: "sedan",
    vehiclePrice: 29500,
    vehicleMileage: 12000,
    vehicleCity: "San Francisco, CA",
    startingBidUsd: 24000,
    reservePriceUsd: 27000,
    currentHighBidUsd: 24000,
    totalBidsCount: 0,
    auctionType: "IN_PERSON_MEETUP",
    status: "LIVE",
    startTimeMillis: nowMs - 3600000,
    endTimeMillis: nowMs + 7200000,
    antiSnipingWindowSeconds: 120,
    bidIncrementUsd: 250,
    venueName: "Marina Lot",
    venueAddress: "100 Marina Blvd",
    eventDateLabel: "Today 3:00 PM",
    attendees: [],
    bids: [],
    note: "6-speed manual, clean title.",
    createdAt: ts,
    updatedAt: ts,
  };

  // Unauthenticated or spoofed seller cannot host auction
  await assertFails(unauthDb.collection("auctions").doc(auctionId).set(validAuctionPayload));
  await assertFails(bobDb.collection("auctions").doc(auctionId).set(validAuctionPayload));

  // Seller Alice hosts auction
  await assertSucceeds(aliceDb.collection("auctions").doc(auctionId).set(validAuctionPayload));

  // Seller Alice cannot shill-bid on her own auction
  await assertFails(
    aliceDb.collection("auctions").doc(auctionId).update({
      currentHighBidUsd: 24500,
      highBidderId: ALICE_UID,
      highBidderName: "Alice Mercer",
      totalBidsCount: 1,
      endTimeMillis: validAuctionPayload.endTimeMillis,
      bids: [{
        bidId: "bid_shill",
        auctionId,
        bidderId: ALICE_UID,
        bidderName: "Alice Mercer",
        amountUsd: 24500,
        timestampMillis: nowMs,
        paddleNumber: null,
        isOnline: true,
        isAutoProxy: false,
      }],
      updatedAt: pastDate(2000),
    })
  );

  // Bob places valid opening bid (>= startingBidUsd)
  await assertSucceeds(
    bobDb.collection("auctions").doc(auctionId).update({
      currentHighBidUsd: 24000,
      highBidderId: BOB_UID,
      highBidderName: "Bob Buyer",
      totalBidsCount: 1,
      endTimeMillis: validAuctionPayload.endTimeMillis,
      bids: [{
        bidId: "bid_bob_1",
        auctionId,
        bidderId: BOB_UID,
        bidderName: "Bob Buyer",
        amountUsd: 24000,
        timestampMillis: nowMs,
        paddleNumber: null,
        isOnline: true,
        isAutoProxy: false,
      }],
      updatedAt: pastDate(1800),
    })
  );

  // Carol cannot underbid below currentHighBid + bidIncrement (24250)
  await assertFails(
    carolDb.collection("auctions").doc(auctionId).update({
      currentHighBidUsd: 24100,
      highBidderId: CAROL_UID,
      highBidderName: "Carol Buyer",
      totalBidsCount: 2,
      endTimeMillis: validAuctionPayload.endTimeMillis,
      bids: [{
        bidId: "bid_carol_low",
        auctionId,
        bidderId: CAROL_UID,
        bidderName: "Carol Buyer",
        amountUsd: 24100,
        timestampMillis: nowMs,
        paddleNumber: null,
        isOnline: true,
        isAutoProxy: false,
      }],
      updatedAt: pastDate(1500),
    })
  );

  // Carol places valid auto-proxy bid beating increment (24500)
  await assertSucceeds(
    carolDb.collection("auctions").doc(auctionId).update({
      currentHighBidUsd: 24500,
      highBidderId: CAROL_UID,
      highBidderName: "Carol Buyer",
      totalBidsCount: 2,
      endTimeMillis: validAuctionPayload.endTimeMillis + 60000,
      bids: [{
        bidId: "bid_carol_2",
        auctionId,
        bidderId: CAROL_UID,
        bidderName: "Carol Buyer",
        amountUsd: 24500,
        timestampMillis: nowMs,
        paddleNumber: null,
        isOnline: true,
        isAutoProxy: true,
      }],
      updatedAt: pastDate(1400),
    })
  );

  // Bob RSVPs to meetup
  await assertSucceeds(
    bobDb.collection("auctions").doc(auctionId).update({
      attendees: [{
        userId: BOB_UID,
        displayName: "Bob Buyer",
        paddleNumber: 101,
        rsvpTimestampMillis: nowMs,
        isCheckedIn: true,
      }],
      updatedAt: pastDate(1200),
    })
  );

  // Non-winning Bob cannot hijack closing handoff; seller Alice accepts Carol's bid into closing room
  await assertFails(
    bobDb.collection("auctions").doc(auctionId).update({
      status: "ACCEPTED_TO_CLOSING",
      closingRoomId: "room_auc_hijack",
      acceptedBidUsd: 24500,
      acceptedAtMillis: nowMs,
      winningBuyerId: BOB_UID,
      winningBuyerName: "Bob Buyer",
      updatedAt: pastDate(1000),
    })
  );

  await assertSucceeds(
    aliceDb.collection("auctions").doc(auctionId).update({
      status: "ACCEPTED_TO_CLOSING",
      closingRoomId: `room_auc_${auctionId}`,
      acceptedBidUsd: 24500,
      acceptedAtMillis: nowMs,
      winningBuyerId: CAROL_UID,
      winningBuyerName: "Carol Buyer",
      updatedAt: pastDate(800),
    })
  );

  // Once ACCEPTED_TO_CLOSING, no further live bids or deletes allowed
  await assertFails(
    bobDb.collection("auctions").doc(auctionId).update({
      currentHighBidUsd: 26000,
      highBidderId: BOB_UID,
      highBidderName: "Bob Buyer",
      totalBidsCount: 3,
      endTimeMillis: validAuctionPayload.endTimeMillis + 60000,
      bids: [],
      updatedAt: pastDate(500),
    })
  );
  await assertFails(aliceDb.collection("auctions").doc(auctionId).delete());
});

test("Auction proxy bids enforce strict owner-only ceiling privacy", async () => {
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const carolDb = testEnv.authenticatedContext(CAROL_UID).firestore();
  const ts = pastDate(3000);
  const auctionId = "auction_civic_si_101";

  await assertSucceeds(
    bobDb.collection("users").doc(BOB_UID).collection("auctionProxyBids").doc(auctionId).set({
      userId: BOB_UID,
      auctionId,
      bidderName: "Bob Buyer",
      maxBidUsd: 28500,
      enabled: true,
      updatedAt: ts,
    })
  );

  // Owner Bob can read and update; Seller Alice and Carol cannot read or write Bob's ceiling
  await assertSucceeds(
    bobDb.collection("users").doc(BOB_UID).collection("auctionProxyBids").doc(auctionId).get()
  );
  await assertFails(
    aliceDb.collection("users").doc(BOB_UID).collection("auctionProxyBids").doc(auctionId).get()
  );
  await assertFails(
    carolDb.collection("users").doc(BOB_UID).collection("auctionProxyBids").get()
  );
  await assertFails(
    bobDb.collection("users").doc(BOB_UID).collection("auctionProxyBids").doc("bad_proxy").set({
      userId: BOB_UID,
      auctionId: "bad_proxy",
      bidderName: "Bob Buyer",
      maxBidUsd: 50,
      enabled: true,
      updatedAt: ts,
    })
  );
});

test("Closing rooms support Get Now Pay Later promissory note schedule, down payment, and agreement code updates", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const carolDb = testEnv.authenticatedContext(CAROL_UID).firestore();
  const ts = pastDate(1000);
  const roomId = "room_gnpl_test_1";

  const validGnplPayload = {
    roomId: roomId,
    roomCode: "CR-CAKY-7701",
    creatorId: ALICE_UID,
    buyerId: BOB_UID,
    sellerId: ALICE_UID,
    participantIds: [ALICE_UID, BOB_UID],
    listingId: "car_gnpl_1",
    originStateCode: "CA",
    destinationStateCode: "KY",
    vehicleTitle: "2023 Tesla Model Y Long Range",
    vin: "7SAYGDEE8PF123456",
    odometerMiles: 18500,
    odometerBrand: "ACTUAL",
    salePriceUsd: 36000,
    buyerName: "Bob Buyer",
    sellerName: "Alice Mercer",
    hasLienholder: false,
    lienPayoffUsd: 0,
    paymentMethodName: "ESCROW",
    completedPaymentIds: ["pm_down_payment"],
    paymentTimestamps: { pm_down_payment: "Dec 20, 2026 · 3:00 PM" },
    completedSignatureIds: ["sig_seller_assignment"],
    signatureTimestamps: { sig_seller_assignment: "Dec 20, 2026 · 3:05 PM" },
    coSignerRequired: false,
    coSignerRoleName: "CO_BUYER",
    coSignerName: "",
    coSignerContact: "",
    coSignerStatusName: "NOT_REQUIRED",
    coSignerTypedSig: "",
    coSignerApprovalCode: null,
    coSignerApprovedAt: null,
    notaryModeName: "NOT_REQUIRED",
    notaryName: "",
    commissionExpiry: "",
    witness1Name: "",
    witness2Name: "",
    confirmedNotPreSigned: true,
    completedChecklistIds: ["chk_title"],
    quizAnswers: { q1: 1 },
    attachedDocSummaries: ["BUYER:GOVT_ID:verified"],
    payLaterEnabled: true,
    payLaterDownPaymentUsd: 6000,
    payLaterFinancedAmountUsd: 30000,
    payLaterTermMonths: 36,
    payLaterCadence: "Monthly",
    payLaterInstallmentAmountUsd: 834,
    payLaterTotalInstallments: 36,
    payLaterCureGraceDays: 7,
    payLaterNoteAgreementCode: null,
    completionPercent: 50,
    remainingSignatures: 1,
    estimatedMinutesRemaining: 10,
    billOfSaleGeneratedAt: null,
    roomStatus: "ACTIVE",
    createdAt: ts,
    updatedAt: ts,
  };

  // Term > 84 months rejected
  await assertFails(
    aliceDb.collection("closingRooms").doc("bad_term").set({
      ...validGnplPayload,
      roomId: "bad_term",
      payLaterTermMonths: 96,
    })
  );

  // Financed amount > sale price rejected
  await assertFails(
    aliceDb.collection("closingRooms").doc("bad_financed").set({
      ...validGnplPayload,
      roomId: "bad_financed",
      payLaterFinancedAmountUsd: 40000,
    })
  );

  // Invalid cadence rejected
  await assertFails(
    aliceDb.collection("closingRooms").doc("bad_cadence").set({
      ...validGnplPayload,
      roomId: "bad_cadence",
      payLaterCadence: "Daily",
    })
  );

  // Valid GNPL room creation succeeds
  await assertSucceeds(aliceDb.collection("closingRooms").doc(roomId).set(validGnplPayload));

  // Buyer Bob updates completed milestones, marks sent, and signs Promissory Note
  await assertSucceeds(
    bobDb.collection("closingRooms").doc(roomId).update({
      completedPaymentIds: ["pm_down_payment", "pm_inst_1"],
      buyerSentPaymentIds: ["pm_down_payment", "pm_inst_1"],
      paymentReferenceNotes: {
        pm_down_payment: "Cashier check #4021",
        pm_inst_1: "Zelle ref 9912",
      },
      paymentTimestamps: {
        pm_down_payment: "Dec 20, 2026 · 3:00 PM",
        pm_inst_1: "Dec 20, 2026 · 3:30 PM",
      },
      buyerNoteTypedSig: "/s/ Bob Buyer",
      buyerNoteSignedAt: "Dec 20, 2026 · 3:32 PM",
      buyerNoteIntentAttested: true,
      payLaterNoteAgreementCode: "PN-CAKY-7701",
      completionPercent: 65,
      updatedAt: pastDate(500),
    })
  );

  // Seller Alice confirms receipt and countersigns Promissory Note
  await assertSucceeds(
    aliceDb.collection("closingRooms").doc(roomId).update({
      sellerConfirmedPaymentIds: ["pm_down_payment"],
      sellerNoteTypedSig: "/s/ Alice Seller",
      sellerNoteSignedAt: "Dec 20, 2026 · 3:40 PM",
      sellerNoteIntentAttested: true,
      updatedAt: pastDate(250),
    })
  );

  // Reject oversized buyer note signature (> 80 chars)
  await assertFails(
    bobDb.collection("closingRooms").doc(roomId).update({
      buyerNoteTypedSig: "x".repeat(81),
      updatedAt: pastDate(100),
    })
  );

  // Outsider Carol cannot view room
  await assertFails(carolDb.collection("closingRooms").doc(roomId).get());

  // Cleanup
  await assertSucceeds(aliceDb.collection("closingRooms").doc(roomId).delete());
});

test("Gig lease applications enforce owner-only access, valid plan/status enums, and consents on submit", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const appId = "gig_app_test_1";
  const ts = pastDate(3000);

  const validDraft = {
    applicationId: appId,
    userId: ALICE_UID,
    listingId: "car_opt_1",
    vehicleTitle: "2021 Toyota Camry Hybrid",
    status: "DRAFT",
    planType: "OWNERSHIP_WEEKLY",
    dateOfBirth: "05/12/1995",
    streetAddress: "123 Civic Way",
    city: "Louisville",
    stateCode: "KY",
    zipCode: "40202",
    driverLicenseNumber: "DL-99887766",
    licenseExpiration: "05/2029",
    licensePhotoBase64: "dGVzdF90aHVtYg==",
    licenseValidNonSuspended: true,
    noDuiPast5Years: true,
    noMajorAccidentsPast3Years: true,
    mvrConsentAccepted: true,
    movedRecentlyNote: "",
    intendedUses: ["RIDESHARE", "DELIVERY"],
    activeGigPlatforms: ["UBER", "DOORDASH"],
    gigApprovalScreenshotBase64: null,
    backgroundCheckFeeWaived: false,
    firstPeriodUsd: 395,
    refundableDepositUsd: 250,
    backgroundCheckFeeUsd: 40,
    totalDueAtPickupUsd: 685,
    rideshareEndorsementAcknowledged: false,
    sixMonthMinimumAcknowledged: false,
    conditionalBgCheckAuthorized: false,
    termsPrivacyCertified: false,
    createdAt: ts,
    updatedAt: ts,
  };

  // Unauthenticated and cross-user writes blocked
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).collection("gigLeaseApplications").doc(appId).set(validDraft));
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("gigLeaseApplications").doc(appId).set(validDraft));

  // Invalid planType rejected
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("gigLeaseApplications").doc("gig_bad_plan").set({
      ...validDraft,
      applicationId: "gig_bad_plan",
      planType: "UNKNOWN_PLAN",
    })
  );

  // SUBMITTED rejected when required consents are false
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("gigLeaseApplications").doc("gig_missing_consent").set({
      ...validDraft,
      applicationId: "gig_missing_consent",
      status: "SUBMITTED",
    })
  );

  // Valid draft create succeeds for owner
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("gigLeaseApplications").doc(appId).set(validDraft)
  );

  // Cross-user read denied
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("gigLeaseApplications").doc(appId).get()
  );

  // Submitting succeeds once all required consents are true
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("gigLeaseApplications").doc(appId).update({
      status: "SUBMITTED",
      rideshareEndorsementAcknowledged: true,
      sixMonthMinimumAcknowledged: true,
      conditionalBgCheckAuthorized: true,
      termsPrivacyCertified: true,
      updatedAt: pastDate(500),
    })
  );

  // Oversized reviewerNote rejected
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("gigLeaseApplications").doc(appId).update({
      reviewerNote: "x".repeat(301),
      updatedAt: pastDate(400),
    })
  );

  // Cross-user withdraw denied
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("gigLeaseApplications").doc(appId).update({
      status: "WITHDRAWN",
      reviewStage: "WITHDRAWN",
      withdrawnAt: pastDate(300),
      updatedAt: pastDate(300),
    })
  );

  // Owner updates pickup checklist and self-logged payment entry
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("gigLeaseApplications").doc(appId).update({
      pickupChecklistIds: ["pk_dl", "pk_ins"],
      pickupScheduleNote: "Sat 10 AM at Civic Fleet Hub",
      pickupSettlementConfirmed: true,
      leasePaymentLogs: [
        {
          paymentId: "pmt_1",
          amountUsd: 395,
          daysCovered: 7,
          paidDateIso: "2026-12-21",
          referenceNote: "Week 1 pickup payment",
          createdAtMillis: 1700000000000,
        },
      ],
      updatedAt: pastDate(250),
    })
  );

  // Oversized pickupScheduleNote rejected
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("gigLeaseApplications").doc(appId).update({
      pickupScheduleNote: "n".repeat(161),
      updatedAt: pastDate(200),
    })
  );

  // Cross-user pickup/payment mutation denied
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("gigLeaseApplications").doc(appId).update({
      pickupSettlementConfirmed: false,
      updatedAt: pastDate(150),
    })
  );

  // Responsible first-payment timing fields within bounds succeed, out-of-range offset (> 14 days) rejected
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("gigLeaseApplications").doc(appId).update({
      firstDueDateOffsetDays: 14,
      firstDueDateIso: "2027-01-04",
      incomeCadence: "BIWEEKLY",
      updatedAt: pastDate(120),
    })
  );
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("gigLeaseApplications").doc(appId).update({
      firstDueDateOffsetDays: 21,
      updatedAt: pastDate(110),
    })
  );

  // Flexible billing shortfall rollover, masked ACH Return-vs-Pay item, and paper/legal mail preferences
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("gigLeaseApplications").doc(appId).update({
      carriedForwardShortfallUsd: 245,
      lastShortfallNote: "Paid $150; $245 added to next due bill.",
      insufficientFundsDeclaredAtIso: "2026-12-21",
      bankInstitutionLabel: "Chase Checking",
      bankAccountLast4: "4821",
      achExceptionItems: [
        {
          itemId: "ach_test_1",
          institutionLabel: "Chase Checking",
          accountLast4: "4821",
          amountUsd: 245,
          cutoffWindowLabel: "Today 2:00 PM local bank cutoff",
          decision: "PAY",
          overdraftFeeAccepted: true,
          rolledToNextBillUsd: 0,
          status: "DECISION_SAVED",
          reasonLabel: "Approved before cutoff",
          updatedAtMillis: 1700000001000,
        },
      ],
      paperMailEnabled: true,
      paperMailScope: "BOTH",
      paperMailRecipient: "Alice Mercer",
      paperMailStreet: "123 Civic Way",
      paperMailUnit: "Apt 4B",
      paperMailCity: "Louisville",
      paperMailState: "KY",
      paperMailZip: "40202",
      paperMailStatus: "QUEUED",
      paperMailTrackingRef: "USPS-AB12CD34",
      paperMailUpdatedIso: "2026-12-21",
      updatedAt: pastDate(105),
    })
  );

  // Reject bankAccountLast4 longer than 4 chars or invalid paperMailScope/Status enums
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("gigLeaseApplications").doc(appId).update({
      bankAccountLast4: "123456789",
      updatedAt: pastDate(102),
    })
  );
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("gigLeaseApplications").doc(appId).update({
      paperMailScope: "FLYERS",
      updatedAt: pastDate(101),
    })
  );
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("gigLeaseApplications").doc(appId).update({
      paperMailStatus: "DISPATCHED_UNKNOWN",
      updatedAt: pastDate(100),
    })
  );
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("gigLeaseApplications").doc(appId).update({
      carriedForwardShortfallUsd: 0,
      updatedAt: pastDate(99),
    })
  );

  // Owner withdraw transition succeeds
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("gigLeaseApplications").doc(appId).update({
      status: "WITHDRAWN",
      reviewStage: "WITHDRAWN",
      withdrawnAt: pastDate(300),
      updatedAt: pastDate(300),
    })
  );

  // Owner cleanup
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("gigLeaseApplications").doc(appId).delete()
  );
});

// --- DRIVESURE PRE-PURCHASE VEHICLE INSPECTIONS ---
function defaultInspectionChecklist() {
  return [
    { itemId: "ext_panels", sectionKey: "EXTERIOR_BODY", label: "Body panels, gaps & paint consistency", result: "NOT_INSPECTED", notes: "" },
    { itemId: "ext_glass_lights", sectionKey: "EXTERIOR_BODY", label: "Windshield, glass & exterior lights", result: "NOT_INSPECTED", notes: "" },
    { itemId: "ext_underbody", sectionKey: "EXTERIOR_BODY", label: "Frame, rocker panels & underbody rust", result: "NOT_INSPECTED", notes: "" },
    { itemId: "int_warnings", sectionKey: "INTERIOR_ELECTRONICS", label: "Dashboard warning lights at startup", result: "NOT_INSPECTED", notes: "" },
    { itemId: "int_hvac_tech", sectionKey: "INTERIOR_ELECTRONICS", label: "Infotainment, gauges, A/C & heater", result: "NOT_INSPECTED", notes: "" },
    { itemId: "int_safety", sectionKey: "INTERIOR_ELECTRONICS", label: "Seats, seatbelts, windows & locks", result: "NOT_INSPECTED", notes: "" },
    { itemId: "eng_cold_start", sectionKey: "ENGINE_MECHANICAL", label: "Cold start, idle stability & engine noise", result: "NOT_INSPECTED", notes: "" },
    { itemId: "eng_fluids", sectionKey: "ENGINE_MECHANICAL", label: "Oil, coolant, brake fluid & visible leaks", result: "NOT_INSPECTED", notes: "" },
    { itemId: "eng_belts_battery", sectionKey: "ENGINE_MECHANICAL", label: "Belts, hoses, wiring & battery terminals", result: "NOT_INSPECTED", notes: "" },
    { itemId: "eng_exhaust", sectionKey: "ENGINE_MECHANICAL", label: "Exhaust smoke, odors & catalytic area", result: "NOT_INSPECTED", notes: "" },
    { itemId: "tbs_tires", sectionKey: "TIRES_BRAKES_SUSPENSION", label: "Tire tread depth, even wear & sidewalls", result: "NOT_INSPECTED", notes: "" },
    { itemId: "tbs_brakes", sectionKey: "TIRES_BRAKES_SUSPENSION", label: "Brake pad thickness, rotors & pedal feel", result: "NOT_INSPECTED", notes: "" },
    { itemId: "tbs_suspension", sectionKey: "TIRES_BRAKES_SUSPENSION", label: "Shocks, struts, bushings & steering play", result: "NOT_INSPECTED", notes: "" },
    { itemId: "drv_accel_shift", sectionKey: "TEST_DRIVE_VIN", label: "Acceleration, transmission shifts & clutch", result: "NOT_INSPECTED", notes: "" },
    { itemId: "drv_brake_align", sectionKey: "TEST_DRIVE_VIN", label: "Straight braking, alignment & vibrations", result: "NOT_INSPECTED", notes: "" },
    { itemId: "drv_vin_odo", sectionKey: "TEST_DRIVE_VIN", label: "Dashboard/door VIN & odometer match", result: "NOT_INSPECTED", notes: "" },
  ];
}

function validInspectionCreatePayload(inspectionId, buyerId = BOB_UID, sellerId = ALICE_UID, overrides = {}) {
  const ts = pastDate(4000);
  return {
    inspectionId,
    listingId: "listing_civic_01",
    vehicleTitle: "2022 Honda Civic Touring",
    buyerId,
    buyerName: "Bob B.",
    sellerId,
    sellerName: "Alice M.",
    participantIds: [buyerId, sellerId],
    status: "REQUESTED",
    proposedDateTimeLabel: "Sat, Dec 26 · 10:30 AM",
    proposedLocation: "Main Street Auto Service, Austin TX",
    buyerMessage: "Happy to meet at any public shop nearby.",
    responseNote: "",
    lastProposalByUid: buyerId,
    lastProposalByRole: "BUYER",
    activityLog: [
      {
        actorUid: buyerId,
        actorName: "Bob B.",
        actorRole: "BUYER",
        actionType: "REQUESTED",
        summary: "Requested inspection for Sat, Dec 26 · 10:30 AM",
        timestampLabel: "Dec 22, 2026 · 9:45 AM",
      },
    ],
    inspectorName: "",
    inspectorCredentials: "",
    checklistItems: defaultInspectionChecklist(),
    photos: [],
    lastEditedByUid: buyerId,
    lastEditedByName: "Bob B.",
    lastEditedByRole: "BUYER",
    disclaimerAcknowledged: false,
    createdAt: ts,
    updatedAt: ts,
    ...overrides,
  };
}

test("DriveSure Inspection: buyer request, outsider isolation, counter/accept, checklist drafts, photo caps, and locked finalization", async () => {
  const inspId = "insp_ds_001";
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const carolDb = testEnv.authenticatedContext(CAROL_UID).firestore();

  // Unauthenticated cannot create or read
  await assertFails(
    unauthDb.collection("inspections").doc(inspId).set(validInspectionCreatePayload(inspId))
  );

  // Seller cannot spoof a buyer REQUESTED creation
  await assertFails(
    aliceDb.collection("inspections").doc(inspId).set(validInspectionCreatePayload(inspId))
  );

  // Cannot create directly as COMPLETED
  await assertFails(
    bobDb.collection("inspections").doc(inspId).set(
      validInspectionCreatePayload(inspId, BOB_UID, ALICE_UID, { status: "COMPLETED" })
    )
  );

  // Valid buyer creation succeeds
  await assertSucceeds(
    bobDb.collection("inspections").doc(inspId).set(validInspectionCreatePayload(inspId))
  );

  // Unauthenticated and outsider (Carol) denied read, list, and update
  await assertFails(unauthDb.collection("inspections").doc(inspId).get());
  await assertFails(carolDb.collection("inspections").doc(inspId).get());
  await assertFails(
    carolDb.collection("inspections").where("participantIds", "array-contains", BOB_UID).get()
  );
  await assertFails(
    carolDb.collection("inspections").doc(inspId).update({
      status: "ACCEPTED",
      lastEditedByUid: CAROL_UID,
      lastEditedByName: "Carol X.",
      lastEditedByRole: "SELLER",
      updatedAt: pastDate(1500),
    })
  );

  // Buyer and seller can read & list scoped to participantIds
  await assertSucceeds(bobDb.collection("inspections").doc(inspId).get());
  await assertSucceeds(aliceDb.collection("inspections").doc(inspId).get());
  await assertSucceeds(
    bobDb.collection("inspections").where("participantIds", "array-contains", BOB_UID).get()
  );
  await assertSucceeds(
    aliceDb.collection("inspections").where("participantIds", "array-contains", ALICE_UID).get()
  );

  // Buyer cannot accept their own proposal or decline as seller
  await assertFails(
    bobDb.collection("inspections").doc(inspId).update({
      status: "ACCEPTED",
      responseNote: "",
      lastEditedByUid: BOB_UID,
      lastEditedByName: "Bob B.",
      lastEditedByRole: "BUYER",
      activityLog: [{ actorUid: BOB_UID, actorName: "Bob B.", actorRole: "BUYER", actionType: "ACCEPTED", summary: "Self accept", timestampLabel: "Now" }],
      updatedAt: pastDate(1400),
    })
  );
  await assertFails(
    bobDb.collection("inspections").doc(inspId).update({
      status: "DECLINED",
      responseNote: "No",
      lastEditedByUid: BOB_UID,
      lastEditedByName: "Bob B.",
      lastEditedByRole: "BUYER",
      activityLog: [{ actorUid: BOB_UID, actorName: "Bob B.", actorRole: "BUYER", actionType: "DECLINED", summary: "No", timestampLabel: "Now" }],
      updatedAt: pastDate(1400),
    })
  );

  // Cannot skip directly from REQUESTED to COMPLETED
  await assertFails(
    aliceDb.collection("inspections").doc(inspId).update({
      status: "COMPLETED",
      disclaimerAcknowledged: true,
      finalizedByUid: ALICE_UID,
      finalizedByName: "Alice M.",
      finalizedByRole: "SELLER",
      finalizedAt: pastDate(1300),
      lastEditedByUid: ALICE_UID,
      lastEditedByName: "Alice M.",
      lastEditedByRole: "SELLER",
      updatedAt: pastDate(1300),
    })
  );

  // Seller counter-proposes a different time
  await assertSucceeds(
    aliceDb.collection("inspections").doc(inspId).update({
      status: "COUNTER_PROPOSED",
      proposedDateTimeLabel: "Sun, Dec 27 · 1:00 PM",
      proposedLocation: "Bank Branch Parking Lot, Austin TX",
      responseNote: "Saturday morning does not work.",
      lastProposalByUid: ALICE_UID,
      lastProposalByRole: "SELLER",
      lastEditedByUid: ALICE_UID,
      lastEditedByName: "Alice M.",
      lastEditedByRole: "SELLER",
      activityLog: [
        { actorUid: BOB_UID, actorName: "Bob B.", actorRole: "BUYER", actionType: "REQUESTED", summary: "Requested Sat", timestampLabel: "9:45 AM" },
        { actorUid: ALICE_UID, actorName: "Alice M.", actorRole: "SELLER", actionType: "COUNTER_PROPOSED", summary: "Proposed Sun", timestampLabel: "9:50 AM" },
      ],
      updatedAt: pastDate(1200),
    })
  );

  // Buyer accepts seller's counter-proposal
  await assertSucceeds(
    bobDb.collection("inspections").doc(inspId).update({
      status: "ACCEPTED",
      responseNote: "Sunday at 1 PM works!",
      lastEditedByUid: BOB_UID,
      lastEditedByName: "Bob B.",
      lastEditedByRole: "BUYER",
      activityLog: [
        { actorUid: BOB_UID, actorName: "Bob B.", actorRole: "BUYER", actionType: "REQUESTED", summary: "Requested Sat", timestampLabel: "9:45 AM" },
        { actorUid: ALICE_UID, actorName: "Alice M.", actorRole: "SELLER", actionType: "COUNTER_PROPOSED", summary: "Proposed Sun", timestampLabel: "9:50 AM" },
        { actorUid: BOB_UID, actorName: "Bob B.", actorRole: "BUYER", actionType: "ACCEPTED", summary: "Accepted Sun", timestampLabel: "9:55 AM" },
      ],
      updatedAt: pastDate(1100),
    })
  );

  // Link closingRoomId succeeds
  await assertSucceeds(
    bobDb.collection("inspections").doc(inspId).update({
      closingRoomId: "room_linked_01",
      updatedAt: pastDate(1050),
    })
  );

  // Reject > 3 photos
  const fourPhotos = [0, 1, 2, 3].map((i) => ({
    photoId: `ph_${i}`,
    caption: `Photo ${i}`,
    imageBase64: "AAAA",
    addedByUid: BOB_UID,
    addedByName: "Bob B.",
  }));
  await assertFails(
    bobDb.collection("inspections").doc(inspId).update({
      status: "REPORT_IN_PROGRESS",
      inspectorName: "Sam Lee",
      inspectorCredentials: "ASE Master Tech (unverified)",
      checklistItems: defaultInspectionChecklist(),
      photos: fourPhotos,
      lastEditedByUid: BOB_UID,
      lastEditedByName: "Bob B.",
      lastEditedByRole: "BUYER",
      activityLog: [{ actorUid: BOB_UID, actorName: "Bob B.", actorRole: "BUYER", actionType: "DRAFT_SAVED", summary: "Draft", timestampLabel: "10:00 AM" }],
      updatedAt: pastDate(1000),
    })
  );

  // Either seller or buyer can save checklist draft with <= 3 valid photos
  const updatedChecklist = defaultInspectionChecklist();
  updatedChecklist[0].result = "PASS";
  updatedChecklist[1].result = "NEEDS_ATTENTION";
  updatedChecklist[1].notes = "Small windshield chip";
  const twoPhotos = [0, 1].map((i) => ({
    photoId: `ph_${i}`,
    caption: `Check photo ${i}`,
    imageBase64: "dGVzdA==",
    addedByUid: ALICE_UID,
    addedByName: "Alice M.",
  }));
  await assertSucceeds(
    aliceDb.collection("inspections").doc(inspId).update({
      status: "REPORT_IN_PROGRESS",
      inspectorName: "Sam Lee",
      inspectorCredentials: "Independent Shop",
      checklistItems: updatedChecklist,
      photos: twoPhotos,
      lastEditedByUid: ALICE_UID,
      lastEditedByName: "Alice M.",
      lastEditedByRole: "SELLER",
      activityLog: [
        { actorUid: ALICE_UID, actorName: "Alice M.", actorRole: "SELLER", actionType: "DRAFT_SAVED", summary: "Seller saved draft", timestampLabel: "11:00 AM" },
      ],
      updatedAt: pastDate(900),
    })
  );

  // Finalizing without disclaimerAcknowledged fails
  await assertFails(
    bobDb.collection("inspections").doc(inspId).update({
      status: "COMPLETED",
      inspectorName: "Sam Lee",
      inspectorCredentials: "Independent Shop",
      checklistItems: updatedChecklist,
      photos: twoPhotos,
      lastEditedByUid: BOB_UID,
      lastEditedByName: "Bob B.",
      lastEditedByRole: "BUYER",
      finalizedByUid: BOB_UID,
      finalizedByName: "Bob B.",
      finalizedByRole: "BUYER",
      finalizedAt: pastDate(800),
      disclaimerAcknowledged: false,
      activityLog: [
        { actorUid: BOB_UID, actorName: "Bob B.", actorRole: "BUYER", actionType: "COMPLETED", summary: "Finalized", timestampLabel: "11:05 AM" },
      ],
      updatedAt: pastDate(800),
    })
  );

  // Explicit finalization succeeds with attribution and disclaimer acknowledgment
  await assertSucceeds(
    bobDb.collection("inspections").doc(inspId).update({
      status: "COMPLETED",
      inspectorName: "Sam Lee",
      inspectorCredentials: "Independent Shop",
      checklistItems: updatedChecklist,
      photos: twoPhotos,
      lastEditedByUid: BOB_UID,
      lastEditedByName: "Bob B.",
      lastEditedByRole: "BUYER",
      finalizedByUid: BOB_UID,
      finalizedByName: "Bob B.",
      finalizedByRole: "BUYER",
      finalizedAt: pastDate(700),
      disclaimerAcknowledged: true,
      activityLog: [
        { actorUid: BOB_UID, actorName: "Bob B.", actorRole: "BUYER", actionType: "COMPLETED", summary: "Finalized", timestampLabel: "11:10 AM" },
      ],
      updatedAt: pastDate(700),
    })
  );

  // Completed report is immutable and cannot be deleted
  await assertFails(
    aliceDb.collection("inspections").doc(inspId).update({
      inspectorName: "Tampered Name",
      updatedAt: pastDate(600),
    })
  );
  await assertFails(bobDb.collection("inspections").doc(inspId).delete());
});

test("DriveSure Inspection: buyer cancel and seller decline transitions", async () => {
  const cancelId = "insp_ds_cancel";
  const declineId = "insp_ds_decline";
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();

  await assertSucceeds(
    bobDb.collection("inspections").doc(cancelId).set(validInspectionCreatePayload(cancelId))
  );
  await assertSucceeds(
    bobDb.collection("inspections").doc(cancelId).update({
      status: "CANCELLED",
      responseNote: "Found another vehicle.",
      lastEditedByUid: BOB_UID,
      lastEditedByName: "Bob B.",
      lastEditedByRole: "BUYER",
      activityLog: [{ actorUid: BOB_UID, actorName: "Bob B.", actorRole: "BUYER", actionType: "CANCELLED", summary: "Cancelled", timestampLabel: "10:00 AM" }],
      updatedAt: pastDate(500),
    })
  );
  // Cannot reopen a cancelled inspection
  await assertFails(
    aliceDb.collection("inspections").doc(cancelId).update({
      status: "ACCEPTED",
      lastEditedByUid: ALICE_UID,
      lastEditedByName: "Alice M.",
      lastEditedByRole: "SELLER",
      activityLog: [{ actorUid: ALICE_UID, actorName: "Alice M.", actorRole: "SELLER", actionType: "ACCEPTED", summary: "Reopen", timestampLabel: "10:05 AM" }],
      updatedAt: pastDate(400),
    })
  );

  await assertSucceeds(
    bobDb.collection("inspections").doc(declineId).set(validInspectionCreatePayload(declineId))
  );
  await assertSucceeds(
    aliceDb.collection("inspections").doc(declineId).update({
      status: "DECLINED",
      responseNote: "Sale pending.",
      lastEditedByUid: ALICE_UID,
      lastEditedByName: "Alice M.",
      lastEditedByRole: "SELLER",
      activityLog: [{ actorUid: ALICE_UID, actorName: "Alice M.", actorRole: "SELLER", actionType: "DECLINED", summary: "Declined", timestampLabel: "10:00 AM" }],
      updatedAt: pastDate(500),
    })
  );
});

test("True-Cost Compare assumptions persist on owner profile and reject invalid or cross-user writes", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  const ts = pastDate(5000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      displayName: "Alice Mercer",
      email: "alice@example.com",
      city: "San Francisco, CA",
      bio: "Commuter",
      preferredRadiusMiles: 25,
      notifyMessages: true,
      notifySavedSearches: true,
      createdAt: ts,
      updatedAt: ts,
    })
  );

  const validAssumptions = {
    downPaymentUsd: 3000,
    loanTermMonths: 60,
    aprPercent: 6.5,
    annualMiles: 12000,
    fuelPricePerGallon: 3.75,
    electricityPricePerKwh: 0.18,
    monthlyInsuranceUsd: 145,
    monthlyMaintenanceUsd: 55,
    registrationStateCode: "TX",
    registrationCountyName: "Travis County",
    registrationCityName: "Austin",
    savedAt: pastDate(1000),
  };

  // Owner can save valid assumptions
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      trueCostAssumptions: validAssumptions,
      updatedAt: pastDate(900),
    })
  );

  // Unauthenticated and other users cannot read or overwrite Alice's saved assumptions
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).get());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).get());
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).update({
      trueCostAssumptions: validAssumptions,
      updatedAt: pastDate(800),
    })
  );

  // Invalid state code rejected
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      trueCostAssumptions: { ...validAssumptions, registrationStateCode: "ZZ", savedAt: pastDate(700) },
      updatedAt: pastDate(700),
    })
  );

  // Out-of-range loan term rejected
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      trueCostAssumptions: { ...validAssumptions, loanTermMonths: 120, savedAt: pastDate(600) },
      updatedAt: pastDate(600),
    })
  );

  // Ghost field inside trueCostAssumptions rejected
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      trueCostAssumptions: { ...validAssumptions, isPremium: true, savedAt: pastDate(500) },
      updatedAt: pastDate(500),
    })
  );

  // Future savedAt timestamp rejected
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      trueCostAssumptions: { ...validAssumptions, savedAt: new Date(Date.now() + 60000) },
      updatedAt: pastDate(400),
    })
  );

  // Owner can reset (clear to null)
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      trueCostAssumptions: null,
      updatedAt: pastDate(300),
    })
  );
});

test("Listing Performance views and saves enforce seller-only reads, owner exclusion, unique daily keys, and minimal non-PII payloads", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const carolDb = testEnv.authenticatedContext(CAROL_UID).firestore();
  const ts = pastDate(5000);
  const listingId = "car_perf_1";
  const soldListingId = "car_perf_sold";
  const dayKey = "2026-12-22";
  const epochDay = 20809;

  await assertSucceeds(
    aliceDb.collection("listings").doc(listingId).set(validListingPayload(ALICE_UID))
  );
  await assertSucceeds(
    aliceDb.collection("listings").doc(soldListingId).set(validListingPayload(ALICE_UID))
  );
  await assertSucceeds(
    aliceDb.collection("listings").doc(soldListingId).update({
      status: "sold",
      updatedAt: pastDate(4000),
    })
  );

  const bobViewId = `${listingId}_${dayKey}_${BOB_UID}`;
  const validViewPayload = {
    listingId,
    sellerId: ALICE_UID,
    dayKey,
    epochDay,
    createdAt: ts,
  };

  // Unauthenticated cannot create or read views
  await assertFails(unauthDb.collection("listingViews").doc(bobViewId).set(validViewPayload));
  await assertFails(unauthDb.collection("listingViews").where("sellerId", "==", ALICE_UID).get());

  // Listing owner (Alice) is excluded from recording a self-view
  await assertFails(
    aliceDb.collection("listingViews").doc(`${listingId}_${dayKey}_${ALICE_UID}`).set(validViewPayload)
  );

  // Sold listings cannot receive new performance views
  await assertFails(
    bobDb.collection("listingViews").doc(`${soldListingId}_${dayKey}_${BOB_UID}`).set({
      ...validViewPayload,
      listingId: soldListingId,
    })
  );

  // Reject viewer PII or precise location fields on view tracking
  await assertFails(
    bobDb.collection("listingViews").doc(bobViewId).set({
      ...validViewPayload,
      latitude: 37.7749,
      longitude: -122.4194,
    })
  );
  await assertFails(
    bobDb.collection("listingViews").doc(bobViewId).set({
      ...validViewPayload,
      viewerEmail: "bob@example.com",
    })
  );

  // Reject spoofed sellerId or mismatched docId
  await assertFails(
    bobDb.collection("listingViews").doc(bobViewId).set({
      ...validViewPayload,
      sellerId: CAROL_UID,
    })
  );
  await assertFails(
    bobDb.collection("listingViews").doc(`${listingId}_${dayKey}_${CAROL_UID}`).set(validViewPayload)
  );

  // Buyer checks own daily key existence cleanly before creating, then records unique daily view
  await assertSucceeds(bobDb.collection("listingViews").doc(bobViewId).get());
  await assertSucceeds(bobDb.collection("listingViews").doc(bobViewId).set(validViewPayload));

  // Duplicate same-day create or update or delete is rejected
  await assertFails(bobDb.collection("listingViews").doc(bobViewId).set(validViewPayload));
  await assertFails(bobDb.collection("listingViews").doc(bobViewId).update({ epochDay: epochDay + 1 }));
  await assertFails(bobDb.collection("listingViews").doc(bobViewId).delete());

  // Unrelated users (Carol or Bob) cannot list Alice's views or read another user's view doc
  await assertFails(carolDb.collection("listingViews").get());
  await assertFails(carolDb.collection("listingViews").where("sellerId", "==", ALICE_UID).get());
  await assertFails(bobDb.collection("listingViews").where("sellerId", "==", ALICE_UID).get());
  await assertFails(carolDb.collection("listingViews").doc(bobViewId).get());

  // Seller Alice reads & lists her own views
  await assertSucceeds(aliceDb.collection("listingViews").doc(bobViewId).get());
  const aliceViewsSnap = await assertSucceeds(
    aliceDb.collection("listingViews").where("sellerId", "==", ALICE_UID).get()
  );
  if (aliceViewsSnap.size !== 1) {
    throw new Error(`Expected 1 view for Alice, got ${aliceViewsSnap.size}`);
  }

  // Listing Saves: Buyer creates save, seller reads save, outsider denied, owner self-save denied
  const bobSaveId = `${listingId}_${BOB_UID}`;
  const validSavePayload = {
    listingId,
    sellerId: ALICE_UID,
    dayKey,
    epochDay,
    createdAt: ts,
  };

  // Owner cannot save own listing into seller metrics
  await assertFails(
    aliceDb.collection("listingSaves").doc(`${listingId}_${ALICE_UID}`).set(validSavePayload)
  );

  // Carol cannot spoof Bob's saveId or inject extra PII/location
  await assertFails(
    carolDb.collection("listingSaves").doc(bobSaveId).set(validSavePayload)
  );
  await assertFails(
    bobDb.collection("listingSaves").doc(bobSaveId).set({
      ...validSavePayload,
      buyerName: "Bob",
    })
  );

  // Buyer Bob saves listing -> Seller Alice can list/get
  await assertSucceeds(bobDb.collection("listingSaves").doc(bobSaveId).set(validSavePayload));
  await assertFails(carolDb.collection("listingSaves").doc(bobSaveId).get());
  await assertFails(carolDb.collection("listingSaves").where("sellerId", "==", ALICE_UID).get());
  await assertFails(bobDb.collection("listingSaves").where("sellerId", "==", ALICE_UID).get());

  const aliceSavesSnap = await assertSucceeds(
    aliceDb.collection("listingSaves").where("sellerId", "==", ALICE_UID).get()
  );
  if (aliceSavesSnap.size !== 1) {
    throw new Error(`Expected 1 save for Alice, got ${aliceSavesSnap.size}`);
  }

  // Updates forbidden; Carol cannot delete Bob's save; Bob can delete his own save on unfavorite
  await assertFails(bobDb.collection("listingSaves").doc(bobSaveId).update({ epochDay: epochDay + 1 }));
  await assertFails(carolDb.collection("listingSaves").doc(bobSaveId).delete());
  await assertSucceeds(bobDb.collection("listingSaves").doc(bobSaveId).delete());
  // Deleting non-existent own save ID cleanly succeeds (for pre-feature favorite cleanup batches)
  await assertSucceeds(bobDb.collection("listingSaves").doc(`legacy_car_${BOB_UID}`).delete());
});

test("Deal Desk enforces participant-only isolation, expiration checks, deposit math, audit trail, and status transitions", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const carolDb = testEnv.authenticatedContext(CAROL_UID).firestore();
  const ts = pastDate(10000);
  const nowMs = Date.now();
  const futureExpiry = nowMs + 24 * 3600 * 1000;
  const futurePickup = nowMs + 5 * 24 * 3600 * 1000;
  const listingId = "deal_car_1";
  const dealId = `${listingId}_${BOB_UID}`;
  const convId = `${listingId}_${BOB_UID}`;

  // Seed active listing owned by Alice
  await assertSucceeds(
    aliceDb.collection("listings").doc(listingId).set(validListingPayload(ALICE_UID, { price: 30000 }))
  );

  const makeVersion = (ver, uid, name, role, price, deposit, expiryMs, rollover = true) => ({
    versionNumber: ver,
    submittedByUid: uid,
    submittedByName: name,
    submittedByRole: role,
    proposedPriceUsd: price,
    depositAmountUsd: deposit,
    remainingBalanceUsd: price - deposit,
    pickupDateEpochMs: futurePickup,
    pickupDateLabel: "Dec 27, 2026",
    cleanTitleContingency: true,
    titleContingencyNote: "Must pass state DMV title check",
    paymentPlanRolloverEnabled: rollover,
    cadence: "Monthly",
    termMonths: 24,
    installmentCount: rollover ? 24 : 0,
    periodicInstallmentUsd: rollover ? Math.ceil((price - deposit) / 24) : 0,
    expiresAtEpochMs: expiryMs,
    expiresAtLabel: "Tomorrow 5:00 PM",
    submittedAtEpochMs: nowMs,
    submittedAtLabel: "Today 5:00 PM",
    notes: "Deal Desk terms",
  });

  const makeAudit = (ver, actionType, uid, name, role, summary) => ({
    entryId: `aud_${ver}_${actionType}`,
    versionNumber: ver,
    actionType,
    actorUid: uid,
    actorName: name,
    actorRole: role,
    summary,
    timestampEpochMs: nowMs,
    timestampLabel: "Today 5:00 PM",
  });

  const v1 = makeVersion(1, BOB_UID, "Bob B.", "BUYER", 28500, 3500, futureExpiry, true);
  const a1 = makeAudit(1, "SUBMITTED", BOB_UID, "Bob B.", "BUYER", "Submitted offer v1");

  const validCreate = {
    dealId,
    listingId,
    conversationId: convId,
    vehicleTitle: "2023 Hyundai Ioniq 5 SEL AWD",
    vehicleVin: "KM8KRDAF5PU123456",
    askingPriceUsd: 30000,
    buyerId: BOB_UID,
    buyerName: "Bob B.",
    sellerId: ALICE_UID,
    sellerName: "Alice M.",
    participantIds: [BOB_UID, ALICE_UID],
    status: "PROPOSED",
    currentVersionNumber: 1,
    proposedPriceUsd: 28500,
    depositAmountUsd: 3500,
    remainingBalanceUsd: 25000,
    pickupDateEpochMs: futurePickup,
    pickupDateLabel: "Dec 27, 2026",
    cleanTitleContingency: true,
    titleContingencyNote: "Must pass state DMV title check",
    paymentPlanRolloverEnabled: true,
    cadence: "Monthly",
    termMonths: 24,
    installmentCount: 24,
    periodicInstallmentUsd: 1042,
    expiresAtEpochMs: futureExpiry,
    expiresAtLabel: "Tomorrow 5:00 PM",
    lastActorUid: BOB_UID,
    lastActorName: "Bob B.",
    lastActorRole: "BUYER",
    responseNote: "Can pick up this weekend",
    versions: [v1],
    auditTrail: [a1],
    createdAt: ts,
    updatedAt: ts,
  };

  // Reject wrong deposit/balance math, past expiration, or outsider/seller spoofing create
  await assertFails(
    bobDb.collection("dealDesks").doc(dealId).set({
      ...validCreate,
      remainingBalanceUsd: 28500, // Did not credit deposit
    })
  );
  await assertFails(
    bobDb.collection("dealDesks").doc(dealId).set({
      ...validCreate,
      expiresAtEpochMs: nowMs - 60000, // Already expired
    })
  );
  await assertFails(
    aliceDb.collection("dealDesks").doc(dealId).set(validCreate)
  );
  await assertFails(
    carolDb.collection("dealDesks").doc(`${listingId}_${CAROL_UID}`).set({
      ...validCreate,
      dealId: `${listingId}_${CAROL_UID}`,
      buyerId: CAROL_UID,
      sellerId: CAROL_UID, // Spoofed seller
      participantIds: [CAROL_UID, CAROL_UID],
      lastActorUid: CAROL_UID,
    })
  );

  // Buyer Bob creates initial offer
  await assertSucceeds(bobDb.collection("dealDesks").doc(dealId).set(validCreate));

  // Outsider Carol cannot read, list, update, or delete
  await assertFails(carolDb.collection("dealDesks").doc(dealId).get());
  await assertFails(carolDb.collection("dealDesks").get());
  await assertFails(carolDb.collection("dealDesks").where("participantIds", "array-contains", ALICE_UID).get());
  await assertFails(carolDb.collection("dealDesks").doc(dealId).delete());

  // Participant list queries succeed
  await assertSucceeds(aliceDb.collection("dealDesks").where("participantIds", "array-contains", ALICE_UID).get());
  await assertSucceeds(bobDb.collection("dealDesks").where("participantIds", "array-contains", BOB_UID).get());

  // Buyer cannot self-accept own offer
  const acceptTs = pastDate(1000);
  await assertFails(
    bobDb.collection("dealDesks").doc(dealId).update({
      status: "ACCEPTED",
      lastActorUid: BOB_UID,
      lastActorName: "Bob B.",
      lastActorRole: "BUYER",
      acceptedByUid: BOB_UID,
      acceptedByName: "Bob B.",
      acceptedByRole: "BUYER",
      acceptedAt: acceptTs,
      acceptedAtEpochMs: nowMs,
      auditTrail: [a1, makeAudit(1, "ACCEPTED", BOB_UID, "Bob B.", "BUYER", "Self-accept")],
      updatedAt: acceptTs,
    })
  );

  // Seller Alice submits counter-offer v2
  const v2 = makeVersion(2, ALICE_UID, "Alice M.", "SELLER", 29200, 4200, futureExpiry, true);
  const a2 = makeAudit(2, "COUNTERED", ALICE_UID, "Alice M.", "SELLER", "Countered at $29,200");
  await assertSucceeds(
    aliceDb.collection("dealDesks").doc(dealId).update({
      status: "COUNTERED",
      currentVersionNumber: 2,
      proposedPriceUsd: 29200,
      depositAmountUsd: 4200,
      remainingBalanceUsd: 25000,
      expiresAtEpochMs: futureExpiry,
      lastActorUid: ALICE_UID,
      lastActorName: "Alice M.",
      lastActorRole: "SELLER",
      responseNote: "Meet in the middle at $29,200",
      versions: [v1, v2],
      auditTrail: [a1, a2],
      updatedAt: pastDate(1000),
    })
  );

  // Seller Alice withdraws her own counter-offer v2
  const a3 = makeAudit(2, "WITHDRAWN", ALICE_UID, "Alice M.", "SELLER", "Withdrew counter v2");
  await assertSucceeds(
    aliceDb.collection("dealDesks").doc(dealId).update({
      status: "WITHDRAWN",
      lastActorUid: ALICE_UID,
      lastActorName: "Alice M.",
      lastActorRole: "SELLER",
      responseNote: "Need a day to confirm title paperwork",
      auditTrail: [a1, a2, a3],
      updatedAt: pastDate(900),
    })
  );

  // Invalid transition: Buyer cannot accept a WITHDRAWN offer
  await assertFails(
    bobDb.collection("dealDesks").doc(dealId).update({
      status: "ACCEPTED",
      lastActorUid: BOB_UID,
      lastActorName: "Bob B.",
      lastActorRole: "BUYER",
      acceptedByUid: BOB_UID,
      acceptedByName: "Bob B.",
      acceptedByRole: "BUYER",
      acceptedAt: pastDate(500),
      acceptedAtEpochMs: nowMs,
      auditTrail: [a1, a2, a3, makeAudit(2, "ACCEPTED", BOB_UID, "Bob B.", "BUYER", "Invalid")],
      updatedAt: pastDate(500),
    })
  );

  // Buyer submits revised offer v3 -> Seller accepts v3 -> Buyer cancels under clean-title contingency
  const v3 = makeVersion(3, BOB_UID, "Bob B.", "BUYER", 29000, 4000, futureExpiry, true);
  const a4 = makeAudit(3, "REVISED_SUBMITTED", BOB_UID, "Bob B.", "BUYER", "Submitted revised v3");
  await assertSucceeds(
    bobDb.collection("dealDesks").doc(dealId).update({
      status: "PROPOSED",
      currentVersionNumber: 3,
      proposedPriceUsd: 29000,
      depositAmountUsd: 4000,
      remainingBalanceUsd: 25000,
      expiresAtEpochMs: futureExpiry,
      lastActorUid: BOB_UID,
      lastActorName: "Bob B.",
      lastActorRole: "BUYER",
      responseNote: "Final offer $29,000",
      versions: [v1, v2, v3],
      auditTrail: [a1, a2, a3, a4],
      updatedAt: pastDate(800),
    })
  );

  // Audit trail deletion attempt is rejected
  await assertFails(
    aliceDb.collection("dealDesks").doc(dealId).update({
      status: "ACCEPTED",
      lastActorUid: ALICE_UID,
      lastActorName: "Alice M.",
      lastActorRole: "SELLER",
      acceptedByUid: ALICE_UID,
      acceptedByName: "Alice M.",
      acceptedByRole: "SELLER",
      acceptedAt: pastDate(700),
      acceptedAtEpochMs: nowMs,
      auditTrail: [makeAudit(3, "ACCEPTED", ALICE_UID, "Alice M.", "SELLER", "Wiped history")],
      updatedAt: pastDate(700),
    })
  );

  // Seller Alice accepts v3
  const a5 = makeAudit(3, "ACCEPTED", ALICE_UID, "Alice M.", "SELLER", "Accepted v3");
  await assertSucceeds(
    aliceDb.collection("dealDesks").doc(dealId).update({
      status: "ACCEPTED",
      lastActorUid: ALICE_UID,
      lastActorName: "Alice M.",
      lastActorRole: "SELLER",
      responseNote: "Accepted!",
      acceptedByUid: ALICE_UID,
      acceptedByName: "Alice M.",
      acceptedByRole: "SELLER",
      acceptedAt: pastDate(700),
      acceptedAtEpochMs: nowMs,
      auditTrail: [a1, a2, a3, a4, a5],
      updatedAt: pastDate(700),
    })
  );

  // Accepted deal cannot transition back to COUNTERED
  await assertFails(
    bobDb.collection("dealDesks").doc(dealId).update({
      status: "COUNTERED",
      currentVersionNumber: 4,
      proposedPriceUsd: 27000,
      depositAmountUsd: 4000,
      remainingBalanceUsd: 23000,
      lastActorUid: BOB_UID,
      lastActorName: "Bob B.",
      lastActorRole: "BUYER",
      versions: [v1, v2, v3, makeVersion(4, BOB_UID, "Bob B.", "BUYER", 27000, 4000, futureExpiry, true)],
      auditTrail: [a1, a2, a3, a4, a5, makeAudit(4, "COUNTERED", BOB_UID, "Bob B.", "BUYER", "Invalid")],
      updatedAt: pastDate(600),
    })
  );

  // Clean-title contingency cancellation succeeds when contingency is active
  const a6 = makeAudit(3, "CANCELLED_TITLE_CONTINGENCY", BOB_UID, "Bob B.", "BUYER", "Cancelled for title check");
  await assertSucceeds(
    bobDb.collection("dealDesks").doc(dealId).update({
      status: "CANCELLED_TITLE_CONTINGENCY",
      lastActorUid: BOB_UID,
      lastActorName: "Bob B.",
      lastActorRole: "BUYER",
      cancellationReason: "Title check revealed an unreleased lien.",
      responseNote: "Title check revealed an unreleased lien.",
      auditTrail: [a1, a2, a3, a4, a5, a6],
      updatedAt: pastDate(500),
    })
  );

  // Seed an expired offer and a non-contingent accepted offer to verify server-side guards
  const expiredDealId = `${listingId}_expired_${BOB_UID}`;
  const noContDealId = `${listingId}_nocont_${BOB_UID}`;
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    const adminDb = ctx.firestore();
    await adminDb.collection("dealDesks").doc(expiredDealId).set({
      ...validCreate,
      dealId: expiredDealId,
      expiresAtEpochMs: nowMs - 120000,
    });
    await adminDb.collection("dealDesks").doc(noContDealId).set({
      ...validCreate,
      dealId: noContDealId,
      status: "ACCEPTED",
      cleanTitleContingency: false,
      lastActorUid: ALICE_UID,
      lastActorName: "Alice M.",
      lastActorRole: "SELLER",
      acceptedByUid: ALICE_UID,
      acceptedByName: "Alice M.",
      acceptedByRole: "SELLER",
      acceptedAt: ts,
      acceptedAtEpochMs: nowMs - 5000,
    });
  });

  // Accepting an expired offer MUST fail in Firestore rules
  await assertFails(
    aliceDb.collection("dealDesks").doc(expiredDealId).update({
      status: "ACCEPTED",
      lastActorUid: ALICE_UID,
      lastActorName: "Alice M.",
      lastActorRole: "SELLER",
      acceptedByUid: ALICE_UID,
      acceptedByName: "Alice M.",
      acceptedByRole: "SELLER",
      acceptedAt: pastDate(300),
      acceptedAtEpochMs: nowMs,
      auditTrail: [a1, makeAudit(1, "ACCEPTED", ALICE_UID, "Alice M.", "SELLER", "Expired accept")],
      updatedAt: pastDate(300),
    })
  );

  // Cancelling under clean-title contingency when cleanTitleContingency == false MUST fail
  await assertFails(
    bobDb.collection("dealDesks").doc(noContDealId).update({
      status: "CANCELLED_TITLE_CONTINGENCY",
      lastActorUid: BOB_UID,
      lastActorName: "Bob B.",
      lastActorRole: "BUYER",
      cancellationReason: "Trying to cancel without contingency",
      responseNote: "Trying to cancel without contingency",
      auditTrail: [a1, makeAudit(1, "CANCELLED_TITLE_CONTINGENCY", BOB_UID, "Bob B.", "BUYER", "Invalid")],
      updatedAt: pastDate(200),
    })
  );

  // Delete is always forbidden
  await assertFails(aliceDb.collection("dealDesks").doc(dealId).delete());
  await assertFails(bobDb.collection("dealDesks").doc(dealId).delete());

  // Seed a fresh ACCEPTED deal specifically for closing room handoff testing
  const handoffDealId = `${listingId}_handoff_${BOB_UID}`;
  const handoffAuditAccept = makeAudit(1, "ACCEPTED", ALICE_UID, "Alice M.", "SELLER", "Accepted");
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    const adminDb = ctx.firestore();
    await adminDb.collection("dealDesks").doc(handoffDealId).set({
      ...validCreate,
      dealId: handoffDealId,
      status: "ACCEPTED",
      lastActorUid: ALICE_UID,
      lastActorName: "Alice M.",
      lastActorRole: "SELLER",
      acceptedByUid: ALICE_UID,
      acceptedByName: "Alice M.",
      acceptedByRole: "SELLER",
      acceptedAt: ts,
      acceptedAtEpochMs: nowMs - 5000,
      auditTrail: [a1, handoffAuditAccept],
    });
  });

  // Linking closingRoomId on a CANCELLED deal MUST fail
  const handoffRoomId = `room_dd_${handoffDealId}`;
  await assertFails(
    aliceDb.collection("dealDesks").doc(dealId).update({
      closingRoomId: handoffRoomId,
      lastActorUid: ALICE_UID,
      lastActorName: "Alice M.",
      lastActorRole: "SELLER",
      auditTrail: [a1, a2, a3, a4, a5, a6, makeAudit(3, "CLOSING_ROOM_LINKED", ALICE_UID, "Alice M.", "SELLER", "Invalid link")],
      updatedAt: pastDate(50),
    })
  );

  // Linking closingRoomId on an ACCEPTED deal MUST succeed with audit entry & immutable terms
  await assertSucceeds(
    aliceDb.collection("dealDesks").doc(handoffDealId).update({
      closingRoomId: handoffRoomId,
      lastActorUid: ALICE_UID,
      lastActorName: "Alice M.",
      lastActorRole: "SELLER",
      auditTrail: [
        a1,
        handoffAuditAccept,
        makeAudit(1, "CLOSING_ROOM_LINKED", ALICE_UID, "Alice M.", "SELLER", "Linked closing room"),
      ],
      updatedAt: pastDate(50),
    })
  );

  // Non-participant CANNOT link closingRoomId
  await assertFails(
    carolDb.collection("dealDesks").doc(handoffDealId).update({
      closingRoomId: handoffRoomId,
      lastActorUid: CAROL_UID,
      lastActorName: "Carol",
      lastActorRole: "BUYER",
      auditTrail: [
        a1,
        handoffAuditAccept,
        makeAudit(1, "CLOSING_ROOM_LINKED", ALICE_UID, "Alice M.", "SELLER", "Linked closing room"),
        makeAudit(1, "CLOSING_ROOM_LINKED", CAROL_UID, "Carol", "BUYER", "Hijack"),
      ],
      updatedAt: pastDate(40),
    })
  );

  // Re-linking to a DIFFERENT closingRoomId MUST fail
  await assertFails(
    bobDb.collection("dealDesks").doc(handoffDealId).update({
      closingRoomId: "room_other_999",
      lastActorUid: BOB_UID,
      lastActorName: "Bob B.",
      lastActorRole: "BUYER",
      auditTrail: [
        a1,
        handoffAuditAccept,
        makeAudit(1, "CLOSING_ROOM_LINKED", ALICE_UID, "Alice M.", "SELLER", "Linked closing room"),
        makeAudit(1, "CLOSING_ROOM_LINKED", BOB_UID, "Bob B.", "BUYER", "Re-link"),
      ],
      updatedAt: pastDate(40),
    })
  );

  // Mutating price during closingRoomId link MUST fail
  await assertFails(
    bobDb.collection("dealDesks").doc(noContDealId).update({
      closingRoomId: `room_dd_${noContDealId}`,
      proposedPriceUsd: 1000,
      remainingBalanceUsd: 1000,
      lastActorUid: BOB_UID,
      lastActorName: "Bob B.",
      lastActorRole: "BUYER",
      auditTrail: [a1, makeAudit(1, "CLOSING_ROOM_LINKED", BOB_UID, "Bob B.", "BUYER", "Tamper")],
      updatedAt: pastDate(40),
    })
  );

  // Closing room creation with valid Deal Desk handoff metadata MUST succeed
  const ddRoomBase = {
    roomId: handoffRoomId,
    roomCode: "CR-CAWA-4321",
    creatorId: ALICE_UID,
    buyerId: BOB_UID,
    sellerId: ALICE_UID,
    participantIds: [ALICE_UID, BOB_UID],
    listingId,
    originStateCode: "CA",
    destinationStateCode: "WA",
    vehicleTitle: "2022 Honda Civic",
    vin: "1HGBH41JXMN109186",
    odometerMiles: 25000,
    odometerBrand: "ACTUAL",
    salePriceUsd: 26000,
    buyerName: "Bob B.",
    sellerName: "Alice M.",
    hasLienholder: false,
    lienPayoffUsd: 0,
    paymentMethodName: "CASHIERS_CHECK",
    completedPaymentIds: [],
    paymentTimestamps: {},
    completedSignatureIds: [],
    signatureTimestamps: {},
    coSignerRequired: false,
    coSignerRoleName: "CO_BUYER",
    coSignerName: "",
    coSignerContact: "",
    coSignerStatusName: "NOT_REQUIRED",
    coSignerTypedSig: "",
    notaryModeName: "NOT_REQUIRED",
    notaryName: "",
    commissionExpiry: "",
    witness1Name: "",
    witness2Name: "",
    confirmedNotPreSigned: false,
    completedChecklistIds: [],
    quizAnswers: {},
    attachedDocSummaries: [],
    completionPercent: 15,
    remainingSignatures: 2,
    estimatedMinutesRemaining: 12,
    roomStatus: "ACTIVE",
    dealDeskId: dealId,
    dealDeskVersionNumber: 1,
    dealDeskAgreedPriceUsd: 26000,
    dealDeskCreditedDepositUsd: 3000,
    dealDeskPickupDateLabel: "Jul 5, 2025",
    dealDeskCleanTitleContingency: true,
    dealDeskHandoffStatus: "LINKED",
    createdAt: pastDate(50),
    updatedAt: pastDate(50),
  };

  await assertSucceeds(aliceDb.collection("closingRooms").doc(handoffRoomId).set(ddRoomBase));

  // Deposit credit exceeding sale price MUST fail
  await assertFails(
    aliceDb.collection("closingRooms").doc("room_dd_bad_dep").set({
      ...ddRoomBase,
      roomId: "room_dd_bad_dep",
      dealDeskCreditedDepositUsd: 30000,
    })
  );

  // Invalid dealDeskHandoffStatus MUST fail
  await assertFails(
    aliceDb.collection("closingRooms").doc("room_dd_bad_status").set({
      ...ddRoomBase,
      roomId: "room_dd_bad_status",
      dealDeskHandoffStatus: "UNKNOWN_STATUS",
    })
  );

  await assertSucceeds(aliceDb.collection("closingRooms").doc(handoffRoomId).delete());
});

test("Closing Room physical handover checklist syncs for participants and rejects outsiders or oversized payloads", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const carolDb = testEnv.authenticatedContext(CAROL_UID).firestore();

  const roomId = "room_handover_1";
  const baseRoom = {
    roomId,
    roomCode: "CR-CANY-1122",
    creatorId: ALICE_UID,
    buyerId: BOB_UID,
    sellerId: ALICE_UID,
    participantIds: [ALICE_UID, BOB_UID],
    originStateCode: "CA",
    destinationStateCode: "NY",
    vehicleTitle: "2021 Toyota Camry",
    vin: "4T1B11HK5MU123456",
    odometerMiles: 31000,
    odometerBrand: "ACTUAL",
    salePriceUsd: 22000,
    buyerName: "Bob B.",
    sellerName: "Alice M.",
    hasLienholder: false,
    lienPayoffUsd: 0,
    paymentMethodName: "CASHIERS_CHECK",
    completedPaymentIds: [],
    paymentTimestamps: {},
    completedSignatureIds: [],
    signatureTimestamps: {},
    coSignerRequired: false,
    coSignerRoleName: "CO_BUYER",
    coSignerName: "",
    coSignerContact: "",
    coSignerStatusName: "NOT_REQUIRED",
    coSignerTypedSig: "",
    notaryModeName: "NOT_REQUIRED",
    notaryName: "",
    commissionExpiry: "",
    witness1Name: "",
    witness2Name: "",
    confirmedNotPreSigned: false,
    completedChecklistIds: [],
    handoverChecklistIds: ["VIN_ODOMETER_CHECK"],
    handoverTimestamps: { VIN_ODOMETER_CHECK: "Seller · Dec 23, 8:00 AM" },
    quizAnswers: {},
    attachedDocSummaries: [],
    completionPercent: 50,
    remainingSignatures: 1,
    estimatedMinutesRemaining: 5,
    roomStatus: "ACTIVE",
    createdAt: pastDate(60),
    updatedAt: pastDate(60),
  };

  // Seller creates room with handover checklist
  await assertSucceeds(aliceDb.collection("closingRooms").doc(roomId).set(baseRoom));

  // Buyer participant updates shared handover checklist
  await assertSucceeds(
    bobDb.collection("closingRooms").doc(roomId).update({
      handoverChecklistIds: ["VIN_ODOMETER_CHECK", "KEYS_HANDED_OVER"],
      handoverTimestamps: {
        VIN_ODOMETER_CHECK: "Seller · Dec 23, 8:00 AM",
        KEYS_HANDED_OVER: "Buyer · Dec 23, 8:10 AM",
      },
      updatedAt: pastDate(30),
    })
  );

  // Outsider Carol CANNOT update handover checklist
  await assertFails(
    carolDb.collection("closingRooms").doc(roomId).update({
      handoverChecklistIds: ["VIN_ODOMETER_CHECK"],
      updatedAt: pastDate(20),
    })
  );

  // Oversized handoverChecklistIds (> 20) MUST fail
  await assertFails(
    bobDb.collection("closingRooms").doc(roomId).update({
      handoverChecklistIds: Array.from({ length: 21 }, (_, i) => `STEP_${i}`),
      updatedAt: pastDate(10),
    })
  );

  // Oversized handoverTimestamps (> 20 keys) MUST fail
  const oversizedMap = {};
  for (let i = 0; i < 21; i++) oversizedMap[`STEP_${i}`] = "now";
  await assertFails(
    bobDb.collection("closingRooms").doc(roomId).update({
      handoverTimestamps: oversizedMap,
      updatedAt: pastDate(10),
    })
  );

  await assertSucceeds(aliceDb.collection("closingRooms").doc(roomId).delete());
});

test("Dealerships enforce public active discovery, owner-only mutations, and listing dealerId ownership", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const ts = pastDate(5000);

  const validDealerPayload = {
    dealerId: ALICE_UID,
    ownerUid: ALICE_UID,
    name: "Bayview Certified Auto",
    city: "San Francisco, CA",
    streetAddress: "1450 Van Ness Ave",
    latitude: 37.7892,
    longitude: -122.4219,
    phone: "(415) 555-0192",
    hoursLabel: "Mon-Sat 9:00 AM - 7:00 PM",
    warrantySummary: "90-Day / 3,000-mi Powertrain Warranty",
    warrantyMonths: 3,
    specialtyMakes: ["Toyota", "Honda", "Hyundai"],
    description: "Family-owned independent dealer offering inspected pre-owned cars.",
    verifiedDealer: true,
    active: true,
    createdAt: ts,
    updatedAt: ts,
  };

  // Unauthenticated cannot read or write dealerships
  await assertFails(unauthDb.collection("dealerships").doc(ALICE_UID).get());
  await assertFails(unauthDb.collection("dealerships").where("active", "==", true).get());
  await assertFails(unauthDb.collection("dealerships").doc(ALICE_UID).set(validDealerPayload));

  // Bob cannot create Alice's dealership document
  await assertFails(bobDb.collection("dealerships").doc(ALICE_UID).set(validDealerPayload));

  // Alice creates her dealership storefront
  await assertSucceeds(aliceDb.collection("dealerships").doc(ALICE_UID).set(validDealerPayload));

  // Signed-in Bob can read active dealerships (matching Kotlin query where active == true)
  await assertSucceeds(bobDb.collection("dealerships").where("active", "==", true).get());
  await assertSucceeds(bobDb.collection("dealerships").doc(ALICE_UID).get());

  // Unfiltered dealerships list must be rejected
  await assertFails(bobDb.collection("dealerships").get());

  // Bob cannot edit or delete Alice's dealership
  await assertFails(
    bobDb.collection("dealerships").doc(ALICE_UID).update({
      warrantySummary: "Tampered Warranty",
      updatedAt: pastDate(1000),
    })
  );
  await assertFails(bobDb.collection("dealerships").doc(ALICE_UID).delete());

  // Alice updates her dealership warranty and hours while preserving createdAt/ownerUid
  await assertSucceeds(
    aliceDb.collection("dealerships").doc(ALICE_UID).update({
      warrantySummary: "6-Month / 6,000-mi Limited Warranty",
      warrantyMonths: 6,
      updatedAt: pastDate(1000),
    })
  );

  // Alice can post a listing tagged with her own dealership ID
  await assertSucceeds(
    aliceDb.collection("listings").doc("dealer_car_1").set(
      validListingPayload(ALICE_UID, {
        sellerType: "DEALER",
        dealerId: ALICE_UID,
        dealerName: "Bayview Certified Auto",
        dealerWarrantyLabel: "6-Month / 6,000-mi Limited Warranty",
      })
    )
  );

  // Bob CANNOT spoof Alice's dealerId on his own listing
  await assertFails(
    bobDb.collection("listings").doc("spoof_dealer_car").set(
      validListingPayload(BOB_UID, {
        sellerType: "DEALER",
        dealerId: ALICE_UID,
        dealerName: "Bayview Certified Auto",
      })
    )
  );
});

test("Guided listing gallery subcollection supports atomic batch create, public active reads, seller edits/deletes, and rejects non-owners or invalid slot IDs", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const ts = pastDate(5000);
  const listingId = "gallery_car_1";

  // Atomic batch create: parent listing + 2 guided gallery slots
  const createBatch = aliceDb.batch();
  createBatch.set(
    aliceDb.collection("listings").doc(listingId),
    validListingPayload(ALICE_UID, {
      photoCount: 2,
      gallerySlotKeys: ["COVER_FRONT", "ODOMETER_DASH"],
    })
  );
  createBatch.set(
    aliceDb.collection("listings").doc(listingId).collection("gallery").doc("COVER_FRONT"),
    {
      slotId: "COVER_FRONT",
      listingId,
      sellerId: ALICE_UID,
      slotKey: "COVER_FRONT",
      slotLabel: "Front 3/4 Cover",
      sortOrder: 0,
      photoBase64: "ZmFrZV9mcm9udF9qcGVn",
      createdAt: ts,
      updatedAt: ts,
    }
  );
  createBatch.set(
    aliceDb.collection("listings").doc(listingId).collection("gallery").doc("ODOMETER_DASH"),
    {
      slotId: "ODOMETER_DASH",
      listingId,
      sellerId: ALICE_UID,
      slotKey: "ODOMETER_DASH",
      slotLabel: "Odometer & Dash",
      sortOrder: 3,
      photoBase64: "ZmFrZV9vZG9tZXRlcl9qcGVn",
      createdAt: ts,
      updatedAt: ts,
    }
  );
  await assertSucceeds(createBatch.commit());

  // Unauthenticated reads fail; signed-in buyer Bob can list gallery slots
  await assertFails(unauthDb.collection("listings").doc(listingId).collection("gallery").get());
  await assertSucceeds(bobDb.collection("listings").doc(listingId).collection("gallery").get());

  // Buyer Bob cannot create, overwrite, or delete Alice's gallery slots
  await assertFails(
    bobDb.collection("listings").doc(listingId).collection("gallery").doc("REAR_SIDE").set({
      slotId: "REAR_SIDE",
      listingId,
      sellerId: BOB_UID,
      slotKey: "REAR_SIDE",
      slotLabel: "Rear & Side",
      sortOrder: 1,
      photoBase64: "aGlqYWNr",
      createdAt: ts,
      updatedAt: ts,
    })
  );
  await assertFails(
    bobDb.collection("listings").doc(listingId).collection("gallery").doc("COVER_FRONT").delete()
  );

  // Invalid slotId rejected even for owner
  await assertFails(
    aliceDb.collection("listings").doc(listingId).collection("gallery").doc("INVALID_SLOT").set({
      slotId: "INVALID_SLOT",
      listingId,
      sellerId: ALICE_UID,
      slotKey: "INVALID_SLOT",
      slotLabel: "Other",
      sortOrder: 0,
      photoBase64: "ZmFrZQ==",
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Seller Alice can update existing slot photo and delete an extra slot
  await assertSucceeds(
    aliceDb.collection("listings").doc(listingId).collection("gallery").doc("ODOMETER_DASH").update({
      photoBase64: "dXBkYXRlZF9vZG9tZXRlcl9qcGVn",
      updatedAt: pastDate(1000),
    })
  );
  await assertSucceeds(
    aliceDb.collection("listings").doc(listingId).collection("gallery").doc("ODOMETER_DASH").delete()
  );
});

test("TestDriveAppointments enforce participant isolation, buyer-only create, counterparty confirm, reschedule, decline/cancel, and completion", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const carolDb = testEnv.authenticatedContext(CAROL_UID).firestore();
  const ts = pastDate(5000);
  const listingId = "test_drive_car_1";
  const apptId = `${listingId}_${BOB_UID}`;

  await assertSucceeds(
    aliceDb.collection("listings").doc(listingId).set(
      validListingPayload(ALICE_UID, {
        sellerType: "DEALER",
        dealerId: ALICE_UID,
        dealerName: "Bayview Certified Auto",
      })
    )
  );

  const validApptCreate = {
    appointmentId: apptId,
    listingId,
    vehicleTitle: "2023 Hyundai Ioniq 5 SEL AWD",
    listingPrice: 32900,
    dealerId: ALICE_UID,
    dealerName: "Bayview Certified Auto",
    buyerId: BOB_UID,
    buyerName: "Bob B.",
    sellerId: ALICE_UID,
    sellerName: "Alice M.",
    participantIds: [BOB_UID, ALICE_UID],
    scheduledDateLabel: "Sat, Dec 27",
    timeWindowLabel: "11:00 AM - 11:45 AM",
    meetupLocation: "1450 Van Ness Ave, San Francisco, CA",
    buyerNote: "Looking forward to checking highway range and trunk space.",
    responseNote: "",
    hasTradeIn: true,
    tradeInSummary: "2018 Honda Civic EX · est. $12,400",
    status: "REQUESTED",
    lastProposedByUid: BOB_UID,
    lastProposedByRole: "BUYER",
    createdAt: ts,
    updatedAt: ts,
  };

  // Unauthenticated & non-buyer/outsider create blocked
  await assertFails(unauthDb.collection("testDriveAppointments").doc(apptId).set(validApptCreate));
  await assertFails(carolDb.collection("testDriveAppointments").doc(apptId).set(validApptCreate));
  await assertFails(
    bobDb.collection("testDriveAppointments").doc(apptId).set({
      ...validApptCreate,
      status: "CONFIRMED",
      confirmedAt: ts,
    })
  );

  // Buyer Bob creates appointment request
  await assertSucceeds(
    bobDb.collection("testDriveAppointments").doc(apptId).set(validApptCreate)
  );

  // Carol cannot read or list
  await assertFails(carolDb.collection("testDriveAppointments").doc(apptId).get());
  await assertFails(carolDb.collection("testDriveAppointments").get());

  // Buyer & Dealer can list via participantIds array-contains
  await assertSucceeds(
    aliceDb.collection("testDriveAppointments").where("participantIds", "array-contains", ALICE_UID).get()
  );
  await assertSucceeds(
    bobDb.collection("testDriveAppointments").where("participantIds", "array-contains", BOB_UID).get()
  );

  // Buyer CANNOT self-confirm own proposal
  await assertFails(
    bobDb.collection("testDriveAppointments").doc(apptId).update({
      status: "CONFIRMED",
      responseNote: "Self-approved",
      confirmedAt: pastDate(1000),
      updatedAt: pastDate(1000),
    })
  );

  // Dealer Alice reschedules time window -> lastProposedByUid becomes ALICE
  await assertSucceeds(
    aliceDb.collection("testDriveAppointments").doc(apptId).update({
      scheduledDateLabel: "Sun, Dec 28",
      timeWindowLabel: "2:00 PM - 2:45 PM",
      meetupLocation: "1450 Van Ness Ave, San Francisco, CA",
      buyerNote: validApptCreate.buyerNote,
      responseNote: "Sat morning is booked; Sunday 2 PM works great!",
      hasTradeIn: true,
      tradeInSummary: validApptCreate.tradeInSummary,
      status: "RESCHEDULED",
      lastProposedByUid: ALICE_UID,
      lastProposedByRole: "SELLER",
      confirmedAt: null,
      updatedAt: pastDate(1200),
    })
  );

  // Buyer Bob confirms dealer's rescheduled time -> CONFIRMED
  await assertSucceeds(
    bobDb.collection("testDriveAppointments").doc(apptId).update({
      status: "CONFIRMED",
      responseNote: "Confirmed for Sunday at 2 PM.",
      confirmedAt: pastDate(800),
      updatedAt: pastDate(800),
    })
  );

  // Dealer marks test drive COMPLETED -> terminal lock prevents future edits
  await assertSucceeds(
    aliceDb.collection("testDriveAppointments").doc(apptId).update({
      status: "COMPLETED",
      responseNote: "Completed test drive and trade-in walkaround.",
      completedAt: pastDate(400),
      updatedAt: pastDate(400),
    })
  );

  await assertFails(
    bobDb.collection("testDriveAppointments").doc(apptId).update({
      status: "CANCELLED",
      responseNote: "Late cancel",
      confirmedAt: null,
      updatedAt: pastDate(100),
    })
  );
});




