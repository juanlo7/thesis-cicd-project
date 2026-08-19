package es.umu.fium.pds.flowboard.domain.events.board;

import es.umu.fium.pds.flowboard.domain.events.DomainEvent;
import es.umu.fium.pds.flowboard.domain.model.board.BoardId;
import es.umu.fium.pds.flowboard.domain.model.board.tag.TagId;
import es.umu.fium.pds.flowboard.domain.model.user.UserId;

public class TagRenamedEvent extends DomainEvent {

    private final BoardId boardId;
    private final TagId   tagId;
    private final String  oldName;
    private final String  newName;

    public TagRenamedEvent(BoardId boardId, TagId tagId, String oldName, String newName, UserId executedBy) {
        super(executedBy);
        this.boardId = boardId;
        this.tagId   = tagId;
        this.oldName = oldName;
        this.newName = newName;
    }

    @Override public String  getEventType()    { return "TAG_RENAMED"; }
    @Override public BoardId getBoardId()       { return boardId; }
    @Override public String  buildDescription() {
        return "Tag renombrado de '" + oldName + "' a '" + newName + "'";
    }

    public TagId  getTagId()   { return tagId; }
    public String getOldName() { return oldName; }
    public String getNewName() { return newName; }
}