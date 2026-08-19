package es.umu.fium.pds.flowboard.adapters.jpa.entity.board.card;

import es.umu.fium.pds.flowboard.adapters.jpa.entity.board.cardlist.CardListEntity;
import jakarta.persistence.*;

import java.util.Collections;
import java.util.List;

@Entity
@Table(name = "card")
@Inheritance(strategy = InheritanceType.SINGLE_TABLE)
@DiscriminatorColumn(name = "card_type", discriminatorType = DiscriminatorType.STRING)
public abstract class CardEntity {

    @Id
    private String id;

    private String name;

    private String description;

    private boolean completed;

    @ManyToOne(fetch = FetchType.EAGER)
    @JoinColumn(name = "card_list_id", nullable = false)
    private CardListEntity cardList;

    //Gestión eficiente de etiquetas y cards
    @ElementCollection
    @CollectionTable(name = "card_tag", joinColumns = @JoinColumn(name = "card_id"))
    @Column(name = "tag_id")
    private List<String> tagIds;

    public CardEntity() {
    }

    public CardEntity(String id, String name, String description,
                      boolean completed, List<String> tagIds, CardListEntity cardList) {
        this.id = id;
        this.name = name;
        this.description = description;
        this.completed = completed;
        this.tagIds = tagIds;
        this.cardList = cardList;
    }

    public String getId() {
        return id;
    }

    public void setId(String id) {
        this.id = id;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String d) {
        this.description = d;
    }

    public boolean isCompleted() {
        return completed;
    }

    public void setCompleted(boolean completed) {
        this.completed = completed;
    }

    public List<String> getTagIds() {
        return Collections.unmodifiableList(tagIds);
    }

    public void setTagIds(List<String> tagIds) {
        this.tagIds = tagIds;
    }

    public CardListEntity getCardList() {
        return cardList;
    }

    public void setCardList(CardListEntity cardList) {
        this.cardList = cardList;
    }
}