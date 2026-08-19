package es.umu.fium.pds.flowboard.domain.events.board;

import es.umu.fium.pds.flowboard.domain.events.DomainEvent;
import es.umu.fium.pds.flowboard.domain.model.board.BoardId;
import es.umu.fium.pds.flowboard.domain.model.board.tag.TagId;
import es.umu.fium.pds.flowboard.domain.model.user.UserId;

public class TagAddedEvent extends DomainEvent {

    private final BoardId boardId;
    private final TagId   tagId;
    private final String  tagName;
    private final String  colorHex;

    public TagAddedEvent(BoardId boardId, TagId tagId, String tagName, String colorHex, UserId executedBy) {
        super(executedBy);
        this.boardId  = boardId;
        this.tagId    = tagId;
        this.tagName  = tagName;
        this.colorHex = colorHex;
    }

    @Override public String  getEventType()    { return "TAG_ADDED"; }
    @Override public BoardId getBoardId()       { return boardId; }
    @Override public String  buildDescription() {
        return "Tag '" + tagName + "' añadido al catálogo con color " + colorHex;
    }

    public TagId  getTagId()    { return tagId; }
    public String getTagName()  { return tagName; }
    public String getColorHex() { return colorHex; }
}