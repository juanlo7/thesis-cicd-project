package es.umu.fium.pds.flowboard.adapters.jpa.entity.board.tag;

import es.umu.fium.pds.flowboard.adapters.jpa.entity.board.BoardEntity;
import jakarta.persistence.*;

@Entity
@Table(name = "tag")
public class TagEntity {

    @Id
    private String id;

    private String name;

    private String colorHex;

    @ManyToOne(fetch = FetchType.EAGER)
    @JoinColumn(name = "board_id", nullable = false)
    private BoardEntity board;

    public TagEntity() {
    }

    public TagEntity(String id, String name, String colorHex, BoardEntity board) {
        this.id = id;
        this.name = name;
        this.colorHex = colorHex;
        this.board = board;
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

    public String getColorHex() {
        return colorHex;
    }

    public void setColorHex(String c) {
        this.colorHex = c;
    }

    public BoardEntity getBoard() {
        return this.board;
    }

    public void setBoard(BoardEntity board) {
        this.board = board;
    }


}