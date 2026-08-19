package es.umu.fium.pds.flowboard.adapters.jpa.entity.board.cardlist;

import es.umu.fium.pds.flowboard.adapters.jpa.entity.board.BoardEntity;
import es.umu.fium.pds.flowboard.adapters.jpa.entity.board.card.CardEntity;
import jakarta.persistence.*;

import java.util.Collections;
import java.util.List;

@Entity
public class CardListEntity {

    @Id
    private String id;

    private String title;

    private Long maxSize;

    private boolean undroppable;

    @ManyToOne(fetch = FetchType.EAGER)
    @JoinColumn(name = "board_id", nullable = false)
    private BoardEntity board;

    @OneToMany(mappedBy = "cardList", cascade = CascadeType.ALL, orphanRemoval = true, fetch = FetchType.EAGER)
    private List<CardEntity> cards;

    public CardListEntity(String id, String title, Long maxSize, boolean undroppable, List<CardEntity> cards, BoardEntity board) {
        this.id = id;
        this.title = title;
        this.maxSize = maxSize;
        this.undroppable = undroppable;
        this.cards = cards;
        this.board = board;
    }

    public CardListEntity() {

    }

    public String getId() {
        return id;
    }

    public void setId(String id) {
        this.id = id;
    }

    public boolean isUndroppeable() {
        return undroppable;
    }

    public void setUndroppeable(boolean undroppeable) {
        this.undroppable = undroppeable;
    }

    public Long getMaxSize() {
        return maxSize;
    }

    public void setMaxSize(Long maxSize) {
        this.maxSize = maxSize;
    }

    public String getTitle() {
        return title;
    }

    public void setTitle(String title) {
        this.title = title;
    }

    public List<CardEntity> getCards() {
        return Collections.unmodifiableList(this.cards);
    }

    public void setCards(List<CardEntity> cards) {
        this.cards = cards;
    }

    public BoardEntity getBoard() {
        return this.board;
    }

    public void setBoard(BoardEntity board) {
        this.board = board;
    }
}
