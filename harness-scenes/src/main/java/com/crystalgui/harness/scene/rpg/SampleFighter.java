package com.crystalgui.harness.scene.rpg;

import java.util.List;

import com.crystalgui.core.signal.Signal;

/**
 * The character the {@code rpg-console} scene shows: RPG-Core's attributes, resources and stats, with typed-in numbers.
 * Buying an attribute spends its points, as the server would.
 */
final class SampleFighter {

    static final int CAP = 100;
    private static final int COST_PER_POINT = 45;

    /** One of {@code CoreAttributes}, in its registered colour. */
    static final class Attribute {
        final String alias, name;
        final int argb;
        /** {@link #xp} is what training this one alone has earned toward its next point. */
        int value, xp;
        private final int first;

        Attribute(String alias, String name, int argb, int value, int xp) {
            this.alias = alias;
            this.name = name;
            this.argb = argb;
            this.value = this.first = value;
            this.xp = xp;
        }

        int xpNeeded() {
            return value * 10;
        }
    }

    record Resource(String name, int value, int max, String regen) {
    }

    record Stat(String name, String value) {
    }

    final String name = System.getProperty("crystalgui.rpg.name", "Goku"), race = "Saiyan", rank = "Low Class";
    final int level = 24;
    final List<Attribute> attributes = List.of(
            new Attribute("STR", "Strength", 0xFFFF0000, 82, 610), new Attribute("CON", "Constitution", 0xFFFF6A00, 64, 145),
            new Attribute("DEX", "Dexterity", 0xFFFFD800, 71, 480), new Attribute("WIL", "Willpower", 0xFF00FF77, 48, 90),
            new Attribute("SPI", "Spirit", 0xFFB200FF, 88, 790), new Attribute("FOC", "Focus", 0xFF00FFFF, 57, 260));
    final List<Resource> resources = List.of(
            new Resource("Health", 1860, 2400, "6 a second"), new Resource("Energy", 3120, 3400, "14 a second"),
            new Resource("Stamina", 540, 900, "22 a second"), new Resource("Mobility", 100, 100, "5 a second"),
            new Resource("Posture", 210, 250, "4 a second"), new Resource("Battle Spirit", 64, 100, "1 a second"),
            new Resource("Release", 50, 100, "5 a second"));
    final List<Stat> stats = List.of(
            new Stat("Melee Power", "318"), new Stat("Energy Power", "402"),
            new Stat("Speed", "124%"), new Stat("Combat Speed", "108%"), new Stat("Defense", "265"),
            new Stat("Passive Defense", "88"), new Stat("Toughness", "142"), new Stat("Resistance", "31%"),
            new Stat("Physique", "212"), new Stat("Tone", "74"), new Stat("Scale", "100%"));

    /** After the points or an attribute changed. */
    final Signal.Action changed = new Signal.Action();
    private static final int POINTS = 1340;
    int points = POINTS;

    int cost(int amount) {
        return amount * COST_PER_POINT;
    }

    /** How much of {@code amount} still fits under the cap. */
    int gain(Attribute attribute, int amount) {
        return Math.min(amount, CAP - attribute.value);
    }

    boolean canBuy(Attribute attribute, int amount) {
        int gain = gain(attribute, amount);
        return gain > 0 && cost(gain) <= points;
    }

    void buy(Attribute attribute, int amount) {
        if (!canBuy(attribute, amount)) return;
        int gain = gain(attribute, amount);
        points -= cost(gain);
        attribute.value += gain;
        changed.emit();
    }

    /** As it began, nothing bought. */
    void reset() {
        points = POINTS;
        for (Attribute a : attributes) a.value = a.first;
        changed.emit();
    }

    /** The battle power with {@code amount} more of an attribute. */
    int battlePower(int amount) {
        int sum = amount;
        for (Attribute a : attributes) sum += a.value;
        return sum * 36;
    }
}
