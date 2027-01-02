package com.crystalgui.application.state;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.Executor;

import org.junit.After;
import org.junit.Before;
import org.junit.Test;

import com.crystalgraphics.net.object.CgNetCall;
import com.crystalgraphics.net.object.CgNetField;
import com.crystalgraphics.net.object.CgNetObject;
import com.crystalgraphics.net.object.CgNetTestRig;
import com.crystalgraphics.net.object.CgNetType;
import com.crystalgraphics.serialization.CgCodecs;
import com.crystalgraphics.serialization.CgObjectCodec;
import com.crystalgui.core.property.Property;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotSame;
import static org.junit.Assert.assertTrue;

/** A networked object's copy on an application's thread: one hop a frame, values crossing, drafts. */
public class ReplicaTest {

    public static class Pet {
        public int a, b;
        public int health = 10;
        public String name = "Puar";
        public final List<String> tricks = new ArrayList<>();
        public static final CgObjectCodec<Pet> CODEC = CgCodecs.fieldsOf(Pet.class).range("health", 0, 100).build();
    }

    static final CgNetCall<Integer, Integer> FEED = CgNetCall.of("feed", CgCodecs.INT, CgCodecs.INT);
    static final CgNetType<Pet> PET = CgNetType.define("test:replica/pet", Pet.CODEC).calls(FEED).build();
    static final StateKey<Pet> MOTHER = StateKey.of("mother", PET), FATHER = StateKey.of("father", PET);

    /** The application's thread, drained by hand: each post is one task. */
    private final ArrayDeque<Runnable> posted = new ArrayDeque<>();
    private final Executor sequence = posted::add;
    private final Executor client = Runnable::run;
    private CgNetTestRig rig;
    private final List<String> edits = new ArrayList<>();
    private int fed;

    @Before
    public void setUp() {
        rig = CgNetTestRig.of(1);
        PET.afterEdit((pet, player) -> edits.add("edit"));
        PET.onCall(FEED, (pet, player, amount, reply) -> {
            fed++;
            if (amount < 0) reply.fail("test/not_food");
            else reply.ok(pet.health += amount);
        });
        rig.tick(25);
    }

    @After
    public void tearDown() {
        rig.close();
    }

    private int drain() {
        int n = 0;
        while (!posted.isEmpty()) {
            posted.poll().run();
            n++;
        }
        return n;
    }

    private Replica<Pet> replicaOf(Pet pet, StateKey<Pet> key) {
        PET.over(pet).watch(rig.client(0).id());
        rig.tick(3);
        Replica<Pet> replica = Replica.of(key, sequence, client);
        CgNetObject mine = null;
        for (CgNetObject o : rig.client(0).visible(PET)) if (PET.instance(o) != null && PET.instance(o).name.equals(pet.name)) mine = o;
        replica.bind(mine);
        drain();
        return replica;
    }

    @SuppressWarnings("unchecked")
    private static <V> CgNetField<V> field(String key) {
        return (CgNetField<V>) PET.field(key);
    }

    @Test
    public void aTicksChangesLandOnceInFieldOrderBeforeAnyListenerAndAQuietTickPostsNothing() {
        Pet pet = new Pet();
        Replica<Pet> replica = replicaOf(pet, StateKey.of(PET));
        assertTrue(replica.present().get());
        Property<Integer> a = replica.value(field("a"));
        Property<Integer> b = replica.value(field("b"));
        List<String> heard = new ArrayList<>();
        a.changed.connect((was, now) -> heard.add("a=" + now + " b=" + b.get()));
        b.changed.connect((was, now) -> heard.add("b=" + now));

        pet.a = 1;
        pet.b = 2;
        rig.tick(2);
        assertEquals("one post for the tick", 1, drain());
        assertEquals("a's listener already reads b's new value", List.of("a=1 b=2", "b=2"), heard);

        rig.tick(5);
        assertEquals("a quiet tick posts nothing", 0, drain());
    }

    @Test
    public void aValueUpdatedInPlaceOnTheClientIsNeverSeenByTheDocument() {
        Pet pet = new Pet();
        pet.tricks.add("roll");
        Replica<Pet> replica = replicaOf(pet, StateKey.of(PET));
        Property<List<String>> tricks = replica.value(p -> p.tricks);
        List<String> held = tricks.get();
        Pet clientCopy = PET.instance(rig.client(0).visible(PET).get(0));
        assertNotSame("never the client thread's instance", clientCopy.tricks, held);

        pet.tricks.add("beg");
        rig.tick(2);
        assertEquals("the client's list moved in place; the document's has not yet", List.of("roll"), tricks.get());
        drain();
        assertEquals(List.of("roll", "beg"), tricks.get());
    }

    @Test
    public void anEditedValueNeverJumpsBackOverALaggyLine() {
        Pet pet = new Pet();
        Replica<Pet> replica = replicaOf(pet, StateKey.of(PET));
        rig.latencyTicks(4);                                   // 200 ms each way
        rig.tick(10);
        drain();
        Property<Integer> health = replica.edited(p -> p.health, (p, v) -> p.health = v);
        int last = health.get();
        for (int v = 11; v <= 30; v++) {
            health.set(v);
            rig.tick(1);
            drain();
            assertTrue("moved back to " + health.get() + " after " + last, health.get() >= last);
            last = health.get();
        }
        rig.tick(20);
        drain();
        assertEquals(30, (int) health.get());
        assertEquals("the last value sent is the server's", 30, pet.health);
    }

    @Test
    public void aRepliesPendingLastsFromTheCallToItsAnswerOrRefusal() {
        Pet pet = new Pet();
        Replica<Pet> replica = replicaOf(pet, StateKey.of(PET));
        Replica.Asked<Integer> asked = replica.call(FEED, 5);
        assertTrue(asked.pending().get());
        // a button disabled while pending: a second press sends nothing
        if (!asked.pending().get()) replica.call(FEED, 5);
        rig.tick(3);
        drain();
        assertFalse(asked.pending().get());
        assertEquals(1, fed);
        int[] answer = {-1};
        asked.reply().then(v -> answer[0] = v);
        assertEquals(15, answer[0]);

        Replica.Asked<Integer> refused = replica.call(FEED, -1);
        rig.tick(3);
        drain();
        assertFalse("a refusal ends it too", refused.pending().get());
        String[] why = {null};
        refused.reply().onError(error -> why[0] = error.code());
        assertEquals("test/not_food", why[0]);
    }

    @Test
    public void twoStatesOfOneTypeUnderTwoKeysReadApart() {
        Pet bulma = new Pet();
        bulma.name = "Bulma's";
        bulma.health = 40;
        Pet goku = new Pet();
        goku.name = "Goku's";
        goku.health = 90;
        Replica<Pet> mother = replicaOf(bulma, MOTHER);
        Replica<Pet> father = replicaOf(goku, FATHER);
        assertEquals("mother", mother.key().name());
        assertEquals(40, (int) mother.value(p -> p.health).get());
        assertEquals(90, (int) father.value(p -> p.health).get());
    }

    @Test
    public void aDraftUndoesAFieldRevertsToItsStartAndCommitsInOneRequest() {
        Pet pet = new Pet();
        Replica<Pet> replica = replicaOf(pet, StateKey.of(PET));
        Draft<Pet> draft = replica.draft();
        Property<String> name = draft.value(p -> p.name, (p, v) -> p.name = v);
        Property<Integer> health = draft.value(p -> p.health, (p, v) -> p.health = v);
        name.set("Oolong");
        health.set(50);
        draft.history().undo();
        assertEquals("Ctrl+Z undoes the last field", 10, (int) health.get());
        assertEquals("Oolong", name.get());
        draft.revert();
        assertEquals("revert returns to the start", "Puar", name.get());
        rig.tick(3);
        assertEquals("nothing was sent", "Puar", pet.name);

        name.set("Oolong");
        health.set(60);
        boolean[] done = {false};
        draft.commit().then(ok -> done[0] = true);
        rig.tick(4);
        drain();
        assertTrue(done[0]);
        assertEquals("Oolong", pet.name);
        assertEquals(60, pet.health);
        assertEquals("one request", List.of("edit"), edits);
    }

    @Test
    public void aDraftCommitsOnlyWhatItChanged() {
        Pet pet = new Pet();
        Replica<Pet> replica = replicaOf(pet, StateKey.of(PET));
        Draft<Pet> draft = replica.draft();
        Property<String> name = draft.value(p -> p.name, (p, v) -> p.name = v);
        Property<Integer> health = draft.value(p -> p.health, (p, v) -> p.health = v);

        pet.health = 77;                                      // somebody else's change, after the draft was taken
        rig.tick(3);
        drain();
        name.set("Oolong");
        draft.commit();
        rig.tick(4);
        drain();
        assertEquals("Oolong", pet.name);
        assertEquals(77, pet.health);

        pet.name = "Pilaf";                                   // and over what this draft already sent
        rig.tick(3);
        drain();
        health.set(60);
        draft.commit();
        rig.tick(4);
        drain();
        assertEquals("Pilaf", pet.name);
        assertEquals(60, pet.health);
    }

    @Test
    public void anEditTheServerRefusesIsRejectedWithItsReason() {
        Pet pet = new Pet();
        Replica<Pet> replica = replicaOf(pet, StateKey.of(PET));
        Property<Integer> health = replica.edited(p -> p.health, (p, v) -> p.health = v);
        List<String> rejected = new ArrayList<>();
        health.rejected.connect(rejected::add);
        health.set(500);                                       // outside its range
        rig.tick(4);
        drain();
        assertEquals(List.of("net/out_of_range"), rejected);
        assertEquals(10, pet.health);
    }
}
