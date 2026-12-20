const SUITS = ["SPADES", "HEARTS", "DIAMONDS", "CLUBS"];
const RANKS = [
  { rank: "ACE", value: 1, points: 10 },
  { rank: "TWO", value: 2, points: 2 },
  { rank: "THREE", value: 3, points: 3 },
  { rank: "FOUR", value: 4, points: 4 },
  { rank: "FIVE", value: 5, points: 5 },
  { rank: "SIX", value: 6, points: 6 },
  { rank: "SEVEN", value: 7, points: 7 },
  { rank: "EIGHT", value: 8, points: 8 },
  { rank: "NINE", value: 9, points: 9 },
  { rank: "TEN", value: 10, points: 10 },
  { rank: "JACK", value: 11, points: 10 },
  { rank: "QUEEN", value: 12, points: 10 },
  { rank: "KING", value: 13, points: 10 }
];

const RANK_META = Object.fromEntries(RANKS.map((r) => [r.rank, r]));

function createShuffledDeck(numDecks = 2) {
  const deck = [];
  for (let d = 0; d < numDecks; d++) {
    for (const suit of SUITS) {
      for (const r of RANKS) {
        deck.push({ id: `${d}_${suit}_${r.rank}`, suit, rank: r.rank, deckIndex: d });
      }
    }
    deck.push({ id: `${d}_JOKER_JK`, suit: "JOKER", rank: "JOKER", deckIndex: d });
  }
  for (let i = deck.length - 1; i > 0; i--) {
    const j = Math.floor(Math.random() * (i + 1));
    [deck[i], deck[j]] = [deck[j], deck[i]];
  }
  return deck;
}

function isWild(card, wildRank) {
  return card.suit === "JOKER" || card.rank === "JOKER" || (wildRank && card.rank === wildRank);
}

function cardPoints(card, wildRank) {
  if (isWild(card, wildRank)) return 0;
  return RANK_META[card.rank]?.points ?? 0;
}

function isConsecutive(sorted) {
  for (let i = 1; i < sorted.length; i++) {
    if (sorted[i] - sorted[i - 1] !== 1) return false;
  }
  return true;
}

function isPureSequence(cards) {
  if (cards.length < 3 || cards.some((c) => c.suit === "JOKER")) return false;
  const suit = cards[0].suit;
  if (cards.some((c) => c.suit !== suit)) return false;
  const vals = [...new Set(cards.map((c) => RANK_META[c.rank].value))].sort((a, b) => a - b);
  if (vals.length !== cards.length) return false;
  if (isConsecutive(vals)) return true;
  if (vals.includes(1)) {
    const highAce = vals.map((v) => (v === 1 ? 14 : v)).sort((a, b) => a - b);
    return isConsecutive(highAce);
  }
  return false;
}

function canRunWithJokers(values, jokerCount) {
  const sorted = [...values].sort((a, b) => a - b);
  let gaps = 0;
  for (let i = 1; i < sorted.length; i++) {
    const diff = sorted[i] - sorted[i - 1];
    if (diff === 0) return false;
    gaps += diff - 1;
  }
  return gaps <= jokerCount;
}

function isImpureSequence(cards, wildRank) {
  if (cards.length < 3) return false;
  const nonJokers = cards.filter((c) => !isWild(c, wildRank));
  const jokers = cards.length - nonJokers.length;
  if (nonJokers.length === 0) return true;
  const suit = nonJokers[0].suit;
  if (nonJokers.some((c) => c.suit !== suit)) return false;
  const vals = nonJokers.map((c) => RANK_META[c.rank].value);
  if (new Set(vals).size !== vals.length) return false;
  return (
    canRunWithJokers(vals, jokers) ||
    (vals.includes(1) && canRunWithJokers(vals.map((v) => (v === 1 ? 14 : v)), jokers))
  );
}

function isSet(cards, wildRank) {
  if (cards.length < 3 || cards.length > 4) return false;
  const nonJokers = cards.filter((c) => !isWild(c, wildRank));
  if (nonJokers.length === 0) return true;
  const targetRank = nonJokers[0].rank;
  if (nonJokers.some((c) => c.rank !== targetRank)) return false;
  const suits = nonJokers.map((c) => c.suit);
  return new Set(suits).size === suits.length;
}

function validateDeclaration(groups, wildRank) {
  const all = groups.flat();
  if (all.length !== 13) return { valid: false, reason: "Must declare exactly 13 cards." };

  let pure = 0;
  let seq = 0;
  let invalid = false;

  for (const g of groups) {
    if (isPureSequence(g)) {
      pure++;
      seq++;
    } else if (isImpureSequence(g, wildRank)) {
      seq++;
    } else if (!isSet(g, wildRank)) {
      invalid = true;
    }
  }

  if (pure < 1) return { valid: false, reason: "At least 1 pure sequence required." };
  if (seq < 2) return { valid: false, reason: "At least 2 sequences required." };
  if (invalid) return { valid: false, reason: "Invalid group found." };
  return { valid: true, reason: "Valid show!" };
}

module.exports = { createShuffledDeck, cardPoints, validateDeclaration };
