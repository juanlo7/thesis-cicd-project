package es.umu.fium.pds.flowboard.domain.events.board;

import es.umu.fium.pds.flowboard.domain.events.DomainEvent;
import es.umu.fium.pds.flowboard.domain.model.board.BoardId;
import es.umu.fium.pds.flowboard.domain.model.board.tag.TagId;
import es.umu.fium.pds.flowboard.domain.model.user.UserId;

public class TagRecoloredEvent extends DomainEvent {

    private final BoardId boardId;
    private final TagId   tagId;
    private final String  tagName;
    private final String  newColor;

    public TagRecoloredEvent(BoardId boardId, TagId tagId, String tagName, String newColor, UserId executedBy) {
        super(executedBy);
        this.boardId  = boardId;
        this.tagId    = tagId;
        this.tagName  = tagName;
        this.newColor = newColor;
    }

    @Override public String  getEventType()    { return "TAG_RECOLORED"; }
    @Override public BoardId getBoardId()       { return boardId; }
    @Override public String  buildDescription() {
        return "Color de tag '" + tagName + "' cambiado a " + newColor;
    }

    public TagId  getTagId()    { return tagId; }
    public String getTagName()  { return tagName; }
    public String getNewColor() { return newColor; }
}