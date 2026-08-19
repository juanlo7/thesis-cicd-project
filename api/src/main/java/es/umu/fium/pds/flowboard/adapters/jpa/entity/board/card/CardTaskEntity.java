package es.umu.fium.pds.flowboard.adapters.jpa.entity.board.card;

import es.umu.fium.pds.flowboard.adapters.jpa.entity.board.cardlist.CardListEntity;
import jakarta.persistence.CascadeType;
import jakarta.persistence.DiscriminatorValue;
import jakarta.persistence.Entity;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.OneToMany;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

@Entity
@DiscriminatorValue("TASK")
public class CardTaskEntity extends CardEntity {
    @OneToMany(cascade = CascadeType.ALL, orphanRemoval = true)
    @JoinColumn(name = "card_id", nullable = false)
    private List<SubTaskEntity> subTasks = new ArrayList<>();

    public CardTaskEntity() {
    }

    public CardTaskEntity(String id, String name, String description,
                          boolean completed, CardListEntity cardList,
                          List<String> tagIds, List<SubTaskEntity> subTasks) {
        super(id, name, description, completed, tagIds, cardList);
        setSubTasks(subTasks);
    }

    public List<SubTaskEntity> getSubTasks() {
        return Collections.unmodifiableList(subTasks);
    }

    public void setSubTasks(List<SubTaskEntity> subTasks) {
        this.subTasks = (subTasks == null) ? new ArrayList<>() : new ArrayList<>(subTasks);
    }
}