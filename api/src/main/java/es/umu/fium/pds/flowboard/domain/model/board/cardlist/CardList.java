package es.umu.fium.pds.flowboard.domain.model.board.cardlist;

import es.umu.fium.pds.flowboard.domain.model.board.card.Card;
import es.umu.fium.pds.flowboard.domain.model.board.card.CardId;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Objects;

// Entidad interna del agregado Board.
// No es un AggregateRoot — no registra eventos propios.
// Board es responsable de registrar todos los eventos que afectan a CardList.
public class CardList {

    public static final long MAX_ALLOWED_SIZE = 1_000_000L;

    private static final String ID_NULL = "CardListId no puede ser null";
    private static final String TITLE_NULL = "El título no puede ser null";
    private static final String TITLE_BLANK = "El título no puede estar vacío";
    private static final String MAXSIZE_NULL = "El tamaño máximo no puede ser null";
    private static final String MAXSIZE_INVALID = "El tamaño máximo debe ser mayor que 0";
    private static final String MAXSIZE_TOO_LARGE = "El tamaño máximo de la lista es demasiado grande";

    private static final String ERR_CARD_NO_EXISTE = "La tarjeta no existe en esta lista";
    private static final String ERR_LISTA_LLENA = "La lista ha alcanzado su límite máximo de tarjetas";

    private final CardListId id;
    private String title;
    private Long maxSize;
    private boolean undroppeable;
    private final List<Card> cards;


    public CardList(CardListId id, String title, Long maxSize) {
        Objects.requireNonNull(id, ID_NULL);
        Objects.requireNonNull(title, TITLE_NULL);
        Objects.requireNonNull(maxSize, MAXSIZE_NULL);
        if (title.isBlank()) throw new IllegalArgumentException(TITLE_BLANK);
        if (maxSize <= 0) throw new IllegalArgumentException(MAXSIZE_INVALID);
        if (maxSize > MAX_ALLOWED_SIZE) throw new IllegalArgumentException(MAXSIZE_TOO_LARGE + " (máximo " + MAX_ALLOWED_SIZE + ")");

        this.id = id;
        this.title = title;
        this.maxSize = maxSize;
        this.undroppeable = false;
        this.cards = new ArrayList<>();
    }

    private CardList(CardListId id, String title, Long maxSize,
                     boolean undroppeable, List<Card> cards) {
        this.id = id;
        this.title = title;
        this.maxSize = maxSize;
        this.undroppeable = undroppeable;
        this.cards = new ArrayList<>(cards);
    }


    // Crea la lista de completadas — siempre con id explícito, siempre undroppeable
    public static CardList generateUndroppeableCardList(CardListId id, String title, Long maxSize) {
        Objects.requireNonNull(id, ID_NULL);
        Objects.requireNonNull(title, TITLE_NULL);
        Objects.requireNonNull(maxSize, MAXSIZE_NULL);
        if (title.isBlank()) throw new IllegalArgumentException(TITLE_BLANK);
        if (maxSize <= 0) throw new IllegalArgumentException(MAXSIZE_INVALID);
        if (maxSize > MAX_ALLOWED_SIZE) throw new IllegalArgumentException(MAXSIZE_TOO_LARGE + " (máximo " + MAX_ALLOWED_SIZE + ")");

        CardList cardList = new CardList(id, title, maxSize);
        cardList.undroppeable = true;
        return cardList;
    }

    public static CardList reconstitute(CardListId id, String title, Long maxSize,
                                        boolean undroppeable, List<Card> cards) {
        return new CardList(id, title, maxSize, undroppeable, cards);
    }


    public void assertHasCapacity() {
        if (cards.size() >= maxSize) {
            throw new IllegalStateException(ERR_LISTA_LLENA + " (" + title + ", max=" + maxSize + ")");
        }
    }

    public void insert(Card card) {
        assertHasCapacity();
        this.cards.add(card);
    }

    public Card remove(CardId cardId) {
        Card card = cards.stream()
                .filter(c -> c.getId().equals(cardId))
                .findFirst()
                .orElseThrow(() -> new IllegalStateException(ERR_CARD_NO_EXISTE));
        cards.remove(card);
        return card;
    }


    public CardListId getId() {
        return id;
    }

    public String getTitle() {
        return title;
    }

    public void setTitle(String title) {
        Objects.requireNonNull(title, TITLE_NULL);
        if (title.isBlank()) throw new IllegalArgumentException(TITLE_BLANK);
        this.title = title;
    }

    public Long getMaxSize() {
        return maxSize;
    }

    public void setMaxSize(Long maxSize) {
        Objects.requireNonNull(maxSize, MAXSIZE_NULL);
        if (maxSize <= 0) throw new IllegalArgumentException(MAXSIZE_INVALID);
        if (maxSize > MAX_ALLOWED_SIZE) throw new IllegalArgumentException(MAXSIZE_TOO_LARGE + " (máximo " + MAX_ALLOWED_SIZE + ")");
        this.maxSize = maxSize;
    }

    public boolean isUndroppable() {
        return undroppeable;
    }

    public List<Card> getCards() {
        return Collections.unmodifiableList(cards);
    }
}
