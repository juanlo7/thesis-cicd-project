package es.umu.fium.pds.flowboard.domain.events.board;

import es.umu.fium.pds.flowboard.domain.events.DomainEvent;
import es.umu.fium.pds.flowboard.domain.model.board.BoardId;
import es.umu.fium.pds.flowboard.domain.model.board.tag.TagId;
import es.umu.fium.pds.flowboard.domain.model.user.UserId;

public class TagRemovedEvent extends DomainEvent {

    private final BoardId boardId;
    private final TagId   tagId;
    private final String  tagName;

    public TagRemovedEvent(BoardId boardId, TagId tagId, String tagName, UserId executedBy) {
        super(executedBy);
        this.boardId = boardId;
        this.tagId   = tagId;
        this.tagName = tagName;
    }

    @Override public String  getEventType()    { return "TAG_REMOVED"; }
    @Override public BoardId getBoardId()       { return boardId; }
    @Override public String  buildDescription() {
        return "Tag '" + tagName + "' eliminado del catálogo";
    }

    public TagId  getTagId()   { return tagId; }
    public String getTagName() { return tagName; }
}