package es.umu.fium.pds.flowboard.adapters.jpa.entity.board;

import es.umu.fium.pds.flowboard.adapters.jpa.entity.board.cardlist.CardListEntity;
import es.umu.fium.pds.flowboard.adapters.jpa.entity.board.tag.TagEntity;
import es.umu.fium.pds.flowboard.domain.model.board.BoardState;
import jakarta.persistence.*;

import java.util.List;

@Entity
@Table(name = "board")
public class BoardEntity {

    @Id
    private String id;

    private String name;

    @Enumerated(EnumType.STRING)
    private BoardState state;

    private String ownerId;

    @OneToMany(mappedBy = "board", cascade = CascadeType.ALL, orphanRemoval = true, fetch = FetchType.EAGER)
    private List<UserBoardEntity> members;

    @OneToMany(mappedBy = "board", cascade = CascadeType.ALL, orphanRemoval = true, fetch = FetchType.EAGER)
    //Hibernate avisa (HHH160246) de que aqui deberia ir @OrderBy y no @OrderColumn, pero no es un
    //reemplazo directo: `list_order` es una columna real que hoy escribe el propio @OrderColumn y
    //que ningun campo de CardListEntity mapea. Cambiarlo obligaria a asignar el indice a mano en
    //BoardEntitySynchronizer. Queda como deuda conocida
    @OrderColumn(name = "list_order")
    private List<CardListEntity> lists;

    @OneToMany(mappedBy = "board", cascade = CascadeType.ALL, orphanRemoval = true, fetch = FetchType.EAGER)
    private List<TagEntity> tags;

    public BoardEntity() {
    }

    public BoardEntity(String id, String name, BoardState state, String ownerId,
                       List<UserBoardEntity> members, List<CardListEntity> lists,
                       List<TagEntity> tags) {
        this.id = id;
        this.name = name;
        this.state = state;
        this.ownerId = ownerId;
        this.members = members;
        this.lists = lists;
        this.tags = tags;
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

    public BoardState getState() {
        return state;
    }

    public void setState(BoardState state) {
        this.state = state;
    }

    public String getOwnerId() {
        return ownerId;
    }

    public void setOwnerId(String ownerId) {
        this.ownerId = ownerId;
    }

    public List<UserBoardEntity> getMembers() {
        return members;
    }

    public void setMembers(List<UserBoardEntity> members) {
        this.members = members;
    }

    public List<CardListEntity> getLists() {
        return lists;
    }

    public void setLists(List<CardListEntity> lists) {
        this.lists = lists;
    }

    public List<TagEntity> getTags() {
        return tags;
    }

    public void setTags(List<TagEntity> tags) {
        this.tags = tags;
    }
}