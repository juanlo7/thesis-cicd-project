package es.umu.fium.pds.flowboard.adapters.jpa.entity.board.card;

import es.umu.fium.pds.flowboard.adapters.jpa.entity.board.cardlist.CardListEntity;
import jakarta.persistence.CascadeType;
import jakarta.persistence.DiscriminatorValue;
import jakarta.persistence.Entity;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.OneToMany;

import java.util.ArrayList;
import java.util.List;

@Entity
@DiscriminatorValue("CHECKLIST")
public class CardChecklistEntity extends CardEntity {
    @OneToMany(cascade = CascadeType.ALL, orphanRemoval = true)
    @JoinColumn(name = "card_id", nullable = false)
    private List<CheckItemEntity> checkItems = new ArrayList<>();

    public CardChecklistEntity() {
    }

    public CardChecklistEntity(String id, String name, String description,
                               boolean completed, CardListEntity cardList,
                               List<String> tagIds, List<CheckItemEntity> checkItems) {
        super(id, name, description, completed, tagIds, cardList);
        setCheckItems(checkItems);
    }

    public List<CheckItemEntity> getCheckItems() {
        return checkItems;
    }

    public void setCheckItems(List<CheckItemEntity> checkItems) {
        this.checkItems = (checkItems == null) ? new ArrayList<>() : new ArrayList<>(checkItems);
    }
}