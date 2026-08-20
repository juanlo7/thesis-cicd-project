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
    // DEUDA CONSCIENTE. Hibernate avisa en cada arranque:
    //   HHH160246: Association '...BoardEntity.lists' is 'mappedBy' another entity and should not
    //   specify an '@OrderColumn' (use '@OrderBy' instead)
    //
    // El aviso es correcto, pero @OrderBy NO es un reemplazo directo aqui. `list_order` es una
    // columna real de card_list_entity (V1__initial_schema.sql) que hoy escribe y lee el propio
    // @OrderColumn; ningun campo de CardListEntity la mapea. Cambiar a @OrderBy exigiria mapearla
    // como campo escribible y pasar a asignar el indice a mano en BoardEntitySynchronizer, que ya
    // borra y reinserta el tablero entero en cada guardado. Es decir: tocar la persistencia y el
    // orden de las listas, que es funcionalidad verificada, para silenciar un aviso.
    //
    // Se deja documentado en lugar de corregido, igual que la excepcion de Page/Pageable en la
    // regla de ArchUnit: mas honesto que un arreglo transversal sin relacion con el objeto del
    // trabajo, y mas honesto que callar el aviso.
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