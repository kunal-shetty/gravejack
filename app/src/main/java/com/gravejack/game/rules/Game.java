package com.gravejack.game.rules;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.EnumMap;
import java.util.EnumSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/** The state of one run and every action the player can take. No Android code lives in this package. */
public final class Game {
    /** Dusk goal for each night: the main difficulty dial. */
    private static final int[] GOALS = {260, 850, 2800, 9000, 26000};
    private static final double[] WATCH_FACTOR = {1, 1.5, 2.1};
    private static final double ENDLESS = 3.2;

    public static final String[] WATCHES = {"Dusk", "Midnight", "The Reaper"};
    public static final String[] MOONS = {"New moon", "Waxing moon", "Full moon", "Waning moon"};
    public static final String[] MOON_EFFECTS = {"no effect", "+20 bones", "×1.5 curse", "+2 coins"};
    public static final int STORM = 2, FULL_MOON = 2;
    public static final int NIGHTS = 5, MAX_LOST = 10, JUDGE_MIN = 3, FUSE_COST = 8, CHARM_SLOTS = 5, POCKETS = 2;

    public enum Screen { ROUND, WON, LOST, SHOP }

    /**
     * A daily run is the one scored attempt at a day's deal. Practice is any later try at the same deal.
     * An endless run has no last night, only a record.
     */
    public enum Mode { NORMAL, DAILY, PRACTICE, ENDLESS }

    public static final class PayLine {
        public final String label;
        public final int coins;

        PayLine(String label, int coins) {
            this.label = label;
            this.coins = coins;
        }
    }

    /** Each tier keeps every rule of the tiers below it. */
    public static final String[] TIERS = {
            "The standard bargain",
            "Souls owed rise by 20%",
            "Interest stops at 2 coins",
            "The Reaper brings one more rule",
            "Unused plays pay nothing",
            "Only 4 relic slots"};

    // The run
    public Mode mode = Mode.NORMAL;
    /** The day a daily or practice run belongs to, as year-month-day, or empty. */
    public String date = "";
    /** Every soul earned in this run. */
    public long souls;
    public int tier = 1;
    public DeckType deckType = DeckType.STANDARD;
    /** Position in the guided first round, or -1 when it isn't running. */
    public int lesson = -1;
    public int night = 1, watch, coins = 4, moon, nextId;
    public final List<Card> deck = new ArrayList<>();
    public final List<Charm> charms = new ArrayList<>();
    public final List<ItemType> pocket = new ArrayList<>();
    /** Relics the player has not unlocked, which this run never offers. */
    public final Set<CharmType> locked = EnumSet.noneOf(CharmType.class);
    /** Dusts and pocket items used at some point in this run. */
    public final Set<DustType> usedDusts = EnumSet.noneOf(DustType.class);
    public final Set<ItemType> usedItems = EnumSet.noneOf(ItemType.class);
    public final Map<HandType, Integer> levels = new EnumMap<>(HandType.class);
    public final Map<HandType, Integer> timesPlayed = new EnumMap<>(HandType.class);
    public final Set<StormType> storms = EnumSet.noneOf(StormType.class);
    /** What endless play has changed, or null. */
    public TwistType twist;
    public int stormSuit;
    /** The suit the Tailor has picked for this play. */
    public int bareSuit;
    public long best;
    public HandType bestType = HandType.HIGH;
    public boolean sortBySuit, cleared;
    public Screen screen = Screen.ROUND;

    // The current round
    public long score, goal;
    public int plays, swaps, handSize, bonusBones;
    public double bonusTimes = 1;
    /** Hands played this round, and what the first one paid. */
    public int made;
    public long firstScore;
    public boolean calm;
    public HandType jinx = HandType.HIGH;
    public final Set<HandType> used = EnumSet.noneOf(HandType.class);
    public final List<Card> hand = new ArrayList<>(), draw = new ArrayList<>();

    // The current market
    public final List<Offer> stock = new ArrayList<>();
    public int restockCost = 3;
    public boolean fusedHere;
    /** A dust that is paid for but not used yet, and the cards it may be used on. */
    public int pendingDust = -1;
    public final List<Integer> pendingCards = new ArrayList<>();

    /** The whole run follows from this number and the player's actions. */
    public final long seed;
    /**
     * Separate streams of chance, so using one never disturbs another. Each starts again from the seed:
     * dealing every round, the market every visit and the Reaper every night. What a player does in one
     * round therefore never changes the luck of the next.
     */
    public final Rng dealing = new Rng(0), market = new Rng(0), reaping = new Rng(0);

    /** An empty shell, for loading a save. Use {@link #newRun} to start playing. */
    public Game(long seed) {
        this.seed = seed;
    }

    public static Game newRun(long seed) {
        return newRun(seed, 1);
    }

    public static Game newRun(long seed, int tier) {
        return newRun(seed, tier, DeckType.STANDARD);
    }

    public static Game newRun(long seed, int tier, DeckType deck) {
        return newRun(seed, tier, deck, EnumSet.noneOf(CharmType.class));
    }

    public static Game newRun(long seed, int tier, DeckType deck, Set<CharmType> locked) {
        Game g = new Game(seed);
        g.locked.addAll(locked);
        g.tier = tier;
        g.deckType = deck;
        g.restart(g.dealing, 4);
        deck.fill(g, g.dealing);
        if (deck == DeckType.HOLLOW) {
            List<CharmType> gifts = new ArrayList<>();
            // A mirror alone would be no gift
            for (CharmType t : CharmType.values()) if (!t.cursed() && t != CharmType.MIRROR && !locked.contains(t)) gifts.add(t);
            g.restart(g.market, 5);
            g.charms.add(new Charm(g.market.pick(gifts)));
        }
        g.rollStorm();
        g.startRound();
        return g;
    }

    /** A normal first-tier run whose opening round is stacked for teaching: two kings to start with. */
    public static Game newLesson(long seed) {
        Game g = newRun(seed);
        g.lesson = 0;
        g.goal = 150;
        g.draw.addAll(g.hand);
        g.hand.clear();
        // Dealt from the end: K K 9 7 6 4 3 2, no flush and no straight. The next cards give another pair.
        int[][] order = {{13, 0}, {13, 1}, {9, 2}, {7, 3}, {6, 0}, {4, 1}, {3, 2}, {2, 3}, {12, 0}, {12, 1}, {9, 0}, {9, 3}};
        for (int i = order.length - 1; i >= 0; i--)
            for (Card c : g.deck)
                if (c.rank == order[i][0] && c.suit == order[i][1]) {
                    g.draw.remove(c);
                    g.draw.add(c);
                }
        g.fill();
        return g;
    }

    // ---- Lookups ----

    public int charmSlots() {
        return CHARM_SLOTS - (tier >= 6 ? 1 : 0) - (deckType == DeckType.HOLLOW ? 1 : 0);
    }

    /** The fewest cards a deck may be cut down to. */
    public int minDeck() {
        return deckType.size() - MAX_LOST;
    }

    public int level(HandType t) {
        return levels.getOrDefault(t, 1);
    }

    public int count(CharmType type) {
        int n = 0;
        for (Charm c : charms) for (Charm p : c.parts()) if (p.type == type) n++;
        return n;
    }

    public boolean storm(StormType s) {
        return watch == STORM && !calm && storms.contains(s);
    }

    public boolean moonOff() {
        return storm(StormType.CLOUD) || count(CharmType.XEYE) > 0;
    }

    public boolean fogged(Card c) {
        return storm(StormType.FOG) && c.suit == stormSuit;
    }

    /** True for cards of the suit the Tailor has picked. They score, but give no bones of their own. */
    public boolean bare(Card c) {
        return storm(StormType.TAILOR) && c.suit == bareSuit;
    }

    /** The named Reaper who holds this night, or null on a night that belongs to Death himself. */
    public StormType reaper() {
        for (StormType s : storms) if (s.named()) return s;
        return null;
    }

    /** Tonight's Reaper rules, with a named Reaper's own rule first. */
    public List<StormType> rules() {
        List<StormType> out = new ArrayList<>(storms);
        out.sort((a, b) -> Boolean.compare(b.named(), a.named()));
        return out;
    }

    /** True while the Quiet One keeps the goal to himself. */
    public boolean goalHidden() {
        return storm(StormType.QUIET) && (screen == Screen.SHOP || screen == Screen.ROUND && plays > 1);
    }

    /** False when a Reaper would refuse a hand of this many cards. */
    public boolean canPlay(int cards) {
        return cards > 0 && (!storm(StormType.JUDGE) || cards >= Math.min(JUDGE_MIN, hand.size()));
    }

    public HandType favourite() {
        HandType top = HandType.HIGH;
        for (HandType h : HandType.values())
            if (timesPlayed.getOrDefault(h, 0) > timesPlayed.getOrDefault(top, 0)) top = h;
        return top;
    }

    public long goalNow() {
        double v = night <= NIGHTS ? GOALS[night - 1] : GOALS[NIGHTS - 1] * Math.pow(ENDLESS, night - NIGHTS);
        double t = v * WATCH_FACTOR[watch] * (tier >= 2 ? 1.2 : 1) * deckType.debt * Math.pow(1.25, count(CharmType.XDEBT)) * (twist == TwistType.SHADOWS ? 1.25 : 1);
        double p = Math.pow(10, Math.max(1, Math.floor(Math.log10(t)) - 1));
        return Math.round(Math.round(t / p) * p);
    }

    public int baseBones(HandType t) {
        int w = t.bonesAt(level(t));
        return storm(StormType.DAMP) ? (w + 1) / 2 : w;
    }

    public int baseCurse(HandType t) {
        int f = t.curseAt(level(t));
        return storm(StormType.DAMP) ? (f + 1) / 2 : f;
    }

    public boolean daily() {
        return mode == Mode.DAILY || mode == Mode.PRACTICE;
    }

    /** True while the run stands at its final victory, with nothing left to play unless it goes on. */
    public boolean won() {
        return screen == Screen.WON && finalWin();
    }

    /** True in an endless run, and in any other run once it goes on past its victory. */
    public boolean endless() {
        return mode == Mode.ENDLESS || night > NIGHTS;
    }

    public String moonEffect() {
        return twist != TwistType.MOON ? MOON_EFFECTS[moon] : moon == FULL_MOON ? "×3 curse" : "no effect";
    }

    public int price(Offer o) {
        return o.cost() + (twist == TwistType.FAIR ? 1 : 0);
    }

    /** Whole nights survived so far. */
    public int nightsSurvived() {
        return screen == Screen.WON && watch == STORM ? night : night - 1;
    }

    public Card card(int id) {
        for (Card c : deck) if (c.id == id) return c;
        return null;
    }

    /** Starts a stream again for this point in the run. Every stream gets its own salt. */
    private void restart(Rng stream, int salt) {
        stream.state = Rng.seed(seed, night * 100L + watch * 10L + salt);
    }

    // ---- A round ----

    private void rollStorm() {
        restart(reaping, 1);
        List<StormType> pool = new ArrayList<>();
        StormType named = night == 1 ? null : namedFor(night);
        for (StormType s : StormType.values())
            if (s.ordinal() < StormType.LONG.ordinal() && !storms.contains(s)
                    && !(s == StormType.STILL && named == StormType.COLLECTOR)) pool.add(s); // no swaps would leave him nothing to take
        reaping.shuffle(pool);
        storms.clear();
        int others = night == 2 ? 0 : night > NIGHTS ? 2 : 1;
        storms.addAll(pool.subList(0, others + (tier >= 4 ? 1 : 0)));
        if (named != null) storms.add(named);
        if (night == NIGHTS) storms.add(StormType.LONG);
        stormSuit = reaping.pick(suits());
        if (endless() && night % 3 == 0) twist = twistFor(night);
    }

    /** The named Reapers take turns in an order set by the seed, so none comes back until all have been. */
    private StormType namedFor(int night) {
        List<StormType> order = new ArrayList<>();
        for (StormType s : StormType.values()) if (s.named()) order.add(s);
        new Rng(Rng.seed(seed, 6)).shuffle(order);
        return order.get((night - 2) % order.size());
    }

    private TwistType twistFor(int night) {
        List<TwistType> order = new ArrayList<>(Arrays.asList(TwistType.values()));
        new Rng(Rng.seed(seed, 7)).shuffle(order);
        return order.get((night / 3 - 1) % order.size());
    }

    /** The suits in the deck, in a fixed order. */
    private List<Integer> suits() {
        List<Integer> out = new ArrayList<>();
        for (int s = 0; s < 4; s++) for (Card c : deck) if (c.suit == s) {
            out.add(s);
            break;
        }
        return out;
    }

    /** The Tailor moves on to another suit. */
    private void cutSuit() {
        List<Integer> suits = suits();
        if (suits.size() > 1) suits.remove((Integer) bareSuit);
        bareSuit = reaping.pick(suits);
    }

    public void startRound() {
        screen = Screen.ROUND;
        calm = false;
        score = 0;
        goal = goalNow();
        jinx = favourite();
        bonusBones = 0;
        bonusTimes = 1;
        made = 0;
        firstScore = 0;
        used.clear();
        if (storm(StormType.TAILOR)) cutSuit();
        plays = 4 + count(CharmType.CLOCK) - count(CharmType.XBELL) - (twist == TwistType.VEIL ? 1 : 0);
        swaps = storm(StormType.STILL) ? 0 : fullSwaps();
        handSize = 8 + count(CharmType.BAG) - 2 * count(CharmType.XCHAIN) + (twist == TwistType.GRAVE ? 2 : 0);
        draw.clear();
        draw.addAll(deck);
        restart(dealing, 2);
        dealing.shuffleCards(draw);
        hand.clear();
        fill();
        doze();
    }

    private int fullSwaps() {
        return Math.max(0, 3 + (deckType == DeckType.PAUPER ? 1 : 0) + count(CharmType.GLOVES) - (twist == TwistType.GRAVE ? 1 : 0) - 2 * count(CharmType.XGLASS));
    }

    /** Storm rules that put charms to sleep. */
    private void doze() {
        for (Charm c : charms) c.asleep = false;
        if (charms.isEmpty()) return;
        if (storm(StormType.THIEF)) {
            Charm top = charms.get(0);
            for (Charm c : charms) if (c.cost() > top.cost()) top = c;
            top.asleep = true;
        }
        if (storm(StormType.LONG)) reaping.pick(charms).asleep = true;
    }

    private List<Integer> fill() {
        List<Integer> drawn = new ArrayList<>();
        while (hand.size() < handSize && !draw.isEmpty()) {
            Card c = draw.remove(draw.size() - 1);
            hand.add(c);
            drawn.add(c.id);
        }
        sortHand();
        return drawn;
    }

    public void sortHand() {
        Collections.sort(hand, (a, b) -> {
            int rank = b.rank - a.rank, suit = a.suit - b.suit;
            return sortBySuit ? (suit != 0 ? suit : rank) : (rank != 0 ? rank : suit);
        });
    }

    /**
     * Plays a hand and settles everything that follows from it, so the state is safe to save
     * before any animation starts.
     */
    public ScoreResult play(List<Card> cards) {
        if (!canPlay(cards.size())) throw new IllegalArgumentException("This hand is refused");
        for (Charm c : charms)
            for (Charm p : c.parts()) if (p.type == CharmType.CANDLE && !c.asleep) p.growth++;
        ScoreResult r = Scorer.score(this, cards);
        score += r.total;
        souls += r.total;
        coins += r.coins;
        plays--;
        if (made++ == 0) firstScore = r.total;
        used.add(r.type);
        timesPlayed.put(r.type, timesPlayed.getOrDefault(r.type, 0) + 1);
        moon = (moon + 1) % 4;
        bonusBones = 0;
        bonusTimes = 1;
        if (r.total > best) {
            best = r.total;
            bestType = r.type;
        }
        hand.removeAll(cards);
        if (score >= goal) {
            screen = Screen.WON;
            return r;
        }
        if (storm(StormType.HAIL)) {
            List<Card> left = new ArrayList<>(hand);
            reaping.shuffle(left);
            for (Card c : left.subList(0, Math.min(2, left.size()))) {
                r.hail.add(c.id);
                hand.remove(c);
            }
        }
        if (plays > 0) {
            r.drawn.addAll(fill());
            doze();
            if (storm(StormType.TAILOR)) cutSuit();
        }
        if (plays <= 0 || hand.isEmpty()) screen = Screen.LOST;
        return r;
    }

    /** Throws cards away and returns the ids of the new ones. */
    public List<Integer> swap(List<Card> cards) {
        swaps--;
        if (storm(StormType.COLLECTOR)) coins = Math.max(0, coins - cards.size());
        moon = (moon + 1) % 4;
        for (Charm c : charms)
            for (Charm p : c.parts()) if (p.type == CharmType.YARN) p.growth += 3 * cards.size();
        hand.removeAll(cards);
        return fill();
    }

    public boolean canUse(ItemType item, int selected) {
        switch (item) {
            case INK: return selected == 2 || selected == 3;
            case CALM: return watch == STORM && !calm;
            case MOONSTONE: return moon != FULL_MOON && !moonOff();
            case FLASK: return bonusBones == 0;
            case SPARK: return bonusTimes == 1;
            default: return true;
        }
    }

    /** Uses a pocket item and returns the ids of any cards drawn. */
    public List<Integer> useItem(int slot, List<Card> selected) {
        ItemType used = pocket.remove(slot);
        usedItems.add(used);
        switch (used) {
            case MOONSTONE:
                moon = FULL_MOON;
                break;
            case SPARE:
                plays++;
                break;
            case FLASK:
                bonusBones = 80;
                break;
            case SPARK:
                bonusTimes = 1.5;
                break;
            case BREEZE:
                draw.addAll(hand);
                dealing.shuffleCards(draw);
                hand.clear();
                return fill();
            case INK:
                int suit = selected.get(0).suit;
                for (Card c : selected) c.suit = suit;
                sortHand();
                break;
            case CALM:
                if (storm(StormType.STILL)) swaps = fullSwaps();
                calm = true;
                doze();
                break;
        }
        return new ArrayList<>();
    }

    // ---- The market ----

    public List<PayLine> payout() {
        List<PayLine> out = new ArrayList<>();
        out.add(new PayLine(WATCHES[watch] + " survived", new int[]{4, 5, 7}[watch]));
        boolean vow = count(CharmType.XVOW) > 0;
        if (plays > 0 && tier < 5 && !vow) out.add(new PayLine("Unused plays", plays));
        int interest = Math.min(tier >= 3 ? 2 : 5, coins / 5);
        if (interest > 0 && !vow) out.add(new PayLine("Interest, 1 for every 5 coins", interest));
        if (twist == TwistType.SHADOWS) out.add(new PayLine(TwistType.SHADOWS.label, 4));
        int tooth = count(CharmType.TOOTH), rust = count(CharmType.XCOIN);
        if (tooth > 0) out.add(new PayLine("Gold Tooth", 4 * tooth));
        if (rust > 0) out.add(new PayLine("Cursed Coin", -4 * rust));
        return out;
    }

    /** True once the last storm of the last night is beaten for the first time. */
    public boolean finalWin() {
        return mode != Mode.ENDLESS && night == NIGHTS && watch == STORM && !cleared;
    }

    public void openShop() {
        if (finalWin()) cleared = true;
        for (PayLine p : payout()) coins += p.coins;
        coins = Math.max(0, coins);
        for (Charm c : charms) {
            c.asleep = false;
            for (Charm p : c.parts()) if (p.type == CharmType.URN) p.growth += 4;
        }
        screen = Screen.SHOP;
        hand.clear(); // market dusts can remove cards, so nothing may point at last round's
        draw.clear();
        restockCost = 3;
        fusedHere = false;
        restart(market, 3);
        if (++watch > STORM) {
            watch = 0;
            night++;
            rollStorm();
        }
        fillStock(); // after a new night begins, because its twist may change the market
    }

    private void fillStock() {
        List<CharmType> good = new ArrayList<>(), bad = new ArrayList<>();
        for (CharmType t : CharmType.values()) if (count(t) == 0 && !locked.contains(t)) (t.cursed() ? bad : good).add(t);
        market.shuffle(good);
        market.shuffle(bad);
        stock.clear();
        for (int i = 0; i < (twist == TwistType.FAIR ? 5 : 3); i++) {
            boolean curse = i == 2 && !bad.isEmpty() && market.nextDouble() < 0.45;
            List<CharmType> from = curse ? bad : good;
            if (!from.isEmpty()) stock.add(new Offer(from.remove(from.size() - 1), null, null, null, 0));
        }
        stock.add(new Offer(null, market.pick(ItemType.values()), null, null, 0));
        HandType wick;
        do wick = market.pick(HandType.values()); while (wick == HandType.FIVE);
        stock.add(new Offer(null, null, wick, null, 0));
        DustType dust;
        do dust = market.pick(DustType.values()); while (dust == DustType.SNUFF && deck.size() < minDeck() + DustType.SNUFF.max);
        stock.add(new Offer(null, null, null, dust, market.nextInt(4)));
    }

    public boolean canBuy(Offer o) {
        return !o.sold && coins >= price(o)
                && (o.charm == null || charms.size() < charmSlots())
                && (o.item == null || pocket.size() < POCKETS);
    }

    public boolean buy(int slot) {
        Offer o = stock.get(slot);
        if (!canBuy(o)) return false;
        coins -= price(o);
        o.sold = true;
        if (o.charm != null) charms.add(new Charm(o.charm));
        else if (o.item != null) pocket.add(o.item);
        else if (o.wick != null) levels.put(o.wick, level(o.wick) + 1);
        else {
            List<Card> some = new ArrayList<>(deck);
            market.shuffle(some);
            some = some.subList(0, 8);
            Collections.sort(some, (a, b) -> b.rank - a.rank);
            pendingDust = slot;
            pendingCards.clear();
            for (Card c : some) pendingCards.add(c.id);
        }
        return true;
    }

    public void applyDust(Set<Integer> ids) {
        Offer o = stock.get(pendingDust);
        if (!ids.isEmpty()) usedDusts.add(o.dust);
        for (int id : ids) {
            Card c = card(id);
            switch (o.dust) {
                case SNUFF: deck.remove(c); break;
                case SPORE: deck.add(new Card(nextId++, c.rank, c.suit, c.coat)); break;
                case DYE: c.suit = o.suit; break;
                case WAXED: c.coat = Card.Coat.WAXED; break;
                case FLARING: c.coat = Card.Coat.FLARING; break;
                case PRISM: c.coat = Card.Coat.PRISM; break;
            }
        }
        pendingDust = -1;
        pendingCards.clear();
    }

    public boolean restock() {
        if (coins < restockCost) return false;
        coins -= restockCost++;
        fillStock();
        return true;
    }

    /** Selling is only possible in the market, so a round bonus can't be kept after selling its charm. */
    public boolean sell(int slot) {
        if (screen != Screen.SHOP || charms.get(slot).cursed()) return false;
        coins += charms.remove(slot).sellValue();
        return true;
    }

    public void moveCharm(int from, int to) {
        Collections.swap(charms, from, to);
    }

    /** Fuses two charms into the left one's slot. */
    public boolean fuse(int i, int j) {
        Charm a = charms.get(Math.min(i, j)), b = charms.get(Math.max(i, j));
        if (screen != Screen.SHOP || fusedHere || coins < FUSE_COST || !a.canFuseWith(b)) return false;
        a.fused = b;
        charms.remove(b);
        coins -= FUSE_COST;
        fusedHere = true;
        return true;
    }
}
