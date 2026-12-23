package com.kairoplay.app.ui.minigame

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.kairoplay.app.data.wallet.WalletRepository
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlin.random.Random

// --- Model kartu ---

enum class Suit { SPADES, HEARTS, DIAMONDS, CLUBS }

data class Card(val rank: Int, val suit: Suit) // rank 2..14 (14 = As)

// --- Model meja ---

enum class SeatStatus { ACTIVE, FOLDED, ALL_IN, OUT }

enum class PokerStreet { PREFLOP, FLOP, TURN, RIVER, SHOWDOWN }

enum class PokerPhase { BUY_IN, IN_HAND, HAND_OVER, LEFT_TABLE }

data class PokerSeat(
    val name: String,
    val isBot: Boolean,
    val stack: Int = 0,
    val holeCards: List<Card> = emptyList(),
    val committed: Int = 0,
    val totalCommitted: Int = 0,
    val status: SeatStatus = SeatStatus.ACTIVE,
    val lastAction: String? = null,
)

data class PokerState(
    val phase: PokerPhase = PokerPhase.BUY_IN,
    val seats: List<PokerSeat> = emptyList(),
    val buttonIndex: Int = 0,
    val currentSeatIndex: Int = -1,
    val street: PokerStreet = PokerStreet.PREFLOP,
    val community: List<Card> = emptyList(),
    val pot: Int = 0,
    val currentBet: Int = 0,
    val handNumber: Int = 0,
    val message: String = "",
    val showdownResults: List<String> = emptyList(),
    val canAct: Boolean = false,
    val humanStackFinal: Int? = null,
)

private sealed class PokerAction {
    object Fold : PokerAction()
    object CheckCall : PokerAction()
    object Raise : PokerAction()
    object AllIn : PokerAction()
}

private const val BUY_IN = 500
private const val SMALL_BLIND = 10
private const val BIG_BLIND = 20
private const val HAND_CAP = 25
private const val SEAT_COUNT = 4

// --- Pembanding kekuatan kartu (kategori 0=high card .. 8=straight flush, lalu kicker) ---

data class HandScore(val category: Int, val kickers: List<Int>) : Comparable<HandScore> {
    override fun compareTo(other: HandScore): Int {
        if (category != other.category) return category - other.category
        for (i in 0 until maxOf(kickers.size, other.kickers.size)) {
            val a = kickers.getOrElse(i) { 0 }
            val b = other.kickers.getOrElse(i) { 0 }
            if (a != b) return a - b
        }
        return 0
    }
}

fun handCategoryLabel(category: Int): String = when (category) {
    8 -> "Straight Flush"
    7 -> "Four of a Kind"
    6 -> "Full House"
    5 -> "Flush"
    4 -> "Straight"
    3 -> "Three of a Kind"
    2 -> "Two Pair"
    1 -> "One Pair"
    else -> "High Card"
}

fun streetLabel(street: PokerStreet): String = when (street) {
    PokerStreet.PREFLOP -> "Preflop"
    PokerStreet.FLOP -> "Flop"
    PokerStreet.TURN -> "Turn"
    PokerStreet.RIVER -> "River"
    PokerStreet.SHOWDOWN -> "Showdown"
}

/** Siapa yang sedang bergiliran butuh chip sebanyak ini untuk menyamai taruhan berjalan. */
fun currentToCall(state: PokerState): Int {
    val seat = state.seats.getOrNull(state.currentSeatIndex) ?: return 0
    return (state.currentBet - seat.committed).coerceAtLeast(0)
}

/** Tambahan chip yang perlu dipasang bila pemain yang bergiliran menekan "Naikkan". */
fun currentRaiseAdditional(state: PokerState): Int {
    val seat = state.seats.getOrNull(state.currentSeatIndex) ?: return 0
    return computeRaiseAdditional(state, seat)
}

private fun computeRaiseAdditional(state: PokerState, seat: PokerSeat): Int {
    val raiseTo = if (state.currentBet == 0) BIG_BLIND * 2 else state.currentBet * 2
    val cappedRaiseTo = raiseTo.coerceAtMost(seat.committed + seat.stack)
    return (cappedRaiseTo - seat.committed).coerceAtLeast(0)
}

private fun nextInOrder(from: Int, predicate: (Int) -> Boolean): Int? {
    for (step in 1..SEAT_COUNT) {
        val idx = (from + step) % SEAT_COUNT
        if (predicate(idx)) return idx
    }
    return null
}

/** Pindahkan chip dari stack ke taruhan (dipotong otomatis bila melebihi stack = all-in). */
private fun putIn(seat: PokerSeat, requested: Int): PokerSeat {
    val amount = requested.coerceIn(0, seat.stack)
    val newStack = seat.stack - amount
    val newStatus = if (newStack == 0 && seat.status == SeatStatus.ACTIVE) SeatStatus.ALL_IN else seat.status
    return seat.copy(
        stack = newStack,
        committed = seat.committed + amount,
        totalCommitted = seat.totalCommitted + amount,
        status = newStatus,
    )
}

private fun freshDeck(): MutableList<Card> {
    val cards = mutableListOf<Card>()
    for (suit in Suit.values()) {
        for (rank in 2..14) cards.add(Card(rank, suit))
    }
    cards.shuffle()
    return cards
}

private fun combinations5(cards: List<Card>): List<List<Card>> {
    val result = mutableListOf<List<Card>>()
    val n = cards.size
    for (a in 0 until n) for (b in a + 1 until n) for (c in b + 1 until n) for (d in c + 1 until n) for (e in d + 1 until n) {
        result.add(listOf(cards[a], cards[b], cards[c], cards[d], cards[e]))
    }
    return result
}

private fun evaluate5(hand: List<Card>): HandScore {
    val ranks = hand.map { it.rank }.sortedDescending()
    val isFlush = hand.map { it.suit }.toSet().size == 1
    val rankCounts = ranks.groupingBy { it }.eachCount()
    val distinctRanksDesc = rankCounts.keys.sortedDescending()

    val uniqueSorted = ranks.toSortedSet().toList().sortedDescending()
    var straightHigh = -1
    if (uniqueSorted.size == 5) {
        if (uniqueSorted[0] - uniqueSorted[4] == 4) {
            straightHigh = uniqueSorted[0]
        } else if (uniqueSorted == listOf(14, 5, 4, 3, 2)) {
            straightHigh = 5
        }
    }
    val isStraight = straightHigh >= 0

    val groups = rankCounts.entries
        .map { it.value to it.key }
        .sortedWith(compareByDescending<Pair<Int, Int>> { it.first }.thenByDescending { it.second })

    return when {
        isStraight && isFlush -> HandScore(8, listOf(straightHigh))
        groups[0].first == 4 -> HandScore(7, listOf(groups[0].second, groups.getOrNull(1)?.second ?: 0))
        groups[0].first == 3 && groups.getOrNull(1)?.first == 2 ->
            HandScore(6, listOf(groups[0].second, groups[1].second))
        isFlush -> HandScore(5, distinctRanksDesc.take(5))
        isStraight -> HandScore(4, listOf(straightHigh))
        groups[0].first == 3 -> HandScore(3, listOf(groups[0].second) + groups.drop(1).map { it.second }.take(2))
        groups[0].first == 2 && groups.getOrNull(1)?.first == 2 ->
            HandScore(2, listOf(groups[0].second, groups[1].second, groups.getOrNull(2)?.second ?: 0))
        groups[0].first == 2 -> HandScore(1, listOf(groups[0].second) + groups.drop(1).map { it.second }.take(3))
        else -> HandScore(0, distinctRanksDesc.take(5))
    }
}

private fun bestScore(cards: List<Card>): HandScore =
    combinations5(cards).map { evaluate5(it) }.reduce { a, b -> if (a >= b) a else b }

/** Bagi pot menjadi lapisan side-pot standar berdasarkan total taruhan tiap kursi sepanjang tangan ini. */
private fun buildPotLayers(seats: List<PokerSeat>): List<Pair<Int, List<Int>>> {
    val contributors = seats.indices.filter { seats[it].totalCommitted > 0 }
    if (contributors.isEmpty()) return emptyList()
    val levels = contributors.map { seats[it].totalCommitted }.distinct().sorted()
    var prevLevel = 0
    val layers = mutableListOf<Pair<Int, List<Int>>>()
    for (level in levels) {
        val atOrAbove = contributors.filter { seats[it].totalCommitted >= level }
        val amount = (level - prevLevel) * atOrAbove.size
        if (amount > 0) {
            val eligible = atOrAbove.filter { seats[it].status != SeatStatus.FOLDED }
            layers.add(amount to eligible)
        }
        prevLevel = level
    }
    return layers
}

private fun estimateStrength(hole: List<Card>, community: List<Card>): Float {
    if (hole.size < 2) return 0f
    if (community.isEmpty()) {
        val r1 = hole[0].rank
        val r2 = hole[1].rank
        val high = maxOf(r1, r2)
        val low = minOf(r1, r2)
        val pair = r1 == r2
        var s = (high - 2) / 12f * 0.45f + (low - 2) / 12f * 0.25f
        if (pair) s += 0.3f
        if (hole[0].suit == hole[1].suit) s += 0.05f
        if (!pair && high - low in 1..4) s += 0.05f
        return s.coerceIn(0f, 1f)
    }
    val category = bestScore(hole + community).category
    return (category / 8f).coerceIn(0f, 1f)
}

private fun botDecide(seat: PokerSeat, state: PokerState): PokerAction {
    val toCall = (state.currentBet - seat.committed).coerceAtLeast(0)
    val strength = estimateStrength(seat.holeCards, state.community)
    val bluff = Random.nextFloat() < 0.08f
    return when {
        toCall == 0 -> if (strength > 0.55f || bluff) PokerAction.Raise else PokerAction.CheckCall
        toCall >= seat.stack -> if (strength > 0.45f || bluff) PokerAction.AllIn else PokerAction.Fold
        else -> {
            val callCost = toCall.toFloat() / (seat.stack + toCall).coerceAtLeast(1)
            when {
                strength < 0.2f && callCost > 0.15f && !bluff -> PokerAction.Fold
                strength > 0.7f -> PokerAction.Raise
                else -> PokerAction.CheckCall
            }
        }
    }
}

/**
 * Texas Hold'em sederhana: kamu vs 3 bot, chip lokal (bukan uang asli). Buy-in 500 chip
 * dipotong dari dompet saat duduk, sisa stack dikembalikan ke dompet saat keluar meja.
 * Mendukung side-pot standar untuk all-in dengan stack tidak sama besar.
 */
class PokerViewModel(
    private val wallet: WalletRepository,
) : ViewModel() {

    private val _state = MutableStateFlow(PokerState())
    val state: StateFlow<PokerState> = _state.asStateFlow()

    val walletChips: StateFlow<Int> = wallet.state
        .map { it.chips }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), 0)

    private var deck: MutableList<Card> = mutableListOf()
    private var needsToAct: MutableSet<Int> = mutableSetOf()
    private var cashedOut = false

    fun sitDown() {
        val s = _state.value
        if (s.phase != PokerPhase.BUY_IN) return
        viewModelScope.launch {
            val ok = wallet.spendChips(BUY_IN)
            if (!ok) {
                _state.update { it.copy(message = "Chip tidak cukup untuk buy-in ($BUY_IN).") }
                return@launch
            }
            val seats = listOf(
                PokerSeat(name = "Kamu", isBot = false, stack = BUY_IN),
                PokerSeat(name = "Bot 1", isBot = true, stack = BUY_IN),
                PokerSeat(name = "Bot 2", isBot = true, stack = BUY_IN),
                PokerSeat(name = "Bot 3", isBot = true, stack = BUY_IN),
            )
            cashedOut = false
            _state.update {
                it.copy(phase = PokerPhase.IN_HAND, seats = seats, buttonIndex = 0, handNumber = 0, message = "")
            }
            startHand()
        }
    }

    private fun startHand() {
        val s = _state.value
        var seats = s.seats.map { seat ->
            if (seat.status == SeatStatus.OUT) {
                seat
            } else {
                seat.copy(status = SeatStatus.ACTIVE, holeCards = emptyList(), committed = 0, totalCommitted = 0, lastAction = null)
            }
        }

        if (seats[0].status == SeatStatus.OUT || seats.count { it.status != SeatStatus.OUT } < 2) {
            leaveTable(seats)
            return
        }

        deck = freshDeck()
        seats = seats.map { seat -> if (seat.status == SeatStatus.OUT) seat else seat.copy(holeCards = listOf(draw(), draw())) }

        val newButton = nextInOrder(s.buttonIndex) { seats[it].status != SeatStatus.OUT } ?: 0
        val sbIdx = nextInOrder(newButton) { seats[it].status != SeatStatus.OUT } ?: newButton
        val bbIdx = nextInOrder(sbIdx) { seats[it].status != SeatStatus.OUT } ?: sbIdx

        val mutableSeats = seats.toMutableList()
        mutableSeats[sbIdx] = putIn(mutableSeats[sbIdx], SMALL_BLIND)
        mutableSeats[bbIdx] = putIn(mutableSeats[bbIdx], BIG_BLIND)
        seats = mutableSeats

        val currentBet = seats[bbIdx].committed
        needsToAct = seats.indices.filter { seats[it].status == SeatStatus.ACTIVE }.toMutableSet()

        _state.update {
            it.copy(
                seats = seats,
                buttonIndex = newButton,
                street = PokerStreet.PREFLOP,
                community = emptyList(),
                currentBet = currentBet,
                pot = seats.sumOf { seat -> seat.totalCommitted },
                handNumber = it.handNumber + 1,
                showdownResults = emptyList(),
                message = "Preflop.",
                humanStackFinal = null,
            )
        }

        if (needsToAct.isEmpty()) {
            advanceStreet()
        } else {
            val first = nextInOrder(bbIdx) { it in needsToAct } ?: needsToAct.first()
            promptActor(first)
        }
    }

    private fun draw(): Card {
        if (deck.isEmpty()) deck = freshDeck()
        return deck.removeAt(0)
    }

    private fun promptActor(seatIdx: Int) {
        val seat = _state.value.seats[seatIdx]
        _state.update { it.copy(currentSeatIndex = seatIdx, canAct = !seat.isBot) }
        if (seat.isBot) {
            viewModelScope.launch {
                delay(750)
                botAct(seatIdx)
            }
        }
    }

    private fun botAct(seatIdx: Int) {
        val s = _state.value
        if (s.phase != PokerPhase.IN_HAND || s.currentSeatIndex != seatIdx) return
        val seat = s.seats[seatIdx]
        if (seat.status != SeatStatus.ACTIVE) return
        applyAction(seatIdx, botDecide(seat, s))
    }

    fun fold() = act(PokerAction.Fold)
    fun checkOrCall() = act(PokerAction.CheckCall)
    fun raise() = act(PokerAction.Raise)
    fun allIn() = act(PokerAction.AllIn)

    private fun act(action: PokerAction) {
        val s = _state.value
        if (!s.canAct || s.phase != PokerPhase.IN_HAND || s.currentSeatIndex != 0) return
        applyAction(0, action)
    }

    private fun applyAction(seatIndex: Int, action: PokerAction) {
        val s = _state.value
        val seats = s.seats.toMutableList()
        val original = seats[seatIndex]
        var seat = original
        var newCurrentBet = s.currentBet

        when (action) {
            PokerAction.Fold -> {
                seat = seat.copy(status = SeatStatus.FOLDED, lastAction = "Lipat")
            }
            PokerAction.CheckCall -> {
                val toCall = (s.currentBet - seat.committed).coerceAtLeast(0)
                val updated = putIn(seat, toCall)
                seat = updated.copy(
                    lastAction = when {
                        updated.status == SeatStatus.ALL_IN -> "All-in"
                        toCall == 0 -> "Check"
                        else -> "Call"
                    },
                )
            }
            PokerAction.Raise -> {
                val additional = computeRaiseAdditional(s, seat)
                val updated = putIn(seat, additional)
                seat = updated.copy(lastAction = if (updated.status == SeatStatus.ALL_IN) "All-in" else "Naikkan")
            }
            PokerAction.AllIn -> {
                val updated = putIn(seat, seat.stack)
                seat = updated.copy(lastAction = "All-in")
            }
        }
        seats[seatIndex] = seat

        if (seat.committed > newCurrentBet) {
            newCurrentBet = seat.committed
            needsToAct = seats.indices.filter { it != seatIndex && seats[it].status == SeatStatus.ACTIVE }.toMutableSet()
        } else {
            needsToAct.remove(seatIndex)
        }

        _state.update {
            it.copy(
                seats = seats,
                currentBet = newCurrentBet,
                pot = seats.sumOf { seat2 -> seat2.totalCommitted },
                message = "",
            )
        }
        afterStateSettled()
    }

    /** Dipanggil setelah sebuah aksi selesai diterapkan (bukan di awal tangan/jalan baru). */
    private fun afterStateSettled() {
        val s = _state.value
        val nonFolded = s.seats.indices.filter { s.seats[it].status != SeatStatus.FOLDED && s.seats[it].status != SeatStatus.OUT }
        if (nonFolded.size <= 1) {
            awardUncontested(nonFolded.firstOrNull())
            return
        }
        if (needsToAct.isEmpty()) {
            advanceStreet()
            return
        }
        val next = nextInOrder(s.currentSeatIndex) { it in needsToAct } ?: needsToAct.first()
        promptActor(next)
    }

    private fun advanceStreet() {
        val s = _state.value
        val seats = s.seats.map { it.copy(committed = 0) }
        val nextStreet = when (s.street) {
            PokerStreet.PREFLOP -> PokerStreet.FLOP
            PokerStreet.FLOP -> PokerStreet.TURN
            PokerStreet.TURN -> PokerStreet.RIVER
            PokerStreet.RIVER, PokerStreet.SHOWDOWN -> PokerStreet.SHOWDOWN
        }

        if (nextStreet == PokerStreet.SHOWDOWN) {
            var community = s.community
            while (community.size < 5) community = community + draw()
            _state.update { it.copy(seats = seats, community = community, street = PokerStreet.SHOWDOWN, message = "Showdown.") }
            resolveShowdown()
            return
        }

        val newCommunity = s.community + when (nextStreet) {
            PokerStreet.FLOP -> listOf(draw(), draw(), draw())
            else -> listOf(draw())
        }
        needsToAct = seats.indices.filter { seats[it].status == SeatStatus.ACTIVE }.toMutableSet()

        _state.update {
            it.copy(
                seats = seats,
                community = newCommunity,
                street = nextStreet,
                currentBet = 0,
                message = "${streetLabel(nextStreet)}.",
            )
        }

        if (needsToAct.isEmpty()) {
            viewModelScope.launch {
                delay(900)
                advanceStreet()
            }
        } else {
            val first = nextInOrder(s.buttonIndex) { it in needsToAct } ?: needsToAct.first()
            viewModelScope.launch {
                delay(500)
                promptActor(first)
            }
        }
    }

    private fun resolveShowdown() {
        val s = _state.value
        val layers = buildPotLayers(s.seats)
        val seats = s.seats.toMutableList()
        val lines = mutableListOf<String>()

        for ((amount, eligible) in layers) {
            if (eligible.isEmpty()) continue
            val scores = eligible.associateWith { bestScore(seats[it].holeCards + s.community) }
            val best = scores.values.reduce { a, b -> if (a >= b) a else b }
            val winners = eligible.filter { scores[it] == best }
            val share = amount / winners.size
            val remainder = amount % winners.size
            winners.forEachIndexed { i, idx ->
                val extra = if (i < remainder) 1 else 0
                seats[idx] = seats[idx].copy(stack = seats[idx].stack + share + extra)
            }
            val names = winners.joinToString(", ") { seats[it].name }
            lines.add("$names menang $amount chip (${handCategoryLabel(best.category)})")
        }

        _state.update {
            it.copy(seats = seats, phase = PokerPhase.HAND_OVER, pot = 0, canAct = false, showdownResults = lines, message = "")
        }
        checkSessionEnd()
    }

    private fun awardUncontested(winnerIdx: Int?) {
        val s = _state.value
        val pot = s.seats.sumOf { it.totalCommitted }
        val seats = s.seats.toMutableList()
        val lines = mutableListOf<String>()
        if (winnerIdx != null && pot > 0) {
            seats[winnerIdx] = seats[winnerIdx].copy(stack = seats[winnerIdx].stack + pot)
            lines.add("${seats[winnerIdx].name} menang $pot chip (lawan lipat semua)")
        }
        _state.update {
            it.copy(seats = seats, phase = PokerPhase.HAND_OVER, pot = 0, canAct = false, showdownResults = lines, message = "")
        }
        checkSessionEnd()
    }

    private fun checkSessionEnd() {
        val s = _state.value
        val updatedSeats = s.seats.map { if (it.stack <= 0) it.copy(status = SeatStatus.OUT) else it }
        _state.update { it.copy(seats = updatedSeats) }

        val humanBusted = updatedSeats[0].stack <= 0
        val remainingOpponents = updatedSeats.drop(1).count { it.status != SeatStatus.OUT }
        if (humanBusted || remainingOpponents == 0 || s.handNumber >= HAND_CAP) {
            leaveTable(updatedSeats)
        }
    }

    private fun leaveTable(seats: List<PokerSeat>) {
        if (cashedOut) return
        cashedOut = true
        val finalStack = seats.getOrNull(0)?.stack ?: 0
        _state.update { it.copy(phase = PokerPhase.LEFT_TABLE, humanStackFinal = finalStack, canAct = false) }
        if (finalStack > 0) {
            viewModelScope.launch { wallet.addChips(finalStack) }
        }
    }

    /** Pemain menekan "Keluar Meja" di antara tangan. */
    fun leaveNow() {
        val s = _state.value
        if (s.phase != PokerPhase.HAND_OVER) return
        leaveTable(s.seats)
    }

    fun nextHand() {
        val s = _state.value
        if (s.phase != PokerPhase.HAND_OVER) return
        _state.update { it.copy(phase = PokerPhase.IN_HAND) }
        startHand()
    }

    /** Mulai sesi baru (dipanggil dari layar hasil akhir bila ingin duduk lagi). */
    fun resetToBuyIn() {
        cashedOut = false
        _state.value = PokerState()
    }
}
